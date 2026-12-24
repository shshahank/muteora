# Design system (all values VERIFIED_SOURCE unless marked)

## Character
Dark only, neutral greyscale, colour comes from content artwork. Heavy tight type, large rounded cards, floating frosted chrome, critically damped motion. Light scheme exists but `ForceDarkTheme = true`.

## Color
| Token | Value |
|---|---|
| background / surface | #000000 |
| surfaceVariant | #1A1A1A |
| onSurface | #FFFFFF |
| primary / onPrimary | #E0E0E0 / #000000 |
| primaryContainer | #333333 |
| secondary / secondaryContainer | #B0B0B0 / #2C2C2C |
| seed/default theme colour | #8E8E8E |
| sheet surface / sheet row | #0B0B0C / #161619 |
| chrome glass | #131313 |
| toast | #1E1E1E (error #EE5A52) |
| header pill / back button | #2C2C2E |
| settings cluster pill | #282830 |
| switch grey | #8E8E93 |
| highlight on press | white 12% |
| nav lit pill | white 10% |
| chrome hairline | white 5%, 2 **px** |
| chrome shadow | black 12%, radius 6.3dp, spread 2dp |
| disabled | 38% alpha |

Semantic swipe colours: queue #34C759, save #9B72F2, download #0A84FF, play-next #FF9F0A, playlist #FF375F, details #5AC8FA, remove #FF453A.

Dynamic colour: Android Palette on artwork (8 swatches for theme colour, 64 for a two-stop gradient, fallback #595959→#0D0D0D), scored by material-kolor. Page accent washes chrome at 0.55.

## Typography
Family: Inter (bundled). **Every role is SemiBold with letter spacing −0.05em.** Toast title overrides: Bold 17sp, −0.6sp.

| Role | size/line (sp) |
|---|---|
| display L/M/S | 57/64, 45/52, 36/44 |
| headline L/M/S | 32/40, 28/36, 24/32 |
| title L/M/S | 22/28, 16/24, 14/20 |
| body L/M/S | 16/24, 14/20, 12/16 |
| label L/M/S | 14/20, 12/16, 11/16 |

## Spacing and size
Page padding 20dp (settings). Settings row 20×14dp. Menu row 14×14dp, list gap 8dp. List item 64dp, thumbnail 48dp, grid thumbnail 164dp, album 144dp, app bar 64dp, floating nav 64dp, nav side padding 24dp, mini player 64dp with 4dp gap, input 48dp, search bar 52dp, back button 40dp, player horizontal padding 32dp. Recurring steps: 4, 8, 12, 14, 16, 20, 24.

## Corner radius
list thumbnail 6dp · grid thumbnail 12dp · menu row / section header 16dp · player sheet top 16dp · settings classic card 20dp · mini player 20dp · cluster pill 22dp · popup sheet top 24dp (tablet 28dp all) · search pill 26dp · grouped card 28dp · home card 25dp · toast 30dp · nav bar 50% · floating sheet 28dp.

## Elevation
Cards are flat (0dp); separation is by surface tone. Shadows only on floating things: chrome (above), toast (14dp, black).

## Glass recipe
1. Record the content behind into a RenderNode (`glassRoot`).
2. Draw that node offset into the chrome's bounds, over an opaque #131313 foundation.
3. Blur radius 48 (**pixels**, `RenderEffect`), at 1/2 resolution for radius ≥16, 1/4 for ≥64 (low quality: 1/4 from 32).
4. Sample a margin around the chrome ("bleed", snapped to 16px) on high quality to avoid edge smear.
5. Tint #131313 at 78%. Add 3.5% noise (64px tile) on high quality.
6. 2px white 5% inner stroke + soft shadow.

Fallbacks: API 31+ RenderEffect; API 29–30 GL fallback for live blur; below that or blur off, solid fill. AGSL needs API 33+. On API ≤34 cached blurs are clamped to 54px. Blur is quantised in 0.5/1/2/4px steps so effects can be cached; ≤0.5px means no effect.

Progressive (gradient) blur: AGSL, radius = max·t², separable, 25 taps at 0.25σ (`ProgressiveBlur.kt`). Collapsing header uses max 40, two steps.

Sheet top fade: alphas 0.94, 0.8, 0.5, 0.18, 0 at stops 0, .3, .55, .8, 1.
