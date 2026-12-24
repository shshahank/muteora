# UI implementation

## Dashboard

`MainActivity` builds a scrollable native Java Views page on a black canvas. A large clickable permission status tile leads, followed by Spotify state, the ad episode count, and grouped settings. The former About section is removed. Cards use flat charcoal surfaces, size-based eased corners, compact semibold type, and consistent 20dp page gutters. No runtime UI dependency was added.

## State and actions

- `MuteoraListener.hasListenerAccess()` parses Android's enabled notification-listener component list and checks for Muteora's exact service component.
- `MainActivity.onResume()` reads that platform state and updates the dashboard and status notification. There is no refresh timer.
- The entire status tile opens the app-specific Notification Listener detail page on API 30+ and the general listener settings page on earlier versions. The detail intent includes Muteora's listener component.
- The status dot is green when access is granted and red when access is missing. The visible Active/Inactive text remains alongside it.
- Spotify state is broadcast by the listener while the activity is resumed. The listener's active-session and playback behavior is unchanged.
- **Show status notification** remains an independent preference.

## Statistics

`ads_muted_count` remains app-private and aggregate only. The listener increments it after an advertisement reaches PLAYING while Muteora owns the stream mute. Early BUFFERING mute requests do not count; a later PLAYING callback can confirm the episode. The per-episode guard suppresses repeated callbacks and survives service rebinds. Normal metadata clears it; a live session replacement begins a new episode. No title, artist, or media ID is stored for statistics.

## Notification

The existing channel and notification ID remain in use. The title is `Muteora`. Main content combines permission state, concise Spotify state, and the ad count, such as `Active • Spotify : Playing • Ads muted : 12` or `Inactive • Notification access required • Ads muted : 12`. The existing visibility preference still cancels or shows the notification.

## Package identity

The source namespace and Android application ID are `com.shshahank.muteora`. This is a new Android application identity; existing installation data and Notification Access permission do not transfer automatically.
