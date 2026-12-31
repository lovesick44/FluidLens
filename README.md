# Fluid Lens

An Android gallery (Kotlin, Jetpack Compose, minSdk 34) built around the **Fluid Lens** material: glass surfaces that refract what is behind them, bend light at the rim with chromatic dispersion, and deform like a drop when pressed.

Light mode is the hero: warm neutral backdrop (`#F2F0EC`), milk-white translucent surfaces, photos supply the colour. Dark is a derivation of the same tokens. The photos in the app are procedural gradients drawn in code — no bitmaps ship in the APK.

## What is in the box

- **Theme** — `theme/FluidTheme.kt`: colour tokens (light + dark), `FluidMotion` springs (standard `0.65 / 350`, press `0.6 / 400`, pour `0.72 / 260`), `GlassSpec`, `GlassQuality`.
- **`LiquidSurface`** — `ui/glass/LiquidSurface.kt`: the one glass primitive. A backdrop is drawn into its layer, an AGSL runtime shader (`REFRACT_AGSL`) samples it with an edge-weighted offset (centre undistorted, edges bend outward) and per-channel dispersion (R/G/B at different offsets), then a milk veil, a 1.5dp prismatic rim (warm edge / cool edge, hue from the average colour beneath), an 8% top-left specular highlight and content sit on top. Shadow is content-tinted, 8%, 24dp blur, 12dp y-offset, skipped on small controls (`castShadow = false`). Press feedback is deformation (radius +2dp, scale 0.97, press spring) with no ripple.
- **`SquircleModifier`** — `ui/glass/Squircle.kt`: superellipse corners (exponent ~4.5): `squirclePath`, `SquircleShape`, `Modifier.squircle(radius)`.
- **`DropletDock`** — `ui/glass/DropletDock.kt`: floating five-tab dock (**Home / Pics / Videos / Albums / Moments**), heavier at the bottom via a gravity gradient, highlight shifts ±3dp with the accelerometer, the active tab swells into a pill and its label slides *through* the fluid. Sized to fit a 360dp-wide screen.
- **`TopBar` + `Glyphs`** — `ui/glass/TopBar.kt`, `ui/glass/Glyphs.kt`: every screen shares one top bar — a wrap-content glass title pill and round glass icon pills on the right (search magnifier, filter sliders, settings **gear only**). All icons are drawn in code; no Material icon set is pulled in. `topContentInset()` / `bottomContentInset()` reserve room for the status bar + top bar and the navigation bar + dock so content never slides underneath them.
- **`PourTransition`** — `ui/glass/PourTransition.kt`: pour-in / drain-out primitives plus `PourAnimatedContent` (spring-only, no tweens for motion).
- **`Meniscus`** — `ui/glass/Meniscus.kt`: concave fillet drawn where two glass pieces meet.

### Screens

Navigation: **five dock tabs** (Home, Pics, Videos, Albums, Moments). **Search** and **Settings** are overlays opened from the icon pills in every top bar (gear only, no bottom tab), and **Photo Detail** pours in over whichever screen opened it.

| Screen | File | Notes |
| --- | --- | --- |
| Home | `ui/screens/HomeScreen.kt` | Hero memory card with a refracting caption pill, three liquid stat pills (photos / albums / videos), a horizontal scroll of recent photo pills and pill quick-links into the other tabs. |
| Pics | `ui/screens/TimelineScreen.kt` | 3-column pill-tile grid (22dp squircle tiles, 6dp gutters); the top-bar title pill follows the visible month and carries filter / search / gear icon pills; the filter pill unfolds a chip sheet (All + one chip per album) that filters the grid; right-edge glass rod scrubber with a magnifier bubble that scales with drag speed. |
| Videos | `ui/screens/VideosScreen.kt` | Pill cards with a photo poster, glass play bead, duration pill and a bottom caption pill; tapping pours into `VideoPlayerScreen`, a **simulated** mock player (play / pause bead, tap-to-seek progress track, elapsed / total time — no real media). |
| Albums | `ui/screens/AlbumsScreen.kt` | 2-column pill cards; glass header overlaps the cover's lower third and refracts it; long-press selects with glass beads; dragging a selected card pulls a liquid bridge to its nearest selected neighbour; release commits. |
| Moments | `ui/screens/MomentsScreen.kt` | Creative fifth tab: month pills pick a digest; "This month in colour" glass card distils the month into up to five colour pills (the average colour of each album); below, each album gets a moment card with a refracting caption pill ("Salt air and long light"). |
| Search (overlay) | `ui/screens/SearchScreen.kt` | Back-pill top bar; glass capsule that widens and grows downward into a results sheet as you type; live filtering. |
| Settings (overlay) | `ui/screens/SettingsScreen.kt` | Back-pill top bar; glass quality dial (Low / Medium / High). |
| Photo Detail (overlay) | `ui/screens/PhotoDetailScreen.kt` | Photo pours out of the thumbnail (scale + corner-radius spring, reverses via back chip / swipe down); auto-hiding glass pill chrome; swipe up pours the glass info sheet. |

