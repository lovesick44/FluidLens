@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.FolderOption
import com.lovesick44.fluidlens.data.GalleryOps
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.GlassIconButton
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.drawCheckGlyph
import com.lovesick44.fluidlens.ui.glass.drawCloseGlyph
import com.lovesick44.fluidlens.ui.glass.drawSearchGlyph
import kotlinx.coroutines.launch

/** Which real disk operation the destination picker will run. */
enum class TransferMode { MOVE, COPY }

/**
 * Replaces [com.lovesick44.fluidlens.ui.glass.ScreenTopBar] while items are selected: one glass
 * pill with a cross glyph and the selection count; tapping it clears the selection.
 */
@Composable
fun SelectionTopBar(
    count: Int,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    modifier: Modifier = Modifier,
    onCancel: () -> Unit
) {
    val colors = LocalFluidColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidSurface(
            modifier = Modifier.height(46.dp),
            radius = 23.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = contentAverage,
            onClick = onCancel,
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(15.dp)) {
                    drawCloseGlyph(colors.ink, 2.dp.toPx())
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    text = count.toString() + " selected",
                    color = colors.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** A horizontally scrolling strip of glass action pills (All, Move, Copy, Merge...) under the top bar. */
@Composable
fun SelectionActionStrip(
    actions: List<Pair<String, () -> Unit>>,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        actions.forEach { action ->
            val label = action.first
            val run = action.second
            LiquidSurface(
                modifier = Modifier.height(42.dp),
                radius = 21.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                castShadow = false,
                onClick = run,
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        color = colors.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/** Small glass drop with a check stroke, shown on selected tiles / cards. */
@Composable
fun GlassCheckBead(
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    LiquidSurface(
        modifier = modifier.size(30.dp),
        radius = 15.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        castShadow = false
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(15.dp)) {
                drawCheckGlyph(colors.ink, 2.2.dp.toPx())
            }
        }
    }
}

/** Full-screen dim behind a bottom sheet. */
@Composable
private fun SheetScrim(onDismiss: () -> Unit) {
    val colors = LocalFluidColors.current
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    )
}

/**
 * Destination folder picker for real copy / move: dim scrim, then a glass sheet with a folder
 * search capsule, an inline "new folder under Pictures" field, the all-files-access note when
 * that permission is still off, and the list of destination folders.
 */
@Composable
fun DestinationSheet(
    mode: TransferMode,
    count: Int,
    folders: List<FolderOption>,
    excludedPaths: Set<String>,
    allFilesGranted: Boolean,
    onRequestAllFiles: () -> Unit,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    val options = remember(folders, excludedPaths) { folders.filter { it.path !in excludedPaths } }
    val filtered = remember(options, query) {
        val t = query.trim().lowercase()
        if (t.isEmpty()) options else options.filter {
            it.name.lowercase().contains(t) || it.path.lowercase().contains(t)
        }
    }
    val verb = if (mode == TransferMode.MOVE) "Move" else "Copy"
    val itemWord = if (count == 1) "item" else "items"

    Box(Modifier.fillMaxSize()) {
        SheetScrim(onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                // Sit clear of the floating dock (72dp tall + 14dp gap above the navigation bar).
                .padding(bottom = 92.dp)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = 34.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = verb + " " + count + " " + itemWord + " to...",
                            color = colors.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        GlassIconButton(
                            onClick = onDismiss,
                            size = 36.dp,
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            glyph = { tint, sw -> drawCloseGlyph(tint, sw) }
                        )
                    }

                    if (!allFilesGranted) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Copy, move and merge write real files on disk. Turn on All files access so FluidLens can write into your folders.",
                            color = colors.inkSoft,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        LiquidSurface(
                            modifier = Modifier.height(40.dp),
                            radius = 20.dp,
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            castShadow = false,
                            onClick = onRequestAllFiles,
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Allow all files access",
                                    color = colors.ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    // Search capsule over the folder list.
                    LiquidSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        radius = 23.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = contentAverage,
                        castShadow = false,
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            Canvas(Modifier.size(16.dp)) {
                                drawSearchGlyph(colors.ink.copy(alpha = 0.65f), 1.8.dp.toPx())
                            }
                            Spacer(Modifier.width(9.dp))
                            Box(Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search folders",
                                        color = colors.inkSoft,
                                        fontSize = 14.sp,
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = colors.ink,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(colors.ink),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    // New folder under Pictures, inline.
                    if (!creating) {
                        LiquidSurface(
                            modifier = Modifier.height(42.dp),
                            radius = 21.dp,
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            castShadow = false,
                            onClick = { creating = true },
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "+ New folder under Pictures",
                                    color = colors.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            LiquidSurface(
                                modifier = Modifier.weight(1f).height(46.dp),
                                radius = 23.dp,
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = contentAverage,
                                castShadow = false,
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                    if (newName.isEmpty()) {
                                        Text(
                                            text = "Folder name",
                                            color = colors.inkSoft,
                                            fontSize = 14.sp,
                                            maxLines = 1
                                        )
                                    }
                                    BasicTextField(
                                        value = newName,
                                        onValueChange = { newName = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = colors.ink,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        cursorBrush = SolidColor(colors.ink),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            LiquidSurface(
                                modifier = Modifier.height(46.dp),
                                radius = 23.dp,
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = contentAverage,
                                castShadow = false,
                                onClick = {
                                    if (newName.isNotBlank() && !busy) {
                                        busy = true
                                        val wanted = newName
                                        scope.launch {
                                            val path = GalleryOps.createFolderUnderPictures(wanted)
                                            busy = false
                                            if (path == null) {
                                                Toast.makeText(context, "Could not create folder", Toast.LENGTH_SHORT).show()
                                            } else {
                                                newName = ""
                                                creating = false
                                                onPick(path)
                                            }
                                        }
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Create",
                                        color = colors.ink,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            GlassIconButton(
                                onClick = { creating = false; newName = "" },
                                size = 38.dp,
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = contentAverage,
                                glyph = { tint, sw -> drawCloseGlyph(tint, sw) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 286.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            item(key = "none") {
                                Text(
                                    text = if (options.isEmpty()) "No folders yet. Create one under Pictures." else "No folders match \"" + query + "\"",
                                    color = colors.inkSoft,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                )
                            }
                        }
                        items(filtered, key = { it.path }) { folder ->
                            LiquidSurface(
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                radius = 26.dp,
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = contentAverage,
                                castShadow = false,
                                onClick = { onPick(folder.path) },
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = folder.name,
                                            color = colors.ink,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = folder.path,
                                            color = colors.inkSoft,
                                            fontSize = 10.sp,
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = folder.count.toString(),
                                        color = colors.inkSoft,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Small glass prompt sheet with one text field (used for the merge folder name). */
@Composable
fun TextPromptSheet(
    title: String,
    body: String,
    initial: String,
    confirmLabel: String,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFluidColors.current
    var text by remember { mutableStateOf(initial) }

    BackHandler(onBack = onDismiss)

    Box(Modifier.fillMaxSize()) {
        SheetScrim(onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                // Sit clear of the floating dock (72dp tall + 14dp gap above the navigation bar).
                .padding(bottom = 92.dp)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = 34.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            color = colors.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        GlassIconButton(
                            onClick = onDismiss,
                            size = 36.dp,
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            glyph = { tint, sw -> drawCloseGlyph(tint, sw) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(text = body, color = colors.inkSoft, fontSize = 12.sp, lineHeight = 17.sp)
                    Spacer(Modifier.height(14.dp))
                    LiquidSurface(
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        radius = 25.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = contentAverage,
                        castShadow = false,
                        contentPadding = PaddingValues(horizontal = 18.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                            BasicTextField(
                                value = text,
                                onValueChange = { text = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = colors.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = SolidColor(colors.ink),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidSurface(
                            modifier = Modifier.weight(1f).height(48.dp),
                            radius = 24.dp,
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            castShadow = false,
                            onClick = onDismiss,
                            contentPadding = PaddingValues(horizontal = 18.dp)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Cancel",
                                    color = colors.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        LiquidSurface(
                            modifier = Modifier.weight(1f).height(48.dp),
                            radius = 24.dp,
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            castShadow = false,
                            onClick = { onConfirm(text) },
                            contentPadding = PaddingValues(horizontal = 18.dp)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = confirmLabel,
                                    color = colors.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
