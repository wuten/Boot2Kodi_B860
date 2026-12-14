package com.wt.boot2kodi;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

public class LaunchKodiActivity extends Activity {
    static final String EXTRA_ATTEMPT = "attempt";
    static final String EXTRA_REASON = "reason";
    private static final String KODI_PACKAGE = "org.xbmc.kodi";
    private boolean launchQueued = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        // Keep this proxy activity visually transparent. It is started by the
        // system-delivered AlarmManager PendingIntent, then hands off to Kodi.
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (launchQueued) return;
        launchQueued = true;
        // Wait until this activity is resumed so the Kodi hand-off is initiated
        // from a foreground activity, not directly from a background receiver.
        new Handler(Looper.getMainLooper()).postDelayed(this::launchKodi, 250);
    }

    private void launchKodi() {
        int attempt = getIntent() == null ? 0 : getIntent().getIntExtra(EXTRA_ATTEMPT, 0);
        String reason = getIntent() == null ? "unknown" : getIntent().getStringExtra(EXTRA_REASON);
        LogStore.write(this, "启动器执行：attempt=" + attempt + ", reason=" + reason);
        try {
            PackageManager pm = getPackageManager();
            Intent launch = pm.getLaunchIntentForPackage(KODI_PACKAGE);
            if (launch == null) {
                // The precheck archive confirmed this exact launcher activity on the B860.
                launch = new Intent(Intent.ACTION_MAIN);
                launch.addCategory(Intent.CATEGORY_LAUNCHER);
                launch.setClassName(KODI_PACKAGE, "org.xbmc.kodi.Splash");
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(launch);
            LogStore.write(this, "已向 Kodi 发出启动请求：" + launch.getComponent());
        } catch (SecurityException e) {
            LogStore.write(this, "系统拒绝启动 Kodi：" + e.getMessage());
        } catch (Exception e) {
            LogStore.write(this, "启动 Kodi 异常：" + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        finish();
        overridePendingTransition(0, 0);
    }
}
