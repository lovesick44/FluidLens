@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.Prefs
import com.lovesick44.fluidlens.data.TrashStore
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.BuildConfig
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassQuality
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.LocalBackdropAnchored
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val QUALITY_DESC = listOf(
    "No blur, light refraction - for budget GPUs.",
    "Blur on, softer dispersion.",
    "Full lens effect + chromatic dispersion."
)

/** "148 MB" style size for the trash / cache rows. */
private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000L -> "%.2f GB".format(bytes / 1_000_000_000.0)
    bytes >= 1_000_000L -> (bytes / 1_000_000L).toString() + " MB"
    bytes >= 1_000L -> (bytes / 1_000L).toString() + " KB"
    else -> bytes.toString() + " B"
}

/**
 * Extended gallery settings: a scrollable page of glass cards - Appearance (Glass quality Low /
 * Medium / High, Show counts on Home, Remember last tab), Playback (Auto-next, Default loop,
 * Slideshow interval, Auto-hide controls), Library (Rescan gallery, Include videos in Recent,
 * Default sort), Trash (Keep 7 days / 30 days / Forever, Open trash), Permissions (Photos &
 * videos, All files access) and Storage & About (trash size, clear thumbnail cache, version).
 * Every control is a real persisted preference in [Prefs]; the header is a "Settings" capsule on
 * the left and the round Esc button on the right.
 */
