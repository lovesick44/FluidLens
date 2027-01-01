# Fluid Lens

An Android gallery (Kotlin, Jetpack Compose, minSdk 34) built around the **Fluid Lens** material: glass surfaces that refract what is behind them, bend light at the rim with chromatic dispersion, and deform like a drop when pressed.

The UI is always light: warm neutral backdrop (`#F2F0EC`), milk-white translucent surfaces, photos supply the colour. System dark mode is ignored on purpose — `FluidLensTheme` always applies the light tokens, and the status / navigation bars always use dark icons. The photos in the app are the device's real gallery photos and videos, read through MediaStore and loaded with Coil — no bitmaps ship in the APK and there is no demo library: without gallery access the app shows a permission gate instead of fake content.

## What is in the box

- **Theme** — `theme/FluidTheme.kt`: light colour tokens (the dark derivation stays in the file but is unused), `FluidMotion` springs (standard `0.65 / 350`, press `0.6 / 400`, pour `0.72 / 260`), `GlassSpec`, `GlassQuality`.
- **`LiquidSurface`** — `ui/glass/LiquidSurface.kt`: the one glass primitive. A backdrop is drawn into its layer, an AGSL runtime shader (`REFRACT_AGSL`) samples it with an edge-weighted offset (centre undistorted, edges bend outward) and per-channel dispersion (R/G/B at different offsets), then a milk veil, a 1.5dp prismatic rim (warm edge / cool edge, hue from the average colour beneath), an 8% top-left specular highlight and content sit on top. Shadow is content-tinted, 8%, 24dp blur, 12dp y-offset, skipped on small controls (`castShadow = false`). Press feedback is deformation (radius +2dp, scale 0.97, press spring) with no ripple.
- **`SquircleModifier`** — `ui/glass/Squircle.kt`: superellipse corners (exponent ~4.5): `squirclePath`, `SquircleShape`, `Modifier.squircle(radius)`.
- **`DropletDock`** — `ui/glass/DropletDock.kt`: floating five-tab dock (**Home / Pics / Videos / Albums / Moments**), heavier at the bottom via a gravity gradient, highlight shifts ±3dp with the accelerometer, the active tab swells into a pill and its label slides *through* the fluid. Sized to fit a 360dp-wide screen.
- **`TopBar` + `Glyphs`** — `ui/glass/TopBar.kt`, `ui/glass/Glyphs.kt`: every screen shares one top bar — a wrap-content glass title pill and round glass icon pills on the right (search magnifier, filter sliders, settings **gear only**). All icons are drawn in code; no Material icon set is pulled in. `topContentInset()` / `bottomContentInset()` reserve room for the status bar + top bar and the navigation bar + dock so content never slides underneath them.
- **`PourTransition`** — `ui/glass/PourTransition.kt`: pour-in / drain-out primitives plus `PourAnimatedContent` (spring-only, no tweens for motion).
- **`Meniscus`** — `ui/glass/Meniscus.kt`: concave fillet drawn where two glass pieces meet.
- **Real gallery data** — `data/Gallery.kt`: `GalleryPhoto` / `GalleryVideo` models read from `MediaStore` (newest first, album = bucket name), `GalleryRepository` (permission checks, queries on IO, palette sampling) and `ToneStore` (per-item `PhotoTone` as snapshot state). Each tone comes from **Coil's palette**: a 72px Coil request (video items sample a frame via `VideoFrameDecoder`), then AndroidX `Palette` on that bitmap, reduced to a population-weighted average (rim hue / tints) plus the four most prominent swatches (backdrop gradients, Detail palette strip).
- **`GalleryImage` / `VideoPoster`** — `ui/glass/GalleryImage.kt`: Coil `AsyncImage` bound to MediaStore content URIs, with the item's palette average as placeholder tint; `VideoPoster` loads a frame at 25% of the clip via `coil-video` (the decoder is registered in `FluidLensApp`).
- **`GalleryGate` / `EmptyNote`** — `ui/screens/GalleryGate.kt`: the no-access permission gate (Allow photo access / Open settings / Ask again) and the glass note card used for empty lists.
- **Real file operations** — `data/GalleryOps.kt`: copy and move files or whole folders, merge folders into one, create a folder under `Pictures`. All of it works on real files via `java.io.File` (rename, else copy + delete), renames clashes to `name (1).ext`, removes stale MediaStore rows and rescans the new paths with `MediaScannerConnection` so every gallery app sees the change. `runTransferOp` runs the work off the main thread, toasts `Copied / Moved / Merged N items into <folder>` (plus skipped count and first error when something failed) and reloads the gallery.
- **Selection chrome** — `ui/screens/SelectionUi.kt`: the `N selected` top pill (cross glyph + count, tap to cancel) and, on the same row, floating round glass **glyph-only buttons** (Select all / Clear all, Merge, Move, Copy — no text labels, so the gallery stays visible), `RoundGlyphButton` (the shared round glyph button used across selection, sheets, detail and the player), the check bead on selected tiles, `DestinationSheet` (verb glyph + count header, folder search capsule with a round `+` new-folder button, lock button when All files access is off, round tick / cross to create the folder, destination list) and `TextPromptSheet` (merge glyph + `Merge N` title, name capsule, round cross / tick buttons).

