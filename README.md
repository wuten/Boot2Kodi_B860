# B860 Boot2Kodi（开机辅助启动器）

针对当前设备检查资料制作：

- 机型线索：ZTE B860AV3.2-M_668_1
- Kodi：`org.xbmc.kodi`，版本 21.3
- Kodi 启动 Activity：`org.xbmc.kodi/.Splash`
- 当前系统 HOME：`com.tvlauncher/.MainActivity`
- 保留系统 HOME，不将 Kodi 设为默认桌面

## 功能

1. 接收 Android `BOOT_COMPLETED` 广播。
2. 不在广播回调中直接抢占前台，而是通过 `AlarmManager` 延迟启动。
3. 默认开机 60 秒后启动 Kodi，之后按 25 秒间隔再重试 2 次。
4. Kodi 启动入口固定为本机检查到的 `org.xbmc.kodi/.Splash`。Kodi 官方 Android Manifest 使用独立 Activity 任务模式；本程序将多次启动作为启动失败时的兜底请求。
5. 提供“立即启动 Kodi”和“返回中兴原生桌面”两个遥控器可操作的恢复入口。
6. 保存启动日志到应用私有目录，不需要存储权限、网络权限或 Root。

## 构建

需要 Android Studio（JDK 17）及 Android SDK Platform 35。用 Android Studio 打开本目录 `Boot2Kodi_B860`，等待 Gradle Sync 完成，然后选择：

`Build` → `Build Bundle(s) / APK(s)` → `Build APK(s)`

生成文件：

`app/build/outputs/apk/debug/app-debug.apk`

本项目不依赖第三方 Android 库。

## 安装

Windows PowerShell：

```powershell
# 按实际盒子当前 IP 修改。当前记录中的 IP 是 192.168.50.150
$box = "192.168.50.150:5555"
.\adb.exe connect $box
.\adb.exe -s $box install -r .\app\build\outputs\apk\debug\app-debug.apk

# 打开辅助程序。必须至少手动打开一次，解除 Android 新安装应用的 stopped 状态
.\adb.exe -s $box shell monkey -p com.wt.boot2kodi -c android.intent.category.LAUNCHER 1
```

也可以运行 `scripts\install-only.ps1` 安装已构建 APK。

## 首次设置与验证

1. 安装后，用盒子遥控器在应用列表中打开 **B860 Boot2Kodi**，或者用上面的 ADB 命令打开。
2. 确认“开机后自动启动 Kodi”已开启。
3. 默认延迟 60 秒、额外重试 2 次、间隔 25 秒。先保持默认值。
4. 点击“立即启动 Kodi（测试）”，确认 Kodi 能正常打开。
5. 返回中兴桌面，再重启盒子进行验证。
6. 预期行为：Android 启动完成后约 60 秒进入 Kodi；如果首次启动没有成功，后续两次会再次请求启动。

## 故障恢复

- 遥控器 HOME 键仍应进入原生桌面，因为本程序不修改默认 HOME。
- 如果 Kodi 可操作，使用 Kodi 自身退出功能即可。
- 如果能进入辅助程序，点击“返回中兴原生桌面（故障恢复）”。
- 若 Kodi 未自动启动，打开本程序并点击“刷新状态与日志”，复制日志供排查。
- ADB 手动恢复命令：

```powershell
.\adb.exe -s $box shell monkey -p com.tvlauncher -c android.intent.category.LAUNCHER 1
```

## 重要说明

- 本程序不修改 `/system`、`/vendor`、启动动画、CEC、HDMI 模式、MAC 地址或 Kodi 数据。
- `BOOT_COMPLETED` 只有在应用安装后至少被用户启动一次，才可可靠参与后续开机启动流程；因此首次启动不能省略。
- 这是针对当前检查资料编写的启动辅助程序。实际开机效果仍需在这台 B860 上通过一次完整断电/重启验证。若固件自身禁止第三方应用接收开机广播或启动前台 Activity，日志会帮助判断，届时需要设备侧进一步适配，不能仅凭源码宣称已修复。

## 可选：使用 GitHub Actions 自动构建

项目已附带 `.github/workflows/build-apk.yml`。将整个项目放入自己的 GitHub 仓库并推送到 `main` 或 `master`，或在 Actions 页面手动运行 **Build Boot2Kodi APK**。完成后下载名为 `B860-Boot2Kodi-debug-apk` 的构建产物，其中包含 `app-debug.apk`。然后运行 `scripts\install-only.ps1`。
