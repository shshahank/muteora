# Muteora agent handoff

## Current architecture

Muteora is a small Java Android app with no third-party runtime dependencies. `MuteoraListener` is an event-driven `NotificationListenerService`; it discovers Spotify media sessions and observes metadata and playback-state callbacks on the selected `MediaController`. Metadata sets the content classification (`AD`, `NORMAL`, or `UNKNOWN`); playback state drives pause/resume behavior. `Muter` is the only class that changes `STREAM_MUSIC` mute state. `MainActivity` provides the single programmatic settings screen.

Diagnostic logging is implemented in `DebugLog`. It is off by default, uses a single background executor for file operations, writes to the app's private `files/diagnostics.log`, and retains one rotated file (`diagnostics.log.1`). Each file is capped at 128 KiB. Enable it from the main screen, then use **View / export / clear diagnostic logs**. The view supports copy and share; clear removes both files. Logs persist through process and device restarts unless app data is cleared. No storage permission is needed.

`Muter` tracks whether Muteora owns a mute in memory and in preferences. Before a mute request it checks `AudioManager.isStreamMute()`; it skips `ADJUST_MUTE` only if Android reports the stream already muted. If an owned stream is already unmuted when an unmute is requested, it clears the stale ownership without another audio call. It continues to avoid unmuting when Muteora did not claim the mute.

The **Advertisement paused behaviour** setting is stored in `muteora` preferences under `restore_audio_on_ad_pause`; its default is `true` (restore audio). While content is AD, PLAYING mutes, PAUSED follows the preference, STOPPED restores audio, and BUFFERING/other states preserve the prior audio state. NORMAL metadata requests restoration immediately, before any playback-state callback. NORMAL PLAYING also ensures restoration; UNKNOWN content makes no playback-driven audio changes. A pause with restore enabled intentionally allows other apps to use global media audio; Spotify resume reasserts the ad mute.

Entries have local wall-clock timestamps to milliseconds, level, component, event, and state fields. The logger also emits enabled entries to Android logcat under `Muteora/<component>`. Metadata logs record which fields are present and the classification rule, never title, artist, album, media ID, or notification contents. Session package name is logged. Audio entries include Muteora's internal state, Android's `isStreamMute`, and current/maximum volume. Metadata elapsed time measures callback-to-classification and callback-to-audio-operation; it cannot measure time from the real-world start of an ad because Android does not expose that timestamp here.

Important event names include `Service/created`, `listener_connected`, `listener_disconnected`, `destroyed`; `Session/discovered`, `attached`, `detached`, `reconnected`, `destroyed`, `discovery_failed`; `Metadata/callback`, `duplicate_ignored`, `content_classification`, `classified`; `Playback/state_changed`, `pause_preference_changed`, `advertisement_resumed`, `normal_music_detected`, `audio_decision`; and `Audio/mute_requested`, `unmute_requested`, `operation_before`, `operation_after`, `operation_failed`, `recovery_checked`.

## Completed tasks

- Task 1: added opt-in diagnostics and controls. `./gradlew assembleDebug` succeeded; `./gradlew testDebugUnitTest` succeeded with `NO-SOURCE` because no unit tests exist. No connected-device checks were completed during Task 1 because ADB could not start then.
- Task 2: corrected the stale internal-state early return in `Muter`. Debug and signed release builds succeeded; the test task is `NO-SOURCE`. The signed release updated and launched on the connected Realme 6 Pro. Manual Spotify playback regression scenarios were not exercised.
- Task 3: added playback-state monitoring to the selected Spotify controller, configurable paused-ad behavior, and immediate normal-metadata restoration. `./gradlew testDebugUnitTest assembleDebug` succeeded; the test task is `NO-SOURCE`. No device was connected for Task 3.

## Known bugs and next task

- Source confirmed that repeated mute requests could return based only on Muteora's internal `muted` value, even if Android's actual stream mute state had changed. The supplied logs do not capture the exact audio-state transition, so they do not prove this caused the Realme 6 Pro report.
- Delayed ad detection is still uninvestigated. Do not change detection or session selection without a separate task.
- Manual pause/resume of muted ads and ad-to-song unmute remain reported working behaviors; they require on-device regression after this change.
- External volume changes during a paused ad are not monitored independently. Restore-on-pause allows those apps to play; with keep-muted, a volume change that clears Android's mute is corrected on the next Spotify playback-state or metadata event, such as resume.
- Next task: run the Task 3 playback and both pause-preference scenarios on the Realme 6 Pro; export diagnostics if any case fails.

## Build and test

Build with `./gradlew assembleDebug`. Task 3 `./gradlew testDebugUnitTest assembleDebug` succeeded; `testDebugUnitTest` reported `NO-SOURCE`. Playback and pause-preference behavior requires device validation. ADB listed no connected devices during Task 3.
