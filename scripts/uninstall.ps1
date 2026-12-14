param(
    [string]$Box = "192.168.50.150:5555",
    [string]$AdbPath = "C:\platform-tools\adb.exe"
)
$ErrorActionPreference = 'Stop'
& $AdbPath connect $Box
& $AdbPath -s $Box uninstall com.wt.boot2kodi
