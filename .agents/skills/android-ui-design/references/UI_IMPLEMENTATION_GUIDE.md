# Android implementation guide

Treat these research notes as visual evidence only. They are not compiled code. Implement the visual values independently with the target project's platform and licensing constraints.

## Java Views

- Build straightforward screens with `ScrollView`, `LinearLayout`, `TextView`, and platform controls.
- Keep layout values in dp and text sizes in sp. Allow text to wrap and respect system font scaling.
- Use flat solid surfaces for cards. Do not add blur, stacked sheets, or spring effects unless the screen needs them and the minimum API supports them.
- For status, use a label, a small dot, and a supporting line so the state remains clear without colour.
- Keep settings rows aligned, with a short title, optional detail, and a trailing control or chevron. Give touch targets at least 48dp height.
- Verify permission state from the Android component/access state at lifecycle boundaries. Do not infer permission from a running service or cached status.

## Platform limits

`View.setRenderEffect()` blurs the view itself. A true backdrop blur needs a captured background and API-specific handling. Prefer a solid tonal surface when blur is not essential. Avoid adding a library solely to create a visual effect.

The source research did not include a runtime validation of these implementation notes. Run the target project's own build and device checks after applying them.
