package com.shshahank.muteora;

import android.util.Log;

/** Writes developer diagnostics to Logcat only. */
final class DebugLog {
    private DebugLog() {}

    static void log(String level, String component, String event, String details) {
        int priority = "E".equals(level) ? Log.ERROR : "W".equals(level) ? Log.WARN : Log.INFO;
        Log.println(priority, "Muteora/" + component,
                event + (details == null || details.isEmpty() ? "" : " " + details));
    }
}
