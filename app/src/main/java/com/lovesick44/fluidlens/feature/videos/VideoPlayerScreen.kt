@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.feature.videos

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.Settings
import android.system.Os
import android.system.OsConstants
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lovesick44.fluidlens.data.GalleryFile
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.Prefs
import com.lovesick44.fluidlens.data.formatDuration
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.data.toFile
import com.lovesick44.fluidlens.feature.photos.zoomLabel
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.SystemBarsWithChrome
import com.lovesick44.fluidlens.ui.glass.VideoPoster
import com.lovesick44.fluidlens.ui.glass.drawBackGlyph
import com.lovesick44.fluidlens.ui.glass.drawForwardGlyph
import com.lovesick44.fluidlens.ui.glass.drawLockGlyph
import com.lovesick44.fluidlens.ui.glass.drawLoopGlyph
import com.lovesick44.fluidlens.ui.glass.drawPauseGlyph
import com.lovesick44.fluidlens.ui.glass.drawPinGlyph
import com.lovesick44.fluidlens.ui.glass.drawPipGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlayGlyph
import com.lovesick44.fluidlens.ui.glass.drawRotateGlyph
import com.lovesick44.fluidlens.ui.glass.drawSkipBack10Glyph
import com.lovesick44.fluidlens.ui.glass.drawSkipForward10Glyph
import com.lovesick44.fluidlens.ui.glass.drawSlidersGlyph
import com.lovesick44.fluidlens.ui.glass.drawSubtitlesGlyph
import com.lovesick44.fluidlens.ui.glass.drawSubtitlesOffGlyph
import com.lovesick44.fluidlens.ui.glass.drawTrashGlyph
import com.lovesick44.fluidlens.ui.glass.findActivity
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.viewerBottomInset
import com.lovesick44.fluidlens.ui.glass.viewerTopChrome
import com.lovesick44.fluidlens.ui.kit.ChipOption
import com.lovesick44.fluidlens.ui.kit.EscButton
import com.lovesick44.fluidlens.ui.kit.MediaInfoSheet
import com.lovesick44.fluidlens.ui.kit.RoundGlyphButton
import com.lovesick44.fluidlens.ui.kit.TopChipSheet
import com.lovesick44.fluidlens.ui.kit.TrashConfirmSheet
import com.lovesick44.fluidlens.ui.kit.VideoExtras
import com.lovesick44.fluidlens.ui.kit.buildVideoInfo
import com.lovesick44.fluidlens.ui.kit.readVideoExtras
import java.io.File
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.interfaces.IVLCVout

/** Loop behaviour of the video playlist: play once, loop the whole playlist, or loop one clip. */
private enum class LoopMode {
    OFF,
    ALL,
    ONE;

    fun next(): LoopMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

/**
 * How the clip is placed on screen (the Aspect chips in the tune sheet). None of these stretch
 * the picture: Fill crops it edge to edge, Fit shows all of it, 16:9 and 4:3 crop it inside a
 * centred frame of that shape, Original draws one video pixel per screen pixel (VideoPage does
 * the layout).
 */
private enum class VideoAspect(val label: String) {
    FILL("Fill"),
    FIT("Fit"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3"),
    ORIGINAL("Original")
}

/** One selectable subtitle track reported by the player (embedded or external). */
private data class SubtitleChoice(val id: Int, val label: String)

/** Speeds offered in the tune sheet, slowest first. */
private val PLAYBACK_SPEEDS = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

/** Speed chip text: the number alone ("0.25", "0.5", "1", "2") so the strip stays compact. */
private fun speedNumber(v: Float): String =
    if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()

/** Spoken speed name ("Speed 1x"); the visible chip shows [speedNumber]. */
private fun speedLabel(v: Float): String = speedNumber(v) + "x"

/** Subtitles that sit next to the video file with the same name (base.srt / .vtt / .ass / .ssa). */
private fun externalSubtitleFiles(clip: GalleryVideo): List<File> {
    val path = clip.path
    if (path.isEmpty()) return emptyList()
    val file = File(path)
    val dir = file.parentFile ?: return emptyList()
    val base = file.nameWithoutExtension
    val out = ArrayList<File>()
    for (ext in listOf(".srt", ".vtt", ".ass", ".ssa")) {
        val candidate = File(dir, base + ext)
        if (candidate.isFile && candidate.canRead()) out += candidate
    }
    return out
}

/** Current screen brightness for swipe control: the window override when set, else the system level. */
private fun currentBrightness(context: Context): Float {
    val attr = runCatching { context.findActivity()?.window?.attributes?.screenBrightness }.getOrNull() ?: -1f
    if (attr >= 0f) return attr.coerceIn(0.01f, 1f)
    val sys = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
    }.getOrDefault(128)
    return (sys / 255f).coerceIn(0.01f, 1f)
}

/** Applies a brightness to this app's window only (no system setting is changed). */
private fun applyWindowBrightness(context: Context, value: Float) {
    val win = context.findActivity()?.window ?: return
    runCatching {
        val lp = win.attributes
        lp.screenBrightness = value.coerceIn(0.01f, 1f)
        win.attributes = lp
    }
}

/**
 * One app-wide libVLC engine, created the first time a clip is opened and kept for the whole
 * process (the reference gallery does the same). VLC holds its decoder threads and audio output
 * inside the engine; building a fresh one per clip and releasing it on every swipe froze the
 * screen for a moment each time.
 */
private object VlcEngine {
    @Volatile
    private var vlc: LibVLC? = null

    fun get(context: Context): LibVLC {
        vlc?.let { return it }
        synchronized(this) {
            vlc?.let { return it }
            val created = LibVLC(context.applicationContext)
            vlc = created
            return created
        }
    }
}

/**
 * One clip loaded in VLC: the native player plus the file descriptor VLC reads the clip from.
 * VLC cannot open the gallery's content:// addresses by itself, so the clip is opened through the
 * content resolver and VLC is handed the descriptor (exactly how the reference gallery feeds
 * VLC). Every call is wrapped: a player that has already gone away never crashes the screen.
 */
private class VlcSession(val mp: MediaPlayer, private val file: ParcelFileDescriptor) {
    /** Position to jump to as soon as the clip reports Playing (resume, replay or restart). */
    private var pendingSeekMs: Long = -1L

    /**
     * Playback rate the screen wants right now (the tune sheet speed, or 2x while the hold
     * gesture runs). VLC silently ignores a rate set before the clip is playing and forgets it
     * when the clip stops and starts again, so the wish is remembered here and put back whenever
     * the clip reports Playing.
     */
    @Volatile
    private var wantedRate: Float = 1f

    /**
     * Zoom the screen wants on the video output, in screen pixels per video pixel, or 0 to let
     * VLC fit the picture inside its window by itself. Like the rate it is remembered and put
     * back whenever the clip reports Playing, because a fresh or restarted clip comes up with
     * VLC's defaults and the zoom is reset with the old output.
     */
    @Volatile
    private var wantedZoom: Float = 0f

    /** Zoom last handed to the player, so an unchanged request is never sent twice. */
    @Volatile
    private var zoomOnPlayer: Float = Float.NaN

    /** Window size last handed to the video output (VLC ignores a size that did not change). */
    private var windowW: Int = 0
    private var windowH: Int = 0

    fun play() {
        runCatching { mp.play() }
    }

    fun pause() {
        runCatching { if (mp.isPlaying) mp.pause() }
    }

    fun seek(ms: Long) {
        runCatching { mp.setTime(ms.coerceAtLeast(0L), true) }
    }

    /**
     * VLC cannot seek once a clip has ended: stop, rewind the descriptor to its start (VLC reads
     * on from wherever it was left) and play again, landing on [ms] as soon as Playing arrives.
     */
    fun restart(ms: Long) {
        pendingSeekMs = ms.coerceAtLeast(0L)
        runCatching { mp.stop() }
        runCatching { Os.lseek(file.fileDescriptor, 0, OsConstants.SEEK_SET) }
        runCatching { mp.play() }
    }

    fun applyPendingSeek() {
        val ms = pendingSeekMs
        if (ms >= 0L) {
            pendingSeekMs = -1L
            runCatching { mp.setTime(ms, true) }
        }
    }

    /**
     * Ask for a playback rate. VLC is only told when its current rate actually differs, so a
     * recomposition or a repeated call never makes VLC flush its audio and video for nothing.
     */
    fun setRate(rate: Float) {
        wantedRate = rate
        applyWantedRate()
    }

    /**
     * Put the wanted rate on the player. Safe to call at any time: before playback VLC simply
     * ignores it (and the Playing listener calls this again), and a rate VLC already runs at is
     * skipped so the picture never hiccups.
     */
    fun applyWantedRate() {
        val want = wantedRate
        val current = runCatching { mp.getRate() }.getOrDefault(0f)
        if (current > 0f && abs(current - want) < 0.01f) return
        runCatching { mp.setRate(want) }
    }

