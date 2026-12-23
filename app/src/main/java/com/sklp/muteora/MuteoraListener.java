package com.sklp.muteora;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.SystemClock;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.List;
import java.util.Locale;

/**
 * Event-driven: the system keeps this service bound and calls us only when
 * Spotify's track/ad changes. No polling, no wake locks, no foreground service.
 */
public class MuteoraListener extends NotificationListenerService {
    static final String KEY_NOTIF = "show_notification";
    private static final String CH = "status";
    private static final String METADATA_KEY_ADVERTISEMENT = "android.media.metadata.ADVERTISEMENT";
    private static final int NID = 1;
    private static final int CONTENT_UNKNOWN = 0;
    private static final int CONTENT_AD = 1;
    private static final int CONTENT_NORMAL = 2;

    private static final String[] SPOTIFY = {"com.spotify.music", "com.spotify.lite"};

    // "Advertisement" in common Spotify UI languages (matched as a prefix, lower-case)
    private static final String[] AD_WORDS = {
            "advertisement", "advertisment", "anuncio", "anúncio", "publicité", "publicite",
            "werbung", "pubblicità", "pubblicita", "reklam", "reclam", "annons", "annonce",
            "mainos", "hirdetés", "anunț", "reklāma", "reklaam", "iklan", "quảng cáo",
            "реклама", "広告", "광고", "广告", "廣告", "إعلان", "विज्ञापन", "διαφήμιση", "โฆษณา"
    };

    private MediaSessionManager msm;
    private ComponentName me;
    private MediaController spotify;
    private String lastKey = "";
    private String status = "Waiting for Spotify";
    private long metadataCallbackAt;
    private int contentClass = CONTENT_UNKNOWN;
    private int playbackState = PlaybackState.STATE_NONE;

    private final MediaController.Callback cb = new MediaController.Callback() {
        @Override
        public void onMetadataChanged(MediaMetadata m) {
            metadataCallbackAt = SystemClock.elapsedRealtime();
            DebugLog.log("I", "Metadata", "callback", "metadata=" + (m != null));
            evaluate(m);
        }

        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            handlePlaybackState(state, SystemClock.elapsedRealtime());
        }

        @Override
        public void onSessionDestroyed() {
            DebugLog.log("W", "Session", "destroyed", "");
            refreshSessions();
        }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener =
            list -> attach(list);

    private final SharedPreferences.OnSharedPreferenceChangeListener prefsListener =
            (p, k) -> { if (KEY_NOTIF.equals(k)) postStatus(); };

