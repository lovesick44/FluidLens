package com.lovesick44.fluidlens

import android.Manifest
import android.app.Activity
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lovesick44.fluidlens.data.GalleryFile
import com.lovesick44.fluidlens.data.GalleryOps
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.GalleryRepository
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.MediaSort
import com.lovesick44.fluidlens.data.Prefs
import com.lovesick44.fluidlens.data.ToneSampling
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.TrashStore
import com.lovesick44.fluidlens.data.VideoPosterPrefetcher
import com.lovesick44.fluidlens.data.runTransferOp
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.feature.albums.AlbumsScreen
import com.lovesick44.fluidlens.feature.home.buildHomeSummary
import com.lovesick44.fluidlens.feature.home.HomeScreen
import com.lovesick44.fluidlens.feature.moments.MomentsScreen
import com.lovesick44.fluidlens.feature.photos.PhotoDetailScreen
import com.lovesick44.fluidlens.feature.photos.TimelineScreen
import com.lovesick44.fluidlens.feature.search.SearchScreen
import com.lovesick44.fluidlens.feature.settings.SettingsScreen
import com.lovesick44.fluidlens.feature.trash.TrashScreen
import com.lovesick44.fluidlens.feature.videos.VideoPlayerScreen
import com.lovesick44.fluidlens.feature.videos.VideosScreen
import com.lovesick44.fluidlens.theme.DefaultGlassSpec
import com.lovesick44.fluidlens.theme.FluidLensTheme
import com.lovesick44.fluidlens.theme.GlassQuality
import com.lovesick44.fluidlens.theme.LightFluidColors
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.DockTab
import com.lovesick44.fluidlens.ui.glass.DropletDock
import com.lovesick44.fluidlens.ui.glass.dialed
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.kit.AllFilesPrompt
import com.lovesick44.fluidlens.feature.videos.VideoPip
import com.lovesick44.fluidlens.ui.kit.GalleryGate
import com.lovesick44.fluidlens.ui.kit.TransferMode
import com.lovesick44.fluidlens.ui.kit.openAppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Preferences choose the in-app appearance after the first frame; bar icon contrast is
        // updated from that choice once preferences load.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        // Debug/smoke affordance (debuggable builds only — a release build ignores the extra):
        // adb shell am start ... --es screen home|pics|timeline|videos|albums|moments|search|settings|detail|player
        val launchScreen = if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            intent?.getStringExtra("screen")
        } else null
        setContent {
            FluidLensApp(launchScreen = launchScreen)
        }
    }

    /**
     * Pressing Home while the video player is open shrinks it into a floating picture-in-picture
     * window instead of leaving the app: the clip keeps playing above the Home screen with the
     * system's own play / pause / expand controls. Every other screen leaves normally.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (VideoPip.open && !VideoPip.inPip) {
            // Same clamped request the player's PiP button uses (see VideoPip.requestParams).
            runCatching { enterPictureInPictureMode(VideoPip.requestParams()) }
        }
    }

    /** The player watches this through [VideoPip.inPip] to hide its chrome while floating. */
    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        VideoPip.inPip = isInPictureInPictureMode
    }
}

@Composable
private fun FluidLensApp(launchScreen: String? = null) {
    val context = LocalContext.current
    // SharedPreferences parsing touches disk: load it on an IO thread and show the plain backdrop
    // for the frame or two it takes, instead of stalling the app's first frame on main-thread IO.
    var prefsLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { Prefs.load(context.applicationContext) }
        prefsLoaded = true
    }
    // Once settings are known, purge trash past its retention window (also off the main thread).
    LaunchedEffect(prefsLoaded) {
        if (prefsLoaded) {
            withContext(Dispatchers.IO) {
                TrashStore.purgeOlderThan(context.applicationContext, Prefs.keepDays)
            }
        }
    }
    if (!prefsLoaded) {
        Box(Modifier.fillMaxSize().background(LightFluidColors.backdrop))
        return
    }
    // Appearance and glass controls are persisted in Prefs and update the whole app immediately.
    val quality = Prefs.glassQuality
    val darkTheme = Prefs.darkTheme
    val refraction = Prefs.glassRefractionDp
    val blur = Prefs.glassBlurDp
    val rim = Prefs.glassRimDp
    val veil = Prefs.glassVeil
    val spec = remember(quality, refraction, blur, rim, veil) {
        DefaultGlassSpec.copy(
            refraction = refraction.dp,
            blur = blur.dp,
            rimWidth = rim.dp,
            tintLight = veil,
            tintDark = (veil * 1.5f).coerceIn(0.09f, 0.195f)
        ).dialed(quality)
    }
    FluidLensTheme(dark = darkTheme, glass = spec) {
        AppScaffold(
            spec = spec,
            quality = quality,
            onQualityChange = { Prefs.setGlassQuality(context.applicationContext, it) },
            launchScreen = launchScreen
        )
    }
}

