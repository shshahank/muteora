---
name: android-ui-design
description: Build and refine concise, visually consistent Android interfaces with native Java Views.
---

# Android UI design

Use this skill when implementing or reviewing an Android screen in Muteora or another small native Android app.

## Start with the design evidence

1. Read the supplied design tokens, screen analysis, and component notes before changing layout.
2. Map each visual pattern to an actual screen and task. Keep unrelated components out.
3. Preserve the documented proportions, typography, colour, spacing, and states; do not substitute a generic theme.
4. Inspect the existing Views, resources, and lifecycle before editing. Preserve working behavior and user changes.

## Visual system

- Use black page backgrounds and tonal charcoal surfaces. Keep cards flat without shadows.
- Use white primary text and grey supporting text. Reserve colour for a meaningful state or action.
- Use large, left-aligned semibold headings with compact letter spacing. Keep body copy clear and concise.
- Keep a consistent 20dp page gutter and use a small spacing scale: 4, 8, 12, 16, 20, 24, and 32dp.
- Use eased cubic corner paths for squircle-like corners, not a circular round-rectangle arc. Scale radii by component size: about 22dp for a large status tile or group, 18dp for a compact summary surface, and 12dp for nested rows. Limit radius to half the smaller dimension and reuse the same path for pressed ripple masks.
- Keep status labels explicit and counters secondary to the screen's primary state.
- Use semantic green and red only for the states they represent; retain a text label beside each state indicator.
- Avoid decorative gradients, blur, artwork, shadows, animation, and controls without a clear task purpose.

## Components and states

- Status tiles pair a visible label with a small state dot and a short supporting caption.
- A permission status tile may be clickable when it opens the corresponding Android settings page directly. Make the full tile focusable and clickable, add a state-aware content description, and clip ripple feedback to its corner shape.
- Settings rows use a readable title, optional short description, and trailing control or chevron.
- Keep interactive rows and switches at least 48dp high; 64dp rows suit grouped settings.
- Represent Active, Inactive, loading, empty, and unavailable states with concise text and appropriate contrast.
- Keep independent preferences independent. Do not add global switches that duplicate platform permission state.

## Native Java Views

- Use platform Views such as `LinearLayout`, `ScrollView`, `TextView`, and platform controls for straightforward screens.
- Use dp for layout and sp for text. Let system font scaling work; avoid fixed-height text boxes.
- Support the project's minimum Android API and avoid adding dependencies for simple styling.
- Read changing platform state on lifecycle events or explicit callbacks. Do not use polling or timers when the platform provides event-driven state.
- Use content descriptions for controls whose purpose is not fully conveyed by their visible label.

## Muteora implementation notes

- The dashboard status is based on Android's enabled NotificationListenerService component state and refreshes in `MainActivity.onResume()`.
- The ongoing notification keeps the title `Muteora`; permission and Spotify state belong in its content text.
- Keep Spotify classification, playback handling, ad counting, mute ownership, and recovery separate from visual layout code.
- Developer branding is exactly `SHSHAHAИK`; preserve the specified GitHub and Spotify URLs.

## Review

Before finishing, compare the result with the supplied design evidence, check all states and touch areas, scan for obsolete labels, run the requested build checks, and review the final diff. Never capture screenshots unless the user explicitly asks; Muteora screenshots are captured manually by the user.
