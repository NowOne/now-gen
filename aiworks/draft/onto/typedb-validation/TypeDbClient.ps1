# 승인된 검증 전용 HTTP 경계. 원문 인증/오류는 출력하거나 저장하지 않는다.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$script:TypeDbToken = $null
$script:TypeDbAudit = [System.Collections.Generic.List[object]]::new()
$script:TypeDbTransactions = [System.Collections.Generic.HashSet[string]]::new()
$handler = [System.Net.Http.HttpClientHandler]::new()
$handler.AllowAutoRedirect = $false
$handler.UseProxy = $false
$script:TypeDbHttp = [System.Net.Http.HttpClient]::new($handler)
$script:TypeDbHttp.Timeout = [TimeSpan]::FromSeconds(30)

function Assert-TypeDbContext {
    # 다른 체크아웃/브랜치에서 승인 자원에 접근하지 않는다.
    $root = (& git -C $PSScriptRoot rev-parse --show-toplevel 2>$null)
    if ($LASTEXITCODE -ne 0 -or [IO.Path]::GetFullPath($root) -ne 'D:\now_works\now-msa') { throw '승인된 저장소 경로가 아닙니다.' }
    $branch = (& git -C $PSScriptRoot branch --show-current)
    if ($LASTEXITCODE -ne 0 -or $branch -ne 'local/task117') { throw 'local/task117 브랜치가 필요합니다.' }
    if ([IO.Path]::GetFullPath($PSScriptRoot) -ne 'D:\now_works\now-msa\aiworks\draft\onto\typedb-validation') { throw '실행 파일 경로 불일치.' }
}

function Get-TypeDbCredential {
    param([PSCredential]$Credential)
    if ($null -ne $Credential) { return $Credential }
    $path = 'C:\Users\nowone\AppData\Local\Temp\opencode\typedb-117\credential.xml'
    if (!(Test-Path -LiteralPath $path -PathType Leaf)) {
        throw '자격 증명 없음. 사용자가 같은 Windows 계정의 대화형 pwsh에서 Get-Credential | Export-Clixml -LiteralPath C:\Users\nowone\AppData\Local\Temp\opencode\typedb-117\credential.xml 을 실행하거나 메모리 PSCredential을 전달해야 합니다. 자동 프롬프트/기본값은 사용하지 않습니다.'
    }
    try { $result = Import-Clixml -LiteralPath $path } catch { throw 'DPAPI 자격 증명 읽기 실패.' }
    if ($result -isnot [PSCredential]) { throw 'PSCredential 형식이 아닙니다.' }
    return $result
}

function Invoke-TypeDbHttp {
    param([ValidateSet('GET','POST')][string]$Method, [string]$Path, [object]$Body, [switch]$ExpectedQueryError)
    # URL 입력을 받지 않고 정확한 경로만 허용한다. DELETE/redirect/다른 DB는 지원하지 않는다.
    $allowed = ($Method -eq 'GET' -and $Path -in @('/v1/version','/v1/databases','/v1/databases/kf_s1_20261116_r01/schema')) -or
        ($Method -eq 'POST' -and $Path -in @('/v1/signin','/v1/databases/kf_s1_20261116_r01','/v1/transactions/open'))
    if ($Method -eq 'POST' -and $Path -match '^/v1/transactions/([A-Za-z0-9-]+)/(?<operation>query|commit|close)$') {
        $allowed = $script:TypeDbTransactions.Contains($Matches[1])
    }
    if (!$allowed) { throw '허용되지 않은 HTTP 경로/트랜잭션.' }
    if ($ExpectedQueryError -and $Path -notmatch '/query$') { throw '오류 프로브는 query 전용입니다.' }
    if ($Path -eq '/v1/transactions/open' -and ($Body.databaseName -ne 'kf_s1_20261116_r01' -or $Body.transactionType -notin @('read','write','schema'))) { throw '트랜잭션 대상 불일치.' }
    $request = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($Method), "http://127.0.0.1:18000$Path")
    $response = $null
    try {
        if ($Path -notin @('/v1/signin','/v1/version')) {
            if ([string]::IsNullOrWhiteSpace($script:TypeDbToken)) { throw '인증이 필요합니다.' }
            $request.Headers.Authorization = [System.Net.Http.Headers.AuthenticationHeaderValue]::new('Bearer', $script:TypeDbToken)
        }
        if ($null -ne $Body) { $request.Content = [System.Net.Http.StringContent]::new(($Body | ConvertTo-Json -Depth 20 -Compress), [Text.Encoding]::UTF8, 'application/json') }
        try { $response = $script:TypeDbHttp.SendAsync($request).GetAwaiter().GetResult() } catch { throw '로컬 HTTP 전송 실패(상세 비공개).' }
        $status = [int]$response.StatusCode
        $text = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        # 인증 요청/응답은 상태만 남긴다. 오류 메시지는 서버가 비밀을 반사할 수 있어 전부 제거한다.
        $audit = [ordered]@{ method=$Method; path=$Path; status=$status; error=''; message='[원문 비공개]' }
        $script:TypeDbAudit.Add($audit)
        if ($status -ne 200) {
            if ($Path -eq '/v1/signin') { throw "인증 실패 HTTP $status (본문 비공개)." }
            try { $errorBody = ConvertFrom-Json -InputObject $text -AsHashtable } catch { throw "HTTP $status 오류 형식 불일치(본문 비공개)." }
            if ($errorBody -isnot [System.Collections.IDictionary] -or $errorBody.code -isnot [string] -or $errorBody.message -isnot [string]) { throw "HTTP $status 오류 envelope 불일치." }
            # 코드도 임의 문자열일 수 있으므로 원문은 저장하지 않는다.
            $audit.error = 'SERVER_ERROR'
            if ($ExpectedQueryError -and $status -eq 400) { return @{ expectedError=$true; status=$status } }
            throw "HTTP $status 요청 실패(원문 비공개)."
        }
        if ($ExpectedQueryError) { throw '무효 쿼리가 HTTP 성공으로 응답했습니다.' }
        if ([string]::IsNullOrWhiteSpace($text)) {
            if ($Path -match '/(commit|close)$' -or $Path -eq '/v1/databases/kf_s1_20261116_r01') { return $null }
            throw '예상하지 않은 빈 HTTP 본문.'
        }
        if ($Path -match '/(commit|close)$' -or $Path -eq '/v1/databases/kf_s1_20261116_r01') { throw '빈 응답 계약 불일치.' }
        if ($Method -eq 'GET' -and $Path -eq '/v1/databases/kf_s1_20261116_r01/schema') {
            # 실제 3.13.6 응답은 JSON이 아닌 text/plain UTF-8 TypeQL이다.
            # 이 정확한 endpoint만 정규화하며 원문(개행 포함)은 변경하지 않는다.
            $contentType = $response.Content.Headers.ContentType
            if ($null -eq $contentType -or $contentType.MediaType -ne 'text/plain' -or
                $contentType.CharSet -ne 'utf-8' -or $text -notmatch '\A\s*define\b') {
                throw 'schema 응답 형식 불일치(원문 비공개).'
            }
            return @{ schema=$text }
        }
        try { $json = ConvertFrom-Json -InputObject $text -AsHashtable } catch { throw 'JSON 응답 형식 불일치(원문 비공개).' }
        if ($json -isnot [System.Collections.IDictionary]) { throw 'JSON 객체 envelope가 필요합니다.' }
        return $json
    } finally {
        $request.Dispose()
        if ($null -ne $response) { $response.Dispose() }
        $text = $null
    }
}

