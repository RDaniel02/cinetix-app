$ErrorActionPreference = 'Stop'
$work = Join-Path ([IO.Path]::GetTempPath()) ('cinetix-paths-' + [guid]::NewGuid())
Push-Location (Join-Path $PSScriptRoot '..')
try {
    $classes = Join-Path $work 'classes'
    $other = Join-Path $work 'other dir'
    $portable = Join-Path $work 'portable dir'
    $image = Join-Path $work 'image dir'
    $app = Join-Path $image 'app'
    $custom = Join-Path $work 'custom home'
    foreach ($d in @($classes,$other,$portable,$app,(Join-Path $image 'runtime'))) { New-Item -ItemType Directory -Path $d -Force | Out-Null }
    & javac --release 17 -d $classes src/main/java/bioskop/util/AppPaths.java tests/DistributionPathProbe.java
    if ($LASTEXITCODE -ne 0) { throw 'Compile failed' }
    $jar = Join-Path $portable 'CineTix.jar'
    & jar --create --file $jar --main-class DistributionPathProbe -C $classes .
    if ($LASTEXITCODE -ne 0) { throw 'Jar failed' }
    Copy-Item $jar $app
    Push-Location $other
    try {
        & java -cp $classes DistributionPathProbe $other D01-classes-working-directory
        if ($LASTEXITCODE -ne 0) { throw 'D01 failed' }
        & java -jar $jar $portable D02-portable-jar
        if ($LASTEXITCODE -ne 0) { throw 'D02 failed' }
        & java -jar (Join-Path $app 'CineTix.jar') $image D03-jpackage-layout-simulation
        if ($LASTEXITCODE -ne 0) { throw 'D03 failed' }
        & java "-Dcinetix.home=$custom" -jar $jar $custom D04-explicit-override
        if ($LASTEXITCODE -ne 0) { throw 'D04 failed' }
    } finally { Pop-Location }
    Write-Host 'SUMMARY | 4 PASS | 0 FAIL | 4 TOTAL (path logic only)'
} finally { Pop-Location; if (Test-Path $work) { Remove-Item $work -Recurse -Force } }
