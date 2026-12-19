# Muteora agent handoff

## Current architecture

Muteora is a small Java Android app with no third-party runtime dependencies. `MuteoraListener` is an event-driven `NotificationListenerService`; it discovers Spotify media sessions and observes metadata callbacks. `Muter` is the only class that changes `STREAM_MUSIC` mute state. `MainActivity` provides the single programmatic settings screen.

Diagnostic logging is implemented in `DebugLog`. It is off by default, uses a single background executor for file operations, writes to the app's private `files/diagnostics.log`, and retains one rotated file (`diagnostics.log.1`). Each file is capped at 128 KiB. Enable it from the main screen, then use **View / export / clear diagnostic logs**. The view supports copy and share; clear removes both files. Logs persist through process and device restarts unless app data is cleared. No storage permission is needed.

Entries have local wall-clock timestamps to milliseconds, level, component, event, and state fields. The logger also emits enabled entries to Android logcat under `Muteora/<component>`. Metadata logs record which fields are present and the classification rule, never title, artist, album, media ID, or notification contents. Session package name is logged. Audio entries include Muteora's internal state, Android's `isStreamMute`, and current/maximum volume. Metadata elapsed time measures callback-to-classification and callback-to-audio-operation; it cannot measure time from the real-world start of an ad because Android does not expose that timestamp here.

Important event names include `Service/created`, `listener_connected`, `listener_disconnected`, `destroyed`; `Session/discovered`, `attached`, `detached`, `reconnected`, `destroyed`, `discovery_failed`; `Metadata/callback`, `duplicate_ignored`, `classified`, `mute_dispatch`; and `Audio/mute_requested`, `unmute_requested`, `operation_before`, `operation_after`, `operation_failed`, `recovery_checked`.

## Completed tasks

- Task 1: added opt-in diagnostics and controls. `./gradlew assembleDebug` succeeded; `./gradlew testDebugUnitTest` succeeded with `NO-SOURCE` because no unit tests exist. No connected-device checks were completed: the local ADB server could not start (`Operation not permitted`).

## Known bugs and next task

- The occasional delayed ad mute and the ad becoming audible after an app switch remain uninvestigated. Do not change detection, session selection, or audio behavior without a separate task.
- Manual pause/resume of muted ads and ad-to-song unmute are reported as working on the Realme 6 Pro; this task did not retest them.
- Next task: review collected logs for the two reported failures and identify a narrowly evidenced fix.

## Build and test

Build with `./gradlew assembleDebug`. On-device checks remain needed for actual service callbacks, rotate/clear/export interactions, persistence across process restart, and audio-state observations. Rotation and write-failure handling were reviewed in source but not exercised at runtime. Do not claim those device checks passed unless performed.
