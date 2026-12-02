package com.example.ui.camera

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PanoramaHorizontal
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShutterSpeed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.camera.CameraFilmStyle
import com.example.camera.CameraMode
import com.example.camera.CameraUiState
import com.example.camera.CameraViewModel
import com.example.camera.ComputationalPhotographyEngine
import com.example.camera.ExternalCaptureRequestType
import com.example.camera.ExternalCaptureSession
import com.example.camera.TopLevelCategory
import com.example.camera.VideoFps
import com.example.camera.VideoResolution
import com.example.camera.VideoStabilizationMode
import com.example.ui.theme.PixelAccentLavender
import com.example.ui.theme.PixelActivePillWhite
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
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val PHOTO_ZOOM_STOPS = listOf(0.5f, 1.0f, 2.0f, 5.0f, 10.0f)

/**
 * Main Google Pixel Camera Screen with Custom Pro Photo / Pro Video Modes, OG Film & Digicam Presets,
 * and Separate Night Mode vs Astrophotography Mode:
 * - Photo Carousel: `Portrait`, `Photo`, `Pro`, `Night`, `Panorama`, and `More` (`Astrophotography`, `Action Pan`, `Long Exposure`, `Add Me`)
 * - Video Carousel: `Video`, `Pro Video`, `Slow Mo`, `Time Lapse`, `Night Video`
 * - When `Pro` or `Pro Video` is selected in the mode carousel, the 6-column Pro HUD (`ISO`, `Shutter+F1.5`, `Standard/Tone`, `MF`, `WB`, `EV`) and fine-tick scale ruler appear directly above the mode carousel (matching `/public/assets/aistudio/images_57c052fb.jpg` 1:1).
 * - Night Mode (`Night`) performs fast low-light HDR capture without tripod waiting; `Astrophotography` (in `More`) stacks 8–16 long-exposure frames for rich starry skies.
 */
