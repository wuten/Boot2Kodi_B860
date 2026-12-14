param(
    [string]$Box = "192.168.50.150:5555",
    [string]$AdbPath = "C:\platform-tools\adb.exe"
)
$ErrorActionPreference = 'Stop'
$project = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$gradle = Get-Command gradle.bat -ErrorAction SilentlyContinue
if (-not $gradle) { $gradle = Get-Command gradle -ErrorAction SilentlyContinue }
if (-not $gradle) {
    Write-Host '当前 Windows 未检测到 Gradle。请先用 Android Studio 打开项目目录：' -ForegroundColor Yellow
    Write-Host $project
    Write-Host '等待 Gradle Sync 完成，然后执行 Build -> Build Bundle(s) / APK(s) -> Build APK(s)。'
    Write-Host '构建完成后，再运行 scripts\install-only.ps1。'
    exit 2
}
Push-Location $project
try {
    & $gradle.Source --no-daemon assembleDebug
    if ($LASTEXITCODE -ne 0) { throw 'Gradle 构建失败。' }
} finally { Pop-Location }
& (Join-Path $PSScriptRoot 'install-only.ps1') -Box $Box -AdbPath $AdbPath