@Composable
fun SettingsScreen(
    quality: GlassQuality,
    onQualityChange: (GlassQuality) -> Unit,
    spec: GlassSpec,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    photosAllowed: Boolean = true,
    onManagePhotos: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onRescan: () -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    val backdrop = remember {
        sceneBackdrop(sceneBrush(listOf(Color(0xFFE7C9A8), Color(0xFF9FB7C9), Color(0xFF3E5B77))))
    }
    val avg = colors.rimBase
    val topInset = topContentInset()
    var cacheCleared by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Trash size stats the index and every trashed file: do it on IO and fill the row in when ready.
    var trashSize by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        trashSize = withContext(Dispatchers.IO) {
            formatBytes(TrashStore.list(context).sumOf { File(it.trashedPath).length() })
        }
    }
    val keepDays = Prefs.keepDays
    val keepNote = when (keepDays) {
        0 -> "Nothing is purged automatically."
        else -> "Items older than " + keepDays + " days are removed on app start."
    }
    val slideshowOptions = listOf(2, 4, 8)
    val hideOptions = listOf(3, 5, 10)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep)))
    ) {
        // Glass settings cards inside the scrolling column sample their backdrop locally
        // (LocalBackdropAnchored), so scrolling never re-runs AGSL / blur on every card.
        CompositionLocalProvider(LocalBackdropAnchored provides false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = topInset + 4.dp, start = 14.dp, end = 14.dp)
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
        ) {
            // ---- APPEARANCE ----
            GroupLabel("APPEARANCE")
            SettingsCard(spec, backdrop, avg) {
                CardItems(listOf(
                    {
                        SegmentSetting(
                            title = "Glass quality",
                            sub = QUALITY_DESC[quality.ordinal],
                            options = listOf("Low", "Medium", "High"),
                            selected = quality.ordinal
                        ) { i -> onQualityChange(GlassQuality.entries[i]) }
                    },
                    {
                        ToggleSetting(
                            title = "Show counts on Home",
                            sub = "Photos, videos and albums strip",
                            checked = Prefs.homeCounts
                        ) { Prefs.setHomeCounts(context, it) }
                    },
                    {
                        ToggleSetting(
                            title = "Remember last tab",
                            sub = "Reopen on the tab you left",
                            checked = Prefs.rememberTab
                        ) { Prefs.setRememberTab(context, it) }
                    }
                ))
            }

            // ---- PLAYBACK ----
            GroupLabel("PLAYBACK")
            SettingsCard(spec, backdrop, avg) {
                CardItems(listOf(
                    {
                        ToggleSetting(
                            title = "Auto-next video",
                            sub = "Play the next clip when one ends",
                            checked = Prefs.autoNext
                        ) { Prefs.setAutoNext(context, it) }
                    },
                    {
                        SegmentSetting(
                            title = "Default loop",
                            sub = "How videos repeat by default",
                            options = listOf("Off", "All", "One"),
                            selected = Prefs.loopMode
                        ) { Prefs.setLoopMode(context, it) }
                    },
                    {
                        SegmentSetting(
                            title = "Slideshow interval",
                            sub = "Seconds each photo stays on screen",
                            options = listOf("2s", "4s", "8s"),
                            selected = slideshowOptions.indexOf(Prefs.slideshowSec).coerceAtLeast(0)
                        ) { Prefs.setSlideshowSec(context, slideshowOptions[it]) }
                    },
                    {
                        SegmentSetting(
                            title = "Auto-hide controls",
                            sub = "In the photo and video viewer",
                            options = listOf("3s", "5s", "10s"),
                            selected = hideOptions.indexOf(Prefs.hideSec).coerceAtLeast(0)
                        ) { Prefs.setHideSec(context, hideOptions[it]) }
                    }
                ))
            }

            // ---- LIBRARY ----
            GroupLabel("LIBRARY")
            SettingsCard(spec, backdrop, avg) {
                CardItems(listOf(
                    {
                        ActionSetting(
                            title = "Rescan gallery",
                            sub = "Look for new, moved and deleted files",
                            button = "Rescan",
                            filled = true
                        ) { onRescan() }
                    },
                    {
                        ToggleSetting(
                            title = "Include videos in Recent",
                            sub = "Otherwise Recent shows photos only",
                            checked = Prefs.recentVideos
                        ) { Prefs.setRecentVideos(context, it) }
                    },
                    {
                        SegmentSetting(
                            title = "Default sort",
                            sub = "Order used in Pics, Videos and Albums",
                            options = listOf("Newest", "Oldest", "Name"),
                            selected = Prefs.sort
                        ) { Prefs.setSort(context, it) }
                    }
                ))
            }

            // ---- TRASH ----
            GroupLabel("TRASH")
            SettingsCard(spec, backdrop, avg) {
                CardItems(listOf(
                    {
                        SegmentSetting(
                            title = "Keep trashed items",
                            sub = "Older items are purged when the app starts",
                            options = listOf("7 days", "30 days", "Forever"),
                            selected = when (keepDays) { 7 -> 0; 30 -> 1; 0 -> 2; else -> 2 }
                        ) { i ->
                            Prefs.setKeepDays(
                                context,
                                when (i) { 0 -> 7; 1 -> 30; else -> 0 }
                            )
                        }
                    },
                    {
                        ActionSetting(
                            title = "Open trash",
                            sub = keepNote,
                            button = "Open",
                            filled = false
                        ) { onOpenTrash() }
                    }
                ))
            }

            // ---- PERMISSIONS ----
            GroupLabel("PERMISSIONS")
            SettingsCard(spec, backdrop, avg) {
                CardItems(listOf(
                    {
                        StatusSetting(
                            title = "Photos & videos",
                            sub = "Read your device gallery",
                            ok = photosAllowed,
                            value = if (photosAllowed) "Allowed" else "Not allowed",
                            actionLabel = "Manage",
                            onAction = onManagePhotos
                        )
                    },
                    {
                        StatusSetting(
                            title = "All files access",
                            sub = "Needed to move, copy, trash and restore files",
                            ok = allFilesGranted,
                            value = if (allFilesGranted) "Granted" else "Not granted",
                            actionLabel = if (allFilesGranted) null else "Allow",
                            onAction = onRequestAllFiles
                        )
                    }
                ))
            }

            // ---- STORAGE & ABOUT ----
            GroupLabel("STORAGE & ABOUT")
            SettingsCard(spec, backdrop, avg) {
                CardItems(listOf(
                    {
                        InfoSetting("Trash size", "Files kept in FluidLens Trash", trashSize ?: "…")
                    },
                    {
                        ActionSetting(
                            title = "Thumbnail cache",
                            sub = "Rebuilt automatically as you scroll",
                            button = if (cacheCleared) "Cleared" else "Clear",
                            filled = false
                        ) {
                            runCatching { coil.Coil.imageLoader(context).memoryCache?.clear() }
                            scope.launch {
                                runCatching { coil.Coil.imageLoader(context).diskCache?.clear() }
                            }
                            cacheCleared = true
                        }
                    },
                    {
                        InfoSetting(
                            title = "Version",
                            sub = "Fluid Lens 0.6.9 - reads your device gallery, debug build",
                            value = "0.6.9"
                        )
                    }
                ))
            }

            Spacer(Modifier.height(16.dp))
            Text(
                // Real version from the build, so the footer never goes stale again.
                text = "Fluid Lens " + BuildConfig.VERSION_NAME + " - reads your device gallery, " +
                    (if (BuildConfig.DEBUG) "debug build" else "release build"),
                color = colors.inkSoft,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
        }

        // Header: "Settings" capsule on the left, round Esc button on the RIGHT.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 10.dp, end = 10.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                radius = 20.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                // fillMaxSize so CenterStart actually centres the title vertically in the capsule.
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                    Text(
                        text = "Settings",
                        color = colors.ink,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            EscButton(
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                onClick = onBack
            )
        }
    }
}

/** Small uppercase group heading above each settings card. */
@Composable
private fun GroupLabel(text: String) {
    val colors = LocalFluidColors.current
    Text(
        text = text,
        color = colors.inkSoft,
        fontSize = 9.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 6.dp, top = 16.dp, bottom = 0.dp)
    )
}

/** One rounded glass card holding a list of setting rows. */
@Composable
private fun SettingsCard(
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    average: Color,
    content: @Composable () -> Unit
) {
    LiquidSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        radius = 28.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = average,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Column(Modifier.fillMaxWidth()) { content() }
    }
}

