# 새 전용 DB에만 적재한다. 실패 후 재실행/재초기화하지 않고 자원을 보존한다.
[CmdletBinding()]
param([PSCredential]$Credential)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/TypeDbClient.ps1"
$report = [ordered]@{ stage=1; version='3.13.6'; timeUtc='2026-11-16T00:00:00Z'; passed=$false; checks=@(); transactions=@(); hashes=@{}; http=@() }
$reportPath = $null
function Assert-Stage1Documents {
    param([string]$Transaction, [string]$Label, [string]$Query, [array]$Expected)
    $result = Invoke-TypeDbQuery $Transaction $Query
    if ($result.answerType -ne 'conceptDocuments') { throw "$Label 문서 응답 필요." }
    $actual = @($result.answers | ForEach-Object { ConvertTo-Json -InputObject $_ -Depth 10 -Compress } | Sort-Object)
    $wanted = @($Expected | ForEach-Object { ConvertTo-Json -InputObject $_ -Depth 10 -Compress } | Sort-Object)
    if (($actual -join "`n") -cne ($wanted -join "`n")) { throw "$Label 조회 결과 불일치." }
    $report.checks += @{ label=$Label; actual=$result.answers; expected=$Expected; passed=$true }
}
try {
    Assert-TypeDbContext
    # 연결 전에 소유 PID와 실행 파일/시작 시각을 대조한다.
    $record = Get-Content -Raw -LiteralPath "$PSScriptRoot/runtime/r01/process.json" | ConvertFrom-Json
    $process = Get-Process -Id $record.pid
    # PowerShell은 JSON의 ISO 시각을 DateTime으로 읽을 수 있으므로 문자열 표시 형식 대신 UTC 시각으로 정규화한다.
    $recordedStart = if ($record.startedUtc -is [DateTime]) { $record.startedUtc.ToUniversalTime().ToString('o') } else { [string]$record.startedUtc }
    if ($process.Path -ne $record.binary -or $process.StartTime.ToUniversalTime().ToString('o') -ne $recordedStart -or $record.binary -ne 'C:\Users\nowone\AppData\Local\TypeDB\server\typedb_server_bin.exe') { throw '소유 프로세스 확인 실패.' }
    foreach ($port in @(11729,18000)) {
        $listeners = @(Get-NetTCPConnection -State Listen -LocalPort $port)
        if ($listeners.Count -ne 1 -or $listeners[0].LocalAddress -ne '127.0.0.1' -or $listeners[0].OwningProcess -ne $record.pid) { throw '리스너 소유권/루프백 확인 실패.' }
    }
    $Credential = Get-TypeDbCredential $Credential
    $databases = Connect-TypeDb $Credential
    if (@($databases.databases | Where-Object name -eq 'kf_s1_20261116_r01').Count -ne 0) { throw '전용 DB가 이미 존재합니다. 덮어쓰지 않습니다.' }
    foreach ($file in @('schema.tql','fixture-s1.tql')) { $report.hashes[$file] = (Get-FileHash -LiteralPath "$PSScriptRoot/$file").Hash }
    $null = New-Item -ItemType Directory -Path "$PSScriptRoot/reports" -Force
    $reportPath = Join-Path $PSScriptRoot ("reports/stage1-{0}.json" -f [DateTime]::UtcNow.ToString('yyyyMMddTHHmmssfffffffZ'))
    $null = Invoke-TypeDbHttp POST '/v1/databases/kf_s1_20261116_r01'
    foreach ($load in @(@{ type='schema'; file='schema.tql' },@{ type='write'; file='fixture-s1.tql' })) {
        $transaction = Open-TypeDbTransaction $load.type
        $report.transactions += $transaction
        try {
            $null = Invoke-TypeDbQuery $transaction (Get-Content -Raw -LiteralPath "$PSScriptRoot/$($load.file)") $load.type
            $null = Invoke-TypeDbHttp POST "/v1/transactions/$transaction/commit"
        } finally { $null = Invoke-TypeDbHttp POST "/v1/transactions/$transaction/close" }
    }
    $transaction = Open-TypeDbTransaction read
    $report.transactions += $transaction
    try {
        # ID 전집과 수량을 동시에 비교한다. 중복/누락은 배열 대조에서 실패한다.
        $types = [ordered]@{
            'account'=@('A',6); 'workforce-user'=@('U',6); 'organization'=@('O',6); 'document'=@('D',6);
            'policy-version'=@('P',2); 'account-link'=@('L',6); 'organization-hierarchy'=@('H',3);
            'organization-membership'=@('M',8); 'document-responsibility'=@('R',6);
            'policy-application'=@('AP',5); 'read-denial'=@('B',1); 'document-management'=@('G',1)
        }
        foreach ($type in $types.Keys) {
            $prefix,$count = $types[$type]
            $attribute = if ($type -in @('account','workforce-user','organization','document','policy-version')) { 'object-id' } else { 'fact-id' }
            $ids = if ($type -eq 'policy-version') { @('P-DIRECT-v1','P-DESC-v1') } elseif ($type -eq 'policy-application') { @('AP1','AP2','AP3','AP4','AP6') } else { @(1..$count | ForEach-Object { "$prefix$_" }) }
            $expected = @($ids | ForEach-Object { [ordered]@{ id=$_ } })
            Assert-Stage1Documents $transaction $type ('match $x isa '+$type+', has '+$attribute+' $id; fetch { "id": $id };') $expected
        }
        foreach ($entry in @(@('workforce-user','U4'),@('organization','O5'))) {
            Assert-Stage1Documents $transaction ($entry[1]+' inactive') ('match $x isa '+$entry[0]+', has object-id "'+$entry[1]+'", has active $a; fetch { "active": $a };') @(@{ active=$false })
        }
        Assert-Stage1Documents $transaction 'M6 종료 경계' 'match $m isa organization-membership, has fact-id "M6", has valid-until 2026-11-16T00:00:00, has membership-kind "general"; fetch { "id": "M6" };' @(@{ id='M6' })
        # 공식 3.x links 문법으로 타입과 참여자 제약을 명시적으로 분리한다.
        Assert-Stage1Documents $transaction 'M8 대표 연결' 'match $u isa workforce-user, has object-id "U5"; $o isa organization, has object-id "O4"; $m isa organization-membership, links (user: $u, organization: $o), has fact-id "M8", has membership-kind "representative"; not { $m has valid-until $end; }; fetch { "id": "M8" };' @(@{ id='M8' })
        foreach ($policy in @(@('P-DIRECT-v1','false'),@('P-DESC-v1','true'))) {
            Assert-Stage1Documents $transaction $policy[0] ('match $p isa policy-version, has object-id "'+$policy[0]+'", has action "READ", has include-descendants '+$policy[1]+'; fetch { "id": "'+$policy[0]+'" };') @(@{ id=$policy[0] })
        }
    } finally { $null = Invoke-TypeDbHttp POST "/v1/transactions/$transaction/close" }
    # 의도된 오류는 별도 읽기 트랜잭션의 HTTP 400 + 공식 오류 envelope만 인정한다.
    $probe = Open-TypeDbTransaction read
    $report.transactions += $probe
    try { $report.errorProbe = Invoke-TypeDbHttp POST "/v1/transactions/$probe/query" @{ query='this is deliberately invalid TypeQL;' } -ExpectedQueryError }
    finally { $null = Invoke-TypeDbHttp POST "/v1/transactions/$probe/close" }
    $report.passed = $true
    Write-Output 'Stage 1 검산 완료. Stage 2~4는 실행하지 않았습니다.'
} catch {
    # 예외 원문 대신 고정 설명만 보고서에 남긴다. HTTP 본문은 클라이언트가 출력하지 않는다.
    $report.failure = 'Stage 1 중단. 콘솔의 비밀 제거 메시지를 확인하십시오.'
    Write-Error $_.Exception.Message
    exit 1
} finally {
    $report.http = @($script:TypeDbAudit.ToArray())
    if ($null -ne $reportPath) { $report | ConvertTo-Json -Depth 30 | Set-Content -LiteralPath $reportPath -Encoding utf8 }
    $Credential = $null
    Close-TypeDbClient
}