### Screens

Navigation: **five dock tabs** (Home, Pics, Videos, Albums, Moments). **Search** and **Settings** are overlays opened from the icon pills in every top bar (gear only, no bottom tab), and **Photo Detail** pours in over whichever screen opened it.

| Screen | File | Notes |
| --- | --- | --- |
| Home | `ui/screens/HomeScreen.kt` | Newest real photo as the hero card with a refracting caption pill, three liquid stat pills (photos / albums / videos), a horizontal scroll of recent photo pills and pill quick-links into the other tabs. |
| Pics | `ui/screens/TimelineScreen.kt` | 3-column grid of real gallery photos (22dp squircle tiles, 6dp gutters) loaded through Coil; the top-bar title pill follows the visible month and carries filter / search / gear icon pills; the filter pill unfolds a chip sheet (All + one chip per album) that filters the grid; right-edge glass rod scrubber with a magnifier bubble showing the real photo under the finger, scaled by drag speed. Long-press a tile to select (tap toggles while selecting, check bead + slight shrink), then **Copy** or **Move** the selected photos into any folder from the destination sheet. |
| Videos | `ui/screens/VideosScreen.kt` | Pill cards showing a real poster frame decoded from each device clip (Coil + `VideoFrameDecoder`), glass play bead, duration pill and a bottom caption pill; long-press selects cards for **Copy / Move**. Tapping pours into `VideoPlayerScreen`, a real playlist player (platform `VideoView` in a rounded pane, live position, tap-to-seek progress track, play / pause bead) with the features of the previous gallery: plays the whole Videos tab starting from the tapped clip, title `i / n · name`, **Prev / Next** (wrapping, always play, round chevron buttons), **Loop** (round circular-arrows button: Off → All → One → Off, faded when off, centre dot for One) and **Next** (round skip button, full ink when auto-next is on, faded when off). End of clip: Loop One restarts it, Loop All wraps to the first, Loop Off advances when auto-next is on and otherwise pauses at the end. |
| Albums | `ui/screens/AlbumsScreen.kt` | 2-column cards built from the device's real gallery buckets; glass header overlaps the cover's lower third and refracts it; long-press selects with glass beads; dragging a selected card pulls a liquid bridge to its nearest selected neighbour; release commits. Select two or more albums and **Merge** moves every file from those folders into one folder on disk (a selected folder with the same name, else `Pictures/<name>`, default name `A + B`) and deletes the emptied folders; **Move / Copy** transfers the files of the selected albums' folders into another folder (the picker refuses a destination inside a source). |
| Moments | `ui/screens/MomentsScreen.kt` | Creative fifth tab: month pills pick a digest; "This month in colour" glass card distils the month into up to five colour pills (the palette average of each album); below, each album gets a moment card showing its cover with a refracting caption pill (photo count + a mood word from the cover's palette, e.g. "warm light"). |
| Search (overlay) | `ui/screens/SearchScreen.kt` | Back-pill top bar; glass capsule that widens and grows downward into a results sheet as you type; live filtering over photo title, album and date, with real thumbnails. |
| Settings (overlay) | `ui/screens/SettingsScreen.kt` | Back-pill top bar; glass quality dial (Low / Medium / High); "Files and folders" card showing whether All files access is on, with a round lock icon button to the system page when it is off. |
| Photo Detail (overlay) | `ui/screens/PhotoDetailScreen.kt` | The real photo pours out of the thumbnail (scale + corner-radius spring, reverses via back chip / swipe down); auto-hiding glass pill chrome; swipe up pours the glass info sheet with album, date, pixel size and the photo's palette swatch strip. Bottom chrome row of three floating round buttons — back chevron, play / pause (slideshow), forward chevron: slideshow advances every 3 seconds through the whole gallery (wrapping) and keeps the chrome visible while playing; the chevrons step through photos. |

## Real gallery

- **Permissions** — `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO` and `READ_MEDIA_VISUAL_USER_SELECTED` (declared in the manifest, requested together). On Android 14/15 partial access ("Select photos and videos") counts as access: the app lists only what the user picked, and re-checks on every `ON_RESUME` so changes made in system settings show up without a restart.
- **Writing on disk** — copy, move, merge and new folders use `MANAGE_EXTERNAL_STORAGE` ("All files access"), checked with `Environment.isExternalStorageManager()` and requested through `Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` (falling back to the generic all-files page). Without it the library stays read-only; the destination sheet and Settings show a short note and a round lock icon button that opens the system page. `GalleryRepository` + `GalleryOps` then work on real paths from `MediaStore.MediaColumns.DATA`: a move renames the file (or copies and deletes), deletes the old MediaStore row, and every new path is rescanned so the Photos app and other galleries pick it up.
- **Queries** — `MediaStore.Images.Media` / `MediaStore.Video.Media` on `Dispatchers.IO`, sorted `DATE_ADDED DESC`; album = `BUCKET_DISPLAY_NAME`; titles are display names with underscores turned into spaces and extensions stripped.
- **Thumbnails** — Coil (`coil-compose` 2.7.0 + `coil-video` 2.7.0) loads every tile, hero, poster and Detail image straight from the content URI; Coil handles subsampling and memory / disk caching.
- **Tint colours** — for each new item `GalleryRepository.tone()` asks Coil for a tiny 72x72 software bitmap (or a video frame at 600 ms), runs `Palette.from(bitmap).maximumColorCount(12)` on an IO thread and stores the population-weighted average plus the top four swatches in `ToneStore`. Rim hues, glass tints, card backdrops and the Detail palette strip all read from that store; four items are sampled at a time, each only once, and a failure falls back to a warm neutral.
- **Empty states** — with no access the app shows only `GalleryGate`; with access but an empty folder, Pics / Videos / Albums / Moments show a glass note (Videos offers "Allow video access" when only image access was granted). Nothing is faked.
- **Fixtures** — `scripts/smoke-samples/` holds nine small 900x1200 synthetic JPEGs and two short MP4 clips (real files generated with System.Drawing and ffmpeg). They exist only so the CI emulator has a gallery to show: `scripts/emulator-smoke.sh` pushes them to `/sdcard/Pictures/...` and `/sdcard/Movies/Ambient` and waits for MediaStore to index them. They are never bundled into the APK.

## Build

```bash
gradle :app:assembleDebug
```

CI (GitHub Actions, `.github/workflows/android-build.yml`) builds a **debug-signed** APK on every push to `main` and attaches `FluidLens.apk` to tagged releases.

## Per-frame cost

Each `LiquidSurface` with a backdrop adds a GPU layer whose `RenderEffect` chain runs on every frame it changes:

1. **Backdrop draw** — the scene is redrawn into the glass's layer (a gradient built from nearby photos' palette averages, so it is one rect; the photos themselves are separate Coil-drawn tiles, not part of the glass pass).
2. **AGSL lens pass** — `REFRACT_AGSL` evaluates 3 `content.eval` samples per pixel (G plus R/B offset samples) and two `pow` calls plus `smoothstep` for the edge field. Cost scales with pixel area of the glass, so large sheets and the full-width info sheet dominate.
3. **Blur pass** — optional `createBlurEffect` chained after the lens (1 blur per glass). Blur radius is never animated; the chain is rebuilt only when the layer size, blur or quality changes.
4. **Overlay pass** — rim stroke + radial highlight, drawn with Compose canvas ops.
5. **Ripple-free press** — animates the clip radius and layer scale, which re-records the layer but does not add shaders.

