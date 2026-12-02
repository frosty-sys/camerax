package com.example.camera

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.camera2.CameraMetadata
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CameraUiState(
    val topCategory: TopLevelCategory = TopLevelCategory.PHOTO,
    val selectedMode: CameraMode = CameraMode.PHOTO,
    val settings: CameraSettingsState = CameraSettingsState(),
    val proManual: ProManualState = ProManualState(),
    val customProStyles: List<CustomUserProStyle> = emptyList(),
    val isFilmStylesSheetOpen: Boolean = false,
    val availableLenses: List<DeviceCameraLens> = emptyList(),
    val activeLensFacing: Int = CameraMetadata.LENS_FACING_BACK,
    val activeLensId: String = "0",
    val activeOpticalLens: OpticalLensType = OpticalLensType.WIDE,
    val currentZoomRatio: Float = 1.0f,
    val isZoomSliderExpanded: Boolean = false,
    val isQuickSettingsSheetOpen: Boolean = false,
    val isMoreModesMenuOpen: Boolean = false,
    val isFullSettingsScreenOpen: Boolean = false,
    val isGalleryViewerOpen: Boolean = false,
    val isStabilizationPopupOpen: Boolean = false,
    val unzoomedPipSnapshotBitmap: Bitmap? = null,
    val isCapturingPhoto: Boolean = false,
    val shutterFlashAlpha: Float = 0f,
    val countdownRemainingSec: Int = 0,
    val isRecordingVideo: Boolean = false,
    val isVideoPaused: Boolean = false,
    val recordingDurationSec: Int = 0,
    val audioMicLevel: Float = 0.35f,
    val isCompactProLiveOpen: Boolean = false,
    val horizonRollDegrees: Float = 0f,
    val horizonPitchDegrees: Float = 0f,
    val isDeviceSteadyForAstro: Boolean = true,
    val astroState: AstrophotographyState = AstrophotographyState(),
    val panoramaState: PanoramaSweepState = PanoramaSweepState(),
    val photoSphereState: PhotoSphereState = PhotoSphereState(),
    val addMeState: AddMeCompositeState = AddMeCompositeState(),
    val slowMoSpeed: SlowMoSpeed = SlowMoSpeed.QUARTER_4X,
    val timeLapseSpeed: TimeLapseSpeed = TimeLapseSpeed.X10,
    val timeLapseCapturedFrames: Int = 0,
    val focusTapPoint: Offset? = null,
    val isFocusLocked: Boolean = false,
    val liveHistogramBins: List<Float> = List(64) { 0.25f },
    val capturedMediaList: List<CapturedMediaItem> = emptyList(),
    val externalCaptureSession: ExternalCaptureSession = ExternalCaptureSession(),
    val statusToastMessage: String? = null,
    val isHardwareCameraBound: Boolean = false,
    val isHardwareManualExposureActive: Boolean = false,
    val isHardwareManualWbActive: Boolean = false
)

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = CameraPreferencesRepository(application)
    val hardwareController = HardwareCameraController(application)
    private val orientationTracker = DeviceOrientationSensorTracker(application)

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var recordingTimerJob: Job? = null
    private var timeLapseCaptureJob: Job? = null
    private var astroCaptureJob: Job? = null
    private var panoramaAutoSweepJob: Job? = null
    private var focusRingDismissJob: Job? = null
    private var toastDismissJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val lenses = hardwareController.discoverDeviceLenses()
            val existingMedia = hardwareController.loadExistingCapturedMedia()
            val initialHist = ComputationalPhotographyEngine.computeHistogram(
                ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                    width = 160,
                    height = 120,
                    mode = CameraMode.PHOTO,
                    zoomRatio = 1.0f,
                    proState = ProManualState()
                )
            ).toList()

            _uiState.update { state ->
                state.copy(
                    availableLenses = lenses,
                    capturedMediaList = existingMedia,
                    liveHistogramBins = initialHist
                )
            }
        }

        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { savedSettings ->
                _uiState.update { it.copy(settings = savedSettings) }
            }
        }

        viewModelScope.launch {
            prefsRepo.customProStylesFlow.collect { savedStyles ->
                _uiState.update { it.copy(customProStyles = savedStyles) }
            }
        }

        orientationTracker.onOrientationUpdated = { roll, pitch, steady ->
            _uiState.update { state ->
                state.copy(
                    horizonRollDegrees = roll,
                    horizonPitchDegrees = pitch,
                    isDeviceSteadyForAstro = steady,
                    panoramaState = if (state.panoramaState.isSweeping) {
                        state.panoramaState.copy(currentPitchDegrees = roll)
                    } else {
                        state.panoramaState
                    }
                )
            }
        }
        orientationTracker.start()

        hardwareController.onHardwareManualStatusChanged = { expActive, wbActive ->
            _uiState.update { state ->
                if (state.isHardwareManualExposureActive == expActive && state.isHardwareManualWbActive == wbActive) {
                    state
                } else {
                    state.copy(
                        isHardwareManualExposureActive = expActive,
                        isHardwareManualWbActive = wbActive
                    )
                }
            }
        }

        hardwareController.onLiveAutoTelemetry = { meteredIso, meteredExpNs, meteredFocusD ->
            _uiState.update { state ->
                val pro = state.proManual
                var nextIso = pro.isoSensitivity
                var nextExp = pro.shutterSpeedNs
                var nextFocus = pro.focusDistanceDiopters
                var changed = false

                if (!pro.isIsoManual && meteredIso != null && meteredIso in 25..12800) {
                    if (kotlin.math.abs(nextIso - meteredIso) >= 15) {
                        nextIso = meteredIso
                        changed = true
                    }
                }
                if (!pro.isShutterManual && meteredExpNs != null && meteredExpNs in 100_000L..8_000_000_000L) {
                    val clampedExp = if (state.topCategory == TopLevelCategory.VIDEO) {
                        meteredExpNs.coerceAtMost(41_666_667L)
                    } else {
                        meteredExpNs
                    }
                    if (kotlin.math.abs(nextExp - clampedExp) > (nextExp / 10L).coerceAtLeast(500_000L)) {
                        nextExp = clampedExp
                        changed = true
                    }
                }
                if (!pro.isFocusManual && meteredFocusD != null && meteredFocusD in 0f..10f) {
                    if (kotlin.math.abs(nextFocus - meteredFocusD) >= 0.35f) {
                        nextFocus = meteredFocusD
                        changed = true
                    }
                }

                if (changed) {
                    state.copy(
                        proManual = pro.copy(
                            isoSensitivity = nextIso,
                            shutterSpeedNs = nextExp,
                            focusDistanceDiopters = nextFocus
                        )
                    )
                } else {
                    state
                }
            }
        }
    }

    fun configureFromLaunchIntent(intent: Intent?) {
        val action = intent?.action ?: return
        val extraOutputUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT)
        } ?: intent.clipData?.getItemAt(0)?.uri

        val durationLimit = intent.getIntExtra(MediaStore.EXTRA_DURATION_LIMIT, 0)
        val sizeLimit = intent.getLongExtra(MediaStore.EXTRA_SIZE_LIMIT, 0L)
        val videoQuality = intent.getIntExtra(MediaStore.EXTRA_VIDEO_QUALITY, 1)

        when (action) {
            MediaStore.ACTION_IMAGE_CAPTURE,
            MediaStore.ACTION_IMAGE_CAPTURE_SECURE -> {
                _uiState.update {
                    it.copy(
                        topCategory = TopLevelCategory.PHOTO,
                        selectedMode = CameraMode.PHOTO,
                        externalCaptureSession = ExternalCaptureSession(
                            requestType = ExternalCaptureRequestType.IMAGE_CAPTURE,
                            targetOutputUri = extraOutputUri
                        )
                    )
                }
            }
            MediaStore.ACTION_VIDEO_CAPTURE -> {
                _uiState.update {
                    it.copy(
                        topCategory = TopLevelCategory.VIDEO,
                        selectedMode = CameraMode.VIDEO,
                        externalCaptureSession = ExternalCaptureSession(
                            requestType = ExternalCaptureRequestType.VIDEO_CAPTURE,
                            targetOutputUri = extraOutputUri,
                            videoQualityLimit = videoQuality,
                            durationLimitSec = durationLimit,
                            sizeLimitBytes = sizeLimit
                        )
                    )
                }
            }
            MediaStore.INTENT_ACTION_VIDEO_CAMERA -> {
                _uiState.update {
                    it.copy(
                        topCategory = TopLevelCategory.VIDEO,
                        selectedMode = CameraMode.VIDEO,
                        externalCaptureSession = ExternalCaptureSession()
                    )
                }
            }
            MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA,
            MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE -> {
                _uiState.update {
                    it.copy(
                        topCategory = TopLevelCategory.PHOTO,
                        selectedMode = CameraMode.PHOTO,
                        externalCaptureSession = ExternalCaptureSession()
                    )
                }
            }
        }
    }

    fun discardExternalCaptureReview() {
        _uiState.update {
            it.copy(
                externalCaptureSession = it.externalCaptureSession.copy(
                    capturedItemForReview = null,
                    capturedPreviewBitmap = null
                )
            )
        }
    }

    fun confirmAndDeliverExternalCapture(
        onDeliverResult: (Int, Intent?) -> Unit
    ) {
        val session = _uiState.value.externalCaptureSession
        val capturedItem = session.capturedItemForReview ?: return

        viewModelScope.launch {
            val targetUri = session.targetOutputUri
            if (targetUri != null) {
                hardwareController.writeCapturedItemToExternalUri(capturedItem, targetUri)
            }

            val shareableUri = targetUri ?: hardwareController.getShareableContentUriForFile(File(capturedItem.filePath))
            val resultIntent = Intent().apply {
                data = shareableUri
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (!capturedItem.isVideo) {
                    val bmp = session.capturedPreviewBitmap ?: runCatching {
                        BitmapFactory.decodeFile(capturedItem.thumbnailPath)
                    }.getOrNull()
                    if (bmp != null) {
                        val thumb = Bitmap.createScaledBitmap(bmp, 180, 240, true)
                        putExtra("data", thumb)
                    }
                }
            }
            onDeliverResult(android.app.Activity.RESULT_OK, resultIntent)
        }
    }

    fun onHardwareBound(bound: Boolean) {
        _uiState.update { it.copy(isHardwareCameraBound = bound) }
    }

    fun selectTopCategory(category: TopLevelCategory) {
        val current = _uiState.value
        if (current.topCategory == category) return
        if (current.isRecordingVideo) {
            toggleVideoRecording { null }
        }
        panoramaAutoSweepJob?.cancel()
        val defaultMode = if (category == TopLevelCategory.PHOTO) CameraMode.PHOTO else CameraMode.VIDEO
        _uiState.update {
            it.copy(
                topCategory = category,
                selectedMode = defaultMode,
                panoramaState = PanoramaSweepState(),
                photoSphereState = PhotoSphereState(),
                isQuickSettingsSheetOpen = false,
                isMoreModesMenuOpen = false,
                isFilmStylesSheetOpen = false,
                isStabilizationPopupOpen = false
            )
        }
        val after = _uiState.value
        hardwareController.applyCamera2ManualAndStabilizationParameters(
            proState = after.proManual,
            stabilizationMode = after.settings.videoStabilization,
            isVideoMode = category == TopLevelCategory.VIDEO,
            videoFps = after.settings.videoFps,
            cameraMode = defaultMode
        )
    }

    fun selectCameraMode(mode: CameraMode) {
        val current = _uiState.value
        if (current.isRecordingVideo && current.selectedMode != mode) {
            toggleVideoRecording { null }
        }
        panoramaAutoSweepJob?.cancel()
        _uiState.update {
            val videoClampedPro = if (mode == CameraMode.PRO_VIDEO && it.proManual.shutterSpeedNs > 41_666_667L) {
                it.proManual.copy(shutterSpeedNs = 16_666_666L)
            } else {
                it.proManual
            }
            it.copy(
                topCategory = mode.category,
                selectedMode = mode,
                proManual = videoClampedPro,
                panoramaState = PanoramaSweepState(),
                photoSphereState = if (mode == CameraMode.PHOTO_SPHERE) it.photoSphereState else PhotoSphereState(),
                isQuickSettingsSheetOpen = false,
                isMoreModesMenuOpen = false,
                isFilmStylesSheetOpen = false,
                isStabilizationPopupOpen = false,
                addMeState = if (mode == CameraMode.ADD_ME) it.addMeState else AddMeCompositeState()
            )
        }
        when (mode) {
            CameraMode.MACRO_FOCUS -> {
                selectOpticalLens(OpticalLensType.ULTRA_WIDE)
                showStatusToast("Macro Focus active • Close-up detail boost")
            }
            CameraMode.SLOW_MO -> {
                showStatusToast("Slow Mo ${_uiState.value.slowMoSpeed.label} • Tap speed pill to switch")
            }
            CameraMode.TIME_LAPSE -> {
                showStatusToast("Time Lapse ${_uiState.value.timeLapseSpeed.badge} • Tap speed pill to adjust")
            }
            CameraMode.VIDEO_NIGHT_SIGHT -> {
                showStatusToast("Night Sight Video • Low-light exposure boost active")
            }
            CameraMode.CINEMATIC_BLUR -> {
                showStatusToast("Cinematic 24fps • Shallow depth focus active")
            }
            else -> Unit
        }
        val after = _uiState.value
        hardwareController.applyCamera2ManualAndStabilizationParameters(
            proState = after.proManual,
            stabilizationMode = after.settings.videoStabilization,
            isVideoMode = mode.category == TopLevelCategory.VIDEO,
            videoFps = after.settings.videoFps,
            cameraMode = mode
        )
        refreshLiveHistogram()
    }

    fun cycleSlowMoSpeed() {
        if (_uiState.value.isRecordingVideo) return
        val next = if (_uiState.value.slowMoSpeed == SlowMoSpeed.QUARTER_4X) {
            SlowMoSpeed.HALF_2X
        } else {
            SlowMoSpeed.QUARTER_4X
        }
        _uiState.update { it.copy(slowMoSpeed = next) }
        showStatusToast("Slow Motion: ${next.label}")
    }

    fun cycleTimeLapseSpeed() {
        if (_uiState.value.isRecordingVideo) return
        val speeds = TimeLapseSpeed.entries
        val idx = speeds.indexOf(_uiState.value.timeLapseSpeed)
        val next = speeds[(idx + 1) % speeds.size]
        _uiState.update { it.copy(timeLapseSpeed = next) }
        showStatusToast("Time Lapse: ${next.badge}")
    }

    fun updatePortraitBlurStrength(strength: Float) {
        updateSettings { it.copy(portraitBlurStrength = strength.coerceIn(0.15f, 1.0f)) }
    }

    fun cancelAddMe() {
        _uiState.update { it.copy(addMeState = AddMeCompositeState()) }
        showStatusToast("Add Me canceled")
    }

    fun toggleMoreModesMenu(open: Boolean? = null) {
        _uiState.update {
            it.copy(
                isMoreModesMenuOpen = open ?: !it.isMoreModesMenuOpen,
                isQuickSettingsSheetOpen = false,
                isFilmStylesSheetOpen = false,
                isStabilizationPopupOpen = false
            )
        }
    }

    fun toggleFilmStylesSheet(open: Boolean? = null) {
        _uiState.update {
            it.copy(
                isFilmStylesSheetOpen = open ?: !it.isFilmStylesSheetOpen,
                isQuickSettingsSheetOpen = false,
                isMoreModesMenuOpen = false,
                isStabilizationPopupOpen = false
            )
        }
    }

    fun selectFilmStyle(style: CameraFilmStyle) {
        updateProManualState { current ->
            val wasCustomPreset = current.activeCustomStyleId != null
            val resetPresetOverrides = wasCustomPreset ||
                (style == CameraFilmStyle.STANDARD && !_uiState.value.selectedMode.isProMode)
            if (resetPresetOverrides) {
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
        showStatusToast("Camera Style: ${style.label} (${style.categoryTag})")
    }

    /**
     * Saves the current Pro Manual configuration (ISO, Shutter, Aperture, Focus, WB, EV, Film Style)
     * as a named Custom Pro Style in DataStore.
     */
    fun saveCurrentProConfigAsCustomStyle(customName: String) {
        val cleanName = customName.trim().ifEmpty {
            "Pro Preset ${_uiState.value.customProStyles.size + 1}"
        }
        val pro = _uiState.value.proManual
        val newStyle = CustomUserProStyle(
            id = "custom_pro_${System.currentTimeMillis()}",
            name = cleanName,
            baseFilmStyleId = pro.filmStyle.id,
            isoSensitivity = pro.isoSensitivity,
            isIsoManual = pro.isIsoManual,
            shutterSpeedNs = pro.shutterSpeedNs,
            isShutterManual = pro.isShutterManual,
            simulatedApertureFStop = pro.simulatedApertureFStop,
            focusDistanceDiopters = pro.focusDistanceDiopters,
            isFocusManual = pro.isFocusManual,
            whiteBalanceKelvin = pro.whiteBalanceKelvin,
            isWhiteBalanceManual = pro.isWhiteBalanceManual,
            evCompensation = pro.evCompensation,
            shadowBoost = pro.shadowBoost
        )
        val updatedList = listOf(newStyle) + _uiState.value.customProStyles
        _uiState.update {
            it.copy(
                customProStyles = updatedList,
                proManual = it.proManual.copy(activeCustomStyleId = newStyle.id)
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.saveCustomProStyles(updatedList)
        }
        showStatusToast("Saved Pro Style \"$cleanName\" (${newStyle.summaryBadge()})")
    }

    /**
     * Applies a saved Custom Pro Style to `ProManualState` and hardware camera controls.
     */
    fun applyCustomProStyle(style: CustomUserProStyle) {
        updateProManualState { current ->
            current.copy(
                filmStyle = style.baseFilmStyle,
                activeCustomStyleId = style.id,
                isoSensitivity = style.isoSensitivity,
                isIsoManual = style.isIsoManual,
                shutterSpeedNs = style.shutterSpeedNs,
                isShutterManual = style.isShutterManual,
                simulatedApertureFStop = style.simulatedApertureFStop,
                focusDistanceDiopters = style.focusDistanceDiopters,
                isFocusManual = style.isFocusManual,
                whiteBalanceKelvin = style.whiteBalanceKelvin,
                isWhiteBalanceManual = style.isWhiteBalanceManual,
                evCompensation = style.evCompensation,
                shadowBoost = style.shadowBoost
            )
        }
        showStatusToast("Applied Pro Style: ${style.name} (${style.summaryBadge()})")
    }

    fun deleteCustomProStyle(styleId: String) {
        val remaining = _uiState.value.customProStyles.filterNot { it.id == styleId }
        _uiState.update { state ->
            state.copy(
                customProStyles = remaining,
                proManual = if (state.proManual.activeCustomStyleId == styleId) {
                    state.proManual.copy(activeCustomStyleId = null)
                } else {
                    state.proManual
                }
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.saveCustomProStyles(remaining)
        }
        showStatusToast("Deleted custom Pro style")
    }

    /**
     * Exports all saved Custom Pro Styles to a `.json` file at the user-chosen Document URI.
     */
    fun exportCustomProStylesToUri(targetUri: Uri) {
        val stylesToExport = _uiState.value.customProStyles
        viewModelScope.launch(Dispatchers.IO) {
            val ok = prefsRepo.exportProStylesToUri(stylesToExport, targetUri)
            showStatusToast(
                if (ok) "Exported ${stylesToExport.size} Pro style(s) to JSON file"
                else "Could not export Pro styles file"
            )
        }
    }

    /**
     * Imports Custom Pro Styles from a `.json` file selected by the user in Settings.
     */
    fun importCustomProStylesFromUri(sourceUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val imported = prefsRepo.importProStylesFromUri(sourceUri)
            if (!imported.isNullOrEmpty()) {
                val existing = _uiState.value.customProStyles
                val existingIds = existing.map { it.id }.toSet()
                val normalizedImported = imported.mapIndexed { index, style ->
                    if (style.id in existingIds) {
                        style.copy(id = "imported_${System.currentTimeMillis()}_$index")
                    } else {
                        style
                    }
                }
                val merged = normalizedImported + existing
                prefsRepo.saveCustomProStyles(merged)
                _uiState.update { it.copy(customProStyles = merged) }
                applyCustomProStyle(normalizedImported.first())
                showStatusToast("Imported ${normalizedImported.size} Pro style(s) from file!")
            } else {
                showStatusToast("No valid Pro styles found in selected file")
            }
        }
    }

    fun updateUnzoomedPipSnapshot(bitmap: Bitmap?) {
        if (bitmap != null && _uiState.value.currentZoomRatio <= 1.05f) {
            _uiState.update { it.copy(unzoomedPipSnapshotBitmap = bitmap) }
        }
    }

    /**
     * Switches between Ultra-Wide (0.5x), Wide (1x), and Telephoto (5x) lenses from the Material 3 Viewfinder Lens Switcher.
     */
    fun selectOpticalLens(lensType: OpticalLensType, unzoomedSnapshot: Bitmap? = null) {
        val matchingLens = _uiState.value.availableLenses.firstOrNull {
            it.lensFacing == _uiState.value.activeLensFacing && it.opticalType == lensType
        }
        val targetZoom = matchingLens?.zoomEquivalent ?: lensType.defaultZoom
        hardwareController.setZoomRatio(targetZoom)
        _uiState.update { state ->
            val snapshotToKeep = if (targetZoom <= 1.05f) {
                unzoomedSnapshot ?: state.unzoomedPipSnapshotBitmap
            } else {
                state.unzoomedPipSnapshotBitmap ?: unzoomedSnapshot
            }
            state.copy(
                activeOpticalLens = lensType,
                activeLensId = matchingLens?.cameraId ?: state.activeLensId,
                currentZoomRatio = targetZoom,
                unzoomedPipSnapshotBitmap = snapshotToKeep
            )
        }
        showStatusToast("${lensType.shortName} Lens (${lensType.focalBadge})")
    }

    fun setZoomRatio(zoom: Float, selectedLensId: String? = null, unzoomedSnapshot: Bitmap? = null) {
        val clamped = zoom.coerceIn(0.5f, 30.0f)
        val inferredLens = when {
            clamped < 0.85f -> OpticalLensType.ULTRA_WIDE
            clamped >= 3.8f -> OpticalLensType.TELEPHOTO_5X
            clamped >= 1.8f -> OpticalLensType.TELEPHOTO_2X
            else -> OpticalLensType.WIDE
        }
        hardwareController.setZoomRatio(clamped)
        _uiState.update { state ->
            val snapshotToKeep = if (clamped <= 1.05f) {
                unzoomedSnapshot ?: state.unzoomedPipSnapshotBitmap
            } else {
                state.unzoomedPipSnapshotBitmap ?: unzoomedSnapshot
            }
            state.copy(
                currentZoomRatio = clamped,
                activeOpticalLens = inferredLens,
                activeLensId = selectedLensId ?: state.activeLensId,
                unzoomedPipSnapshotBitmap = snapshotToKeep
            )
        }
    }

    fun toggleZoomSliderExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isZoomSliderExpanded = expanded) }
    }

    fun switchFrontBackCamera() {
        if (_uiState.value.isRecordingVideo) {
            showStatusToast("Stop recording before switching cameras")
            return
        }
        val currentFacing = _uiState.value.activeLensFacing
        val nextFacing = if (currentFacing == CameraMetadata.LENS_FACING_BACK) {
            CameraMetadata.LENS_FACING_FRONT
        } else {
            CameraMetadata.LENS_FACING_BACK
        }
        val matchingLens = _uiState.value.availableLenses.firstOrNull { it.lensFacing == nextFacing }
        _uiState.update {
            it.copy(
                activeLensFacing = nextFacing,
                activeOpticalLens = OpticalLensType.WIDE,
                activeLensId = matchingLens?.cameraId ?: if (nextFacing == CameraMetadata.LENS_FACING_FRONT) "1" else "0",
                currentZoomRatio = 1.0f,
                unzoomedPipSnapshotBitmap = null
            )
        }
        showStatusToast(if (nextFacing == CameraMetadata.LENS_FACING_FRONT) "Front Camera" else "Rear Camera")
    }

    fun selectSpecificPhysicalLens(lens: DeviceCameraLens) {
        _uiState.update {
            it.copy(
                activeLensFacing = lens.lensFacing,
                activeOpticalLens = lens.opticalType,
                activeLensId = lens.cameraId,
                currentZoomRatio = lens.zoomEquivalent
            )
        }
        hardwareController.setZoomRatio(lens.zoomEquivalent)
        showStatusToast("Switched to ${lens.label}")
    }

    fun toggleQuickSettingsSheet() {
        _uiState.update {
            it.copy(
                isQuickSettingsSheetOpen = !it.isQuickSettingsSheetOpen,
                isMoreModesMenuOpen = false,
                isFilmStylesSheetOpen = false,
                isStabilizationPopupOpen = false
            )
        }
    }

    fun closeQuickSettingsSheet() {
        _uiState.update { it.copy(isQuickSettingsSheetOpen = false) }
    }

    fun toggleStabilizationPopup() {
        _uiState.update {
            it.copy(
                isStabilizationPopupOpen = !it.isStabilizationPopupOpen,
                isQuickSettingsSheetOpen = false,
                isMoreModesMenuOpen = false,
                isFilmStylesSheetOpen = false
            )
        }
    }

    fun openFullSettingsScreen(open: Boolean) {
        _uiState.update {
            it.copy(
                isFullSettingsScreenOpen = open,
                isQuickSettingsSheetOpen = false,
                isMoreModesMenuOpen = false,
                isFilmStylesSheetOpen = false
            )
        }
    }

    fun toggleCompactProLiveOverlay(open: Boolean? = null) {
        _uiState.update {
            it.copy(
                isCompactProLiveOpen = open ?: !it.isCompactProLiveOpen,
                isFullSettingsScreenOpen = false
            )
        }
    }

    fun openGalleryViewer(open: Boolean) {
        _uiState.update { it.copy(isGalleryViewerOpen = open) }
    }

    fun openMediaInGooglePhotosOrGallery(item: CapturedMediaItem? = _uiState.value.capturedMediaList.firstOrNull()) {
        if (item == null) {
            showStatusToast("No media yet")
            return
        }
        val openedExternal = hardwareController.openInGooglePhotosOrSystemGallery(item)
        if (!openedExternal) {
            showStatusToast("Open in Gallery unavailable")
        }
    }

    fun toggleRecordVideoAudio() {
        val nextAudio = !_uiState.value.settings.recordVideoAudioEnabled
        updateSettings { it.copy(recordVideoAudioEnabled = nextAudio) }
        hardwareController.setVideoRecordingMuted(!nextAudio)
        showStatusToast(if (nextAudio) "Video Microphone On" else "Video Microphone Muted")
    }

    fun selectProTab(tab: ProParameterTab) {
        _uiState.update { state ->
            val sameTab = state.proManual.activeTab == tab
            state.copy(
                proManual = state.proManual.copy(
                    activeTab = tab,
                    isScaleDialExpanded = if (sameTab) !state.proManual.isScaleDialExpanded else true
                )
            )
        }
    }

    fun updateProManualState(transform: (ProManualState) -> ProManualState) {
        _uiState.update { state ->
            val rawUpdated = transform(state.proManual)
            val isVideo = state.topCategory == TopLevelCategory.VIDEO
            val updated = if (isVideo && rawUpdated.shutterSpeedNs > 41_666_667L) {
                rawUpdated.copy(shutterSpeedNs = 41_666_667L)
            } else {
                rawUpdated
            }
            hardwareController.applyCamera2ManualAndStabilizationParameters(
                proState = updated,
                stabilizationMode = state.settings.videoStabilization,
                isVideoMode = isVideo,
                videoFps = state.settings.videoFps,
                cameraMode = state.selectedMode
            )
            state.copy(proManual = updated)
        }
        refreshLiveHistogram()
    }

    fun resetAllProParameters() {
        updateProManualState {
            ProManualState(
                activeTab = it.activeTab,
                isScaleDialExpanded = true
            )
        }
        showStatusToast("Pro Mode reset to Auto & Standard")
    }

    fun updateSettings(transform: (CameraSettingsState) -> CameraSettingsState) {
        _uiState.update { state ->
            val updated = transform(state.settings)
            viewModelScope.launch(Dispatchers.IO) {
                prefsRepo.saveSettings(updated)
            }
            hardwareController.applyCamera2ManualAndStabilizationParameters(
                proState = state.proManual,
                stabilizationMode = updated.videoStabilization,
                isVideoMode = state.topCategory == TopLevelCategory.VIDEO,
                videoFps = updated.videoFps,
                cameraMode = state.selectedMode
            )
            state.copy(settings = updated)
        }
    }

    fun onTapFocusPoint(offset: Offset, lockAfAe: Boolean = false) {
        _uiState.update {
            it.copy(
                focusTapPoint = offset,
                isFocusLocked = lockAfAe
            )
        }
        focusRingDismissJob?.cancel()
        if (!lockAfAe) {
            focusRingDismissJob = viewModelScope.launch {
                delay(2400L)
                _uiState.update { it.copy(focusTapPoint = null) }
            }
        } else {
            showStatusToast("AF/AE Locked")
        }
    }

    fun updateLiveHistogramFromPreview(previewBitmap: Bitmap?) {
        viewModelScope.launch(Dispatchers.Default) {
            val bmp = previewBitmap ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                width = 160,
                height = 120,
                mode = _uiState.value.selectedMode,
                zoomRatio = _uiState.value.currentZoomRatio,
                proState = _uiState.value.proManual.effectiveForMode(_uiState.value.selectedMode)
            )
            val bins = ComputationalPhotographyEngine.computeHistogram(bmp).toList()
            _uiState.update { it.copy(liveHistogramBins = bins) }
        }
    }

    private fun refreshLiveHistogram() {
        updateLiveHistogramFromPreview(null)
    }

    /**
     * Primary shutter action:
     * - ASTROPHOTOGRAPHY mode: Multi-frame long-exposure stacking (8/12/16 exposures)
     * - PANORAMA mode: Interactive multi-slice panoramic sweep & stitching
     * - NIGHT_SIGHT (Night Mode): Fast low-light HDR capture without multi-frame tripod waiting
     * - ADD_ME: Two-shot AR composite
     * - PHOTO / PRO_PHOTO / PORTRAIT / MACRO_FOCUS / PHOTO_SPHERE / ACTION_PAN / LONG_EXPOSURE: Direct capture with Pro & Film LUTs
     * - VIDEO / PRO_VIDEO / CINEMATIC_BLUR / SLOW_MO / TIME_LAPSE / VIDEO_NIGHT_SIGHT: Video recording start/stop
     */
    fun onShutterClicked(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value

        if (state.astroState.isCapturing) {
            astroCaptureJob?.cancel()
            return
        }

        if (state.selectedMode == CameraMode.PANORAMA) {
            handlePanoramaShutterOrFinish(previewBitmapProvider)
            return
        }

        if (state.selectedMode == CameraMode.PHOTO_SPHERE) {
            captureNextPhotoSphereTile(previewBitmapProvider)
            return
        }

        if (state.topCategory == TopLevelCategory.VIDEO) {
            toggleVideoRecording(previewBitmapProvider)
            return
        }

        val timerSeconds = state.settings.timerMode.seconds
        viewModelScope.launch {
            if (timerSeconds > 0) {
                for (sec in timerSeconds downTo 1) {
                    _uiState.update { it.copy(countdownRemainingSec = sec) }
                    delay(1000L)
                }
                _uiState.update { it.copy(countdownRemainingSec = 0) }
            }

            when (state.selectedMode) {
                CameraMode.ASTROPHOTOGRAPHY -> {
                    executeMultiFrameStackingCapture(
                        mode = CameraMode.ASTROPHOTOGRAPHY,
                        requestedFrames = state.settings.valastroStackCount.coerceIn(6, 200),
                        isAstrophotography = true,
                        previewBitmapProvider = previewBitmapProvider
                    )
                }
                CameraMode.ADD_ME -> {
                    executeAddMeCaptureStep(previewBitmapProvider)
                }
                CameraMode.LONG_EXPOSURE -> {
                    executeLongExposureCapture(previewBitmapProvider)
                }
                CameraMode.ACTION_PAN -> {
                    executeActionPanBurstCapture(previewBitmapProvider)
                }
                CameraMode.NIGHT_SIGHT -> {
                    val stackFrames = state.settings.photoStackCount.coerceIn(1, 200)
                    if (stackFrames > 6) {
                        executeMultiFrameStackingCapture(
                            mode = CameraMode.NIGHT_SIGHT,
                            requestedFrames = stackFrames,
                            isAstrophotography = false,
                            previewBitmapProvider = previewBitmapProvider
                        )
                    } else {
                        executeNightSightBurstCapture(previewBitmapProvider)
                    }
                }
                else -> {
                    val stackFrames = state.settings.photoStackCount.coerceIn(1, 200)
                    if (stackFrames > 1) {
                        executeMultiFrameStackingCapture(
                            mode = state.selectedMode,
                            requestedFrames = stackFrames,
                            isAstrophotography = false,
                            previewBitmapProvider = previewBitmapProvider
                        )
                    } else {
                        executeStandardOrProPhotoCapture(previewBitmapProvider)
                    }
                }
            }
        }
    }

    /**
     * Interactive Panorama Sweep & Multi-Slice Stitching:
     * - First shutter click begins the sweep, captures Slice 1, and starts the panoramic sweep tracker.
     * - User can tap "Add Slice" in the Panorama HUD or let the sweep capture slices as they pan,
     *   or press the Shutter / "Stitch Now" button to immediately stitch & save the wide panorama.
     */
    private fun handlePanoramaShutterOrFinish(previewBitmapProvider: () -> Bitmap?) {
        val pano = _uiState.value.panoramaState
        if (!pano.isSweeping) {
            val firstSlice = previewBitmapProvider()
                ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                    width = 720,
                    height = 960,
                    mode = CameraMode.PANORAMA,
                    zoomRatio = _uiState.value.currentZoomRatio,
                    proState = _uiState.value.proManual,
                    frameTick = 0L
                )
            _uiState.update {
                it.copy(
                    shutterFlashAlpha = 0.65f,
                    panoramaState = PanoramaSweepState(
                        isSweeping = true,
                        capturedSlices = listOf(firstSlice),
                        targetSlices = 5,
                        progressFraction = 0.2f,
                        directionRight = it.panoramaState.directionRight,
                        statusHint = "Pan slowly across the horizon arrows (1/5 slices)"
                    )
                )
            }
            viewModelScope.launch {
                delay(100L)
                _uiState.update { it.copy(shutterFlashAlpha = 0f) }
            }

            // Start continuous panorama slice accumulator while sweeping
            panoramaAutoSweepJob?.cancel()
            panoramaAutoSweepJob = viewModelScope.launch {
                for (sliceIndex in 2..5) {
                    delay(950L)
                    if (!_uiState.value.panoramaState.isSweeping) break
                    captureNextPanoramaSlice(previewBitmapProvider)
                }
            }
        } else {
            finishPanoramaSweep(previewBitmapProvider)
        }
    }

    fun captureNextPanoramaSlice(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value
        val pano = state.panoramaState
        if (!pano.isSweeping) return

        val nextIdx = pano.capturedSlices.size + 1
        val nextSlice = previewBitmapProvider()
            ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                width = 720,
                height = 960,
                mode = CameraMode.PANORAMA,
                zoomRatio = state.currentZoomRatio,
                proState = state.proManual,
                frameTick = nextIdx * 450L
            )
        val updatedSlices = pano.capturedSlices + nextSlice
        val target = pano.targetSlices.coerceAtLeast(3)
        val progress = (updatedSlices.size.toFloat() / target).coerceIn(0f, 1f)

        _uiState.update {
            it.copy(
                panoramaState = pano.copy(
                    capturedSlices = updatedSlices,
                    progressFraction = progress,
                    statusHint = if (updatedSlices.size >= target) {
                        "Stitching ${updatedSlices.size}-slice Panorama..."
                    } else {
                        "Keep panning level along horizon (${updatedSlices.size}/$target slices)"
                    }
                )
            )
        }

        if (updatedSlices.size >= target) {
            finishPanoramaSweep(previewBitmapProvider)
        }
    }

    fun togglePanoramaDirection() {
        _uiState.update {
            val nextDir = !it.panoramaState.directionRight
            it.copy(
                panoramaState = it.panoramaState.copy(
                    directionRight = nextDir,
                    statusHint = if (nextDir) "Pan left → right across horizon" else "Pan right → left across horizon"
                )
            )
        }
    }

    fun cancelPanoramaSweep() {
        panoramaAutoSweepJob?.cancel()
        _uiState.update { it.copy(panoramaState = PanoramaSweepState()) }
        showStatusToast("Panorama sweep canceled")
    }

    fun finishPanoramaSweep(previewBitmapProvider: () -> Bitmap?) {
        panoramaAutoSweepJob?.cancel()
        val state = _uiState.value
        val currentSlices = state.panoramaState.capturedSlices.toMutableList()
        if (currentSlices.size < 2) {
            val extraSlice = previewBitmapProvider()
                ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                    width = 720,
                    height = 960,
                    mode = CameraMode.PANORAMA,
                    zoomRatio = state.currentZoomRatio,
                    proState = state.proManual,
                    frameTick = 800L
                )
            currentSlices.add(extraSlice)
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCapturingPhoto = true,
                    panoramaState = it.panoramaState.copy(
                        statusHint = "Stitching ${currentSlices.size} panoramic frames..."
                    )
                )
            }
            val savedItem = hardwareController.saveStitchedPanorama(
                slices = currentSlices,
                proState = state.proManual,
                settings = state.settings,
                directionRight = state.panoramaState.directionRight
            )
            _uiState.update { cur ->
                cur.copy(
                    isCapturingPhoto = false,
                    panoramaState = PanoramaSweepState(),
                    capturedMediaList = listOf(savedItem) + cur.capturedMediaList
                )
            }
            showStatusToast("Wide Panorama stitched & saved (${savedItem.resolutionInfo})")
        }
    }

    /**
     * Captures the next Photo Sphere 360° target tile (0..8) and auto-stitches when all 9 targets are captured.
     */
    fun captureNextPhotoSphereTile(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value
        val sphere = state.photoSphereState
        val targetIndex = (0 until sphere.totalTargets).firstOrNull { it !in sphere.capturedTiles } ?: 0
        val tileBmp = previewBitmapProvider()
            ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                width = 720,
                height = 960,
                mode = CameraMode.PHOTO_SPHERE,
                zoomRatio = state.currentZoomRatio,
                proState = state.proManual,
                frameTick = targetIndex * 310L
            )
        val updatedTiles = sphere.capturedTiles + (targetIndex to tileBmp)
        val nextMissing = (0 until sphere.totalTargets).firstOrNull { it !in updatedTiles } ?: sphere.totalTargets
        val remaining = (sphere.totalTargets - updatedTiles.size).coerceAtLeast(0)
        val nextHint = if (remaining == 0) {
            "All 9 viewpoints captured • Stitching 360° Sphere..."
        } else {
            val dirLabels = listOf(
                "center", "left", "right", "up", "down",
                "upper-left", "upper-right", "lower-left", "lower-right"
            )
            val nextDir = dirLabels.getOrElse(nextMissing) { "next dot" }
            "Aim at $nextDir dot & tap shutter (${updatedTiles.size}/${sphere.totalTargets})"
        }

        _uiState.update {
            it.copy(
                shutterFlashAlpha = 0.6f,
                photoSphereState = sphere.copy(
                    isCapturing = true,
                    capturedTiles = updatedTiles,
                    statusHint = nextHint
                )
            )
        }
        viewModelScope.launch {
            delay(100L)
            _uiState.update { it.copy(shutterFlashAlpha = 0f) }
        }

        if (updatedTiles.size >= sphere.totalTargets) {
            finishPhotoSphere(previewBitmapProvider)
        }
    }

    fun finishPhotoSphere(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value
        val tiles = state.photoSphereState.capturedTiles.toMutableMap()
        if (tiles.isEmpty()) {
            val fallback = previewBitmapProvider()
                ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                    width = 720,
                    height = 960,
                    mode = CameraMode.PHOTO_SPHERE,
                    zoomRatio = state.currentZoomRatio,
                    proState = state.proManual
                )
            tiles[0] = fallback
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCapturingPhoto = true,
                    photoSphereState = it.photoSphereState.copy(
                        statusHint = "Stitching ${tiles.size}-point 360° Photo Sphere..."
                    )
                )
            }
            val savedItem = hardwareController.saveStitchedPhotoSphere(
                tiles = tiles,
                proState = state.proManual,
                settings = state.settings
            )
            _uiState.update { cur ->
                val updatedExt = if (cur.externalCaptureSession.isActive) {
                    cur.externalCaptureSession.copy(
                        capturedItemForReview = savedItem,
                        capturedPreviewBitmap = tiles.values.firstOrNull()
                    )
                } else {
                    cur.externalCaptureSession
                }
                cur.copy(
                    isCapturingPhoto = false,
                    photoSphereState = PhotoSphereState(),
                    capturedMediaList = listOf(savedItem) + cur.capturedMediaList,
                    externalCaptureSession = updatedExt
                )
            }
            showStatusToast("Photo Sphere 360° saved (${savedItem.resolutionInfo})")
        }
    }

    fun cancelPhotoSphere() {
        _uiState.update { it.copy(photoSphereState = PhotoSphereState()) }
        showStatusToast("Photo Sphere canceled")
    }

    private suspend fun executeStandardOrProPhotoCapture(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value
        _uiState.update { it.copy(isCapturingPhoto = true, shutterFlashAlpha = 0.85f) }
        viewModelScope.launch {
            delay(110L)
            _uiState.update { it.copy(shutterFlashAlpha = 0f) }
        }

        // For Night Mode (NIGHT_SIGHT), perform a brief 220ms low-light exposure hold (NOT multi-frame Astrophotography stacking)
        if (state.selectedMode == CameraMode.NIGHT_SIGHT) {
            delay(220L)
        }

        val frameBmp = previewBitmapProvider()
        val item = hardwareController.capturePhotoAndSave(
            previewViewBitmap = frameBmp,
            mode = state.selectedMode,
            proState = state.proManual,
            settings = state.settings,
            zoomRatio = state.currentZoomRatio
        )

        _uiState.update { current ->
            val updatedExternalSession = if (current.externalCaptureSession.isActive) {
                current.externalCaptureSession.copy(
                    capturedItemForReview = item,
                    capturedPreviewBitmap = frameBmp
                )
            } else {
                current.externalCaptureSession
            }
            current.copy(
                isCapturingPhoto = false,
                capturedMediaList = listOf(item) + current.capturedMediaList,
                externalCaptureSession = updatedExternalSession
            )
        }
        val styleBadge = if (state.proManual.filmStyle != CameraFilmStyle.STANDARD) " • ${state.proManual.filmStyle.label}" else ""
        val rawBadge = if (item.isRawDng) " (RAW+JPEG)" else ""
        showStatusToast("${state.selectedMode.label}$styleBadge saved$rawBadge")
    }

    private suspend fun executeAddMeCaptureStep(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value
        val currentStep = state.addMeState.step
        val frameBmp = previewBitmapProvider()
            ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                width = 1080,
                height = 1440,
                mode = CameraMode.ADD_ME,
                zoomRatio = state.currentZoomRatio,
                proState = state.proManual
            )

        if (currentStep == 0) {
            _uiState.update {
                it.copy(
                    shutterFlashAlpha = 0.8f,
                    addMeState = AddMeCompositeState(step = 1, firstFrameBitmap = frameBmp)
                )
            }
            delay(120L)
            _uiState.update { it.copy(shutterFlashAlpha = 0f) }
            showStatusToast("First frame locked! Swap places & align in AR guide")
        } else {
            _uiState.update {
                it.copy(
                    isCapturingPhoto = true,
                    shutterFlashAlpha = 0.85f,
                    addMeState = it.addMeState.copy(step = 2)
                )
            }
            delay(120L)
            _uiState.update { it.copy(shutterFlashAlpha = 0f) }

            val item = hardwareController.capturePhotoAndSave(
                previewViewBitmap = frameBmp,
                mode = CameraMode.ADD_ME,
                proState = state.proManual,
                settings = state.settings,
                zoomRatio = state.currentZoomRatio,
                secondFrameForAddMe = state.addMeState.firstFrameBitmap,
                preferPreviewSnapshotOnly = true
            )

            _uiState.update { current ->
                current.copy(
                    isCapturingPhoto = false,
                    addMeState = AddMeCompositeState(step = 0, firstFrameBitmap = null),
                    capturedMediaList = listOf(item) + current.capturedMediaList
                )
            }
            showStatusToast("Add Me composite merged & saved!")
        }
    }

    /**
     * Real 6-frame handheld Night Sight HDR+ multi-frame denoising & shadow recovery burst.
     */
    private fun executeNightSightBurstCapture(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value
        val totalFrames = 6
        val capturedFrames = mutableListOf<Bitmap>()

        astroCaptureJob?.cancel()
        astroCaptureJob = viewModelScope.launch {
            try {
                for (i in 1..totalFrames) {
                    _uiState.update {
                        it.copy(
                            isCapturingPhoto = true,
                            astroState = AstrophotographyState(
                                isCapturing = true,
                                currentFrame = i,
                                totalFrames = totalFrames,
                                remainingSeconds = 1,
                                statusMessage = "Night Sight • Capturing low-light burst $i/$totalFrames",
                                title = "Night Sight",
                                isPhotoStackMode = true
                            )
                        )
                    }
                    val frame = previewBitmapProvider()
                        ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                            width = 960,
                            height = 1280,
                            mode = CameraMode.NIGHT_SIGHT,
                            zoomRatio = state.currentZoomRatio,
                            proState = state.proManual,
                            frameTick = System.currentTimeMillis() + i * 29L
                        )
                    capturedFrames.add(frame)
                    if (i < totalFrames) delay(90L)
                }
            } finally {
                withContext(NonCancellable) {
                    if (capturedFrames.isNotEmpty()) {
                        _uiState.update {
                            it.copy(
                                shutterFlashAlpha = 0.65f,
                                astroState = it.astroState.copy(statusMessage = "Denoising & lifting Night shadows...")
                            )
                        }
                        launch {
                            delay(100L)
                            _uiState.update { it.copy(shutterFlashAlpha = 0f) }
                        }
                        val latestState = _uiState.value
                        val merged = withContext(Dispatchers.Default) {
                            ComputationalPhotographyEngine.mergeNightSightBurst(capturedFrames)
                        }
                        val savedItem = hardwareController.saveProcessedModePhoto(
                            mergedBitmap = merged,
                            mode = CameraMode.NIGHT_SIGHT,
                            proState = latestState.proManual,
                            settings = latestState.settings,
                            customModeBadge = "Night Sight (${capturedFrames.size}f HDR+)"
                        )
                        _uiState.update { current ->
                            val updatedExt = if (current.externalCaptureSession.isActive) {
                                current.externalCaptureSession.copy(
                                    capturedItemForReview = savedItem,
                                    capturedPreviewBitmap = merged
                                )
                            } else {
                                current.externalCaptureSession
                            }
                            current.copy(
                                isCapturingPhoto = false,
                                astroState = AstrophotographyState(isCapturing = false),
                                capturedMediaList = listOf(savedItem) + current.capturedMediaList,
                                externalCaptureSession = updatedExt
                            )
                        }
                        showStatusToast("Night Sight (${capturedFrames.size}-frame HDR+) saved!")
                    } else {
                        _uiState.update {
                            it.copy(isCapturingPhoto = false, astroState = AstrophotographyState(isCapturing = false))
                        }
                    }
                }
            }
        }
    }

    /**
     * Real multi-frame temporal Long Exposure (24 frames over ~2s) combining silky motion blur
     * for water/clouds with peak light-trail retention. Tapping shutter early finishes & saves immediately.
     */
    private fun executeLongExposureCapture(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value
        val totalFrames = 24
        val frameIntervalMs = 85L
        var accumulator: ComputationalPhotographyEngine.IncrementalLongExposureAccumulator? = null

        astroCaptureJob?.cancel()
        astroCaptureJob = viewModelScope.launch {
            try {
                for (i in 1..totalFrames) {
                    val remSec = (((totalFrames - i + 1) * frameIntervalMs) / 1000f).roundToInt().coerceAtLeast(1)
                    _uiState.update {
                        it.copy(
                            isCapturingPhoto = true,
                            astroState = AstrophotographyState(
                                isCapturing = true,
                                currentFrame = i,
                                totalFrames = totalFrames,
                                remainingSeconds = remSec,
                                statusMessage = "Integrating motion & light trails ($i/$totalFrames)",
                                title = "Long Exposure",
                                isPhotoStackMode = true
                            )
                        )
                    }
                    val frame = previewBitmapProvider()
                        ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                            width = 960,
                            height = 1280,
                            mode = CameraMode.LONG_EXPOSURE,
                            zoomRatio = state.currentZoomRatio,
                            proState = state.proManual,
                            frameTick = System.currentTimeMillis() + i * 65L
                        )
                    withContext(Dispatchers.Default) {
                        val acc = accumulator ?: ComputationalPhotographyEngine.IncrementalLongExposureAccumulator(
                            width = frame.width,
                            height = frame.height
                        ).also { accumulator = it }
                        acc.addFrame(frame)
                    }
                    if (i < totalFrames) delay(frameIntervalMs)
                }
            } finally {
                withContext(NonCancellable) {
                    val acc = accumulator
                    if (acc != null && acc.frameCount > 0) {
                        _uiState.update {
                            it.copy(
                                shutterFlashAlpha = 0.7f,
                                astroState = it.astroState.copy(statusMessage = "Finalizing Long Exposure...")
                            )
                        }
                        launch {
                            delay(100L)
                            _uiState.update { it.copy(shutterFlashAlpha = 0f) }
                        }
                        val latestState = _uiState.value
                        val merged = withContext(Dispatchers.Default) { acc.finalizeLongExposure() }
                        val savedItem = hardwareController.saveProcessedModePhoto(
                            mergedBitmap = merged,
                            mode = CameraMode.LONG_EXPOSURE,
                            proState = latestState.proManual,
                            settings = latestState.settings,
                            customModeBadge = "Long Exposure (${acc.frameCount}f)"
                        )
                        _uiState.update { current ->
                            val updatedExt = if (current.externalCaptureSession.isActive) {
                                current.externalCaptureSession.copy(
                                    capturedItemForReview = savedItem,
                                    capturedPreviewBitmap = merged
                                )
                            } else {
                                current.externalCaptureSession
                            }
                            current.copy(
                                isCapturingPhoto = false,
                                astroState = AstrophotographyState(isCapturing = false),
                                capturedMediaList = listOf(savedItem) + current.capturedMediaList,
                                externalCaptureSession = updatedExt
                            )
                        }
                        showStatusToast("Long Exposure (${acc.frameCount} frames) saved!")
                    } else {
                        _uiState.update {
                            it.copy(isCapturingPhoto = false, astroState = AstrophotographyState(isCapturing = false))
                        }
                    }
                }
            }
        }
    }

    /**
     * Real multi-frame Action Pan capture: captures a 10-frame burst, keeps the tracked center subject crisp,
     * and applies directional panning motion streaks across the background.
     */
    private fun executeActionPanBurstCapture(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value
        val totalFrames = 10
        val frames = mutableListOf<Bitmap>()

        astroCaptureJob?.cancel()
        astroCaptureJob = viewModelScope.launch {
            try {
                for (i in 1..totalFrames) {
                    _uiState.update {
                        it.copy(
                            isCapturingPhoto = true,
                            astroState = AstrophotographyState(
                                isCapturing = true,
                                currentFrame = i,
                                totalFrames = totalFrames,
                                remainingSeconds = 1,
                                statusMessage = "Pan with moving subject ($i/$totalFrames)",
                                title = "Action Pan",
                                isPhotoStackMode = true
                            )
                        )
                    }
                    val frame = previewBitmapProvider()
                        ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                            width = 960,
                            height = 1280,
                            mode = CameraMode.ACTION_PAN,
                            zoomRatio = state.currentZoomRatio,
                            proState = state.proManual,
                            frameTick = System.currentTimeMillis() + i * 50L
                        )
                    frames.add(frame)
                    if (i < totalFrames) delay(65L)
                }
            } finally {
                withContext(NonCancellable) {
                    if (frames.isNotEmpty()) {
                        _uiState.update {
                            it.copy(
                                shutterFlashAlpha = 0.7f,
                                astroState = it.astroState.copy(statusMessage = "Rendering Action Pan motion sweep...")
                            )
                        }
                        launch {
                            delay(100L)
                            _uiState.update { it.copy(shutterFlashAlpha = 0f) }
                        }
                        val latestState = _uiState.value
                        val merged = withContext(Dispatchers.Default) {
                            ComputationalPhotographyEngine.processActionPanBurst(frames)
                        }
                        val savedItem = hardwareController.saveProcessedModePhoto(
                            mergedBitmap = merged,
                            mode = CameraMode.ACTION_PAN,
                            proState = latestState.proManual,
                            settings = latestState.settings,
                            customModeBadge = "Action Pan (${frames.size}f)"
                        )
                        _uiState.update { current ->
                            val updatedExt = if (current.externalCaptureSession.isActive) {
                                current.externalCaptureSession.copy(
                                    capturedItemForReview = savedItem,
                                    capturedPreviewBitmap = merged
                                )
                            } else {
                                current.externalCaptureSession
                            }
                            current.copy(
                                isCapturingPhoto = false,
                                astroState = AstrophotographyState(isCapturing = false),
                                capturedMediaList = listOf(savedItem) + current.capturedMediaList,
                                externalCaptureSession = updatedExt
                            )
                        }
                        showStatusToast("Action Pan saved!")
                    } else {
                        _uiState.update {
                            it.copy(isCapturingPhoto = false, astroState = AstrophotographyState(isCapturing = false))
                        }
                    }
                }
            }
        }
    }

    /**
     * Streaming multi-frame computational photo & astrophotography stacker supporting up to 200 photos.
     * Accumulates frames incrementally into an O(1)-RAM RGB buffer so even 200-frame stacks never OOM.
     */
    private fun executeMultiFrameStackingCapture(
        mode: CameraMode,
        requestedFrames: Int,
        isAstrophotography: Boolean,
        previewBitmapProvider: () -> Bitmap?
    ) {
        val state = _uiState.value
        val totalFrames = requestedFrames.coerceIn(2, 200)
        val stackTitle = if (isAstrophotography) "Astrophotography" else "${mode.label} Stack"
        val frameDelayMs = when {
            isAstrophotography && totalFrames <= 16 -> 320L
            isAstrophotography && totalFrames <= 50 -> 130L
            isAstrophotography && totalFrames <= 100 -> 70L
            isAstrophotography -> 42L
            totalFrames <= 16 -> 80L
            totalFrames <= 50 -> 45L
            totalFrames <= 100 -> 28L
            else -> 18L
        }

        var accumulator: ComputationalPhotographyEngine.IncrementalFrameAccumulator? = null
        var firstPreviewSnap: Bitmap? = null

        astroCaptureJob?.cancel()
        astroCaptureJob = viewModelScope.launch {
            try {
                for (frameIdx in 1..totalFrames) {
                    val remainingFrames = totalFrames - frameIdx + 1
                    val estRemainingSec = ((remainingFrames * frameDelayMs) / 1000f)
                        .roundToInt()
                        .coerceAtLeast(1)

                    _uiState.update {
                        it.copy(
                            isCapturingPhoto = true,
                            astroState = AstrophotographyState(
                                isCapturing = true,
                                currentFrame = frameIdx,
                                totalFrames = totalFrames,
                                remainingSeconds = estRemainingSec,
                                statusMessage = "$stackTitle • Stacking photo $frameIdx / $totalFrames",
                                title = stackTitle,
                                isPhotoStackMode = !isAstrophotography
                            )
                        )
                    }

                    val liveFrame = previewBitmapProvider()
                        ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                            width = 960,
                            height = 1280,
                            mode = mode,
                            zoomRatio = state.currentZoomRatio,
                            proState = state.proManual,
                            frameTick = System.currentTimeMillis() + frameIdx * 37L
                        )

                    if (firstPreviewSnap == null) {
                        firstPreviewSnap = liveFrame
                    }

                    withContext(Dispatchers.Default) {
                        val acc = accumulator ?: ComputationalPhotographyEngine.IncrementalFrameAccumulator(
                            width = liveFrame.width,
                            height = liveFrame.height
                        ).also { accumulator = it }
                        acc.addFrame(liveFrame)
                    }

                    if (frameIdx < totalFrames) {
                        delay(frameDelayMs)
                    }
                }
            } finally {
                withContext(NonCancellable) {
                    val acc = accumulator
                    if (acc != null && acc.frameCount > 0) {
                        val stackedCount = acc.frameCount
                        _uiState.update {
                            it.copy(
                                astroState = it.astroState.copy(
                                    statusMessage = "Merging $stackedCount stacked photos..."
                                )
                            )
                        }
                        val latestState = _uiState.value
                        val mergedBitmap = withContext(Dispatchers.Default) {
                            acc.finalizeBitmap(
                                isAstrophotography = isAstrophotography,
                                proState = latestState.proManual,
                                applyNeutralRawAccumulation = !isAstrophotography
                            )
                        }
                        val savedItem = hardwareController.saveIncrementalStackedPhoto(
                            stackedBitmap = mergedBitmap,
                            frameCount = stackedCount,
                            mode = mode,
                            isAstrophotography = isAstrophotography,
                            proState = latestState.proManual,
                            settings = latestState.settings
                        )
                        _uiState.update { current ->
                            val updatedExternalSession = if (current.externalCaptureSession.isActive) {
                                current.externalCaptureSession.copy(
                                    capturedItemForReview = savedItem,
                                    capturedPreviewBitmap = mergedBitmap
                                )
                            } else {
                                current.externalCaptureSession
                            }
                            current.copy(
                                isCapturingPhoto = false,
                                astroState = AstrophotographyState(isCapturing = false),
                                capturedMediaList = listOf(savedItem) + current.capturedMediaList,
                                externalCaptureSession = updatedExternalSession
                            )
                        }
                        showStatusToast("$stackTitle ($stackedCount photos stacked) saved!")
                    } else {
                        _uiState.update {
                            it.copy(
                                isCapturingPhoto = false,
                                astroState = AstrophotographyState(isCapturing = false)
                            )
                        }
                    }
                }
            }
        }
    }

    fun togglePauseVideoRecording() {
        val current = _uiState.value
        if (!current.isRecordingVideo) return
        val nextPaused = !current.isVideoPaused
        if (nextPaused) {
            hardwareController.pauseVideoRecording()
        } else {
            hardwareController.resumeVideoRecording()
        }
        _uiState.update { it.copy(isVideoPaused = nextPaused) }
    }

    fun capturePhotoDuringVideo(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value
        if (!state.isRecordingVideo) return
        viewModelScope.launch {
            _uiState.update { it.copy(shutterFlashAlpha = 0.7f) }
            launch {
                delay(100L)
                _uiState.update { it.copy(shutterFlashAlpha = 0f) }
            }
            val frameBmp = previewBitmapProvider()
            val item = hardwareController.capturePhotoAndSave(
                previewViewBitmap = frameBmp,
                mode = state.selectedMode,
                proState = state.proManual,
                settings = state.settings,
                zoomRatio = state.currentZoomRatio,
                preferPreviewSnapshotOnly = true
            )
            _uiState.update { cur ->
                cur.copy(capturedMediaList = listOf(item) + cur.capturedMediaList)
            }
        }
    }

    private fun toggleVideoRecording(previewBitmapProvider: () -> Bitmap?) {
        val state = _uiState.value
        val isTimeLapse = state.selectedMode == CameraMode.TIME_LAPSE

        if (!state.isRecordingVideo) {
            val initialFrame = previewBitmapProvider()
            _uiState.update {
                it.copy(
                    isRecordingVideo = true,
                    isVideoPaused = false,
                    recordingDurationSec = 0,
                    timeLapseCapturedFrames = if (isTimeLapse) 1 else 0
                )
            }

            if (isTimeLapse) {
                hardwareController.startTimeLapseRecording(
                    settings = state.settings,
                    proState = state.proManual,
                    initialFrame = initialFrame
                )
                timeLapseCaptureJob?.cancel()
                val intervalMs = state.timeLapseSpeed.intervalMs
                timeLapseCaptureJob = viewModelScope.launch {
                    while (true) {
                        delay(intervalMs)
                        val cur = _uiState.value
                        if (!cur.isRecordingVideo) break
                        if (!cur.isVideoPaused) {
                            val frame = previewBitmapProvider()
                                ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                                    width = 960,
                                    height = 540,
                                    mode = CameraMode.TIME_LAPSE,
                                    zoomRatio = cur.currentZoomRatio,
                                    proState = cur.proManual,
                                    frameTick = System.currentTimeMillis()
                                )
                            hardwareController.appendTimeLapseFrame(frame)
                            _uiState.update { it.copy(timeLapseCapturedFrames = it.timeLapseCapturedFrames + 1) }
                        }
                    }
                }
            } else {
                hardwareController.startVideoRecording(
                    settings = state.settings,
                    mode = state.selectedMode,
                    proState = state.proManual,
                    slowMoFactor = state.slowMoSpeed.factor,
                    initialThumbBitmap = initialFrame,
                    onVideoSaved = { item ->
                        _uiState.update { cur ->
                            val updatedExt = if (cur.externalCaptureSession.isActive) {
                                cur.externalCaptureSession.copy(
                                    capturedItemForReview = item,
                                    capturedPreviewBitmap = initialFrame
                                )
                            } else {
                                cur.externalCaptureSession
                            }
                            cur.copy(
                                capturedMediaList = listOf(item) + cur.capturedMediaList,
                                externalCaptureSession = updatedExt
                            )
                        }
                        showStatusToast("Video saved to Gallery (${item.resolutionInfo})")
                    },
                    onError = { msg ->
                        showStatusToast(msg)
                    }
                )
            }

            recordingTimerJob?.cancel()
            recordingTimerJob = viewModelScope.launch {
                var sec = 0
                while (true) {
                    delay(1000L)
                    if (!_uiState.value.isVideoPaused) {
                        sec++
                        val isAudioOn = _uiState.value.settings.recordVideoAudioEnabled &&
                            _uiState.value.selectedMode != CameraMode.SLOW_MO &&
                            _uiState.value.selectedMode != CameraMode.TIME_LAPSE
                        val simulatedMic = if (isAudioOn) {
                            (0.25f + (sec % 5) * 0.14f).coerceIn(0.15f, 0.95f)
                        } else {
                            0.04f
                        }
                        _uiState.update {
                            it.copy(
                                recordingDurationSec = sec,
                                audioMicLevel = simulatedMic
                            )
                        }
                        val limitSec = _uiState.value.externalCaptureSession.durationLimitSec
                        if (limitSec > 0 && sec >= limitSec) {
                            toggleVideoRecording(previewBitmapProvider)
                            break
                        }
                    }
                }
            }
        } else {
            recordingTimerJob?.cancel()
            timeLapseCaptureJob?.cancel()
            val duration = state.recordingDurationSec.coerceAtLeast(1)
            val fallbackFrame = previewBitmapProvider()
            _uiState.update {
                it.copy(
                    isRecordingVideo = false,
                    isVideoPaused = false,
                    recordingDurationSec = 0,
                    timeLapseCapturedFrames = 0
                )
            }

            if (isTimeLapse) {
                showStatusToast("Finalizing ${state.timeLapseSpeed.badge} Time Lapse...")
                hardwareController.stopTimeLapseRecording(
                    settings = state.settings,
                    speed = state.timeLapseSpeed,
                    proState = state.proManual,
                    elapsedSec = duration,
                    fallbackBitmap = fallbackFrame,
                    onSaved = { item ->
                        _uiState.update { cur ->
                            val updatedExt = if (cur.externalCaptureSession.isActive) {
                                cur.externalCaptureSession.copy(
                                    capturedItemForReview = item,
                                    capturedPreviewBitmap = fallbackFrame
                                )
                            } else {
                                cur.externalCaptureSession
                            }
                            cur.copy(
                                capturedMediaList = listOf(item) + cur.capturedMediaList,
                                externalCaptureSession = updatedExt
                            )
                        }
                        showStatusToast("Time Lapse saved (${item.resolutionInfo})")
                    }
                )
            } else {
                if (state.selectedMode == CameraMode.SLOW_MO) {
                    showStatusToast("Processing 1/${state.slowMoSpeed.factor}× Slow Mo...")
                }
                hardwareController.stopVideoRecording(
                    settings = state.settings,
                    mode = state.selectedMode,
                    proState = state.proManual,
                    durationSec = duration,
                    fallbackBitmap = fallbackFrame,
                    onFallbackSaved = { item ->
                        _uiState.update { cur ->
                            val updatedExt = if (cur.externalCaptureSession.isActive) {
                                cur.externalCaptureSession.copy(
                                    capturedItemForReview = item,
                                    capturedPreviewBitmap = fallbackFrame
                                )
                            } else {
                                cur.externalCaptureSession
                            }
                            cur.copy(
                                capturedMediaList = listOf(item) + cur.capturedMediaList,
                                externalCaptureSession = updatedExt
                            )
                        }
                        showStatusToast("Video saved to Gallery (${item.resolutionInfo})")
                    }
                )
            }
        }
    }

    fun deleteMediaItem(item: CapturedMediaItem) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(item.filePath).delete() }
            if (item.thumbnailPath != item.filePath) {
                runCatching { File(item.thumbnailPath).delete() }
            }
            item.dngFilePath?.let { runCatching { File(it).delete() } }
            _uiState.update { cur ->
                val remaining = cur.capturedMediaList.filterNot { it.id == item.id }
                cur.copy(
                    capturedMediaList = remaining,
                    isGalleryViewerOpen = if (remaining.isEmpty()) false else cur.isGalleryViewerOpen
                )
            }
        }
    }

    fun showStatusToast(message: String) {
        _uiState.update { it.copy(statusToastMessage = message) }
        toastDismissJob?.cancel()
        toastDismissJob = viewModelScope.launch {
            delay(2400L)
            _uiState.update { it.copy(statusToastMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        recordingTimerJob?.cancel()
        timeLapseCaptureJob?.cancel()
        astroCaptureJob?.cancel()
        panoramaAutoSweepJob?.cancel()
        orientationTracker.stop()
        hardwareController.release()
    }
}
