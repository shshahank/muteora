package com.shshahank.muteora;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;

/** Mutes/unmutes the media stream and remembers if WE muted it (so a crash can't leave the phone silent). */
final class Muter {
    static final String PREFS = "muteora";
    private static final String KEY_MUTED = "muted_by_app";
    private static boolean muted = false;

    static synchronized boolean isMutedByApp(Context c) {
        return muted || c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_MUTED, false);
    }

    static synchronized void set(Context c, boolean mute) {
        set(c, mute, 0);
    }

    static synchronized void set(Context c, boolean mute, long eventAt) {
        boolean previous = muted;
        DebugLog.log("I", "Audio", mute ? "mute_requested" : "unmute_requested",
                "internalBefore=" + previous + " internalAfter=" + mute
                        + elapsed(eventAt, "callbackToMuteRequestMs"));

        AudioManager a = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (!mute && !muted) {
            logAudioState(c, "operation_skipped", "reason=not_muted_by_muteora");
            return;
        }
        Boolean actualBefore = readStreamMuted(a, c, "before");
        if (mute && Boolean.TRUE.equals(actualBefore)) {
            logAudioState(c, "operation_skipped", "reason=already_muted", actualBefore);
            return;
        }
        if (!mute && Boolean.FALSE.equals(actualBefore)) {
            // The stream is already audible, so clear our stale ownership without another audio call.
            saveMutedState(c, false);
            logAudioState(c, "operation_skipped", "reason=already_unmuted", actualBefore);
            return;
        }

        long audioCallAt = 0;
        try {
            // actualBefore is the state read immediately above; do not query it again
            // before issuing the latency-sensitive operation.
            DebugLog.log("I", "Audio", "operation_before",
                    "internal=" + muted + " streamMuted=" + actualBefore);
            audioCallAt = android.os.SystemClock.elapsedRealtime();
            a.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                    mute ? AudioManager.ADJUST_MUTE : AudioManager.ADJUST_UNMUTE, 0);
        } catch (RuntimeException e) {
            long callDuration = audioCallAt == 0 ? 0 : android.os.SystemClock.elapsedRealtime() - audioCallAt;
            DebugLog.log("E", "Audio", "operation_failed", "exception=" + e
                    + " audioCallDurationMs=" + callDuration
                    + elapsed(eventAt, "callbackToAudioCallFailureMs"));
            logAudioState(c, "operation_after", "callReturned=false audioCallDurationMs=" + callDuration);
            return;
        }
        long callDuration = android.os.SystemClock.elapsedRealtime() - audioCallAt;
        DebugLog.log("I", "Audio", "stream_adjust_returned",
                "direction=" + (mute ? "mute" : "unmute") + " audioCallDurationMs=" + callDuration
                        + elapsedAt(eventAt, audioCallAt, "callbackToAudioCallStartMs")
                        + elapsed(eventAt, "callbackToAudioCallReturnMs"));

        Boolean actualAfter = readStreamMuted(a, c, "after");
        if (actualAfter != null && actualAfter != mute) {
            DebugLog.log("E", "Audio", "operation_failed",
                    "reason=stream_state_not_applied requestedMuted=" + mute + " actualMuted=" + actualAfter
                            + " audioCallDurationMs=" + callDuration);
            logAudioState(c, "operation_after", "callReturned=true stateApplied=false audioCallDurationMs=" + callDuration, actualAfter);
            return;
        }
        saveMutedState(c, mute);
        logAudioState(c, "operation_after", "callReturned=true internal=" + muted
                + " audioCallDurationMs=" + callDuration
                + elapsed(eventAt, "callbackToAudioCallReturnMs"), actualAfter);
    }

    /** If the process died while muted, undo it on the next start. */
    static synchronized void recover(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        DebugLog.log("I", "Audio", "recovery_checked", "persistedMute=" + p.getBoolean(KEY_MUTED, false));
        if (p.getBoolean(KEY_MUTED, false)) {
            muted = true;
            set(c, false);
        }
    }

    private static void logAudioState(Context c, String event, String extra) {
        logAudioState(c, event, extra, null);
    }

    private static void logAudioState(Context c, String event, String extra, Boolean knownMuted) {
        try {
            AudioManager a = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            DebugLog.log("I", "Audio", event,
                    "internal=" + muted + " streamMuted=" + (knownMuted == null
                            ? a.isStreamMute(AudioManager.STREAM_MUSIC) : knownMuted)
                            + " volume=" + a.getStreamVolume(AudioManager.STREAM_MUSIC)
                            + " maxVolume=" + a.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                            + (extra.isEmpty() ? "" : " " + extra));
        } catch (RuntimeException e) {
            DebugLog.log("E", "Audio", "state_read_failed", "exception=" + e);
        }
    }

    private static Boolean readStreamMuted(AudioManager audio, Context c, String when) {
        try {
            return audio.isStreamMute(AudioManager.STREAM_MUSIC);
        } catch (RuntimeException e) {
            DebugLog.log("E", "Audio", "state_read_failed", "when=" + when + " exception=" + e);
            return null;
        }
    }

    private static void saveMutedState(Context c, boolean value) {
        muted = value;
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putBoolean(KEY_MUTED, value).apply();
    }

    private static String elapsed(long start, String label) {
        return start == 0 ? "" : " " + label + "="
                + Math.max(0, android.os.SystemClock.elapsedRealtime() - start);
    }

    private static String elapsedAt(long start, long end, String label) {
        return start == 0 ? "" : " " + label + "=" + Math.max(0, end - start);
    }
}