Rough budget on a Pixel 7 (target 60 fps): the Pics grid keeps only the top-bar pills (up to 4) + scrubber magnifier bubble live, not one per tile (tiles are plain `GalleryImage` + squircle clip); Home has stat pills / recent pills / quick links / top bar on screen (about 10–14 small surfaces, cheap because each covers few pixels); Videos shows 3–4 card pills at a time; Albums has one glass header per visible card (4–6) plus top bar; Moments has the colour card + one caption per visible card; Photo Detail has chrome + info sheet (2); Search has capsule + sheet (2). Keep the number of simultaneously visible `LiquidSurface` backdrops low; each is a full-pixel shader pass scaled to the surface's own area, so small pills are inexpensive while full-width sheets dominate.

## Low-end dial-down

- `GlassQuality` presets: `LOW` (refraction ×0.35, **no blur**, dispersion ×0.4), `MEDIUM` (×0.7, blur on, dispersion ×0.7), `HIGH` (full).
- `GlassSpec.dialed(GlassQuality.LOW)` gives a spec with blur reduced to 12dp and blur disabled at the quality gate; `DefaultGlassSpec.dialed(quality)` is what the app's Settings dial calls.
- `GlassSpec.shaderEnabled = false` removes the AGSL effect entirely (flat veil + rim only) for devices that cannot compile the shader or are GPU-bound.
- `castShadow = false` skips the tinted blur-mask shadow (already off on small controls).
- In `REFRACT_AGSL`, `dispersion = 0` collapses the three channel samples into one `content.eval` (the code still evaluates R/B; set dispersion scale to 0 at LOW if you need the extra saving, or drop to the 1-tap variant).
- The `refractionBoost` on the Timeline header is clamped to 14dp so scroll velocity does not multiply shader cost.