## Build

```bash
gradle :app:assembleDebug
```

CI (GitHub Actions, `.github/workflows/android-build.yml`) builds a **debug-signed** APK on every push to `main` and attaches `FluidLens.apk` to tagged releases.

## Per-frame cost

Each `LiquidSurface` with a backdrop adds a GPU layer whose `RenderEffect` chain runs on every frame it changes:

1. **Backdrop draw** — the scene is redrawn into the glass's layer (for procedural mock scenes this is one gradient rect; against a real grid it is the visible content behind the glass).
2. **AGSL lens pass** — `REFRACT_AGSL` evaluates 3 `content.eval` samples per pixel (G plus R/B offset samples) and two `pow` calls plus `smoothstep` for the edge field. Cost scales with pixel area of the glass, so large sheets and the full-width info sheet dominate.
3. **Blur pass** — optional `createBlurEffect` chained after the lens (1 blur per glass). Blur radius is never animated; the chain is rebuilt only when the layer size, blur or quality changes.
4. **Overlay pass** — rim stroke + radial highlight, drawn with Compose canvas ops.
5. **Ripple-free press** — animates the clip radius and layer scale, which re-records the layer but does not add shaders.

Rough budget on a Pixel 7 (target 60 fps): the Pics grid keeps only the top-bar pills (up to 4) + scrubber magnifier bubble live, not one per tile; Home has stat pills / recent pills / quick links / top bar on screen (about 10–14 small surfaces, cheap because each covers few pixels); Videos shows 3–4 card pills at a time; Albums has one glass header per visible card (4–6) plus top bar; Moments has the colour card + one caption per visible card; Photo Detail has chrome + info sheet (2); Search has capsule + sheet (2). Keep the number of simultaneously visible `LiquidSurface` backdrops low; each is a full-pixel shader pass scaled to the surface's own area, so small pills are inexpensive while full-width sheets dominate.

## Low-end dial-down

- `GlassQuality` presets: `LOW` (refraction ×0.35, **no blur**, dispersion ×0.4), `MEDIUM` (×0.7, blur on, dispersion ×0.7), `HIGH` (full).
- `GlassSpec.dialed(GlassQuality.LOW)` gives a spec with blur reduced to 12dp and blur disabled at the quality gate; `DefaultGlassSpec.dialed(quality)` is what the app's Settings dial calls.
- `GlassSpec.shaderEnabled = false` removes the AGSL effect entirely (flat veil + rim only) for devices that cannot compile the shader or are GPU-bound.
- `castShadow = false` skips the tinted blur-mask shadow (already off on small controls).
- In `REFRACT_AGSL`, `dispersion = 0` collapses the three channel samples into one `content.eval` (the code still evaluates R/B; set dispersion scale to 0 at LOW if you need the extra saving, or drop to the 1-tap variant).
- The `refractionBoost` on the Timeline header is clamped to 14dp so scroll velocity does not multiply shader cost.

## Testing without a phone

`.github/workflows/emulator-smoke.yml` boots an API 35 x86_64 AOSP emulator on `ubuntu-latest` (KVM), builds the debug APK, and runs `scripts/emulator-smoke.sh`. The script launches every tab and overlay, captures screenshots (home, pics, pics with the filter chip sheet, pics mid-scrub, videos, the mock player, albums, albums mid-long-press, moments, search, search typed, detail chrome, detail sheet, settings), collects logcat, and fails the job on a crash, `FATAL EXCEPTION`, ANR or dead process. Gesture coordinates are derived from `wm size` so the script works on any AVD profile. Artifacts are uploaded as `emulator-smoke`.

`MainActivity` accepts a debug launch extra so screens can be opened directly:

```bash
adb shell am start -n com.lovesick44.fluidlens/.MainActivity --es screen moments
# home | pics (or timeline) | videos | albums | moments | search | settings | detail | player
```

The CI emulator renders with SwiftShader (software GPU), so it verifies launch, layout, gestures, shader compilation and logcat errors — not real-GPU glass fidelity or frame rate. AGSL fallback: if `RuntimeShader` fails to construct or compile on a device, `LiquidSurface` degrades to the flat veil + rim (no crash), and `GlassQuality.LOW` disables blur.

## Status

v0.2.0 — debug build. The photo library is procedural mock data, not device media, and the Videos tab plays a simulated mock player (no real video decoding). The AGSL shader, `RenderEffect` chaining and all glass behaviour are only validated by CI compilation so far; they have not yet been exercised on a physical API 34+ device, so expect tuning on first device run.
