# Muteora agent handoff

## Current implementation

Muteora is a small Java Android app with no third-party runtime dependencies. `MuteoraListener` observes Spotify media-session metadata and playback state through a `NotificationListenerService`; `Muter` is the only class that changes `STREAM_MUSIC` mute state.

Advertisement classification reads `android.media.metadata.ADVERTISEMENT` once for each non-null metadata object. A present non-zero value identifies an advertisement with priority over the existing media-ID and localized text-prefix fallback rules. A zero or missing flag falls through to those rules; missing is not treated as explicit zero. Duplicate suppression includes the flag's presence and value. Empty title and artist alone do not identify an ad.

For AD, PLAYING and BUFFERING request mute; PAUSED and STOPPED restore global media audio. NORMAL metadata restores audio immediately, and NORMAL PLAYING also ensures restoration. UNKNOWN content makes no playback-driven audio changes. Mute ownership is tracked in memory and preferences; Muteora does not unmute when it did not own the mute. It checks Android's stream state before changing it and recovers an owned mute on service start.

Developer diagnostics are Logcat-only. In-app diagnostic controls, private log storage, viewing, copy, and export were removed. Capture with:

```bash
adb logcat -c && adb logcat -v threadtime -s Muteora/Service Muteora/Session Muteora/Metadata Muteora/Playback Muteora/Audio > ~/muteora-debug.txt
```

Logs include classification reason and event timing, but not media titles, artists, albums, raw media IDs, or notification contents.

## Audio latency investigation

The investigation and a focused cleanup are complete. `Muter` reuses the existing pre-operation `isStreamMute()` result in its diagnostic event instead of making a second state query and fetching volume values before the audio call. This removes redundant work without changing the audio API or ownership behavior.

The latest Realme RMX2061 capture measured AD PAUSED→PLAYING mute request in the callback's displayed millisecond; the audio call began 2 ms after callback and lasted 93 ms, with Android state observed muted 96 ms after callback. On AD→NORMAL, classification took 1 ms after metadata callback, unmute was requested 2 ms after callback, and the audio call lasted 166 ms (return 169 ms after callback; state observed at 171 ms). The earlier unmute call measured 168 ms, so no restoration speedup is demonstrated. Earlier traces showed AD BUFFERING and PLAYING requests promptly handled while Android already reported muted.

These timings describe callback processing, API execution, and Android state queries. Spotify's internal transition time is not observable in these logs, so callback delivery latency cannot be measured. API return and `isStreamMute()` do not establish audible onset. Callback arrival after Spotify begins output and system scheduling/audio-pipeline delay remain plausible causes of leakage, but current evidence cannot distinguish them. No further audio optimization is justified without new evidence; use an external audio recording to establish acoustic latency before proposing another change.

## Historical decisions

- Spotify's broadcast path was abandoned after device logs showed advertisements missing from the broadcasts.
- The selected MediaSession path requires Notification access and supports metadata and playback-state callbacks without polling.
- A physical-device capture established Spotify flag values of `0` for normal music and `1` for advertisements. The framework SDK has no public constant for this metadata key, so the implementation uses its literal string.
- AD BUFFERING was added as an early mute opportunity, while NORMAL metadata restores audio immediately. The trace cannot prove that Spotify always sends BUFFERING before audible output.
- The original opt-in diagnostic file feature was removed in favor of direct Logcat diagnostics.

## Validation and remaining work

The previous validation environment initially could not access its Gradle cache or network. After using the existing cache, `./gradlew testDebugUnitTest assembleDebug` succeeded; unit tests reported `NO-SOURCE`. The debug APK was installed and exercised on the RMX2061, and `git diff --check` passed. Release validation was not completed in this pass. Rerun the requested Gradle validation locally before release preparation, with the configured signing keystore available if validating a signed release.

Physical-device acoustic verification remains open: capture Spotify transitions alongside external audio recording to establish when sound actually starts and returns. Do not infer audible latency from Logcat timestamps or Android mute state alone.

## Reliability and resource review (2026-12-23)

The persisted `muted_by_app` preference survives process death, but `recover()` can only infer ownership from Muteora's previous request. Android exposes stream mute state, not which app or user caused it; therefore a user mute made while Muteora owns a mute cannot be distinguished after restart. The implementation does not add a new unconditional startup unmute. Existing recovery remains a known limitation requiring device validation.

`onListenerDisconnected()` already unregisters the active-session listener and preference listener, detaches the controller, and requests the platform rebind. `onDestroy()` previously did not run that cleanup. It now shares the same cleanup path, and repeated `onListenerConnected()` removes any prior active-session listener before registration. Controller replacement already unregisters the old callback before attaching the new one. No polling, timer, service, dependency, or persistence mechanism was added.

At the time of this earlier review, `adb devices -l` could not start the ADB daemon (`could not install *smartsocket* listener: Operation not permitted`), and the Gradle wrapper could not access its distribution lock because the Gradle cache was read-only. Those earlier limitations were superseded by the physical-device lifecycle validation below; they do not describe this latest validation pass. No before/after RAM, CPU, or battery measurements were collected.

