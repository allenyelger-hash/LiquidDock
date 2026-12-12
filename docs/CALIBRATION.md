# Calibration

LiquidDock fits a screen-space optical transfer to observable behavior. The fitted displacement, color mixing, and falloff are shader parameters. The physical index of refraction and exact touch timing cannot be recovered from these frames.

When comparing against a reference clip, use the same viewport and density. Compare motion using the video's presentation timestamps. Compare contour crossings in units of `H` and pair luma patches to reduce compression sensitivity.

For Android, use the four-slot base height as `H`. The base is `4.5800H` wide, with `W_rest ≈ 1.3235H` and `W_hold ≈ 1.6895H` derived from the slot widths. The geometry guide gives the remaining dimensions, the interaction guide gives the motion targets and spring constants, and the optics guide lists the normalized shader parameters. [Geometry](GEOMETRY.md) · [Interaction](INTERACTION.md) · [Optics](OPTICS.md)

| Background | Inspect |
| --- | --- |
| Dark | Inward shoulder and rail bend, narrow trench, thin brighter rim, and readable central white strokes. |
| Mid and colored | Chroma retention, spectral softening around crossed strokes and badge edges, and a continuous response to changing page luma. |
| Bright | Clean overhang, restrained neutral veil and lower cast shadow, smooth Fresnel roll-off and no clipping plateau. |

Run `./gradlew :liquid-dock:testDebugUnitTest assembleDebug lint`. For device evidence run `./gradlew :liquid-dock:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.dockEvidence=true` with an API 33+ device. Use matching viewport bounds and density, freeze the Compose clock for controlled frames, and wait for the renderer to commit before sampling. Gradle copies the PNGs, CSVs and live input timeline to `liquid-dock/build/outputs/connected_android_test_additional_output/debugAndroidTest/connected/<device>/dock-evidence/` on the host before uninstalling the test APK. Copy this folder to keep a particular run across later builds. For manual instrumentation, supply `additionalTestOutputDir` or collect `dock-evidence` from the test app's external files directory before uninstalling.

After a full device evidence run, `./gradlew :liquid-dock:verifyDockEvidence` reads back a controlled optical capture, a live gesture capture and the fold measurements from each device's host directory. It can run with the emulator disconnected.

For the M3 measurements, use the generated `m3-fold-metrics.csv`, `m3-fold-sweep.png`, and `m3-squashed-bevel.png` to compare rail displacement and ink width against the unwarped fixture. Compare the sign of `R−B` at the upper and lower stroke ends across the opposing arcs. Use `glyph-luminance.csv` and `bright-fill-handoff.csv` for glyph and fill continuity during handoff, `end-slot-separation-metrics.csv` for the outline gap, and the static rim and shadow metrics for the base and action. Inspect the synthetic step frames and live motion separately for clipping, detached color streaks and unexpected glyph duplication. Repeat at fractional density to check the recording parity. [Capture fixtures and measurement code](../liquid-dock/src/androidTest/java/io/github/allenyelgerhash/liquiddock/DockVisualEvidenceTest.kt)

The primary tuning points are the strain damping ratio (0.22, usable range 0.18–0.30) in `DockMotion.step`, and the `psf` and `dispersion` vectors in the two shaders in `DockLens.kt`. Keep both tangential signs and the spectral weight normalization when adjusting the strength. [Motion implementation](../liquid-dock/src/main/java/io/github/allenyelgerhash/liquiddock/internal/DampedDragAnimation.kt) · [Optics implementation](../liquid-dock/src/main/java/io/github/allenyelgerhash/liquiddock/internal/DockLens.kt)

## Controlled render measurements

The pre-M3 README figure uses PNG captures and metrics from the four-slot `DockVisualEvidenceTest` fixtures on an Android API 34 emulator. The plots describe those controlled Android renders. The iOS reference video has its own calibration procedure above. [Figure](media/optical-characterization.png) · [Sampled data (CSV)](evidence/optical-characterization.csv)

| Panel | Sampling method |
| --- | --- |
| A · Vertical luma | Take the row mean across columns 290–330 of each 1290 × 380 resting strip, between the first and second labels. Use Rec. 709 weights on the captured RGB channels normalized to 0–1. Divide vertical displacement from the crop center by the 198 px base height `H`. |
| B · Shadow falloff | Subtract the mean luma of each shadow region from the bare background mean. The near region is 0.018–0.065 `H` below the base and the ambient region is 0.12–0.20 `H` below it. Both use the central half of the base width. |
| C · Color separation | In a dark-background held-lens fixture, report the minimum and maximum of `(R − B) / 255` in each test patch. The chart shows patch ranges across the four shoulders, two rim centers, and selected text. |
| D · Label brightness | Average the normalized RGB channel mean of the 12 brightest pixels inside the selected label bounds. Sample once at rest, 18 times during press, and 18 times after release. Time is the Compose test clock and the gap between the two traces covers the hold. The test requires each sample to exceed 0.90. |
