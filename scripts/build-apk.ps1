$ErrorActionPreference = 'Stop'
$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$javaCandidates = @(
    $env:JAVA_HOME,
    'C:\Program Files\Android\Android Studio1\jbr',
    'C:\Program Files\Android\Android Studio\jbr'
)
$javaRoot = $javaCandidates | Where-Object { $_ -and (Test-Path -LiteralPath (Join-Path $_ 'bin\java.exe')) } | Select-Object -First 1
if (-not $javaRoot) { throw 'Install JDK 21+ or set JAVA_HOME to the Android Studio jbr folder.' }
$env:JAVA_HOME = $javaRoot
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
Push-Location $projectRoot
try {
    if (-not (Test-Path -LiteralPath 'solar-system\node_modules\.bin\vite.cmd')) {
        npm.cmd ci --prefix solar-system --no-audit --no-fund
        if ($LASTEXITCODE) { throw 'Dependency installation failed.' }
    }
    node scripts\prepare-assets.mjs
    if ($LASTEXITCODE) { throw 'Asset preparation failed.' }
    npm.cmd run build --prefix solar-system
    if ($LASTEXITCODE) { throw 'Scene build failed.' }
    node scripts\generate-webots.mjs
    if ($LASTEXITCODE) { throw 'Webots world generation failed.' }
    Push-Location android
    try {
        .\gradlew.bat :explorer:assembleRelease --console=plain
        if ($LASTEXITCODE) { throw 'APK build failed.' }
    } finally { Pop-Location }
    New-Item -ItemType Directory -Path delivery -Force | Out-Null
    Copy-Item -LiteralPath 'android\explorer\build\outputs\apk\release\explorer-release.apk' -Destination 'delivery\Solar-System-AR.apk' -Force
    Get-FileHash -LiteralPath 'delivery\Solar-System-AR.apk' -Algorithm SHA256 |
        Format-List Algorithm,Hash,Path
} finally { Pop-Location }