/** Rows separated by a faint hairline; the last row has no divider. */
@Composable
private fun CardItems(rows: List<@Composable () -> Unit>) {
    val colors = LocalFluidColors.current
    Column(Modifier.fillMaxWidth()) {
        rows.forEachIndexed { i, row ->
            row()
            if (i < rows.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.ink.copy(alpha = 0.075f))
                )
            }
        }
    }
}

/** Switch row: title + small subtitle on the left, animated ink toggle on the right. */
@Composable
private fun ToggleSetting(title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalFluidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, color = colors.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            if (sub != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = sub, color = colors.inkSoft, fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.width(10.dp))
        GlassToggle(checked, onChange)
    }
}

/** Custom two-state pill switch (no Material control): knob slides on a spring, track turns ink. */
@Composable
private fun GlassToggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalFluidColors.current
    val t by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = FluidMotion.standard(),
        label = "toggleAmount"
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 26.dp)
            .squircle(13.dp, 2f)
            .background(lerp(colors.ink.copy(alpha = 0.16f), colors.ink, t))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = { onChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .padding(3.dp)
                .size(20.dp)
                .graphicsLayer { translationX = 18.dp.toPx() * t }
                .squircle(10.dp, 2f)
                .background(Color.White)
        )
    }
}

/** Segmented row: title + subtitle above a glass track of equal-width options. */
@Composable
private fun SegmentSetting(
    title: String,
    sub: String?,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    val colors = LocalFluidColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp)
    ) {
        Text(text = title, color = colors.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        if (sub != null) {
            Spacer(Modifier.height(2.dp))
            Text(text = sub, color = colors.inkSoft, fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(9.dp))
        GlassSegment(options, selected, onSelect)
    }
}

@Composable
private fun GlassSegment(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val colors = LocalFluidColors.current
    // 48dp touch row around the 30dp visual track: the pills stay as light as before, but the
    // whole row height is tappable and each cell is a proper TalkBack "Tab" (selected state).
    val interactions = options.indices.map { remember { MutableInteractionSource() } }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.Center
    ) {
        // Visual track: drawn only, never receives touches; its text is hidden from TalkBack
        // because the overlay cells below announce the same labels.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .squircle(18.dp, 2f)
                .background(colors.ink.copy(alpha = 0.08f))
                .padding(3.dp)
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { i, label ->
                val on = i == selected
                val interaction = interactions[i]
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed) 0.93f else 1f,
                    animationSpec = FluidMotion.press(),
                    label = "segmentPress"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .squircle(15.dp, 2f)
                        .background(if (on) Color(0xF2FFFFFF) else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (on) colors.ink else colors.inkSoft,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        // Invisible 48dp-tall click cells: each one drives the pressed state of the pill above
        // through the shared interaction source, and exposes Tab semantics.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { i, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = i == selected,
                            interactionSource = interactions[i],
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(i) }
                        )
                        .semantics { contentDescription = label }
                )
            }
        }
    }
}

/** Row with a small pill button (Rescan, Open, Clear). The pill flashes "Done" briefly. */
@Composable
private fun ActionSetting(title: String, sub: String?, button: String, filled: Boolean, onClick: () -> Unit) {
    val colors = LocalFluidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, color = colors.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            if (sub != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = sub, color = colors.inkSoft, fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.width(10.dp))
        ActionPill(label = button, filled = filled, onClick = onClick)
    }
}

@Composable
private fun ActionPill(label: String, filled: Boolean, onClick: () -> Unit) {
    val colors = LocalFluidColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = FluidMotion.press(),
        label = "actionPillPress"
    )
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(done) {
        if (done) {
            delay(1200)
            done = false
        }
    }
    Box(
        modifier = Modifier
            .height(32.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .squircle(16.dp, 2f)
            .background(if (filled && !done) colors.ink else colors.ink.copy(alpha = 0.08f))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    done = true
                    onClick()
                }
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (done) "Done \u2713" else label,
            color = when {
                done -> colors.inkSoft
                filled -> colors.onInk
                else -> colors.ink
            },
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Permission row: title + subtitle, status dot, status word and an optional pill action. */
@Composable
private fun StatusSetting(
    title: String,
    sub: String?,
    ok: Boolean,
    value: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    val colors = LocalFluidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, color = colors.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            if (sub != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = sub, color = colors.inkSoft, fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(8.dp)
                .squircle(4.dp, 2f)
                .background(if (ok) colors.success else colors.ink.copy(alpha = 0.32f))
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = value,
            color = colors.inkSoft,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        if (actionLabel != null) {
            Spacer(Modifier.width(8.dp))
            ActionPill(label = actionLabel, filled = false, onClick = onAction)
        }
    }
}

/** Read-only row: title + subtitle and a value on the right. */
@Composable
private fun InfoSetting(title: String, sub: String?, value: String) {
    val colors = LocalFluidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, color = colors.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            if (sub != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = sub, color = colors.inkSoft, fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = value,
            color = colors.inkSoft,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}
