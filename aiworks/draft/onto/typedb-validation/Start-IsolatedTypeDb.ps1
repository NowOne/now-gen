# 신규 격리 런타임 생성과 별도 수명 서버 기동만 수행한다. readiness는 별도다.
[CmdletBinding()]
param([switch]$Recover, [switch]$StopUnresponsive)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot/TypeDbClient.ps1"
$stamp = [DateTime]::UtcNow.ToString('yyyyMMddTHHmmssfffffffZ')
$report = [ordered]@{ mode='recovery'; passed=$false; attempts=0; sourceHash=(Get-FileHash -LiteralPath $PSCommandPath).Hash }
$reportPath = Join-Path $PSScriptRoot "reports/stage2-recovery-$stamp.json"
function Get-RecoveryManifest {
    param([string]$Root)
    $items = @(Get-ChildItem -LiteralPath $Root -Recurse -Force)
    if (@($items | Where-Object { $_.Attributes -band [IO.FileAttributes]::ReparsePoint }).Count) { throw '재분석 경로는 백업하지 않습니다.' }
    return @($items | Where-Object { !$_.PSIsContainer } | Sort-Object FullName | ForEach-Object {
        [ordered]@{ path=[IO.Path]::GetRelativePath($Root,$_.FullName); bytes=$_.Length; sha256=(Get-FileHash -LiteralPath $_.FullName).Hash }
    })
}
function Assert-RecoveryStopped {
    param([object]$Record)
    $old = Get-Process -Id $Record.pid -ErrorAction SilentlyContinue
    if ($null -ne $old) {
        if ($old.Path -eq $Record.binary -and $old.StartTime.ToUniversalTime().ToString('o') -eq $Record.startedUtc) { throw '기록된 서버가 아직 실행 중입니다.' }
        throw '기록 PID가 재사용되었습니다. 프로세스를 종료하지 않고 중단합니다.'
    }
    # 데이터 경로의 소유자를 완전히 추정하지 않고, 다른 TypeDB가 있으면 보수적으로 중단한다.
    if (@(Get-Process -Name typedb_server_bin -ErrorAction SilentlyContinue).Count) { throw '다른 TypeDB 프로세스가 존재하여 데이터 소유권을 보장할 수 없습니다.' }
}
function Test-OwnedIdentity {
    param([object]$Process, [object]$Record)
    $expectedStart = [DateTimeOffset]::Parse([string]$Record.startedUtc, [Globalization.CultureInfo]::InvariantCulture).UtcDateTime
    return $Process.Path -eq $Record.binary -and $Process.StartTime.ToUniversalTime().Ticks -eq $expectedStart.Ticks
}
function Test-VersionResponsive {
    # 비인증 GET 한 번만 수행한다. 인증·오류 본문은 출력하지 않는다.
    $handler = [Net.Http.HttpClientHandler]::new()
    $handler.AllowAutoRedirect=$false; $handler.UseProxy=$false
    $client = [Net.Http.HttpClient]::new($handler)
    $client.Timeout=[TimeSpan]::FromSeconds(5)
    $response=$null
    try {
        $response=$client.GetAsync('http://127.0.0.1:18000/v1/version').GetAwaiter().GetResult()
        $report.probeStatus=[int]$response.StatusCode
        if ([int]$response.StatusCode -ne 200) { throw '버전 프로브 HTTP 계약 불일치.' }
        $versionBody=$response.Content.ReadAsStringAsync().GetAwaiter().GetResult() | ConvertFrom-Json -AsHashtable
        if ($versionBody.version -ne '3.13.6') { throw '버전 프로브 버전 불일치.' }
        return $true
    } catch [System.Threading.Tasks.TaskCanceledException] { $report.probeOutcome='timeout'; return $false }
    catch [System.Net.Http.HttpRequestException] { $report.probeOutcome='transport-failure'; return $false }
    finally { if ($null -ne $response) { $response.Dispose() }; $client.Dispose() }
}
try {
    if ($StopUnresponsive -and !$Recover) { throw '-StopUnresponsive는 -Recover와 함께만 허용됩니다.' }
    $reuseHealthy=$false
    Assert-TypeDbContext
    $binary = 'C:\Users\nowone\AppData\Local\TypeDB\server\typedb_server_bin.exe'
    $config = 'C:\Users\nowone\AppData\Local\TypeDB\server\config.yml'
    $version = & $binary --version 2>&1
    if ($LASTEXITCODE -ne 0 -or ($version -join "`n").Trim() -ne 'server 3.13.6') { throw '설치 버전 불일치.' }
    if (!(Test-Path -LiteralPath $config -PathType Leaf)) { throw '기본 설정 파일 없음.' }
    $runtime = Join-Path $PSScriptRoot 'runtime/r01'
    if (!$Recover -and (Test-Path -LiteralPath $runtime)) { throw 'r01이 이미 존재합니다. 재사용/삭제하지 않습니다.' }
    if ($Recover) {
        foreach ($required in @("$runtime/data","$runtime/logs","$runtime/process.json")) {
            if (!(Test-Path -LiteralPath $required)) { throw '복구 필수 경로가 없습니다.' }
        }
        $record = Get-Content -Raw -LiteralPath "$runtime/process.json" | ConvertFrom-Json -DateKind String
        if ($record.binary -ne $binary -or [IO.Path]::GetFullPath($record.runtime) -ne [IO.Path]::GetFullPath($runtime) -or
            $record.config -ne $config -or $record.version -ne '3.13.6' -or
            $record.configSha256 -ne (Get-FileHash -LiteralPath $config).Hash) { throw '기존 소유 기록/설정 불일치.' }
        $report.previousPid = $record.pid
        $owned = Get-Process -Id $record.pid -ErrorAction SilentlyContinue
        if ($null -ne $owned) {
            if (!(Test-OwnedIdentity $owned $record)) { throw 'PID 재사용/소유권 불일치.' }
            $existingListeners=@(Get-NetTCPConnection -State Listen -LocalPort 11729,18000 -ErrorAction SilentlyContinue)
            if (@($existingListeners | Where-Object { $_.LocalAddress -ne '127.0.0.1' -or $_.OwningProcess -ne $owned.Id }).Count) { throw '기존 리스너 소유권 불일치.' }
            if (!$StopUnresponsive) { throw '서버 실행 중. 명시적 -StopUnresponsive 승인 옵션이 필요합니다.' }
            $report.probeRegime='unauthenticated GET /v1/version once, timeout 5 seconds, no redirect/proxy'
            if (Test-VersionResponsive) {
                $reuseHealthy=$true; $process=$owned; $report.probeOutcome='responsive-preserved'
                $logDirectory='기존 로그 보존'
            } else {
                $owned=Get-Process -Id $record.pid -ErrorAction SilentlyContinue
                if ($null -ne $owned) {
                    if (!(Test-OwnedIdentity $owned $record)) { throw '종료 직전 소유권 불일치.' }
                    $currentListeners=@(Get-NetTCPConnection -State Listen -LocalPort 11729,18000 -ErrorAction SilentlyContinue)
                    if (@($currentListeners | Where-Object { $_.LocalAddress -ne '127.0.0.1' -or $_.OwningProcess -ne $owned.Id }).Count) { throw '종료 직전 리스너 소유권 불일치.' }
                    # Admin은 비활성 상태다. 승인된 정확한 프로세스 객체만 종료한다.
                    Stop-Process -InputObject $owned -ErrorAction Stop
                    if (!$owned.WaitForExit(5000)) { throw '소유 서버 종료 확인 제한시간 초과.' }
                    $report.stop=@{ method='Stop-Process -InputObject verified owned process'; pid=$record.pid; reason='bounded version probe unresponsive'; exitCode=$owned.ExitCode }
                }
            }
        } else { $report.observedState='recorded process exited' }
        if (!$reuseHealthy) { Assert-RecoveryStopped $record }
    }
    if (!$reuseHealthy) {
    foreach ($port in @(11729,18000)) {
        $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, $port)
        $listener.Server.ExclusiveAddressUse = $true
        try { $listener.Start() } catch { throw "승인 포트 $port 사용 불가." } finally { $listener.Stop() }
    }
    # 경로 예약 이후 실패하더라도 보존한다. 다음 실행은 반드시 중단된다.
    if ($Recover) {
        $backup = Join-Path $PSScriptRoot "runtime/r01-backup-$stamp"
        if (Test-Path -LiteralPath $backup) { throw '백업 대상이 이미 존재합니다.' }
        $before = @(Get-RecoveryManifest $runtime)
        Copy-Item -LiteralPath $runtime -Destination $backup -Recurse -Force:$false
        $after = @(Get-RecoveryManifest $runtime)
        $copied = @(Get-RecoveryManifest $backup)
        $expected = ConvertTo-Json -InputObject $before -Depth 5 -Compress
        if ($expected -cne (ConvertTo-Json -InputObject $after -Depth 5 -Compress) -or
            $expected -cne (ConvertTo-Json -InputObject $copied -Depth 5 -Compress)) { throw '백업 중 변경 또는 복사 해시 불일치.' }
        Assert-RecoveryStopped $record
        $report.backup = @{ path=$backup; verified=$true; count=$before.Count; totalBytes=($before | ForEach-Object { $_['bytes'] } | Measure-Object -Sum).Sum; manifest=$before }
    } else {
        $null = New-Item -ItemType Directory -Path $runtime
        $null = New-Item -ItemType Directory -Path "$runtime/data","$runtime/logs"
    }
    $logDirectory = if ($Recover) { "$runtime/logs/recovery-$stamp" } else { "$runtime/logs" }
    if ($Recover) { $null = New-Item -ItemType Directory -Path $logDirectory }
    $arguments = @('--config', $config,
        '--server.listen-address','127.0.0.1:11729','--server.advertise-address','127.0.0.1:11729',
        '--server.http.enabled','true','--server.http.listen-address','127.0.0.1:18000',
        '--server.http.advertise-address','http://127.0.0.1:18000','--server.admin.enabled','false',
        '--server.encryption.enabled','false','--diagnostics.monitoring.enabled','false',
        '--diagnostics.reporting.metrics','false','--diagnostics.reporting.errors','false',
        '--storage.data-directory',"$runtime/data",'--logging.directory',$logDirectory)
    $process = Start-Process -FilePath $binary -ArgumentList $arguments -WorkingDirectory $runtime -PassThru -RedirectStandardOutput "$logDirectory/stdout.log" -RedirectStandardError "$logDirectory/stderr.log"
    @{ pid=$process.Id; startedUtc=$process.StartTime.ToUniversalTime().ToString('o'); binary=$binary; config=$config;
        configSha256=(Get-FileHash -LiteralPath $config).Hash; arguments=$arguments; runtime=$runtime; version='3.13.6' } |
        ConvertTo-Json -Depth 5 | Set-Content -LiteralPath "$runtime/process.json" -Encoding utf8
    Write-Output "기동 요청 기록: PID $($process.Id). readiness 미확인. 자동 종료하지 않습니다."
    }
    if ($Recover) {
        $report.pid = $process.Id
        $report.startedUtc = $process.StartTime.ToUniversalTime().ToString('o')
        $report.logs = $logDirectory
        # 시작 직후에만 최대 30초, 1초 간격 foreground 대기. 인증 실패는 재시도하지 않는다.
        $ready = $false
        for ($attempt=1; $attempt -le 30; $attempt++) {
            $report.attempts = $attempt
            $process.Refresh()
            if ($process.HasExited) { $report.serverExitCode=$process.ExitCode; throw '복구 서버가 종료되었습니다.' }
            $listeners = @(Get-NetTCPConnection -State Listen -LocalPort 11729,18000 -ErrorAction SilentlyContinue)
            if ($listeners.Count -eq 2) {
                if (@($listeners | Where-Object { $_.LocalAddress -ne '127.0.0.1' -or $_.OwningProcess -ne $process.Id }).Count) { throw '복구 리스너 소유권 불일치.' }
                $ready=$true; break
            }
            Start-Sleep -Seconds 1
        }
        if (!$ready) { throw '복구 readiness 제한시간 초과.' }
        $report.listeners = @($listeners | Select-Object LocalAddress,LocalPort,OwningProcess)
        $databases = Connect-TypeDb (Get-TypeDbCredential)
        if ($databases.databases.Count -ne 1 -or $databases.databases[0].name -ne 'kf_s1_20261116_r01') { throw '복구 DB 목록 불일치.' }
        $schema = Invoke-TypeDbHttp GET '/v1/databases/kf_s1_20261116_r01/schema'
        $report.functionCount = [regex]::Matches($schema.schema,'(?m)^\s*fun\s+').Count
        if ($report.functionCount -ne 0) { throw '예상하지 않은 저장 함수.' }
        $baseline = Get-Content -Raw -LiteralPath "$PSScriptRoot/reports/stage1-20261116T1454381097586Z.json" | ConvertFrom-Json -AsHashtable
        $transaction = Open-TypeDbTransaction read
        try {
            $report.snapshot = @()
            foreach ($check in @($baseline.checks | Select-Object -First 12)) {
                $type = $check.label
                if ($type -notin @('account','workforce-user','organization','document','policy-version','account-link','organization-hierarchy','organization-membership','document-responsibility','policy-application','read-denial','document-management')) { throw '기준선 타입 불일치.' }
                $attribute = if ($type -in @('account','workforce-user','organization','document','policy-version')) { 'object-id' } else { 'fact-id' }
                $result = Invoke-TypeDbQuery $transaction ('match $x isa '+$type+', has '+$attribute+' $id; fetch { "id": $id };')
                $actual = @($result.answers | ForEach-Object { $_.id } | Sort-Object)
                $expectedIds = @($check.actual | ForEach-Object { $_.id } | Sort-Object)
                if ($result.answerType -ne 'conceptDocuments' -or ($actual -join '|') -cne ($expectedIds -join '|')) { throw '복구 ID 기준선 불일치.' }
                $report.snapshot += @{ type=$type; count=$actual.Count; ids=$actual; passed=$true }
            }
            if ($report.snapshot.Count -ne 12) { throw '기준선 검사 수 부족.' }
        } finally { $null = Invoke-TypeDbHttp POST "/v1/transactions/$transaction/close" }
        $report.passed=$true
        Write-Output '복구 및 읽기 전용 기준선 검산 성공.'
    }
} catch {
    $report.failure='복구 중단. 자원 보존. 자동 재시도/종료/삭제 없음.'
    Write-Error $_.Exception.Message
    exit 1
} finally {
    if ($Recover) {
        $report.http=$script:TypeDbAudit.ToArray()
        $report | ConvertTo-Json -Depth 30 | Set-Content -LiteralPath $reportPath -Encoding utf8
    }
    Close-TypeDbClient
}