    @Override
    public void onListenerConnected() {
        DebugLog.log("I", "Service", "listener_connected", "");
        SharedPreferences prefs = getSharedPreferences(Muter.PREFS, MODE_PRIVATE);
        prefs.unregisterOnSharedPreferenceChangeListener(prefsListener);
        prefs.registerOnSharedPreferenceChangeListener(prefsListener);
        Muter.recover(this);
        msm = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
        me = new ComponentName(this, MuteoraListener.class);
        try {
            if (msm == null) {
                DebugLog.log("E", "Session", "discovery_failed", "reason=manager_unavailable");
                postStatus();
                return;
            }
            msm.removeOnActiveSessionsChangedListener(sessionsListener);
            msm.addOnActiveSessionsChangedListener(sessionsListener, me);
            attach(msm.getActiveSessions(me));
        } catch (RuntimeException e) {
            DebugLog.log("E", "Session", "discovery_failed", "exception=" + e);
        }
        postStatus();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        DebugLog.log("I", "Service", "created", "");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        DebugLog.log("I", "Service", "started", "startId=" + startId + " flags=" + flags);
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    public void onListenerDisconnected() {
        DebugLog.log("W", "Service", "listener_disconnected", "");
        cleanupMonitoring();
        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).cancel(NID);
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                requestRebind(new ComponentName(this, MuteoraListener.class));
                DebugLog.log("I", "Service", "rebind_requested", "");
            } catch (Exception e) {
                DebugLog.log("E", "Service", "rebind_failed", "exception=" + e);
            }
        }
    }

    @Override
    public void onDestroy() {
        DebugLog.log("W", "Service", "destroyed", "");
        cleanupMonitoring();
        super.onDestroy();
    }

    private void cleanupMonitoring() {
        if (msm != null) {
            try { msm.removeOnActiveSessionsChangedListener(sessionsListener); }
            catch (RuntimeException ignored) { }
        }
        getSharedPreferences(Muter.PREFS, MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(prefsListener);
        detach();
        msm = null;
        me = null;
    }

    /**
     * Safety net: if Spotify's player session was missed at connect time, re-check the
     * moment Spotify posts its player notification. Only the app's package name is
     * inspected, never the notification's content.
     */
    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (spotify == null && msm != null && sbn != null && isSpotify(sbn.getPackageName())) {
            DebugLog.log("I", "Session", "spotify_notification_seen", "refreshing=true");
            refreshSessions();
        }
    }

    private void refreshSessions() {
        try { attach(msm.getActiveSessions(me)); }
        catch (Exception e) { DebugLog.log("E", "Session", "refresh_failed", "exception=" + e); }
    }

    private void attach(List<MediaController> list) {
        MediaController found = null;
        if (list != null) {
            for (MediaController c : list) {
                if (isSpotify(c.getPackageName())) { found = c; break; }
            }
        }
        if (found == null) {
            boolean wasAttached = spotify != null;
            detach();
            if (wasAttached) DebugLog.log("I", "Session", "detached", "reason=not_found");
            setStatus("Waiting for Spotify");
            return;
        }
        if (spotify != null && spotify.getSessionToken().equals(found.getSessionToken())) return;
        boolean reconnect = spotify != null;
        DebugLog.log("I", "Session", "discovered", "package=" + found.getPackageName());
        if (spotify != null) {
            spotify.unregisterCallback(cb);
            DebugLog.log("I", "Session", "detached", "reason=replaced");
        }
        contentClass = CONTENT_UNKNOWN;
        playbackState = PlaybackState.STATE_NONE;
        lastKey = "";
        spotify = found;
        spotify.registerCallback(cb);
        DebugLog.log("I", "Session", reconnect ? "reconnected" : "attached", "package=" + found.getPackageName());
        metadataCallbackAt = SystemClock.elapsedRealtime();
        DebugLog.log("I", "Metadata", "initial_snapshot", "metadata=" + (spotify.getMetadata() != null));
        evaluate(spotify.getMetadata());
        PlaybackState currentPlayback = spotify.getPlaybackState();
        if (currentPlayback != null) handlePlaybackState(currentPlayback, SystemClock.elapsedRealtime());
    }

    private void detach() {
        if (spotify != null) {
            spotify.unregisterCallback(cb);
            spotify = null;
            DebugLog.log("I", "Session", "detached", "reason=cleanup");
        }
        lastKey = "";
        contentClass = CONTENT_UNKNOWN;
        playbackState = PlaybackState.STATE_NONE;
        Muter.set(this, false);
    }

    private static boolean isSpotify(String pkg) {
        for (String s : SPOTIFY) if (s.equals(pkg)) return true;
        return false;
    }

    private void evaluate(MediaMetadata m) {
        if (m == null) {
            DebugLog.log("W", "Metadata", "ignored", "reason=null_metadata");
            return;
        }
        boolean advertisementFlagPresent = m.containsKey(METADATA_KEY_ADVERTISEMENT);
        long advertisementFlagValue = advertisementFlagPresent ? m.getLong(METADATA_KEY_ADVERTISEMENT) : 0;
        String advertisementFlagDetails = "advertisement_flag_present=" + advertisementFlagPresent
                + (advertisementFlagPresent ? " advertisement_flag_value=" + advertisementFlagValue : "");
        String id = str(m, MediaMetadata.METADATA_KEY_MEDIA_ID);
        String title = str(m, MediaMetadata.METADATA_KEY_TITLE);
        String artist = str(m, MediaMetadata.METADATA_KEY_ARTIST);
        String subtitle = str(m, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
        String albumArtist = str(m, MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
        String album = str(m, MediaMetadata.METADATA_KEY_ALBUM);

        String key = id + "|" + title + "|" + artist + "|" + subtitle + "|" + albumArtist + "|" + album
                + "|advertisement_flag_present=" + advertisementFlagPresent
                + "|advertisement_flag_value=" + (advertisementFlagPresent ? advertisementFlagValue : "unknown");
        boolean hasId = !id.isEmpty(), hasTitle = !title.isEmpty(), hasArtist = !artist.isEmpty();
        if (key.equals(lastKey)) {
            DebugLog.log("I", "Metadata", "duplicate_ignored",
                    "id=" + hasId + " title=" + hasTitle + " artist=" + hasArtist);
            return;   // nothing changed -> do no work
        }
        lastKey = key;

        String reason = advertisementFlagPresent && advertisementFlagValue != 0 ? "advertisement_flag"
                : id.startsWith("spotify:ad") || id.contains(":ad:") ? "media_id"
                : startsAd(artist) ? "artist_prefix" : startsAd(subtitle) ? "subtitle_prefix"
                : startsAd(albumArtist) ? "album_artist_prefix" : startsAd(album) ? "album_prefix"
                : "no_ad_rule_matched";
        boolean ad = !"no_ad_rule_matched".equals(reason);
        DebugLog.log("I", "Metadata", "advertisement_flag", advertisementFlagDetails);
        int previousClass = contentClass;
        contentClass = ad ? CONTENT_AD : CONTENT_NORMAL;
        DebugLog.log("I", "Metadata", "content_classification",
                "previous=" + contentName(previousClass) + " current=" + contentName(contentClass)
                        + " reason=" + reason + " playback=" + playbackName(playbackState));
        DebugLog.log("I", "Metadata", "classified",
                "ad=" + ad + " reason=" + reason + " id=" + hasId + " title=" + hasTitle
                        + " artist=" + hasArtist + " subtitle=" + !subtitle.isEmpty()
                        + " albumArtist=" + !albumArtist.isEmpty() + " album=" + !album.isEmpty()
                        + " callbackToDetectionMs=" + Math.max(0, SystemClock.elapsedRealtime() - metadataCallbackAt));

        if (!ad) {
            DebugLog.log("I", "Playback", "normal_music_detected",
                    "previous=" + contentName(previousClass) + " action=restore_immediately");
            DebugLog.log("I", "Playback", "audio_decision",
                    "source=metadata reason=normal_music_detected action=unmute");
            Muter.set(this, false, metadataCallbackAt);
        } else {
            applyPlaybackDecision("metadata", metadataCallbackAt);
        }
        setStatus(ad ? "Ad playing - muted" : "Spotify playing");
    }

    private void handlePlaybackState(PlaybackState state, long callbackAt) {
        int previous = playbackState;
        playbackState = state == null ? PlaybackState.STATE_NONE : state.getState();
        DebugLog.log("I", "Playback", "state_changed",
                "previous=" + playbackName(previous) + " current=" + playbackName(playbackState)
                        + " content=" + contentName(contentClass));
        if ((previous == PlaybackState.STATE_PAUSED || previous == PlaybackState.STATE_BUFFERING)
                && playbackState == PlaybackState.STATE_PLAYING && contentClass == CONTENT_AD) {
            DebugLog.log("I", "Playback", "advertisement_resumed",
                    "previous=" + playbackName(previous) + " action=mute");
        }
        applyPlaybackDecision("playback_state", callbackAt);
    }

    private void applyPlaybackDecision(String source, long callbackAt) {
        String reason;
        Boolean mute = null;
        if (contentClass == CONTENT_AD) {
            if (playbackState == PlaybackState.STATE_PLAYING) {
                mute = true;
                reason = "ad_playing";
            } else if (playbackState == PlaybackState.STATE_PAUSED) {
                mute = false;
                reason = "ad_paused_restore_audio";
            } else if (playbackState == PlaybackState.STATE_BUFFERING) {
                mute = true;
                reason = "ad_buffering_mute_early";
            } else if (playbackState == PlaybackState.STATE_STOPPED) {
                mute = false;
                reason = "ad_stopped_restore_audio";
            } else {
                reason = playbackState == PlaybackState.STATE_BUFFERING
                        ? "buffering_preserve_audio_state" : "unknown_playback_state_no_change";
            }
        } else if (contentClass == CONTENT_NORMAL && playbackState == PlaybackState.STATE_PLAYING) {
            mute = false;
            reason = "normal_music_playing";
        } else if (contentClass == CONTENT_NORMAL) {
            reason = playbackState == PlaybackState.STATE_BUFFERING
                    ? "normal_buffering_preserve_audio_state" : "normal_not_playing_no_change";
        } else {
            reason = "unknown_content_no_change";
        }

        DebugLog.log("I", "Playback", "audio_decision",
                "source=" + source + " reason=" + reason + " content=" + contentName(contentClass)
                        + " state=" + playbackName(playbackState)
                        + " action=" + (mute == null ? "none" : mute ? "mute" : "unmute"));
        if (mute != null) Muter.set(this, mute, callbackAt);
    }

    private static String contentName(int content) {
        if (content == CONTENT_AD) return "AD";
        if (content == CONTENT_NORMAL) return "NORMAL";
        return "UNKNOWN";
    }

    private static String playbackName(int state) {
        if (state == PlaybackState.STATE_PLAYING) return "PLAYING";
        if (state == PlaybackState.STATE_PAUSED) return "PAUSED";
        if (state == PlaybackState.STATE_BUFFERING) return "BUFFERING";
        if (state == PlaybackState.STATE_STOPPED) return "STOPPED";
        if (state == PlaybackState.STATE_NONE) return "NONE";
        return "OTHER_" + state;
    }

    private static String str(MediaMetadata m, String k) {
        String s = m.getString(k);
        return s == null ? "" : s;
    }

    private static boolean startsAd(String s) {
        String l = s.toLowerCase(Locale.ROOT);
        for (String w : AD_WORDS) if (l.startsWith(w)) return true;
        return false;
    }

    private void setStatus(String s) {
        if (s.equals(status)) return;
        status = s;
        postStatus();
    }

    @SuppressWarnings("deprecation")
    private void postStatus() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        boolean show = getSharedPreferences(Muter.PREFS, MODE_PRIVATE).getBoolean(KEY_NOTIF, true);
        if (!show) { nm.cancel(NID); return; }

        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CH, "Muteora status", NotificationManager.IMPORTANCE_LOW));
            b = new Notification.Builder(this, CH);
        } else {
            b = new Notification.Builder(this).setPriority(Notification.PRIORITY_LOW);
        }
        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        b.setContentTitle("Muteora")
                .setContentText(status)
                .setSmallIcon(R.drawable.ic_stat_block)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false);
        nm.notify(NID, b.build());
    }
}
