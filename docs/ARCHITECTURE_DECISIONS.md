# Architecture decisions

## Opt-in bounded diagnostic logging

- **Decision:** Use a small in-app `DebugLog` with Android logcat output and a private, rotating text file. Logging is disabled by default and file work is serialized on one background executor. Retain the current and one previous file, each capped at 128 KiB.
- **Context:** Task 1 needs persistent evidence about service/session lifecycle, metadata classification, and audio state while keeping the app lightweight and avoiding private playback content.
- **Reason:** The app has no logging dependency and an existing single-screen programmatic UI. A small utility and a few controls meet the need without a database, export provider, or new permission. A serialized writer handles concurrent callers and rotation ordering.
- **Evidence:** Existing code is a compact Java `NotificationListenerService`; the listener receives metadata changes and `Muter` owns audio operations. `docs/TECHNICAL.md` documents those paths.
- **Alternatives:** Logcat alone does not survive process/device restarts; database or external logging libraries add storage and dependency complexity. A synchronous file writer could delay callback paths.
- **Consequences:** When enabled, up to roughly 256 KiB of app-private logs are retained. Log content excludes song metadata values and notification contents. Enabling logging adds queued disk writes; disabling it prevents new diagnostic logcat/file entries. Callback-to-classification and callback-to-audio-operation elapsed times do not reveal time before Spotify emits metadata.
- **Validation:** `./gradlew assembleDebug` succeeded. `./gradlew testDebugUnitTest` completed with `NO-SOURCE`; there are no unit tests. The source review confirms the writer is single-threaded and checks file size before append. ADB could not start in this environment (`Operation not permitted`), so persistence, rotation, concurrent runtime calls, UI copy/share/clear, and device audio observations remain unverified.
