#Requires -Version 7.0
[CmdletBinding(DefaultParameterSetName='Default')]
param(
    [Parameter(ParameterSetName='Full', Mandatory)][switch]$Full,
    [Parameter(ParameterSetName='Full')][switch]$Offline,
    [Parameter(ParameterSetName='Core')][switch]$CoreOnly
)

$ErrorActionPreference = 'Stop'
$timer = [System.Diagnostics.Stopwatch]::StartNew()
$status = '실패'
$modelStatus = '미실행'
$root = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
$oldE2E = $env:A2UI_E2E
$oldChrome = $env:CHROME_PATH
$oldBuild = $env:A2UI_MODEL_BUILD
$oldRecord = $env:A2UI_BUILD_RECORD
$env:A2UI_MODEL_BUILD = $null
Push-Location -LiteralPath $root
try {
    if (!$env:CHROME_PATH -and $IsWindows) {
        $env:CHROME_PATH = Join-Path $env:ProgramFiles 'Google/Chrome/Application/chrome.exe'
    }
    # 추론 도구는 개발 전용으로 격리되어 제품과 일반 시험에는 모델이 필요 없다.
    python -X utf8 -B tools/verification/worktree.py ui
    if ($LASTEXITCODE) { throw '관리자 계약, 타입 또는 빌드 검사 실패' }
    foreach ($mode in @('dev','preview')) {
        pnpm --dir ui/runtime test:browser $mode
        if ($LASTEXITCODE) { throw "관리자 브라우저 검사 실패 $mode" }
    }
    if ($Full) {
        Push-Location -LiteralPath ui/runtime
        try {
            node test/js/a2ui-fixture.mjs
            if ($LASTEXITCODE) { throw '고정 데이터 화면 동작 검사 실패' }
        } finally { Pop-Location }
    }
    if (!$CoreOnly -and $env:NOWJS_GGUF) {
        Push-Location -LiteralPath ui/runtime
        try {
            $env:A2UI_BUILD_RECORD = Join-Path (Get-Location) ('build/model-' + [guid]::NewGuid() + '.txt')
            $modelStatus = '실패'
            node test/real-ai.mjs --both
            if ($LASTEXITCODE) { throw '단순·복합 화면 모델 검증 실패' }
            $env:A2UI_MODEL_BUILD = Get-Content -LiteralPath $env:A2UI_BUILD_RECORD -Raw
            $modelStatus = '통과'
        } finally { Pop-Location }
    }
    if ($Full) {
        $env:A2UI_E2E = 'true'
        $gradleOptions = @('--max-workers=3', '-I', 'tools/verification/a2ui-domains.gradle', '--console=plain',
            ':now-admin-mvc-server:test', '--tests', '*A2ui*Test', '--rerun')
        if ($Offline) { $gradleOptions += '--offline' }
        & ./gradlew.bat @gradleOptions
        if ($LASTEXITCODE) { throw 'A2UI Spring 및 E2E 테스트 실패' }
        Get-Content -LiteralPath 'solutions/admin/build/a2ui-browser.log' -Encoding utf8 -Tail 2
    }
    $status = '통과'
} finally {
    $env:A2UI_MODEL_BUILD = $oldBuild
    $env:A2UI_BUILD_RECORD = $oldRecord
    $env:CHROME_PATH = $oldChrome
    $env:A2UI_E2E = $oldE2E
    Pop-Location
    if ($Full) {
        $timer.Stop()
        Write-Host "A2UI -Full 검증 $status / 실제 모델 $modelStatus / 총 경과 $($timer.ElapsedMilliseconds) ms"
    }
}
