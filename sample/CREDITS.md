# Sample media

The four-page recording stage runs offline. Without local video, the two feeds include three original procedural scenes. Chat messages and engagement counts are fictional.

To import assets, set `liquidDock.sampleMediaDir=D:/path/to/media` in the repository root's `local.properties` and rebuild. On Windows, use forward slashes in the path. The build packages MP4, JPG, JPEG, PNG and WebP files from the top level of that folder. You can also place files in the ignored `sample/src/main/assets/media/` directory. Filename metadata supplies dates, authors, captions and topics when present. Clips loop muted in a texture-backed Media3 player.

Use media you have permission to share and credit its creators before distributing a recording or APK.

## README demo

The Android recording uses the player, reel UI, and model from [ComposeReels](https://github.com/clown6613/ComposeReels/tree/b536034), adapted locally under Apache-2.0 with a four-destination shell and LiquidDock. The public library and standalone sample build independently of that recording app.

The recording includes muted, trimmed and portrait-cropped excerpts from [Big Buck Bunny](https://peach.blender.org/about/). Copyright 2008, Blender Foundation / www.bigbuckbunny.org. Licensed under [Creative Commons Attribution 3.0](https://creativecommons.org/licenses/by/3.0/).
