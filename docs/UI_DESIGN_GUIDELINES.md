# Muteora UI design guidelines

Muteora uses a compact monochrome visual system based on black page surfaces, charcoal containers, bold typography, and clear spacing. Build screens with native Android Java Views and keep each screen focused on the task it supports.

## Colours

| Token | Value | Use |
|---|---:|---|
| Background | `#000000` | Main page and system bars |
| Surface | `#1A1A1A` | Main cards and grouped sections |
| Row surface | `#161619` | Nested settings and link rows |
| Primary text | `#FFFFFF` | Main headings, values, and labels |
| Secondary text | `#B0B0B0` | Supporting copy and metadata |
| Neutral accent | `#E0E0E0` | Theme controls and selected state |
| Active status | `#34C759` | Granted Notification Access indicator |
| Inactive status | `#FF453A` | Missing Notification Access indicator |
| Icons | `#B0B0B0` | Neutral grey icon strokes |

Use green and red only for the permission state. Keep Active and Inactive labels visible so colour is never the only signal. Avoid gradients, shadows, and decorative colour washes.

## Typography

Use the Android system sans family so text respects user font settings and no font dependency is needed. Use medium or semibold weights with compact negative letter spacing for headings. A large screen title is about 36–40sp; prominent status values are about 40–44sp; section titles are 18–22sp; body text is 14–16sp; metadata and labels are 11–13sp. Let text wrap and scale; do not constrain text to fixed-height boxes.

## Spacing and layout

Use a 20dp page gutter and a small spacing scale: 4, 8, 12, 16, 20, 24, and 32dp. Align card edges and row content consistently. Keep enough vertical separation to make section boundaries clear without adding empty decoration.

Use a size-based corner system with eased, squircle-like cubic curves rather than a circular round-rectangle arc. The large status tile uses 22dp, the counter surface 18dp, grouped settings 22dp, and inset setting rows 12dp. Limit each radius to half the component's smaller dimension. Use the same corner geometry for a surface and its pressed ripple mask. This keeps nested surfaces related while preserving a visible parent/child hierarchy.

Use 64dp minimum height for primary settings and link rows. Give rows about 14–20dp horizontal padding. Keep interactive controls at least 48dp high and provide a useful content description.

## Cards and components

- Use flat tonal cards with no elevation and the size-based corner system above.
- Keep the green/red status dot near its label and pair every visual state with text.
- Make a status tile clickable only when it opens the corresponding system setting directly; include a clear content description and pressed feedback clipped to its shape.
- Group related settings together. Use a clear label, short supporting description, and a trailing control or chevron.
- Keep switches for independent preferences. Do not add a global mode control where Android permission already defines availability.
- Keep counters secondary to the primary screen state.
- Use static Views for status and settings content. Add motion only when it clarifies a direct user action.

## Native Android Java Views

Build screens with platform Views and existing project dependencies. Prefer `LinearLayout`, `ScrollView`, `TextView`, and platform controls for straightforward pages. Use dp for layout and sp for text. Support API 23 and system font scaling. Query platform state at lifecycle boundaries or in response to explicit events; do not add polling or timers for state that Android exposes directly.

## Visual fidelity and minimalism

When implementing a researched design, preserve its actual proportions, hierarchy, typography, surface tones, and spacing. Adapt only components that fit Muteora's purpose. Do not add irrelevant navigation, artwork, animations, blur, or controls. Keep copy short and plain, preserve existing behavior, and verify the built screen against the documented design tokens.
