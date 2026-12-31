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
import com.lovesick44.fluidlens.data.MockPhoto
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
import com.lovesick44.fluidlens.ui.screens.PhotoDetailScreen
import com.lovesick44.fluidlens.ui.screens.SearchScreen
import com.lovesick44.fluidlens.ui.screens.SettingsScreen
import com.lovesick44.fluidlens.ui.screens.TimelineScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Debug/smoke affordance: "adb shell am start ... --es screen albums|search|settings|detail"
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
    var tab by rememberSaveable {
        mutableStateOf(
            when (launchScreen) {
                "albums" -> DockTab.ALBUMS
                "search" -> DockTab.SEARCH
                "settings" -> DockTab.SETTINGS
                else -> DockTab.TIMELINE
            }
        )
    }
    var opened by remember {
        mutableStateOf(if (launchScreen == "detail") photos.firstOrNull() else null)
    }
    val dockBackdrop = remember(photos) { sceneBackdrop(sceneBrush(photos.take(12))) }
    val dockAverage = remember { averageColors(photos.take(12).map { it.average }) }
    val overlayProgress by animateFloatAsState(
        targetValue = if (opened != null) 1f else 0f,
        animationSpec = com.lovesick44.fluidlens.theme.FluidMotion.pour(),
        label = "detailOverlay"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep)))
    ) {
        // Tab content pours between tabs.
        PourAnimatedContent(targetState = tab, modifier = Modifier.fillMaxSize()) { current ->
            when (current) {
                DockTab.TIMELINE -> TimelineScreen(
                    photos = photos,
                    spec = spec,
                    onOpen = { photo, _ -> opened = photo },
                    modifier = Modifier.fillMaxSize()
                )
                DockTab.ALBUMS -> AlbumsScreen(
                    photos = photos,
                    spec = spec,
                    modifier = Modifier.fillMaxSize()
                )
                DockTab.SEARCH -> SearchScreen(
                    photos = photos,
                    spec = spec,
                    onOpen = { photo, _ -> opened = photo },
                    modifier = Modifier.fillMaxSize()
                )
                DockTab.SETTINGS -> SettingsScreen(
                    quality = quality,
                    onQualityChange = onQualityChange,
                    spec = spec,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Floating droplet dock.
        DropletDock(
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
                .graphicsLayer {
                    val hidden = if (opened != null) 1f - overlayProgress else 1f
                    translationY = with(density) { 40.dp.toPx() } * (1f - hidden)
                    alpha = hidden.coerceIn(0f, 1f)
                },
            backdrop = dockBackdrop,
            contentAverage = dockAverage,
            spec = spec
        )

        // Detail overlay: pours in over everything; reverse on dismiss.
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

    BackHandler(enabled = opened != null) { opened = null }
    BackHandler(enabled = opened == null && tab != DockTab.TIMELINE) { tab = DockTab.TIMELINE }
}
