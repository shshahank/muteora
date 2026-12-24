# Changelog

All notable changes to this project are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [1.0.1] - 2026-12-24

### Changed
- Moved the dashboard to the `com.shshahank.muteora` application identity; existing installs must install this identity and grant Notification access again.
- Refined the dashboard and ongoing notification with explicit permission status, a persistent aggregate ad-episode count, and a compact status presentation.
- Use a bullet (`•`) for status separators, neutral grey icon strokes, and slightly tighter surface corners.
- Keep playback monitoring event-driven and record diagnostics in Logcat without track names, raw media IDs, or notification contents.

### Fixed
- Refresh permission status from Android's enabled notification-listener components when returning to the dashboard.
- Suppress duplicate ad-episode counts across repeated playback callbacks and listener rebinds.

## [1.0.0] - 2026-12-12

First public release.

### Added
- Automatic muting of Spotify ads via Android media-session metadata (Notification access)
- Automatic unmute when music resumes, Spotify closes or access is revoked
- Crash-safe recovery: restores volume on next start if the app was killed while muted
- Dark UI, access-status indicator and shortcuts to the relevant Android settings
- Optional status notification with an on/off switch
- Ad detection in about 30 languages
- Red block-sign vector app icon (adaptive, monochrome and legacy variants)
- Support for Android 6.0 (API 23) and newer
