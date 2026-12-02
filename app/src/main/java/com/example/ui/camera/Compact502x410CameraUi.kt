package com.example.ui.camera

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.camera2.CameraMetadata
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Exposure
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PanoramaHorizontal
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShutterSpeed
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.camera.AddMeCompositeState
import com.example.camera.AspectRatioOption
import com.example.camera.AstrophotographyState
import com.example.camera.CameraFilmStyle
import com.example.camera.CameraMode
import com.example.camera.CameraSettingsState
import com.example.camera.CameraUiState
import com.example.camera.CameraViewModel
import com.example.camera.CustomUserProStyle
import com.example.camera.DeviceCameraLens
import com.example.camera.FlashMode
import com.example.camera.GridType
import com.example.camera.OpticalLensType
import com.example.camera.PanoramaSweepState
import com.example.camera.ProManualState
import com.example.camera.ProParameterTab
import com.example.camera.TimerMode
import com.example.camera.TopLevelCategory
import com.example.camera.VideoFps
import com.example.camera.VideoResolution
import com.example.camera.VideoStabilizationMode
import com.example.ui.theme.PixelAccentLavender
import com.example.ui.theme.PixelAmberWarning
import com.example.ui.theme.PixelBlack
import com.example.ui.theme.PixelOnAccentDark
import com.example.ui.theme.PixelProGold
import com.example.ui.theme.PixelRecordBrightRed
import com.example.ui.theme.PixelSuperSteadyGreen
import com.example.ui.theme.PixelSurfaceContainer
import com.example.ui.theme.PixelSurfaceDark
import com.example.ui.theme.PixelSurfaceVariant
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val COMPACT_ISO_STOPS = listOf(50, 100, 200, 400, 800, 1250, 1600, 3200, 6400)
private val COMPACT_SHUTTER_STOPS = listOf(
    125_000L to "1/8000",
    500_000L to "1/2000",
    2_000_000L to "1/500",
    8_333_333L to "1/120",
    16_666_666L to "1/60",
    33_333_333L to "1/30",
    66_666_666L to "1/15",
    500_000_000L to "0.5s",
    1_000_000_000L to "1s",
    4_000_000_000L to "4s"
)
private val COMPACT_WB_STOPS = listOf(2500, 3200, 4300, 5200, 6000, 7000, 8500)
private val COMPACT_EV_STOPS = listOf(-3.0f, -2.0f, -1.0f, 0.0f, 1.0f, 2.0f, 3.0f)
private val COMPACT_FOCUS_STOPS = listOf(
    10.0f to "Macro",
    7.0f to "Close",
    5.0f to "Mid",
    2.0f to "Far",
    0.0f to "∞"
)

private enum class CompactSettingsTab(val label: String, val icon: ImageVector) {
    MODES("Modes", Icons.Default.Apps),
    PRO("Pro", Icons.Default.Tune),
    SHOOT("Shoot", Icons.Default.CameraAlt),
    STYLES("Styles", Icons.Default.Palette),
    SETUP("Setup", Icons.Default.Settings)
}

/**
 * Dedicated ultra-minimal Camera UI ONLY for ~502x410 screens:
 * - Main screen shows ONLY Camera & Video icon buttons at the bottom,
 *   with Take Photo / Start-Stop Video shutter button directly above them.
 * - While recording video, shows Pause/Resume Video & Capture Photo buttons below Stop Video.
 * - Zero unnecessary text; all modes, Pro interface, Flip, Photos, Flash, Timer, Zoom, Styles, and settings live inside Compact Settings.
 */
