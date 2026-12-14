# Changelog

All notable changes to this project are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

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
