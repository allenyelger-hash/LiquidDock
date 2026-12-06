# Compatibility

| API | Renderer | Surface and selection |
| --- | --- | --- |
| 33+ | RuntimeShader, Backdrop, independent page/base and label lenses | Luminance-adaptive optics and resting selection. A missing backdrop uses the static tint. |
| 31–32 | RenderEffect blur when a backdrop is supplied | Black tint at 0.24 alpha, fallback highlight and canvas selection. Base blur radius is `0.118 * H`. |
| 26–30 | Static background and canvas selection | RGB `#373737` at 0.92 alpha by default. Gestures and selection run on the same interaction path. |

Backdrop 2.0.1 positions its layer using `layer.topLeft` after truncation and also uses the float padding for effect translation. At fractional density or after size rounding the two origins can disagree. The base, foreground and label effects ceil their padding before rendering so the positions agree. The two layer capture modifiers additionally enforce matching parity independently of shader padding.

Supply a drawable background beneath the entire optical envelope. Android video backed by a separate surface may be absent from a normal Compose backdrop capture. The sample requests a Media3 texture-backed player to keep the video in the composed view hierarchy. Smoothness and color depend on the device GPU, compositor and background.
