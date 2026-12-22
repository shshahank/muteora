# Muteora agent handoff

## Current architecture

Muteora is a small Java Android app with no third-party runtime dependencies. `MuteoraListener` is an event-driven `NotificationListenerService`; it discovers Spotify media sessions and observes metadata and playback-state callbacks on the selected `MediaController`. Metadata sets the content classification (`AD`, `NORMAL`, or `UNKNOWN`); playback state drives pause/resume behavior. `Muter` is the only class that changes `STREAM_MUSIC` mute state. `MainActivity` provides the single programmatic settings screen.

Diagnostic logging is implemented in `DebugLog`. It is off by default, uses a single background executor for file operations, writes to the app's private `files/diagnostics.log`, and retains one rotated file (`diagnostics.log.1`). Each file is capped at 128 KiB. Enable it from the main screen, then use **View / export / clear diagnostic logs**. The view supports copy and share; clear removes both files. Logs persist through process and device restarts unless app data is cleared. No storage permission is needed.

`Muter` tracks whether Muteora owns a mute in memory and in preferences. Before a mute request it checks `AudioManager.isStreamMute()`; it skips `ADJUST_MUTE` only if Android reports the stream already muted. If an owned stream is already unmuted when an unmute is requested, it clears the stale ownership without another audio call. It continues to avoid unmuting when Muteora did not claim the mute.

For AD content, PLAYING and BUFFERING request mute; PAUSED and STOPPED restore global media audio. NORMAL metadata restores audio immediately and NORMAL PLAYING also ensures restoration. UNKNOWN content makes no playback-driven audio changes. Spotify resume reasserts the ad mute, including direct PAUSED-to-PLAYING transitions.

Entries have local wall-clock timestamps to milliseconds, level, component, event, and state fields. The logger also emits enabled entries to Android logcat under `Muteora/<component>`. Metadata logs record which fields are present and the classification rule, never title, artist, album, media ID, or notification contents. Session package name is logged. Audio entries include Muteora's internal state, Android's `isStreamMute`, and current/maximum volume. Timing fields separate callback-to-mute-request, callback-to-audio-call start/return, and the measured `adjustStreamVolume()` call duration. They do not reveal when Spotify audio became audible.

Important event names include `Service/created`, `listener_connected`, `listener_disconnected`, `destroyed`; `Session/discovered`, `attached`, `detached`, `reconnected`, `destroyed`, `discovery_failed`; `Metadata/callback`, `duplicate_ignored`, `content_classification`, `classified`; `Playback/state_changed`, `advertisement_resumed`, `normal_music_detected`, `audio_decision`; and `Audio/mute_requested`, `unmute_requested`, `operation_before`, `operation_after`, `stream_adjust_returned`, `operation_failed`, `recovery_checked`.

## Completed tasks

- Task 1: added opt-in diagnostics and controls. `./gradlew assembleDebug` succeeded; `./gradlew testDebugUnitTest` succeeded with `NO-SOURCE` because no unit tests exist. No connected-device checks were completed during Task 1 because ADB could not start then.
- Task 2: corrected the stale internal-state early return in `Muter`. Debug and signed release builds succeeded; the test task is `NO-SOURCE`. The signed release updated and launched on the connected Realme 6 Pro. Manual Spotify playback regression scenarios were not exercised.
- Task 3: added playback-state monitoring to the selected Spotify controller and immediate normal-metadata restoration. The earlier optional pause setting was removed in the resume-optimization task in favor of fixed restore-on-pause behavior. `./gradlew testDebugUnitTest assembleDebug` succeeded; the test task is `NO-SOURCE`.
- Resume optimization: mute now begins during AD BUFFERING as well as PLAYING; normal metadata still restores audio immediately. Added monotonic callback/request/audio-call timing and avoided diagnostic audio-state queries when logging is disabled. Removed paused-ad preference selection and corrected the workflow badge. Debug and signed release builds succeeded; the signed release was installed and foregrounded on the Realme 6 Pro. Live logs contained NORMAL/PAUSED and repeated callbacks only; no AD events were available for timing.

## Known bugs and next task

- Source confirmed that repeated mute requests could return based only on Muteora's internal `muted` value, even if Android's actual stream mute state had changed. The supplied logs do not capture the exact audio-state transition, so they do not prove this caused the Realme 6 Pro report.
- Delayed ad detection is still uninvestigated. Do not change detection or session selection without a separate task.
- Manual pause/resume of muted ads and ad-to-song unmute remain reported working behaviors; they require on-device regression after this change.
- A few milliseconds of audio were reported on ad resume. The supplied logs do not show when audible playback starts. No post-change ad-resume measurements are recorded because no AD callback occurred during the device capture.
- Next task: repeat Spotify ad pause/resume and song-transition tests when an ad is available; export diagnostics if any case fails.

## Build and test

`./gradlew testDebugUnitTest assembleDebug assembleRelease` succeeded; the unit-test task reported `NO-SOURCE`. The signed release installed and launched. Live device logs confirmed duplicate NORMAL metadata callbacks and NORMAL PAUSED-to-PLAYING decisions; observed callback-to-request values were 0–2 ms and audio operations were skipped because Muteora did not own a mute. No AD/BUFFERING event occurred, so resume behavior and audible leakage remain unverified. Keep callback, mute-request, and audio-call timings separate from audible playback timing; `AudioManager` state alone does not prove when Spotify audio became audible.
