# Fluid Lens

[**Download the latest APK**](https://github.com/lovesick44/FluidLens/releases/latest/download/FluidLens.apk) · [All releases](https://github.com/lovesick44/FluidLens/releases)

An Android gallery (Kotlin, Jetpack Compose, minSdk 34) built around the **Fluid Lens** material: glass surfaces that refract what is behind them, bend light at the rim with chromatic dispersion, and deform like a drop when pressed. Always light; reads only the device's real photos and videos (no demo content).

- **Tabs**: Home, Pics, Videos, Albums, Moments. Home has a this-month hero card, a horizontal RECENT strip and MONTHS rows with photo / video counts; trash, search and settings live on the Home top bar only.
- **Pics**: grid or list with 2-5 columns (pinch the grid or use the layout button), sort / filter / layout icon buttons, long-press selection, real Copy / Move / Trash, right-edge scrubber while scrubbing.
- **Videos**: plain thumbnail grid or list with column sizes, sort / filter / layout; tap to open the playlist player (prev / next / loop off-all-one / auto-next).
- **Albums**: cards or list with column sizes; select two or more to Merge, Move, Copy or Trash whole folders on disk.
- **Photo Detail / Video player**: tap to toggle auto-hiding chrome, pinch or double-tap to zoom and drag to pan, swipe up for the info sheet, slideshow play / pause, prev / next. Bottom controls are pin on the left, transport centred, trash on the right. The video player is immersive full screen (video scaled to cover, system bars hidden) with skip-back, seek ring, next, then loop and auto-next after the main three.
- **Trash**: All files access prompt and Settings button; the bin on Home opens the Trash viewer to restore, delete forever or empty it.
- **Glass**: AGSL runtime shader refraction with dispersion, squircle corners, prismatic rim tinted from each item's palette, spring-only motion, icons drawn in code.

Build: `gradle :app:assembleDebug` (debug-signed; CI builds the APK on every push and attaches it to tagged releases).

Status: v0.5.1 - debug build. Pin buttons now show their state clearly: pinned draws a filled, tilted pin and every glass glyph button springs on click and on toggle; the video player keeps its main three controls together (previous, play ring, next) with the redesigned loop/repeat button (a small 1 for loop-one) and auto-next after them. Put the UI refresh from v0.5.0 into the app and the HTML preview. Changes are listed on the [releases page](https://github.com/lovesick44/FluidLens/releases).
