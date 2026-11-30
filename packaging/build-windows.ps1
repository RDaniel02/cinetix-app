param([switch]$PortableOnly)
$ErrorActionPreference = 'Stop'
if ($env:OS -ne 'Windows_NT') { throw 'Jalankan script ini pada Windows x64.' }
if (-not [Environment]::Is64BitOperatingSystem) { throw 'Windows x64 diperlukan.' }
Push-Location (Join-Path $PSScriptRoot '..')
try {
    $root = (Get-Location).Path
    # Do not overwrite an earlier release (which may contain real bookings).
    $out = Join-Path $root ('dist\release-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '-' + [guid]::NewGuid().ToString('N').Substring(0,6))
    $portable = Join-Path $out 'CineTix_Portable'
    $mvn = (Get-Command mvn -ErrorAction Stop).Source
    # Use the same JDK that Maven reports. JAVA_HOME may take precedence over PATH.
    $mavenInfo = & $mvn -version 2>&1 | Out-String
    if ($LASTEXITCODE -ne 0) { throw 'Maven tidak dapat dijalankan.' }
    $mavenInfo = $mavenInfo -replace ([string][char]27 + '\[[0-9;]*m'), ""
    Write-Host $mavenInfo
    $jdk = if ($mavenInfo -match '(?m)runtime:\s*([^\r\n]+)') { $Matches[1].Trim() } else { throw 'Lokasi JDK Maven tidak ditemukan.' }
    $jar = Join-Path $jdk 'bin\jar.exe'
    $jpackage = Join-Path $jdk 'bin\jpackage.exe'
    if (-not (Test-Path $jar)) { throw 'JDK Maven tidak menyediakan jar.exe.' }

    & $mvn -B clean compile
    if ($LASTEXITCODE -ne 0) { throw 'Kompilasi Maven gagal.' }
    $deps = Join-Path $root 'target\windows-deps'
    & $mvn -B org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies '-DincludeScope=runtime' '-DincludeGroupIds=org.openjfx' "-DoutputDirectory=$deps"
    if ($LASTEXITCODE -ne 0) { throw 'Copy JavaFX dependencies gagal.' }
    $jars = @('javafx-base-21.0.2-win.jar','javafx-graphics-21.0.2-win.jar','javafx-controls-21.0.2-win.jar')
    foreach ($name in $jars) {
        if (-not (Test-Path (Join-Path $deps $name))) { throw "Dependency Windows tidak ditemukan: $name" }
    }
    New-Item -ItemType Directory -Path $portable -Force | Out-Null
    foreach ($name in $jars) { Copy-Item (Join-Path $deps $name) $portable }
    # Fold manifest lines at <= 70 ASCII bytes; continuation starts with one space.
    $classPath = 'Class-Path: ' + ($jars -join ' ')
    $manifestLines = @('Manifest-Version: 1.0','Main-Class: bioskop.Main')
    while ($classPath.Length -gt 70) {
        $manifestLines += $classPath.Substring(0,70)
        $classPath = ' ' + $classPath.Substring(70)
    }
    $manifestLines += $classPath
    $manifestPath = Join-Path $root 'target\distribution-manifest.mf'
    [IO.File]::WriteAllText($manifestPath, (($manifestLines -join "`r`n") + "`r`n`r`n"), [Text.Encoding]::ASCII)
    $appJar = Join-Path $portable 'CineTix.jar'
    & $jar --create --file $appJar --manifest $manifestPath -C (Join-Path $root 'target\classes') .
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path $appJar)) { throw 'Pembuatan JAR gagal.' }
    Copy-Item (Join-Path $PSScriptRoot 'CineTix.bat') $portable
    Copy-Item (Join-Path $PSScriptRoot 'README-RUN.txt') $portable
    Write-Host "PORTABLE CREATED (not runtime tested): $portable"

    # jpackage app-image needs no WiX; use only JARs as its input.
    if (-not $PortableOnly) {
        if (-not (Test-Path $jpackage)) { Write-Warning 'jpackage tidak tersedia. Portable tetap tersedia.' }
        else {
            $inputDir = Join-Path $root 'target\jpackage-input'
            New-Item -ItemType Directory -Path $inputDir -Force | Out-Null
            Copy-Item $appJar $inputDir
            foreach ($name in $jars) { Copy-Item (Join-Path $portable $name) $inputDir }
            & $jpackage --type app-image --name CineTix --app-version 1.0.0 --input $inputDir --dest $out --main-jar CineTix.jar --main-class bioskop.Main --add-modules 'java.se,jdk.unsupported,jdk.crypto.ec,jdk.localedata' --java-options '--enable-native-access=ALL-UNNAMED' --java-options '-ea'
            $image = Join-Path $out 'CineTix'
            if ($LASTEXITCODE -eq 0 -and (Test-Path (Join-Path $image 'CineTix.exe')) -and (Test-Path (Join-Path $image 'runtime'))) {
                Copy-Item (Join-Path $PSScriptRoot 'README-RUN.txt') $image
                Write-Host "APP IMAGE CREATED (not runtime tested): $image"
            } else { Write-Warning 'jpackage gagal; gunakan portable setelah runtime test. Jangan kumpulkan app-image parsial.' }
        }
    }
    Write-Host "OUTPUT: $out"
    Write-Host 'Next: close source app, run distributed app, test booking/restart/export offline, then zip entire verified folder.'
} finally { Pop-Location }