    /**
     * Give VLC its two surfaces (the picture and the subtitles) and let it choose its video
     * output. The layout listener is non-null on purpose: that is what lets the direct
     * (hardware, SurfaceTexture) output run for clips it can show, and it is the only output
     * that reports the picture's real shape back to us. Returns false when VLC refused (the
     * page then never starts playback on a half-configured player).
     */
    fun attach(video: TextureView, subs: TextureView, listener: IVLCVout.OnNewVideoLayoutListener): Boolean =
        runCatching {
            mp.vlcVout.setVideoView(video)
            mp.vlcVout.setSubtitlesView(subs)
            mp.vlcVout.attachViews(listener)
            mp.setVideoTrackEnabled(true)
            true
        }.getOrDefault(false)

    /**
     * Ask VLC for a zoom: 0 lets it fit the picture in its window, any other value is screen
     * pixels per video pixel (VLC keeps the picture's own proportions either way). An unchanged
     * request is skipped so the picture never hiccups.
     */
    fun setZoom(zoom: Float) {
        wantedZoom = zoom
        if (zoom == zoomOnPlayer) return
        zoomOnPlayer = zoom
        runCatching { mp.setScale(zoom) }
    }

    /** Put the wanted zoom on the player (called whenever the clip reports Playing). */
    fun applyWantedZoom() {
        val want = wantedZoom
        zoomOnPlayer = want
        runCatching { mp.setScale(want) }
    }

    /**
     * Tell VLC the pixel size of the window its video output draws into. VLC stores it and
     * forwards it as soon as its native side is registered, so calling it before playback is
     * safe; an unchanged size is skipped.
     */
    fun setWindowSize(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        if (w == windowW && h == windowH) return
        windowW = w
        windowH = h
        runCatching { mp.vlcVout.setWindowSize(w, h) }
    }

    fun setSpu(id: Int) {
        runCatching { mp.setSpuTrack(id) }
    }

    fun timeMs(): Long = runCatching { mp.getTime() }.getOrDefault(-1L)

    fun lengthMs(): Long = runCatching { mp.getLength() }.getOrDefault(0L)

    fun videoTrack(): IMedia.VideoTrack? = runCatching { mp.getCurrentVideoTrack() }.getOrNull()

    fun spuTracks(): Array<MediaPlayer.TrackDescription>? = runCatching { mp.getSpuTracks() }.getOrNull()

    fun spuTrack(): Int = runCatching { mp.getSpuTrack() }.getOrDefault(-1)

    fun addSlave(uri: Uri, select: Boolean) {
        runCatching { mp.addSlave(IMedia.Slave.Type.Subtitle, uri, select) }
    }

