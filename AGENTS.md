# FluidLens - project rules for working on this code

FluidLens ("Fluid Lens") is an Android gallery app: Kotlin, Jetpack Compose, minSdk 34,
compileSdk 35, single module `app`, package `com.lovesick44.fluidlens`. It shows the device's
real photos and videos only (no demo content) in a liquid-glass ("Fluid Lens") material.
These rules apply to every change in this repository.

## 1. Video swipe and player code: reason from the code path, never from "something blinks"

Owner rule: video swipe/player code must be written logically instead of thinking something is
blinking behind. A visible glitch is a symptom, never the problem statement. Before touching
video swipe or playback, write out the actual state machine and check every step against the
code:

- Who owns the player session right now, and which pager state decides that? (`PagerState`
  has `currentPage` = page closest to the middle, flips at 50 % of a drag or mid-animation;
  `targetPage` = where a scroll is heading; `settledPage` = the page the pager has come to
  rest on, which stays on the old page for the whole drag, fling, animated scroll or instant
  jump - Compose foundation 1.7.6.)
- When is a session created, prepared, started, paused and released, and on which thread?
  Nothing may be created, released or swapped from video to poster while its page is still
  visible.
- What does each page draw in every state: at rest, mid-drag, during fling, during
  `animateScrollToPage`, during an instant `scrollToPage` jump (wrap around), on an aborted
  drag, on rapid repeated next/prev presses, after deleting the current clip?
- Which state drives the parent controls (title, counter, play/pause, speed, aspect,
  subtitles, position polling)? It must be the same clip that owns the live player, or the
  controls and the picture disagree.

In `VideoPlayerScreen.kt`, `active = page == pager.settledPage`; `safeIndex` and `current`
also come from `pager.settledPage`. Only the settled page owns a `VideoSession` and
`ContentFrame`. Neighbours draw their cached poster in the same frame shape and allocate no
player or decoder. During a drag, fling, or button-driven slide, the outgoing settled page
keeps playing and the incoming neighbour stays a poster. Only after the pager rests with the
outgoing page fully off screen does ownership move: its session is released, then the new
settled page creates and prepares its session with that same poster as the shutter. Controls
must always describe the clip owning the live player. Do not use `currentPage` or `targetPage`
for ownership, do not release or replace a page's picture while it is still visible, and do
not add cover-ups (extra overlays, delays, cross-fades over the switch). If the logic is
wrong, redo the area.

## 2. Rewrite, do not patch or hide

When fixing a bug, do not add a patch or hide the symptom. Rewrite the whole file, section or
area that is actually responsible, with a comment that states the rule the new code follows.

## 3. Third-party code: MIT-licensed projects only

- Only copy or adapt code from MIT-licensed projects ("not other licensed"). The app's
  dependencies are ordinary Gradle dependencies (as listed in `app/build.gradle.kts`);
  code copied or adapted into this repository must come from an MIT-licensed project.
- Every project whose code or structure is followed gets an entry in
  `THIRD_PARTY_NOTICES.md` (what was followed, files referenced, project URL, full MIT
  licence text with its copyright line). Projects only read as reference are listed as
  studied, no code included.
- Currently followed: Echoes Gallery (`Lwb89dev/eikon-gallery`, MIT) for the ContentFrame +
  poster shutter pattern and the memory-cached poster; gallery-android
  (`gangadhar-sivaneni/gallery-android`, MIT) for viewer gesture/pager and system-bar structure;
  Media3 ExoPlayer + media3-ui-compose (Apache-2.0, Gradle dependencies). Literal Gallery
  (`256x/gallery`, MIT) was studied as a reference but its one-player-per-page structure is not
  used.

## 4. Honesty about verification

- There is no JDK, Android SDK or emulator on the owner's PC. Every compile and test runs on
  GitHub Actions (push to `dev`, watch the run). Never claim a build passes until the run
  has passed.
- Nothing here can be run on a phone. Device behaviour (playback, swiping, aspect modes, PiP,
  gestures, glass effects) can only be verified by the owner on the dev APK - say honestly
  what was checked (build only) and what the owner needs to test.
- The owner does not code: reply in plain language (what changed, how to try it, what is
  still untested), no unexplained jargon.

## 5. Build, git and release rules

- Branch `dev` is the working branch: every push builds and refreshes the rolling
  `dev-build` pre-release (`dev-FluidLens.apk`). Stable releases and tags are made only when
  the owner asks (current stable `v0.8.10` on `main` @ `16d1714`, untouched); keep version
  numbers in 0.8.x.
- Local-only notes stay untracked and are never committed: `docs/`, root `FEATURES.md`,
  `previews/`. Never run `git add -A` / `git add .`; always stage explicit file paths.
- All Kotlin files are CRLF; keep the line endings when editing (normalise to LF, write back
  with CRLF).
- Dependencies stay compatible with compileSdk 35 / Compose BOM 2024.12.01 / Kotlin 2.0.21
  (e.g. Media3 1.9.0; 1.10.x needs compileSdk 36).
- ExoPlayer (Media3) is the video engine (VLC was removed by owner decision).

## 6. Fluid Lens design rules (locked)

Full details: `docs/UI_STYLE.md`, `docs/AGSL_GLASS.md`, `docs/FEATURES.md` (local notes).

- Light and dark UI are selected in Settings; the phone's system theme is ignored. Both use
  the same real AGSL glass language with theme-specific backdrops, ink and system-bar contrast.
  No Material icons, no ripple, no
  `RoundedCornerShape` / Material rounded rectangles. Glyphs are vector strokes drawn in code
  in `ui/glass/Glyphs.kt`.
- Glass: real AGSL refraction (`LiquidSurface`) on every glass control, squircle corners (~4.5), 1.5 dp prismatic
  rim, 8 % specular, tinted shadow. Blur is fixed per surface and never animated.
- Press = the surface radius / size grows +2 dp on the `press()` spring (0.6 / 400), no ripple.
- Motion uses only `FluidMotion` springs (`pour()` 0.72 / 260, `standard()` 0.65 / 350,
  `press()` 0.6 / 400, `pop()` 0.36 / 1500f); no tweens. Entering overlays pour; tab switch is
  an instant swap.
- Esc is always far right (true circle, label centred); no stray X. The trash (bin) button is
  in a top bar only on Home; delete lives in the selection bar everywhere else. Selection bar
  has no text labels. Active toggles / selected segments = ink disc/pill + contrasting glyph /
  label. Move / Copy use a 3x3 folder grid. Confirmation sheets are solid theme-matched bottom sheets.
  Text fields are `BasicTextField` inside a glass capsule.
- True pills and circles for all buttons / capsules (exponent 2); only the `DropletDock` is a
  squircle.
- Video: aspect modes never distort the picture. Fill = edge-to-edge crop, Fit = whole picture,
  16:9 / 4:3 = centred frame of that shape, Original = the source aspect ratio fitted to the
  screen; same in PiP. The player opens in Fit on first install, then remembers the chosen mode
  across clips and player openings. Chip labels: `Fill`, `Fit`, `16:9`, `4:3`, `Original`;
  speed chips are bare numbers; subtitles are drawn with the subtitles glyph; the PiP button
  comes after lock.
