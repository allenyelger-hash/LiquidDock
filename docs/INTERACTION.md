# Interaction

The bar has one drag owner. On the currently selected slot, a press lifts the lens on center. Horizontal movement thereafter tracks a continuous fractional slot position, with current leading direction and size accounted for. A click on the active tab does not dispatch a duplicate selection.

`DampedDragAnimation` keeps a persistent `withFrameNanos` loop. It evaluates `FloatSpringSpec` from the current position and velocity to the latest target over each elapsed frame. Retargeting updates the input to the existing loop so high-frequency touch moves continue to make progress. The first integration step is 16ms and a step is capped at 64ms.

| Response | Damping ratio / stiffness or timing |
| --- | --- |
| Drag position | `0.92 / 1600` |
| Tap, return and settle position | `0.82 / 600` |
| Input velocity tracking and decay | `1 / 1800`, `0.65 / 320` |
| Press progress and X/Y shape | `0.94 / 430`, `0.92 / 420`, `0.94 / 420` |
| Release progress and X/Y shape | `0.90 / 460`, `0.78 / 470`, `0.76 / 470` |
| Panel return | `0.62 / 320` |
| Live dwell on a new slot | `95ms` |
| Held velocity idle timeout | `90ms` |
| Material clarity | `120ms`, FastOutSlowIn |

A slot held for at least 95ms selects live, while a fast sweep can pass across intermediate slots. Release commits the final slot; cancellation clears pending dwell and returns to the owned selection. An external selection change during a hold wins over pending gesture callbacks. A new press or retarget cancels superseded animation jobs, and removing the composable cancels its frame work.

`speed = clamp(abs(velocity) / 12, 0, 1)` drives up to 11.8% height compression and the geometry's bounded horizontal stretch. After 90ms without input, the frame clock starts restoring the shape while the gesture remains held.

During release, the position spring finishes its move before optical and shape settling complete. `geomLift = clamp((lensScaleY − 1) / max(pressedHeight / pillHeight − 1, 0.05), 0, 1.15)`. `dockLensLift` blends `0.78 * geomLift + 0.22 * max(pressProgress, 0)`, clamped to `[0, 1.15]`. When lift falls through 0.14 the lens becomes progressively transparent. The two passes keep optical refraction as long as the geometry overhangs and hand off together as the lens returns to the base.
