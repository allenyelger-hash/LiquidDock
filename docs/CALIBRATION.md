# Calibration

LiquidDock fits a screen-space optical transfer to observable behavior. The fitted displacement, color mixing, and falloff are shader parameters. The physical index of refraction and exact touch timing cannot be recovered from these frames.

The reference is a 1290 × 340 crop. Its stream advertises 60fps and averages 53.38fps across 718 frames with variable frame intervals. Extract frames without rewriting timestamps and use presentation timestamps for motion timing. Group static and moving sections using frame differences, then compare corresponding phases of press, travel and release. Measure edges along opposing normals with a subpixel midpoint crossing. Use patch medians and pair samples on both sides to reduce the influence of video compression and chroma subsampling. Treat footage geometry and luminance as measurements and optical model parameters as fitted values.

| Background | Inspect |
| --- | --- |
| Dark | Tight outer side line, symmetric shoulders, narrow top/bottom crests with a brighter top, readable white strokes and circular action rim. |
| Mid and colored | Background hue survives through the glass, chromatic separation is concentrated at intersections and bent strokes, no hard color seam at the shoulders. |
| Bright | Soft shoulder transitions remain visible across the crown and there is no broad clipping stripe. Raised lens rim remains legible, with no second glyph image around the upper outside arc. |

Across all backgrounds, check center magnification with straight marks and glyphs, even overhang, a clear gap around the base endcaps, and continuous symmetric contours. Verify a held press, a slower drag that dwells, a quick sweep, reverse travel, cancellation, external selection, and material handoff back to the resting capsule. A synthetic badge can expose one-sided color displacement or double sampling.

Compare equal device dimensions, density, host position, labels, and background. Freeze the animation clock for reproducible motion phases and capture after the GPU commits the frame. Full-frame pixel difference and an amplified difference map show renderer parity. Separately use live captures to inspect continuity under real touch input.

## Controlled render measurements

The README figure uses PNG captures and metrics from the four-slot `DockVisualEvidenceTest` fixtures on an Android API 34 emulator. The plots describe those controlled Android renders. The iOS reference video has its own calibration procedure above. [Figure](media/optical-characterization.png) · [Sampled data (CSV)](evidence/optical-characterization.csv)

| Panel | Sampling method |
| --- | --- |
| A · Vertical luma | Take the row mean across columns 290–330 of each 1290 × 380 resting strip, between the first and second labels. Use Rec. 709 weights on the captured RGB channels normalized to 0–1. Divide vertical displacement from the crop center by the 198 px base height `H`. |
| B · Shadow falloff | Subtract the mean luma of each shadow region from the bare background mean. The near region is 0.018–0.065 `H` below the base and the ambient region is 0.12–0.20 `H` below it. Both use the central half of the base width. |
| C · Color separation | In a dark-background held-lens fixture, report the minimum and maximum of `(R − B) / 255` in each test patch. The chart shows patch ranges across the four shoulders, two rim centers, and selected text. |
| D · Label brightness | Average the normalized RGB channel mean of the 12 brightest pixels inside the selected label bounds. Sample once at rest, 18 times during press, and 18 times after release. Time is the Compose test clock and the gap between the two traces covers the hold. The test requires each sample to exceed 0.90. |
