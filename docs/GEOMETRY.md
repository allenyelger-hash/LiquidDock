# Geometry

The complete four-slot strip uses the geometry below. Heights and widths scale from a single base height `H` in dp. The calibrated scale spans 308–422dp. On wider screens the strip keeps its maximum size. On narrower screens the bar retains the minimum calibrated size while the visible controls fit within 90% of the available width. Below that point the bar, slots and optional circular action shrink together. The bar is centered when displayed alone. Three and five slots are experimental and their proportions are uncalibrated.

| Constant | Expression | Meaning |
| --- | --- | --- |
| `K_DOCK_BODY` | `4.5800` | Base width over H |
| `K_DOCK_FAB` | `1.0000` | Circular action diameter over H |
| `K_DOCK_GAP` | `0.1860` | Action gap over H |
| `K_DOCK_TOTAL` | `K_DOCK_BODY + K_DOCK_FAB + K_DOCK_GAP = 5.7660` | Combined width over H |
| `K_STRIP_FILL` | `0.9000` | Combined width over effective strip width |
| `K_INSET_H` | `0.2150` | Horizontal list inset over H |
| `K_PILL_H` | `0.8560` | Resting pill height over H |
| `K_PILL_INSET_Y` | `(1 − K_PILL_H) * 0.5 = 0.0720` | Concentric margin over H |
| `K_LENS_H` | `1.1940` | Held lens height over H |
| `K_SLOT_4` | `(K_DOCK_BODY − 2 * K_INSET_H) / 4 = 1.0375` | Calibrated slot width over H |
| `K_REST_WIDTH_RATIO` | `2 * (K_INSET_H + 0.5 * K_SLOT_4 − K_PILL_INSET_Y) / K_SLOT_4 ≈ 1.27566` | Resting pill width over slot width |
| `K_PRESSED_WIDTH_RATIO` | `1.4150 * K_LENS_H / K_SLOT_4 ≈ 1.62844` | Held lens width over slot width |

The calibrated height is `clamp(stripWidth, 308dp, 422dp) * K_STRIP_FILL / K_DOCK_TOTAL`. Its upper bound for the current layout is `stripWidth * K_STRIP_FILL / visibleWidthRatio`, where the ratio is `K_DOCK_TOTAL` with the action and `K_DOCK_BODY` for the bar alone. The resting selection is approximately 1.546:1 and maintains the same left/right and top/bottom margin in the end slots. The held lens is 1.415:1 before velocity deformation. Base expansion is 0.045 on both axes and panel shift is capped at `0.055 * H`.

```text
actionWidth = if (hasAction) actionGap + actionDiameter else 0dp
sideRoom = (stripWidth − bodyWidth − actionWidth) / 2
endExpansionShift = slotWidth(4) * (1.5 * 0.045)
safeWidth = slotWidth(4) + 2 * (sideRoom + listInsetH − maxPanelShift − endExpansionShift − 0.5dp)
maxVelocityStretch = clamp(safeWidth / (slotWidth(4) * K_PRESSED_WIDTH_RATIO) − 1, 0, 0.157)
opticalInset = max(18dp, 0.145 * H + 9dp)
layoutHeight = H + 2 * opticalInset
```

The width scale is clamped one floating-point ULP below the capture envelope to stay within it after a dp conversion. The maximum height envelope is `1.04 * K_LENS_H * H`. Placement rounds the lens width and left edge together to keep the base and label passes aligned. Host content can reserve `layoutHeight + 12dp + 30dp` for the envelope, bottom gap and additional clearance.

| Strip dp | Base H | Base W | Gap | Slot W | Rest W | Held W | Held H | Layout H | Max stretch |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 308 | 48.07 | 220.18 | 8.94 | 49.88 | 63.63 | 81.22 | 57.40 | 84.07 | 8.75% |
| 320 | 49.95 | 228.76 | 9.29 | 51.82 | 66.11 | 84.39 | 59.64 | 85.95 | 8.79% |
| 360 | 56.19 | 257.36 | 10.45 | 58.30 | 74.37 | 94.94 | 67.09 | 92.19 | 8.93% |
| 393 | 61.34 | 280.95 | 11.41 | 63.64 | 81.19 | 103.64 | 73.24 | 97.34 | 9.01% |
| 411.4 | 64.21 | 294.10 | 11.94 | 66.62 | 84.99 | 108.49 | 76.67 | 100.84 | 9.06% |
| 422 | 65.87 | 301.68 | 12.25 | 68.34 | 87.18 | 111.29 | 78.65 | 102.97 | 9.08% |
| 480 | 65.87 | 301.68 | 12.25 | 68.34 | 87.18 | 111.29 | 78.65 | 102.97 | 15.70% |
| 600 | 65.87 | 301.68 | 12.25 | 68.34 | 87.18 | 111.29 | 78.65 | 102.97 | 15.70% |

Labels default to white semibold at `0.228 * H` converted to sp, with a line height of `0.375 * H` converted to sp and a low-alpha shadow. Labels and badges keep their own typography independently of the host theme. Badge font and line height are `0.18 * H` and `0.215 * H`. Action icon size is `0.415 * H`.
