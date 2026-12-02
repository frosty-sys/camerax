package com.example.ui.camera

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PanoramaHorizontal
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.camera.AddMeCompositeState
import com.example.camera.AstrophotographyState
import com.example.camera.CameraMode
import com.example.camera.CameraSettingsState
import com.example.camera.GridType
import com.example.camera.OpticalLensType
import com.example.camera.PanoramaSweepState
import com.example.camera.PhotoSphereState
import com.example.camera.ProManualState
import com.example.ui.theme.PixelAccentLavender
import com.example.ui.theme.PixelAmberWarning
import com.example.ui.theme.PixelOnAccentDark
import com.example.ui.theme.PixelProGold
import com.example.ui.theme.PixelSuperSteadyGreen
import com.example.ui.theme.PixelSurfaceContainer
import com.example.ui.theme.PixelSurfaceDark
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Renders:
 * 1. Material 3 Optical Lens Switcher (`Ultra-wide`, `Wide`, `Telephoto`) in the main viewfinder overlay (disabled by default, user-enableable in settings)
 * 2. Interactive Panorama Sweep & Horizon Alignment Guide when `selectedMode == CameraMode.PANORAMA`
 * 3. Proper Photo Sphere 360° Grid & Sphere Guide when `selectedMode == CameraMode.PHOTO_SPHERE`
 * 4. Composition Grids (3x3, 4x4, Golden Ratio), Dual-axis Horizon Leveler, Focus Peaking & Zebra Exposure warnings
 * 5. Tap-to-Focus reticle, Super Res Zoom Picture-in-Picture (PiP), Video Teleprompter card, and Live RGB/Luminance Histogram.
 */
