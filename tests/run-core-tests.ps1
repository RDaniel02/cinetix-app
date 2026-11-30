param([switch]$NoAssertions)
$ErrorActionPreference = 'Stop'
$work = Join-Path ([System.IO.Path]::GetTempPath()) ('cinetix-tests-' + [guid]::NewGuid())
Push-Location (Join-Path $PSScriptRoot '..')
try {
    $classes = Join-Path $work 'classes'
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    $sources = @(Get-ChildItem 'src/main/java' -Recurse -Filter '*.java' | Where-Object { $_.FullName -notmatch '[\\/]gui[\\/]' -and $_.Name -ne 'Main.java' } | ForEach-Object { $_.FullName })
    Write-Host "Core source count: $($sources.Count)"
    & javac --release 17 -encoding UTF-8 -d $classes @sources
    if ($LASTEXITCODE -ne 0) { throw 'Core compilation failed' }
    & javac --release 17 -encoding UTF-8 -cp $classes -d $classes 'tests/CoreRegression.java'
    if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed' }
    $javaArgs = @()
    if (-not $NoAssertions) { $javaArgs += '-ea' }
    $javaArgs += @('-cp', $classes, 'CoreRegression')
    & java @javaArgs
    if ($LASTEXITCODE -ne 0) { throw 'Regression test failed' }
} finally {
    Pop-Location
    if (Test-Path $work) { Remove-Item $work -Recurse -Force }
}
