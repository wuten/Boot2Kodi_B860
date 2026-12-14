package com.wt.boot2kodi;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private Switch autoSwitch;
    private EditText delayInput;
    private EditText retryInput;
    private EditText intervalInput;
    private TextView statusView;
    private TextView logsView;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(BootScheduler.PREFS, MODE_PRIVATE);
        buildUi();
        refreshStatus();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(20), dp(24), dp(24));
        scroll.addView(root);

        TextView title = text("B860 Boot2Kodi", 28, true);
        root.addView(title);
        root.addView(text("中兴 B860AV3.2 开机自动进入 Kodi 21.3", 17, false));
        root.addView(text("保留原生桌面和 HOME 键；不修改 HDMI / CEC，不需要 Root。", 15, false));

        statusView = text("正在检查 Kodi…", 16, true);
        statusView.setPadding(0, dp(16), 0, dp(12));
        root.addView(statusView);

        autoSwitch = new Switch(this);
        autoSwitch.setText("开机后自动启动 Kodi");
        autoSwitch.setTextSize(19);
        autoSwitch.setChecked(prefs.getBoolean(BootScheduler.KEY_ENABLED, true));
        autoSwitch.setPadding(0, dp(8), 0, dp(8));
        root.addView(autoSwitch);

        root.addView(text("启动延迟（秒，建议 60）", 16, true));
        delayInput = edit(String.valueOf(prefs.getInt(BootScheduler.KEY_DELAY, 60)));
        root.addView(delayInput);

        root.addView(text("额外重试次数（建议 2）", 16, true));
        retryInput = edit(String.valueOf(prefs.getInt(BootScheduler.KEY_RETRIES, 2)));
        root.addView(retryInput);

        root.addView(text("重试间隔（秒，建议 25）", 16, true));
        intervalInput = edit(String.valueOf(prefs.getInt(BootScheduler.KEY_INTERVAL, 25)));
        root.addView(intervalInput);

        root.addView(button("保存设置", v -> saveSettings()));
        root.addView(button("立即启动 Kodi（测试）", v -> {
            saveSettings();
            launchKodiNow();
        }));
        root.addView(button("返回中兴原生桌面（故障恢复）", v -> openHome()));
        root.addView(button("刷新状态与日志", v -> refreshStatus()));
        root.addView(button("复制运行日志", v -> copyLogs()));

        TextView help = text("使用方法：安装后至少打开本程序一次，保持“开机后自动启动 Kodi”为开启状态。之后重启盒子，程序会等待系统初始化，再启动 Kodi。默认在开机后 60 秒启动，并在后续 25 秒间隔重试两次。", 15, false);
        help.setPadding(0, dp(14), 0, dp(14));
        root.addView(help);

        logsView = text("", 12, false);
        logsView.setTypeface(Typeface.MONOSPACE);
        logsView.setTextIsSelectable(true);
        root.addView(logsView);
        setContentView(scroll);
        autoSwitch.requestFocus();
    }

    private void saveSettings() {
        int delay = parse(delayInput, 60, 15, 300);
        int retries = parse(retryInput, 2, 0, 4);
        int interval = parse(intervalInput, 25, 10, 120);
        boolean enabled = autoSwitch.isChecked();
        prefs.edit()
                .putBoolean(BootScheduler.KEY_ENABLED, enabled)
                .putInt(BootScheduler.KEY_DELAY, delay)
                .putInt(BootScheduler.KEY_RETRIES, retries)
                .putInt(BootScheduler.KEY_INTERVAL, interval)
                .apply();
        if (!enabled) BootScheduler.cancel(this);
        LogStore.write(this, "用户保存设置：enabled=" + enabled + ", delay=" + delay
                + ", retries=" + retries + ", interval=" + interval);
        Toast.makeText(this, "设置已保存", Toast.LENGTH_SHORT).show();
        refreshStatus();
    }

    private void launchKodiNow() {
        try {
            PackageManager pm = getPackageManager();
            Intent launch = pm.getLaunchIntentForPackage("org.xbmc.kodi");
            if (launch == null) {
                launch = new Intent(Intent.ACTION_MAIN);
                launch.addCategory(Intent.CATEGORY_LAUNCHER);
                launch.setClassName("org.xbmc.kodi", "org.xbmc.kodi.Splash");
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(launch);
            LogStore.write(this, "用户点击立即启动 Kodi：请求已发出。");
        } catch (Exception e) {
            LogStore.write(this, "手动启动 Kodi 失败：" + e.getClass().getSimpleName() + ": " + e.getMessage());
            Toast.makeText(this, "启动失败，查看日志", Toast.LENGTH_LONG).show();
        }
    }

    private void openHome() {
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(home);
            LogStore.write(this, "用户请求返回系统 HOME 桌面。");
        } catch (Exception e) {
            LogStore.write(this, "打开 HOME 失败：" + e.getMessage());
        }
    }

    private void refreshStatus() {
        boolean kodiInstalled = getPackageManager().getLaunchIntentForPackage("org.xbmc.kodi") != null;
        boolean enabled = prefs.getBoolean(BootScheduler.KEY_ENABLED, true);
        statusView.setText("Kodi：" + (kodiInstalled ? "已检测到（21.3 应用包）" : "未检测到，请先安装 Kodi")
                + "\n开机自动启动：" + (enabled ? "已开启" : "已关闭")
                + "\n设备：" + android.os.Build.MODEL + " / Android API " + android.os.Build.VERSION.SDK_INT);
        logsView.setText("\n—— 最近运行日志 ——\n" + LogStore.readTail(this, 80));
    }

    private void copyLogs() {
        String value = LogStore.readTail(this, 300);
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Boot2Kodi log", value));
            Toast.makeText(this, "日志已复制", Toast.LENGTH_SHORT).show();
        }
    }

    private EditText edit(String value) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(19);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        input.setText(value);
        input.setSelectAllOnFocus(true);
        input.setPadding(dp(12), dp(6), dp(12), dp(6));
        input.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
        return input;
    }

    private Button button(String label, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(17);
        button.setAllCaps(false);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58));
        lp.topMargin = dp(8);
        button.setLayoutParams(lp);
        return button;
    }

    private TextView text(String value, int size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setPadding(0, dp(4), 0, dp(4));
        return view;
    }

    private int parse(EditText field, int fallback, int min, int max) {
        try {
            int value = Integer.parseInt(field.getText().toString().trim());
            return Math.max(min, Math.min(max, value));
        } catch (Exception e) {
            return fallback;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