@Composable
fun Compact502x410CameraScreen(
    state: CameraUiState,
    viewModel: CameraViewModel,
    hasCameraPermission: Boolean,
    previewViewRef: PreviewView,
    syntheticPreviewBitmap: Bitmap,
    unzoomedSyntheticBitmap: Bitmap,
    onRequestPermissions: () -> Unit,
    onDeliverExternalCaptureResult: (Int, Intent?) -> Unit,
    modifier: Modifier = Modifier
) {
    var compactSettingsInitialTab by remember { mutableStateOf(CompactSettingsTab.MODES) }

    BackHandler(
        enabled = state.externalCaptureSession.capturedItemForReview != null ||
            state.isFullSettingsScreenOpen ||
            state.isCompactProLiveOpen
    ) {
        when {
            state.externalCaptureSession.capturedItemForReview != null -> viewModel.discardExternalCaptureReview()
            state.isFullSettingsScreenOpen -> viewModel.openFullSettingsScreen(false)
            state.isCompactProLiveOpen -> viewModel.toggleCompactProLiveOverlay(false)
        }
    }

    if (state.externalCaptureSession.capturedItemForReview != null) {
        CompactExternalReviewScreen(
            item = state.externalCaptureSession.capturedItemForReview!!,
            onRetake = { viewModel.discardExternalCaptureReview() },
            onConfirm = { viewModel.confirmAndDeliverExternalCapture(onDeliverExternalCaptureResult) },
            onCancel = { onDeliverExternalCaptureResult(Activity.RESULT_CANCELED, null) }
        )
        return
    }

    if (state.isFullSettingsScreenOpen) {
        Compact502x410SettingsScreen(
            state = state,
            initialTab = compactSettingsInitialTab,
            previewBitmap = syntheticPreviewBitmap,
            viewModel = viewModel,
            onBack = { viewModel.openFullSettingsScreen(false) }
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PixelBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("compact_502x410_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Live Viewfinder taking maximum space
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0E1013))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            if (zoomChange != 1f) {
                                val unzoomedSnap = if (state.currentZoomRatio <= 1.05f) {
                                    runCatching { previewViewRef.bitmap }.getOrNull()
                                } else {
                                    null
                                }
                                viewModel.setZoomRatio(
                                    zoom = state.currentZoomRatio * zoomChange,
                                    unzoomedSnapshot = unzoomedSnap
                                )
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { tapOffset ->
                                viewModel.hardwareController.triggerTapToFocus(
                                    previewViewRef,
                                    tapOffset.x,
                                    tapOffset.y
                                )
                                viewModel.onTapFocusPoint(tapOffset, lockAfAe = false)
                            },
                            onLongPress = { tapOffset ->
                                viewModel.hardwareController.triggerTapToFocus(
                                    previewViewRef,
                                    tapOffset.x,
                                    tapOffset.y
                                )
                                viewModel.onTapFocusPoint(tapOffset, lockAfAe = true)
                            }
                        )
                    }
                    .testTag("compact_viewfinder")
            ) {
                Image(
                    bitmap = syntheticPreviewBitmap.asImageBitmap(),
                    contentDescription = "Camera viewfinder",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val zoomScale = state.currentZoomRatio.coerceAtLeast(1f)
                            scaleX = zoomScale
                            scaleY = zoomScale
                        }
                )

                if (hasCameraPermission) {
                    val isNightPreview = state.selectedMode == CameraMode.NIGHT_SIGHT ||
                        state.selectedMode == CameraMode.VIDEO_NIGHT_SIGHT
                    val liveColorMatrix = remember(
                        state.proManual,
                        state.settings.richColorDciP3Enabled,
                        isNightPreview
                    ) {
                        com.example.camera.ComputationalPhotographyEngine.buildProColorMatrix(
                            proState = state.proManual,
                            richColor = state.settings.richColorDciP3Enabled,
                            isNightLowLightBoost = isNightPreview
                        )
                    }
                    val isNeutralPreview = remember(state.proManual, isNightPreview) {
                        com.example.camera.ComputationalPhotographyEngine.isNeutralColorGrading(
                            proState = state.proManual,
                            isNightLowLightBoost = isNightPreview
                        )
                    }
                    AndroidView(
                        factory = { previewViewRef },
                        update = { view ->
                            applyLivePreviewColorMatrix(
                                previewView = view,
                                colorMatrix = liveColorMatrix,
                                isNeutral = isNeutralPreview
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PixelAccentLavender,
                                contentColor = PixelOnAccentDark
                            ),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = "Allow camera", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Real-time optical film finish overlay (vignette, grain, halation, CCD stamp)
                LiveFilmStyleFinishOverlay(
                    style = state.proManual.filmStyle,
                    isCompactLayout = true,
                    modifier = Modifier.fillMaxSize()
                )

                // Compact Mode-Optimized Overlays (Zero unnecessary text)
                Compact502x410ViewfinderOverlays(
                    selectedMode = state.selectedMode,
                    activeOpticalLens = state.activeOpticalLens,
                    settings = state.settings,
                    proManual = state.proManual,
                    zoomRatio = state.currentZoomRatio,
                    horizonRollDegrees = state.horizonRollDegrees,
                    focusTapPoint = state.focusTapPoint,
                    isFocusLocked = state.isFocusLocked,
                    liveHistogramBins = state.liveHistogramBins,
                    astroState = state.astroState,
                    panoramaState = state.panoramaState,
                    addMeState = state.addMeState,
                    previewFallbackBitmap = state.unzoomedPipSnapshotBitmap ?: unzoomedSyntheticBitmap,
                    onSelectOpticalLens = { lens ->
                        val unzoomedSnap = if (state.currentZoomRatio <= 1.05f && lens.defaultZoom > 1.05f) {
                            runCatching { previewViewRef.bitmap }.getOrNull()
                        } else {
                            null
                        }
                        viewModel.selectOpticalLens(lens, unzoomedSnap)
                    },
                    onCapturePanoramaSlice = {
                        viewModel.captureNextPanoramaSlice {
                            runCatching { previewViewRef.bitmap }.getOrNull() ?: syntheticPreviewBitmap
                        }
                    },
                    onFinishPanoramaSweep = {
                        viewModel.finishPanoramaSweep {
                            runCatching { previewViewRef.bitmap }.getOrNull() ?: syntheticPreviewBitmap
                        }
                    },
                    onCancelPanoramaSweep = { viewModel.cancelPanoramaSweep() },
                    onTogglePanoramaDirection = { viewModel.togglePanoramaDirection() },
                    onResetZoomTo1x = { viewModel.setZoomRatio(1.0f) },
                    onToggleTeleprompter = { viewModel.updateSettings { it.copy(teleprompterEnabled = false) } }
                )

                // Top-left minimal indicator: ONLY recording timer OR subtle non-default mode icon
                val compactCs = MaterialTheme.colorScheme
                if (state.isRecordingVideo) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (state.isVideoPaused) compactCs.secondary else PixelRecordBrightRed)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("compact_recording_timer")
                    ) {
                        Icon(
                            imageVector = if (state.isVideoPaused) Icons.Default.Pause else Icons.Default.Stop,
                            contentDescription = null,
                            tint = if (state.isVideoPaused) compactCs.onSecondary else Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val mins = state.recordingDurationSec / 60
                        val secs = state.recordingDurationSec % 60
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", mins, secs),
                            color = if (state.isVideoPaused) compactCs.onSecondary else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (state.selectedMode != CameraMode.PHOTO && state.selectedMode != CameraMode.VIDEO) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(compactCs.surfaceContainer.copy(alpha = 0.78f))
                            .border(
                                1.dp,
                                compactCs.primary,
                                CircleShape
                            )
                            .clickable {
                                if (state.selectedMode.isProMode) {
                                    viewModel.toggleCompactProLiveOverlay(true)
                                } else {
                                    compactSettingsInitialTab = CompactSettingsTab.MODES
                                    viewModel.openFullSettingsScreen(true)
                                }
                            }
                            .testTag("compact_active_mode_badge")
                    ) {
                        Icon(
                            imageVector = modeIconFor(state.selectedMode),
                            contentDescription = state.selectedMode.label,
                            tint = if (state.selectedMode.isProMode) compactCs.primary else compactCs.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Top-right minimal Settings gear button (gateway to all moved buttons & features)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA14161D))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .clickable {
                            compactSettingsInitialTab = if (state.selectedMode.isProMode) {
                                CompactSettingsTab.PRO
                            } else {
                                CompactSettingsTab.MODES
                            }
                            viewModel.openFullSettingsScreen(true)
                        }
                        .testTag("compact_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // External capture cancel icon if launched from web/intent
                if (state.externalCaptureSession.isActive && !state.isRecordingVideo) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA14161D))
                            .clickable { onDeliverExternalCaptureResult(Activity.RESULT_CANCELED, null) }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }

                // Countdown digit overlay scaled for 502x410
                if (state.countdownRemainingSec > 0) {
                    Text(
                        text = "${state.countdownRemainingSec}",
                        color = Color.White,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Shutter Flash
                if (state.shutterFlashAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = state.shutterFlashAlpha))
                    )
                }

                // Live Translucent Pro Interface Overlay inside viewfinder (when opened for live Pro tuning)
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.isCompactProLiveOpen && !state.isRecordingVideo,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(4.dp)
                ) {
                    Compact502x410ProDeck(
                        proState = state.proManual,
                        customProStyles = state.customProStyles,
                        showLivePreviewStrip = false,
                        onCloseLiveOverlay = { viewModel.toggleCompactProLiveOverlay(false) },
                        onOpenLiveOverlay = null,
                        onUpdatePro = viewModel::updateProManualState,
                        onSaveProStyle = viewModel::saveCurrentProConfigAsCustomStyle,
                        onApplyCustomProStyle = viewModel::applyCustomProStyle,
                        onResetAll = viewModel::resetAllProParameters
                    )
                }
            }

            // 2. Compact Bottom Dock:
            //    - ABOVE: Take Photo / Video Shutter Button
            //    - BELOW: ONLY Camera & Video buttons (or Pause Video & Capture Photo while recording!)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PixelBlack)
                    .padding(top = 4.dp, bottom = 6.dp)
            ) {
                // Take Photo / Start-Stop Video Button (Above)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable {
                            viewModel.onShutterClicked(
                                previewBitmapProvider = {
                                    runCatching { previewViewRef.bitmap }.getOrNull() ?: syntheticPreviewBitmap
                                }
                            )
                        }
                        .testTag("compact_shutter_button")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f),
                            radius = size.minDimension / 2f
                        )
                        drawCircle(
                            color = Color.Black,
                            radius = (size.minDimension / 2f) - 3.dp.toPx()
                        )
                    }

                    when {
                        state.astroState.isCapturing -> {
                            val progress = (state.astroState.currentFrame.toFloat() /
                                state.astroState.totalFrames.coerceAtLeast(1)).coerceIn(0.08f, 1f)
                            CircularProgressIndicator(
                                progress = { progress },
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(52.dp)
                            )
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Stop Astro",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        state.panoramaState.isSweeping -> {
                            CircularProgressIndicator(
                                progress = { state.panoramaState.progressFraction.coerceIn(0.15f, 1f) },
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(52.dp)
                            )
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Finish Panorama",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        state.topCategory == TopLevelCategory.VIDEO && state.isRecordingVideo -> {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(PixelRecordBrightRed)
                            )
                        }
                        state.topCategory == TopLevelCategory.VIDEO -> {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(PixelRecordBrightRed)
                                )
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Below: ONLY Camera & Video buttons OR Pause Video & Capture Photo buttons while recording!
                val dockCs = MaterialTheme.colorScheme
                if (state.topCategory == TopLevelCategory.VIDEO && state.isRecordingVideo) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(dockCs.surfaceContainerHigh)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("compact_recording_controls_row")
                    ) {
                        // Pause / Resume Video button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 52.dp, height = 38.dp)
                                .clip(CircleShape)
                                .background(if (state.isVideoPaused) dockCs.primary else dockCs.surfaceContainerHighest)
                                .clickable { viewModel.togglePauseVideoRecording() }
                                .testTag("compact_pause_video_button")
                        ) {
                            Icon(
                                imageVector = if (state.isVideoPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (state.isVideoPaused) "Resume Video" else "Pause Video",
                                tint = if (state.isVideoPaused) dockCs.onPrimary else dockCs.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Capture Photo while recording Video button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 52.dp, height = 38.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable {
                                    viewModel.capturePhotoDuringVideo {
                                        runCatching { previewViewRef.bitmap }.getOrNull() ?: syntheticPreviewBitmap
                                    }
                                }
                                .testTag("compact_capture_photo_during_video_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = "Capture Photo",
                                tint = dockCs.surface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(dockCs.surfaceContainerHigh)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("compact_camera_video_row")
                    ) {
                        val isPhoto = state.topCategory == TopLevelCategory.PHOTO
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 52.dp, height = 38.dp)
                                .clip(CircleShape)
                                .background(if (isPhoto) dockCs.primary else Color.Transparent)
                                .clickable { viewModel.selectTopCategory(TopLevelCategory.PHOTO) }
                                .testTag("compact_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = "Camera",
                                tint = if (isPhoto) dockCs.onPrimary else dockCs.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 52.dp, height = 38.dp)
                                .clip(CircleShape)
                                .background(if (!isPhoto) dockCs.primary else Color.Transparent)
                                .clickable { viewModel.selectTopCategory(TopLevelCategory.VIDEO) }
                                .testTag("compact_video_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = "Video",
                                tint = if (!isPhoto) dockCs.onPrimary else dockCs.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Viewfinder mode-specific overlays optimized exclusively for 502x410 tiny displays:
 * - No verbose instructions or wide modal boxes
 * - Proportional Photo Sphere target ring & dots
 * - Ultra-slim Panorama sweep track
 * - Compact Astro countdown chip
 * - Compact 54x68dp Zoom PiP
 */
@Composable
private fun Compact502x410ViewfinderOverlays(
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
    onToggleTeleprompter: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val tonalPrimary = cs.primary
    val tonalSecondary = cs.secondary
    val tonalOnPrimary = cs.onPrimary
    Box(modifier = Modifier.fillMaxSize()) {
        // Add Me first-frame ghost (no long text banner)
        if (addMeState.step == 1 && addMeState.firstFrameBitmap != null) {
            Image(
                bitmap = addMeState.firstFrameBitmap.asImageBitmap(),
                contentDescription = "Add Me guide",
                contentScale = ContentScale.Crop,
                alpha = 0.45f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.surfaceContainer.copy(alpha = 0.85f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("2/2", color = tonalPrimary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Grids, Zebra, Focus Peaking, Proportionally Scaled Photo Sphere Dots, & Horizon Leveler
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val gridColor = Color.White.copy(alpha = 0.28f)
            val strokePx = 1.dp.toPx()

            when (settings.gridType) {
                GridType.THREE_BY_THREE -> {
                    for (i in 1..2) {
                        drawLine(gridColor, Offset(w * (i / 3f), 0f), Offset(w * (i / 3f), h), strokePx)
                        drawLine(gridColor, Offset(0f, h * (i / 3f)), Offset(w, h * (i / 3f)), strokePx)
                    }
                }
                GridType.FOUR_BY_FOUR -> {
                    for (i in 1..3) {
                        drawLine(gridColor, Offset(w * (i / 4f), 0f), Offset(w * (i / 4f), h), strokePx)
                        drawLine(gridColor, Offset(0f, h * (i / 4f)), Offset(w, h * (i / 4f)), strokePx)
                    }
                }
                GridType.GOLDEN_RATIO -> {
                    for (ratio in listOf(0.382f, 0.618f)) {
                        drawLine(gridColor, Offset(w * ratio, 0f), Offset(w * ratio, h), strokePx)
                        drawLine(gridColor, Offset(0f, h * ratio), Offset(w, h * ratio), strokePx)
                    }
                }
                GridType.NONE -> Unit
            }

            if (settings.zebraStripesOverlay || proManual.evCompensation >= 1.8f) {
                val stripeColor = tonalSecondary.copy(alpha = 0.25f)
                val step = 18.dp.toPx()
                var pos = 0f
                while (pos < w * 0.45f) {
                    drawLine(
                        color = stripeColor,
                        start = Offset(w * 0.25f + pos, h * 0.15f),
                        end = Offset(w * 0.20f + pos, h * 0.28f),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    pos += step
                }
            }

            if ((proManual.isFocusManual && proManual.focusPeakingEnabled) ||
                settings.focusPeakingOverlay ||
                selectedMode == CameraMode.MACRO_FOCUS
            ) {
                val peakColor = if (selectedMode == CameraMode.MACRO_FOCUS) tonalPrimary else tonalSecondary.copy(alpha = 0.82f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                val focusRadius = (minOf(w, h) * 0.24f).coerceAtLeast(24f)
                drawCircle(
                    color = peakColor,
                    radius = focusRadius,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = dashEffect)
                )
            }

            // Proportional Photo Sphere 360° target dots fitting cleanly in tiny screen
            if (selectedMode == CameraMode.PHOTO_SPHERE) {
                val center = Offset(w * 0.5f, h * 0.5f)
                val ringR = minOf(w, h) * 0.11f
                val spread = minOf(w, h) * 0.29f
                val diag = spread * 0.7f
                drawCircle(
                    color = Color.White.copy(alpha = 0.65f),
                    radius = ringR,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f))
                )
                drawCircle(color = tonalPrimary, radius = 5.dp.toPx(), center = center)
                listOf(
                    Offset(-spread, 0f),
                    Offset(spread, 0f),
                    Offset(0f, -spread),
                    Offset(0f, spread),
                    Offset(-diag, -diag),
                    Offset(diag, -diag),
                    Offset(-diag, diag),
                    Offset(diag, diag)
                ).forEach { d ->
                    drawCircle(color = tonalSecondary, radius = 4.5.dp.toPx(), center = center + d)
                }
            }

            if (settings.showHorizonLeveler && abs(horizonRollDegrees) < 25f && selectedMode != CameraMode.PANORAMA && selectedMode != CameraMode.PHOTO_SPHERE) {
                val isLevel = abs(horizonRollDegrees) <= 1.2f
                val levelColor = if (isLevel) tonalPrimary else Color.White.copy(alpha = 0.65f)
                val center = Offset(w * 0.5f, h * 0.5f)
                val outerHalfLen = 34.dp.toPx()
                val innerGap = 14.dp.toPx()

                drawLine(Color.White.copy(alpha = 0.4f), Offset(center.x - outerHalfLen, center.y), Offset(center.x - innerGap, center.y), 1.2.dp.toPx(), StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.4f), Offset(center.x + innerGap, center.y), Offset(center.x + outerHalfLen, center.y), 1.2.dp.toPx(), StrokeCap.Round)
                rotate(degrees = -horizonRollDegrees, pivot = center) {
                    drawLine(levelColor, Offset(center.x - innerGap * 0.85f, center.y), Offset(center.x + innerGap * 0.85f, center.y), if (isLevel) 2.dp.toPx() else 1.5.dp.toPx(), StrokeCap.Round)
                }
            }
        }

        // Ultra-slim Panorama Horizon Track optimized for 502x410
        if (selectedMode == CameraMode.PANORAMA) {
            Surface(
                color = cs.surfaceContainer.copy(alpha = 0.85f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .border(1.dp, if (panoramaState.isSweeping) tonalPrimary else tonalPrimary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .testTag("compact_panorama_guide")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Flip pan",
                        tint = tonalPrimary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onTogglePanoramaDirection() }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val midY = size.height / 2f
                            val pitchOffset = (horizonRollDegrees.coerceIn(-12f, 12f) / 12f) * (size.height * 0.35f)
                            drawLine(Color.White.copy(alpha = 0.4f), Offset(0f, midY), Offset(size.width, midY), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f))
                            drawLine(
                                if (abs(horizonRollDegrees) <= 2.2f) tonalPrimary else tonalSecondary,
                                Offset(0f, midY + pitchOffset),
                                Offset(size.width, midY + pitchOffset),
                                2.dp.toPx(),
                                StrokeCap.Round
                            )
                        }
                        if (panoramaState.isSweeping) {
                            LinearProgressIndicator(
                                progress = { panoramaState.progressFraction.coerceIn(0.1f, 1f) },
                                color = tonalPrimary,
                                trackColor = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .align(Alignment.BottomCenter)
                            )
                        }
                    }

                    if (panoramaState.isSweeping) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${panoramaState.capturedSlices.size}/${panoramaState.targetSlices}", color = tonalPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(cs.surfaceContainerHigh)
                                    .clickable { onCapturePanoramaSlice() }
                            ) {
                                Icon(Icons.Default.AddAPhoto, contentDescription = "Add slice", tint = cs.onSurface, modifier = Modifier.size(13.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(tonalPrimary)
                                    .clickable { onFinishPanoramaSweep() }
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Stitch", tint = tonalOnPrimary, modifier = Modifier.size(14.dp))
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(cs.surfaceContainerHigh)
                                    .clickable { onCancelPanoramaSweep() }
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Cancel", tint = cs.onSurface, modifier = Modifier.size(13.dp))
                            }
                        }
                    } else {
                        Icon(
                            imageVector = if (panoramaState.directionRight) Icons.AutoMirrored.Filled.ArrowForward else Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = tonalPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Tap-to-focus ring scaled cleanly
        if (focusTapPoint != null) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (focusTapPoint.x - 24.dp.toPx()).roundToInt(),
                            (focusTapPoint.y - 24.dp.toPx()).roundToInt()
                        )
                    }
                    .size(48.dp)
                    .border(
                        width = 1.5.dp,
                        color = if (isFocusLocked) tonalPrimary else Color.White,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFocusLocked) Icons.Default.Lock else Icons.Default.WbSunny,
                    contentDescription = "Focus point",
                    tint = if (isFocusLocked) tonalPrimary else Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Compact Super Res Zoom PiP (54x68dp) when zoomed
        AnimatedVisibility(
            visible = zoomRatio > 1.15f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 54.dp, height = 68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, tonalPrimary, RoundedCornerShape(10.dp))
                    .background(Color.Black)
                    .clickable { onResetZoomTo1x() }
                    .testTag("compact_zoom_pip")
            ) {
                Image(
                    bitmap = previewFallbackBitmap.asImageBitmap(),
                    contentDescription = "Zoom PIP",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val squareSide = (minOf(size.width, size.height) / zoomRatio.coerceAtLeast(1.1f))
                        .coerceIn(10.dp.toPx(), minOf(size.width, size.height) * 0.85f)
                    drawRect(
                        color = tonalPrimary,
                        topLeft = Offset((size.width - squareSide) / 2f, (size.height - squareSide) / 2f),
                        size = Size(squareSide, squareSide),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
                Text(
                    text = String.format(Locale.US, "%.1fx", zoomRatio),
                    color = tonalPrimary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .background(Color(0x99000000))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        // Compact Teleprompter when enabled
        if (settings.teleprompterEnabled) {
            Surface(
                color = cs.surfaceContainerHigh.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 48.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = settings.teleprompterScript,
                        color = cs.onSurface,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = cs.onSurface,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onToggleTeleprompter() }
                    )
                }
            }
        }

        // Tiny optional histogram (only if explicitly enabled in Setup)
        if (settings.showHistogram) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .size(width = 48.dp, height = 20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0x99101218))
                    .padding(3.dp)
            ) {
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
                drawPath(path, tonalPrimary, style = Stroke(width = 1.dp.toPx()))
            }
        }

        // Tiny Astrophotography stack counter pill (no verbose text)
        if (astroState.isCapturing) {
            Surface(
                color = cs.surfaceContainer.copy(alpha = 0.90f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .border(1.dp, tonalPrimary.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = tonalPrimary, modifier = Modifier.size(14.dp))
                    Text(
                        text = "00:${String.format(Locale.US, "%02d", astroState.remainingSeconds)} • ${astroState.currentFrame}/${astroState.totalFrames}",
                        color = cs.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Optical Lens Switcher Pill ONLY if user explicitly enabled it in Setup
        if (settings.enableLensSwitcherPill) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xBB16181E))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                listOf(
                    OpticalLensType.ULTRA_WIDE to ".5x",
                    OpticalLensType.WIDE to "1x",
                    OpticalLensType.TELEPHOTO_5X to "5x"
                ).forEach { (lens, badge) ->
                    val active = activeOpticalLens == lens
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) PixelAccentLavender else Color.Transparent)
                            .clickable { onSelectOpticalLens(lens) }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = badge,
                            color = if (active) PixelOnAccentDark else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Redesigned, clutter-free Settings & Pro Hub built specifically for 502x410 screens:
 * - Zero unnecessary descriptions or stacked wall-of-text rows.
 * - Clean icon tab strip: Modes | Pro | Shoot | Styles | Setup.
 */
@Composable
private fun Compact502x410SettingsScreen(
    state: CameraUiState,
    initialTab: CompactSettingsTab,
    previewBitmap: Bitmap,
    viewModel: CameraViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var customStyleName by remember { mutableStateOf("") }

    val exportProStylesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { targetUri: Uri? ->
        if (targetUri != null) viewModel.exportCustomProStylesToUri(targetUri)
    }

    val importProStylesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { sourceUri: Uri? ->
        if (sourceUri != null) viewModel.importCustomProStylesFromUri(sourceUri)
    }

    Surface(
        color = PixelBlack,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("compact_settings_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Icon Navigation Strip (Back + 5 compact tabs)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF101217))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(PixelSurfaceContainer)
                        .clickable { onBack() }
                        .testTag("compact_settings_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                CompactSettingsTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    Surface(
                        color = if (isSelected) PixelAccentLavender else PixelSurfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clickable { selectedTab = tab }
                            .testTag("compact_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) PixelOnAccentDark else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = tab.label,
                                    color = PixelOnAccentDark,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
                    }
                }
            }

            // Tab Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (selectedTab) {
                    CompactSettingsTab.MODES -> {
                        val allPhoto = remember {
                            listOf(
                                CameraMode.PHOTO,
                                CameraMode.PORTRAIT,
                                CameraMode.PRO_PHOTO,
                                CameraMode.NIGHT_SIGHT,
                                CameraMode.PANORAMA,
                                CameraMode.ASTROPHOTOGRAPHY,
                                CameraMode.MACRO_FOCUS,
                                CameraMode.PHOTO_SPHERE,
                                CameraMode.ACTION_PAN,
                                CameraMode.LONG_EXPOSURE,
                                CameraMode.ADD_ME
                            )
                        }
                        val allVideo = remember {
                            listOf(
                                CameraMode.VIDEO,
                                CameraMode.PRO_VIDEO,
                                CameraMode.CINEMATIC_BLUR,
                                CameraMode.SLOW_MO,
                                CameraMode.TIME_LAPSE,
                                CameraMode.VIDEO_NIGHT_SIGHT
                            )
                        }

                        CompactSectionLabel("Photo")
                        allPhoto.chunked(3).forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowModes.forEach { mode ->
                                    CompactModeTile(
                                        mode = mode,
                                        isSelected = state.selectedMode == mode,
                                        onClick = {
                                            viewModel.selectCameraMode(mode)
                                            if (mode.isProMode) {
                                                selectedTab = CompactSettingsTab.PRO
                                            } else {
                                                onBack()
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowModes.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        CompactSectionLabel("Video")
                        allVideo.chunked(3).forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowModes.forEach { mode ->
                                    CompactModeTile(
                                        mode = mode,
                                        isSelected = state.selectedMode == mode,
                                        onClick = {
                                            viewModel.selectCameraMode(mode)
                                            if (mode.isProMode) {
                                                selectedTab = CompactSettingsTab.PRO
                                            } else {
                                                onBack()
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowModes.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    CompactSettingsTab.PRO -> {
                        Compact502x410ProDeck(
                            proState = state.proManual,
                            customProStyles = state.customProStyles,
                            showLivePreviewStrip = true,
                            livePreviewBitmap = previewBitmap,
                            onCloseLiveOverlay = null,
                            onOpenLiveOverlay = {
                                if (!state.selectedMode.isProMode) {
                                    viewModel.selectCameraMode(
                                        if (state.topCategory == TopLevelCategory.VIDEO) CameraMode.PRO_VIDEO else CameraMode.PRO_PHOTO
                                    )
                                }
                                viewModel.toggleCompactProLiveOverlay(true)
                            },
                            onUpdatePro = viewModel::updateProManualState,
                            onSaveProStyle = viewModel::saveCurrentProConfigAsCustomStyle,
                            onApplyCustomProStyle = viewModel::applyCustomProStyle,
                            onResetAll = viewModel::resetAllProParameters
                        )
                    }

                    CompactSettingsTab.SHOOT -> {
                        // Utility Actions moved off main viewfinder: Flip Camera & Photos
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactActionPillButton(
                                icon = Icons.Default.Cached,
                                label = if (state.activeLensFacing == CameraMetadata.LENS_FACING_FRONT) "Front" else "Rear",
                                onClick = { viewModel.switchFrontBackCamera() },
                                modifier = Modifier.weight(1f),
                                testTag = "compact_flip_camera"
                            )
                            CompactActionPillButton(
                                icon = Icons.Default.PhotoLibrary,
                                label = "Photos",
                                onClick = { viewModel.openMediaInGooglePhotosOrGallery() },
                                modifier = Modifier.weight(1f),
                                testTag = "compact_open_photos"
                            )
                            CompactActionPillButton(
                                icon = Icons.Default.Tune,
                                label = "Pro UI",
                                onClick = { selectedTab = CompactSettingsTab.PRO },
                                modifier = Modifier.weight(1f),
                                accentTint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Zoom quick stops + compact slider
                        CompactChipSelectorRow(
                            label = "Zoom",
                            options = listOf(0.5f, 1.0f, 2.0f, 5.0f, 10.0f),
                            selected = listOf(0.5f, 1.0f, 2.0f, 5.0f, 10.0f).minByOrNull { abs(it - state.currentZoomRatio) } ?: 1.0f,
                            labelMapper = { if (it == 0.5f) ".5x" else "${it.toInt()}x" },
                            onSelect = { z -> viewModel.setZoomRatio(z) }
                        )

                        CompactChipSelectorRow(
                            label = "Flash",
                            options = FlashMode.entries,
                            selected = state.settings.flashMode,
                            labelMapper = { it.label },
                            onSelect = { f -> viewModel.updateSettings { it.copy(flashMode = f) } }
                        )

                        CompactChipSelectorRow(
                            label = "Timer",
                            options = TimerMode.entries,
                            selected = state.settings.timerMode,
                            labelMapper = { it.label },
                            onSelect = { t -> viewModel.updateSettings { it.copy(timerMode = t) } }
                        )

                        CompactChipSelectorRow(
                            label = "Ratio",
                            options = AspectRatioOption.entries,
                            selected = state.settings.aspectRatio,
                            labelMapper = { if (it == AspectRatioOption.RATIO_4_3) "4:3" else "16:9" },
                            onSelect = { r -> viewModel.updateSettings { it.copy(aspectRatio = r) } }
                        )

                        CompactChipSelectorRow(
                            label = "Format",
                            options = listOf(false, true),
                            selected = state.settings.rawPlusJpegEnabled,
                            labelMapper = { if (it) "RAW+JPG" else "JPEG" },
                            onSelect = { raw -> viewModel.updateSettings { it.copy(rawPlusJpegEnabled = raw) } }
                        )

                        CompactChipSelectorRow(
                            label = "Video",
                            options = VideoResolution.entries,
                            selected = state.settings.videoResolution,
                            labelMapper = { it.badge },
                            onSelect = { res -> viewModel.updateSettings { it.copy(videoResolution = res) } }
                        )

                        CompactChipSelectorRow(
                            label = "FPS",
                            options = VideoFps.entries,
                            selected = state.settings.videoFps,
                            labelMapper = { if (it == VideoFps.AUTO) "Auto" else "${it.fps}" },
                            onSelect = { fps -> viewModel.updateSettings { it.copy(videoFps = fps) } }
                        )

                        CompactChipSelectorRow(
                            label = "Steady",
                            options = VideoStabilizationMode.entries,
                            selected = state.settings.videoStabilization,
                            labelMapper = {
                                when (it) {
                                    VideoStabilizationMode.STANDARD -> "Std"
                                    VideoStabilizationMode.LOCKED -> "Lock"
                                    VideoStabilizationMode.ACTIVE -> "Super"
                                    VideoStabilizationMode.CINEMATIC_PAN -> "Cine"
                                }
                            },
                            onSelect = { st -> viewModel.updateSettings { it.copy(videoStabilization = st) } }
                        )

                        // Quick Boolean Toggles Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactToggleChip(
                                label = "Mic",
                                icon = if (state.settings.recordVideoAudioEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                                active = state.settings.recordVideoAudioEnabled,
                                onClick = { viewModel.toggleRecordVideoAudio() },
                                modifier = Modifier.weight(1f)
                            )
                            CompactToggleChip(
                                label = "HDR10",
                                icon = Icons.Default.AutoAwesome,
                                active = state.settings.videoHdr10BitEnabled,
                                onClick = { viewModel.updateSettings { it.copy(videoHdr10BitEnabled = !it.videoHdr10BitEnabled) } },
                                modifier = Modifier.weight(1f)
                            )
                            CompactToggleChip(
                                label = "Speech",
                                icon = Icons.Default.Mic,
                                active = state.settings.speechEnhancementEnabled,
                                onClick = { viewModel.updateSettings { it.copy(speechEnhancementEnabled = !it.speechEnhancementEnabled) } },
                                modifier = Modifier.weight(1f)
                            )
                            CompactToggleChip(
                                label = "Script",
                                icon = Icons.Default.Visibility,
                                active = state.settings.teleprompterEnabled,
                                onClick = { viewModel.updateSettings { it.copy(teleprompterEnabled = !it.teleprompterEnabled) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    CompactSettingsTab.STYLES -> {
                        val cs = MaterialTheme.colorScheme
                        CompactSectionLabel("Film & Digital")
                        CameraFilmStyle.entries.chunked(3).forEach { rowStyles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowStyles.forEach { style ->
                                    val active = state.proManual.filmStyle == style && state.proManual.activeCustomStyleId == null
                                    Surface(
                                        color = if (active) cs.primary else cs.surfaceContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { viewModel.selectFilmStyle(style) }
                                    ) {
                                        Text(
                                            text = style.label,
                                            color = if (active) cs.onPrimary else cs.onSurface,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                                repeat(3 - rowStyles.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }

                        // Save & Export/Import
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = customStyleName,
                                onValueChange = { customStyleName = it },
                                placeholder = { Text("Style name", color = cs.onSurfaceVariant, fontSize = 11.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = cs.onSurface,
                                    unfocusedTextColor = cs.onSurface,
                                    focusedBorderColor = cs.primary,
                                    unfocusedBorderColor = cs.outlineVariant,
                                    cursorColor = cs.primary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    viewModel.saveCurrentProConfigAsCustomStyle(customStyleName)
                                    customStyleName = ""
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cs.primary)
                            ) {
                                Icon(Icons.Default.BookmarkAdd, contentDescription = "Save style", tint = cs.onPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { exportProStylesLauncher.launch("camera_pro_styles.json") },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cs.primaryContainer)
                            ) {
                                Icon(Icons.Default.FileUpload, contentDescription = "Export", tint = cs.onPrimaryContainer, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { importProStylesLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cs.secondaryContainer)
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = "Import", tint = cs.onSecondaryContainer, modifier = Modifier.size(18.dp))
                            }
                        }

                        state.customProStyles.forEach { preset ->
                            val isCurrent = state.proManual.activeCustomStyleId == preset.id
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isCurrent) cs.secondaryContainer.copy(alpha = 0.78f) else cs.surfaceContainer)
                                    .clickable { viewModel.applyCustomProStyle(preset) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.name, color = if (isCurrent) cs.primary else cs.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(preset.summaryBadge(), color = cs.onSurfaceVariant, fontSize = 9.sp, maxLines = 1)
                                }
                                IconButton(onClick = { viewModel.deleteCustomProStyle(preset.id) }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = cs.error, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }

                    CompactSettingsTab.SETUP -> {
                        CompactChipSelectorRow(
                            label = "Grid",
                            options = GridType.entries,
                            selected = state.settings.gridType,
                            labelMapper = {
                                when (it) {
                                    GridType.NONE -> "Off"
                                    GridType.THREE_BY_THREE -> "3x3"
                                    GridType.FOUR_BY_FOUR -> "4x4"
                                    GridType.GOLDEN_RATIO -> "Golden"
                                }
                            },
                            onSelect = { g -> viewModel.updateSettings { it.copy(gridType = g) } }
                        )

                        CompactChipSelectorRow(
                            label = "Stack",
                            options = listOf(1, 8, 25, 50, 100, 150, 200),
                            selected = state.settings.photoStackCount,
                            labelMapper = { if (it <= 1) "Off" else "${it}x" },
                            onSelect = { c -> viewModel.updateSettings { it.copy(photoStackCount = c) } }
                        )

                        if (state.settings.astrophotographyAutoEnabled) {
                            CompactChipSelectorRow(
                                label = "Astro",
                                options = listOf(8, 16, 50, 100, 150, 200),
                                selected = state.settings.valastroStackCount,
                                labelMapper = { "${it}x" },
                                onSelect = { c -> viewModel.updateSettings { it.copy(valastroStackCount = c) } }
                            )
                        }

                        CompactSwitchRow("Horizon", state.settings.showHorizonLeveler) { v ->
                            viewModel.updateSettings { it.copy(showHorizonLeveler = v) }
                        }
                        CompactSwitchRow("Histogram", state.settings.showHistogram) { v ->
                            viewModel.updateSettings { it.copy(showHistogram = v) }
                        }
                        CompactSwitchRow("Focus Peaking", state.settings.focusPeakingOverlay) { v ->
                            viewModel.updateSettings { it.copy(focusPeakingOverlay = v) }
                        }
                        CompactSwitchRow("Zebras", state.settings.zebraStripesOverlay) { v ->
                            viewModel.updateSettings { it.copy(zebraStripesOverlay = v) }
                        }
                        CompactSwitchRow("Ultra HDR", state.settings.ultraHdrEnabled) { v ->
                            viewModel.updateSettings { it.copy(ultraHdrEnabled = v) }
                        }
                        CompactSwitchRow("DCI-P3", state.settings.richColorDciP3Enabled) { v ->
                            viewModel.updateSettings { it.copy(richColorDciP3Enabled = v) }
                        }
                        CompactSwitchRow("Astro Auto", state.settings.astrophotographyAutoEnabled) { v ->
                            viewModel.updateSettings { it.copy(astrophotographyAutoEnabled = v) }
                        }
                        CompactSwitchRow("HEVC H.265", state.settings.highEfficiencyHevc) { v ->
                            viewModel.updateSettings { it.copy(highEfficiencyHevc = v) }
                        }
                        CompactSwitchRow("Lens Pill (.5x–5x)", state.settings.enableLensSwitcherPill) { v ->
                            viewModel.updateSettings { it.copy(enableLensSwitcherPill = v) }
                        }
                        CompactSwitchRow("Sounds", state.settings.cameraSoundsEnabled) { v ->
                            viewModel.updateSettings { it.copy(cameraSoundsEnabled = v) }
                        }
                        CompactSwitchRow("GPS EXIF", state.settings.saveLocationEnabled) { v ->
                            viewModel.updateSettings { it.copy(saveLocationEnabled = v) }
                        }

                        CompactSectionLabel("Sensors (${state.availableLenses.size})")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.availableLenses) { lens: DeviceCameraLens ->
                                val active = state.activeLensId == lens.cameraId
                                Surface(
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.clickable { viewModel.selectSpecificPhysicalLens(lens) }
                                ) {
                                    Text(
                                        text = "#${lens.cameraId} ${lens.opticalType.shortName}",
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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

/**
 * Specially designed Small-Display Pro Interface (`Compact502x410ProDeck`):
 * Built cleanly for 502x410 screens:
 * - Zero cramped 6-column text labels or tiny tick-bars
 * - Optional mini live preview window + quick "Live View" overlay toggle button
 * - Horizontal selectable Pro parameter chips (`ISO`, `SEC`, `TONE`, `MF`, `WB`, `EV`)
 * - Finger-friendly `[-]` + `Slider` + `[+]` tuner + instant value stop chips
 */
@Composable
fun Compact502x410ProDeck(
    proState: ProManualState,
    customProStyles: List<CustomUserProStyle>,
    showLivePreviewStrip: Boolean,
    livePreviewBitmap: Bitmap? = null,
    onCloseLiveOverlay: (() -> Unit)?,
    onOpenLiveOverlay: (() -> Unit)?,
    onUpdatePro: ((ProManualState) -> ProManualState) -> Unit,
    onSaveProStyle: (String) -> Unit,
    onApplyCustomProStyle: (CustomUserProStyle) -> Unit,
    onResetAll: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val activeTab = proState.activeTab
    val isManual = when (activeTab) {
        ProParameterTab.ISO -> proState.isIsoManual
        ProParameterTab.SHUTTER_SPEED -> proState.isShutterManual
        ProParameterTab.COLOR_TONE -> proState.filmStyle != CameraFilmStyle.STANDARD || proState.activeCustomStyleId != null
        ProParameterTab.FOCUS -> proState.isFocusManual
        ProParameterTab.WHITE_BALANCE -> proState.isWhiteBalanceManual
        ProParameterTab.BRIGHTNESS -> proState.evCompensation != 0f
    }

    Surface(
        color = cs.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cs.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .testTag("compact_pro_deck")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Top Header: Live Preview Swatch (optional) + Active Value + Quick Controls ([Live], [Save], [Reset], [A/M], [Close])
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showLivePreviewStrip && livePreviewBitmap != null) {
                        Image(
                            bitmap = livePreviewBitmap.asImageBitmap(),
                            contentDescription = "Pro live preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 56.dp, height = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, cs.primary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable { onOpenLiveOverlay?.invoke() }
                        )
                    }
                    Text(
                        text = when (activeTab) {
                            ProParameterTab.ISO -> "ISO ${proState.formatIso()}"
                            ProParameterTab.SHUTTER_SPEED -> "${proState.formatShutterSpeed()} ${proState.formatAperture()}"
                            ProParameterTab.COLOR_TONE -> proState.formatTone()
                            ProParameterTab.FOCUS -> proState.formatFocus()
                            ProParameterTab.WHITE_BALANCE -> proState.formatWb()
                            ProParameterTab.BRIGHTNESS -> "${proState.formatEv()} EV"
                        },
                        color = cs.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (onOpenLiveOverlay != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(cs.primary)
                                .clickable { onOpenLiveOverlay() }
                                .testTag("compact_pro_live_view_button")
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = "Live View", tint = cs.onPrimary, modifier = Modifier.size(15.dp))
                        }
                    }

                    if (proState.hasAnyManualOverride) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainer)
                                .clickable { onResetAll() }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = cs.primary, modifier = Modifier.size(15.dp))
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainer)
                            .clickable { onSaveProStyle("") }
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save preset", tint = cs.primary, modifier = Modifier.size(15.dp))
                    }

                    Surface(
                        color = if (isManual) cs.primary else cs.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable {
                            when (activeTab) {
                                ProParameterTab.ISO -> onUpdatePro { it.copy(isIsoManual = !it.isIsoManual, activeCustomStyleId = null) }
                                ProParameterTab.SHUTTER_SPEED -> onUpdatePro { it.copy(isShutterManual = !it.isShutterManual, activeCustomStyleId = null) }
                                ProParameterTab.COLOR_TONE -> onUpdatePro { it.copy(filmStyle = CameraFilmStyle.STANDARD, activeCustomStyleId = null) }
                                ProParameterTab.FOCUS -> onUpdatePro { it.copy(isFocusManual = !it.isFocusManual, activeCustomStyleId = null) }
                                ProParameterTab.WHITE_BALANCE -> onUpdatePro { it.copy(isWhiteBalanceManual = !it.isWhiteBalanceManual, activeCustomStyleId = null) }
                                ProParameterTab.BRIGHTNESS -> onUpdatePro { it.copy(evCompensation = 0f, activeCustomStyleId = null) }
                            }
                        }
                    ) {
                        Text(
                            text = if (isManual) "MAN" else "AUTO",
                            color = if (isManual) cs.onPrimary else cs.onSurface,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    if (onCloseLiveOverlay != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainer)
                                .clickable { onCloseLiveOverlay() }
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Done", tint = cs.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Parameter Selector Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ProParameterTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val paramModified = when (tab) {
                        ProParameterTab.ISO -> proState.isIsoManual
                        ProParameterTab.SHUTTER_SPEED -> proState.isShutterManual
                        ProParameterTab.COLOR_TONE -> proState.filmStyle != CameraFilmStyle.STANDARD || proState.activeCustomStyleId != null
                        ProParameterTab.FOCUS -> proState.isFocusManual
                        ProParameterTab.WHITE_BALANCE -> proState.isWhiteBalanceManual
                        ProParameterTab.BRIGHTNESS -> proState.evCompensation != 0f
                    }
                    Surface(
                        color = if (selected) cs.primary else cs.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onUpdatePro { it.copy(activeTab = tab) } }
                            .testTag("compact_pro_tab_${tab.shortCode.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 2.dp)
                        ) {
                            Text(
                                text = tab.shortCode,
                                color = when {
                                    selected -> cs.onPrimary
                                    paramModified -> cs.primary
                                    else -> cs.onSurface
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Active Parameter Slider + Quick Chips
            when (activeTab) {
                ProParameterTab.COLOR_TONE -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CameraFilmStyle.entries) { style ->
                            val selected = proState.filmStyle == style && proState.activeCustomStyleId == null
                            Surface(
                                color = if (selected) cs.primary else cs.surfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable {
                                    onUpdatePro { current ->
                                        if (current.activeCustomStyleId != null) {
                                            current.copy(
                                                filmStyle = style,
                                                activeCustomStyleId = null,
                                                isIsoManual = false,
                                                isShutterManual = false,
                                                isFocusManual = false,
                                                isWhiteBalanceManual = false,
                                                evCompensation = 0f,
                                                shadowBoost = 0f
                                            )
                                        } else {
                                            current.copy(filmStyle = style, activeCustomStyleId = null)
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    text = style.label,
                                    color = if (selected) cs.onPrimary else cs.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        items(customProStyles) { preset ->
                            val selected = proState.activeCustomStyleId == preset.id
                            Surface(
                                color = if (selected) PixelAccentLavender else PixelSurfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { onApplyCustomProStyle(preset) }
                            ) {
                                Text(
                                    text = preset.name,
                                    color = if (selected) PixelOnAccentDark else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                ProParameterTab.ISO -> {
                    val idx = COMPACT_ISO_STOPS.indexOfFirst { it >= proState.isoSensitivity }.let {
                        if (it == -1) COMPACT_ISO_STOPS.lastIndex else it
                    }
                    CompactStepperSlider(
                        fraction = idx.toFloat() / (COMPACT_ISO_STOPS.size - 1),
                        onStep = { dir ->
                            val next = (idx + dir).coerceIn(0, COMPACT_ISO_STOPS.lastIndex)
                            onUpdatePro { it.copy(isIsoManual = true, isoSensitivity = COMPACT_ISO_STOPS[next], activeCustomStyleId = null) }
                        },
                        onFraction = { f ->
                            val next = (f * (COMPACT_ISO_STOPS.size - 1)).roundToInt().coerceIn(0, COMPACT_ISO_STOPS.lastIndex)
                            onUpdatePro { it.copy(isIsoManual = true, isoSensitivity = COMPACT_ISO_STOPS[next], activeCustomStyleId = null) }
                        }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(COMPACT_ISO_STOPS) { iso ->
                            val sel = proState.isIsoManual && proState.isoSensitivity == iso
                            CompactQuickStopChip("$iso", sel) {
                                onUpdatePro { it.copy(isIsoManual = true, isoSensitivity = iso, activeCustomStyleId = null) }
                            }
                        }
                    }
                }

                ProParameterTab.SHUTTER_SPEED -> {
                    val idx = COMPACT_SHUTTER_STOPS.indexOfFirst { it.first >= proState.shutterSpeedNs }.let {
                        if (it == -1) COMPACT_SHUTTER_STOPS.lastIndex else it
                    }
                    CompactStepperSlider(
                        fraction = idx.toFloat() / (COMPACT_SHUTTER_STOPS.size - 1),
                        onStep = { dir ->
                            val next = (idx + dir).coerceIn(0, COMPACT_SHUTTER_STOPS.lastIndex)
                            onUpdatePro { it.copy(isShutterManual = true, shutterSpeedNs = COMPACT_SHUTTER_STOPS[next].first, activeCustomStyleId = null) }
                        },
                        onFraction = { f ->
                            val next = (f * (COMPACT_SHUTTER_STOPS.size - 1)).roundToInt().coerceIn(0, COMPACT_SHUTTER_STOPS.lastIndex)
                            onUpdatePro { it.copy(isShutterManual = true, shutterSpeedNs = COMPACT_SHUTTER_STOPS[next].first, activeCustomStyleId = null) }
                        }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        item {
                            CompactQuickStopChip(proState.formatAperture(), true) {
                                onUpdatePro {
                                    val nextF = when {
                                        it.simulatedApertureFStop < 1.7f -> 2.0f
                                        it.simulatedApertureFStop < 2.3f -> 2.8f
                                        else -> 1.5f
                                    }
                                    it.copy(simulatedApertureFStop = nextF, activeCustomStyleId = null)
                                }
                            }
                        }
                        items(COMPACT_SHUTTER_STOPS) { (ns, lbl) ->
                            val sel = proState.isShutterManual && proState.shutterSpeedNs == ns
                            CompactQuickStopChip(lbl, sel) {
                                onUpdatePro { it.copy(isShutterManual = true, shutterSpeedNs = ns, activeCustomStyleId = null) }
                            }
                        }
                    }
                }

                ProParameterTab.FOCUS -> {
                    val fraction = (1f - (proState.focusDistanceDiopters / 10f)).coerceIn(0f, 1f)
                    CompactStepperSlider(
                        fraction = fraction,
                        onStep = { dir ->
                            val nextD = (proState.focusDistanceDiopters - dir * 0.5f).coerceIn(0f, 10f)
                            onUpdatePro { it.copy(isFocusManual = true, focusDistanceDiopters = nextD, activeCustomStyleId = null) }
                        },
                        onFraction = { f ->
                            val nextD = ((1f - f) * 10f).coerceIn(0f, 10f)
                            onUpdatePro { it.copy(isFocusManual = true, focusDistanceDiopters = nextD, activeCustomStyleId = null) }
                        }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(COMPACT_FOCUS_STOPS) { (d, lbl) ->
                            val sel = proState.isFocusManual && abs(proState.focusDistanceDiopters - d) < 0.8f
                            CompactQuickStopChip(lbl, sel) {
                                onUpdatePro { it.copy(isFocusManual = true, focusDistanceDiopters = d, activeCustomStyleId = null) }
                            }
                        }
                    }
                }

                ProParameterTab.WHITE_BALANCE -> {
                    val fraction = ((proState.whiteBalanceKelvin - 2300f) / (9000f - 2300f)).coerceIn(0f, 1f)
                    CompactStepperSlider(
                        fraction = fraction,
                        onStep = { dir ->
                            val nextK = (proState.whiteBalanceKelvin + dir * 200).coerceIn(2300, 9000)
                            onUpdatePro { it.copy(isWhiteBalanceManual = true, whiteBalanceKelvin = nextK, activeCustomStyleId = null) }
                        },
                        onFraction = { f ->
                            val raw = 2300f + f * (9000f - 2300f)
                            val snapped = ((raw / 100f).roundToInt() * 100).coerceIn(2300, 9000)
                            onUpdatePro { it.copy(isWhiteBalanceManual = true, whiteBalanceKelvin = snapped, activeCustomStyleId = null) }
                        }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(COMPACT_WB_STOPS) { k ->
                            val sel = proState.isWhiteBalanceManual && abs(proState.whiteBalanceKelvin - k) <= 150
                            CompactQuickStopChip("${k}K", sel) {
                                onUpdatePro { it.copy(isWhiteBalanceManual = true, whiteBalanceKelvin = k, activeCustomStyleId = null) }
                            }
                        }
                    }
                }

                ProParameterTab.BRIGHTNESS -> {
                    val fraction = ((proState.evCompensation + 4.0f) / 8.0f).coerceIn(0f, 1f)
                    CompactStepperSlider(
                        fraction = fraction,
                        onStep = { dir ->
                            val nextEv = ((proState.evCompensation + dir * 0.3f) * 10f).roundToInt() / 10f
                            onUpdatePro { it.copy(evCompensation = nextEv.coerceIn(-4.0f, 4.0f), activeCustomStyleId = null) }
                        },
                        onFraction = { f ->
                            val raw = -4.0f + f * 8.0f
                            val snapped = (raw * 10f).roundToInt() / 10f
                            onUpdatePro { it.copy(evCompensation = snapped.coerceIn(-4.0f, 4.0f), activeCustomStyleId = null) }
                        }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(COMPACT_EV_STOPS) { ev ->
                            val sel = abs(proState.evCompensation - ev) < 0.12f
                            val lbl = if (ev == 0f) "0" else String.format(Locale.US, "%+.0f", ev)
                            CompactQuickStopChip(lbl, sel) {
                                onUpdatePro { it.copy(evCompensation = ev, activeCustomStyleId = null) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStepperSlider(
    fraction: Float,
    onStep: (Int) -> Unit,
    onFraction: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(PixelSurfaceContainer)
                .clickable { onStep(-1) }
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Slider(
            value = fraction.coerceIn(0f, 1f),
            onValueChange = onFraction,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            modifier = Modifier
                .weight(1f)
                .height(32.dp)
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable { onStep(1) }
        ) {
            Icon(Icons.Default.Add, contentDescription = "Increase", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun CompactQuickStopChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = if (selected) cs.primary else cs.surfaceContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) cs.onPrimary else cs.onSurface,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun CompactSectionLabel(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun CompactModeTile(
    mode: CameraMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = if (isSelected) cs.primary else cs.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(50.dp)
            .clickable { onClick() }
            .testTag("compact_mode_tile_${mode.id}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(4.dp)
        ) {
            Icon(
                imageVector = modeIconFor(mode),
                contentDescription = mode.label,
                tint = if (isSelected) cs.onPrimary else cs.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = mode.label,
                color = if (isSelected) cs.onPrimary else cs.onSurface,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactActionPillButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentTint: Color = MaterialTheme.colorScheme.primary,
    testTag: String? = null
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .clickable { onClick() }
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = accentTint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, color = cs.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun CompactToggleChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = if (active) cs.primary else cs.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) cs.onPrimary else cs.onSurface,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = if (active) cs.onPrimary else cs.onSurface,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun <T> CompactChipSelectorRow(
    label: String,
    options: List<T>,
    selected: T,
    labelMapper: (T) -> String,
    onSelect: (T) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            color = cs.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(44.dp)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            items(options) { item ->
                val isSel = item == selected
                Surface(
                    color = if (isSel) cs.primary else cs.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable { onSelect(item) }
                ) {
                    Text(
                        text = labelMapper(item),
                        color = if (isSel) cs.onPrimary else cs.onSurface,
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(cs.surface)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = cs.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,
                checkedTrackColor = cs.primary
            )
        )
    }
}

@Composable
private fun CompactExternalReviewScreen(
    item: com.example.camera.CapturedMediaItem,
    onRetake: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = PixelBlack,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.surface),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = File(item.thumbnailPath),
                    contentDescription = "Review",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                if (item.isVideo) {
                    Icon(Icons.Default.PlayCircleFilled, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
                }
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0x99000000))
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRetake,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.surfaceContainer, contentColor = cs.onSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(42.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retake", modifier = Modifier.size(18.dp))
                }
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(42.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Confirm", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private fun modeIconFor(mode: CameraMode): ImageVector = when (mode) {
    CameraMode.PORTRAIT -> Icons.Default.Face
    CameraMode.PHOTO -> Icons.Default.PhotoCamera
    CameraMode.PRO_PHOTO, CameraMode.PRO_VIDEO -> Icons.Default.Tune
    CameraMode.NIGHT_SIGHT, CameraMode.VIDEO_NIGHT_SIGHT -> Icons.Default.NightlightRound
    CameraMode.PANORAMA -> Icons.Default.PanoramaHorizontal
    CameraMode.ASTROPHOTOGRAPHY -> Icons.Default.AutoAwesome
    CameraMode.MACRO_FOCUS -> Icons.Default.LocalFlorist
    CameraMode.PHOTO_SPHERE -> Icons.Default.Language
    CameraMode.ACTION_PAN -> Icons.Default.DirectionsRun
    CameraMode.LONG_EXPOSURE -> Icons.Default.ShutterSpeed
    CameraMode.ADD_ME -> Icons.Default.AddCircleOutline
    CameraMode.VIDEO -> Icons.Default.Videocam
    CameraMode.CINEMATIC_BLUR -> Icons.Default.BlurOn
    CameraMode.SLOW_MO -> Icons.Default.SlowMotionVideo
    CameraMode.TIME_LAPSE -> Icons.Default.Timelapse
}