@Composable
private fun AppScaffold(
    spec: com.lovesick44.fluidlens.theme.GlassSpec,
    quality: GlassQuality,
    onQualityChange: (GlassQuality) -> Unit,
    launchScreen: String? = null
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // ---- Real gallery access: MediaStore permissions + partial (user-selected) access ----
    var imagesAccess by remember { mutableStateOf(GalleryRepository.hasImagesAccess(context)) }
    var videosAccess by remember { mutableStateOf(GalleryRepository.hasVideosAccess(context)) }
    var denied by rememberSaveable { mutableStateOf(false) }
    val access = imagesAccess || videosAccess

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        imagesAccess = GalleryRepository.hasImagesAccess(context)
        videosAccess = GalleryRepository.hasVideosAccess(context)
        if (!imagesAccess && !videosAccess) denied = true
    }
    val requestAccess: () -> Unit = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
        )
    }
    // "All files access" (MANAGE_EXTERNAL_STORAGE) gates real disk writes: copy / move / merge.
    var allFilesGranted by remember { mutableStateOf(GalleryOps.hasAllFilesAccess()) }
    val requestAllFiles: () -> Unit = {
        if (!GalleryOps.openAllFilesSettings(context)) openAppSettings(context)
    }
    // Re-check access whenever we come back to the foreground (e.g. returning from Settings).
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                imagesAccess = GalleryRepository.hasImagesAccess(context)
                videosAccess = GalleryRepository.hasVideosAccess(context)
                allFilesGranted = GalleryOps.hasAllFilesAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // ---- Real gallery contents + per-photo palette tones ----
    var photos by remember { mutableStateOf<List<GalleryPhoto>>(emptyList()) }
    var videos by remember { mutableStateOf<List<GalleryVideo>>(emptyList()) }
    val tones = remember { ToneStore() }
    val tonedKeys = remember { mutableSetOf<String>() }
    // Bumped after every real disk operation (copy / move / merge / trash) to reload the gallery.
    var refreshTick by remember { mutableIntStateOf(0) }
    // Trash viewer overlay + the one-time ask for All files access once media access is granted.
    var trashOpen by remember { mutableStateOf(false) }
    var allFilesPromptDone by rememberSaveable { mutableStateOf(false) }

    // allFilesGranted is a key too: granting it makes the SVG files appear in Pics.
    LaunchedEffect(access, imagesAccess, videosAccess, allFilesGranted, refreshTick) {
        if (access) {
            if (imagesAccess) photos = GalleryRepository.loadPhotos(context)
            if (videosAccess) videos = GalleryRepository.loadVideos(context)
            // Evict sampled tones for photos that are no longer in the gallery, so the store
            // tracks the current library instead of growing for the life of the process.
            val alive = photos.map { it.key }.toSet()
            tones.retain(alive)
            tonedKeys.retainAll(alive)
        } else {
            photos = emptyList()
            videos = emptyList()
            tones.retain(emptySet())
            tonedKeys.clear()
        }
    }
    // Destination folders for the move / copy picker: every folder holding photos or videos, plus Pictures.
    val folders = remember(photos, videos) { GalleryOps.destinationFolders(photos, videos) }
    val recentVideos = Prefs.recentVideos
    val homeSummary = remember(photos, videos, recentVideos) {
        lazy(LazyThreadSafetyMode.NONE) { buildHomeSummary(photos, videos, recentVideos) }
    }
    val defaultSort = Prefs.defaultMediaSort()
    val photoAlbums = remember(photos) {
        lazy(LazyThreadSafetyMode.NONE) { photos.map { it.album }.distinct() }
    }
    val sortedPhotos = remember(photos, defaultSort) {
        lazy(LazyThreadSafetyMode.NONE) {
            when (defaultSort) {
                MediaSort.NEWEST -> photos.sortedByDescending { it.date }
                MediaSort.OLDEST -> photos.sortedBy { it.date }
                MediaSort.NAME -> photos.sortedBy { it.title.lowercase() }
            }
        }
    }
    val videoAlbums = remember(videos) {
        lazy(LazyThreadSafetyMode.NONE) { videos.map { it.album }.distinct() }
    }
    val sortedVideos = remember(videos, defaultSort) {
        lazy(LazyThreadSafetyMode.NONE) {
            when (defaultSort) {
                MediaSort.NEWEST -> videos.sortedByDescending { it.date }
                MediaSort.OLDEST -> videos.sortedBy { it.date }
                MediaSort.NAME -> videos.sortedBy { it.title.lowercase() }
            }
        }
    }
    // Lazy values are owned above the tab provider: compute only when a tab first needs them,
    // then reuse the same summary and default-order lists on later entries.
    val scope = rememberCoroutineScope()

    // Sample each new photo once through Coil's palette (72px rendition, main-thread writes).
    // Only the photos the first screenful, the dock and the backdrops actually show are decoded
    // straight away; the rest of a newly imported library is filled in by a deferred pass that
    // waits for the UI to settle and runs two at a time, so tone sampling never competes with the
    // first scroll. Videos are left on the neutral tone: decoding a frame of every clip just to
    // tint a placeholder made the Videos tab crawl, and their posters cover the tile within a
    // frame or two.
    LaunchedEffect(photos) {
        val untoned = ArrayList<Triple<String, Any, Long?>>()
        photos.forEach { p -> if (p.key !in tonedKeys) untoned += Triple(p.key, p.uri, null) }
        if (untoned.isEmpty()) return@LaunchedEffect

        suspend fun sample(batch: List<Triple<String, Any, Long?>>, concurrency: Int, gapMs: Long) {
            batch.chunked(concurrency).forEach { chunk ->
                val results = coroutineScope {
                    chunk.map { item ->
                        async(Dispatchers.IO) { item.first to GalleryRepository.tone(context, item.second, item.third) }
                    }.awaitAll()
                }
                results.forEach { pair -> tonedKeys.add(pair.first) }
                tones.putAll(results)
                if (gapMs > 0) delay(gapMs)
            }
        }

        val (priority, bulk) = ToneSampling.split(untoned)
        sample(priority, ToneSampling.PRIORITY_CONCURRENCY, gapMs = 0)
        if (bulk.isEmpty()) return@LaunchedEffect
        delay(ToneSampling.SETTLE_DELAY_MS)
        sample(bulk, ToneSampling.BULK_CONCURRENCY, ToneSampling.BULK_GAP_MS)
    }

    // No bundled demo photos: without access, show the permission gate instead of fake content.
    if (!access) {
        GalleryGate(
            denied = denied,
            onAllow = requestAccess,
            onOpenSettings = { openAppSettings(context) },
            spec = spec,
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    // ---- Navigation state: five dock tabs + pour-in overlays ----
    var tab by rememberSaveable {
        mutableStateOf(
            when (launchScreen) {
                "home" -> DockTab.HOME
                "pics", "timeline" -> DockTab.PICS
                "videos" -> DockTab.VIDEOS
                "albums" -> DockTab.ALBUMS
                "moments" -> DockTab.MOMENTS
                else -> if (Prefs.rememberTab) {
                    DockTab.entries.firstOrNull { it.name == Prefs.lastTab } ?: DockTab.HOME
                } else {
                    DockTab.HOME
                }
            }
        )
    }
    // Remember the tab you leave (only while the setting is on).
    LaunchedEffect(tab) {
        if (Prefs.rememberTab) Prefs.setLastTab(context, tab.name)
    }
    // Warm the video posters in the background while another tab is showing: after the library
    // has settled, one clip at a time, with a short pause between clips. The Videos tab then opens
    // with its posters already cached and does no heavy thumbnail work while the dock animates.
    // Cancelled and restarted whenever the clip list or the visible tab changes, so nothing is
    // generated while Videos itself is on screen (the grid's own requests cover that case, through
    // the same single lane).
    LaunchedEffect(videos, tab) {
        if (tab == DockTab.VIDEOS || videos.isEmpty()) return@LaunchedEffect
        delay(1500)
        VideoPosterPrefetcher.warm(context, videos)
    }
    var opened by remember { mutableStateOf<GalleryPhoto?>(null) }
    // True while the next open of the detail viewer should start in slideshow mode (Moments play).
    var slideshowStart by remember { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(launchScreen == "settings") }
    var searchOpen by rememberSaveable { mutableStateOf(launchScreen == "search") }
    var playingVideo by remember { mutableStateOf<GalleryVideo?>(null) }
    // Viewer bars use light glyphs over the dark full-screen media backdrop, regardless of app theme.
    LaunchedEffect(colors.dark, opened != null, playingVideo != null) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val useDarkBarIcons = !colors.dark && opened == null && playingVideo == null
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = useDarkBarIcons
            isAppearanceLightNavigationBars = useDarkBarIcons
        }
    }
    // Videos of the current scope, played as a playlist with auto-next / loop from the tapped clip.
    var videoPlaylist by remember { mutableStateOf<List<GalleryVideo>>(emptyList()) }
    var deepLinkDone by remember { mutableStateOf(false) }
    // Deep links ("detail" / "player") open on the first real item once the gallery has loaded.
    LaunchedEffect(photos, videos) {
        if (!deepLinkDone) {
            if (launchScreen == "detail" && opened == null && photos.isNotEmpty()) {
                opened = photos.first()
                deepLinkDone = true
            } else if (launchScreen == "player" && playingVideo == null && videos.isNotEmpty()) {
                playingVideo = videos.first()
                deepLinkDone = true
            }
        }
    }
    val overlayVisible = opened != null || settingsOpen || searchOpen || trashOpen || playingVideo != null

    // ---- Real copy / move / merge / trash on disk: toast the outcome, then reload the gallery ----
    val resetDetail: () -> Unit = { refreshTick++ }
    val onTransferFiles: (List<GalleryFile>, String, TransferMode) -> Unit = { files, destPath, mode ->
        runTransferOp(
            scope = scope,
            context = context,
            verb = if (mode == TransferMode.MOVE) "Moved" else "Copied",
            onDone = resetDetail
        ) {
            if (mode == TransferMode.MOVE) GalleryOps.moveFiles(context, files, destPath)
            else GalleryOps.copyFiles(context, files, destPath)
        }
    }
    // Trash: moves the real files into the app's trash folder; needs All files access.
    val onTrashFiles: (List<GalleryFile>) -> Unit = { files ->
        if (!allFilesGranted) {
            requestAllFiles()
        } else {
            runTransferOp(scope = scope, context = context, verb = "Trashed", onDone = resetDetail) {
                com.lovesick44.fluidlens.data.TrashStore.trash(context, files)
            }
        }
    }
    val onTransferFolders: (List<String>, String, TransferMode) -> Unit = { sources, destPath, mode ->
        runTransferOp(
            scope = scope,
            context = context,
            verb = if (mode == TransferMode.MOVE) "Moved" else "Copied",
            onDone = resetDetail
        ) {
            GalleryOps.transferFolders(context, sources, destPath, copy = mode == TransferMode.COPY)
        }
    }
    val onMergeFolders: (List<String>, String) -> Unit = { sources, name ->
        runTransferOp(scope = scope, context = context, verb = "Merged", onDone = resetDetail) {
            GalleryOps.mergeFolders(context, sources, name)
        }
    }
    val dockTonesVersion = tones.version
    val dockColors = remember(photos, dockTonesVersion) { photos.take(12).map { tones[it.key].average } }
    val dockBackdrop = remember(dockColors, colors.dark) { sceneBackdrop(sceneBrush(dockColors, colors.dark)) }
    val dockAverage = remember(dockColors) { averageColors(dockColors) }
    val overlayProgress by animateFloatAsState(
        targetValue = if (overlayVisible) 1f else 0f,
        animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.pour(),
        label = "overlayProgress"
    )

    // Back cascade: detail -> player -> search -> settings -> non-Home tab -> Home. Registered
    // before the overlays and sheets below so that a sheet's own BackHandler (composed later)
    // takes priority while it is open.
    BackHandler(enabled = opened != null) { opened = null; slideshowStart = false }
    BackHandler(enabled = opened == null && playingVideo != null) { playingVideo = null }
    BackHandler(enabled = opened == null && playingVideo == null && searchOpen) { searchOpen = false }
    BackHandler(enabled = opened == null && playingVideo == null && !searchOpen && settingsOpen) { settingsOpen = false }
    BackHandler(enabled = opened == null && playingVideo == null && !searchOpen && !settingsOpen && trashOpen) { trashOpen = false }
    BackHandler(enabled = opened == null && playingVideo == null && !searchOpen && !settingsOpen && !trashOpen && tab != DockTab.HOME) {
        tab = DockTab.HOME
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep)))
    ) {
        // Keep each tab's state parked while a short spring fade/scale hands the screen to the
        // new tab; the dock's own pill animation remains independent from the content transition.
        val tabState = rememberSaveableStateHolder()
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                (
                    fadeIn(com.lovesick44.fluidlens.theme.FluidMotion.standard<Float>()) +
                        scaleIn(
                            animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.standard(),
                            initialScale = 0.985f
                        )
                    ) togetherWith fadeOut(com.lovesick44.fluidlens.theme.FluidMotion.standard<Float>())
            },
            label = "dockTabContent"
        ) { destination ->
            tabState.SaveableStateProvider(destination.name) {
                when (destination) {
                    DockTab.HOME -> HomeScreen(
                        photos = photos,
                        videos = videos,
                        tones = tones,
                        spec = spec,
                        onOpen = { photo: GalleryPhoto, _: Int ->
                            slideshowStart = false
                            opened = photo
                        },
                        onNavigate = { target: DockTab -> tab = target },
                        homeSummary = homeSummary.value,
                        onSearch = { searchOpen = true },
                        onSettings = { settingsOpen = true },
                        onTrash = { trashOpen = true },
                        modifier = Modifier.fillMaxSize(),
                        showCounts = Prefs.homeCounts,
                        onPlayVideo = { v: GalleryVideo ->
                            videoPlaylist = videos
                            playingVideo = v
                        }
                    )
                    DockTab.PICS -> TimelineScreen(
                        photos = photos,
                        tones = tones,
                        spec = spec,
                        onOpen = { photo, _ -> slideshowStart = false; opened = photo },
                        albums = photoAlbums.value,
                        defaultSort = defaultSort,
                        defaultSortedPhotos = sortedPhotos,
                        onOpenTrash = { trashOpen = true },
                        folders = folders,
                        allFilesGranted = allFilesGranted,
                        onRequestAllFiles = requestAllFiles,
                        onTransfer = onTransferFiles,
                        onTrash = onTrashFiles,
                        modifier = Modifier.fillMaxSize()
                    )
                    DockTab.VIDEOS -> VideosScreen(
                        videos = videos,
                        tones = tones,
                        spec = spec,
                        onPlay = { video: GalleryVideo ->
                            // Play the whole Videos tab as a playlist, starting from the tapped clip.
                            videoPlaylist = videos
                            playingVideo = video
                        },
                        albums = videoAlbums.value,
                        defaultSort = defaultSort,
                        defaultSortedVideos = sortedVideos,
                        onAllowVideos = if (!videosAccess) requestAccess else null,
                        onOpenTrash = { trashOpen = true },
                        folders = folders,
                        allFilesGranted = allFilesGranted,
                        onRequestAllFiles = requestAllFiles,
                        onTransfer = onTransferFiles,
                        onTrash = onTrashFiles,
                        modifier = Modifier.fillMaxSize()
                    )
                    DockTab.ALBUMS -> AlbumsScreen(
                        photos = photos,
                        videos = videos,
                        tones = tones,
                        spec = spec,
                        onOpenAlbum = { name: String ->
                            // An album can hold photos only, clips only, or both: open its newest item.
                            val hit = photos.firstOrNull { it.album == name }
                            if (hit != null) {
                                slideshowStart = false
                                opened = hit
                            } else {
                                val clip = videos.firstOrNull { it.album == name }
                                if (clip != null) {
                                    videoPlaylist = videos.filter { it.album == name }
                                    playingVideo = clip
                                }
                            }
                        },
                        onOpenTrash = { trashOpen = true },
                        folders = folders,
                        allFilesGranted = allFilesGranted,
                        onRequestAllFiles = requestAllFiles,
                        onTransferFolders = onTransferFolders,
                        onMerge = onMergeFolders,
                        onTrash = onTrashFiles,
                        modifier = Modifier.fillMaxSize()
                    )
                    DockTab.MOMENTS -> MomentsScreen(
                        photos = photos,
                        tones = tones,
                        spec = spec,
                        onOpen = { photo: GalleryPhoto, _: Int ->
                            slideshowStart = false
                            opened = photo
                        },
                        onOpenSlideshow = { photo: GalleryPhoto, _: Int ->
                            slideshowStart = true
                            opened = photo
                        },
                        onOpenPics = { tab = DockTab.PICS },
                        onSearch = { searchOpen = true },
                        onSettings = { settingsOpen = true },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Floating droplet dock: Home, Pics, Videos, Albums, Moments. Sinks away under overlays.
        DropletDock(
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
                .graphicsLayer {
                    val hidden = if (overlayVisible) 1f - overlayProgress else 1f
                    translationY = with(density) { 40.dp.toPx() } * (1f - hidden)
                    alpha = hidden.coerceIn(0f, 1f)
                },
            backdrop = dockBackdrop,
            contentAverage = dockAverage,
            spec = spec
        )

        // Search overlay (opened from the magnifier pill in every top bar).
        AnimatedVisibility(
            visible = searchOpen,
            enter = fadeIn(com.lovesick44.fluidlens.theme.FluidMotion.pour<Float>()) +
                slideInVertically(animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.pour<androidx.compose.ui.unit.IntOffset>()) { it / 8 },
            exit = fadeOut(com.lovesick44.fluidlens.theme.FluidMotion.standard<Float>()) +
                slideOutVertically(animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.standard<androidx.compose.ui.unit.IntOffset>()) { it / 10 }
        ) {
            SearchScreen(
                photos = photos,
                tones = tones,
                spec = spec,
                onOpen = { photo, _ -> slideshowStart = false; opened = photo },
                onBack = { searchOpen = false },
                modifier = Modifier.fillMaxSize(),
                videos = videos,
                // A video hit opens the player over the search page, with the whole video list
                // as its playlist (so swiping in the player continues through every clip); closing
                // the player returns to the same search results.
                onOpenVideo = { v -> videoPlaylist = videos; playingVideo = v }
            )
        }

        // Settings overlay (opened from the gear-only pill in every top bar).
        AnimatedVisibility(
            visible = settingsOpen,
            enter = fadeIn(com.lovesick44.fluidlens.theme.FluidMotion.pour<Float>()) +
                slideInVertically(animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.pour<androidx.compose.ui.unit.IntOffset>()) { it / 8 },
            exit = fadeOut(com.lovesick44.fluidlens.theme.FluidMotion.standard<Float>()) +
                slideOutVertically(animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.standard<androidx.compose.ui.unit.IntOffset>()) { it / 10 }
        ) {
            SettingsScreen(
                quality = quality,
                onQualityChange = onQualityChange,
                spec = spec,
                onBack = { settingsOpen = false },
                allFilesGranted = allFilesGranted,
                onRequestAllFiles = requestAllFiles,
                photosAllowed = imagesAccess || videosAccess,
                onManagePhotos = { if (imagesAccess && videosAccess) openAppSettings(context) else requestAccess() },
                onOpenTrash = {
                    settingsOpen = false
                    trashOpen = true
                },
                onRescan = { refreshTick++ },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Trash viewer overlay (opened from the bin circle on Home).
        AnimatedVisibility(
            visible = trashOpen,
            enter = fadeIn(com.lovesick44.fluidlens.theme.FluidMotion.pour<Float>()) +
                slideInVertically(animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.pour<androidx.compose.ui.unit.IntOffset>()) { it / 8 },
            exit = fadeOut(com.lovesick44.fluidlens.theme.FluidMotion.standard<Float>()) +
                slideOutVertically(animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.standard<androidx.compose.ui.unit.IntOffset>()) { it / 10 }
        ) {
            TrashScreen(
                spec = spec,
                onBack = { trashOpen = false },
                onChanged = { refreshTick++ },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Ask once for All files access (manage media) when media access is already granted.
        if (!allFilesGranted && !allFilesPromptDone) {
            AllFilesPrompt(
                onAllow = {
                    allFilesPromptDone = true
                    requestAllFiles()
                },
                onDismiss = { allFilesPromptDone = true },
                spec = spec
            )
        }

        // Real video player overlay (opened from a Videos card).
        // Fade only: the player starts full-frame at the top, never sliding up from below.
        // AnimatedContent keeps the outgoing player composed while it fades out (the old
        // AnimatedVisibility wrapped an "if (video != null)" that went blank the moment the
        // state was cleared, so the exit fade faded an empty box and the overlay vanished).
        AnimatedContent(
            targetState = playingVideo,
            transitionSpec = {
                fadeIn(com.lovesick44.fluidlens.theme.FluidMotion.pour<Float>()) togetherWith
                    fadeOut(com.lovesick44.fluidlens.theme.FluidMotion.standard<Float>())
            },
            // Only opening (null -> clip) and closing (clip -> null) animate. Without this the
            // target state itself was the key, so every clip change cross-faded the whole player
            // and rebuilt its state (chrome shown again, auto-hide timer restarted).
            contentKey = { it != null },
            label = "videoOverlay"
        ) { video ->
            if (video != null) {
                VideoPlayerScreen(
                    video = video,
                    playlist = videoPlaylist.ifEmpty { listOf(video) },
                    spec = spec,
                    onDismiss = { playingVideo = null },
                    modifier = Modifier.fillMaxSize(),
                    allFilesGranted = allFilesGranted,
                    onRequestAllFiles = requestAllFiles,
                    onTrash = onTrashFiles,
                    initialLoop = Prefs.loopMode,
                    initialAutoNext = Prefs.autoNext,
                    hideSec = Prefs.hideSec
                )
            }
        }

        // Detail overlay (topmost): pours in over everything; reverse on dismiss.
        // AnimatedContent keeps the outgoing viewer composed during the fade-out (see videoOverlay).
        AnimatedContent(
            targetState = opened,
            transitionSpec = {
                fadeIn(com.lovesick44.fluidlens.theme.FluidMotion.pour<Float>()) togetherWith
                    fadeOut(com.lovesick44.fluidlens.theme.FluidMotion.standard<Float>())
            },
            // Only opening (null -> photo) and closing (photo -> null) animate. Keying on the
            // photo itself made every swipe / prev / next / slideshow step cross-fade the whole
            // viewer into a brand-new composition: the top bar popped back in (chromeVisible
            // reset to true) and pin / slideshow state was lost on every photo change.
            contentKey = { it != null },
            label = "detailOverlay"
        ) { current ->
            if (current != null) {
                // The tapped photo is the starting page; the viewer snapshots the whole photo
                // list as its own pager queue, so swiping, arrows and the slideshow never change
                // `opened` (and never recompose this scaffold or reset the viewer).
                PhotoDetailScreen(
                    photo = current,
                    playlist = photos,
                    tones = tones,
                    spec = spec,
                    onDismiss = { opened = null; slideshowStart = false },
                    modifier = Modifier.fillMaxSize(),
                    allFilesGranted = allFilesGranted,
                    onRequestAllFiles = requestAllFiles,
                    onTrash = { files ->
                        onTrashFiles(files)
                        // Last photo gone (or the reload will empty the scope): leave the viewer.
                        if (photos.size <= 1) { opened = null; slideshowStart = false }
                    },
                    slideshowSec = Prefs.slideshowSec,
                    hideSec = Prefs.hideSec,
                    startSlideshow = slideshowStart
                )
            }
        }
    }
}
