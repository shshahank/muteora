# Component catalogue (upstream file names, for orientation only)

| Component (file in `ui/component/`) | Look and size | State / behaviour | Depends on | Reuse |
|---|---|---|---|---|
| PopupSheet | top radius 24, max 86% h | stack of frames; see interaction spec | spring motion, sheet handle | Core |
| BottomSheet | top radius 16, pill 64h r20 | 3 anchors | spring motion, haptics | Expandable bar pattern |
| SheetHandle | bar 120×5, arrow 44×10, row 16 grabber, white 70% | bends while pulled | — | Core |
| FrostedGlass + GlassKit | #131313 78%, blur 48px | quality and API ladder | RenderNode | Core |
| ProgressiveBlur | gradient blur headers/bars | on/off setting; flat bar fallback: 16% white 1dp edge, 0.45 scrim | AGSL | Optional |
| AppNavigation + NavPill | floating capsule 64h, side 24, icons 22–24, inset 8, gap 4 | selected, lifted, dragged | glass | Core |
| SubSettingsScaffold | title area 118, back 40 circle, search pill 52h r26, page 20 | title shrinks to 0.62 with blur morph up to 26px; search collapses to circle | ProgressiveBlur | Core |
| SettingsGroup | grouped card r28 / classic r20; 32 icon circle #E5E5EA with 16–20 dark icon; row 20×14 | visibility animation, highlight flash | Material Card | Core |
| AppSwitch | 52×32 track, 24 thumb, 1dp border | on/off/disabled 38%; off track transparent | haptics | Core |
| TopToast | top pill r30, min 68h, 46 art tile r13 | one at a time, undo, swipe up >28dp dismisses | global toaster | Core |
| Menu rows | r16, 14×14, 14sp, gap 8 | press highlight | — | Core |
| NavigationTitle (section header) | r16 click area, 8×8; small outlined button 28h r12 | optional action | — | Core |
| ChipsRow | radius 8 → 20 selected, check icon, gap 8 | single select | Material FilterChip | Core |
| SwipeActions | pills, edge inset 10, gap 8, idle white 12% | colour per action | — | Core |
| RevealOnAppear / shimmer | bones #D9D9D9 22% | skeleton → content | shimmer | Core |
| EmptyPlaceholder | 64 icon, 12 gap | static | — | Core |
| Dialog | 24 padding, 16/24 spacing | Material surface | M3 | Core |
| SearchBar | input 48h | expanded/collapsed | M3 | Core |
| TouchFeedback | rounded highlight 12% white, no ripple look; pressBounce; remote focus stroke 2dp r20 | — | — | Core |
| Press3D | tilt toward finger | press | — | Accent cards only |
| ContainerTransform | card grows into page, radius follows bounds, predictive-back scrubbable | shared bounds | SharedTransition | Optional |
| HideOnScrollFAB | 40 buttons, 16 padding, 12 gap | hides on scroll | — | Optional |
| Player-only: MorphingCover, seekbars (Squiggly/Wavy/Player), lyrics, queue, turntable | — | — | media | Excluded from skill |

Not traced in this pass (UNKNOWN): context-menu anchoring, text-field styling in forms, the click-wheel (iPod) interface, lyrics rendering, shared-element file internals, TV UI.
