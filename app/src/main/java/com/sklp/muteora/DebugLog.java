package com.sklp.muteora;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Opt-in, bounded diagnostic log. File operations run on one background thread. */
final class DebugLog {
    static final String KEY_ENABLED = "diagnostics_enabled";
    private static final String FILE_NAME = "diagnostics.log";
    private static final String OLD_FILE_NAME = "diagnostics.log.1";
    private static final int MAX_BYTES = 128 * 1024;
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Object TIME_LOCK = new Object();
    private static final SimpleDateFormat TIME = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT);

    private DebugLog() {}

    static boolean isEnabled(Context context) {
        return preferences(context).getBoolean(KEY_ENABLED, false);
    }

    static void log(Context context, String level, String component, String event, String details) {
        try {
            if (!isEnabled(context)) return;
            String line;
            synchronized (TIME_LOCK) {
                line = TIME.format(new Date()) + " " + level + "/" + component + " " + event
                        + (details == null || details.isEmpty() ? "" : " " + details);
            }
            int priority = "E".equals(level) ? Log.ERROR : "W".equals(level) ? Log.WARN : Log.INFO;
            Log.println(priority, "Muteora/" + component, event + (details == null ? "" : " " + details));
            File file = new File(context.getFilesDir(), FILE_NAME);
            WRITER.execute(() -> append(file, line + "\n"));
        } catch (Exception e) {
            Log.w("Muteora/DebugLog", "Could not record diagnostic event", e);
        }
    }

    static void read(Context context, Consumer callback) {
        File file = new File(context.getFilesDir(), FILE_NAME);
        File old = new File(context.getFilesDir(), OLD_FILE_NAME);
        WRITER.execute(() -> {
            StringBuilder out = new StringBuilder();
            try {
                if (old.exists()) out.append(readFile(old));
                if (file.exists()) out.append(readFile(file));
            } catch (Exception ignored) { }
            String result = out.toString();
            MAIN.post(() -> callback.accept(result));
        });
    }

    static void clear(Context context, Runnable callback) {
        File file = new File(context.getFilesDir(), FILE_NAME);
        File old = new File(context.getFilesDir(), OLD_FILE_NAME);
        WRITER.execute(() -> {
            try { if (file.exists()) file.delete(); } catch (Exception ignored) { }
            try { if (old.exists()) old.delete(); } catch (Exception ignored) { }
            if (callback != null) MAIN.post(callback);
        });
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(Muter.PREFS, Context.MODE_PRIVATE);
    }

    private static void append(File file, String text) {
        try {
            byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            if (file.length() + bytes.length > MAX_BYTES) {
                File old = new File(file.getParentFile(), OLD_FILE_NAME);
                if (old.exists()) old.delete();
                if (file.exists()) file.renameTo(old);
            }
            try (FileOutputStream stream = new FileOutputStream(file, true)) {
                stream.write(bytes);
            }
        } catch (Exception e) {
            Log.w("Muteora/DebugLog", "Could not write diagnostic log", e);
        }
    }

    private static String readFile(File file) throws Exception {
        try (FileInputStream stream = new FileInputStream(file)) {
            byte[] bytes = new byte[(int) Math.min(file.length(), MAX_BYTES)];
            int size = stream.read(bytes);
            return size <= 0 ? "" : new String(bytes, 0, size, StandardCharsets.UTF_8);
        }
    }

    interface Consumer { void accept(String value); }
}