    /**
     * Tear the player down off the main thread: VLC's stop() and release() wait for its decoder
     * threads, which is what froze the screen when a clip scrolled away. The shared engine stays.
     */
    fun release() {
        runCatching { mp.setEventListener(null) }
        thread(name = "vlc-release") {
            runCatching { mp.stop() }
            runCatching { mp.release() }
            runCatching { file.close() }
        }
    }
}
/**
 * Real video player overlay running on the VLC engine (libVLC): a Compose HorizontalPager turns
 * between clips (the finger scrolls the pager itself, so a swipe can grab a moving page mid-slide
 * and rapid swipes always land) and the clip on screen plays through libVLC, which handles
 * practically every container and codec - AVI, WMV, FLV, MKV, MP4, MPG, AC3 / DTS sound, embedded
 * subtitles - with hardware decoding where the phone supports it. Each active page draws its clip
 * through VLC into two plain TextureViews (picture and subtitles) it sizes itself so the picture
 * keeps its own proportions in every aspect mode and in the floating PiP window; the neighbouring
 * pages show their poster frame.
 *
 * Layout is the same as before: pin / title / Esc on top, the right rail with rotate, tune,
 * prev / -10s / play-pause / +10s / next, loop and lock, trash at the bottom and the full-width
 * scrub line under it. The tune button opens the same glass chip strip the gallery uses for sort
 * and filter: Speed, Aspect ratio and Subtitles. Extra gestures: hold a finger still for 2x
 * speed, swipe up / down on the left third for brightness and on the right third for volume,
 * swipe up in the middle for clip info. Playback position is remembered per clip and resumed
 * next time; pressing Home while the player is open shrinks it to a picture-in-picture window.
 */
@Composable
fun VideoPlayerScreen(
    video: GalleryVideo,
    playlist: List<GalleryVideo>,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTrash: (List<GalleryFile>) -> Unit = {},
    initialLoop: Int = 0,
    initialAutoNext: Boolean = true,
    hideSec: Int = 5
) {
    // A new opening clip starts a brand-new player: pager position, playback, zoom and chrome
    // state all reset together.
    key(video.id) {
        VideoPlayerContent(
            video = video,
            playlist = playlist,
            spec = spec,
            onDismiss = onDismiss,
            modifier = modifier,
            allFilesGranted = allFilesGranted,
            onRequestAllFiles = onRequestAllFiles,
            onTrash = onTrash,
            initialLoop = initialLoop,
            initialAutoNext = initialAutoNext,
            hideSec = hideSec
        )
    }
}

@Composable
private fun VideoPlayerContent(
    video: GalleryVideo,
    playlist: List<GalleryVideo>,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier,
    allFilesGranted: Boolean,
    onRequestAllFiles: () -> Unit,
    onTrash: (List<GalleryFile>) -> Unit,
    initialLoop: Int,
    initialAutoNext: Boolean,
    hideSec: Int
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    // Top chrome padding is one combined inset (viewerTopChrome in ui/glass/TopBar.kt), the same
    // live systemBars inset the photo viewer and gallery-android's TopAppBar use.
    val chromeBrush = remember { sceneBrush(listOf(Color(0xFF3B332B), Color(0xFF1E1A16), Color(0xFF0E0C0A))) }
    val backdrop = remember(chromeBrush) { sceneBackdrop(chromeBrush) }
    val avg = remember { Color(0xFF6A5E52) }

    // The playlist is every video of the current scope; the tapped clip is the starting point.
    // It lives in a snapshot list so the trash button can remove the current clip and move on.
    val queue = remember(playlist, video.id) {
        mutableStateListOf<GalleryVideo>().apply {
            addAll(if (playlist.any { it.id == video.id }) playlist else listOf(video))
        }
    }
    if (queue.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val startIndex = remember { queue.indexOfFirst { it.id == video.id }.coerceAtLeast(0) }
    val pager = rememberPagerState(initialPage = startIndex) { queue.size }
    val safeIndex = pager.currentPage.coerceIn(0, queue.lastIndex)
    val current = queue[safeIndex]

    var playing by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(current.durationSec * 1000L) }
    var loopMode by remember {
        mutableStateOf(LoopMode.entries.getOrElse(initialLoop) { LoopMode.OFF })
    }
    var autoNext by remember { mutableStateOf(initialAutoNext) }
    // The VLC session of the clip on screen. Each active page owns its own player (sharing the
    // app-wide VLC engine) and releases it off the main thread when it scrolls away; this
    // reference lets seek / pause / speed / subtitles / polling talk to the current clip.
    var player by remember { mutableStateOf<VlcSession?>(null) }
    var videoW by remember { mutableIntStateOf(0) }
    var videoH by remember { mutableIntStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Unreadable / undecodable clip: a quiet note instead of a silent black screen.
    var playError by remember { mutableStateOf(false) }
    // Player chrome auto-hides after a moment; tapping the video toggles it back on. The pin
    // button keeps the chrome pinned open (no auto-hide) and a tap no longer hides it, which is
    // handy while working through a run of clips to trash.
    var chromeVisible by remember { mutableStateOf(true) }
    var chromeTick by remember { mutableIntStateOf(0) }
    var pinned by remember { mutableStateOf(false) }
    // Orientation: each tap of the rotate button turns the clip a further 90 degrees.
    var quarterTurns by remember { mutableIntStateOf(0) }
    // Info sheet: swipe up on the video opens the floating media info card; swipe down on the
    // card, swipe down on the video or Back closes it before the player itself is dismissed.
    var sheetOpen by remember { mutableStateOf(false) }
    var sheetDrag by remember { mutableFloatStateOf(0f) }
    val sheetProgress by animateFloatAsState(
        targetValue = if (sheetOpen) 1f else 0f,
        animationSpec = FluidMotion.pour(),
        label = "videoSheetPour"
    )

    // Tune sheet (Speed / Aspect / Subtitles), touch lock and hold-for-2x.
    var tuneOpen by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var holding2x by remember { mutableStateOf(false) }
    var aspect by remember { mutableStateOf(VideoAspect.FILL) }
    var spuChoices by remember { mutableStateOf<List<SubtitleChoice>>(emptyList()) }
    var spuTrackId by remember { mutableIntStateOf(-1) }
    // Small glass pill for the momentary readouts (2x speed, brightness, volume).
    var hudText by remember { mutableStateOf<String?>(null) }
    var hudTick by remember { mutableIntStateOf(0) }
    val showHud: (String) -> Unit = { text ->
        hudText = text
        hudTick++
    }

    // Resume is handled inside the page: when a clip's VLC session is built it asks Prefs for the
    // saved position and starts the clip there. endedAtEnd only drives the play button's replay.
    var endedAtEnd by remember(current.id) { mutableStateOf(false) }

    // Picture-in-picture: the activity reads this when Home is pressed, and tells us when the
    // player is floating so every control can be hidden.
    val inPip = VideoPip.inPip
    DisposableEffect(Unit) {
        VideoPip.open = true
        val originalBrightness = runCatching {
            context.findActivity()?.window?.attributes?.screenBrightness
        }.getOrNull() ?: -1f
        onDispose {
            VideoPip.closed()
            // The brightness swipe only borrows this app's window; hand it back as it was.
            runCatching {
                val win = context.findActivity()?.window ?: return@runCatching
                val lp = win.attributes
                lp.screenBrightness = originalBrightness
                win.attributes = lp
            }
        }
    }
    LaunchedEffect(videoW, videoH) {
        if (videoW > 0 && videoH > 0) {
            VideoPip.aspectW = videoW
            VideoPip.aspectH = videoH
        }
    }

    // Phone status / navigation bars follow the chrome, like the system gallery and the photo
    // viewer: a tap reveals the chrome and the phone bars together, tapping again (or the
    // auto-hide timer) hides both, and pin keeps both open. Locked hides everything.
    SystemBarsWithChrome(chromeVisible && !locked && !inPip)

    // Info sheet contents: clip facts pulled from the file header and the file on disk, merged
    // with the live dimensions and duration the player learns once the clip is running.
    var videoExtras by remember { mutableStateOf(VideoExtras()) }
    LaunchedEffect(current.id) {
        videoExtras = VideoExtras()
    }
    LaunchedEffect(current.id) {
        videoExtras = withContext(Dispatchers.IO) { readVideoExtras(context, current) }
    }
    val mediaInfo = remember(current.id, videoExtras, videoW, videoH, durationMs) {
        buildVideoInfo(current, videoExtras, videoW, videoH, durationMs)
    }
    val poke: () -> Unit = {
        chromeVisible = true
        chromeTick++
    }
    BackHandler(enabled = sheetOpen && !locked) { sheetOpen = false }
    BackHandler(enabled = tuneOpen && !locked) { tuneOpen = false; poke() }
    BackHandler(enabled = locked) { locked = false; poke() }
    // Paused while the trash confirmation, the info sheet or the tune chips are open (as in the
    // photo viewer), so the chrome and the phone bars stay put until they close.
    LaunchedEffect(
        chromeVisible, chromeTick, pinned, confirmDelete, sheetOpen, tuneOpen, locked, holding2x, inPip
    ) {
        if (chromeVisible && !pinned && !confirmDelete && !sheetOpen && !tuneOpen && !locked && !holding2x && !inPip) {
            delay(hideSec * 1000L)
            chromeVisible = false
        }
    }
    LaunchedEffect(hudTick) {
        if (hudText != null) {
            delay(900)
            hudText = null
        }
    }
    // The ring's sweep is derived from the polled position and only read in the draw phase, so
    // the live position redraws the thin ring without recomposing the player tree.
    val progressState = remember {
        derivedStateOf {
            if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        }
    }

    // Zoom: pinch with two fingers, double-tap toggles 1x / 2x, drag to pan while zoomed.
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var boxW by remember { mutableIntStateOf(0) }
    var boxH by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()

    // New clip on screen: fresh zoom, playback, tune and sheet state. The new page's player
    // starts the clip; the clip takes over from here.
    LaunchedEffect(current.id) {
        zoom = 1f
        panX = 0f
        panY = 0f
        playing = true
        playError = false
        positionMs = 0L
        durationMs = current.durationSec * 1000L
        // For the info sheet only: the page's own player keeps its last track size until the new
        // clip reports its own, so the video never draws stretched.
        videoW = 0
        videoH = 0
        sheetOpen = false
        sheetDrag = 0f
        tuneOpen = false
        holding2x = false
        speed = 1f
        aspect = VideoAspect.FILL
        spuChoices = emptyList()
        spuTrackId = -1
    }

    // Move the pager by [step] pages (+1 next, -1 previous), wrapping past either end. A step of
    // one animates exactly like a finger swipe; a wrap from the last clip to the first (or back)
    // jumps directly so the playlist never flashes through every clip in between. While a scroll
    // is running the next press counts from the page the pager is heading to, so quick repeated
    // presses add up instead of collapsing onto the same page.
    val goTo: (Int) -> Unit = { step ->
        if (queue.isNotEmpty() && step != 0) {
            poke()
            playing = true
            val n = queue.size
            val from = if (pager.isScrollInProgress) pager.targetPage else pager.currentPage
            val next = ((from + step) % n + n) % n
            if (next != from) {
                scope.launch {
                    val cur = pager.currentPage
                    if (abs(next - cur) <= 1) pager.animateScrollToPage(next) else pager.scrollToPage(next)
                }
            }
        }
    }

    // Restart the current clip from its first frame (loop one, or a single-clip loop all).
    val restartCurrent: () -> Unit = {
        positionMs = 0L
        endedAtEnd = false
        player?.restart(0L)
        playing = true
    }

    // A clip reached its end. Loop one restarts it; loop all advances and wraps (or restarts when
    // it is the only clip); loop off advances while auto-next is on and stops on the last clip.
    val onClipEnded: (Long) -> Unit = { id ->
        if (id == current.id && !confirmDelete) {
            when (loopMode) {
                LoopMode.ONE -> restartCurrent()
                LoopMode.ALL -> if (queue.size > 1) {
                    goTo(1)
                } else {
                    restartCurrent()
                }
                LoopMode.OFF -> if (autoNext && safeIndex < queue.lastIndex) {
                    goTo(1)
                } else {
                    playing = false
                    endedAtEnd = true
                    positionMs = durationMs
                    Prefs.setResumePosition(context, current.uri.toString(), 0L)
                }
            }
        }
    }
    val onClipError: (Long) -> Unit = { id ->
        if (id == current.id) playError = true
    }
    val onClipPause: (Long) -> Unit = { id ->
        if (id == current.id) playing = false
    }
    val onClipSize: (Long, Int, Int) -> Unit = { id, w, h ->
        if (id == current.id && w > 0 && h > 0) {
            videoW = w
            videoH = h
        }
    }
    // Subtitle tracks reported by the page (embedded tracks plus same-name external files).
    val onClipSpu: (Long, List<SubtitleChoice>, Int) -> Unit = { id, choices, selected ->
        if (id == current.id) {
            spuChoices = choices
            spuTrackId = selected
        }
    }

    // Poll the live position, clip length and video size while playing (four times a second is
    // plenty for the ring) and save the resume position about once a second.
    LaunchedEffect(current.id, playing, player) {
        if (!playing) return@LaunchedEffect
        var tick = 0
        while (true) {
            val p = player
            if (p != null) {
                val t = p.timeMs()
                val len = p.lengthMs()
                if (t >= 0L) positionMs = t
                if (len > 0L) durationMs = len
                if (len > 0L && t >= 0L) {
                    tick++
                    if (tick >= 4) {
                        tick = 0
                        Prefs.setResumePosition(context, current.uri.toString(), t.coerceAtLeast(0L), len)
                    }
                }
            }
            delay(250)
        }
    }
    // Pausing remembers where the clip was left.
    LaunchedEffect(playing, current.id) {
        if (!playing && durationMs > 0L && positionMs > 0L) {
            Prefs.setResumePosition(context, current.uri.toString(), positionMs, durationMs)
        }
    }

    val togglePlay: () -> Unit = {
        poke()
        if (playing) {
            playing = false
        } else {
            val p = player
            if (endedAtEnd || (durationMs > 0L && positionMs >= durationMs - 80L)) {
                // Replay from the start: VLC cannot seek once a clip has ended, so stop and play.
                positionMs = 0L
                endedAtEnd = false
                p?.restart(0L)
            } else {
                p?.play()
            }
            playing = true
        }
    }

    val skipBy: (Long) -> Unit = { deltaMs ->
        poke()
        val p = player
        val len = durationMs
        if (p != null) {
            val upper = if (len > 0L) len else Long.MAX_VALUE
            val target = (positionMs + deltaMs).coerceIn(0L, upper)
            positionMs = target
            val wasEnded = endedAtEnd
            endedAtEnd = false
            if (wasEnded) {
                // Ended clips cannot be seeked: start again and land on the target.
                playing = true
                p.restart(target)
            } else {
                p.seek(target)
            }
            if (len > 0L) Prefs.setResumePosition(context, current.uri.toString(), target, len)
        }
    }

    val seekToFraction: (Float) -> Unit = { frac ->
        if (durationMs > 0L) {
            val target = (frac.coerceIn(0f, 1f) * durationMs).toLong()
            positionMs = target
            val wasEnded = endedAtEnd
            endedAtEnd = false
            val p = player
            if (p != null) {
                if (wasEnded) {
                    playing = true
                    p.restart(target)
                } else {
                    p.seek(target)
                }
            }
            Prefs.setResumePosition(context, current.uri.toString(), target, durationMs)
        }
    }

    val selectSubtitle: (Int) -> Unit = { id ->
        spuTrackId = id
        player?.setSpu(id)
        poke()
    }

    // Per-clip touch handling, placed on the active page like gallery-android does: the finger
    // works the page content first, and horizontal drags at 1x are left unconsumed so the pager
    // underneath scrolls natively. Pinch zooms 1x..4x, drag pans while zoomed, a tap toggles the
    // chrome (or closes the tune chips), a double tap toggles zoom, holding still for a moment
    // plays at 2x while the finger stays down, and a vertical drag at 1x is brightness on the
    // left third, volume on the right third and the info-sheet pull in the middle.
    //
    // The 2x hold is owned by the gesture below and always handed back: its whole body runs in
    // try / finally, so lifting the finger, moving, a second finger, locking, entering PiP or the
    // page scrolling away all end the hold instead of leaving 2x running. The long-press wait
    // also tolerates small finger jitter inside touch slop (and keeps waiting through it) rather
    // than cancelling on the first tiny move.
    val onHoldChange: (Boolean) -> Unit = { on -> holding2x = on }

    // Anything that takes the gesture away releases the 2x hold even if the gesture block never
    // gets its finally (for example the gesture modifier being swapped out mid-hold).
    LaunchedEffect(locked, inPip, tuneOpen, sheetOpen, confirmDelete) {
        if ((locked || inPip || tuneOpen || sheetOpen || confirmDelete) && holding2x) {
            holding2x = false
        }
    }

    val pageGestures: Modifier = Modifier.pointerInput(current.id, locked, inPip) {
        if (locked || inPip) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var dx = 0f
            var dy = 0f
            var moved = false
            var multi = false
            var axis = 0
            var pinchStartZoom = zoom
            var zoomAcc = 1f
            var holdActive = false
            var holdFired = false
            var holdDx = 0f
            var holdDy = 0f
            var sideZone = 0
            var sideBaseSet = false
            var brightBase = 0f
            var volBase = 0
            var volMax = 0

            fun endHold() {
                if (holdActive) {
                    holdActive = false
                    onHoldChange(false)
                }
            }

            try {
                val canHold = zoom <= 1.001f && !tuneOpen && !sheetOpen && !confirmDelete
                var next: PointerEvent? = null
                if (canHold) {
                    // Wait out the long-press window. Events inside touch slop keep the wait
                    // alive; a real drag, a second finger or a lift ends the wait without firing
                    // the hold (a lift is kept in `next` and still becomes a tap below).
                    val still: Boolean? = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        var waiting = true
                        while (waiting) {
                            val ev = awaitPointerEvent()
                            next = ev
                            val ch = ev.changes.firstOrNull { it.id == down.id }
                            if (ch == null || !ch.pressed || ev.changes.count { it.pressed } >= 2) {
                                waiting = false
                            } else {
                                val total = ch.position - down.position
                                if (abs(total.x) > viewConfiguration.touchSlop || abs(total.y) > viewConfiguration.touchSlop) {
                                    waiting = false
                                }
                            }
                        }
                        false
                    }
                    if (still == null) {
                        // The finger stayed still for the whole long-press window: 2x speed while held.
                        holdActive = true
                        holdFired = true
                        onHoldChange(true)
                        next = awaitPointerEvent()
                    }
                } else {
                    next = awaitPointerEvent()
                }
                while (true) {
                    val event = next ?: break
                    val pressedChanges = event.changes.filter { it.pressed }
                    val pressed = pressedChanges.size
                    if (pressed >= 2) {
                        // Pinch: zoom is the zoom at pinch start times the product of every
                        // incremental zoom ratio since, clamped 1x..4x. Tracking the ratio
                        // explicitly keeps slow pinches steady.
                        endHold()
                        if (!multi) {
                            pinchStartZoom = zoom
                            zoomAcc = 1f
                        }
                        multi = true
                        moved = true
                        zoomAcc *= event.calculateZoom()
                        val z = (pinchStartZoom * zoomAcc).coerceIn(1f, 4f)
                        zoom = z
                        val pan = event.calculatePan()
                        if (z > 1f) {
                            val maxX = (boxW * (z - 1f)) / 2f
                            val maxY = (boxH * (z - 1f)) / 2f
                            panX = (panX + pan.x).coerceIn(-maxX, maxX)
                            panY = (panY + pan.y).coerceIn(-maxY, maxY)
                        } else {
                            panX = 0f
                            panY = 0f
                        }
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    } else if (pressed == 1 && !multi) {
                        val change = pressedChanges.first()
                        val delta = change.positionChange()
                        if (holdActive) {
                            // While the 2x hold runs, real movement ends it; the movement is
                            // swallowed so it never turns into a swipe.
                            holdDx += delta.x
                            holdDy += delta.y
                            if (abs(holdDx) > viewConfiguration.touchSlop || abs(holdDy) > viewConfiguration.touchSlop) {
                                endHold()
                            }
                            change.consume()
                        } else if (holdFired) {
                            // The hold already ended; swallow the rest of this gesture so it
                            // cannot start a swipe, pinch or brightness change on its way out.
                            change.consume()
                        } else {
                            dx += delta.x
                            dy += delta.y
                            if (abs(dx) > 14f || abs(dy) > 14f) moved = true
                            if (zoom > 1f) {
                                moved = true
                                val maxX = (boxW * (zoom - 1f)) / 2f
                                val maxY = (boxH * (zoom - 1f)) / 2f
                                panX = (panX + delta.x).coerceIn(-maxX, maxX)
                                panY = (panY + delta.y).coerceIn(-maxY, maxY)
                                change.consume()
                            } else if (moved) {
                                // Axis lock on the first clear movement, so a diagonal pull commits
                                // to either the pager or the vertical control group, never both.
                                if (axis == 0) axis = if (abs(dx) > abs(dy)) 1 else 2
                                if (axis == 2) {
                                    val fracX = down.position.x / boxW.coerceAtLeast(1)
                                    val span = boxH.coerceAtLeast(1) * 0.8f
                                    if (fracX < 0.35f) {
                                        // Left third: brightness, dragging up brighter.
                                        if (!sideBaseSet) {
                                            brightBase = currentBrightness(context)
                                            sideBaseSet = true
                                            sideZone = 1
                                        }
                                        if (sideZone == 1) {
                                            val value = (brightBase - dy / span).coerceIn(0.01f, 1f)
                                            applyWindowBrightness(context, value)
                                            showHud("Brightness " + (value * 100f).roundToInt() + "%")
                                        }
                                    } else if (fracX > 0.65f) {
                                        // Right third: media volume, dragging up louder.
                                        if (!sideBaseSet) {
                                            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                            volMax = runCatching { am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrNull() ?: 0
                                            volBase = runCatching { am?.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrNull() ?: 0
                                            sideBaseSet = true
                                            sideZone = 2
                                        }
                                        if (sideZone == 2 && volMax > 0) {
                                            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                            val deltaSteps = (-dy / span * volMax).roundToInt()
                                            val steps = (volBase + deltaSteps).coerceIn(0, volMax)
                                            runCatching { am?.setStreamVolume(AudioManager.STREAM_MUSIC, steps, 0) }
                                            showHud("Volume " + (steps * 100f / volMax).roundToInt() + "%")
                                        }
                                    }
                                }
                                // axis == 1 (horizontal): the change stays unconsumed so the
                                // pager's own scroll takes the swipe, with its fling and snap physics.
                                if (axis == 2) change.consume()
                            }
                        }
                    }
                    if (!event.changes.any { it.pressed }) break
                    next = awaitPointerEvent()
                }
            } finally {
                // Finger up, drag, cancellation, lock, PiP or page change: never leave 2x on.
                endHold()
            }
            if (holdFired) return@awaitEachGesture
            if (!moved) {
                val now = down.uptimeMillis
                if (now - lastTapMs in 0..320) {
                    lastTapMs = 0L
                    if (zoom > 1f) {
                        zoom = 1f
                        panX = 0f
                        panY = 0f
                    } else {
                        zoom = 2f
                        panX = 0f
                        panY = 0f
                    }
                } else {
                    lastTapMs = now
                    if (tuneOpen) {
                        // A tap on the video closes the tune chips before anything else.
                        tuneOpen = false
                        poke()
                    } else if (pinned) {
                        // Pinned chrome never hides on a tap.
                        chromeVisible = true
                    } else {
                        chromeVisible = !chromeVisible
                        if (chromeVisible) chromeTick++
                    }
                }
            } else if (!multi && zoom <= 1f && axis == 2) {
                // Vertical swipe at 1x in the middle: up opens the floating info sheet, down closes it.
                if (dy < -110f) sheetOpen = true else if (dy > 110f && sheetOpen) sheetOpen = false
            }
        }
    }
    // Tune chips, kept as short as possible so more of them fit on screen at once: speeds are
    // bare numbers (0.25, 0.5, 1, 1.25, 2), aspect ratios drop the word "Aspect" (Fill, Fit,
    // 16:9, 4:3, Original) and subtitles use a drawn caption icon: the off chip is icon-only
    // (captions crossed out) and every track chip carries the caption icon in front of its name.
    val tuneChips: List<ChipOption> = buildList {
        PLAYBACK_SPEEDS.forEach { sp ->
            add(
                ChipOption(
                    label = speedNumber(sp),
                    selected = speed == sp,
                    average = colors.rimBase,
                    onClick = {
                        speed = sp
                        poke()
                    },
                    description = "Speed " + speedLabel(sp)
                )
            )
        }
        VideoAspect.entries.forEach { option ->
            add(
                ChipOption(
                    label = option.label,
                    selected = aspect == option,
                    average = colors.rimBase,
                    onClick = {
                        aspect = option
                        poke()
                    },
                    description = "Aspect " + option.label
                )
            )
        }
        add(
            ChipOption(
                label = "",
                selected = spuTrackId < 0,
                average = colors.rimBase,
                onClick = { selectSubtitle(-1) },
                glyph = { tint, sw -> drawSubtitlesOffGlyph(tint, sw) },
                description = "Subtitles off"
            )
        )
        spuChoices.forEach { choice ->
            add(
                ChipOption(
                    label = choice.label,
                    selected = spuTrackId == choice.id,
                    average = colors.rimBase,
                    onClick = { selectSubtitle(choice.id) },
                    glyph = { tint, sw -> drawSubtitlesGlyph(tint, sw) }
                )
            )
        }
    }

    val showTopBar = chromeVisible && !confirmDelete && !locked && !inPip && !tuneOpen
    val showControls = chromeVisible && !confirmDelete && !locked && !inPip
    val hud = when {
        holding2x -> "2x speed"
        else -> hudText
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.videoBackdrop)
    ) {
        // The carousel: one Compose pager page per clip. Only the page on screen holds a VLC
        // player; the neighbours one page away sit ready with their poster frame, so the next
        // clip is already in place when a swipe lands on it.
        HorizontalPager(
            state = pager,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged {
                    boxW = it.width
                    boxH = it.height
                },
            key = { queue[it].id },
            beyondViewportPageCount = 1,
            userScrollEnabled = zoom <= 1.001f && !sheetOpen && !confirmDelete && !locked && !tuneOpen
        ) { page ->
            val clip = queue.getOrNull(page)
            if (clip != null) {
                VideoPage(
                    clip = clip,
                    active = page == pager.currentPage,
                    playing = playing,
                    speed = speed,
                    holding2x = holding2x,
                    aspect = aspect,
                    zoom = zoom,
                    panX = panX,
                    panY = panY,
                    quarterTurns = quarterTurns,
                    placeholder = avg,
                    gestureModifier = pageGestures,
                    onPlayerReady = { s -> player = s },
                    onPlayerRelease = { s -> if (player === s) player = null },
                    onPauseRequested = onClipPause,
                    onEnded = onClipEnded,
                    onError = onClipError,
                    onVideoSize = onClipSize,
                    onSpu = onClipSpu
                )
            }
        }

        // Unreadable clip: a quiet note over the dark backdrop so the screen is not silently black.
        if (playError) {
            Text(
                text = "Can't play this clip",
                color = colors.onInk.copy(alpha = 0.82f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Top chrome, as in the approved player preview: pin on the left (holds the chrome open),
        // the clip name centred between pin and the round Esc button on the right (no back arrow).
        AnimatedVisibility(
            visible = showTopBar,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .viewerTopChrome()
                    .padding(start = 12.dp, end = 12.dp, top = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    size = 43.dp,
                    active = pinned,
                    label = if (pinned) "Unpin controls" else "Pin controls",
                    glyph = { tint, sw -> drawPinGlyph(tint, sw, pinned) },
                    onClick = {
                        pinned = !pinned
                        chromeVisible = true
                        chromeTick++
                    }
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Clip name + counter/album in a glass pill: dark ink on the light glass stays
                    // readable over bright or dark video frames alike.
                    LiquidSurface(
                        modifier = Modifier.height(34.dp),
                        radius = 17.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        castShadow = false,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = current.title,
                                color = colors.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = (safeIndex + 1).toString() + " / " + queue.size + "  \u00B7  " + current.album,
                                color = colors.inkSoft,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                EscButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    onClick = onDismiss,
                    size = 43.dp
                )
            }
        }

        // Tune chips (Speed / Aspect / Subtitles): the same glass strip the gallery uses for sort
        // and filter, sliding into the top bar's slot while the sliders button is active.
        TopChipSheet(
            visible = tuneOpen && chromeVisible && !confirmDelete && !locked && !inPip,
            chips = tuneChips,
            spec = spec,
            backdrop = backdrop,
            contentAverage = avg,
            onClose = {
                tuneOpen = false
                poke()
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Momentary readout pill: zoom factor, the 2x hold, brightness or volume.
        val pillText = when {
            hud != null -> hud
            zoom > 1.02f -> zoomLabel(zoom)
            else -> null
        }
        AnimatedVisibility(
            visible = pillText != null && !locked && !inPip,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .viewerTopChrome()
                .padding(top = 52.dp)
        ) {
            LiquidSurface(
                modifier = Modifier.height(30.dp),
                radius = 15.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                castShadow = false,
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = pillText ?: "",
                        color = colors.ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Player chrome: controls live on a right rail - rotate, tune, the transport capsule
        // (prev / -10s / play-pause / +10s / next), loop, lock and picture-in-picture - and trash
        // at the bottom just above the full-width scrub line, which owns the bottom edge (elapsed
        // time, played fill, draggable knob, clip length).
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .viewerTopChrome()
                        .padding(top = 64.dp, bottom = 74.dp, end = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Spacer balances the trash button so the middle group sits dead centre.
                    Spacer(Modifier.size(43.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Rotate: turns the clip a further 90 degrees (tap action, stays light).
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            size = 40.dp,
                            label = "Rotate 90 degrees",
                            glyph = { tint, sw -> drawRotateGlyph(tint, sw) },
                            onClick = {
                                poke()
                                quarterTurns = (quarterTurns + 1) % 4
                            }
                        )
                        // Tune: opens the Speed / Aspect / Subtitles chips at the top of the screen.
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            size = 40.dp,
                            active = tuneOpen,
                            label = "Playback settings",
                            glyph = { tint, sw -> drawSlidersGlyph(tint, sw) },
                            onClick = {
                                poke()
                                tuneOpen = !tuneOpen
                                if (tuneOpen) sheetOpen = false
                            }
                        )
                        // Transport capsule: prev / -10s / play-pause / +10s / next as one glass unit.
                        TransportCapsule(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            playing = playing,
                            onPrev = { goTo(-1) },
                            onSkipBack = { skipBy(-10_000L) },
                            onPlay = togglePlay,
                            onSkipForward = { skipBy(10_000L) },
                            onNext = { goTo(1) }
                        )
                        // Loop: off -> all -> one.
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            size = 40.dp,
                            active = loopMode != LoopMode.OFF,
                            label = "Loop",
                            glyph = { tint, sw -> drawLoopGlyph(tint, sw, one = loopMode == LoopMode.ONE) },
                            onClick = {
                                poke()
                                loopMode = loopMode.next()
                            }
                        )
                        // Lock: hides every control and ignores touches until unlocked again.
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            size = 40.dp,
                            label = "Lock screen",
                            glyph = { tint, sw -> drawLockGlyph(tint, sw) },
                            onClick = {
                                tuneOpen = false
                                sheetOpen = false
                                holding2x = false
                                locked = true
                            }
                        )
                        // Picture in picture: shrinks the clip into the floating window right away
                        // (the same request Home makes). The system's own window controls then
                        // expand, pause or close it.
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            size = 40.dp,
                            label = "Picture in picture",
                            glyph = { tint, sw -> drawPipGlyph(tint, sw) },
                            onClick = {
                                tuneOpen = false
                                sheetOpen = false
                                holding2x = false
                                poke()
                                val act = context.findActivity()
                                val entered = act != null && VideoPip.enter(act)
                                if (!entered) showHud("Turn on picture-in-picture in phone settings")
                            }
                        )
                    }
                    // Trash: moves the current clip into FluidLens Trash (needs All files access).
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        size = 43.dp,
                        label = "Move to trash",
                        glyph = { tint, sw -> drawTrashGlyph(tint, sw) },
                        onClick = {
                            poke()
                            if (allFilesGranted) confirmDelete = true else onRequestAllFiles()
                        }
                    )
                }
                // Bottom scrub line: elapsed | track + knob | length, full width under the rail.
                ScrubBar(
                    progressState = progressState,
                    positionMs = { positionMs },
                    durationMs = { durationMs },
                    onSeek = seekToFraction,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = viewerBottomInset() + 18.dp, start = 16.dp, end = 16.dp)
                )
            }
        }

        // Locked: the only thing left on screen is the unlock button in the top-right corner (same
        // spot as Esc), a dark disc so it reads as "on" at a glance. Back unlocks too.
        if (locked && !inPip) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .viewerTopChrome()
                    .padding(end = 12.dp, top = 1.dp)
            ) {
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    size = 43.dp,
                    active = true,
                    label = "Unlock controls",
                    glyph = { tint, sw -> drawLockGlyph(tint, sw) },
                    onClick = {
                        locked = false
                        poke()
                    }
                )
            }
        }

        // Media info sheet: a floating glass card centred at the bottom, inset 10dp from the
        // screen edges and 75% of the screen tall, opened with a swipe up. It swallows touches
        // over its own area so the rail, transport capsule and scrub line behind the glass never
        // react, and a downward pull on the card closes it.
        MediaInfoSheet(
            info = mediaInfo,
            progress = sheetProgress,
            spec = spec,
            backdrop = backdrop,
            contentAverage = avg,
            onDragY = { dy -> sheetDrag = (sheetDrag + dy).coerceIn(0f, 260f) },
            onDragEnd = { dismiss ->
                sheetDrag = 0f
                if (dismiss) sheetOpen = false
            },
            onClose = {
                sheetDrag = 0f
                sheetOpen = false
            },
            dragY = { sheetDrag },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Trash confirmation: a solid light sheet over a dimmed scrim, never lost against the clip.
        TrashConfirmSheet(
            visible = confirmDelete,
            title = current.title,
            meta = current.album + "  \u00B7  " + current.durationLabel + "  \u00B7  " + current.date.toString(),
            onCancel = { confirmDelete = false },
            onConfirm = {
                val clip = current
                confirmDelete = false
                runCatching { player?.pause() }
                playing = false
                Prefs.setResumePosition(context, clip.uri.toString(), 0L)
                onTrash(listOf(clip.toFile()))
                queue.removeAll { it.id == clip.id }
                if (queue.isEmpty()) {
                    onDismiss()
                } else {
                    // The next clip takes this slot; if the last clip was removed, step back one.
                    val target = safeIndex.coerceAtMost(queue.lastIndex)
                    scope.launch { pager.scrollToPage(target) }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            VideoPoster(
                video = current,
                contentDescription = null,
                modifier = it.squircle(16.dp),
                placeholder = avg,
                thumbPx = 512
            )
        }
    }
}

/** Width and height in pixels of a rectangle laid out inside the player page. */
private data class RectPx(val w: Float, val h: Float)

/**
 * The picture frame for [aspect] inside a page of [pageW] x [pageH] pixels: Fill, Fit and
 * Original use the whole page; 16:9 and 4:3 are the largest centred rectangles of that shape.
 */
private fun aspectFrame(aspect: VideoAspect, pageW: Float, pageH: Float): RectPx {
    val ratio = when (aspect) {
        VideoAspect.RATIO_16_9 -> 16f / 9f
        VideoAspect.RATIO_4_3 -> 4f / 3f
        else -> return RectPx(pageW, pageH)
    }
    return if (pageW >= pageH * ratio) RectPx(pageH * ratio, pageH) else RectPx(pageW, pageW / ratio)
}

/** Largest rectangle shaped like the picture ([picAspect] = width / height) inside [frameW] x [frameH]. */
private fun fitRect(frameW: Float, frameH: Float, picAspect: Float): RectPx {
    val a = if (picAspect > 0f) picAspect else frameW / frameH
    return if (frameW >= frameH * a) RectPx(frameH * a, frameH) else RectPx(frameW, frameW / a)
}

/** Smallest rectangle shaped like the picture that covers [frameW] x [frameH] completely. */
private fun coverRect(frameW: Float, frameH: Float, picAspect: Float): RectPx {
    val a = if (picAspect > 0f) picAspect else frameW / frameH
    return if (frameW <= frameH * a) RectPx(frameH * a, frameH) else RectPx(frameW, frameW / a)
}

/**
 * Measures the element at [wPx] x [hPx] pixels even when that is larger than the space its
 * parent offers: the reported size is clamped to the offer and the full-size content is placed
 * centred inside it, so an oversized picture simply overflows its box evenly (the frame box
 * clips it). Inside the offer it behaves exactly like a fixed pixel size.
 */
private fun Modifier.pictureSize(wPx: Float, hPx: Float): Modifier = layout { measurable, constraints ->
    val w = wPx.roundToInt().coerceAtLeast(1)
    val h = hPx.roundToInt().coerceAtLeast(1)
    val placeable = measurable.measure(Constraints.fixed(w, h))
    val outW = w.coerceIn(constraints.minWidth, constraints.maxWidth)
    val outH = h.coerceIn(constraints.minHeight, constraints.maxHeight)
    layout(outW, outH) {
        placeable.placeRelative((outW - w) / 2, (outH - h) / 2)
    }
}

/**
 * One page of the video carousel. Inactive pages show the clip's poster frame. The active page
 * opens the clip in VLC through a content-resolver file descriptor (VLC cannot open the
 * gallery's content:// addresses by itself), hands VLC two plain TextureViews (picture and
 * subtitles) and releases the player off the main thread when the page scrolls away or the
 * player closes. The callbacks are read through rememberUpdatedState so the long-lived player
 * listener always calls the latest parent lambdas.
 *
 * Scaling: the picture is never stretched. VLC picks one of two video outputs for a clip and
 * this page adapts to whichever it gets:
 *  - the direct output (hardware-decoded clips stored upright) drags its buffer over whatever
 *    size its view has and announces itself through the video-layout listener. From then on the
 *    page gives the picture view the clip's own shape - fitted into the frame for Fit, covering
 *    it for Fill / 16:9 / 4:3 (the frame box clips the overflow), one video pixel per screen
 *    pixel for Original - and gives the subtitles view the clip's shape fitted into the stage;
 *  - the OpenGL output (rotated or software-decoded clips) never calls the listener and instead
 *    scales the picture inside the window it is given: the picture view is the frame, the window
 *    is that view, and VLC itself fits (Fit), zooms to cover (Fill / 16:9 / 4:3) or draws 1:1
 *    (Original) with the picture's aspect always preserved.
 * VLC is never asked to force a display aspect ratio, which is what used to flatten the picture.
 */
@Composable
private fun VideoPage(
    clip: GalleryVideo,
    active: Boolean,
    playing: Boolean,
    speed: Float,
    holding2x: Boolean,
    aspect: VideoAspect,
    zoom: Float,
    panX: Float,
    panY: Float,
    quarterTurns: Int,
    placeholder: Color,
    gestureModifier: Modifier,
    onPlayerReady: (VlcSession) -> Unit,
    onPlayerRelease: (VlcSession) -> Unit,
    onPauseRequested: (Long) -> Unit,
    onEnded: (Long) -> Unit,
    onError: (Long) -> Unit,
    onVideoSize: (Long, Int, Int) -> Unit,
    onSpu: (Long, List<SubtitleChoice>, Int) -> Unit
) {
    if (!active) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            VideoPoster(
                video = clip,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                placeholder = placeholder,
                // Full-screen neighbour preview: a larger system thumbnail than grid tiles,
                // still far cheaper than decoding every neighbour.
                thumbPx = 720
            )
        }
        return
    }
    val context = LocalContext.current
    val readyNow by rememberUpdatedState(onPlayerReady)
    val releaseNow by rememberUpdatedState(onPlayerRelease)
    val pauseNow by rememberUpdatedState(onPauseRequested)
    val endedNow by rememberUpdatedState(onEnded)
    val errorNow by rememberUpdatedState(onError)
    val sizeNow by rememberUpdatedState(onVideoSize)
    val spuNow by rememberUpdatedState(onSpu)

    // One shared engine for the whole app, loaded the first time a clip opens.
    val lib = remember { runCatching { VlcEngine.get(context) }.getOrNull() }

    // The clip loaded in VLC: the player plus the file descriptor it reads from. Built once
    // while this page is the active one; null until then (or when the clip cannot be opened).
    var session by remember(clip.uri) { mutableStateOf<VlcSession?>(null) }
    var viewsAttached by remember(clip.uri) { mutableStateOf(false) }

    // Picture geometry. [picAspect] is the upright on-screen shape of the picture (width /
    // height, pixel aspect applied); [picW] x [picH] its natural pixel size in the same terms.
    // The video track supplies them first; once VLC's video-layout callback arrives ([directOut])
    // they come from the direct output itself, which is exact (it includes any cropped padding)
    // and only fires for that output - the OpenGL output never calls it.
    var directOut by remember(clip.uri) { mutableStateOf(false) }
    var picAspect by remember(clip.uri) { mutableFloatStateOf(0f) }
    var picW by remember(clip.uri) { mutableFloatStateOf(0f) }
    var picH by remember(clip.uri) { mutableFloatStateOf(0f) }

    // The two surfaces handed to VLC. Both are plain TextureViews and both are set before VLC
    // attaches its views. The subtitles view stays in place on the OpenGL output too (VLC draws
    // subtitles into the picture there, so it just stays empty).
    val videoView = remember(clip.uri) { TextureView(context) }
    val subView = remember(clip.uri) { TextureView(context) }
    val layoutListener = remember(clip.uri) {
        object : IVLCVout.OnNewVideoLayoutListener {
            override fun onNewVideoLayout(
                vlcVout: IVLCVout?,
                width: Int,
                height: Int,
                visibleWidth: Int,
                visibleHeight: Int,
                sarNum: Int,
                sarDen: Int
            ) {
                // Dimensions are already upright (VLC applies the clip's rotation first); the
                // visible part is what the buffer really shows once padding is cropped away.
                val vw = if (visibleWidth > 0) visibleWidth else width
                val vh = if (visibleHeight > 0) visibleHeight else height
                if (vw <= 0 || vh <= 0) return
                val sar = if (sarNum > 0 && sarDen > 0) sarNum.toFloat() / sarDen else 1f
                directOut = true
                picAspect = vw * sar / vh
                picW = vw * sar
                picH = vh.toFloat()
                sizeNow(clip.id, (vw * sar).roundToInt(), vh)
            }
        }
    }

    DisposableEffect(lib, clip.id) {
        if (lib == null) {
            errorNow(clip.id)
            return@DisposableEffect onDispose {}
        }
        val mp = runCatching { MediaPlayer(lib) }.getOrNull()
        // VLC cannot open the gallery's content:// address on its own: open the clip with the
        // content resolver and hand VLC the file descriptor behind it.
        val file = runCatching { context.contentResolver.openFileDescriptor(clip.uri, "r") }.getOrNull()
        if (mp == null || file == null) {
            runCatching { mp?.release() }
            runCatching { file?.close() }
            errorNow(clip.id)
            return@DisposableEffect onDispose {}
        }
        // Resume where the clip was left last time (Prefs stores only meaningful positions).
        val startMs = Prefs.resumePosition(context, clip.uri.toString())
        val loaded = runCatching {
            val media = Media(lib, file.fileDescriptor)
            // Hardware decoding when the phone has a decoder for the clip, software otherwise.
            runCatching { media.setHWDecoderEnabled(true, false) }
            if (startMs > 0L) media.addOption(":start-time=" + (startMs / 1000f))
            mp.setMedia(media)
            media.release()
        }.isSuccess
        if (!loaded) {
            runCatching { mp.release() }
            runCatching { file.close() }
            errorNow(clip.id)
            return@DisposableEffect onDispose {}
        }

        var subsAdded = false
        var currentSession: VlcSession? = null

        fun reportSpu(s: VlcSession) {
            val choices = ArrayList<SubtitleChoice>()
            s.spuTracks()?.forEach { t ->
                if (t != null && t.id >= 0) {
                    val nm = t.name
                    if (!nm.isNullOrBlank() && !nm.equals("Disable", ignoreCase = true)) {
                        choices += SubtitleChoice(t.id, nm)
                    }
                }
            }
            spuNow(clip.id, choices, s.spuTrack())
        }

        // Picture shape and size from the video track: upright orientation (orientation 4 and
        // up means the picture is stored sideways), visible proportions with the pixel aspect
        // applied along the upright width. Ignored once the direct output has reported itself.
        fun reportSize(s: VlcSession) {
            if (directOut) return
            val vt = s.videoTrack() ?: return
            if (vt.width <= 0 || vt.height <= 0) return
            val sideways = vt.orientation >= IMedia.VideoTrack.Orientation.LeftTop
            val uw = if (sideways) vt.height else vt.width
            val uh = if (sideways) vt.width else vt.height
            val sarN = if (vt.sarNum > 0) vt.sarNum else 1
            val sarD = if (vt.sarDen > 0) vt.sarDen else 1
            val r = if (sideways) sarD.toFloat() / sarN else sarN.toFloat() / sarD
            val w = uw * r
            val h = uh.toFloat()
            picAspect = w / h
            picW = w
            picH = h
            sizeNow(clip.id, w.roundToInt(), uh)
        }

        val listener = object : MediaPlayer.EventListener {
            override fun onEvent(event: MediaPlayer.Event) {
                val s = currentSession ?: return
                when (event.type) {
                    MediaPlayer.Event.Playing -> {
                        if (!subsAdded) {
                            subsAdded = true
                            // Same-name subtitle files next to the clip load automatically; the
                            // first one found is selected, the rest stay available in the chips.
                            externalSubtitleFiles(clip).forEachIndexed { index, f ->
                                s.addSlave(Uri.fromFile(f), index == 0)
                            }
                        }
                        // Jump to the resume position or the restart target, once, then put
                        // the speed and zoom back: a fresh or restarted clip always comes up at 1x.
                        s.applyPendingSeek()
                        s.applyWantedRate()
                        s.applyWantedZoom()
                        reportSpu(s)
                        reportSize(s)
                    }
                    MediaPlayer.Event.Paused -> reportSpu(s)
                    MediaPlayer.Event.Vout -> if (event.voutCount > 0) reportSize(s)
                    MediaPlayer.Event.EndReached -> endedNow(clip.id)
                    MediaPlayer.Event.EncounteredError -> errorNow(clip.id)
                    MediaPlayer.Event.ESAdded,
                    MediaPlayer.Event.ESDeleted,
                    MediaPlayer.Event.ESSelected -> {
                        reportSpu(s)
                        reportSize(s)
                    }
                }
            }
        }

        val s = VlcSession(mp, file)
        currentSession = s
        mp.setEventListener(listener)
        session = s
        readyNow(s)

        onDispose {
            // Remember where this clip was left before tearing the player down.
            val t = s.timeMs()
            val len = s.lengthMs()
            if (t > 0L) Prefs.setResumePosition(context, clip.uri.toString(), t, len)
            releaseNow(s)
            currentSession = null
            runCatching { mp.vlcVout.detachViews() }
            viewsAttached = false
            // Stopping and freeing VLC waits for its decoder threads: never on the main thread.
            s.release()
        }
    }

    // Hand VLC its two surfaces once the player exists. attachViews() marks the surfaces as
    // waiting, so the first play() is held by VLC and starts the moment both TextureViews have
    // a surface.
    LaunchedEffect(session, videoView, subView, layoutListener) {
        val s = session ?: return@LaunchedEffect
        viewsAttached = s.attach(videoView, subView, layoutListener)
    }

    // Play / pause follows the parent state, but only once the video surfaces exist.
    LaunchedEffect(session, playing, viewsAttached) {
        val s = session ?: return@LaunchedEffect
        if (!viewsAttached) return@LaunchedEffect
        if (playing) s.play() else s.pause()
    }
    // Speed: the tune sheet choice, or 2x while the hold gesture is running.
    LaunchedEffect(session, speed, holding2x) {
        session?.setRate(if (holding2x) 2f else speed)
    }
    // Audio focus: playback asks for the sound and pauses when another app takes it over.
    DisposableEffect(clip.id) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val request = runCatching {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build()
                )
                .setOnAudioFocusChangeListener { change ->
                    if (change < 0 && change != AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                        pauseNow(clip.id)
                    }
                }
                .build()
        }.getOrNull()
        if (request != null) runCatching { am?.requestAudioFocus(request) }
        onDispose {
            if (request != null) runCatching { am?.abandonAudioFocusRequest(request) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        // Poster UNDERNEATH the video. It is the same 720px thumbnail the page showed while it
        // was a quiet neighbour (so it is already in memory): it stays visible while the player
        // opens the clip and VLC's surface is still transparent, so there is no black frame
        // flash between clips.
        VideoPoster(
            video = clip,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            placeholder = placeholder,
            thumbPx = 720
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panX
                    translationY = panY
                },
            contentAlignment = Alignment.Center
        ) {
            val pageW = constraints.maxWidth.toFloat()
            val pageH = constraints.maxHeight.toFloat()
            val s = session
            if (s != null && pageW > 0f && pageH > 0f) {
                // The rotate button turns the whole stage a quarter turn at a time: an odd turn
                // lays the stage out on a page with width and height swapped and turns it back,
                // so the clip is composed upright in stage coordinates either way.
                val stageW: Float
                val stageH: Float
                if (quarterTurns % 2 != 0) {
                    stageW = pageH
                    stageH = pageW
                } else {
                    stageW = pageW
                    stageH = pageH
                }
                val frame = aspectFrame(aspect, stageW, stageH)
                val pictureReady = picAspect > 0f && picW > 0f && picH > 0f
                // The clip's own shape; until the player reports one, assume it matches the frame.
                val shape = if (pictureReady) picAspect else frame.w / frame.h

                // Zoom for the OpenGL output (ignored by the direct output): Fit lets VLC fit the
                // picture inside the window by itself; Fill, 16:9 and 4:3 zoom in pixels per
                // video pixel until the picture covers the frame (the frame clips the overflow);
                // Original draws one video pixel per screen pixel.
                val wantedZoom: Float = when {
                    !pictureReady -> 0f
                    aspect == VideoAspect.FIT -> 0f
                    aspect == VideoAspect.ORIGINAL -> 1f
                    else -> max(frame.w / picW, frame.h / picH)
                }

                // Picture view size and subtitles view size. Direct output: the picture view has
                // the picture's own shape - covering the frame in the crop modes, fitted for Fit,
                // natural pixels for Original - and the subtitle view is the picture fitted inside
                // the stage (VLC lays subtitles out on a canvas of the picture's shape fitted
                // into the stage). OpenGL output: the picture view is the frame itself and VLC
                // places the picture inside it; subtitles are drawn into the picture.
                val videoSize: RectPx
                if (directOut && pictureReady) {
                    videoSize = when (aspect) {
                        VideoAspect.FILL, VideoAspect.RATIO_16_9, VideoAspect.RATIO_4_3 -> coverRect(frame.w, frame.h, shape)
                        VideoAspect.FIT -> fitRect(frame.w, frame.h, shape)
                        VideoAspect.ORIGINAL -> RectPx(picW, picH)
                    }
                } else {
                    videoSize = frame
                }
                val subSize = fitRect(stageW, stageH, shape)

                // Keep VLC's window and zoom in step with the layout. OpenGL: the window is the
                // picture view and the zoom covers (or fits, or is 1:1) inside it. Direct output:
                // zoom is off and the window is the whole stage, so subtitles are laid out
                // against the stage and the picture view's own shape keeps the buffer unstretched.
                LaunchedEffect(s, directOut, videoSize.w, videoSize.h, stageW, stageH, wantedZoom) {
                    if (directOut) {
                        s.setZoom(0f)
                        s.setWindowSize(stageW.roundToInt(), stageH.roundToInt())
                    } else {
                        s.setWindowSize(videoSize.w.roundToInt(), videoSize.h.roundToInt())
                        s.setZoom(wantedZoom)
                    }
                }

                key(s) {
                    Box(
                        modifier = Modifier
                            .pictureSize(stageW, stageH)
                            .graphicsLayer { rotationZ = 90f * quarterTurns },
                        contentAlignment = Alignment.Center
                    ) {
                        // Picture frame: the whole stage for Fill, Fit and Original, the centred
                        // 16:9 / 4:3 rectangle otherwise. Whatever the picture spills over (cover
                        // crop, Original larger than the screen) is clipped here.
                        Box(
                            modifier = Modifier
                                .pictureSize(frame.w, frame.h)
                                .clipToBounds(),
                            contentAlignment = Alignment.Center
                        ) {
                            AndroidView(
                                factory = { videoView },
                                modifier = Modifier.pictureSize(videoSize.w, videoSize.h)
                            )
                        }
                        // Subtitles surface for the direct output, above the frame box and never
                        // clipped to the picture frame.
                        AndroidView(
                            factory = { subView },
                            modifier = Modifier.pictureSize(subSize.w, subSize.h)
                        )
                    }
                }
            }
        }
    }
}
/**
 * Transport capsule: previous, skip back 10 seconds, play / pause, skip forward 10 seconds and
 * next grouped as one vertical glass pill.
 */
