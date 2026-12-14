package com.wt.boot2kodi;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

final class BootScheduler {
    static final String PREFS = "boot2kodi_prefs";
    static final String KEY_ENABLED = "auto_start";
    static final String KEY_DELAY = "delay_seconds";
    static final String KEY_RETRIES = "retry_count";
    static final String KEY_INTERVAL = "retry_interval_seconds";

    private static final int REQUEST_BASE = 8200;

    private BootScheduler() {}

    static void schedule(Context context, String reason) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_ENABLED, true)) {
            LogStore.write(context, "自动启动已关闭；忽略调度。reason=" + reason);
            return;
        }

        int delay = clamp(prefs.getInt(KEY_DELAY, 60), 15, 300);
        int retries = clamp(prefs.getInt(KEY_RETRIES, 2), 0, 4);
        int interval = clamp(prefs.getInt(KEY_INTERVAL, 25), 10, 120);
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) {
            LogStore.write(context, "AlarmManager 不可用，无法安排 Kodi 启动。");
            return;
        }

        long now = System.currentTimeMillis();
        for (int i = 0; i <= retries; i++) {
            int attempt = i + 1;
            Intent intent = new Intent(context, LaunchKodiActivity.class);
            intent.putExtra(LaunchKodiActivity.EXTRA_ATTEMPT, attempt);
            intent.putExtra(LaunchKodiActivity.EXTRA_REASON, reason);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);

            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent operation = PendingIntent.getActivity(context, REQUEST_BASE + i, intent, flags);
            long triggerAt = now + (delay + (long) i * interval) * 1000L;
            try {
                // The alarm is delivered by Android. Its activity PendingIntent is used
                // to cross background-activity-start restrictions without changing HOME.
                alarm.setExact(AlarmManager.RTC_WAKEUP, triggerAt, operation);
                LogStore.write(context, "已安排 Kodi 启动：第" + attempt + "次，约" + (delay + i * interval)
                        + "秒后。reason=" + reason);
            } catch (SecurityException e) {
                LogStore.write(context, "精确闹钟被系统拒绝，改用普通闹钟：" + e.getMessage());
                alarm.set(AlarmManager.RTC_WAKEUP, triggerAt, operation);
            } catch (Exception e) {
                LogStore.write(context, "安排第" + attempt + "次启动失败：" + e.getClass().getSimpleName()
                        + ": " + e.getMessage());
            }
        }
    }

    static void cancel(Context context) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) return;
        for (int i = 0; i < 5; i++) {
            Intent intent = new Intent(context, LaunchKodiActivity.class);
            int flags = PendingIntent.FLAG_NO_CREATE;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(context, REQUEST_BASE + i, intent, flags);
            if (pi != null) {
                alarm.cancel(pi);
                pi.cancel();
            }
        }
        LogStore.write(context, "已取消所有待执行的 Kodi 启动闹钟。");
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
