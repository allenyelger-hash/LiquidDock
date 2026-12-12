# Changelog

## Unreleased

- Exposed `DockBottomGap`, `dockOccupiedHeight()`, and `dockClear()` so hosts can reserve space for the dock and its optical overhang.
- Refined tap, hold, and drag transitions. Accessibility clicks and app-driven selection now use the tap motion, and a system animation scale of zero shows the new geometry immediately.
- Fixed pointer handoff during drags and restored the host selection when it declines a tab change.
- Recalibrated API 33+ backdrop and label refraction across the continuous capsule contour, including a smoother handoff to the resting selection tint.
- Rebuilt the offline recording sample around Home and Friends video feeds, Messages, and a scrollable profile. Local media can be imported at build time with `liquidDock.sampleMediaDir`.
- Adjusted the dock for narrow windows with or without the action button. Messages and Profile respect horizontal system insets in landscape.
- Reduced sample tab-switch work by reusing one video player across the feeds and decoding uncached thumbnails one at a time.
- Kept visited sample pages ready for tab switches, used smaller avatar textures, and skipped audio decoding for muted playback.

## 0.1.0

- First public version of the Jetpack Compose `LiquidDock` library with Maven publishing support.
- Four calibrated text slots, optional count badges, haptic feedback, customizable foreground colors, and a circular action button.
- Independent page and label refraction on API 33+, with live blur (API 31–32) and static tint (API 26–30) fallbacks.
- Continuous gestures with live hover selection, spring settling, host-rejection reconciliation, and external selection handoff.
- Public layout clearance helpers (`LiquidDockDefaults.occupiedHeight`, `LiquidDockDefaults.contentClearance`) and narrow-screen scaling.
- Offline sample stage with R8 release verification and automated geometry, interaction, and optical evidence tests.