@Composable
private fun TransportCapsule(
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    playing: Boolean,
    onPrev: () -> Unit,
    onSkipBack: () -> Unit,
    onPlay: () -> Unit,
    onSkipForward: () -> Unit,
    onNext: () -> Unit
) {
    LiquidSurface(
        modifier = Modifier.width(54.dp),
        radius = 27.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        contentPadding = PaddingValues(4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            CapsuleGlyphButton(glyph = { tint, sw -> drawBackGlyph(tint, sw) }, onClick = onPrev, label = "Previous clip")
            CapsuleGlyphButton(glyph = { tint, sw -> drawSkipBack10Glyph(tint, sw) }, onClick = onSkipBack, label = "Back 10 seconds")
            RoundGlyphButton(
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                size = 44.dp,
                label = if (playing) "Pause" else "Play",
                glyph = { tint, sw -> if (playing) drawPauseGlyph(tint, sw) else drawPlayGlyph(tint, sw) },
                onClick = onPlay
            )
            CapsuleGlyphButton(glyph = { tint, sw -> drawSkipForward10Glyph(tint, sw) }, onClick = onSkipForward, label = "Forward 10 seconds")
            CapsuleGlyphButton(glyph = { tint, sw -> drawForwardGlyph(tint, sw) }, onClick = onNext, label = "Next clip")
        }
    }
}