## Realme lifecycle validation (2026-12-23)

Physical-device checks were run on RMX2061 / Android 11 (API 30), with Spotify publishing a normal PLAYING session. Initial media stream state was unmuted at volume 8/16. Notification access was enabled at the end of testing, Spotify and Muteora remained installed, and no app data was cleared. The filtered Muteora capture was reviewed locally; raw device captures are not included in the public repository.

| Scenario | Result | Evidence |
|---|---|---|
| Disable/re-enable listener access during normal music | Pass | Android removed and restored Muteora in live listeners. Logs showed `listener_disconnected`, `rebind_requested`, `listener_connected`, Spotify attach, NORMAL metadata, and PLAYING. Stream stayed unmuted at volume 8. |
| Repeat disconnect/reconnect | Pass for three additional cycles | Each cycle logged service destruction/disconnection, one rebind request, service creation/connection, and Spotify attach. No `discovery_failed`, `refresh_failed`, or crash indication appeared in the Muteora capture. Volume remained 8 and unmuted. |
| Spotify session replacement during normal playback | Pass | Force-stopping and relaunching Spotify produced a new session. Muteora logged old session destruction/detachment and a new Spotify attach, then evaluated current metadata and playback state. |
| Spotify session replacement during an advertisement | Pass | During an observed advertisement, Spotify session replacement detached the old session, restored audio, and attached the new session. |
| Crash recovery while Muteora owned mute | Pass | After a crash while Muteora owned mute, recovery restored audio. |
| Spotify notification disabled while Muteora continued working | Observed working | Muteora continued responding while Spotify's notification was disabled. This was not a test of listener access revocation. |
| Reconnect while an ad is still playing after disabling Muteora Notification access | Not tested | Reconnect cycles were performed during normal music. No ad was active during those access reconnect cycles. |

The filtered capture contains frequent Spotify playback callbacks, including repeated BUFFERING and PLAYING notifications. The listener handled these events; no repeated mute API calls occurred for normal music because `Muter` skipped requests while the app did not own a mute. This is not a CPU/battery measurement. The service lifecycle logs show multiple `onDestroy` and `onListenerDisconnected` callbacks close together; repeated cleanup left audio unmuted and did not prevent rebind. Current device state after the test: notification access enabled, Muteora process running, Spotify session attached, stream unmuted, volume 8/16. Source was not changed during these validation checks. Raw captures remain local and are not part of the public change set.

## Current dashboard, notification, and package identity

The Java Views dashboard shows Active only when Android lists Muteora's exact enabled `NotificationListenerService` component; otherwise it shows Inactive. The status tile is fully clickable and opens the app-specific listener page where supported, with a generic settings fallback. The activity refreshes state on every `onResume()`. Its dot is green when granted and red when not granted. The listener has no master enable preference or gate on playback decisions. The independent status-notification visibility preference remains.

The existing ongoing notification keeps its channel and ID, uses only `Muteora` as its title, and shows permission, concise Spotify state, and ad count in its main content. Notification text is generated without track details. The About section has been removed from the app.

Both namespace and application ID are `com.shshahank.muteora`. This is a new Android identity, so existing preferences and Notification Access permission do not transfer. The persistent ad count and episode guard implementation are unchanged.

## Package and permission validation (2026-12-23)

Installed and launched the debug APK on the Realme RMX2061 (Android 11 / API 30). Android listed `com.shshahank.muteora` as the installed package. Using Android's notification shell command, granted access, returned to the activity, revoked access, returned again, then granted access again. Accessibility hierarchy values showed Active → Inactive → Active, and the Spotify caption appeared when access was granted.

The active notification dump showed title `Muteora`, content `Active · Spotify: Playing`, and the secondary count. During this session Spotify published an advertisement; Muteora observed AD BUFFERING/PLAYING, the stored ad count reached 1, and normal playback later restored the unmuted stream. Repeated callbacks did not raise the count above 1. After force-stopping and relaunching the app process, the stored count remained 1. ADB logs contained no Muteora crash.

The notification visibility switch was not verified on device. Crash recovery after a forced crash was not tested. No screenshot was captured.

## Permission tile and notification refinement validation (2026-12-24)

Installed the updated debug APK on the same RMX2061 / Android 11 device. Tapping the status tile opened `Settings$NotificationAccessDetailsActivity` directly. Revoking access and returning caused the ongoing notification content to show `Inactive • Notification access required • Ads muted : 11`; restoring access and returning showed `Active • Spotify : Playing • Ads muted : 11`. In both states the notification title was exactly `Muteora`. The app's state glyph and text use green when granted and red when access is missing. The About UI and its strings/click handlers are absent from the source.

No screenshot was captured. The notification visibility switch and forced-crash recovery were not retested in this refinement pass. UI hierarchy collection returned `ERROR: could not get idle state`; the attempted touch did not change the visibility preference, so that control remains unverified on device.
