package com.lovesick44.fluidlens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.lovesick44.fluidlens.data.MockPhotos
import com.lovesick44.fluidlens.data.MockVideos
import com.lovesick44.fluidlens.data.MockPhoto
import com.lovesick44.fluidlens.data.MockVideo
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.DefaultGlassSpec
import com.lovesick44.fluidlens.theme.FluidLensTheme
import com.lovesick44.fluidlens.theme.GlassQuality
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.DockTab
import com.lovesick44.fluidlens.ui.glass.DropletDock
import com.lovesick44.fluidlens.ui.glass.PourAnimatedContent
import com.lovesick44.fluidlens.ui.glass.dialed
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.screens.AlbumsScreen
import com.lovesick44.fluidlens.ui.screens.HomeScreen
import com.lovesick44.fluidlens.ui.screens.MomentsScreen
import com.lovesick44.fluidlens.ui.screens.PhotoDetailScreen
import com.lovesick44.fluidlens.ui.screens.SearchScreen
import com.lovesick44.fluidlens.ui.screens.SettingsScreen
import com.lovesick44.fluidlens.ui.screens.TimelineScreen
import com.lovesick44.fluidlens.ui.screens.VideoPlayerScreen
import com.lovesick44.fluidlens.ui.screens.VideosScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Debug/smoke affordance:
        // adb shell am start ... --es screen home|pics|timeline|videos|albums|moments|search|settings|detail|player
        val launchScreen = intent?.getStringExtra("screen")
        setContent {
            FluidLensApp(launchScreen = launchScreen)
        }
    }
}

@Composable
private fun FluidLensApp(launchScreen: String? = null) {
    var quality by rememberSaveable { mutableStateOf(GlassQuality.HIGH) }
    val spec = remember(quality) { DefaultGlassSpec.dialed(quality) }
    FluidLensTheme(glass = spec) {
        AppScaffold(spec = spec, quality = quality, onQualityChange = { quality = it }, launchScreen = launchScreen)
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
    val photos = remember { MockPhotos }
    val videos = remember { MockVideos }

    // ---- Navigation state: five dock tabs + pour-in overlays ----
    var tab by rememberSaveable {
        mutableStateOf(
            when (launchScreen) {
                "pics", "timeline" -> DockTab.PICS
                "videos" -> DockTab.VIDEOS
                "albums" -> DockTab.ALBUMS
                "moments" -> DockTab.MOMENTS
                else -> DockTab.HOME
            }
        )
    }
    var opened by remember {
        mutableStateOf(if (launchScreen == "detail") photos.firstOrNull() else null)
    }
    var settingsOpen by rememberSaveable { mutableStateOf(launchScreen == "settings") }
    var searchOpen by rememberSaveable { mutableStateOf(launchScreen == "search") }
    var playingVideo by remember {
        mutableStateOf(if (launchScreen == "player") videos.firstOrNull() else null)
    }
    val overlayVisible = opened != null || settingsOpen || searchOpen || playingVideo != null

    val dockBackdrop = remember(photos) { sceneBackdrop(sceneBrush(photos.take(12))) }
    val dockAverage = remember { averageColors(photos.take(12).map { it.average }) }
    val overlayProgress by animateFloatAsState(
        targetValue = if (overlayVisible) 1f else 0f,
        animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.pour(),
        label = "overlayProgress"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep)))
    ) {
        // Tab content pours between the five tabs.
        PourAnimatedContent(targetState = tab, modifier = Modifier.fillMaxSize()) { current ->
            when (current) {
                DockTab.HOME -> HomeScreen(
                    photos = photos,
                    videos = videos,
                    spec = spec,
                    onOpen = { photo: MockPhoto, _: Int -> opened = photo },
                    onNavigate = { target: DockTab -> tab = target },
                    onSearch = { searchOpen = true },
                    onSettings = { settingsOpen = true },
                    modifier = Modifier.fillMaxSize()
                )
                DockTab.PICS -> TimelineScreen(
                    photos = photos,
                    spec = spec,
                    onOpen = { photo, _ -> opened = photo },
                    onSearch = { searchOpen = true },
                    onSettings = { settingsOpen = true },
                    modifier = Modifier.fillMaxSize()
                )
                DockTab.VIDEOS -> VideosScreen(
                    videos = videos,
                    spec = spec,
                    onPlay = { video: MockVideo -> playingVideo = video },
                    onSearch = { searchOpen = true },
                    onSettings = { settingsOpen = true },
                    modifier = Modifier.fillMaxSize()
                )
                DockTab.ALBUMS -> AlbumsScreen(
                    photos = photos,
                    spec = spec,
                    onOpenAlbum = { name: String ->
                        photos.firstOrNull { it.album == name }?.let { opened = it }
                    },
                    onSearch = { searchOpen = true },
                    onSettings = { settingsOpen = true },
                    modifier = Modifier.fillMaxSize()
                )
                DockTab.MOMENTS -> MomentsScreen(
                    photos = photos,
                    spec = spec,
                    onOpen = { photo: MockPhoto, _: Int -> opened = photo },
                    onSearch = { searchOpen = true },
                    onSettings = { settingsOpen = true },
                    modifier = Modifier.fillMaxSize()
                )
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
                spec = spec,
                onOpen = { photo, _ -> opened = photo },
                onBack = { searchOpen = false },
                modifier = Modifier.fillMaxSize()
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
                modifier = Modifier.fillMaxSize()
            )
        }

        // Mock video player overlay (opened from a Videos card).
        val video = playingVideo
        AnimatedVisibility(
            visible = video != null,
            enter = fadeIn(com.lovesick44.fluidlens.theme.FluidMotion.pour<Float>()) +
                slideInVertically(animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.pour<androidx.compose.ui.unit.IntOffset>()) { it / 6 },
            exit = fadeOut(com.lovesick44.fluidlens.theme.FluidMotion.standard<Float>()) +
                slideOutVertically(animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.standard<androidx.compose.ui.unit.IntOffset>()) { it / 8 }
        ) {
            if (video != null) {
                VideoPlayerScreen(
                    video = video,
                    spec = spec,
                    onDismiss = { playingVideo = null },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Detail overlay (topmost): pours in over everything; reverse on dismiss.
        val current = opened
        AnimatedVisibility(
            visible = current != null,
            enter = fadeIn(com.lovesick44.fluidlens.theme.FluidMotion.pour<Float>()) +
                slideInVertically(animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.pour<androidx.compose.ui.unit.IntOffset>()) { it / 6 },
            exit = fadeOut(com.lovesick44.fluidlens.theme.FluidMotion.standard<Float>()) +
                slideOutVertically(animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.standard<androidx.compose.ui.unit.IntOffset>()) { it / 8 }
        ) {
            if (current != null) {
                PhotoDetailScreen(
                    photo = current,
                    spec = spec,
                    onDismiss = { opened = null },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    // Back cascade: detail -> player -> search -> settings -> non-Home tab -> Home.
    BackHandler(enabled = opened != null) { opened = null }
    BackHandler(enabled = opened == null && playingVideo != null) { playingVideo = null }
    BackHandler(enabled = opened == null && playingVideo == null && searchOpen) { searchOpen = false }
    BackHandler(enabled = opened == null && playingVideo == null && !searchOpen && settingsOpen) { settingsOpen = false }
    BackHandler(enabled = opened == null && playingVideo == null && !searchOpen && !settingsOpen && tab != DockTab.HOME) {
        tab = DockTab.HOME
    }
}
