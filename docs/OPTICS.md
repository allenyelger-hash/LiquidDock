# Optics

The same G2 capsule contour drives Compose drawing and shader-space sampling. The signed distance `sdG2Capsule` is negative inside, zero at the silhouette and positive outside. The gradient supplies a normal without discontinuities on the shoulder. The signed distance degenerates to a circle when both half extents match, so the same base material works on the circular action.

## Base and action

Backdrop applies vibrancy, blur and a depth-enabled lens before the base shader remaps transmission and scattering. On API 33+, blur is `0.090 * H` and the Backdrop lens uses `(0.205 * H, 0.28 * H)`. Pressing adjusts transmittance and small-angle scattering uniformly across the base. The local resting selection is luminance adaptive and uses `1 − smoothstep(-0.80, 0.80, pillSd)` in pixel space.

| Term | Formula or parameters |
| --- | --- |
| Side-facing factor | `(1 − ny²) * smoothstep(0.10, 0.60, sideTurn)` |
| Outer dark edge | `grazeStr * sideFacing * exp(−depthDp / shadowDepthDp)` |
| Dark-edge depth | `mix(0.18, 0.30, sideFacing²)` dp |
| Grazing strength | `mix(mix(0.96, 0.27, bright), 0.11, veryBright)` |
| Symmetric two-lobe Fresnel crest | `ny² * (0.56 + 0.44 * exp(−sideTurn / 0.038))` |
| Crest peak | `0.32 + 0.0110 * H * sideTurn` dp |
| Crest width toward the sides | `mix(1.0, 0.64, sideTurn)` |
| Soft knee by channel | `knee = 0.56 * (1 − rgb)` and `rem = max(1 − rgb − knee, 0.0001)` |
| Crest addition by channel | `min(rawCrest, knee) + rem * (1 − exp(−max(rawCrest − knee, 0) / rem))` |

The grazing term rolls off near the equator and leaves the 30–45° shoulders transparent. Fresnel strength is mirrored left to right, while the upper crest and inner bevel are brighter than the lower equivalents. The first derivative is continuous at the soft knee. This retains a visible inner gradient over light backgrounds. A multiplicative darker edge and a soft inner brightening shape the bevel.

## Raised lens over page and base

The centered dome provides about 1.18× magnification where its central mask is strongest. Toward the edge, the shader pulls background rays into a contact-zero Snell-style meniscus. In the shader's normalized depth coordinate, the displacement along the normal is `S = 0.84 * dHat * uM² * (1 − 0.06 * sideFactor) * b * lift`. The sampling coordinate is `p + central + grad * S`. Because `S(0) = 0`, the contour avoids a jump at the edge. The fitted meniscus narrows into the upper and lower rails and follows the endcaps without sticking to them.

The intersections between the lens silhouette and the base boundary gate seven Cauchy spectral bands. The output mixes a symmetric achromatic kernel and the spectral sample 50/50. The strongly refracted rail gets a restrained prismatic caustic. The cold inner and warm outer sheen is much weaker on the horizontal crowns, with a red-minus-blue span under 0.045 in the calibration checks. It fades to zero at the equators. A luminance-adaptive graphite line traces the outline and a narrow directional lip peaks within an approximate 1.2–1.5% of H FWHM.

The page/base taps sample at `pRefracted + offset * dispVec`. The shader forms `dispVec` from the corner-rail normal and the tangent/normal contribution of the contact-zero meniscus. Its corner amplitude is `0.052 * b * lift * edgeTaper * cornerPrism`.

| Offset | Red | Green | Blue | Achromatic |
| ---: | ---: | ---: | ---: | ---: |
| −1 | 0.06 | 0 | 0.28 | 0.10 |
| −0.667 | 0.02 | 0.09 | 0.32 | 0.13 |
| −0.333 | 0.02 | 0.22 | 0.24 | 0.17 |
| 0 | 0.09 | 0.34 | 0.12 | 0.20 |
| +0.333 | 0.21 | 0.24 | 0.04 | 0.17 |
| +0.667 | 0.30 | 0.11 | 0 | 0.13 |
| +1 | 0.30 | 0 | 0 | 0.10 |

## Independent label pass

The transparent glyph and badge image has its own approximately 1.18× dome and outward edge stretch. Dispersion uses `dispPx = 0.058 * b * dispBand * liftActive`, with a sampling direction proportional to `0.92 * tangent + 0.25 * grad`. Eleven premultiplied taps generate continuous color separation. The RGB result mixes 88% spectral with 12% symmetric achromatic sampling and uses the same achromatic alpha kernel.

| Offset | Red | Green | Blue |
| ---: | ---: | ---: | ---: |
| −1.0 | 0.000 | 0.005 | 0.160 |
| −0.8 | 0.000 | 0.025 | 0.195 |
| −0.6 | 0.005 | 0.065 | 0.205 |
| −0.4 | 0.015 | 0.125 | 0.180 |
| −0.2 | 0.035 | 0.175 | 0.130 |
| 0 | 0.075 | 0.210 | 0.075 |
| +0.2 | 0.130 | 0.175 | 0.035 |
| +0.4 | 0.180 | 0.125 | 0.015 |
| +0.6 | 0.205 | 0.065 | 0.005 |
| +0.8 | 0.195 | 0.025 | 0.000 |
| +1.0 | 0.160 | 0.005 | 0.000 |

For both passes, `clampToG2Capsule` constrains every spectral tap to the capsule interior (`sdG2Capsule <= 0`). This keeps sampled text and color inside the lens. The foreground and label rim share the contour and rounded placement. The label pass grades its graphite edge with luminance, so the distorted strokes remain readable as they enter and leave the lens.
