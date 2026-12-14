package com.wt.boot2kodi;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

final class LogStore {
    private static final String FILE_NAME = "boot2kodi.log";
    private static final Object LOCK = new Object();

    private LogStore() {}

    static void write(Context context, String message) {
        synchronized (LOCK) {
            File file = new File(context.getFilesDir(), FILE_NAME);
            String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
            try (FileWriter writer = new FileWriter(file, true)) {
                writer.write(stamp + "  " + message + "\n");
            } catch (Exception ignored) {
                android.util.Log.e("Boot2Kodi", "Cannot write log", ignored);
            }
        }
        android.util.Log.i("Boot2Kodi", message);
    }

    static String readTail(Context context, int maxLines) {
        File file = new File(context.getFilesDir(), FILE_NAME);
        if (!file.exists()) return "尚无运行日志。";
        ArrayDeque<String> lines = new ArrayDeque<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (lines.size() == maxLines) lines.removeFirst();
                lines.addLast(line);
            }
        } catch (Exception e) {
            return "读取日志失败：" + e.getMessage();
        }
        StringBuilder out = new StringBuilder();
        for (String line : lines) out.append(line).append('\n');
        return out.length() == 0 ? "尚无运行日志。" : out.toString();
    }
}
