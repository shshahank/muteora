<p align="center">
  <img src="docs/assets/muteora-logo.svg" alt="Muteora logo" width="96" height="96">
</p>

<h1 align="center">Muteora</h1>

<p align="center">Mute Spotify advertisement audio on Android and restore sound when music resumes.</p>

<p align="center">
  <a href="https://github.com/shshahank/muteora/actions/workflows/build.yml"><img src="https://github.com/shshahank/muteora/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-green.svg" alt="MIT License"></a>
  <img src="https://img.shields.io/badge/Android-6.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 6.0 and newer">
  <a href="https://github.com/shshahank/muteora/releases/latest"><img src="https://img.shields.io/github/downloads/shshahank/muteora/latest/Muteora.apk?label=APK%20downloads&refresh=1" alt="APK downloads"></a>
</p>

Muteora is a lightweight Android app that observes Spotify media sessions and mutes the device's media stream during detected advertisements. It does not block, skip, or modify ads. Spotify and Muteora need Android Notification access for the existing media-session detection path. Minimum supported version is Android 6.0 (API 23).

## Download APK

[Download the latest Muteora APK](https://github.com/shshahank/muteora/releases/latest) from GitHub Releases. The badge above counts downloads of the `Muteora.apk` release asset reported by GitHub.

## Features

- Event-driven Spotify media-session metadata and playback-state observation; no polling loop.
- Advertisement classification using `android.media.metadata.ADVERTISEMENT` when present, followed by existing media-ID and localized text-prefix fallback rules.
- A clear Active/Inactive dashboard state based on Android Notification Access permission.
- Automatic audio restoration when normal music metadata or playback resumes.
- Session discovery can use Android's active-session list; on the tested device, detection continued when Spotify's player notification was disabled.
- Recovery of an owned mute after listener service restart, subject to Android's stream ownership limitations.
- Persistent aggregate count of ad episodes that reached PLAYING while Muteora owned the mute.
- A compact status notification titled `Muteora`, with permission, Spotify playback state, and ad count in its content.
- Local diagnostics through Logcat; no internet permission, account login, analytics, or network SDK.

Behavior varies with Android builds, Spotify session metadata, and device audio handling. Physical testing has been performed on a Realme 6 Pro (RMX2061), Android 11 / API 30; other device compatibility is not guaranteed by that test.

## How it works

`MuteoraListener` is an Android `NotificationListenerService`. It asks `MediaSessionManager` for active sessions, selects supported Spotify package names, and observes metadata and playback callbacks. A present nonzero `android.media.metadata.ADVERTISEMENT` flag takes priority. Existing Spotify media-ID and localized metadata-prefix fallbacks are used otherwise. Playback state determines when `Muter` should request mute or restore.

`Muter` is the only class that changes `STREAM_MUSIC` mute state. It tracks whether Muteora owns a mute, checks Android's reported state before operations, and attempts recovery after service startup. Android exposes the stream mute bit without owner identity, so Muteora cannot always distinguish its own prior mute from a user action after process death.

The **Ads muted** total increments only when an ad reaches PLAYING while Muteora owns the stream mute. A BUFFERING mute is an early action and does not count on its own. The per-episode guard and aggregate total use app-private preferences; no media title, artist, or media ID is stored for statistics. If a Spotify session disappears before normal metadata resets the guard, a later ad can be undercounted.

## Install

1. Download the APK and checksum from the [official GitHub Releases page](https://github.com/shshahank/muteora/releases).
2. Verify the published checksum with the release's `SHA256SUMS.txt` (`sha256sum -c SHA256SUMS.txt`) and inspect the APK signing certificate with Android SDK `apksigner verify --print-certs`.
3. Install the APK. Android may ask permission to install from the selected browser or file manager. Play Protect or Android may also show an unknown-source warning for a sideloaded APK. Review the publisher and verification information and make your own decision; do not disable Android security protections permanently.
4. Open Muteora and grant **Notification access** in Android Settings. On Android 13+, a sideloaded app may require **Allow restricted settings** in its App info menu before Android permits this access.
5. Start Spotify playback. Muteora follows Notification Access permission and updates its Active/Inactive status when the app resumes.

## Privacy and permissions

The manifest requests `POST_NOTIFICATIONS` for Muteora's optional status notification. Notification-listener binding is protected by Android's `BIND_NOTIFICATION_LISTENER_SERVICE` permission. Android Notification access is needed to observe media-session metadata and playback callbacks. The listener checks supported Spotify package names when choosing sessions; notification callbacks inspect the package name for a session rediscovery fallback, not notification contents.

The app has no `INTERNET` permission or network library. Media-session fields used by the existing classifier are held in memory and are not intentionally saved or transmitted. Preferences contain settings, mute-ownership recovery state, a coarse dashboard status, the ad count, and a per-episode guard. Developer diagnostics go to Logcat without titles, artists, album names, raw media IDs, or notification contents. Notification access is powerful: inspect the public source and install only a build you trust.

## Build from source

Requirements: JDK 17 or newer and Android SDK components matching `app/build.gradle.kts`.

```bash
git clone https://github.com/shshahank/muteora.git
cd muteora
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew assembleDebug
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`. Both the source namespace and Android application ID are `com.shshahank.muteora`. Android treats this as a new application identity; Notification Access and app data must be set up again.

## Project status and future exploration

The repository includes CI debug builds, release signing/checksum artifacts, and device-test notes. The following are exploratory ideas only; none is implemented:

- **Playback recovery:** investigate whether Spotify playback can be resumed after an ad transition, including MediaSession behavior, Android background restrictions, interruption risk, reliability, and user experience.
- **DNS filtering:** assess feasibility and limitations, including privacy implications and whether it is appropriate for this local app.
- **Rust:** consider only for a future performance-sensitive component if measurements show a real need.
- **Reliability:** continue evaluating playback transitions, device compatibility, lifecycle recovery, and privacy-conscious diagnostics.

## Contributing and license

See [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md), and [docs/TECHNICAL.md](docs/TECHNICAL.md). Muteora is released under the [MIT License](LICENSE).

<p align="center">Made by SHSHAHAИK · <a href="https://github.com/shshahank">GitHub</a> · <a href="https://open.spotify.com/user/jem2ctyh4owqctmznu3um1a99">Spotify</a></p>