@Composable
fun PixelCameraScreen(
    viewModel: CameraViewModel,
    onDeliverExternalCaptureResult: (Int, Intent?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    val previewViewRef = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    val isVideoCategory = state.topCategory == TopLevelCategory.VIDEO
    val effectiveBindFps = remember(state.selectedMode, state.settings.videoFps) {
        when (state.selectedMode) {
            CameraMode.CINEMATIC_BLUR -> 24
            CameraMode.SLOW_MO -> 60
            CameraMode.VIDEO_NIGHT_SIGHT -> 30
            else -> state.settings.videoFps.fps
        }
    }
    val effectiveProManual = remember(state.proManual, state.selectedMode) {
        state.proManual.effectiveForMode(state.selectedMode)
    }

    LaunchedEffect(
        hasCameraPermission,
        state.activeLensFacing,
        isVideoCategory,
        state.settings.aspectRatio,
        state.settings.videoResolution,
        effectiveBindFps,
        state.settings.videoHdr10BitEnabled
    ) {
        if (hasCameraPermission) {
            viewModel.hardwareController.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = previewViewRef,
                lensFacing = state.activeLensFacing,
                aspectRatioOption = state.settings.aspectRatio,
                videoResolution = state.settings.videoResolution,
                flashMode = state.settings.flashMode,
                proState = state.proManual,
                stabilizationMode = state.settings.videoStabilization,
                isVideoMode = isVideoCategory,
                videoFps = state.settings.videoFps,
                videoHdr10Bit = state.settings.videoHdr10BitEnabled,
                cameraMode = state.selectedMode,
                onCameraBound = { bound -> viewModel.onHardwareBound(bound) }
            )
        }
    }

    LaunchedEffect(state.settings.flashMode) {
        viewModel.hardwareController.updateFlashMode(state.settings.flashMode)
    }

    LaunchedEffect(
        hasCameraPermission,
        state.isHardwareCameraBound,
        effectiveProManual,
        state.isHardwareManualExposureActive,
        state.isHardwareManualWbActive,
        state.settings.richColorDciP3Enabled,
        state.selectedMode
    ) {
        val isNight = state.selectedMode == CameraMode.NIGHT_SIGHT ||
            state.selectedMode == CameraMode.VIDEO_NIGHT_SIGHT
        val colorMatrix = ComputationalPhotographyEngine.buildProColorMatrix(
            proState = effectiveProManual,
            richColor = state.settings.richColorDciP3Enabled,
            isNightLowLightBoost = isNight,
            hardwareManualExposureActive = state.isHardwareManualExposureActive,
            hardwareManualWbActive = state.isHardwareManualWbActive
        )
        val isNeutral = ComputationalPhotographyEngine.isNeutralColorGrading(
            proState = effectiveProManual,
            isNightLowLightBoost = isNight,
            hardwareManualExposureActive = state.isHardwareManualExposureActive,
            hardwareManualWbActive = state.isHardwareManualWbActive
        )
        applyLivePreviewColorMatrix(
            previewView = previewViewRef,
            colorMatrix = colorMatrix,
            isNeutral = isNeutral
        )
    }

    val unzoomedSyntheticBitmap = remember(
        state.selectedMode,
        effectiveProManual
    ) {
        ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
            width = 720,
            height = 960,
            mode = state.selectedMode,
            zoomRatio = 1.0f,
            proState = effectiveProManual
        )
    }

    val syntheticPreviewBitmap = remember(
        state.selectedMode,
        state.currentZoomRatio,
        effectiveProManual
    ) {
        ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
            width = 720,
            height = 960,
            mode = state.selectedMode,
            zoomRatio = state.currentZoomRatio,
            proState = effectiveProManual
        )
    }

    LaunchedEffect(state.currentZoomRatio, hasCameraPermission, state.selectedMode, state.activeLensFacing) {
        if (hasCameraPermission && state.currentZoomRatio <= 1.05f) {
            delay(250L)
            val snap = runCatching { previewViewRef.bitmap }.getOrNull()
            viewModel.updateUnzoomedPipSnapshot(snap)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx().roundToInt() }
        val heightPx = with(density) { maxHeight.toPx().roundToInt() }
        val maxDimDp = maxOf(maxWidth.value, maxHeight.value)
        val minDimDp = minOf(maxWidth.value, maxHeight.value)
        val maxDimPx = maxOf(widthPx, heightPx)
        val minDimPx = minOf(widthPx, heightPx)
        val isCompact502x410 = (maxDimDp in 100f..525f && minDimDp in 100f..430f) ||
            (maxDimPx in 200..540 && minDimPx in 200..440)

        if (isCompact502x410) {
            Compact502x410CameraScreen(
                state = state,
                viewModel = viewModel,
                hasCameraPermission = hasCameraPermission,
                previewViewRef = previewViewRef,
                syntheticPreviewBitmap = syntheticPreviewBitmap,
                unzoomedSyntheticBitmap = unzoomedSyntheticBitmap,
                onRequestPermissions = { permissionLauncher.launch(requiredPermissions) },
                onDeliverExternalCaptureResult = onDeliverExternalCaptureResult,
                modifier = Modifier.fillMaxSize()
            )
            return@BoxWithConstraints
        }

        var isModeTransitionActive by remember { mutableStateOf(false) }
        var lastAnimatedMode by remember { mutableStateOf(state.selectedMode) }
        LaunchedEffect(state.selectedMode) {
            if (lastAnimatedMode != state.selectedMode) {
                lastAnimatedMode = state.selectedMode
                isModeTransitionActive = true
                delay(360L)
                isModeTransitionActive = false
            }
        }
        val modeTransitionVeilAlpha by animateFloatAsState(
            targetValue = if (isModeTransitionActive) 0.55f else 0f,
            animationSpec = tween(durationMillis = 220),
            label = "modeTransitionVeilAlpha"
        )
        val modeTransitionScale by animateFloatAsState(
            targetValue = if (isModeTransitionActive) 0.965f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "modeTransitionScale"
        )

        BackHandler(
            enabled = state.externalCaptureSession.capturedItemForReview != null ||
                state.isFullSettingsScreenOpen ||
                state.isGalleryViewerOpen ||
                state.isQuickSettingsSheetOpen ||
                state.isMoreModesMenuOpen ||
                state.isFilmStylesSheetOpen ||
                state.isStabilizationPopupOpen
        ) {
            when {
                state.externalCaptureSession.capturedItemForReview != null -> viewModel.discardExternalCaptureReview()
                state.isFullSettingsScreenOpen -> viewModel.openFullSettingsScreen(false)
                state.isGalleryViewerOpen -> viewModel.openGalleryViewer(false)
                state.isQuickSettingsSheetOpen -> viewModel.closeQuickSettingsSheet()
                state.isMoreModesMenuOpen -> viewModel.toggleMoreModesMenu(false)
                state.isFilmStylesSheetOpen -> viewModel.toggleFilmStylesSheet(false)
                state.isStabilizationPopupOpen -> viewModel.toggleStabilizationPopup()
            }
        }

        if (state.externalCaptureSession.capturedItemForReview != null) {
            ExternalCaptureReviewOverlay(
                session = state.externalCaptureSession,
                onRetake = { viewModel.discardExternalCaptureReview() },
                onConfirmUpload = {
                    viewModel.confirmAndDeliverExternalCapture(onDeliverExternalCaptureResult)
                },
                onCancel = {
                    onDeliverExternalCaptureResult(Activity.RESULT_CANCELED, null)
                }
            )
            return@BoxWithConstraints
        }

        if (state.isFullSettingsScreenOpen) {
            FullCameraSettingsScreen(
                settings = state.settings,
                proManual = state.proManual,
                customProStyles = state.customProStyles,
                availableLenses = state.availableLenses,
                onUpdateSettings = viewModel::updateSettings,
                onSaveProStyle = viewModel::saveCurrentProConfigAsCustomStyle,
                onApplyCustomProStyle = viewModel::applyCustomProStyle,
                onDeleteCustomProStyle = viewModel::deleteCustomProStyle,
                onExportProStylesToUri = viewModel::exportCustomProStylesToUri,
                onImportProStylesFromUri = viewModel::importCustomProStylesFromUri,
                onBack = { viewModel.openFullSettingsScreen(false) }
            )
            return@BoxWithConstraints
        }

        if (state.isGalleryViewerOpen) {
            viewModel.openMediaInGooglePhotosOrGallery()
            viewModel.openGalleryViewer(false)
            return@BoxWithConstraints
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PixelBlack)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Pixel Status Bar
            PixelTopStatusBar(
                state = state,
                onToggleResolution = {
                    viewModel.updateSettings {
                        val next = if (it.videoResolution == VideoResolution.FHD_1080P) {
                            VideoResolution.UHD_4K
                        } else {
                            VideoResolution.FHD_1080P
                        }
                        it.copy(videoResolution = next)
                    }
                },
                onToggleVideoFps = {
                    viewModel.updateSettings {
                        val nextFps = when (it.videoFps) {
                            VideoFps.AUTO -> VideoFps.FPS_24
                            VideoFps.FPS_24 -> VideoFps.FPS_30
                            VideoFps.FPS_30 -> VideoFps.FPS_60
                            VideoFps.FPS_60 -> VideoFps.AUTO
                        }
                        it.copy(videoFps = nextFps)
                    }
                },
                onCycleSlowMoSpeed = {
                    viewModel.cycleSlowMoSpeed()
                },
                onCycleTimeLapseSpeed = {
                    viewModel.cycleTimeLapseSpeed()
                },
                onToggleVideoHdr = {
                    viewModel.updateSettings {
                        it.copy(videoHdr10BitEnabled = !it.videoHdr10BitEnabled)
                    }
                },
                onToggleRecordSound = {
                    viewModel.toggleRecordVideoAudio()
                },
                onToggleSpeechEnhancement = {
                    viewModel.updateSettings {
                        it.copy(speechEnhancementEnabled = !it.speechEnhancementEnabled)
                    }
                },
                onToggleRaw = {
                    viewModel.updateSettings {
                        it.copy(rawPlusJpegEnabled = !it.rawPlusJpegEnabled)
                    }
                },
                onOpenInfoOrTeleprompter = {
                    viewModel.openFullSettingsScreen(true)
                },
                onToggleQuickSettings = {
                    viewModel.toggleQuickSettingsSheet()
                },
                onSelectTopCategory = { cat ->
                    viewModel.selectTopCategory(cat)
                },
                onOpenStylesOrSteady = {
                    if (state.topCategory == TopLevelCategory.VIDEO) {
                        viewModel.toggleStabilizationPopup()
                    } else {
                        viewModel.toggleFilmStylesSheet()
                    }
                }
            )

            // External Capture Intent Banner when launched from a website or 3rd-party app
            if (state.externalCaptureSession.isActive) {
                Surface(
                    color = PixelAccentLavender.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .border(1.dp, PixelAccentLavender.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.externalCaptureSession.requestType == ExternalCaptureRequestType.VIDEO_CAPTURE) {
                                "Website / App Video Upload Mode — Record video to attach"
                            } else {
                                "Website / App Photo Upload Mode — Capture photo to attach"
                            },
                            color = PixelAccentLavender,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Cancel",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clickable {
                                onDeliverExternalCaptureResult(Activity.RESULT_CANCELED, null)
                            }
                        )
                    }
                }
            }

            // 2. Main Rounded Viewfinder Container + Floating Zoom Pill at Bottom of Viewfinder
            val latestState by rememberUpdatedState(state)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF0E1013))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            if (zoomChange != 1f) {
                                val currentZoom = latestState.currentZoomRatio
                                val unzoomedSnap = if (currentZoom <= 1.05f) {
                                    runCatching { previewViewRef.bitmap }.getOrNull()
                                } else {
                                    null
                                }
                                viewModel.setZoomRatio(
                                    zoom = currentZoom * zoomChange,
                                    unzoomedSnapshot = unzoomedSnap
                                )
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { tapOffset ->
                                val cur = latestState
                                viewModel.hardwareController.triggerTapToFocus(
                                    previewView = previewViewRef,
                                    x = tapOffset.x,
                                    y = tapOffset.y,
                                    proState = cur.proManual,
                                    cameraMode = cur.selectedMode
                                )
                                viewModel.onTapFocusPoint(tapOffset, lockAfAe = false)
                            },
                            onLongPress = { tapOffset ->
                                val cur = latestState
                                viewModel.hardwareController.triggerTapToFocus(
                                    previewView = previewViewRef,
                                    x = tapOffset.x,
                                    y = tapOffset.y,
                                    proState = cur.proManual,
                                    cameraMode = cur.selectedMode
                                )
                                viewModel.onTapFocusPoint(tapOffset, lockAfAe = true)
                            }
                        )
                    }
                    .testTag("camera_viewfinder_container")
            ) {
                Image(
                    bitmap = syntheticPreviewBitmap.asImageBitmap(),
                    contentDescription = "Live DSLR Camera Viewfinder",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val zoomScale = state.currentZoomRatio.coerceAtLeast(1f) * modeTransitionScale
                            scaleX = zoomScale
                            scaleY = zoomScale
                        }
                )

                if (hasCameraPermission) {
                    val isNightPreview = state.selectedMode == CameraMode.NIGHT_SIGHT ||
                        state.selectedMode == CameraMode.VIDEO_NIGHT_SIGHT
                    val liveColorMatrix = remember(
                        effectiveProManual,
                        state.isHardwareManualExposureActive,
                        state.isHardwareManualWbActive,
                        state.settings.richColorDciP3Enabled,
                        isNightPreview
                    ) {
                        ComputationalPhotographyEngine.buildProColorMatrix(
                            proState = effectiveProManual,
                            richColor = state.settings.richColorDciP3Enabled,
                            isNightLowLightBoost = isNightPreview,
                            hardwareManualExposureActive = state.isHardwareManualExposureActive,
                            hardwareManualWbActive = state.isHardwareManualWbActive
                        )
                    }
                    val isNeutralPreview = remember(
                        effectiveProManual,
                        state.isHardwareManualExposureActive,
                        state.isHardwareManualWbActive,
                        isNightPreview
                    ) {
                        ComputationalPhotographyEngine.isNeutralColorGrading(
                            proState = effectiveProManual,
                            isNightLowLightBoost = isNightPreview,
                            hardwareManualExposureActive = state.isHardwareManualExposureActive,
                            hardwareManualWbActive = state.isHardwareManualWbActive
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
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = modeTransitionScale
                                scaleY = modeTransitionScale
                            }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                            .background(Color(0xDD141518), RoundedCornerShape(20.dp))
                            .border(1.dp, PixelAccentLavender.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Camera Hardware Access",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Grant Camera permission for live hardware sensor stream (Pro & Film Simulation active)",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    permissionLauncher.launch(requiredPermissions)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PixelAccentLavender,
                                    contentColor = PixelOnAccentDark
                                )
                            ) {
                                Text("Enable Camera Sensor", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Real-time optical film finish overlay (vignette, grain, CineStill halation, 2004 CCD stamp)
                LiveFilmStyleFinishOverlay(
                    style = state.proManual.filmStyle,
                    isCompactLayout = false,
                    modifier = Modifier.fillMaxSize()
                )

                // Viewfinder Overlays (including Material 3 Optical Lens Switcher & Panorama Sweep Guide)
                ViewfinderOverlays(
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
                    onCancelPanoramaSweep = {
                        viewModel.cancelPanoramaSweep()
                    },
                    onTogglePanoramaDirection = {
                        viewModel.togglePanoramaDirection()
                    },
                    onResetZoomTo1x = { viewModel.setZoomRatio(1.0f) },
                    onToggleTeleprompter = {
                        viewModel.updateSettings { it.copy(teleprompterEnabled = false) }
                    },
                    photoSphereState = state.photoSphereState,
                    onCapturePhotoSphereTile = {
                        viewModel.captureNextPhotoSphereTile {
                            runCatching { previewViewRef.bitmap }.getOrNull() ?: syntheticPreviewBitmap
                        }
                    },
                    onFinishPhotoSphere = {
                        viewModel.finishPhotoSphere {
                            runCatching { previewViewRef.bitmap }.getOrNull() ?: syntheticPreviewBitmap
                        }
                    },
                    onCancelPhotoSphere = { viewModel.cancelPhotoSphere() },
                    onCancelAddMe = { viewModel.cancelAddMe() }
                )

                // Subtle Cinema/Recording Frame Indicator Border when actively recording Video
                if (state.topCategory == TopLevelCategory.VIDEO && state.isRecordingVideo) {
                    val pausedBorderColor = MaterialTheme.colorScheme.secondary
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 2.dp,
                                color = if (state.isVideoPaused) pausedBorderColor.copy(alpha = 0.85f) else PixelRecordBrightRed.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(28.dp)
                            )
                    )
                }

                // Mode-switch transition veil + centered mode badge animation
                if (modeTransitionVeilAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = modeTransitionVeilAlpha))
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = isModeTransitionActive,
                    enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.86f),
                    exit = fadeOut(tween(220)) + scaleOut(targetScale = 1.06f),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Surface(
                        color = Color(0xCC1E2025),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.border(
                            1.dp,
                            PixelAccentLavender.copy(alpha = 0.45f),
                            RoundedCornerShape(24.dp)
                        )
                    ) {
                        Text(
                            text = state.selectedMode.label,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                        )
                    }
                }

                if (state.countdownRemainingSec > 0) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${state.countdownRemainingSec}",
                            color = Color.White,
                            fontSize = 96.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (state.shutterFlashAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = state.shutterFlashAlpha))
                    )
                }

                // Floating f-stop Bokeh Intensity Pill when Portrait mode is active
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.selectedMode == CameraMode.PORTRAIT && !state.isZoomSliderExpanded,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 62.dp, start = 24.dp, end = 24.dp)
                ) {
                    val cs = MaterialTheme.colorScheme
                    val fStopVal = (5.6f - state.settings.portraitBlurStrength.coerceIn(0.15f, 1f) * 4.2f).coerceIn(1.4f, 5.6f)
                    Surface(
                        color = cs.surfaceContainer.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .border(1.dp, cs.primary.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            .testTag("portrait_bokeh_slider_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BlurOn,
                                contentDescription = "Portrait depth blur",
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "f/%.1f", fStopVal),
                                color = cs.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Slider(
                                value = state.settings.portraitBlurStrength,
                                onValueChange = { viewModel.updatePortraitBlurStrength(it) },
                                valueRange = 0.15f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = cs.primary,
                                    activeTrackColor = cs.primary,
                                    inactiveTrackColor = cs.onSurface.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(28.dp)
                            )
                        }
                    }
                }

                // Floating Zoom Pill Bar anchored near the bottom of the viewfinder
                PixelZoomPillBar(
                    currentZoom = state.currentZoomRatio,
                    isExpandedSlider = state.isZoomSliderExpanded,
                    onSelectZoom = { z ->
                        val unzoomedSnap = if (state.currentZoomRatio <= 1.05f && z > 1.05f) {
                            runCatching { previewViewRef.bitmap }.getOrNull()
                        } else {
                            null
                        }
                        viewModel.setZoomRatio(zoom = z, unzoomedSnapshot = unzoomedSnap)
                    },
                    onToggleExpandSlider = { viewModel.toggleZoomSliderExpanded(!state.isZoomSliderExpanded) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                )
            }

            // 3. Lower Control Console:
            //    - When in Pro Photo (`PRO_PHOTO`) or Pro Video (`PRO_VIDEO`) mode, show the compact 6-column Pro HUD
            //      and collapse the bottom control bar into the top-bar dropdown right after HDR to maximize viewfinder space.
            val isProModeActive = state.selectedMode.isProMode
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PixelBlack)
                    .padding(top = if (isProModeActive) 2.dp else 4.dp, bottom = if (isProModeActive) 4.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = isProModeActive,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    ProModeInlineHud(
                        proState = state.proManual,
                        customProStyles = state.customProStyles,
                        isVideoMode = state.topCategory == TopLevelCategory.VIDEO,
                        onSelectTab = viewModel::selectProTab,
                        onUpdatePro = viewModel::updateProManualState,
                        onSaveProStyle = viewModel::saveCurrentProConfigAsCustomStyle,
                        onApplyCustomProStyle = viewModel::applyCustomProStyle,
                        onDeleteCustomProStyle = viewModel::deleteCustomProStyle,
                        onResetAll = viewModel::resetAllProParameters
                    )
                }

                Spacer(modifier = Modifier.height(if (isProModeActive) 3.dp else 6.dp))

                // Centered Animated Horizontal Mode Carousel (`Portrait`, `Photo`, `Pro`, `Night`, `Panorama`, `More` / `Video`, `Pro Video`, `Slow Mo`, `Time Lapse`, `Night Video`)
                PixelModeCarousel(
                    topCategory = state.topCategory,
                    selectedMode = state.selectedMode,
                    isMoreMenuOpen = state.isMoreModesMenuOpen,
                    enabled = !state.isRecordingVideo,
                    onSelectMode = { mode -> viewModel.selectCameraMode(mode) },
                    onMoreClick = { viewModel.toggleMoreModesMenu() }
                )

                Spacer(modifier = Modifier.height(if (isProModeActive) 6.dp else 10.dp))

                // Shutter Row: Left Gallery Preview (or Capture Photo during Video), Center Dynamic Shutter, Right Camera Flip (or Pause/Resume during Video)
                PixelShutterActionRow(
                    state = state,
                    fallbackThumbnail = syntheticPreviewBitmap,
                    isCompactProLayout = isProModeActive,
                    onOpenGallery = { viewModel.openGalleryViewer(true) },
                    onOpenExternalGooglePhotos = { viewModel.openMediaInGooglePhotosOrGallery() },
                    onShutterClick = {
                        viewModel.onShutterClicked(
                            previewBitmapProvider = {
                                runCatching { previewViewRef.bitmap }.getOrNull() ?: syntheticPreviewBitmap
                            }
                        )
                    },
                    onCapturePhotoDuringVideo = {
                        viewModel.capturePhotoDuringVideo {
                            runCatching { previewViewRef.bitmap }.getOrNull() ?: syntheticPreviewBitmap
                        }
                    },
                    onTogglePauseVideo = { viewModel.togglePauseVideoRecording() },
                    onFlipCamera = { viewModel.switchFrontBackCamera() }
                )

                // In Pro Photo / Pro Video mode, the bottom row is collapsed into the top dropdown right after HDR.
                if (!isProModeActive) {
                    Spacer(modifier = Modifier.height(10.dp))

                    // Bottom-most Bar: Left M3 Expressive Quick Settings Button, Center Photo/Video Switcher Pill, Right Film & Digicam Styles / Astro Frames / Video Steady Button
                    PixelBottomControlBar(
                        state = state,
                        onToggleQuickSettings = { viewModel.toggleQuickSettingsSheet() },
                        onSelectTopCategory = { cat -> viewModel.selectTopCategory(cat) },
                        onRightActionButtonClick = {
                            when {
                                state.topCategory == TopLevelCategory.VIDEO -> {
                                    viewModel.toggleStabilizationPopup()
                                }
                                state.selectedMode == CameraMode.ASTROPHOTOGRAPHY -> {
                                    val nextStack = when (state.settings.valastroStackCount) {
                                        8 -> 16
                                        16 -> 32
                                        32 -> 64
                                        64 -> 100
                                        100 -> 150
                                        150 -> 200
                                        else -> 8
                                    }
                                    viewModel.updateSettings { it.copy(valastroStackCount = nextStack) }
                                    viewModel.showStatusToast("Astrophotography stack: $nextStack exposures")
                                }
                                else -> {
                                    viewModel.toggleFilmStylesSheet()
                                }
                            }
                        }
                    )
                }
            }
        }

        // Status Toast Pill at top of screen
        AnimatedVisibility(
            visible = state.statusToastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp)
        ) {
            Surface(
                color = Color(0xEE282A30),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
            ) {
                Text(
                    text = state.statusToastMessage.orEmpty(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Slide-up OG Film, Digital Camera & Custom Pro Styles Sheet
        AnimatedVisibility(
            visible = state.isFilmStylesSheetOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FilmStylesPopupSheet(
                proState = state.proManual,
                customProStyles = state.customProStyles,
                onSelectStyle = { style -> viewModel.selectFilmStyle(style) },
                onSaveCurrentProConfig = viewModel::saveCurrentProConfigAsCustomStyle,
                onApplyCustomProStyle = viewModel::applyCustomProStyle,
                onDeleteCustomProStyle = viewModel::deleteCustomProStyle,
                onOpenSettingsForExportImport = { viewModel.openFullSettingsScreen(true) },
                onDismiss = { viewModel.toggleFilmStylesSheet(false) }
            )
        }

        // Slide-up Material 3 Expressive Quick Settings Sheet
        AnimatedVisibility(
            visible = state.isQuickSettingsSheetOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            QuickSettingsSheet(
                topCategory = state.topCategory,
                settings = state.settings,
                onUpdateSettings = viewModel::updateSettings,
                onOpenFullSettings = { viewModel.openFullSettingsScreen(true) },
                onClose = { viewModel.closeQuickSettingsSheet() }
            )
        }

        // Slide-up Material 3 Expressive More Modes Popup Drawer (Astrophotography, Action Pan, Long Exposure, Add Me)
        AnimatedVisibility(
            visible = state.isMoreModesMenuOpen,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + scaleIn(initialScale = 0.9f) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + scaleOut(targetScale = 0.9f) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 140.dp)
        ) {
            MoreModesPopupDrawer(
                selectedMode = state.selectedMode,
                onSelectMode = { mode -> viewModel.selectCameraMode(mode) },
                onDismiss = { viewModel.toggleMoreModesMenu(false) }
            )
        }

        // Video Super Steady / Stabilization Popup
        AnimatedVisibility(
            visible = state.isStabilizationPopupOpen,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp)
        ) {
            StabilizationPopupCard(
                selectedMode = state.settings.videoStabilization,
                onSelectMode = { mode ->
                    viewModel.updateSettings { it.copy(videoStabilization = mode) }
                    viewModel.toggleStabilizationPopup()
                    viewModel.showStatusToast("Video Stabilization: ${mode.label}")
                },
                onDismiss = { viewModel.toggleStabilizationPopup() }
            )
        }
    }
}
}

