# Fluid Lens

[**Download the latest APK**](https://github.com/lovesick44/FluidLens/releases/latest/download/FluidLens.apk) · [All releases](https://github.com/lovesick44/FluidLens/releases)

An Android gallery (Kotlin, Jetpack Compose, minSdk 34) built around the **Fluid Lens** material: glass surfaces that refract what is behind them, bend light at the rim with chromatic dispersion, and deform like a drop when pressed. Always light; reads only the device's real photos and videos (no demo content).

- **Tabs**: Home, Pics, Videos, Albums, Moments — search and settings are overlays opened from the Home top bar.
- **Pics**: 3-column grid with sort / album filter icon buttons, long-press selection, real Copy / Move, right-edge scrubber that appears while scrubbing.
- **Videos**: plain 3-column thumbnail grid with sort / filter; tap to open the playlist player (prev / next / loop off-all-one / auto-next).
- **Albums**: 2-column cards; select two or more to Merge, Move or Copy whole folders on disk.
- **Photo Detail**: tap to toggle auto-hiding chrome, swipe up for the info sheet, slideshow play / pause, prev / next.
- **Glass**: AGSL runtime shader refraction with dispersion, squircle corners, prismatic rim tinted from each item's palette, spring-only motion, icons drawn in code.

Build: `gradle :app:assembleDebug` (debug-signed; CI builds the APK on every push and attaches it to tagged releases).

Status: v0.4.4 — debug build. Photo viewer and video player use a single row of floating glass circles at the top and bottom only (back circle + plain-title at top; prev / play-pause with a circular progress ring / next / loop / auto-next at bottom), and the chrome auto-hides — tap the photo or video to toggle it. Changes are listed on the [releases page](https://github.com/lovesick44/FluidLens/releases).
