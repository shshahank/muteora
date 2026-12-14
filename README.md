# Muteora

[![Build](https://github.com/your-github-username/Muteora/actions/workflows/build.yml/badge.svg)](https://github.com/your-github-username/Muteora/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)
![Android 6.0+](https://img.shields.io/badge/Android-6.0%2B-3DDC84?logo=android&logoColor=white)

**Muteora automatically mutes Spotify's audio ads on Android and brings the volume back the moment your music returns.**

No root. No account. No internet permission. No Spotify login. Just a tiny background listener that reacts when Spotify switches from a song to an ad.

> Muteora does **not** block, skip or modify ads. The ad still plays, silently, and your media volume is restored when it ends.

---

## Features

- Detects Spotify ads automatically and mutes media volume for their duration
- Restores sound as soon as the next song or podcast starts
- Dark UI and a small status notification you can switch on or off
- Battery-friendly: event-driven, no polling, no wake locks, no foreground service
- Safety net: if the app is killed while muted, the volume is restored on next start
- Works with the official Spotify app (`com.spotify.music`); Spotify Lite is also watched (untested)
- Recognises the word "Advertisement" in about 30 languages
- Fully open source, zero dependencies, no network access

## How it works (short version)

Spotify publishes what it is playing to Android as a **media session** (the data behind the lock-screen player). During an ad that session says *"Advertisement"* instead of a song title. Muteora uses Android's **Notification access** permission to read that media session. When it sees an ad it mutes the media volume, and when the next track starts it unmutes.

For the full story, including the approaches that did not work, see [docs/TECHNICAL.md](docs/TECHNICAL.md).

## Download

- **Latest APK:** [`releases/Muteora-v1.0.0.apk`](releases/Muteora-v1.0.0.apk) (also attached to the [GitHub Releases](https://github.com/your-github-username/Muteora/releases) page)
- **Checksum:** [`releases/SHA256SUMS.txt`](releases/SHA256SUMS.txt)

Verify the download before installing:

```bash
sha256sum -c SHA256SUMS.txt        # run inside the folder containing both files
```

The APK is signed with the maintainer's release key. Check that the signing certificate matches:

```bash
apksigner verify --print-certs Muteora-v1.0.0.apk      # from Android SDK build-tools
```

Expected certificate SHA-256: `86ff1b6869d57c861ee0f5c5d77cefad726dbea617d96b23a426415a4088f6da`

Or build it yourself from source, see [Build from source](#build-from-source).

## Install and set up

1. **Install the APK.** Open the file on your phone. Android will ask you to allow installs from your browser or file manager (this is normal for apps outside the Play Store).
2. **Open Muteora.** Allow the notification prompt on Android 13+ (only used for the optional status notification).
3. **Turn on Notification access.** Tap **Notification access** in the app and switch **Muteora** on.
   - On Android 13 or newer the switch may be greyed out for sideloaded apps. Go to **Settings > Apps > Muteora > three-dot menu > Allow restricted settings**, then try again.
4. The app status turns to **Active**. That is all: play Spotify (free tier) and ads will be muted automatically.
5. *(Recommended)* Tap **Battery settings** and set Muteora to **Unrestricted** / **Don't optimize**. On Xiaomi, Realme, OPPO, OnePlus, Vivo, Huawei and Samsung phones, also allow **auto-start** / **background activity** so the system does not kill the listener.

You do **not** need to open the app again. It starts by itself, including after a reboot.

### Turning it off

Switch Notification access off for Muteora in Android settings. Muteora restores the volume and stops watching. The **Show status notification** switch only hides or shows the notification, it does not disable muting.

## Compatible devices

| Requirement | Details |
|---|---|
| Android version | **6.0 (API 23) or newer** |
| Spotify | Official Spotify app, free tier (ads) |
| Tested on | **Realme 6 Pro** (Realme UI), Spotify in English |
| Expected to work | Pixel, Samsung, Xiaomi, OnePlus, OPPO, Motorola and other phones with standard Android media sessions |
| Not supported | Android TV / Wear OS, Spotify on other platforms, other music apps |

"Expected to work" means the code uses only standard Android APIs, but it has **not** been tested on those devices. If it works (or fails) on yours, please [open an issue](../../issues/new/choose) and tell us the model, Android version and Spotify language.

## Permissions and privacy

| Permission | Why |
|---|---|
| Notification access (`BIND_NOTIFICATION_LISTENER_SERVICE`) | Android only allows reading other apps' media sessions through this permission. Muteora **does not read, store or process the content of your notifications**. It only notices when Spotify posts its player notification (it checks the app name, nothing else) so it knows when to look at Spotify's player. |
| Post notifications (`POST_NOTIFICATIONS`, Android 13+) | Only for Muteora's own optional status notification. |

Things Muteora does **not** have:

- No `INTERNET` permission, so it cannot send any data anywhere
- No analytics, ads, tracking or crash reporting
- No access to your Spotify account, playlists, contacts, storage, microphone or location
- The only data it stores is two local flags (notification on/off, and "I muted the volume") in app-private preferences

You can verify all of this in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) and the three small source files under `app/src/main/java/com/sklp/muteora/`.

## Security disclaimer

- **Notification access is a powerful permission.** Any app that holds it *can* read your notifications. Muteora needs it for a different purpose and does not use it that way, but you are trusting this source code and this APK, so only install builds you trust. Reading the source or building it yourself is encouraged.
- **The released APK is signed with the maintainer's own release key**, not a Play Store key. Verify the file checksum and the signing-certificate fingerprint (see [Download](#download)), and prefer installing from this repository's Releases page. An APK signed with a different key (for example one you build yourself) cannot be installed over this one; uninstall first.
- Android's Play Protect may warn about an app from an unknown source. That warning is expected for any sideloaded APK.
- **No warranty.** This software is provided "as is" under the [MIT License](LICENSE). Use it at your own risk.
- **Not affiliated with Spotify.** "Spotify" is a trademark of Spotify AB. Muteora only lowers your own device's volume; it does not block, skip, modify or interfere with ads or Spotify's servers. Whether using it is acceptable under Spotify's terms is your own responsibility, so please read them.
- Report vulnerabilities privately, see [SECURITY.md](SECURITY.md).

## Limitations

- It mutes the **whole media volume** while an ad plays, so anything else playing at that moment (video, other audio) is silent too.
- It does **not** skip ads. You wait through them quietly.
- A fraction of a second of an ad can be audible before the mute kicks in.
- Detection relies on how Spotify labels ads in its media session. If Spotify changes that wording, detection may stop until Muteora is updated.
- Only the Spotify Android app is supported.
- If you change the volume yourself during an ad, Android unmutes the stream and the rest of that ad is audible.

## Troubleshooting

| Problem | Fix |
|---|---|
| Status says **Inactive** | Turn on Notification access for Muteora. After reinstalling or updating you may need to switch it off and on again. |
| Notification access switch is greyed out | Android 13+: Settings > Apps > Muteora > three-dot menu > **Allow restricted settings**. |
| Worked for a while, then stopped | The phone's battery manager killed it. Set battery to Unrestricted and allow auto-start (see step 5). Toggle Notification access off and on to restart it. |
| Ads are not muted but status says Active | Spotify may label ads differently on your phone or language. See [Debugging](docs/TECHNICAL.md#debugging-cookbook) and open an issue with the output. |
| Music stays silent after an ad | Press a volume key to restore it, then open an issue. Muteora also restores the volume on its next start. |
| No status notification | Check the **Show status notification** switch and, on Android 13+, the notification permission. |

## Build from source

Requirements: **JDK 17 or newer** (developed with JDK 25) and the Android SDK with **platform 37.1** and **build-tools 37.0.0**.

```bash
git clone https://github.com/your-github-username/Muteora.git
cd Muteora
echo "sdk.dir=$HOME/Android/Sdk" > local.properties    # path to your Android SDK
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

If you do not have SDK 37.1, edit `compileSdk` (and `buildToolsVersion`) in `app/build.gradle.kts` to match an installed platform (API 34 or newer).

## Project structure

```
Muteora/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/sklp/muteora/
│       │   ├── MuteoraListener.java   # reads Spotify's media session, detects ads
│       │   ├── Muter.java             # mutes/unmutes, crash-safe
│       │   └── MainActivity.java      # dark settings screen
│       └── res/                       # icon, theme, colours
├── docs/TECHNICAL.md                  # how it was built, and why
├── releases/                          # built APK + checksum
├── .github/                           # CI workflow, issue and PR templates
├── CHANGELOG.md  CONTRIBUTING.md  CODE_OF_CONDUCT.md  SECURITY.md  LICENSE
└── build.gradle.kts  settings.gradle.kts  gradle.properties
```

## Contributing

Bug reports, device test results and pull requests are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[MIT](LICENSE) © 2026 SKLP

---

<sub>Made by SKLP</sub>