@Composable
private fun PixelTopStatusBar(
    state: CameraUiState,
    onToggleResolution: () -> Unit,
    onToggleVideoFps: () -> Unit,
    onCycleSlowMoSpeed: () -> Unit,
    onCycleTimeLapseSpeed: () -> Unit,
    onToggleVideoHdr: () -> Unit,
    onToggleRecordSound: () -> Unit,
    onToggleSpeechEnhancement: () -> Unit,
    onToggleRaw: () -> Unit,
    onOpenInfoOrTeleprompter: () -> Unit,
    onToggleQuickSettings: () -> Unit,
    onSelectTopCategory: (TopLevelCategory) -> Unit,
    onOpenStylesOrSteady: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val compactVideoControls = state.isRecordingVideo || state.selectedMode.isProMode

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
        ) {
            if (state.topCategory == TopLevelCategory.VIDEO) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(cs.onSurface)
                        .clickable(enabled = !state.isRecordingVideo) { onToggleResolution() }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag("top_video_res_badge")
                ) {
                    Text(
                        text = state.settings.videoResolution.badge,
                        color = cs.surface,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                val isSlowMoOrTimeLapse = state.selectedMode == CameraMode.SLOW_MO || state.selectedMode == CameraMode.TIME_LAPSE
                val fpsBadgeLabel = when (state.selectedMode) {
                    CameraMode.SLOW_MO -> state.slowMoSpeed.badge
                    CameraMode.TIME_LAPSE -> state.timeLapseSpeed.badge
                    CameraMode.CINEMATIC_BLUR -> "24p"
                    else -> when (state.settings.videoFps) {
                        VideoFps.AUTO -> "Auto"
                        else -> "${state.settings.videoFps.fps}p"
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSlowMoOrTimeLapse) cs.primaryContainer else cs.surfaceContainerHigh)
                        .border(
                            1.dp,
                            if (isSlowMoOrTimeLapse) cs.primary else cs.outlineVariant.copy(alpha = 0.65f),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable(
                            enabled = !state.isRecordingVideo && state.selectedMode != CameraMode.CINEMATIC_BLUR
                        ) {
                            when (state.selectedMode) {
                                CameraMode.SLOW_MO -> onCycleSlowMoSpeed()
                                CameraMode.TIME_LAPSE -> onCycleTimeLapseSpeed()
                                else -> onToggleVideoFps()
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag("top_video_fps_badge")
                ) {
                    Text(
                        text = fpsBadgeLabel,
                        color = if (isSlowMoOrTimeLapse) cs.onPrimaryContainer else cs.onSurface,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (state.settings.videoHdr10BitEnabled) cs.primary else cs.surfaceContainer
                        )
                        .border(
                            1.dp,
                            if (state.settings.videoHdr10BitEnabled) cs.primary else cs.outlineVariant,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable(enabled = !state.isRecordingVideo) { onToggleVideoHdr() }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag("top_video_hdr_badge")
                ) {
                    Text(
                        text = if (state.settings.videoHdr10BitEnabled) "HDR10" else "HDR",
                        color = if (state.settings.videoHdr10BitEnabled) cs.onPrimary else cs.onSurface,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Collapsed bottom-bar controls dropdown right after HDR — ONLY in Pro Video
                if (state.selectedMode.isProMode) {
                    ProTopCollapsedBottomBarDropdown(
                        state = state,
                        onToggleQuickSettings = onToggleQuickSettings,
                        onSelectTopCategory = onSelectTopCategory,
                        onOpenStylesOrSteady = onOpenStylesOrSteady
                    )
                }

                // Record Sound ON/OFF Button
                val isSoundOn = state.settings.recordVideoAudioEnabled
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSoundOn) cs.primary else PixelRecordBrightRed.copy(alpha = 0.9f)
                        )
                        .clickable { onToggleRecordSound() }
                        .padding(horizontal = if (compactVideoControls) 6.dp else 8.dp, vertical = 4.dp)
                        .testTag("video_record_sound_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isSoundOn) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = if (isSoundOn) "Record Sound On" else "Record Sound Off",
                        tint = if (isSoundOn) cs.onPrimary else Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = when {
                            compactVideoControls && isSoundOn -> "On"
                            compactVideoControls && !isSoundOn -> "Off"
                            isSoundOn -> "Sound"
                            else -> "Muted"
                        },
                        color = if (isSoundOn) cs.onPrimary else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                IconButton(
                    onClick = onToggleSpeechEnhancement,
                    modifier = Modifier
                        .size(26.dp)
                        .testTag("speech_enhancement_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = "Speech enhancement",
                        tint = if (state.settings.speechEnhancementEnabled) cs.primary else cs.onSurface.copy(alpha = 0.8f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (state.settings.rawPlusJpegEnabled) cs.primary else cs.onSurface)
                        .clickable { onToggleRaw() }
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("top_raw_badge")
                ) {
                    Text(
                        text = if (state.settings.rawPlusJpegEnabled) "RAW+HDR" else "HDR+",
                        color = if (state.settings.rawPlusJpegEnabled) cs.onPrimary else cs.surface,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Collapsed bottom-bar controls dropdown right after HDR+ — ONLY in Pro Photo
                if (state.selectedMode.isProMode) {
                    ProTopCollapsedBottomBarDropdown(
                        state = state,
                        onToggleQuickSettings = onToggleQuickSettings,
                        onSelectTopCategory = onSelectTopCategory,
                        onOpenStylesOrSteady = onOpenStylesOrSteady
                    )
                }

                // Active Film/Digicam or Custom Pro Style Badge (Unified Tonal Spot)
                val activeCustomStyle = state.customProStyles.firstOrNull {
                    it.id == state.proManual.activeCustomStyleId
                }
                if (activeCustomStyle != null || state.proManual.filmStyle != CameraFilmStyle.STANDARD) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(cs.primaryContainer.copy(alpha = 0.78f))
                            .border(1.dp, cs.primary, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("top_active_style_badge")
                    ) {
                        Text(
                            text = if (activeCustomStyle != null) {
                                "PRO: ${activeCustomStyle.name}"
                            } else {
                                "${state.proManual.filmStyle.categoryTag}: ${state.proManual.filmStyle.label}"
                            },
                            color = cs.onPrimaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Separate badge for Astrophotography vs Night Mode + Multi-Frame Photo Stack Badge (up to 200)
                if (state.selectedMode == CameraMode.ASTROPHOTOGRAPHY) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(cs.surfaceContainerHigh)
                            .clickable { onToggleQuickSettings() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("top_astro_stack_badge")
                    ) {
                        Text(
                            text = "✦ Astro (${state.settings.valastroStackCount}x)",
                            color = cs.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    if (state.selectedMode == CameraMode.NIGHT_SIGHT) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.surfaceContainerHigh)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "☾ Night Mode",
                                color = cs.primary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (state.settings.photoStackCount > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.primaryContainer.copy(alpha = 0.85f))
                                .border(1.dp, cs.primary, RoundedCornerShape(10.dp))
                                .clickable { onToggleQuickSettings() }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("top_photo_stack_badge")
                        ) {
                            Text(
                                text = "⊞ Stack ${state.settings.photoStackCount}x",
                                color = cs.onPrimaryContainer,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        if (state.isRecordingVideo) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (state.isVideoPaused) cs.secondaryContainer else PixelRecordBrightRed)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .testTag("top_recording_timer_pill")
            ) {
                if (state.isVideoPaused) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = "Recording Paused",
                        tint = cs.onSecondaryContainer,
                        modifier = Modifier.size(11.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                val mins = state.recordingDurationSec / 60
                val secs = state.recordingDurationSec % 60
                val timerText = if (state.selectedMode == CameraMode.TIME_LAPSE) {
                    val clipSec = (state.timeLapseCapturedFrames / 30).coerceAtLeast(0)
                    val cMins = clipSec / 60
                    val cSecs = clipSec % 60
                    String.format(Locale.US, "%02d:%02d → %02d:%02d", mins, secs, cMins, cSecs)
                } else {
                    String.format(Locale.US, "%02d:%02d", mins, secs)
                }
                Text(
                    text = timerText,
                    color = if (state.isVideoPaused) cs.onSecondaryContainer else Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (state.topCategory == TopLevelCategory.VIDEO) {
                val isSoundOn = state.settings.recordVideoAudioEnabled
                Box(
                    modifier = Modifier
                        .width(if (compactVideoControls) 22.dp else 30.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(
                                if (!isSoundOn) 0.05f
                                else if (state.isVideoPaused) 0.12f
                                else state.audioMicLevel.coerceIn(0.2f, 1f)
                            )
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isSoundOn) cs.primary else PixelRecordBrightRed)
                    )
                }
            }

            IconButton(
                onClick = onOpenInfoOrTeleprompter,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("top_info_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Camera settings",
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/**
 * Compact Material 3 Tonal Spot dropdown placed in the top bar right after the HDR button
 * ONLY when in Pro Photo or Pro Video mode. Houses the collapsed bottom row controls:
 * - Photo / Video switcher pill
 * - Quick Settings
 * - Film & Pro Styles (Pro Photo) / Video Stabilization (Pro Video)
 */
@Composable
private fun ProTopCollapsedBottomBarDropdown(
    state: CameraUiState,
    onToggleQuickSettings: () -> Unit,
    onSelectTopCategory: (TopLevelCategory) -> Unit,
    onOpenStylesOrSteady: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    val hasActiveStyle = state.proManual.filmStyle != CameraFilmStyle.STANDARD ||
        state.proManual.activeCustomStyleId != null
    val isVideoSteadyActive = state.topCategory == TopLevelCategory.VIDEO &&
        state.settings.videoStabilization == VideoStabilizationMode.ACTIVE
    val hasCustomQuickSetting = state.settings.rawPlusJpegEnabled ||
        state.settings.photoStackCount > 1 ||
        state.settings.timerMode.seconds > 0 ||
        !state.settings.recordVideoAudioEnabled
    val isHighlighted = expanded || state.isQuickSettingsSheetOpen || state.isFilmStylesSheetOpen ||
        hasActiveStyle || isVideoSteadyActive || hasCustomQuickSetting

    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (expanded) cs.primary else if (isHighlighted) cs.primaryContainer else cs.surfaceContainerHigh)
                .border(
                    width = 1.dp,
                    color = if (isHighlighted) cs.primary else cs.outlineVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable { expanded = !expanded }
                .padding(horizontal = 6.dp, vertical = 3.dp)
                .testTag("pro_top_controls_dropdown_button")
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Pro tools, Photo/Video switch, Settings & Styles",
                tint = if (expanded) cs.onPrimary else if (isHighlighted) cs.onPrimaryContainer else cs.onSurface,
                modifier = Modifier.size(13.dp)
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (expanded) cs.onPrimary else if (isHighlighted) cs.onPrimaryContainer else cs.onSurface,
                modifier = Modifier.size(14.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = cs.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .testTag("pro_top_controls_dropdown_menu")
        ) {
            // 1. Collapsed Photo / Video Switcher Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.surfaceContainerHigh)
                    .padding(4.dp)
            ) {
                val isPhoto = state.topCategory == TopLevelCategory.PHOTO
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isPhoto) cs.primary else Color.Transparent)
                        .clickable {
                            expanded = false
                            onSelectTopCategory(TopLevelCategory.PHOTO)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("pro_dropdown_switch_photo")
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "Photo Modes",
                        tint = if (isPhoto) cs.onPrimary else cs.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Photo",
                        color = if (isPhoto) cs.onPrimary else cs.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!isPhoto) cs.primary else Color.Transparent)
                        .clickable {
                            expanded = false
                            onSelectTopCategory(TopLevelCategory.VIDEO)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("pro_dropdown_switch_video")
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Video Modes",
                        tint = if (!isPhoto) cs.onPrimary else cs.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Video",
                        color = if (!isPhoto) cs.onPrimary else cs.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HorizontalDivider(
                color = cs.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(vertical = 2.dp)
            )

            // 2. Quick Settings
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Quick Settings",
                        color = cs.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = if (hasCustomQuickSetting) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (hasCustomQuickSetting) {
                    {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(cs.primary)
                        )
                    }
                } else null,
                onClick = {
                    expanded = false
                    onToggleQuickSettings()
                },
                modifier = Modifier.testTag("pro_dropdown_quick_settings")
            )

            // 3. Film & Pro Styles (Pro Photo) OR Video Stabilization (Pro Video)
            val isVideo = state.topCategory == TopLevelCategory.VIDEO
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isVideo) "Video Stabilization" else "Styles",
                        color = cs.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isVideo) Icons.Default.Tune else Icons.Default.Palette,
                        contentDescription = null,
                        tint = if ((isVideo && isVideoSteadyActive) || (!isVideo && hasActiveStyle)) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if ((isVideo && isVideoSteadyActive) || (!isVideo && hasActiveStyle)) {
                    {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(cs.primary)
                        )
                    }
                } else null,
                onClick = {
                    expanded = false
                    onOpenStylesOrSteady()
                },
                modifier = Modifier.testTag("pro_dropdown_styles_or_steady")
            )
        }
    }
}

@Composable
private fun PixelZoomPillBar(
    currentZoom: Float,
    isExpandedSlider: Boolean,
    onSelectZoom: (Float) -> Unit,
    onToggleExpandSlider: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        if (isExpandedSlider) {
            Surface(
                color = cs.surfaceContainer.copy(alpha = 0.85f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .width(260.dp)
                    .padding(bottom = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1fx Super Res Zoom", currentZoom),
                        color = cs.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = currentZoom,
                        onValueChange = onSelectZoom,
                        valueRange = 0.5f..30.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = cs.onPrimaryContainer,
                            activeTrackColor = cs.primary
                        ),
                        modifier = Modifier.height(26.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(cs.surfaceContainer.copy(alpha = 0.72f))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("zoom_pill_bar")
            ) {
                PHOTO_ZOOM_STOPS.forEach { stop ->
                    val isSelected = when (stop) {
                        0.5f -> currentZoom < 0.85f
                        1.0f -> currentZoom in 0.85f..1.65f
                        2.0f -> currentZoom in 1.66f..3.8f
                        5.0f -> currentZoom in 3.81f..8.5f
                        else -> currentZoom > 8.5f
                    }

                    val labelText = when {
                        isSelected && stop >= 10f && currentZoom > 10.2f ->
                            String.format(Locale.US, "%.1fx", currentZoom)
                        isSelected -> {
                            if (stop == 0.5f) ".5x"
                            else if (stop == 1.0f) "1x"
                            else "${stop.toInt()}x"
                        }
                        else -> {
                            if (stop == 0.5f) ".5"
                            else "${stop.toInt()}"
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(if (isSelected) 36.dp else 30.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) cs.primary else Color.Transparent)
                            .clickable { onSelectZoom(stop) }
                            .testTag("zoom_stop_${stop}")
                    ) {
                        Text(
                            text = labelText,
                            color = if (isSelected) cs.onPrimary else Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (currentZoom >= 2.0f || isExpandedSlider) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isExpandedSlider) cs.primary else cs.surfaceContainerHigh.copy(alpha = 0.85f))
                        .clickable { onToggleExpandSlider() }
                        .testTag("zoom_fine_slider_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = "Fine Zoom Slider",
                        tint = if (isExpandedSlider) cs.onPrimary else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PixelShutterActionRow(
    state: CameraUiState,
    fallbackThumbnail: Bitmap,
    isCompactProLayout: Boolean = false,
    onOpenGallery: () -> Unit,
    onOpenExternalGooglePhotos: () -> Unit,
    onShutterClick: () -> Unit,
    onCapturePhotoDuringVideo: () -> Unit,
    onTogglePauseVideo: () -> Unit,
    onFlipCamera: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var flipRotation by remember { mutableFloatStateOf(0f) }
    val animatedRotation by animateFloatAsState(targetValue = flipRotation, label = "flipRotation")
    val sideButtonSize = if (isCompactProLayout) 48.dp else 54.dp
    val shutterOuterSize = if (isCompactProLayout) 68.dp else 80.dp
    val shutterInnerSize = if (isCompactProLayout) 56.dp else 66.dp
    val isVideoRecording = state.topCategory == TopLevelCategory.VIDEO && state.isRecordingVideo

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isVideoRecording) {
            // Left while recording Video: Capture Still Photo Snapshot Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(sideButtonSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.surfaceContainerHigh)
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .clickable { onCapturePhotoDuringVideo() }
                    .testTag("video_capture_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = "Capture photo during video",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        } else {
            val latestMedia = state.capturedMediaList.firstOrNull()
            Box(
                modifier = Modifier
                    .size(sideButtonSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PixelSurfaceContainer)
                    .border(1.5.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(16.dp))
                    .combinedClickable(
                        onClick = { onOpenExternalGooglePhotos() },
                        onLongClick = { onOpenExternalGooglePhotos() }
                    )
                    .testTag("gallery_thumbnail_button"),
                contentAlignment = Alignment.Center
            ) {
                if (latestMedia != null) {
                    AsyncImage(
                        model = File(latestMedia.thumbnailPath),
                        contentDescription = "Open Gallery",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (latestMedia.isVideo) {
                        Icon(
                            imageVector = Icons.Default.PlayCircleFilled,
                            contentDescription = "Play recorded video",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (latestMedia.isRawDng) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .background(cs.primary, RoundedCornerShape(topStart = 6.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "RAW",
                                color = cs.onPrimary,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else {
                    Image(
                        bitmap = fallbackThumbnail.asImageBitmap(),
                        contentDescription = "Gallery preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Center: Pixel Shutter / Video Record-Stop Button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(shutterOuterSize)
                .clip(CircleShape)
                .clickable { onShutterClick() }
                .testTag("shutter_button")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = if (isVideoRecording) PixelRecordBrightRed.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.35f),
                    radius = size.minDimension / 2f
                )
                drawCircle(
                    color = Color.Black,
                    radius = (size.minDimension / 2f) - 4.dp.toPx()
                )
            }

            if (state.astroState.isCapturing) {
                val progress = (state.astroState.currentFrame.toFloat() /
                    state.astroState.totalFrames.coerceAtLeast(1)).coerceIn(0.08f, 1f)
                CircularProgressIndicator(
                    progress = { progress },
                    color = cs.primary,
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(shutterOuterSize - 6.dp)
                )
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = "Stop Astrophotography",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            } else if (state.panoramaState.isSweeping) {
                CircularProgressIndicator(
                    progress = { state.panoramaState.progressFraction.coerceIn(0.15f, 1f) },
                    color = cs.primary,
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(shutterOuterSize - 6.dp)
                )
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Finish and Stitch Panorama",
                    tint = cs.primary,
                    modifier = Modifier.size(28.dp)
                )
            } else if (isVideoRecording) {
                Box(
                    modifier = Modifier
                        .size(if (isCompactProLayout) 26.dp else 30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(PixelRecordBrightRed)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(shutterInnerSize)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    if (state.topCategory == TopLevelCategory.VIDEO) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(if (isCompactProLayout) 28.dp else 32.dp)
                                .clip(CircleShape)
                                .background(PixelRecordBrightRed)
                        ) {
                            when (state.selectedMode) {
                                CameraMode.VIDEO_NIGHT_SIGHT -> Icon(
                                    imageVector = Icons.Default.NightlightRound,
                                    contentDescription = "Night Video",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .rotate(-25f)
                                )
                                CameraMode.PRO_VIDEO -> Text(
                                    text = "PRO",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                else -> Unit
                            }
                        }
                    } else {
                        when (state.selectedMode) {
                            CameraMode.ASTROPHOTOGRAPHY -> {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Astrophotography Shutter",
                                    tint = Color(0xFF1C1D21),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            CameraMode.PANORAMA -> {
                                Icon(
                                    imageVector = Icons.Default.PanoramaHorizontal,
                                    contentDescription = "Panorama Shutter",
                                    tint = Color(0xFF1C1D21),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            CameraMode.NIGHT_SIGHT -> {
                                Icon(
                                    imageVector = Icons.Default.NightlightRound,
                                    contentDescription = "Night Mode Shutter",
                                    tint = Color(0xFF1C1D21),
                                    modifier = Modifier
                                        .size(24.dp)
                                        .rotate(-25f)
                                )
                            }
                            CameraMode.PORTRAIT -> {
                                Icon(
                                    imageVector = Icons.Default.Face,
                                    contentDescription = "Portrait Shutter",
                                    tint = Color(0xFF1C1D21),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }

        if (isVideoRecording) {
            // Right while recording Video: Pause / Resume Video Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(sideButtonSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (state.isVideoPaused) cs.primary else PixelSurfaceVariant)
                    .border(
                        width = 1.5.dp,
                        color = if (state.isVideoPaused) cs.onPrimaryContainer else Color.White.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onTogglePauseVideo() }
                    .testTag("video_pause_resume_button")
            ) {
                Icon(
                    imageVector = if (state.isVideoPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (state.isVideoPaused) "Resume video recording" else "Pause video recording",
                    tint = if (state.isVideoPaused) cs.onPrimary else Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        } else {
            // Right: Rounded-square Camera Flip Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(sideButtonSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PixelSurfaceVariant)
                    .clickable {
                        flipRotation += 180f
                        onFlipCamera()
                    }
                    .testTag("flip_camera_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Cached,
                    contentDescription = "Switch front/rear camera",
                    tint = Color.White,
                    modifier = Modifier
                        .size(26.dp)
                        .rotate(animatedRotation)
                )
            }
        }
    }
}

/**
 * Centered Horizontal Mode Carousel with Custom `Pro` Photo Mode, Full-Text `Panorama`, & `Pro Video` Mode:
 * - Photo Category: `Portrait`, `Photo`, `Pro`, `Night`, `Panorama`, and `More` (`Astrophotography`, `Macro Focus`, `Photo Sphere`, `Action Pan`, `Long Exposure`, `Add Me`)
 * - Video Category: `Video`, `Pro Video`, `Cinematic`, `Slow Mo`, `Time Lapse`, `Night Video`
 */
@Composable
private fun PixelModeCarousel(
    topCategory: TopLevelCategory,
    selectedMode: CameraMode,
    isMoreMenuOpen: Boolean,
    enabled: Boolean = true,
    onSelectMode: (CameraMode) -> Unit,
    onMoreClick: () -> Unit
) {
    val visibleModes = remember(topCategory, selectedMode) {
        if (topCategory == TopLevelCategory.PHOTO) {
            val base = listOf(
                CameraMode.PORTRAIT,
                CameraMode.PHOTO,
                CameraMode.PRO_PHOTO,
                CameraMode.NIGHT_SIGHT,
                CameraMode.PANORAMA
            )
            if (selectedMode.isInMoreMenu && selectedMode.category == TopLevelCategory.PHOTO) {
                base + selectedMode
            } else {
                base
            }
        } else {
            listOf(
                CameraMode.VIDEO,
                CameraMode.PRO_VIDEO,
                CameraMode.CINEMATIC_BLUR,
                CameraMode.SLOW_MO,
                CameraMode.TIME_LAPSE,
                CameraMode.VIDEO_NIGHT_SIGHT
            )
        }
    }

    val itemBounds = remember(topCategory, visibleModes.size) {
        mutableStateMapOf<String, Pair<Float, Float>>()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .testTag("camera_mode_carousel"),
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val selectedKey = selectedMode.id
        val selectedBound = itemBounds[selectedKey]

        val targetOffsetPx = if (selectedBound != null) {
            val (itemLeft, itemWidth) = selectedBound
            (containerWidthPx / 2f) - (itemLeft + itemWidth / 2f)
        } else {
            0f
        }

        val animatedOffsetPx by animateFloatAsState(
            targetValue = targetOffsetPx,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "carouselCenterOffset"
        )

        // Unbounded wrapContentWidth guarantees every mode pill (including "Panorama" and "More")
        // measures at its full natural text width without ever truncating or clipping!
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .wrapContentWidth(unbounded = true, align = Alignment.Start)
                .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) }
        ) {
            visibleModes.forEach { mode ->
                val isSelected = mode == selectedMode
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) PixelActivePillWhite else Color.Transparent,
                    animationSpec = tween(220),
                    label = "modePillBg_${mode.id}"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color(0xFF141518) else Color.White.copy(alpha = 0.88f),
                    animationSpec = tween(220),
                    label = "modePillText_${mode.id}"
                )
                val chipScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.05f else 0.98f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "modePillScale_${mode.id}"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            itemBounds[mode.id] = coords.positionInParent().x to coords.size.width.toFloat()
                        }
                        .graphicsLayer {
                            scaleX = chipScale
                            scaleY = chipScale
                        }
                        .clip(RoundedCornerShape(20.dp))
                        .background(pillColor)
                        .clickable(enabled = enabled) { onSelectMode(mode) }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                        .testTag("mode_chip_${mode.id}")
                ) {
                    Text(
                        text = mode.label,
                        color = textColor,
                        fontSize = if (mode.isProMode && isSelected) 14.sp else 13.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            // Material 3 Expressive "More" Button (houses Astrophotography, Macro Focus, Photo Sphere, Action Pan, Long Exposure, Add Me)
            if (topCategory == TopLevelCategory.PHOTO) {
                val cs = MaterialTheme.colorScheme
                val isMoreSelected = selectedMode.isInMoreMenu
                val moreCorner by animateDpAsState(
                    targetValue = if (isMoreMenuOpen) 14.dp else 22.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "moreCorner"
                )
                val moreScale by animateFloatAsState(
                    targetValue = if (isMoreMenuOpen) 1.08f else 1.0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "moreScale"
                )
                val moreBg by animateColorAsState(
                    targetValue = when {
                        isMoreMenuOpen -> cs.primary
                        isMoreSelected -> cs.primaryContainer
                        else -> cs.surfaceContainerHigh
                    },
                    animationSpec = tween(200),
                    label = "morePillBg"
                )
                val moreText by animateColorAsState(
                    targetValue = when {
                        isMoreMenuOpen -> cs.onPrimary
                        isMoreSelected -> cs.onPrimaryContainer
                        else -> cs.primary
                    },
                    animationSpec = tween(200),
                    label = "morePillText"
                )

                Surface(
                    color = moreBg,
                    shape = RoundedCornerShape(moreCorner),
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            itemBounds["more"] = coords.positionInParent().x to coords.size.width.toFloat()
                        }
                        .graphicsLayer {
                            scaleX = moreScale
                            scaleY = moreScale
                        }
                        .border(
                            width = 1.5.dp,
                            color = if (isMoreMenuOpen || isMoreSelected) cs.primary else cs.primary.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(moreCorner)
                        )
                        .clickable { onMoreClick() }
                        .testTag("mode_chip_more")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = "More camera modes",
                            tint = moreText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isMoreSelected) "More • ${selectedMode.label}" else "More",
                            color = moreText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Material 3 Expressive "More Modes" Bento Popup Drawer for all real extra modes:
 * - `Astrophotography` (multi-frame image stacking for starry skies — separate from standard Night Mode!)
 * - `Macro Focus` (2cm close-up Ultra-wide detail)
 * - `Photo Sphere` (360° spherical alignment capture)
 * - `Action Pan` (directional subject speed blur)
 * - `Long Exposure` (light trails & silky water)
 * - `Add Me` (two-shot AR group composite)
 */
@Composable
private fun MoreModesPopupDrawer(
    selectedMode: CameraMode,
    onSelectMode: (CameraMode) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val moreModes = remember {
        listOf(
            CameraMode.ASTROPHOTOGRAPHY,
            CameraMode.MACRO_FOCUS,
            CameraMode.PHOTO_SPHERE,
            CameraMode.ACTION_PAN,
            CameraMode.LONG_EXPOSURE,
            CameraMode.ADD_ME
        )
    }

    Surface(
        color = cs.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(cs.primary.copy(alpha = 0.65f), cs.secondary.copy(alpha = 0.25f))
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .testTag("more_modes_popup_drawer")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(cs.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            tint = cs.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "More Camera Modes (Astro, Macro, 360° & AR)",
                        color = cs.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainer)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss More modes",
                        tint = cs.onSurface,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // 3x2 Bento Grid for Astrophotography, Macro Focus, Photo Sphere, Action Pan, Long Exposure, Add Me
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                moreModes.chunked(2).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowModes.forEach { mode ->
                            val isSelected = mode == selectedMode
                            val icon = when (mode) {
                                CameraMode.ASTROPHOTOGRAPHY -> Icons.Default.AutoAwesome
                                CameraMode.MACRO_FOCUS -> Icons.Default.LocalFlorist
                                CameraMode.PHOTO_SPHERE -> Icons.Default.Language
                                CameraMode.ACTION_PAN -> Icons.Default.DirectionsRun
                                CameraMode.LONG_EXPOSURE -> Icons.Default.ShutterSpeed
                                CameraMode.ADD_ME -> Icons.Default.AddCircleOutline
                                else -> Icons.Default.BlurOn
                            }
                            val subtitleText = when (mode) {
                                CameraMode.ASTROPHOTOGRAPHY -> "Multi-frame stack"
                                CameraMode.MACRO_FOCUS -> "2cm close-up"
                                CameraMode.PHOTO_SPHERE -> "360° spherical"
                                CameraMode.ACTION_PAN -> "Motion speed blur"
                                CameraMode.LONG_EXPOSURE -> "Light trails"
                                CameraMode.ADD_ME -> "2-shot AR merge"
                                else -> "Pro mode"
                            }

                            Surface(
                                color = if (isSelected) cs.primary else cs.surfaceContainer,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        1.dp,
                                        if (isSelected) cs.onPrimaryContainer.copy(alpha = 0.6f) else cs.outlineVariant.copy(alpha = 0.35f),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .clickable {
                                        onSelectMode(mode)
                                        onDismiss()
                                    }
                                    .testTag("more_mode_popup_item_${mode.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) cs.onPrimary.copy(alpha = 0.16f) else cs.surface
                                            )
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = mode.label,
                                            tint = if (isSelected) cs.onPrimary else cs.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = mode.label,
                                            color = if (isSelected) cs.onPrimary else cs.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = subtitleText,
                                            color = if (isSelected) cs.onPrimary.copy(alpha = 0.78f) else cs.onSurfaceVariant,
                                            fontSize = 9.sp,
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
}

/**
 * Bottom-most Control Bar (Unified Material 3 Tonal Spot):
 * - Left: Material 3 Expressive Quick Settings Button
 * - Center: Master Photo / Video Switcher Pill
 * - Right: Film & Digital Camera Styles Button, or Astro Stack Frame Counter when in `Astrophotography` mode, or `Steady` when in Video mode.
 */
@Composable
private fun PixelBottomControlBar(
    state: CameraUiState,
    onToggleQuickSettings: () -> Unit,
    onSelectTopCategory: (TopLevelCategory) -> Unit,
    onRightActionButtonClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val settingsCorner by animateDpAsState(
            targetValue = if (state.isQuickSettingsSheetOpen) 16.dp else 24.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "quickSettingsCorner"
        )
        val settingsScale by animateFloatAsState(
            targetValue = if (state.isQuickSettingsSheetOpen) 1.08f else 1.0f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "quickSettingsScale"
        )
        val hasCustomQuickSetting = state.settings.rawPlusJpegEnabled ||
            state.settings.timerMode.seconds > 0 ||
            !state.settings.recordVideoAudioEnabled

        Surface(
            color = if (state.isQuickSettingsSheetOpen) cs.primary else cs.surfaceContainerHigh,
            shape = RoundedCornerShape(settingsCorner),
            tonalElevation = 8.dp,
            modifier = Modifier
                .height(48.dp)
                .graphicsLayer {
                    scaleX = settingsScale
                    scaleY = settingsScale
                }
                .border(
                    width = 1.5.dp,
                    color = when {
                        state.isQuickSettingsSheetOpen -> cs.onPrimaryContainer.copy(alpha = 0.65f)
                        hasCustomQuickSetting -> cs.primary.copy(alpha = 0.8f)
                        else -> cs.primary.copy(alpha = 0.4f)
                    },
                    shape = RoundedCornerShape(settingsCorner)
                )
                .clickable { onToggleQuickSettings() }
                .testTag("quick_settings_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Quick settings",
                    tint = if (state.isQuickSettingsSheetOpen) cs.onPrimary else cs.onSurface,
                    modifier = Modifier.size(20.dp)
                )
                if (hasCustomQuickSetting && !state.isQuickSettingsSheetOpen) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(cs.primary)
                    )
                }
            }
        }

        // Center: Master Photo / Video Switcher Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(cs.surfaceContainerHigh)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("photo_video_switcher_pill")
        ) {
            val isPhoto = state.topCategory == TopLevelCategory.PHOTO
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 48.dp, height = 40.dp)
                    .clip(CircleShape)
                    .background(if (isPhoto) cs.primary else Color.Transparent)
                    .clickable { onSelectTopCategory(TopLevelCategory.PHOTO) }
                    .testTag("switch_to_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = "Photo Modes",
                    tint = if (isPhoto) cs.onPrimary else cs.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 48.dp, height = 40.dp)
                    .clip(CircleShape)
                    .background(if (!isPhoto) cs.primary else Color.Transparent)
                    .clickable { onSelectTopCategory(TopLevelCategory.VIDEO) }
                    .testTag("switch_to_video_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = "Video Modes",
                    tint = if (!isPhoto) cs.onPrimary else cs.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Right: Astrophotography Stack Frame Button OR Film & Digicam Styles Button OR Video Steady Button
        if (state.selectedMode == CameraMode.ASTROPHOTOGRAPHY) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surfaceContainerHigh)
                    .border(1.dp, cs.primary.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                    .clickable { onRightActionButtonClick() }
                    .padding(horizontal = 14.dp)
                    .testTag("astro_stack_duration_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Astrophotography stack frames",
                    tint = cs.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${state.settings.valastroStackCount}x",
                    color = cs.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            val hasActiveStyle = state.proManual.filmStyle != CameraFilmStyle.STANDARD ||
                state.proManual.activeCustomStyleId != null
            val isVideoSteadyActive = state.topCategory == TopLevelCategory.VIDEO &&
                state.settings.videoStabilization == VideoStabilizationMode.ACTIVE
            val isRightHighlighted = state.isFilmStylesSheetOpen ||
                (hasActiveStyle && state.topCategory != TopLevelCategory.VIDEO) ||
                isVideoSteadyActive

            Surface(
                color = when {
                    state.isFilmStylesSheetOpen -> cs.primary
                    hasActiveStyle && state.topCategory != TopLevelCategory.VIDEO -> cs.primaryContainer
                    isVideoSteadyActive -> cs.primary
                    else -> cs.surfaceContainerHigh
                },
                shape = CircleShape,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .size(48.dp)
                    .border(
                        width = 1.5.dp,
                        color = if (isRightHighlighted) cs.primary else cs.primary.copy(alpha = 0.45f),
                        shape = CircleShape
                    )
                    .clickable { onRightActionButtonClick() }
                    .testTag("film_styles_or_steady_button")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val iconTint = when {
                        state.isFilmStylesSheetOpen || isVideoSteadyActive -> cs.onPrimary
                        hasActiveStyle && state.topCategory != TopLevelCategory.VIDEO -> cs.onPrimaryContainer
                        else -> cs.primary
                    }
                    Icon(
                        imageVector = if (state.topCategory == TopLevelCategory.VIDEO) Icons.Default.Tune else Icons.Default.Palette,
                        contentDescription = "Styles or Stabilization",
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExternalCaptureReviewOverlay(
    session: ExternalCaptureSession,
    onRetake: () -> Unit,
    onConfirmUpload: () -> Unit,
    onCancel: () -> Unit
) {
    val item = session.capturedItemForReview ?: return
    val cs = MaterialTheme.colorScheme

    Surface(
        color = PixelBlack,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("external_capture_review_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (item.isVideo) "Review Video for Upload" else "Review Photo for Upload",
                    color = cs.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(onClick = onCancel) {
                    Icon(Icons.Default.Close, contentDescription = "Cancel upload", tint = cs.onSurface)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(cs.surface),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = File(item.thumbnailPath),
                    contentDescription = "Captured preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                if (item.isVideo) {
                    Icon(
                        imageVector = Icons.Default.PlayCircleFilled,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onRetake,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.surfaceContainer,
                        contentColor = cs.onSurface
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("external_capture_retake_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retake", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onConfirmUpload,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("external_capture_confirm_button")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (item.isVideo) "Use Video" else "Use Photo",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