## Testing without a phone

`.github/workflows/emulator-smoke.yml` boots an API 35 x86_64 AOSP emulator on `ubuntu-latest` (KVM), builds the debug APK, and runs `scripts/emulator-smoke.sh`. Before capturing anything it grants the three media permissions with `pm grant` (so the run bypasses the permission gate), grants All files access with `appops set ... MANAGE_EXTERNAL_STORAGE allow` (it is an app-op, not a runtime permission), and pushes the fixture gallery from `scripts/smoke-samples/` to the emulator's Pictures / Movies folders, waiting until MediaStore has indexed the photos and clips. The script then launches every tab and overlay, captures screenshots (home, pics, pics with the filter chip sheet, pics mid-scrub, videos, the real player, albums, albums mid-long-press, moments, search, search typed, detail, detail chrome, detail sheet, pics selection + destination sheet + copied, pics moved, albums selection + merge prompt + merged, settings), exercises real copy / move / merge on the emulator disk and logs the MediaStore photo count and `/sdcard/Pictures` listing before / after, collects logcat, and fails the job on a crash, `FATAL EXCEPTION`, ANR or dead process. Gesture coordinates are derived from `wm size` so the script works on any AVD profile. Artifacts are uploaded as `emulator-smoke`.

`MainActivity` accepts a debug launch extra so screens can be opened directly:

```bash
adb shell am start -n com.lovesick44.fluidlens/.MainActivity --es screen moments
# home | pics (or timeline) | videos | albums | moments | search | settings | detail | player
```

The CI emulator renders with SwiftShader (software GPU), so it verifies launch, layout, gestures, shader compilation and logcat errors — not real-GPU glass fidelity or frame rate. AGSL fallback: if `RuntimeShader` fails to construct or compile on a device, `LiquidSurface` degrades to the flat veil + rim (no crash), and `GlassQuality.LOW` disables blur.

## Status

v0.4.2 — debug build. Glass and scene backdrops are lifted to light pastels whatever the photo colours, so the always-light UI stays bright over dark photos; Albums scrolls again (card drag only applies to selected cards); Videos is a plain 3-column thumbnail grid with no play bead, duration pill or caption box; the Pics edge scrubber floats over a full-width grid and only appears while scrubbing. v0.4.1 added: every control added in 0.4.0 is now a floating round glass icon-only button (no text labels): selection bar actions (select all, merge, move, copy), destination sheet header / lock / "+" new folder / tick / cross, merge prompt, detail slideshow toggle and the player's prev / next / loop / auto-next. Photos and videos come from the device's real gallery (MediaStore) with no bundled demo content; the Videos tab plays real clips as a playlist (auto-next, loop Off / All / One, prev / next); Pics, Videos and Albums support real Copy / Move / Merge on disk (all-files access); Photo Detail has a slideshow with prev / next; the UI is always light regardless of system dark mode. The AGSL shader, `RenderEffect` chaining and all glass behaviour are validated on the CI SwiftShader emulator, not yet on a physical API 34+ device's GPU, so expect tuning on first device run.
