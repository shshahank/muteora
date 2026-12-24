# Interaction and motion (VERIFIED_SOURCE; "APK" = also found in shipped bytecode). Nothing here was VERIFIED_RUNTIME.

## Spring tokens (dampingRatio / stiffness; all APK)
| Token | Values | Threshold | Use |
|---|---|---|---|
| Sheet | 0.92 / 340 | 0.0005 | sheets, overlays, size changes |
| PlayerSheetDp | 0.98 / 240 | 0.05dp | full-screen expand |
| NavSlide | 0.92 / 420 | default | screen slide |
| NavFade | 1.0 / 480 | default | screen fade |
| Header | 0.90 / 360 | 0.001 | collapsing chrome |
| Morph | 0.88 / 300 | 0.0005 | morphs, page switches |
| Snappy | 0.82 / 460 | 0.001 | press, badges |

## Other motion
| Thing | Spec |
|---|---|
| Card → page open | spring 0.88 / 150 (APK) |
| Card → page close | tween 600ms, cubic-bezier(0.26,0.04,0,1) (APK) |
| Page behind card | scale to 0.92, same clocks |
| Screen change | slide 1/8 width + fade; direction follows tab order |
| Player page open / close | 0.84/290, 0.96/340 (APK) |
| Player sheet horizontal | 0.90/320 |
| Nav pill | leading edge 0.82/700, trailing 0.82/320 (stretch); rise 0.55/420; settle 0.7/300; fade tween 200 (APK for first three) |
| Nav fold on scroll | 0.8/300 |
| Press highlight | in 90ms (quick tap: flash 70ms), out 340ms |
| Press bounce | down 1.0/1600, release 0.38/520 |
| 3D press | scale 0.97, tilt 7°, 1.0/420, camera distance 3×width |
| Mini player press | scale 0.97, tilt 6° |
| Switch | tween 150 |
| Settings row show/hide | tween 300 expand+fade; highlight tween 450 |
| Toast | in 0.76/420 + scale from 0.92 (0.80/420); out 0.94/420 |
| Grab bar bend | 0.82/420 |
| Chips | radius 8→20dp, medium-bouncy medium-stiffness |
| Loading reveal | bones out 280ms, content in 520ms after 120ms gap, slide 20dp, bezier(0.2,0,0,1), shimmer 2000ms linear |

Global: every animation reads a duration scale = system scale / user speed (0.5×–2×); 0 when animations are off. `smoothFrames` caps a frame step at 25ms so motion slows instead of jumping.

## Popup sheet stack
Closed → (show) measure off-screen → spring in (offset 1→0) → Open → (another show) → Receded behind → (top closes) Open → Closing → removed.
- offset is a fraction of travel; drag changes it 1:1.
- Release: velocity > +1200px/s closes, < −1200 reopens, otherwise closes past 35% travel. Release velocity feeds the spring.
- Frame behind: scale 1 − 0.1·depth (depth capped 2), origin top-centre, peeks 24dp above the one in front, fades out past depth 1, surface lerps #0B0B0C → #161619.
- App behind: scale 1 − 0.08·presence, corners up to 28dp, black scrim 0.5·presence.
- Max height 86% of screen. Phones bottom-attached; ≥600dp centred; landscape floating card ≤380dp wide, 18dp margin. Keyboard lifts the sheet.
- Content overscroll at top drags the sheet (finger input only, not fling momentum). Back closes the front sheet; a locked sheet swallows back. Exit cannot be interrupted.
- Grab bar turns into a down arrow after 1.5% pull.

## Expandable (player) sheet
Dismissed ↔ Collapsed (64dp pill) ↔ Expanded.
- Drag commits after 8dp past slop. Release faster than 300dp/s follows direction; else close needs 36dp down, open needs 36dp up. A quick flick (>900dp/s, >12dp) closes. Mini player dismiss needs 48dp down.
- Settle: critically damped, stiffness ω², ω = clamp(max(15.5, speed/distance), 15.5, 42). No overshoot.
- Pill inset/corners lerp to full screen with progress; background alpha = 1.4·√(max(p,0.1) − 0.1); pill hairline/shadow gone by p=0.08.
- Nested scroll: list at top + finger drag down (>3px per move or accumulated pull) collapses.

Rubber band: f(x) = sign(x)·(1 − 1/(0.55|x|/reach + 1))·reach.

## Navigation gestures
Finger on nav bar lifts the pill (grows 3dp, brighter ×1.7); horizontal drag carries it and picks the tab on release. Mini player swipe past ±56dp skips (module nav bar variant).

## Haptics (`HapticCue`)
Uses VibrationEffect primitives with fallbacks. Scale shown strong/soft: SHEET_OPEN thud 0.78/0.36; SHEET_CLOSE low-tick 0.56/0.26; TOGGLE_ON low-tick 0.50/0.22 + click 0.88/0.44 after 16ms; TOGGLE_OFF low-tick 0.68/0.32; CONFIRM tick + click(40ms); REJECT two thuds (48ms); LONG_PRESS thud 0.95/0.48. Fallback one-shot: open 16/11ms amp 156/54, close 11/7ms amp 105/34.
