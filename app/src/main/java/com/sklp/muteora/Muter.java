package com.sklp.muteora;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;

/** Mutes/unmutes the media stream and remembers if WE muted it (so a crash can't leave the phone silent). */
final class Muter {
    static final String PREFS = "muteora";
    private static final String KEY_MUTED = "muted_by_app";
    private static boolean muted = false;

    static synchronized void set(Context c, boolean mute) {
        if (mute == muted) return;
        AudioManager a = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        try {
            a.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                    mute ? AudioManager.ADJUST_MUTE : AudioManager.ADJUST_UNMUTE, 0);
        } catch (SecurityException e) {
            return;
        }
        muted = mute;
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putBoolean(KEY_MUTED, mute).apply();
    }

    /** If the process died while muted, undo it on the next start. */
    static synchronized void recover(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (p.getBoolean(KEY_MUTED, false)) {
            muted = true;
            set(c, false);
        }
    }
}
