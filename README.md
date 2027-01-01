# Fluid Lens

[**Download the latest APK**](https://github.com/lovesick44/FluidLens/releases/latest/download/FluidLens.apk) · [All releases](https://github.com/lovesick44/FluidLens/releases)

An Android gallery (Kotlin, Jetpack Compose, minSdk 34) built around the **Fluid Lens** material: glass surfaces that refract what is behind them, bend light at the rim with chromatic dispersion, and deform like a drop when pressed. Always light; reads only the device's real photos and videos (no demo content).

- **Tabs**: Home, Pics, Videos, Albums, Moments — search and settings are overlays opened from the Home top bar.
- **Pics**: grid or list with 2-5 columns (pinch the grid or use the layout button), sort / filter / layout icon buttons, long-press selection, real Copy / Move / Trash, right-edge scrubber while scrubbing.
- **Videos**: plain thumbnail grid or list with column sizes, sort / filter / layout; tap to open the playlist player (prev / next / loop off-all-one / auto-next).
- **Albums**: cards or list with column sizes; select two or more to Merge, Move, Copy or Trash whole folders on disk.
- **Photo Detail / Video player**: tap to toggle auto-hiding chrome, pinch or double-tap to zoom and drag to pan, swipe up for the info sheet, slideshow play / pause, prev / next. The player is immersive full screen (video scaled to cover, system bars hidden) with a trash circle in its bottom row to move the current clip to Trash.
- **Trash**: All files access prompt and Settings button; the bin on Home opens the Trash viewer to restore, delete forever or empty it.
- **Glass**: AGSL runtime shader refraction with dispersion, squircle corners, prismatic rim tinted from each item's palette, spring-only motion, icons drawn in code.

Build: `gradle :app:assembleDebug` (debug-signed; CI builds the APK on every push and attaches it to tagged releases).

Status: v0.4.9 — debug build. Photos, videos and albums open full-frame right at the top (no more slide-up from below the top edge); the photo and video viewers are both immersive with an auto-hiding single row of controls, a pin button that keeps those controls open while trashing several items, a trash button with a proper solid confirmation sheet, and a photo info sheet that stays hidden until swiped up and then shows redesigned metadata (pixels, megapixels, format pill, EXIF, palette). The 1-5 column choice applies to both Grid and List on Pics, Videos and Albums, pinch-to-change-columns is steadier, and Albums now lists every album that holds photos or videos (video-only folders get a poster cover). Filter, sort and layout pickers swallow the top bar in a single line with a close button on the right, and Back closes an open picker first. Changes are listed on the [releases page](https://github.com/lovesick44/FluidLens/releases).
