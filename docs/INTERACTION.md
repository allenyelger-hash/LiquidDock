# Interaction

The selected slot lifts under an off-center press without translating. Pressing another slot lifts the current capsule in place and starts the tap pulse on release. Accessibility clicks and external changes to `selectedIndex` enter the same tap trajectory. A gesture enters drag after a horizontal excursion greater than `0.043H`. Vertical motion alone neither changes the slot nor cancels the gesture.

`DampedDragAnimation` owns one `withFrameNanos` integrator for all motion channels. `stepSpringExact` carries position and velocity through the underdamped, critical and overdamped solutions. At the default animation scale, frame time comes from successive timestamps and is clamped to `[10 μs, 50 ms]`. The Compose motion duration scale changes the rate of visual transitions. At scale zero the next frame displays the held, dragged or resting geometry immediately. MOVE events update the existing target, so a 240 Hz input stream cannot restart or starve the loop. Composition disposal cancels frame work and the dwell timer.

| Channel | Target | Natural frequency (rad/s) | Damping ratio |
| --- | --- | ---: | ---: |
| Lift width | `W_hold` | 22.84 | 0.890 |
| Lift height | `H_hold` | 29.65 | 1.172 |
| Release width | `lerp(W_rest, W_hold, hold)` | 25.43 | 0.998 |
| Release height | `lerp(H_rest, H_hold, hold)` | 17.27 | 0.772 |
| Release center | Owned slot | 11.31 | 0.861 |
| Held center | Finger target | 45.0 | 1.0 |
| Drag area | `A_hold` | 25.0 | 1.0 |
| Drag strain | `0.00986·abs(vx)/H + eps_wall` | 12.24 | 0.22 |
| Base expansion and return | Frozen expansion / `hold` (release) or neutral | 20.74 | 0.648 / 0.750 |
| Tap leading edge | Target center plus half rest width in the direction of travel | 17.10 | 0.739 |
| Tap width pulse | `min(1.1153·W_hold, maxWidth)`, then rest at 152.4 ms | 21.40 / 12.54 | 1.555 / 0.532 |
| Tap area pulse | `A_hold`, then rest at 132.7 ms | 22.55 / 15.31 | 0.954 / 0.860 |
| Material lift / release | Held glass / resting pill | 22.0 / 26.0 | 1.0 |

The drag starts from the current capsule area and log aspect ratio, including their derivatives. Speed below `0.18H/s` contributes zero drive. With `rho = (W_hold/H_hold) · exp(2·eps)`, the inverse area gives `h = sqrt(A / (rho − 1 + π/4))` and `w = rho·h`. Strain is bounded to `[-0.14, 0.18]` and the aspect ratio is further constrained by the capture envelope. The tap computes `h` from the smaller root of `(1 − π/4)·h² − w·h + A = 0`. It uses a phase split inside a frame when a pulse turns.

All coordinates use the dock's geometry at the active density. `W_rest` and `W_hold` are the slot width times the frozen width ratios. Heights come from the resting and pressed pill heights. A standard capsule has area `h·max(w − h, 0) + π·h²/4`. The tap keeps the vertical center on the base center. On reversal, the new leading-edge state includes the signed half-width derivative so the center velocity carries through the change of coordinates. A press during return also inherits the current dimensions, base expansion and their velocities.

The wall target uses `0.35·delta·(0.55H) / (0.55H + 0.35·abs(delta))`. Up to `−0.06` strain compresses the bubble at the wall. The base follows a quarter of the compressed displacement within `maxPanelShift`. The capture envelope caps width and height and also accounts for the rendered center, base scaling and panel offset. Its horizontal allowance uses the space left by the dock and any visible action button. If that space runs out, both resting end slots remain reachable.

A slot held for at least 95 ms of real frame time requests selection. Fast sweeps can skip intermediate slots. When the dragging finger lifts and another remains down, the remaining finger's position determines the slot, including on immediate release. Release requests the final slot. The lens settles on the host's selected index, including when the host declines a request or accepts it later. Cancellation clears dwell and returns to the currently owned selection. An external selection during a hold cancels the pending dwell and owns the destination. Logical slot order works in LTR and RTL.

Material transitions use a critically damped spring (`ω₀ = 22.0 rad/s` on rise, `26.0 rad/s` on release) so both lift and return keep `C¹` continuity without a steep frame-1 jump. During release, a `smoothstep` arrival `hold` across `0.06–0.36` slots is sampled at the midpoint of the release center spring's energy radius `hypot(center − target, velocity / 11.31)`, keeping width, height, base expansion and glass material elevated monotonically across brisk target-crossing flicks so the capsule shrinks and tints back in unison near arrival (while release base damping stays at `0.750`). A tap charges the same material spring for 158 ms (with a 65% base target) before releasing; during a tap's post-158 ms decay, midpoint `smoothstep` arrival hold on position error applies to the `glass` channel only. While motion is active (`!isSettled`), the foreground lens remains mounted over any base overhang or size deviation larger than 1 px from rest; once motion enters `Idle` (`isSettled = true`), or once contained at resting size with effective mix at or below 0.001, ownership returns to the static base selection pill.