@Composable
fun ViewfinderOverlays(
    selectedMode: CameraMode,
    activeOpticalLens: OpticalLensType,
    settings: CameraSettingsState,
    proManual: ProManualState,
    zoomRatio: Float,
    horizonRollDegrees: Float,
    focusTapPoint: Offset?,
    isFocusLocked: Boolean,
    liveHistogramBins: List<Float>,
    astroState: AstrophotographyState,
    panoramaState: PanoramaSweepState,
    addMeState: AddMeCompositeState,
    previewFallbackBitmap: Bitmap,
    onSelectOpticalLens: (OpticalLensType) -> Unit,
    onCapturePanoramaSlice: () -> Unit,
    onFinishPanoramaSweep: () -> Unit,
    onCancelPanoramaSweep: () -> Unit,
    onTogglePanoramaDirection: () -> Unit,
    onResetZoomTo1x: () -> Unit,
    onToggleTeleprompter: () -> Unit,
    modifier: Modifier = Modifier,
    photoSphereState: PhotoSphereState = PhotoSphereState(),
    onCapturePhotoSphereTile: () -> Unit = {},
    onFinishPhotoSphere: () -> Unit = {},
    onCancelPhotoSphere: () -> Unit = {},
    onCancelAddMe: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val tonalPrimary = cs.primary
    val tonalSecondary = cs.secondary
    val tonalSurfaceOverlay = cs.surfaceContainer.copy(alpha = 0.84f)

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Add Me First-Frame AR Ghost Overlay when on Step 1
        if (addMeState.step == 1 && addMeState.firstFrameBitmap != null) {
            Image(
                bitmap = addMeState.firstFrameBitmap.asImageBitmap(),
                contentDescription = "Add Me first subject alignment guide",
                contentScale = ContentScale.Crop,
                alpha = 0.48f,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                    .background(tonalSurfaceOverlay, RoundedCornerShape(20.dp))
                    .border(1.dp, tonalPrimary, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Step 2: Align second person on right & shoot",
                    color = cs.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    color = cs.surfaceContainerHighest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clickable { onCancelAddMe() }
                        .testTag("add_me_cancel_button")
                ) {
                    Text(
                        text = "Cancel",
                        color = cs.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 2. Canvas for Grids, Horizon Leveler, Focus Peaking, Zebra Stripes, Photo Sphere 360° Dots, and Macro Focus
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val gridColor = Color.White.copy(alpha = 0.32f)
            val strokePx = 1.dp.toPx()

            // Grid Lines
            when (settings.gridType) {
                GridType.THREE_BY_THREE -> {
                    for (i in 1..2) {
                        val x = w * (i / 3f)
                        val y = h * (i / 3f)
                        drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokePx)
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokePx)
                    }
                }
                GridType.FOUR_BY_FOUR -> {
                    for (i in 1..3) {
                        val x = w * (i / 4f)
                        val y = h * (i / 4f)
                        drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokePx)
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokePx)
                    }
                }
                GridType.GOLDEN_RATIO -> {
                    val phi1 = 0.382f
                    val phi2 = 0.618f
                    for (ratio in listOf(phi1, phi2)) {
                        drawLine(gridColor, Offset(w * ratio, 0f), Offset(w * ratio, h), strokePx)
                        drawLine(gridColor, Offset(0f, h * ratio), Offset(w, h * ratio), strokePx)
                    }
                }
                GridType.NONE -> Unit
            }

            // Zebra Stripes Overexposure warning overlay
            if (settings.zebraStripesOverlay || proManual.evCompensation >= 1.8f) {
                val stripeColor = tonalSecondary.copy(alpha = 0.28f)
                val step = 28.dp.toPx()
                var pos = 0f
                while (pos < w * 0.45f) {
                    drawLine(
                        color = stripeColor,
                        start = Offset(w * 0.25f + pos, h * 0.15f),
                        end = Offset(w * 0.20f + pos, h * 0.28f),
                        strokeWidth = 2.dp.toPx()
                    )
                    pos += step
                }
            }

            // Manual Focus Peaking or Macro Focus edge highlight indicator
            if ((proManual.isFocusManual && proManual.focusPeakingEnabled) ||
                settings.focusPeakingOverlay ||
                selectedMode == CameraMode.MACRO_FOCUS
            ) {
                val peakColor = tonalPrimary.copy(alpha = 0.85f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                val focusRadius = (w * (0.18f + (proManual.focusDistanceDiopters / 15f) * 0.14f)).coerceIn(60f, w * 0.38f)
                drawCircle(
                    color = peakColor,
                    radius = focusRadius,
                    center = Offset(w * 0.5f, h * 0.46f),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = dashEffect)
                )
            }

            // Subtle Cinematic shallow-DOF focus frame indicator
            if (selectedMode == CameraMode.CINEMATIC_BLUR) {
                val frameColor = tonalPrimary.copy(alpha = 0.32f)
                val insetX = w * 0.12f
                val insetY = h * 0.16f
                drawRoundRect(
                    color = frameColor,
                    topLeft = Offset(insetX, insetY),
                    size = Size(w - insetX * 2f, h - insetY * 2f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f))
                )
            }

            // Photo Sphere 360° interactive alignment target dots & sphere grid
            if (selectedMode == CameraMode.PHOTO_SPHERE) {
                val center = Offset(w * 0.5f, h * 0.48f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.65f),
                    radius = 42.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f))
                )
                val targetOffsets = listOf(
                    Offset(0f, 0f),
                    Offset(-108.dp.toPx(), 0f),
                    Offset(108.dp.toPx(), 0f),
                    Offset(0f, -108.dp.toPx()),
                    Offset(0f, 108.dp.toPx()),
                    Offset(-76.dp.toPx(), -76.dp.toPx()),
                    Offset(76.dp.toPx(), -76.dp.toPx()),
                    Offset(-76.dp.toPx(), 76.dp.toPx()),
                    Offset(76.dp.toPx(), 76.dp.toPx())
                )
                targetOffsets.forEachIndexed { idx, delta ->
                    val pt = center + delta
                    val isCaptured = idx in photoSphereState.capturedTiles
                    val isNext = !isCaptured && idx == photoSphereState.nextTargetIndex
                    when {
                        isCaptured -> {
                            drawCircle(
                                color = tonalPrimary,
                                radius = 10.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 4.dp.toPx(),
                                center = pt
                            )
                        }
                        isNext -> {
                            drawCircle(
                                color = tonalPrimary.copy(alpha = 0.35f),
                                radius = 16.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = tonalPrimary,
                                radius = 12.dp.toPx(),
                                center = pt,
                                style = Stroke(width = 2.dp.toPx())
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 6.dp.toPx(),
                                center = pt
                            )
                        }
                        else -> {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.55f),
                                radius = 7.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
            }

            // Horizon Leveler (Pixel dual-line indicator in center of viewfinder)
            if (settings.showHorizonLeveler && abs(horizonRollDegrees) < 25f && selectedMode != CameraMode.PANORAMA && selectedMode != CameraMode.PHOTO_SPHERE) {
                val isLevel = abs(horizonRollDegrees) <= 1.2f
                val levelColor = if (isLevel) tonalPrimary else Color.White.copy(alpha = 0.65f)
                val center = Offset(w * 0.5f, h * 0.48f)
                val outerHalfLen = 58.dp.toPx()
                val innerGap = 24.dp.toPx()

                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(center.x - outerHalfLen, center.y),
                    end = Offset(center.x - innerGap, center.y),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(center.x + innerGap, center.y),
                    end = Offset(center.x + outerHalfLen, center.y),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                rotate(degrees = -horizonRollDegrees, pivot = center) {
                    drawLine(
                        color = levelColor,
                        start = Offset(center.x - innerGap * 0.9f, center.y),
                        end = Offset(center.x + innerGap * 0.9f, center.y),
                        strokeWidth = if (isLevel) 2.5.dp.toPx() else 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 3. Interactive Panorama Sweep & Horizon Alignment Guide when in PANORAMA mode
        AnimatedVisibility(
            visible = selectedMode == CameraMode.PANORAMA,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 14.dp)
        ) {
            PanoramaViewfinderGuideOverlay(
                panoramaState = panoramaState,
                horizonRollDegrees = horizonRollDegrees,
                previewFallbackBitmap = previewFallbackBitmap,
                onCaptureSlice = onCapturePanoramaSlice,
                onFinishStitch = onFinishPanoramaSweep,
                onCancelSweep = onCancelPanoramaSweep,
                onToggleDirection = onTogglePanoramaDirection
            )
        }

        // 4. Interactive Photo Sphere 360° Guide & Stitch Controls when in PHOTO_SPHERE mode
        AnimatedVisibility(
            visible = selectedMode == CameraMode.PHOTO_SPHERE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp, start = 14.dp, end = 14.dp)
        ) {
            val capturedCount = photoSphereState.capturedTiles.size
            Surface(
                color = cs.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, tonalPrimary, RoundedCornerShape(20.dp))
                    .testTag("photo_sphere_guide_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = "Photo Sphere 360",
                            tint = tonalPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Photo Sphere 360° ($capturedCount/${photoSphereState.totalTargets})",
                                color = cs.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = photoSphereState.statusHint,
                                color = cs.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                    }

                    if (capturedCount > 0) {
                        LinearProgressIndicator(
                            progress = { (capturedCount.toFloat() / photoSphereState.totalTargets).coerceIn(0.05f, 1f) },
                            color = tonalPrimary,
                            trackColor = cs.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onCapturePhotoSphereTile,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.surfaceContainer,
                                    contentColor = cs.onSurface
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("photo_sphere_capture_point_button")
                            ) {
                                Text("Add Point", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onFinishPhotoSphere,
                                enabled = capturedCount >= 2,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tonalPrimary,
                                    contentColor = cs.onPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("photo_sphere_stitch_button")
                            ) {
                                Text("Stitch 360°", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            IconButton(
                                onClick = onCancelPhotoSphere,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(cs.surfaceContainer)
                                    .testTag("photo_sphere_cancel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel Photo Sphere",
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Tap-to-Focus Ring & AE/AF Lock Indicator
        if (focusTapPoint != null) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (focusTapPoint.x - 36.dp.toPx()).roundToInt(),
                            (focusTapPoint.y - 36.dp.toPx()).roundToInt()
                        )
                    }
                    .size(72.dp)
                    .border(
                        width = 2.dp,
                        color = if (isFocusLocked) tonalPrimary else Color.White,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isFocusLocked) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "AF/AE Locked",
                        tint = tonalPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.WbSunny,
                        contentDescription = "Exposure point",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 6. Super Res Zoom Picture-in-Picture (PiP) Window: shows real unzoomed image with a square on zoomed part at top-right
        AnimatedVisibility(
            visible = zoomRatio > 1.15f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 108.dp, height = 142.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.dp, tonalPrimary, RoundedCornerShape(14.dp))
                    .background(Color.Black)
                    .clickable { onResetZoomTo1x() }
                    .testTag("super_res_zoom_pip")
            ) {
                Image(
                    bitmap = previewFallbackBitmap.asImageBitmap(),
                    contentDescription = "Unzoomed real camera image with zoom region square",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val squareSide = (minOf(size.width, size.height) / zoomRatio.coerceAtLeast(1.1f))
                        .coerceIn(14.dp.toPx(), minOf(size.width, size.height) * 0.85f)
                    drawRect(
                        color = tonalPrimary,
                        topLeft = Offset((size.width - squareSide) / 2f, (size.height - squareSide) / 2f),
                        size = Size(squareSide, squareSide),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color(0x99000000))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1fx", zoomRatio),
                        color = tonalPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = "Reset zoom",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        // 7. Video Teleprompter Card Overlay
        AnimatedVisibility(
            visible = settings.teleprompterEnabled,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 14.dp, end = 14.dp)
        ) {
            Surface(
                color = cs.surfaceContainer.copy(alpha = 0.88f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("teleprompter_overlay_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = settings.teleprompterScript,
                        color = cs.onSurface,
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .height(92.dp)
                            .verticalScroll(rememberScrollState())
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Subtitles,
                            contentDescription = "Teleprompter active",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Script assist",
                                tint = tonalPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = onToggleTeleprompter,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Teleprompter",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Live DSLR RGB/Luminance Histogram + Active Manual Parameter Badge (top-left of viewfinder)
        if (settings.showHistogram || proManual.hasAnyManualOverride) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 10.dp, start = 12.dp)
                    .background(cs.surface.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                    .border(0.8.dp, cs.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (settings.showHistogram) {
                    Canvas(modifier = Modifier.size(width = 64.dp, height = 26.dp)) {
                        val path = Path()
                        val w = size.width
                        val h = size.height
                        path.moveTo(0f, h)
                        val count = liveHistogramBins.size.coerceAtLeast(1)
                        liveHistogramBins.forEachIndexed { idx, value ->
                            val x = (idx.toFloat() / (count - 1).coerceAtLeast(1)) * w
                            val y = h - (value.coerceIn(0.05f, 1f) * h)
                            path.lineTo(x, y)
                        }
                        path.lineTo(w, h)
                        path.close()
                        drawPath(path, Color.White.copy(alpha = 0.35f))
                        drawPath(path, tonalPrimary, style = Stroke(width = 1.2.dp.toPx()))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Column {
                    Text(
                        text = "${proManual.formatIso()} • ${proManual.formatShutterSpeed()}",
                        color = if (proManual.hasAnyManualOverride) tonalPrimary else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${proManual.formatWb()} • ${proManual.formatFocus()} • ${proManual.formatEv()}",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 9.sp
                    )
                }
            }
        }

        // 9. Multi-Frame Photo Stacking & Astrophotography Exposure Progress Overlay (up to 200 photos)
        AnimatedVisibility(
            visible = astroState.isCapturing,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val progress = (astroState.currentFrame.toFloat() / astroState.totalFrames.coerceAtLeast(1))
                .coerceIn(0.02f, 1f)
            Surface(
                color = cs.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .padding(24.dp)
                    .border(1.dp, tonalPrimary.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                    .testTag("photo_stack_progress_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = astroState.title.uppercase(Locale.US),
                        color = tonalPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${astroState.currentFrame} / ${astroState.totalFrames}",
                        color = cs.onSurface,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = tonalPrimary,
                        trackColor = cs.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "00:${String.format(Locale.US, "%02d", astroState.remainingSeconds)} left • ${astroState.statusMessage}",
                        color = cs.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Keep steady • Tap shutter anytime to merge & save now",
                        color = cs.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // 10. Material 3 Optical Camera Lens Switcher (disabled by default, user-enableable in settings)
        if (settings.enableLensSwitcherPill) {
            Material3OpticalLensSwitcherOverlay(
                activeOpticalLens = activeOpticalLens,
                onSelectOpticalLens = onSelectOpticalLens,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 58.dp)
            )
        }
    }
}

/**
 * Intuitive Material 3 UI Component to switch between available camera lenses
 * (`Ultra-wide`, `Wide`, `Telephoto`) located directly inside the main viewfinder overlay.
 */
@Composable
fun Material3OpticalLensSwitcherOverlay(
    activeOpticalLens: OpticalLensType,
    onSelectOpticalLens: (OpticalLensType) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val primaryLenses = listOf(
        OpticalLensType.ULTRA_WIDE,
        OpticalLensType.WIDE,
        OpticalLensType.TELEPHOTO_5X
    )

    Surface(
        color = cs.surfaceContainer.copy(alpha = 0.85f),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 8.dp,
        modifier = modifier
            .border(
                width = 1.dp,
                color = cs.primary.copy(alpha = 0.38f),
                shape = RoundedCornerShape(24.dp)
            )
            .testTag("viewfinder_m3_lens_switcher")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            primaryLenses.forEach { lens ->
                val isSelected = activeOpticalLens == lens ||
                    (lens == OpticalLensType.WIDE && activeOpticalLens == OpticalLensType.TELEPHOTO_2X)

                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) cs.primary else Color.Transparent,
                    animationSpec = tween(180),
                    label = "lensPillBg_${lens.name}"
                )
                val corner by animateDpAsState(
                    targetValue = if (isSelected) 18.dp else 14.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "lensPillCorner_${lens.name}"
                )

                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(corner),
                    modifier = Modifier
                        .clickable { onSelectOpticalLens(lens) }
                        .testTag("lens_switcher_chip_${lens.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Camera,
                                contentDescription = null,
                                tint = cs.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = lens.shortName,
                            color = if (isSelected) cs.onPrimary else Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            softWrap = false,
                            maxLines = 1
                        )
                        if (isSelected) {
                            Text(
                                text = when (lens) {
                                    OpticalLensType.ULTRA_WIDE -> "0.5x"
                                    OpticalLensType.WIDE -> "1x"
                                    OpticalLensType.TELEPHOTO_2X -> "2x"
                                    OpticalLensType.TELEPHOTO_5X -> "5x"
                                },
                                color = cs.onPrimary.copy(alpha = 0.8f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Panorama Sweep Guide inside the Viewfinder when `CameraMode.PANORAMA` is active.
 */
@Composable
private fun PanoramaViewfinderGuideOverlay(
    panoramaState: PanoramaSweepState,
    horizonRollDegrees: Float,
    previewFallbackBitmap: Bitmap,
    onCaptureSlice: () -> Unit,
    onFinishStitch: () -> Unit,
    onCancelSweep: () -> Unit,
    onToggleDirection: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isLevel = abs(horizonRollDegrees) <= 2.2f

    Surface(
        color = cs.surface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.5.dp,
                color = if (panoramaState.isSweeping) cs.primary else cs.primary.copy(alpha = 0.55f),
                shape = RoundedCornerShape(24.dp)
            )
            .testTag("panorama_guide_overlay")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PanoramaHorizontal,
                        contentDescription = "Panorama Mode",
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (panoramaState.isSweeping) {
                            "Panorama Sweep (${panoramaState.capturedSlices.size}/${panoramaState.targetSlices})"
                        } else {
                            "Panorama Horizon Track"
                        },
                        color = cs.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Surface(
                    color = cs.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clickable { onToggleDirection() }
                        .testTag("panorama_direction_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Flip pan direction",
                            tint = cs.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (panoramaState.directionRight) "L → R" else "R → L",
                            color = cs.onSurface,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Panoramic Filmstrip Track with Live Slice Thumbnails & Horizon Alignment Line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.surfaceContainerLowest)
                    .border(
                        1.dp,
                        if (isLevel) cs.primary.copy(alpha = 0.85f) else cs.outlineVariant.copy(alpha = 0.45f),
                        RoundedCornerShape(14.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = if (panoramaState.directionRight) Arrangement.Start else Arrangement.End
                ) {
                    val slices = if (panoramaState.capturedSlices.isNotEmpty()) {
                        panoramaState.capturedSlices
                    } else {
                        listOf(previewFallbackBitmap)
                    }
                    slices.forEachIndexed { idx, sliceBmp ->
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(68.dp)
                                .border(0.5.dp, Color.White.copy(alpha = 0.3f))
                        ) {
                            Image(
                                bitmap = sliceBmp.asImageBitmap(),
                                contentDescription = "Panorama slice ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                alpha = if (panoramaState.isSweeping) 0.92f else 0.45f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val midY = size.height / 2f
                    val pitchOffsetPx = (horizonRollDegrees.coerceIn(-12f, 12f) / 12f) * (size.height * 0.32f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.45f),
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                    drawLine(
                        color = if (isLevel) cs.primary else cs.secondary,
                        start = Offset(12.dp.toPx(), midY + pitchOffsetPx),
                        end = Offset(size.width - 12.dp.toPx(), midY + pitchOffsetPx),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(if (panoramaState.directionRight) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (panoramaState.isSweeping) {
                LinearProgressIndicator(
                    progress = { panoramaState.progressFraction.coerceIn(0.1f, 1f) },
                    color = cs.primary,
                    trackColor = cs.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onCaptureSlice,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.surfaceContainer,
                            contentColor = cs.onSurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .testTag("panorama_add_slice_button")
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Slice", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onFinishStitch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .testTag("panorama_finish_stitch_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stitch & Save", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    IconButton(
                        onClick = onCancelSweep,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel Panorama",
                            tint = cs.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = panoramaState.statusHint,
                    color = cs.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