function Connect-TypeDb {
    param([PSCredential]$Credential)
    $version = Invoke-TypeDbHttp GET '/v1/version'
    if ($version.version -ne '3.13.6' -or $version.distribution -isnot [string]) { throw '실제 서버 버전 계약 불일치.' }
    $credentialValue = Get-TypeDbCredential $Credential
    try {
        $auth = Invoke-TypeDbHttp POST '/v1/signin' @{ username=$credentialValue.UserName; password=$credentialValue.GetNetworkCredential().Password }
        if ($auth.token -isnot [string] -or [string]::IsNullOrWhiteSpace($auth.token)) { throw '인증 응답 형식 불일치.' }
        $script:TypeDbToken = $auth.token
    } finally { $auth = $null; $credentialValue = $null }
    $databases = Invoke-TypeDbHttp GET '/v1/databases'
    if ($databases.databases -isnot [array]) { throw 'databases 응답 형식 불일치.' }
    foreach ($database in $databases.databases) { if ($database.name -isnot [string]) { throw 'database name 형식 불일치.' } }
    return $databases
}

function Open-TypeDbTransaction {
    param([ValidateSet('schema','write','read')][string]$Type)
    $result = Invoke-TypeDbHttp POST '/v1/transactions/open' @{ databaseName='kf_s1_20261116_r01'; transactionType=$Type }
    if ($result.transactionId -isnot [string] -or $result.transactionId -notmatch '^[A-Za-z0-9-]+$') { throw 'transactionId 형식 불일치.' }
    if (!$script:TypeDbTransactions.Add($result.transactionId)) { throw '중복 transactionId.' }
    return $result.transactionId
}

function Invoke-TypeDbQuery {
    param([string]$Transaction, [string]$Query, [ValidateSet('schema','write','read')][string]$Type='read')
    $result = Invoke-TypeDbHttp POST "/v1/transactions/$Transaction/query" @{ query=$Query }
    if ($result.queryType -ne $Type -or $result.answerType -notin @('ok','conceptRows','conceptDocuments')) { throw 'query 응답 계약 불일치.' }
    if ($result.Contains('warning') -and ![string]::IsNullOrWhiteSpace($result.warning)) { throw '경고/답변 제한 발생: 완전성을 인정하지 않습니다.' }
    if ($result.answerType -ne 'ok' -and $result.answers -isnot [array]) { throw 'answers 배열 누락.' }
    return $result
}

function Close-TypeDbClient {
    # 자동 서버 종료/DB 삭제는 하지 않는다.
    $script:TypeDbToken = $null
    $script:TypeDbHttp.Dispose()
}
