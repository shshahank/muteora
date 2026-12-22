# Muteora: technical write-up

How Muteora was built from the first idea to the current release, including the approaches that failed. This document is a development log as much as a design doc, so the dead ends are kept on purpose.

> Muteora was developed under the working name **AdMute** and renamed before the first public release. Old logs and early snippets below use that name.

## Contents

1. [Goal and constraints](#1-goal-and-constraints)
2. [Attempt 1: Spotify's broadcast option](#2-attempt-1-spotifys-broadcast-option)
3. [Toolchain problems and the rewrite in Java](#3-toolchain-problems-and-the-rewrite-in-java)
4. [Why the broadcast approach failed](#4-why-the-broadcast-approach-failed)
5. [Attempt 2: media session via NotificationListenerService](#5-attempt-2-media-session-via-notificationlistenerservice)
6. [Tuning ad detection](#6-tuning-ad-detection)
7. [Optimisation, UI and compatibility pass](#7-optimisation-ui-and-compatibility-pass)
8. [Final architecture](#8-final-architecture)
9. [Tech stack and why](#9-tech-stack-and-why)
10. [Debugging cookbook](#debugging-cookbook)
11. [Lessons learned](#lessons-learned)
12. [Known limitations and ideas](#known-limitations-and-ideas)

---

## 1. Goal and constraints

**Goal:** an Android APK for a Realme 6 Pro that notices when Spotify is playing an ad and mutes the phone until the ad is over.

Constraints that shaped everything:

- **No rooting, no modifying Spotify.** Only public Android APIs.
- **No ad blocking.** The app only controls the device's own volume.
- **Cheap on battery.** It runs all day, so it must not poll or hold the CPU awake.
- **Sideloadable by anyone.** No Play Store, no account, ideally no internet.

## 2. Attempt 1: Spotify's broadcast option

Spotify's Android app has a setting, **Settings > Apps and devices > Device Broadcast Status**. When on, Spotify sends system broadcasts that other apps can listen to:

| Action | Typical extras |
|---|---|
| `com.spotify.music.metadatachanged` | `id`, `artist`, `album`, `track`, `length` |
| `com.spotify.music.playbackstatechanged` | the above plus `playing`, `playbackPosition` |

The first design was simple: listen for these broadcasts, and if the track `id` looks like an ad (for example `spotify:ad:...`) or the title and artist are empty, mute the music stream; otherwise unmute.

Design decisions in this first version:

- **Dynamic receiver inside a foreground service.** Since Android 8, manifest-declared receivers no longer get most implicit broadcasts, so a receiver had to be registered in code and the process kept alive, hence a foreground service with a status notification.
- **Muting method:** `AudioManager.adjustStreamVolume(STREAM_MUSIC, ADJUST_MUTE / ADJUST_UNMUTE)`. It needs no Do-Not-Disturb permission and restores the user's volume level exactly.
- **Language:** Kotlin with a one-activity UI, as is conventional.

## 3. Toolchain problems and the rewrite in Java

The development machine (Linux) had a very new environment, which broke the first build plan:

| Found | Problem |
|---|---|
| JDK **25** only | Gradle 8.x and the Kotlin plugin of the time did not support running on JDK 25 |
| Gradle from `apt` was **4.4** | Far too old; the `snap` version was 8.14, still not JDK 25 compatible |
| Android SDK had only **platform 37.1** and build-tools **37.0.0** | The project targeted API 34, which was not installed |

Rather than ask the user to install older tools side by side, the project was adapted to the environment:

- **Gradle 9.6.0** (supports JDK 25), downloaded into the home folder, no `sudo`.
- **Android Gradle Plugin 9.5.3**, which supports API 37 and Gradle 9.6.
- `compileSdk { version = release(37) { minorApiLevel = 1 } }` to match the installed `android-37.1` platform exactly.
- **Rewrote the app from Kotlin to plain Java.** This removed the Kotlin Gradle plugin (and its JDK 25 compatibility questions) and the `androidx.core` dependency in one go. The app is small enough that nothing was lost.

The first clean build then succeeded in about 1 minute 49 seconds.

## 4. Why the broadcast approach failed

The app installed and ran, so the next step was verification, not guessing.

1. `adb shell dumpsys activity broadcasts` showed Spotify's broadcasts were being **delivered to the app** (`Deliver 0 #0: ... com.example.admute`), but the extras were hidden (`STRIPPED=1`).
2. The service was changed to **log every extra of every broadcast** to logcat.
3. The log showed normal song broadcasts perfectly: `id=spotify:track:...`, artist, track, position and so on.
4. The ad was the problem. After one track began at `01:59:57`, **no broadcast arrived for the next 22 seconds**. The same track then restarted at position 0 at `02:00:19`. The ad had played entirely inside that gap.

**Conclusion:** on current Spotify versions, ads simply do not emit these broadcasts. No amount of tuning the detection rule could fix it, because there was nothing to detect. The approach was abandoned for ad detection.

## 5. Attempt 2: media session via NotificationListenerService

Spotify also publishes its playback to Android as a **MediaSession**: the object behind the lock-screen player, Bluetooth car displays and the media notification. That session must describe the ad, because the lock screen shows it.

Reading other apps' media sessions is restricted:

- `MediaSessionManager.getActiveSessions(ComponentName)` only works if the caller passes a component that holds **Notification access**.
- So the app registers a `NotificationListenerService` purely as the "key" for that API. It never reads notification content: the only use of `onNotificationPosted` is a safety net that checks whether the posting app is Spotify and, if the player session was missed on first connect, re-checks the active sessions. (This was added after a first-run case where the listener showed "Waiting for Spotify" until Notification access was toggled off and on.)

Behaviour of the new design:

1. User enables Notification access once.
2. Android binds the listener service automatically (and re-binds after reboot or process death).
3. The service finds Spotify's `MediaController` and registers the existing callback for metadata and playback-state changes.
4. Metadata determines whether content is an ad or normal music. Playback state controls AD pause, buffering, resume, and stop behavior. AD is muted while playing and proactively during buffering; paused/stopped ads restore audio. Normal metadata restores audio immediately, without waiting for a playback-state callback.

This also removed the need for the foreground service and the broadcast receiver.

## 6. Tuning ad detection

The first media-session build used an exact match (`title == "Advertisement"`). It logged `isAd=false` throughout, and the ad was not muted. Rather than guess, the real session was dumped **while an ad was playing**:

```
adb shell dumpsys media_session | grep -A30 "com.spotify.music"
...
metadata: size=20, description=Visa, Advertisement • 1 of 1, null
```

So during an ad:

- the **title** is the advertiser (`Visa`),
- the **subtitle** is `Advertisement • 1 of 1`,

which means the word is a **prefix of a longer string**, not the whole value. Switching from exact match to a **case-insensitive prefix match** on artist, subtitle, album artist and album fixed it; the next ad was muted (`SESSION isAd=true`) and unmuted when the music returned.

Detection rules in the current code (`MuteoraListener.evaluate`):

| Rule | Why |
|---|---|
| Media id starts with `spotify:ad` or contains `:ad:` | Cheap, precise if present |
| Artist / subtitle / album artist / album starts with an "advertisement" word (~30 languages) | The rule that actually matched in testing; localised because Spotify shows the word in the phone's language |
| Title **and** artist both empty | Ads and transitions sometimes arrive without metadata |

The **title** is deliberately not matched against the word list, because a normal song could be called "Reklama" and would be muted by mistake.

## 7. Optimisation, UI and compatibility pass

Once detection worked, the app was reworked for battery, looks and portability.

**Battery**

- Removed the foreground service and broadcast receiver. Diagnostic logging is opt-in and file writes are asynchronous; playback work remains event-driven on Spotify metadata and playback-state callbacks.
- Duplicate metadata is ignored using a key covering every field used by ad classification (`id`, title, artist, subtitle, album artist and album).
- Status notification updates only when the status text actually changes.
- `Muter` remembers in preferences when *it* muted the stream, and `recover()` undoes it on the next start. Without this, a crash during an ad would leave the phone silent.
- `requestRebind()` is used after an unexpected disconnect.

**UI**

- Dark theme (`Theme.Material.NoActionBar` plus colours), built **programmatically** in `MainActivity`, so there are no layout XML files, no AppCompat and no Material library.
- Red "no" sign icon as pure **vector drawables** (adaptive icon with transparent background, a monochrome layer for Android 13+ themed icons, and a legacy vector for older versions).
- A switch for the status notification, an access-status indicator and shortcuts to the right Android settings screens.

**Compatibility**

- `minSdk 23` (Android 6.0) because `ADJUST_MUTE` and the media-session APIs we need are available from there.
- `targetSdk 34`: avoids Android 15's forced edge-to-edge layout on a hand-built UI, and no foreground-service type declarations are needed anyway.
- Notification channels only on Android 8+, `POST_NOTIFICATIONS` request only on Android 13+.
- Settings intents wrapped in `try/catch` with a fallback to the app-details screen, since OEMs differ.
- Handles the Android 13+ "restricted settings" block on sideloaded apps (instructions in the UI and README).

**Renaming**

For publication the project was renamed **Muteora** and moved from the placeholder package `com.example.admute` to `com.sklp.muteora`. Version numbering was reset to `1.0.0`.

## 8. Final architecture

```mermaid
flowchart LR
    S[Spotify app] -- publishes --> MS[(Android MediaSession)]
    MS -- metadata / playback-state change --> L[MuteoraListener<br/>NotificationListenerService]
    L -- metadata --> D{Detection rules}
    L -- playback state + classification --> P{Playback decision}
    D -- ad --> M[Muter.set true]
    D -- not ad --> U[Muter.set false]
    P -- AD PLAYING / BUFFERING --> M
    P -- AD PAUSED / STOPPED --> U
    P -- NORMAL PLAYING --> U
    M --> A[AudioManager<br/>STREAM_MUSIC mute]
    U --> A
    L -. optional .-> N[Status notification]
    UI[MainActivity] -- prefs --> L
```

State handling:

```mermaid
stateDiagram-v2
    [*] --> Waiting: listener connected
    Waiting --> Playing: Spotify session found, normal metadata
    Waiting --> AdMuted: AD and PLAYING or BUFFERING
    Playing --> AdMuted: AD and PLAYING or BUFFERING
    AdMuted --> AdPaused: AD and PAUSED or STOPPED, audio restored
    AdPaused --> AdMuted: AD and BUFFERING or PLAYING
    AdMuted --> Playing: NORMAL metadata, restore immediately
    AdPaused --> Playing: NORMAL metadata, restore immediately
    Playing --> Waiting: Spotify session ends
    AdMuted --> Waiting: Spotify session ends (unmute)
    Waiting --> [*]: access revoked (unmute, cancel notification)
```

Components:

| File | Responsibility |
|---|---|
| `MuteoraListener.java` | Bound by Android via Notification access. Attaches to Spotify's `MediaController`, evaluates metadata, drives `Muter`, posts the optional notification. |
| `Muter.java` | The only place that touches `AudioManager`. Idempotent, persists "muted by us", can recover after a crash. |
| `MainActivity.java` | Settings screen: access status, notification switch, shortcuts. Contains no detection logic. |
| `DebugLog.java` | Opt-in diagnostic logcat/file writer with a single background queue and two bounded log files. |
| `AndroidManifest.xml` | Declares the listener service and the single `POST_NOTIFICATIONS` permission. No `INTERNET`. |

## 9. Tech stack and why

| Choice | Reason |
|---|---|
| **Java**, not Kotlin | Fewer moving parts on a brand-new JDK 25 toolchain; tiny codebase; zero extra dependencies |
| **No AndroidX / no libraries** | Smaller APK (under 1 MB), nothing to audit, nothing to break |
| **Programmatic UI** | One simple screen; avoids layout and theme libraries |
| **Vector drawables only** | Crisp at every density, no PNG assets, tiny size |
| **NotificationListenerService + MediaSessionManager** | The only non-root way to read another app's player state; event-driven so it is battery-cheap |
| **`adjustStreamVolume` mute** | No DND permission, restores the exact previous volume |
| **Gradle 9.6.0 + AGP 9.5.3** | Required for JDK 25 and compile SDK 37 |
| **compileSdk 37.1 / minSdk 23 / targetSdk 34** | Build against the newest installed API, support 99%+ of devices, avoid forced edge-to-edge |
| **GitHub Actions** | Build check on every push; releases attach the tested APK |

## Release signing and CI

The first test builds were signed with Android's auto-generated **debug key**, which is fine for development but a poor foundation for distribution: it is tied to one machine, and losing it would force every user to uninstall before updating. Before the first public release the project switched to a **dedicated release keystore** kept outside the repository.

- `app/build.gradle.kts` reads `keystore.properties` (git-ignored) and signs the `release` build type with it. Without that file the release build is simply unsigned, so contributors can still build.
- The signing certificate's SHA-256 fingerprint is published in the README and `SECURITY.md` so users can verify downloads with `apksigner verify --print-certs`.
- Lint's release-time check is disabled (`checkReleaseBuilds = false`) so a release build never depends on lint network access.
- **CI** (GitHub Actions) only runs `assembleDebug` as a build check, with a throwaway key. The **release job** publishes the already-built, already-tested APK from `releases/` when a `v*` tag is pushed, rather than rebuilding it, so the file users download is byte-for-byte the one that was tested and signed.

## Debugging cookbook

All commands run on a computer with the phone attached and USB debugging on.

```bash
# What is Spotify currently publishing? (run while an ad is playing)
adb shell dumpsys media_session | grep -A30 "com.spotify.music"

# Is the listener bound?
adb shell dumpsys notification | grep -i muteora

# Install / uninstall
adb install -r releases/Muteora-v1.0.0.apk
adb uninstall com.sklp.muteora
```

If ads are not detected on another device or language, the `metadata: ... description=` line from the first command is exactly what is needed to extend the detection rules. Please include it in your issue.

## Lessons learned

- **Verify with evidence, not assumptions.** The broadcast approach looked right on paper and even delivered events; only the logs showed ads never produced one.
- **Look at the real data.** An exact-match rule failed because the real value was `Advertisement • 1 of 1`. One `dumpsys` call settled in seconds what guessing could not.
- **Match the toolchain to the machine** when you can: a rewrite to Java was cheaper than fighting JDK 25 compatibility.
- **Fail safe.** Muting is a side effect on the whole phone, so there is always a path that unmutes (session end, listener disconnect, next start).
- **Request the least.** The final app needs one special permission and has no network access.

## Known limitations and ideas

Limitations are listed in the [README](../README.md#limitations). Possible future work:

- A small in-app "debug" screen that shows the current session metadata, to make adapting to new languages and devices easier
- User-extendable keyword list
- Optional "pause instead of mute" or "lower volume" modes
- Per-app support for other music services that expose ad metadata
- A reproducible signed release pipeline with a dedicated release key