/** Glyph-only tap target used inside the transport capsule (no second glass circle), spring press. */
@Composable
private fun CapsuleGlyphButton(
    glyph: DrawScope.(Color, Float) -> Unit,
    onClick: () -> Unit,
    label: String,
    size: Dp = 40.dp
) {
    val colors = LocalFluidColors.current
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .size(size)
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                detectTapGestures {
                    onClick()
                    scope.launch {
                        pop.snapTo(0.74f)
                        pop.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium))
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            Modifier
                .size(size * 0.46f)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
        ) {
            glyph(colors.ink.copy(alpha = 0.72f), this.size.width * 0.095f)
        }
    }
}

/**
 * Bottom scrub line: elapsed time, the played fill with a draggable round knob, and the clip
 * length. The fill and knob read [progressState] in the draw phase only, so polling the player
 * never recomposes the bar; tap or drag anywhere on the track to seek.
 */
@Composable
private fun ScrubBar(
    progressState: State<Float>,
    positionMs: () -> Long,
    durationMs: () -> Long,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val posText by remember { derivedStateOf { formatDuration((positionMs() / 1000L).toInt()) } }
    val durText by remember { derivedStateOf { formatDuration((durationMs() / 1000L).toInt()) } }
    var width by remember { mutableIntStateOf(0) }
    val labelStyle = TextStyle(
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1f), 4f)
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(text = posText, maxLines = 1, softWrap = false, style = labelStyle)
        Canvas(
            Modifier
                .weight(1f)
                .height(34.dp)
                .onSizeChanged { width = it.width }
                // TalkBack: announced as a progress bar; the range info is read when the
                // accessibility tree is built, so polling the player doesn't recompose the bar.
                .semantics {
                    contentDescription = "Playback position"
                    progressBarRangeInfo = ProgressBarRangeInfo(progressState.value.coerceIn(0f, 1f), 0f..1f)
                }
                .pointerInput(Unit) {
                    detectTapGestures { off -> if (width > 0) onSeek(off.x / width) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { off -> if (width > 0) onSeek(off.x / width) },
                        onDragEnd = {},
                        onDragCancel = {}
                    ) { change, _ ->
                        if (width > 0) onSeek(change.position.x / width)
                        change.consume()
                    }
                }
        ) {
            val cy = size.height / 2f
            val trackH = 7.dp.toPx()
            val inset = trackH / 2f + 1.dp.toPx()
            val left = inset
            val right = size.width - inset
            // Base track.
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(left, cy),
                end = Offset(right, cy),
                strokeWidth = trackH,
                cap = StrokeCap.Round
            )
            val frac = progressState.value.coerceIn(0f, 1f)
            val x = left + (right - left) * frac
            // Played fill.
            if (x > left) {
                drawLine(
                    color = Color(0xFFFBF7F0),
                    start = Offset(left, cy),
                    end = Offset(x, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round
                )
            }
            // Knob.
            val kr = 12.dp.toPx()
            drawCircle(color = Color(0xFFBDB5AA), radius = kr, center = Offset(x, cy))
            drawCircle(color = Color(0xFFF3EDE4), radius = kr * 0.86f, center = Offset(x, cy))
        }
        Text(text = durText, maxLines = 1, softWrap = false, textAlign = TextAlign.End, style = labelStyle)
    }
}