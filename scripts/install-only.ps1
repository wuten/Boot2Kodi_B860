param(
    [string]$Box = "192.168.50.150:5555",
    [string]$AdbPath = "",
    [string]$ApkPath = ""
)
$ErrorActionPreference = 'Stop'
if (-not $AdbPath) {
    $candidates = @(
        (Join-Path $PSScriptRoot '..\..\..\adb.exe'),
        'C:\platform-tools\adb.exe'
    )
    foreach ($candidate in $candidates) { if (Test-Path $candidate) { $AdbPath = (Resolve-Path $candidate).Path; break } }
    if (-not $AdbPath) {
        $cmd = Get-Command adb.exe -ErrorAction SilentlyContinue
        if ($cmd) { $AdbPath = $cmd.Source }
    }
}
if (-not $AdbPath -or -not (Test-Path $AdbPath)) { throw '找不到 adb.exe，请通过 -AdbPath 指定，例如 C:\platform-tools\adb.exe' }
if (-not $ApkPath) { $ApkPath = Join-Path $PSScriptRoot '..\app\build\outputs\apk\debug\app-debug.apk' }
$ApkPath = [System.IO.Path]::GetFullPath($ApkPath)
if (-not (Test-Path $ApkPath)) { throw "APK 不存在：$ApkPath。请先用 Android Studio 构建 APK。" }
& $AdbPath connect $Box
& $AdbPath -s $Box wait-for-device
& $AdbPath -s $Box install -r $ApkPath
if ($LASTEXITCODE -ne 0) { throw 'ADB 安装失败。' }
Write-Host '安装完成。现在首次打开辅助程序：'
& $AdbPath -s $Box shell monkey -p com.wt.boot2kodi -c android.intent.category.LAUNCHER 1
