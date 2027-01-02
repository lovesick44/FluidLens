# Third-party notices

## AndroidX Media3 (ExoPlayer and media3-ui-compose)

The video player runs on Google's Media3 ExoPlayer (`androidx.media3:media3-exoplayer`) and
draws the picture with Media3's own Compose player view (`androidx.media3:media3-ui-compose`,
`ContentFrame`). Both are Apache License 2.0 libraries used as ordinary Gradle dependencies;
their source is not copied into this repository.

- Project: https://github.com/androidx/media
- License: Apache License 2.0, https://www.apache.org/licenses/LICENSE-2.0

## Echoes Gallery (eikon-gallery)

The way the picture is drawn in
app/src/main/java/com/lovesick44/fluidlens/feature/videos/VideoPlayerScreen.kt and
app/src/main/java/com/lovesick44/fluidlens/ui/glass/GalleryImage.kt follows the MIT-licensed
Echoes Gallery by Lwb89dev:

- Media3's `ContentFrame` with a texture surface, the clip's `ContentScale` and a thumbnail
  as its shutter;
- asking Coil for the already-cached thumbnail as the placeholder so a page draws the poster
  in its very first frame (VideoPoster in
  app/src/main/java/com/lovesick44/fluidlens/ui/glass/GalleryImage.kt).

- Project: https://github.com/Lwb89dev/eikon-gallery
- Files referenced: app/src/main/java/app/eikon/gallery/feature/viewer/VideoPage.kt and
  app/src/main/java/app/eikon/gallery/core/image/MediaThumbnail.kt

MIT License

Copyright (c) 2026 eikon contributors

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## gallery-android

The viewer pager and system-bar patterns, and the screen fade/scale transition adapted for dock
tab changes, in `PhotoDetailScreen.kt`, `VideoPlayerScreen.kt`, `TopBar.kt`, and `MainActivity.kt`
follow the MIT-licensed gallery-android by Gangadhar Sivaneni. The app uses these structures as
references; it does not include gallery-android source files.

- Project: https://github.com/gangadhar-sivaneni/gallery-android
- Files referenced: `app/src/main/java/com/ganga/gallery/Viewer.kt` and
  `app/src/main/java/com/ganga/gallery/MainActivity.kt`
- FluidLens files: `app/src/main/java/com/lovesick44/fluidlens/feature/photos/PhotoDetailScreen.kt`,
  `app/src/main/java/com/lovesick44/fluidlens/feature/videos/VideoPlayerScreen.kt`,
  `app/src/main/java/com/lovesick44/fluidlens/ui/glass/TopBar.kt`, and
  `app/src/main/java/com/lovesick44/fluidlens/MainActivity.kt`

MIT License

Copyright (c) 2026 Gangadhar Sivaneni

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## Also studied (no code included)

- Literal Gallery, https://github.com/256x/gallery - MIT, Copyright (c) 2026 256x.
- Hashiry Gallery, https://github.com/hashierholmes/Hashiry-Gallery - MIT, Copyright (c) 2026
  Hashier Holmes.