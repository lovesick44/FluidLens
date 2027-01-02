@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.kit

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.drawPicsGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop

/** Opens this app's system settings page so the user can re-enable photo / video access. */
fun openAppSettings(context: Context) {
    runCatching {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

/**
 * A glass note card shown in place of a list when there is nothing to show (empty gallery, no
 * videos, no search hits). Optionally carries a single pill action.
 */
@Composable
fun EmptyNote(
    title: String,
    body: String,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = LocalFluidColors.current
    LiquidSurface(
        modifier = modifier.fillMaxWidth(),
        radius = 36.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        contentPadding = PaddingValues(22.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = title,
                color = colors.ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                color = colors.inkSoft,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                LiquidSurface(
                    modifier = Modifier.height(46.dp),
                    radius = 23.dp,
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = contentAverage,
                    castShadow = false,
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = actionLabel,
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
}

/**
 * Full-screen permission gate: FluidLens has no bundled demo photos, so without gallery access it
 * shows this glass card with a single clear way forward instead of faking content.
 */
@Composable
fun GalleryGate(
    denied: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    spec: GlassSpec,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    val backdropBrush = remember(colors.dark) {
        sceneBrush(listOf(Color(0xFFF1E4D6), Color(0xFFD9C3B4), Color(0xFF9FB7C9), Color(0xFF3E5B77)), colors.dark)
    }
    val backdrop = remember(backdropBrush) { sceneBackdrop(backdropBrush) }
    val avg = colors.rimBase

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep))),
        contentAlignment = Alignment.Center
    ) {
        LiquidSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            radius = 40.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = avg,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(Modifier.size(64.dp)) {
                    drawPicsGlyph(colors.ink, 2.2.dp.toPx())
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Your photos, behind glass",
                    color = colors.ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (denied) {
                        "Photo access is off, so FluidLens has nothing to refract yet. Turn it on in Settings, or pick just the photos you want to show."
                    } else {
                        "FluidLens reads your device gallery and bends your real photos behind liquid glass. Nothing leaves your phone. Allow access to see them here."
                    },
                    color = colors.inkSoft,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                if (denied) {
                    LiquidSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        radius = 26.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        castShadow = false,
                        onClick = onOpenSettings,
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Open settings",
                                color = colors.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LiquidSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        radius = 24.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        castShadow = false,
                        onClick = onAllow,
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Ask again",
                                color = colors.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    LiquidSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        radius = 26.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        castShadow = false,
                        onClick = onAllow,
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Allow photo access",
                                color = colors.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "You can also pick just a few with \u201CSelect photos and videos\u201D.",
                    color = colors.inkSoft,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Glass prompt asking for All files access (manage media). Android only grants this on a system
 * settings screen, so Allow opens that screen and the app re-checks the grant on resume.
 */
@Composable
fun AllFilesPrompt(
    onAllow: () -> Unit,
    onDismiss: () -> Unit,
    spec: GlassSpec
) {
    val colors = LocalFluidColors.current
    val backdropBrush = remember(colors.dark) {
        sceneBrush(listOf(Color(0xFFF1E4D6), Color(0xFFD9C3B4), Color(0xFF9FB7C9), Color(0xFF3E5B77)), colors.dark)
    }
    val backdrop = remember(backdropBrush) { sceneBackdrop(backdropBrush) }
    val avg = colors.rimBase
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        LiquidSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            radius = 32.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = avg,
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = "Manage media files",
                    color = colors.ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "To move, copy, trash and restore photos and videos, FluidLens needs All files access. Android will ask you to allow it on the next screen.",
                    color = colors.inkSoft,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        radius = 22.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        castShadow = false,
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Not now",
                                color = colors.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                    LiquidSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        radius = 22.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        castShadow = false,
                        onClick = onAllow,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Allow",
                                color = colors.ink,
                                fontSize = 13.sp,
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
