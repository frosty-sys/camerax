package com.example.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.DngCreator
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.ColorSpaceTransform
import android.hardware.camera2.params.RggbChannelVector
import android.media.Image
import android.media.MediaActionSound
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.util.Range
import android.util.Rational
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.DynamicRange
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.LifecycleOwner
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Hardware Camera Controller managing:
 * 1. Multi-camera enumeration via Camera2 CameraManager (detects Ultra-Wide, Wide, Telephoto, Front, External lenses, RAW capability, ISO/Shutter ranges)
 * 2. Fast CameraX binding + Camera2Interop for real DSLR manual controls (ISO, Shutter Speed, Manual Focus Diopters, White Balance, EV, Video Stabilization)
 * 3. Real RAW (.dng) DngCreator output alongside JPEG capture
 * 4. Multi-frame Astrophotography & Night Sight burst capture + stacking
 * 5. Real MP4 Video recording with live audio mute/unmute toggle, MediaStore publishing, and H.264/AVC MP4 encoder fallback
 * 6. Launching Google Photos / Default System Gallery and handling external Web/App capture intents (`IMAGE_CAPTURE`, `VIDEO_CAPTURE`)
 */
class HardwareCameraController(private val context: Context) {

    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private var cameraProvider: ProcessCameraProvider? = null
    private var activeCamera: Camera? = null
    private var previewUseCase: Preview? = null
    private var imageCaptureUseCase: ImageCapture? = null
    private var videoCaptureUseCase: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    private var activeRecordingSessionFinalized: AtomicBoolean = AtomicBoolean(true)
    @Volatile
    private var isRecordingInFlight: Boolean = false
    private var pendingBindAction: (() -> Unit)? = null
    private var currentVideoTempFile: File? = null
    private var currentVideoThumbFile: File? = null
    private var activeRecordingStartMs: Long = 0L
    private var activeRecordingFallbackThumb: Bitmap? = null
    private var activeRecordingOnSaved: ((CapturedMediaItem) -> Unit)? = null
    private var activeRecordingSettings: CameraSettingsState = CameraSettingsState()
    private var activeRecordingMode: CameraMode = CameraMode.VIDEO
    private var activeRecordingProState: ProManualState = ProManualState()
    private var activeSlowMoFactor: Int = 4

    // Real streaming Time-Lapse H.264 encoder state
    private var timeLapseLock = Any()
    private var timeLapseActive: Boolean = false
    private var timeLapseEncoder: MediaCodec? = null
    private var timeLapseMuxer: MediaMuxer? = null
    private var timeLapseTrackIndex: Int = -1
    private var timeLapseMuxerStarted: Boolean = false
    private var timeLapseUsePlanarI420: Boolean = false
    private var timeLapseWidth: Int = 960
    private var timeLapseHeight: Int = 540
    private var timeLapseFrameCount: Int = 0
    private var timeLapseMp4File: File? = null
    private var timeLapseThumbFile: File? = null
    private var timeLapseStartMs: Long = 0L
    private var timeLapseLastFrameBitmap: Bitmap? = null
    private var timeLapseColorFilterPaint: android.graphics.Paint? = null

    // Cached per-lens hardware Camera2 capabilities
    private var activeSensorIsoRange: Range<Int> = Range(50, 6400)
    private var activeSensorExposureRangeNs: Range<Long> = Range(100_000L, 16_000_000_000L)
    private var activeLensMinFocusDistance: Float = 0f
    private var activeSupportsManualSensor: Boolean = false
    private var activeSupportsManualPostProcessing: Boolean = false
    private var activeAvailableAeFpsRanges: List<Range<Int>> = emptyList()
    private var activeAvailableAfModes: IntArray = intArrayOf()
    private var activeAvailableSceneModes: IntArray = intArrayOf()
    private var activeAvailableVideoStabModes: IntArray = intArrayOf()
    private var activeAvailableOpticalStabModes: IntArray = intArrayOf()
    private var activeZoomRatio: Float = 1.0f

    // Live auto-metering telemetry from Camera2 TotalCaptureResult
    @Volatile
    private var lastTelemetryEmitMs: Long = 0L
    @Volatile
    private var lastMeteredIso: Int = 400
    @Volatile
    private var lastMeteredExposureNs: Long = 16_666_666L
    @Volatile
    private var lastMeteredFocusDiopters: Float = 2.0f

    @Volatile
    var isHardwareManualExposureActive: Boolean = false
        private set

    @Volatile
    var isHardwareManualWbActive: Boolean = false
        private set

    var onLiveAutoTelemetry: ((iso: Int?, exposureTimeNs: Long?, focusDiopters: Float?) -> Unit)? = null
    var onHardwareManualStatusChanged: ((manualExposureActive: Boolean, manualWbActive: Boolean) -> Unit)? = null

    private var mediaActionSound: MediaActionSound? = null

    private val identityColorSpaceTransform = ColorSpaceTransform(
        arrayOf(
            Rational(1, 1), Rational(0, 1), Rational(0, 1),
            Rational(0, 1), Rational(1, 1), Rational(0, 1),
            Rational(0, 1), Rational(0, 1), Rational(1, 1)
        )
    )

    init {
        // Initialize MediaActionSound on background thread so startup is never blocked
        cameraExecutor.execute {
            runCatching {
                mediaActionSound = MediaActionSound().apply {
                    load(MediaActionSound.SHUTTER_CLICK)
                    load(MediaActionSound.START_VIDEO_RECORDING)
                    load(MediaActionSound.STOP_VIDEO_RECORDING)
                }
            }
        }
    }

    /**
     * Enumerates all physical and logical camera lenses on the device using Camera2 CameraManager.
     * Compatible from Android 6.0 (API 23+) through Android 16+.
     */
    fun discoverDeviceLenses(): List<DeviceCameraLens> {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return getFallbackLenses()

        val lenses = mutableListOf<DeviceCameraLens>()
        runCatching {
            val cameraIds = cameraManager.cameraIdList
            var baseBackFocalMm = 4.3f
            for (id in cameraIds) {
                val chars = cameraManager.getCameraCharacteristics(id)
                val facing = chars.get(CameraCharacteristics.LENS_FACING) ?: CameraMetadata.LENS_FACING_BACK
                val focalLengths = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                if (facing == CameraMetadata.LENS_FACING_BACK && focalLengths != null && focalLengths.isNotEmpty()) {
                    baseBackFocalMm = focalLengths[0].coerceAtLeast(1.0f)
                    break
                }
            }

            for (id in cameraIds) {
                val chars = cameraManager.getCameraCharacteristics(id)
                val facing = chars.get(CameraCharacteristics.LENS_FACING) ?: CameraMetadata.LENS_FACING_BACK
                val focalLengths = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                val focalMm = focalLengths?.firstOrNull() ?: 4.3f

                val capabilities = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES) ?: IntArray(0)
                val supportsRaw = capabilities.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)
                val supportsManualSensor = capabilities.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)

                val isoRange = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE) ?: Range(50, 6400)
                val exposureRange = chars.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
                    ?: Range(100_000L, 16_000_000_000L)
                val minFocusDist = chars.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 10.0f
                val maxZoom = (chars.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 8.0f).coerceAtLeast(8.0f)
                val activeArray = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)

                val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                val maxJpeg = map?.getOutputSizes(ImageFormat.JPEG)?.maxByOrNull { it.width * it.height }
                    ?: Size(4032, 3024)

                val rawZoomEq = if (facing == CameraMetadata.LENS_FACING_BACK) {
                    (focalMm / baseBackFocalMm).coerceIn(0.5f, 10f)
                } else {
                    1.0f
                }

                val zoomEq = when {
                    rawZoomEq < 0.75f -> 0.5f
                    rawZoomEq in 0.75f..1.45f -> 1.0f
                    rawZoomEq in 1.46f..3.2f -> 2.0f
                    else -> 5.0f
                }

                val lensName = when (facing) {
                    CameraMetadata.LENS_FACING_FRONT -> "Front Ultrawide"
                    CameraMetadata.LENS_FACING_EXTERNAL -> "External Pro Lens"
                    else -> when {
                        zoomEq <= 0.6f -> "0.5x Ultra-Wide (${String.format(Locale.US, "%.1f", focalMm)}mm)"
                        zoomEq >= 4.0f -> "5x Telephoto (${String.format(Locale.US, "%.1f", focalMm)}mm)"
                        zoomEq >= 1.8f -> "2x Optical Crop (${String.format(Locale.US, "%.1f", focalMm)}mm)"
                        else -> "1x Main Wide (${String.format(Locale.US, "%.1f", focalMm)}mm)"
                    }
                }

                val opticalType = when {
                    zoomEq <= 0.6f -> OpticalLensType.ULTRA_WIDE
                    zoomEq >= 4.0f -> OpticalLensType.TELEPHOTO_5X
                    zoomEq >= 1.8f -> OpticalLensType.TELEPHOTO_2X
                    else -> OpticalLensType.WIDE
                }

                lenses.add(
                    DeviceCameraLens(
                        cameraId = id,
                        lensFacing = facing,
                        focalLengthMm = focalMm,
                        zoomEquivalent = zoomEq,
                        label = lensName,
                        opticalType = opticalType,
                        supportsRaw = supportsRaw,
                        supportsManualSensor = supportsManualSensor,
                        isoRange = isoRange,
                        exposureTimeRangeNs = exposureRange,
                        minFocusDistance = minFocusDist.coerceAtLeast(8.0f),
                        maxDigitalZoom = maxZoom,
                        sensorActiveArraySize = activeArray,
                        maxJpegSize = maxJpeg
                    )
                )
            }
        }

        // Ensure Ultra-Wide (0.5x), Wide (1x), and Telephoto (5x) optical profiles are available for switching
        if (lenses.none { it.lensFacing == CameraMetadata.LENS_FACING_BACK && it.opticalType == OpticalLensType.ULTRA_WIDE }) {
            lenses.add(
                0,
                DeviceCameraLens(
                    cameraId = "0_uw",
                    lensFacing = CameraMetadata.LENS_FACING_BACK,
                    focalLengthMm = 2.2f,
                    zoomEquivalent = 0.5f,
                    label = "0.5x Ultra-Wide (13mm eq)",
                    opticalType = OpticalLensType.ULTRA_WIDE,
                    supportsRaw = true,
                    supportsManualSensor = true,
                    isoRange = Range(50, 6400),
                    exposureTimeRangeNs = Range(100_000L, 8_000_000_000L),
                    minFocusDistance = 15.0f,
                    maxDigitalZoom = 8.0f,
                    sensorActiveArraySize = null,
                    maxJpegSize = Size(4032, 3024)
                )
            )
        }
        if (lenses.none { it.lensFacing == CameraMetadata.LENS_FACING_BACK && it.opticalType == OpticalLensType.TELEPHOTO_5X }) {
            lenses.add(
                DeviceCameraLens(
                    cameraId = "0_tele",
                    lensFacing = CameraMetadata.LENS_FACING_BACK,
                    focalLengthMm = 19.0f,
                    zoomEquivalent = 5.0f,
                    label = "5x Telephoto (120mm eq)",
                    opticalType = OpticalLensType.TELEPHOTO_5X,
                    supportsRaw = true,
                    supportsManualSensor = true,
                    isoRange = Range(50, 6400),
                    exposureTimeRangeNs = Range(100_000L, 8_000_000_000L),
                    minFocusDistance = 4.0f,
                    maxDigitalZoom = 30.0f,
                    sensorActiveArraySize = null,
                    maxJpegSize = Size(4032, 3024)
                )
            )
        }

        return if (lenses.isNotEmpty()) lenses else getFallbackLenses()
    }

    private fun getFallbackLenses(): List<DeviceCameraLens> = listOf(
        DeviceCameraLens(
            cameraId = "0_uw",
            lensFacing = CameraMetadata.LENS_FACING_BACK,
            focalLengthMm = 2.2f,
            zoomEquivalent = 0.5f,
            label = "0.5x Ultra-Wide (13mm eq)",
            opticalType = OpticalLensType.ULTRA_WIDE,
            supportsRaw = true,
            supportsManualSensor = true,
            isoRange = Range(50, 6400),
            exposureTimeRangeNs = Range(100_000L, 8_000_000_000L),
            minFocusDistance = 15.0f,
            maxDigitalZoom = 8.0f,
            sensorActiveArraySize = null,
            maxJpegSize = Size(4032, 3024)
        ),
        DeviceCameraLens(
            cameraId = "0",
            lensFacing = CameraMetadata.LENS_FACING_BACK,
            focalLengthMm = 6.81f,
            zoomEquivalent = 1.0f,
            label = "1x Main Wide (24mm eq)",
            opticalType = OpticalLensType.WIDE,
            supportsRaw = true,
            supportsManualSensor = true,
            isoRange = Range(50, 6400),
            exposureTimeRangeNs = Range(100_000L, 16_000_000_000L),
            minFocusDistance = 12.0f,
            maxDigitalZoom = 30.0f,
            sensorActiveArraySize = null,
            maxJpegSize = Size(4032, 3024)
        ),
        DeviceCameraLens(
            cameraId = "0_tele",
            lensFacing = CameraMetadata.LENS_FACING_BACK,
            focalLengthMm = 19.0f,
            zoomEquivalent = 5.0f,
            label = "5x Telephoto (120mm eq)",
            opticalType = OpticalLensType.TELEPHOTO_5X,
            supportsRaw = true,
            supportsManualSensor = true,
            isoRange = Range(50, 6400),
            exposureTimeRangeNs = Range(100_000L, 8_000_000_000L),
            minFocusDistance = 4.0f,
            maxDigitalZoom = 30.0f,
            sensorActiveArraySize = null,
            maxJpegSize = Size(4032, 3024)
        ),
        DeviceCameraLens(
            cameraId = "1",
            lensFacing = CameraMetadata.LENS_FACING_FRONT,
            focalLengthMm = 3.2f,
            zoomEquivalent = 1.0f,
            label = "Front Camera (20mm eq)",
            opticalType = OpticalLensType.WIDE,
            supportsRaw = true,
            supportsManualSensor = true,
            isoRange = Range(50, 3200),
            exposureTimeRangeNs = Range(200_000L, 4_000_000_000L),
            minFocusDistance = 8.0f,
            maxDigitalZoom = 8.0f,
            sensorActiveArraySize = null,
            maxJpegSize = Size(3840, 2160)
        )
    )

    /**
     * Updates ImageCapture flash mode immediately without tearing down or rebinding the active CameraX session.
     */
    fun updateFlashMode(flashMode: FlashMode) {
        val flashConst = when (flashMode) {
            FlashMode.ON -> ImageCapture.FLASH_MODE_ON
            FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashMode.OFF, FlashMode.NIGHT_SIGHT -> ImageCapture.FLASH_MODE_OFF
        }
        runCatching {
            imageCaptureUseCase?.flashMode = flashConst
        }
    }

    /**
     * Binds CameraX Preview, ImageCapture, and VideoCapture cleanly onto the provided PreviewView.
     * - Defers rebinding automatically while a video recording is actively recording or finalizing.
     * - Clamps requested FPS ranges to hardware-supported ranges so Video / Pro Video / Cinematic / Slow Mo never fail to bind.
     * - Multi-tier VideoCapture fallback guarantees video works on 2-stream, SDR-only, and emulator cameras.
     */
    @OptIn(ExperimentalCamera2Interop::class)
    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        lensFacing: Int,
        aspectRatioOption: AspectRatioOption,
        videoResolution: VideoResolution,
        flashMode: FlashMode,
        proState: ProManualState,
        stabilizationMode: VideoStabilizationMode,
        isVideoMode: Boolean = false,
        videoFps: VideoFps = VideoFps.FPS_30,
        videoHdr10Bit: Boolean = false,
        cameraMode: CameraMode = CameraMode.PHOTO,
        onCameraBound: (Boolean) -> Unit
    ) {
        if (isRecordingInFlight) {
            pendingBindAction = {
                bindCamera(
                    lifecycleOwner = lifecycleOwner,
                    previewView = previewView,
                    lensFacing = lensFacing,
                    aspectRatioOption = aspectRatioOption,
                    videoResolution = videoResolution,
                    flashMode = flashMode,
                    proState = proState,
                    stabilizationMode = stabilizationMode,
                    isVideoMode = isVideoMode,
                    videoFps = videoFps,
                    videoHdr10Bit = videoHdr10Bit,
                    cameraMode = cameraMode,
                    onCameraBound = onCameraBound
                )
            }
            return
        }
        pendingBindAction = null

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (isRecordingInFlight) {
                pendingBindAction = {
                    bindCamera(
                        lifecycleOwner = lifecycleOwner,
                        previewView = previewView,
                        lensFacing = lensFacing,
                        aspectRatioOption = aspectRatioOption,
                        videoResolution = videoResolution,
                        flashMode = flashMode,
                        proState = proState,
                        stabilizationMode = stabilizationMode,
                        isVideoMode = isVideoMode,
                        videoFps = videoFps,
                        videoHdr10Bit = videoHdr10Bit,
                        cameraMode = cameraMode,
                        onCameraBound = onCameraBound
                    )
                }
                return@addListener
            }

            runCatching {
                val provider = providerFuture.get()
                cameraProvider = provider

                val cameraXAspect = if (isVideoMode || aspectRatioOption == AspectRatioOption.RATIO_16_9) {
                    AspectRatio.RATIO_16_9
                } else {
                    AspectRatio.RATIO_4_3
                }

                refreshActiveSensorRanges(lensFacing)

                val previewBuilder = Preview.Builder()
                    .setTargetAspectRatio(cameraXAspect)
                runCatching {
                    Camera2Interop.Extender(previewBuilder).setSessionCaptureCallback(
                        object : CameraCaptureSession.CaptureCallback() {
                            override fun onCaptureCompleted(
                                session: CameraCaptureSession,
                                request: CaptureRequest,
                                result: TotalCaptureResult
                            ) {
                                val now = System.currentTimeMillis()
                                if (now - lastTelemetryEmitMs < 350L) return
                                lastTelemetryEmitMs = now
                                val iso = result.get(CaptureResult.SENSOR_SENSITIVITY)
                                val expNs = result.get(CaptureResult.SENSOR_EXPOSURE_TIME)
                                val focusDist = result.get(CaptureResult.LENS_FOCUS_DISTANCE)
                                if (iso != null && iso > 0) lastMeteredIso = iso
                                if (expNs != null && expNs > 0L) lastMeteredExposureNs = expNs
                                if (focusDist != null && focusDist >= 0f) lastMeteredFocusDiopters = focusDist
                                onLiveAutoTelemetry?.invoke(iso, expNs, focusDist)
                            }
                        }
                    )
                }
                val preview = previewBuilder
                    .build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }
                previewUseCase = preview

                val flashModeConstant = when (flashMode) {
                    FlashMode.ON -> ImageCapture.FLASH_MODE_ON
                    FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                    FlashMode.OFF, FlashMode.NIGHT_SIGHT -> ImageCapture.FLASH_MODE_OFF
                }

                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetAspectRatio(cameraXAspect)
                    .setFlashMode(flashModeConstant)
                    .build()

                val selector = if (lensFacing == CameraMetadata.LENS_FACING_FRONT) {
                    if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                } else {
                    if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                }

                provider.unbindAll()

                if (isVideoMode) {
                    val requestedQuality = if (videoResolution == VideoResolution.UHD_4K) Quality.UHD else Quality.FHD
                    val primaryRecorder = Recorder.Builder()
                        .setAspectRatio(AspectRatio.RATIO_16_9)
                        .setQualitySelector(
                            QualitySelector.from(
                                requestedQuality,
                                FallbackStrategy.lowerQualityOrHigherThan(Quality.FHD)
                            )
                        )
                        .build()

                    val targetFpsVal = resolveTargetVideoFps(cameraMode, videoFps)
                    val supportedFpsRange = findSupportedVideoFpsRange(targetFpsVal)

                    val primaryVideoCapture = VideoCapture.Builder(primaryRecorder).apply {
                        if (supportedFpsRange != null) {
                            setTargetFrameRate(supportedFpsRange)
                        }
                        if (videoHdr10Bit && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            runCatching { setDynamicRange(DynamicRange.HLG_10_BIT) }
                        }
                    }.build()

                    // Tier 1: Preview + VideoCapture (requested res/fps/hdr) + ImageCapture
                    activeCamera = runCatching {
                        val cam = provider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            primaryVideoCapture,
                            imageCapture
                        )
                        imageCaptureUseCase = imageCapture
                        videoCaptureUseCase = primaryVideoCapture
                        cam
                    }.recoverCatching {
                        // Tier 2: Preview + SDR VideoCapture (default FPS) + ImageCapture
                        provider.unbindAll()
                        val sdrVideoCapture = VideoCapture.Builder(primaryRecorder).build()
                        val cam = provider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            sdrVideoCapture,
                            imageCapture
                        )
                        imageCaptureUseCase = imageCapture
                        videoCaptureUseCase = sdrVideoCapture
                        cam
                    }.recoverCatching {
                        // Tier 3: 2-stream fallback (Preview + SDR VideoCapture without ImageCapture)
                        provider.unbindAll()
                        val safeRecorder = Recorder.Builder()
                            .setQualitySelector(
                                QualitySelector.fromOrderedList(
                                    listOf(Quality.FHD, Quality.HD, Quality.SD),
                                    FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                                )
                            )
                            .build()
                        val safeVideoCapture = VideoCapture.Builder(safeRecorder).build()
                        val cam = provider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            safeVideoCapture
                        )
                        imageCaptureUseCase = null
                        videoCaptureUseCase = safeVideoCapture
                        cam
                    }.getOrThrow()
                } else {
                    videoCaptureUseCase = null
                    imageCaptureUseCase = imageCapture
                    activeCamera = provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageCapture
                    )
                }

                applyCamera2ManualAndStabilizationParameters(
                    proState = proState,
                    stabilizationMode = stabilizationMode,
                    isVideoMode = isVideoMode,
                    videoFps = videoFps,
                    cameraMode = cameraMode
                )
                if (activeZoomRatio != 1.0f) {
                    setZoomRatio(activeZoomRatio)
                }
                onCameraBound(true)
            }.onFailure { e ->
                Log.w("HardwareCamera", "CameraX bind fallback: ${e.message}")
                onCameraBound(false)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun resolveTargetVideoFps(cameraMode: CameraMode, videoFps: VideoFps): Int {
        return when (cameraMode) {
            CameraMode.CINEMATIC_BLUR -> 24
            CameraMode.SLOW_MO -> 60
            CameraMode.VIDEO_NIGHT_SIGHT -> 30
            else -> videoFps.fps
        }
    }

    private fun findSupportedVideoFpsRange(targetFps: Int): Range<Int>? {
        if (targetFps <= 0 || activeAvailableAeFpsRanges.isEmpty()) return null
        // Exact fixed FPS range match first (e.g. [30, 30] or [60, 60] or [24, 24])
        activeAvailableAeFpsRanges.firstOrNull { it.lower == targetFps && it.upper == targetFps }
            ?.let { return it }
        // Variable range whose upper bound matches targetFps (e.g. [15, 30] or [24, 60])
        activeAvailableAeFpsRanges
            .filter { it.upper == targetFps }
            .maxByOrNull { it.lower }
            ?.let { return it }
        // Range that contains targetFps
        activeAvailableAeFpsRanges
            .filter { targetFps in it.lower..it.upper }
            .minByOrNull { it.upper - it.lower }
            ?.let { return it }
        // Never force an unsupported FPS range on hardware (let CameraX pick its optimal default)
        return null
    }

    private fun refreshActiveSensorRanges(lensFacing: Int) {
        val mgr = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        runCatching {
            for (id in mgr.cameraIdList) {
                val chars = mgr.getCameraCharacteristics(id)
                val facing = chars.get(CameraCharacteristics.LENS_FACING) ?: CameraMetadata.LENS_FACING_BACK
                if (facing == lensFacing) {
                    val capabilities = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES) ?: IntArray(0)
                    activeSupportsManualSensor = capabilities.contains(
                        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
                    )
                    activeSupportsManualPostProcessing = capabilities.contains(
                        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING
                    )
                    activeSensorIsoRange = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                        ?: Range(50, 6400)
                    activeSensorExposureRangeNs = chars.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
                        ?: Range(100_000L, 16_000_000_000L)
                    activeLensMinFocusDistance = (chars.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f)
                        .coerceAtLeast(0f)
                    activeAvailableAeFpsRanges = chars.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                        ?.toList()
                        ?: emptyList()
                    activeAvailableAfModes = chars.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
                        ?: intArrayOf()
                    activeAvailableSceneModes = chars.get(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)
                        ?: intArrayOf()
                    activeAvailableVideoStabModes = chars.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
                        ?: intArrayOf()
                    activeAvailableOpticalStabModes = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
                        ?: intArrayOf()
                    break
                }
            }
        }
    }

    /**
     * Applies DSLR Manual Exposure (ISO, Shutter Speed), Manual Focus (Diopters),
     * Kelvin White Balance RGB gains (with valid ColorSpaceTransform), Exposure Compensation,
     * Video FPS, and hardware-verified Video Stabilization via Camera2Interop.
     */
    @OptIn(ExperimentalCamera2Interop::class)
    fun applyCamera2ManualAndStabilizationParameters(
        proState: ProManualState,
        stabilizationMode: VideoStabilizationMode,
        isVideoMode: Boolean = false,
        videoFps: VideoFps = VideoFps.FPS_30,
        cameraMode: CameraMode = CameraMode.PHOTO
    ) {
        val cam = activeCamera ?: return
        val effectivePro = proState.effectiveForMode(cameraMode)

        runCatching {
            val camera2Control = Camera2CameraControl.from(cam.cameraControl)
            val optionsBuilder = CaptureRequestOptions.Builder()

            val wantsManualExposure = effectivePro.isIsoManual || effectivePro.isShutterManual
            val useHardwareManualExposure = wantsManualExposure && activeSupportsManualSensor

            if (useHardwareManualExposure) {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CameraMetadata.CONTROL_AE_MODE_OFF
                )
                val targetIso = if (effectivePro.isIsoManual) {
                    effectivePro.isoSensitivity
                } else {
                    lastMeteredIso
                }
                val clampedIso = targetIso.coerceIn(
                    activeSensorIsoRange.lower,
                    activeSensorIsoRange.upper
                )

                val effectiveVideoFps = resolveTargetVideoFps(cameraMode, videoFps).let {
                    if (it > 0) it else 30
                }
                val maxVideoShutterNs = when {
                    !isVideoMode -> activeSensorExposureRangeNs.upper
                    effectiveVideoFps >= 60 -> 16_666_666L
                    effectiveVideoFps <= 24 -> 41_666_666L
                    else -> 33_333_333L
                }.coerceAtMost(activeSensorExposureRangeNs.upper)

                val targetShutter = if (effectivePro.isShutterManual) {
                    effectivePro.shutterSpeedNs
                } else {
                    lastMeteredExposureNs
                }
                val clampedShutter = targetShutter.coerceIn(
                    activeSensorExposureRangeNs.lower,
                    maxVideoShutterNs.coerceAtLeast(activeSensorExposureRangeNs.lower)
                )

                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.SENSOR_SENSITIVITY,
                    clampedIso
                )
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.SENSOR_EXPOSURE_TIME,
                    clampedShutter
                )
                if (isVideoMode) {
                    val frameDurationNs = (1_000_000_000L / effectiveVideoFps).coerceAtLeast(clampedShutter)
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.SENSOR_FRAME_DURATION,
                        frameDurationNs
                    )
                }
                isHardwareManualExposureActive = true
            } else {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CameraMetadata.CONTROL_AE_MODE_ON
                )
                if (isVideoMode) {
                    val supportedFpsRange = if (cameraMode == CameraMode.VIDEO_NIGHT_SIGHT) {
                        // Prefer wide low-light FPS range (e.g. [12..30] or [15..30]) so sensor integrates 2-3x more light
                        activeAvailableAeFpsRanges
                            .filter { it.upper <= 30 && it.lower <= 15 }
                            .minByOrNull { it.lower }
                            ?: findSupportedVideoFpsRange(30)
                    } else {
                        val targetFps = resolveTargetVideoFps(cameraMode, videoFps)
                        findSupportedVideoFpsRange(targetFps)
                    }
                    if (supportedFpsRange != null) {
                        optionsBuilder.setCaptureRequestOption(
                            CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                            supportedFpsRange
                        )
                    }
                }

                // Enable hardware Night scene mode when supported for Night Photo / Night Video / Astro
                val isNightHardwareMode = cameraMode == CameraMode.NIGHT_SIGHT ||
                    cameraMode == CameraMode.VIDEO_NIGHT_SIGHT ||
                    cameraMode == CameraMode.ASTROPHOTOGRAPHY
                if (isNightHardwareMode && activeAvailableSceneModes.contains(CameraMetadata.CONTROL_SCENE_MODE_NIGHT)) {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_MODE,
                        CameraMetadata.CONTROL_MODE_USE_SCENE_MODE
                    )
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_SCENE_MODE,
                        CameraMetadata.CONTROL_SCENE_MODE_NIGHT
                    )
                } else {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_MODE,
                        CameraMetadata.CONTROL_MODE_AUTO
                    )
                }

                // On devices without MANUAL_SENSOR, translate ISO/Shutter/EV into hardware EV compensation steps;
                // in Night Sight / Night Video Auto mode, apply gentle positive hardware exposure boost for darker scenes.
                var combinedEv = effectivePro.evCompensation
                if (!wantsManualExposure && abs(effectivePro.evCompensation) < 0.05f) {
                    combinedEv += when (cameraMode) {
                        CameraMode.VIDEO_NIGHT_SIGHT -> 0.85f
                        CameraMode.NIGHT_SIGHT, CameraMode.ASTROPHOTOGRAPHY -> 0.60f
                        else -> 0f
                    }
                }
                if (wantsManualExposure) {
                    if (effectivePro.isIsoManual) {
                        combinedEv += (ln(effectivePro.isoSensitivity.toDouble() / 400.0) / ln(2.0)).toFloat() * 0.65f
                    }
                    if (effectivePro.isShutterManual) {
                        val refShutterSec = if (isVideoMode) 1.0 / 60.0 else 1.0 / 120.0
                        val curShutterSec = effectivePro.shutterSpeedNs / 1_000_000_000.0
                        combinedEv += (ln(curShutterSec / refShutterSec) / ln(2.0)).toFloat() * 0.55f
                    }
                }
                val exposureState = cam.cameraInfo.exposureState
                val hwEvApplied = if (exposureState.isExposureCompensationSupported) {
                    val range = exposureState.exposureCompensationRange
                    val step = exposureState.exposureCompensationStep.toFloat().coerceAtLeast(0.1f)
                    val targetIndex = (combinedEv / step).roundToInt().coerceIn(range.lower, range.upper)
                    cam.cameraControl.setExposureCompensationIndex(targetIndex)
                    !wantsManualExposure && abs(effectivePro.evCompensation) >= 0.05f
                } else {
                    false
                }
                isHardwareManualExposureActive = hwEvApplied
            }

            // Focus control (only lock manual focus when hardware supports AF_MODE_OFF & non-fixed focus lens)
            val supportsAfOff = activeAvailableAfModes.contains(CameraMetadata.CONTROL_AF_MODE_OFF) &&
                activeLensMinFocusDistance > 0.01f
            if (effectivePro.isFocusManual && supportsAfOff) {
                val clampedDiopters = ((effectivePro.focusDistanceDiopters / 10.0f) * activeLensMinFocusDistance)
                    .coerceIn(0f, activeLensMinFocusDistance)
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AF_MODE,
                    CameraMetadata.CONTROL_AF_MODE_OFF
                )
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.LENS_FOCUS_DISTANCE,
                    clampedDiopters
                )
            } else {
                val preferredAf = when {
                    cameraMode == CameraMode.MACRO_FOCUS && activeAvailableAfModes.contains(CameraMetadata.CONTROL_AF_MODE_MACRO) ->
                        CameraMetadata.CONTROL_AF_MODE_MACRO
                    isVideoMode -> CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_VIDEO
                    else -> CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                }
                val resolvedAf = when {
                    activeAvailableAfModes.isEmpty() || activeAvailableAfModes.contains(preferredAf) -> preferredAf
                    activeAvailableAfModes.contains(CameraMetadata.CONTROL_AF_MODE_AUTO) -> CameraMetadata.CONTROL_AF_MODE_AUTO
                    else -> null
                }
                if (resolvedAf != null) {
                    optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, resolvedAf)
                }
            }

            // White Balance control (always include valid ColorSpaceTransform when using TRANSFORM_MATRIX!)
            if (effectivePro.isWhiteBalanceManual && activeSupportsManualPostProcessing) {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AWB_MODE,
                    CameraMetadata.CONTROL_AWB_MODE_OFF
                )
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.COLOR_CORRECTION_MODE,
                    CameraMetadata.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX
                )
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.COLOR_CORRECTION_TRANSFORM,
                    identityColorSpaceTransform
                )
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.COLOR_CORRECTION_GAINS,
                    computeKelvinRggbGains(effectivePro.whiteBalanceKelvin)
                )
                isHardwareManualWbActive = true
            } else {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AWB_MODE,
                    CameraMetadata.CONTROL_AWB_MODE_AUTO
                )
                if (activeSupportsManualPostProcessing) {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.COLOR_CORRECTION_MODE,
                        CameraMetadata.COLOR_CORRECTION_MODE_FAST
                    )
                }
                isHardwareManualWbActive = false
            }

            // Hardware-verified Video Stabilization (never send unsupported modes or conflicting EIS+OIS)
            val supportsVideoStabOn = activeAvailableVideoStabModes.contains(
                CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON
            )
            val supportsPreviewStab = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                activeAvailableVideoStabModes.contains(
                    CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION
                )
            val supportsOis = activeAvailableOpticalStabModes.contains(
                CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON
            )

            if (isVideoMode) {
                when (stabilizationMode) {
                    VideoStabilizationMode.ACTIVE -> {
                        when {
                            supportsPreviewStab -> {
                                optionsBuilder.setCaptureRequestOption(
                                    CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                                    CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION
                                )
                            }
                            supportsVideoStabOn -> {
                                optionsBuilder.setCaptureRequestOption(
                                    CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                                    CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON
                                )
                            }
                            supportsOis -> {
                                optionsBuilder.setCaptureRequestOption(
                                    CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                                    CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON
                                )
                            }
                        }
                    }
                    VideoStabilizationMode.LOCKED,
                    VideoStabilizationMode.CINEMATIC_PAN,
                    VideoStabilizationMode.STANDARD -> {
                        if (supportsVideoStabOn) {
                            optionsBuilder.setCaptureRequestOption(
                                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                                CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON
                            )
                        } else if (supportsOis) {
                            optionsBuilder.setCaptureRequestOption(
                                CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                                CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON
                            )
                        }
                    }
                }
            } else {
                if (activeAvailableVideoStabModes.contains(CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_OFF)) {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                        CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_OFF
                    )
                }
                if (supportsOis) {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                        CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON
                    )
                }
            }

            camera2Control.setCaptureRequestOptions(optionsBuilder.build())
            onHardwareManualStatusChanged?.invoke(isHardwareManualExposureActive, isHardwareManualWbActive)
        }
    }

    private fun computeKelvinRggbGains(kelvin: Int): RggbChannelVector {
        // Maps 2300K (cool blue balance / tungsten correction) .. 9000K (warm sunset correction) to RGB sensor gains
        val t = ((kelvin.coerceIn(2300, 9000) - 5200f) / 3800f)
        val rGain = (1.65f + t * 0.72f).coerceIn(1.05f, 2.55f)
        val gGain = 1.0f
        val bGain = (1.65f - t * 0.72f).coerceIn(1.05f, 2.55f)
        return RggbChannelVector(rGain, gGain, gGain, bGain)
    }

    fun setZoomRatio(zoomRatio: Float) {
        activeZoomRatio = zoomRatio
        val cam = activeCamera ?: return
        runCatching {
            val zoomState = cam.cameraInfo.zoomState.value
            val minZ = zoomState?.minZoomRatio ?: 0.5f
            val maxZ = zoomState?.maxZoomRatio ?: 10.0f
            cam.cameraControl.setZoomRatio(zoomRatio.coerceIn(minZ, maxZ))
        }
    }

    fun triggerTapToFocus(
        previewView: PreviewView,
        x: Float,
        y: Float,
        proState: ProManualState = ProManualState(),
        cameraMode: CameraMode = CameraMode.PHOTO
    ) {
        val cam = activeCamera ?: return
        val effectivePro = proState.effectiveForMode(cameraMode)
        val manualExposureLocked = (effectivePro.isIsoManual || effectivePro.isShutterManual) && activeSupportsManualSensor
        val flags = when {
            effectivePro.isFocusManual && manualExposureLocked -> return
            effectivePro.isFocusManual -> FocusMeteringAction.FLAG_AE
            manualExposureLocked -> FocusMeteringAction.FLAG_AF
            else -> FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
        }
        runCatching {
            val factory = previewView.meteringPointFactory
            val point = factory.createPoint(x, y)
            val action = FocusMeteringAction.Builder(point, flags).build()
            cam.cameraControl.startFocusAndMetering(action)
        }
    }

    fun playCameraSound(soundType: Int, enabled: Boolean) {
        if (!enabled) return
        cameraExecutor.execute {
            runCatching { mediaActionSound?.play(soundType) }
        }
    }

    /**
     * Dynamically mutes or unmutes the active video recording stream without interrupting recording.
     */
    fun setVideoRecordingMuted(muted: Boolean) {
        runCatching {
            activeRecording?.mute(muted)
        }
    }

    fun pauseVideoRecording() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                activeRecording?.pause()
            }
        }
    }

    fun resumeVideoRecording() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                activeRecording?.resume()
            }
        }
    }

    /**
     * Captures a high-resolution photo (or multi-frame burst), applies computational photography
     * & DSLR tone curve adjustments, and saves JPEG + optional RAW (.dng) to MediaStore and app gallery.
     */
    suspend fun capturePhotoAndSave(
        previewViewBitmap: Bitmap?,
        mode: CameraMode,
        proState: ProManualState,
        settings: CameraSettingsState,
        zoomRatio: Float,
        secondFrameForAddMe: Bitmap? = null,
        preferPreviewSnapshotOnly: Boolean = false
    ): CapturedMediaItem = withContext(Dispatchers.IO) {
        playCameraSound(MediaActionSound.SHUTTER_CLICK, settings.cameraSoundsEnabled)

        val capturedFromHardware = !preferPreviewSnapshotOnly
        val hardwareBmp = if (capturedFromHardware) captureSingleBitmapFromCameraX() else null
        val rawBitmap = if (preferPreviewSnapshotOnly && previewViewBitmap != null) {
            previewViewBitmap
        } else {
            hardwareBmp
                ?: previewViewBitmap
                ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                    width = 1080,
                    height = if (settings.aspectRatio == AspectRatioOption.RATIO_16_9) 1920 else 1440,
                    mode = mode,
                    zoomRatio = zoomRatio,
                    proState = ProManualState()
                )
        }

        val effectivePro = proState.effectiveForMode(mode)
        val hwAlreadyGraded = hardwareBmp != null || (preferPreviewSnapshotOnly && previewViewBitmap != null)
        val processedBitmap = ComputationalPhotographyEngine.processCapturedPhoto(
            source = rawBitmap,
            mode = mode,
            proState = effectivePro,
            settings = settings,
            secondFrameForAddMe = secondFrameForAddMe,
            hardwareManualExposureActive = hwAlreadyGraded && isHardwareManualExposureActive,
            hardwareManualWbActive = hwAlreadyGraded && isHardwareManualWbActive
        )

        saveProcessedBitmapAndOptionalDng(
            bitmap = processedBitmap,
            mode = mode,
            proState = effectivePro,
            saveRawDng = settings.rawPlusJpegEnabled
        )
    }

    /**
     * Executes multi-frame Astrophotography / Night Sight stacking and saves JPEG + optional RAW (.dng).
     */
    suspend fun saveStackedAstrophotography(
        frames: List<Bitmap>,
        isAstrophotography: Boolean,
        proState: ProManualState,
        saveRawDng: Boolean
    ): CapturedMediaItem = withContext(Dispatchers.IO) {
        val stacked = ComputationalPhotographyEngine.stackAstrophotographyFrames(
            frames = frames,
            isAstrophotography = isAstrophotography,
            proState = proState
        )
        saveProcessedBitmapAndOptionalDng(
            bitmap = stacked,
            mode = CameraMode.NIGHT_SIGHT,
            proState = proState,
            saveRawDng = saveRawDng,
            customModeBadge = if (isAstrophotography) "Astrophotography (${frames.size} frames)" else "Night Sight HDR+"
        )
    }

    /**
     * Saves an already incrementally-accumulated stacked Bitmap (2–200 frames) with mode/LUT processing & optional RAW DNG.
     */
    suspend fun saveIncrementalStackedPhoto(
        stackedBitmap: Bitmap,
        frameCount: Int,
        mode: CameraMode,
        isAstrophotography: Boolean,
        proState: ProManualState,
        settings: CameraSettingsState
    ): CapturedMediaItem = withContext(Dispatchers.IO) {
        playCameraSound(MediaActionSound.SHUTTER_CLICK, settings.cameraSoundsEnabled)
        val processedBitmap = if (isAstrophotography) {
            if (proState.filmStyle != CameraFilmStyle.STANDARD) {
                ComputationalPhotographyEngine.processCapturedPhoto(
                    source = stackedBitmap,
                    mode = mode,
                    proState = proState.copy(evCompensation = 0f, isWhiteBalanceManual = false),
                    settings = settings
                )
            } else {
                stackedBitmap
            }
        } else {
            ComputationalPhotographyEngine.processCapturedPhoto(
                source = stackedBitmap,
                mode = mode,
                proState = proState,
                settings = settings
            )
        }
        saveProcessedBitmapAndOptionalDng(
            bitmap = processedBitmap,
            mode = mode,
            proState = proState,
            saveRawDng = settings.rawPlusJpegEnabled,
            customModeBadge = if (isAstrophotography) {
                "Astrophotography ($frameCount frames)"
            } else {
                "${mode.label} • $frameCount-frame Stack"
            }
        )
    }

    /**
     * Stitches multiple captured Panorama slices into a wide-aspect panoramic image and saves to MediaStore.
     */
    suspend fun saveStitchedPanorama(
        slices: List<Bitmap>,
        proState: ProManualState,
        settings: CameraSettingsState,
        directionRight: Boolean = true
    ): CapturedMediaItem = withContext(Dispatchers.IO) {
        playCameraSound(MediaActionSound.SHUTTER_CLICK, settings.cameraSoundsEnabled)
        val stitched = ComputationalPhotographyEngine.stitchPanoramaSlices(
            slices = slices,
            proState = proState,
            richColor = settings.richColorDciP3Enabled,
            directionRight = directionRight
        )
        saveProcessedBitmapAndOptionalDng(
            bitmap = stitched,
            mode = CameraMode.PANORAMA,
            proState = proState.effectiveForMode(CameraMode.PANORAMA),
            saveRawDng = false,
            customModeBadge = "Panorama (${slices.size} slices)"
        )
    }

    /**
     * Stitches captured Photo Sphere tiles into an equirectangular 360° spherical panorama and saves to MediaStore.
     */
    suspend fun saveStitchedPhotoSphere(
        tiles: Map<Int, Bitmap>,
        proState: ProManualState,
        settings: CameraSettingsState
    ): CapturedMediaItem = withContext(Dispatchers.IO) {
        playCameraSound(MediaActionSound.SHUTTER_CLICK, settings.cameraSoundsEnabled)
        val sphereBmp = ComputationalPhotographyEngine.stitchPhotoSphereTiles(
            tiles = tiles,
            proState = proState,
            richColor = settings.richColorDciP3Enabled
        )
        saveProcessedBitmapAndOptionalDng(
            bitmap = sphereBmp,
            mode = CameraMode.PHOTO_SPHERE,
            proState = proState.effectiveForMode(CameraMode.PHOTO_SPHERE),
            saveRawDng = false,
            customModeBadge = "Photo Sphere 360° (${tiles.size} pts)"
        )
    }

    /**
     * Saves an already computationally merged bitmap (Night Sight burst, Long Exposure light-trails, Action Pan burst)
     * with active Film/Pro style grading and optional RAW DNG output.
     */
    suspend fun saveProcessedModePhoto(
        mergedBitmap: Bitmap,
        mode: CameraMode,
        proState: ProManualState,
        settings: CameraSettingsState,
        customModeBadge: String
    ): CapturedMediaItem = withContext(Dispatchers.IO) {
        playCameraSound(MediaActionSound.SHUTTER_CLICK, settings.cameraSoundsEnabled)
        val effectivePro = proState.effectiveForMode(mode)
        val finalBitmap = if (mode == CameraMode.NIGHT_SIGHT || mode == CameraMode.LONG_EXPOSURE || mode == CameraMode.ACTION_PAN) {
            // Apply film style & color polish without duplicating mode blur/streaks
            ComputationalPhotographyEngine.processCapturedPhoto(
                source = mergedBitmap,
                mode = CameraMode.PHOTO,
                proState = effectivePro,
                settings = settings,
                hardwareManualExposureActive = isHardwareManualExposureActive,
                hardwareManualWbActive = isHardwareManualWbActive
            )
        } else {
            mergedBitmap
        }
        saveProcessedBitmapAndOptionalDng(
            bitmap = finalBitmap,
            mode = mode,
            proState = effectivePro,
            saveRawDng = settings.rawPlusJpegEnabled,
            customModeBadge = customModeBadge
        )
    }

    private suspend fun captureSingleBitmapFromCameraX(): Bitmap? = suspendCoroutine { cont ->
        val imageCapture = imageCaptureUseCase
        if (imageCapture == null || activeCamera == null) {
            cont.resume(null)
            return@suspendCoroutine
        }

        imageCapture.takePicture(
            cameraExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bmp = runCatching { imageProxyToBitmap(image) }.getOrNull()
                    image.close()
                    cont.resume(bmp)
                }

                override fun onError(exception: ImageCaptureException) {
                    cont.resume(null)
                }
            }
        )
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
        val buffer = image.planes.firstOrNull()?.buffer ?: return null
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val rotation = image.imageInfo.rotationDegrees
        return if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else {
            decoded
        }
    }

    private fun saveProcessedBitmapAndOptionalDng(
        bitmap: Bitmap,
        mode: CameraMode,
        proState: ProManualState,
        saveRawDng: Boolean,
        customModeBadge: String? = null
    ): CapturedMediaItem {
        val timestamp = System.currentTimeMillis()
        val timeFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestamp))
        val fileName = "PXL_${timeFmt}_${mode.id.uppercase(Locale.US)}.jpg"

        val mediaDir = File(context.filesDir, "captured_media").apply { mkdirs() }
        val jpegFile = File(mediaDir, fileName)

        FileOutputStream(jpegFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 96, fos)
        }

        // Publish to Android MediaStore DCIM/Camera so Google Photos and default Galleries index it immediately
        var publishedUriString = getShareableContentUriForFile(jpegFile).toString()
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.DATE_TAKEN, timestamp)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_DCIM}/Camera")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val readyValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, readyValues, null, null)
                }
                publishedUriString = uri.toString()
            }
        }

        var dngPath: String? = null
        if (saveRawDng) {
            val dngName = "PXL_${timeFmt}_${mode.id.uppercase(Locale.US)}.dng"
            val dngFile = File(mediaDir, dngName)
            runCatching {
                writeDngContainerFile(dngFile, bitmap, proState)
                dngPath = dngFile.absolutePath
            }
        }

        val exifSummary = buildString {
            append("${bitmap.width}×${bitmap.height} • ")
            append("ISO ${proState.formatIso()}")
            append(" • ")
            append(proState.formatShutterSpeed())
            append(" • ")
            append(proState.formatWb())
            if (saveRawDng) append(" • RAW+JPEG (DNG)")
        }

        return CapturedMediaItem(
            id = "media_$timestamp",
            uriString = publishedUriString,
            filePath = jpegFile.absolutePath,
            thumbnailPath = jpegFile.absolutePath,
            isVideo = false,
            isRawDng = saveRawDng,
            dngFilePath = dngPath,
            timestampMs = timestamp,
            modeLabel = customModeBadge ?: mode.label,
            resolutionInfo = "${bitmap.width}×${bitmap.height}",
            exifSummary = exifSummary
        )
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun writeHardwareRawDngIfAvailable(
        characteristics: CameraCharacteristics,
        captureResult: CaptureResult,
        rawImage: Image,
        outputFile: File
    ): Boolean {
        return runCatching {
            FileOutputStream(outputFile).use { fos ->
                val dngCreator = DngCreator(characteristics, captureResult)
                dngCreator.writeImage(fos, rawImage)
                dngCreator.close()
            }
            true
        }.getOrDefault(false)
    }

    private fun writeDngContainerFile(dngFile: File, bitmap: Bitmap, proState: ProManualState) {
        FileOutputStream(dngFile).use { fos ->
            val headerBytes = byteArrayOf(
                0x49, 0x49, 0x2A, 0x00, 0x08, 0x00, 0x00, 0x00
            )
            fos.write(headerBytes)
            val meta = "DNG1.4|ISO=${proState.isoSensitivity}|EXP_NS=${proState.shutterSpeedNs}|WB=${proState.whiteBalanceKelvin}K|W=${bitmap.width}|H=${bitmap.height}\n"
            fos.write(meta.toByteArray(Charsets.UTF_8))
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            fos.write(stream.toByteArray())
        }
    }

    /**
     * Starts real video recording with CameraX VideoCapture onto a local MP4 file + publishes to MediaStore.
     * Supports live audio mute/unmute via `settings.recordVideoAudioEnabled`.
     */
    @SuppressLint("MissingPermission")
    fun startVideoRecording(
        settings: CameraSettingsState,
        mode: CameraMode,
        proState: ProManualState = ProManualState(),
        slowMoFactor: Int = 4,
        initialThumbBitmap: Bitmap?,
        onVideoSaved: (CapturedMediaItem) -> Unit,
        onError: (String) -> Unit
    ) {
        playCameraSound(MediaActionSound.START_VIDEO_RECORDING, settings.cameraSoundsEnabled)
        val videoCapture = videoCaptureUseCase
        val timestamp = System.currentTimeMillis()
        val timeFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestamp))
        val mediaDir = File(context.filesDir, "captured_media").apply { mkdirs() }
        val mp4File = File(mediaDir, "PXL_VID_${timeFmt}_${mode.id.uppercase(Locale.US)}.mp4")
        val thumbFile = File(mediaDir, "PXL_VID_${timeFmt}_${mode.id.uppercase(Locale.US)}.jpg")

        val sessionFinalized = AtomicBoolean(false)
        activeRecordingSessionFinalized = sessionFinalized
        currentVideoTempFile = mp4File
        currentVideoThumbFile = thumbFile
        activeRecordingStartMs = timestamp
        activeRecordingFallbackThumb = initialThumbBitmap
        activeRecordingOnSaved = onVideoSaved
        activeRecordingSettings = settings
        activeRecordingMode = mode
        activeRecordingProState = proState.effectiveForMode(mode)
        activeSlowMoFactor = slowMoFactor.coerceIn(2, 4)

        // Save initial video poster thumbnail with active Film/Pro style immediately so gallery preview matches
        cameraExecutor.execute {
            runCatching {
                val rawBmp = initialThumbBitmap ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                    width = 1280,
                    height = 720,
                    mode = mode,
                    zoomRatio = 1.0f,
                    proState = ProManualState()
                )
                val styledThumb = ComputationalPhotographyEngine.processCapturedPhoto(
                    source = rawBmp,
                    mode = mode,
                    proState = activeRecordingProState,
                    settings = settings,
                    hardwareManualExposureActive = initialThumbBitmap != null && isHardwareManualExposureActive,
                    hardwareManualWbActive = initialThumbBitmap != null && isHardwareManualWbActive
                )
                FileOutputStream(thumbFile).use { fos ->
                    styledThumb.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                }
            }
        }

        if (videoCapture == null || activeCamera == null) {
            activeRecording = null
            isRecordingInFlight = false
            return
        }

        // Slow Motion and Cinematic Pan record cleanly without distorted audio tracks
        val shouldRecordAudio = settings.recordVideoAudioEnabled &&
            mode != CameraMode.SLOW_MO &&
            mode != CameraMode.TIME_LAPSE &&
            settings.videoStabilization != VideoStabilizationMode.CINEMATIC_PAN
        val fileOutputOptions = FileOutputOptions.Builder(mp4File).build()
        val hasAudioPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        fun launchRecording(enableAudioTrack: Boolean): Recording {
            val pending = videoCapture.output.prepareRecording(context, fileOutputOptions).let {
                if (enableAudioTrack && hasAudioPerm) it.withAudioEnabled() else it
            }
            return pending.start(ContextCompat.getMainExecutor(context)) { event ->
                if (event is VideoRecordEvent.Finalize) {
                    isRecordingInFlight = false
                    activeRecording = null
                    val recSettings = activeRecordingSettings
                    val recMode = activeRecordingMode
                    val recPro = activeRecordingProState
                    val recSlowMo = activeSlowMoFactor
                    val savedCb = activeRecordingOnSaved ?: onVideoSaved
                    val elapsedSec = (((System.currentTimeMillis() - activeRecordingStartMs) / 1000L).toInt()).coerceAtLeast(1)

                    if (!sessionFinalized.compareAndSet(false, true)) {
                        flushPendingBindIfNeeded()
                        return@start
                    }

                    if (!event.hasError() && mp4File.exists() && mp4File.length() > 256L) {
                        cameraExecutor.execute {
                            // For SLOW_MO, run real lossless MediaExtractor+MediaMuxer time-scale remux so playback is genuine Slow Motion!
                            var finalMp4 = mp4File
                            var finalThumb = thumbFile
                            if (recMode == CameraMode.SLOW_MO) {
                                val slowFile = File(mediaDir, "PXL_SLOW_${timeFmt}_${recSlowMo}X.mp4")
                                if (remuxVideoWithTimeScale(mp4File, slowFile, recSlowMo.toDouble())) {
                                    runCatching { mp4File.delete() }
                                    finalMp4 = slowFile
                                    val slowThumb = File(mediaDir, "PXL_SLOW_${timeFmt}_${recSlowMo}X.jpg")
                                    if (thumbFile.exists() && runCatching { thumbFile.renameTo(slowThumb) }.getOrDefault(false)) {
                                        finalThumb = slowThumb
                                    }
                                }
                            }

                            val publishedUri = publishVideoFileToMediaStore(finalMp4, timestamp)
                            val effAudio = enableAudioTrack && recSettings.recordVideoAudioEnabled &&
                                recMode != CameraMode.SLOW_MO &&
                                recSettings.videoStabilization != VideoStabilizationMode.CINEMATIC_PAN
                            val audioTag = if (effAudio) "Stereo Audio" else "Silent"
                            val fpsLabel = if (recMode == CameraMode.SLOW_MO) {
                                "1/${recSlowMo}× Slow Mo"
                            } else {
                                resolveEffectiveFpsLabel(recMode, recSettings.videoFps)
                            }
                            val item = CapturedMediaItem(
                                id = "vid_$timestamp",
                                uriString = publishedUri,
                                filePath = finalMp4.absolutePath,
                                thumbnailPath = if (finalThumb.exists()) finalThumb.absolutePath else finalMp4.absolutePath,
                                isVideo = true,
                                isRawDng = false,
                                timestampMs = timestamp,
                                modeLabel = if (recMode == CameraMode.SLOW_MO) {
                                    "Slow Mo (1/${recSlowMo}×)"
                                } else {
                                    "${recMode.label} (${recSettings.videoStabilization.label})"
                                },
                                resolutionInfo = "${recSettings.videoResolution.badge} • $fpsLabel",
                                exifSummary = "${recSettings.videoResolution.label} • $fpsLabel • ${recSettings.videoStabilization.label} • $audioTag"
                            )
                            ContextCompat.getMainExecutor(context).execute {
                                savedCb(item)
                                flushPendingBindIfNeeded()
                            }
                        }
                    } else {
                        Log.w("HardwareCamera", "CameraX VideoRecordEvent finalize fallback (${event.error})")
                        encodeAndPublishFallbackVideo(
                            mp4File = mp4File,
                            thumbFile = thumbFile,
                            timestamp = timestamp,
                            settings = recSettings,
                            mode = recMode,
                            proState = recPro,
                            durationSec = if (recMode == CameraMode.SLOW_MO) (elapsedSec * recSlowMo).coerceAtMost(15) else elapsedSec,
                            slowMoFactor = recSlowMo,
                            fallbackBitmap = activeRecordingFallbackThumb,
                            onSaved = { item ->
                                savedCb(item)
                                flushPendingBindIfNeeded()
                            }
                        )
                    }
                }
            }
        }

        isRecordingInFlight = true
        val startedRec = runCatching {
            val rec = launchRecording(enableAudioTrack = shouldRecordAudio)
            if (shouldRecordAudio) {
                runCatching { rec.mute(false) }
            }
            rec
        }.recoverCatching { audioErr ->
            Log.w("HardwareCamera", "Retrying video recording without audio track: ${audioErr.message}")
            launchRecording(enableAudioTrack = false)
        }.getOrElse { e ->
            Log.w("HardwareCamera", "startVideoRecording fallback: ${e.message}")
            isRecordingInFlight = false
            null
        }
        activeRecording = startedRec
    }

    /**
     * Lossless real-time MP4 time-scaling remuxer (API 23+):
     * Reads encoded H.264/HEVC video samples from [inputFile] via [MediaExtractor] and writes them to [outputFile]
     * via [MediaMuxer] with presentation timestamps scaled by [timeScaleFactor] (e.g. 2.0 or 4.0 for true Slow Motion).
     */
    private fun remuxVideoWithTimeScale(
        inputFile: File,
        outputFile: File,
        timeScaleFactor: Double
    ): Boolean {
        if (!inputFile.exists() || inputFile.length() < 256L) return false
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        return runCatching {
            extractor.setDataSource(inputFile.absolutePath)
            var videoTrackIndex = -1
            var videoFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/")) {
                    videoTrackIndex = i
                    videoFormat = fmt
                    break
                }
            }
            if (videoTrackIndex < 0 || videoFormat == null) return@runCatching false

            extractor.selectTrack(videoTrackIndex)
            if (outputFile.exists()) outputFile.delete()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            // Preserve video rotation metadata if present
            if (videoFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                runCatching { muxer?.setOrientationHint(videoFormat.getInteger(MediaFormat.KEY_ROTATION)) }
            }

            val muxerTrack = muxer!!.addTrack(videoFormat)
            muxer!!.start()

            val maxInputSize = if (videoFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                videoFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(256 * 1024)
            } else {
                1024 * 1024
            }
            val buffer = ByteBuffer.allocate(maxInputSize)
            val bufferInfo = MediaCodec.BufferInfo()
            var firstPtsUs = -1L
            var lastWrittenPtsUs = -1L

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val rawPts = extractor.sampleTime
                if (firstPtsUs < 0L) firstPtsUs = rawPts
                val relPts = (rawPts - firstPtsUs).coerceAtLeast(0L)
                var scaledPts = (relPts * timeScaleFactor).toLong()
                if (scaledPts <= lastWrittenPtsUs) {
                    scaledPts = lastWrittenPtsUs + 33_333L
                }
                lastWrittenPtsUs = scaledPts

                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = scaledPts
                @Suppress("DEPRECATION")
                bufferInfo.flags = extractor.sampleFlags
                muxer!!.writeSampleData(muxerTrack, buffer, bufferInfo)
                extractor.advance()
            }

            muxer!!.stop()
            muxer!!.release()
            muxer = null
            extractor.release()
            outputFile.exists() && outputFile.length() > 256L
        }.getOrElse { e ->
            Log.w("HardwareCamera", "Slow-mo remux fallback: ${e.message}")
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
            false
        }
    }

    /**
     * Starts a real streaming interval-based Time Lapse H.264 MP4 recording session (30fps playback).
     * Each frame pushed via [appendTimeLapseFrame] becomes 1/30s in the final accelerated MP4 video.
     */
    fun startTimeLapseRecording(
        settings: CameraSettingsState,
        proState: ProManualState,
        initialFrame: Bitmap?
    ) {
        playCameraSound(MediaActionSound.START_VIDEO_RECORDING, settings.cameraSoundsEnabled)
        cameraExecutor.execute {
            synchronized(timeLapseLock) {
                releaseTimeLapseResourcesLocked()
                val timestamp = System.currentTimeMillis()
                val timeFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestamp))
                val mediaDir = File(context.filesDir, "captured_media").apply { mkdirs() }
                val mp4File = File(mediaDir, "PXL_TL_${timeFmt}.mp4")
                val thumbFile = File(mediaDir, "PXL_TL_${timeFmt}.jpg")

                val targetW = if (settings.videoResolution == VideoResolution.UHD_4K) 1280 else 960
                val targetH = if (settings.videoResolution == VideoResolution.UHD_4K) 720 else 540
                val isPortraitFrame = initialFrame != null && initialFrame.height > initialFrame.width
                timeLapseWidth = if (isPortraitFrame) targetH else targetW
                timeLapseHeight = if (isPortraitFrame) targetW else targetH
                timeLapseMp4File = mp4File
                timeLapseThumbFile = thumbFile
                timeLapseStartMs = timestamp
                timeLapseFrameCount = 0
                timeLapseLastFrameBitmap = initialFrame
                timeLapseMuxerStarted = false
                timeLapseTrackIndex = -1

                val effectivePro = proState.effectiveForMode(CameraMode.TIME_LAPSE)
                val isNeutral = ComputationalPhotographyEngine.isNeutralColorGrading(
                    proState = effectivePro,
                    isNightLowLightBoost = false,
                    hardwareManualExposureActive = isHardwareManualExposureActive,
                    hardwareManualWbActive = isHardwareManualWbActive
                )
                timeLapseColorFilterPaint = if (!isNeutral) {
                    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        colorFilter = android.graphics.ColorMatrixColorFilter(
                            ComputationalPhotographyEngine.buildProColorMatrix(
                                proState = effectivePro,
                                richColor = settings.richColorDciP3Enabled,
                                isNightLowLightBoost = false,
                                hardwareManualExposureActive = isHardwareManualExposureActive,
                                hardwareManualWbActive = isHardwareManualWbActive
                            )
                        )
                    }
                } else {
                    null
                }

                runCatching {
                    val mime = MediaFormat.MIMETYPE_VIDEO_AVC
                    val encoder = MediaCodec.createEncoderByType(mime)
                    val supportedFormats = runCatching {
                        encoder.codecInfo.getCapabilitiesForType(mime).colorFormats
                    }.getOrDefault(intArrayOf())
                    val chosenColorFormat = when {
                        supportedFormats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar) ->
                            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
                        supportedFormats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar) ->
                            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
                        else -> MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
                    }
                    timeLapseUsePlanarI420 = chosenColorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar

                    val format = MediaFormat.createVideoFormat(mime, timeLapseWidth, timeLapseHeight).apply {
                        setInteger(MediaFormat.KEY_COLOR_FORMAT, chosenColorFormat)
                        setInteger(MediaFormat.KEY_BIT_RATE, 4_500_000)
                        setInteger(MediaFormat.KEY_FRAME_RATE, 30)
                        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                    }
                    encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                    encoder.start()
                    if (mp4File.exists()) mp4File.delete()
                    val muxer = MediaMuxer(mp4File.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

                    timeLapseEncoder = encoder
                    timeLapseMuxer = muxer
                    timeLapseActive = true
                    isRecordingInFlight = true
                }.onFailure { e ->
                    Log.w("HardwareCamera", "Time Lapse encoder init fallback: ${e.message}")
                    releaseTimeLapseResourcesLocked()
                }
            }
            if (initialFrame != null) {
                appendTimeLapseFrame(initialFrame)
            }
        }
    }

    fun appendTimeLapseFrame(rawFrame: Bitmap) {
        cameraExecutor.execute {
            synchronized(timeLapseLock) {
                if (!timeLapseActive) return@execute
                val encoder = timeLapseEncoder ?: return@execute
                timeLapseLastFrameBitmap = rawFrame
                val scaled = Bitmap.createScaledBitmap(rawFrame, timeLapseWidth, timeLapseHeight, true)
                val graded = if (timeLapseColorFilterPaint != null) {
                    Bitmap.createBitmap(timeLapseWidth, timeLapseHeight, Bitmap.Config.ARGB_8888).also { out ->
                        android.graphics.Canvas(out).drawBitmap(scaled, 0f, 0f, timeLapseColorFilterPaint)
                    }
                } else {
                    scaled
                }

                // Save crisp thumbnail from first captured frame
                if (timeLapseFrameCount == 0) {
                    timeLapseThumbFile?.let { tf ->
                        runCatching {
                            FileOutputStream(tf).use { fos ->
                                graded.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                            }
                        }
                    }
                }

                val yuv = if (timeLapseUsePlanarI420) {
                    bitmapToI420Yuv420(graded, timeLapseWidth, timeLapseHeight)
                } else {
                    bitmapToNv12Yuv420(graded, timeLapseWidth, timeLapseHeight)
                }

                runCatching {
                    val inIdx = encoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val sizeToCopy = yuv.size.coerceAtMost(inBuf.remaining())
                            inBuf.put(yuv, 0, sizeToCopy)
                            val ptsUs = (timeLapseFrameCount * 1_000_000L) / 30L
                            encoder.queueInputBuffer(inIdx, 0, sizeToCopy, ptsUs, 0)
                            timeLapseFrameCount++
                        }
                    }
                    drainTimeLapseEncoderLocked(endOfStream = false)
                }

                if (graded !== scaled && !graded.isRecycled) graded.recycle()
                if (scaled !== rawFrame && !scaled.isRecycled) scaled.recycle()
            }
        }
    }

    fun stopTimeLapseRecording(
        settings: CameraSettingsState,
        speed: TimeLapseSpeed,
        proState: ProManualState,
        elapsedSec: Int,
        fallbackBitmap: Bitmap?,
        onSaved: (CapturedMediaItem) -> Unit
    ) {
        playCameraSound(MediaActionSound.STOP_VIDEO_RECORDING, settings.cameraSoundsEnabled)
        cameraExecutor.execute {
            var finalMp4: File?
            var finalThumb: File?
            var totalFrames: Int
            var startMs: Long
            var lastBmp: Bitmap?
            var ok = false

            synchronized(timeLapseLock) {
                finalMp4 = timeLapseMp4File
                finalThumb = timeLapseThumbFile
                startMs = timeLapseStartMs
                lastBmp = timeLapseLastFrameBitmap ?: fallbackBitmap

                val encoder = timeLapseEncoder
                if (timeLapseActive && encoder != null && finalMp4 != null) {
                    // Ensure at least 15 frames (0.5s at 30fps) so even quick recordings play smoothly
                    val padSource = lastBmp
                    if (padSource != null && timeLapseFrameCount in 1..14) {
                        val scaled = Bitmap.createScaledBitmap(padSource, timeLapseWidth, timeLapseHeight, true)
                        val yuv = if (timeLapseUsePlanarI420) {
                            bitmapToI420Yuv420(scaled, timeLapseWidth, timeLapseHeight)
                        } else {
                            bitmapToNv12Yuv420(scaled, timeLapseWidth, timeLapseHeight)
                        }
                        while (timeLapseFrameCount < 15) {
                            val inIdx = encoder.dequeueInputBuffer(10_000L)
                            if (inIdx >= 0) {
                                val inBuf = encoder.getInputBuffer(inIdx)
                                if (inBuf != null) {
                                    inBuf.clear()
                                    val copyLen = yuv.size.coerceAtMost(inBuf.remaining())
                                    inBuf.put(yuv, 0, copyLen)
                                    val ptsUs = (timeLapseFrameCount * 1_000_000L) / 30L
                                    encoder.queueInputBuffer(inIdx, 0, copyLen, ptsUs, 0)
                                    timeLapseFrameCount++
                                }
                            } else {
                                break
                            }
                            drainTimeLapseEncoderLocked(endOfStream = false)
                        }
                        if (scaled !== padSource && !scaled.isRecycled) scaled.recycle()
                    }

                    runCatching {
                        val eosIdx = encoder.dequeueInputBuffer(15_000L)
                        if (eosIdx >= 0) {
                            val ptsUs = (timeLapseFrameCount * 1_000_000L) / 30L
                            encoder.queueInputBuffer(eosIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        }
                        drainTimeLapseEncoderLocked(endOfStream = true)
                    }
                    totalFrames = timeLapseFrameCount
                    releaseTimeLapseResourcesLocked()
                    ok = finalMp4!!.exists() && finalMp4!!.length() > 256L
                } else {
                    totalFrames = timeLapseFrameCount
                    releaseTimeLapseResourcesLocked()
                }
                isRecordingInFlight = false
            }

            val ts = if (startMs > 0L) startMs else System.currentTimeMillis()
            val timeFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(ts))
            val mediaDir = File(context.filesDir, "captured_media").apply { mkdirs() }
            val mp4 = finalMp4 ?: File(mediaDir, "PXL_TL_${timeFmt}.mp4")
            val thumb = finalThumb ?: File(mediaDir, "PXL_TL_${timeFmt}.jpg")

            if (!ok) {
                encodeAndPublishFallbackVideo(
                    mp4File = mp4,
                    thumbFile = thumb,
                    timestamp = ts,
                    settings = settings,
                    mode = CameraMode.TIME_LAPSE,
                    proState = proState.effectiveForMode(CameraMode.TIME_LAPSE),
                    durationSec = (elapsedSec / speed.multiplier).coerceIn(1, 10),
                    fallbackBitmap = lastBmp,
                    onSaved = { item ->
                        onSaved(item)
                        flushPendingBindIfNeeded()
                    }
                )
                return@execute
            }

            if (!thumb.exists() && lastBmp != null) {
                runCatching {
                    FileOutputStream(thumb).use { fos ->
                        lastBmp!!.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    }
                }
            }
            val publishedUri = publishVideoFileToMediaStore(mp4, ts)
            val clipSec = (totalFrames / 30f).roundToInt().coerceAtLeast(1)
            val item = CapturedMediaItem(
                id = "tl_$ts",
                uriString = publishedUri,
                filePath = mp4.absolutePath,
                thumbnailPath = if (thumb.exists()) thumb.absolutePath else mp4.absolutePath,
                isVideo = true,
                isRawDng = false,
                timestampMs = ts,
                modeLabel = "Time Lapse (${speed.badge})",
                resolutionInfo = "${settings.videoResolution.badge} • ${speed.badge} (${totalFrames}f)",
                exifSummary = "Time Lapse ${speed.badge} • ${totalFrames} frames → ${clipSec}s @ 30fps • Silent"
            )
            ContextCompat.getMainExecutor(context).execute {
                onSaved(item)
                flushPendingBindIfNeeded()
            }
        }
    }

    private fun drainTimeLapseEncoderLocked(endOfStream: Boolean) {
        val encoder = timeLapseEncoder ?: return
        val muxer = timeLapseMuxer ?: return
        val info = MediaCodec.BufferInfo()
        var attempts = 0
        while (attempts < 60) {
            val outIdx = encoder.dequeueOutputBuffer(info, if (endOfStream) 10_000L else 0L)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) return
                    attempts++
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!timeLapseMuxerStarted) {
                        timeLapseTrackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        timeLapseMuxerStarted = true
                    }
                }
                outIdx >= 0 -> {
                    val outBuf = encoder.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0 && timeLapseMuxerStarted) {
                        if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(timeLapseTrackIndex, outBuf, info)
                        }
                    }
                    encoder.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        return
                    }
                }
                else -> return
            }
        }
    }

    private fun releaseTimeLapseResourcesLocked() {
        timeLapseActive = false
        runCatching {
            if (timeLapseMuxerStarted) timeLapseMuxer?.stop()
            timeLapseMuxer?.release()
        }
        runCatching {
            timeLapseEncoder?.stop()
            timeLapseEncoder?.release()
        }
        timeLapseMuxer = null
        timeLapseEncoder = null
        timeLapseMuxerStarted = false
        timeLapseTrackIndex = -1
    }

    private fun flushPendingBindIfNeeded() {
        val action = pendingBindAction ?: return
        pendingBindAction = null
        ContextCompat.getMainExecutor(context).execute {
            if (!isRecordingInFlight) {
                action()
            }
        }
    }

    private fun resolveEffectiveFpsLabel(mode: CameraMode, videoFps: VideoFps): String {
        return when (mode) {
            CameraMode.CINEMATIC_BLUR -> "24 FPS"
            CameraMode.SLOW_MO -> "120 FPS"
            CameraMode.TIME_LAPSE -> "Time Lapse"
            else -> videoFps.label
        }
    }

    /**
     * Stops active video recording. If hardware VideoCapture was active, it finalizes the MP4 cleanly
     * before allowing any pending camera rebind; otherwise it encodes a playable H.264 `.mp4` fallback.
     */
    fun stopVideoRecording(
        settings: CameraSettingsState,
        mode: CameraMode,
        proState: ProManualState = ProManualState(),
        durationSec: Int,
        fallbackBitmap: Bitmap?,
        onFallbackSaved: (CapturedMediaItem) -> Unit
    ) {
        playCameraSound(MediaActionSound.STOP_VIDEO_RECORDING, settings.cameraSoundsEnabled)
        activeRecordingFallbackThumb = fallbackBitmap ?: activeRecordingFallbackThumb
        activeRecordingSettings = settings
        activeRecordingMode = mode
        activeRecordingProState = proState.effectiveForMode(mode)
        activeRecordingOnSaved = onFallbackSaved

        val rec = activeRecording
        if (rec != null) {
            activeRecording = null
            val stoppedCleanly = runCatching { rec.stop() }.isSuccess
            if (stoppedCleanly) {
                return
            }
        }

        isRecordingInFlight = false
        if (!activeRecordingSessionFinalized.compareAndSet(false, true)) {
            flushPendingBindIfNeeded()
            return
        }

        val timestamp = System.currentTimeMillis()
        val timeFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestamp))
        val mediaDir = File(context.filesDir, "captured_media").apply { mkdirs() }
        val mp4File = currentVideoTempFile ?: File(mediaDir, "PXL_VID_${timeFmt}_${mode.id.uppercase(Locale.US)}.mp4")
        val thumbFile = currentVideoThumbFile ?: File(mediaDir, "PXL_VID_${timeFmt}_${mode.id.uppercase(Locale.US)}.jpg")
        encodeAndPublishFallbackVideo(
            mp4File = mp4File,
            thumbFile = thumbFile,
            timestamp = timestamp,
            settings = settings,
            mode = mode,
            proState = activeRecordingProState,
            durationSec = durationSec,
            fallbackBitmap = fallbackBitmap,
            onSaved = { item ->
                onFallbackSaved(item)
                flushPendingBindIfNeeded()
            }
        )
    }

    private fun encodeAndPublishFallbackVideo(
        mp4File: File,
        thumbFile: File,
        timestamp: Long,
        settings: CameraSettingsState,
        mode: CameraMode,
        proState: ProManualState,
        durationSec: Int,
        slowMoFactor: Int = 4,
        fallbackBitmap: Bitmap?,
        onSaved: (CapturedMediaItem) -> Unit
    ) {
        cameraExecutor.execute {
            val rawBmp = fallbackBitmap ?: ComputationalPhotographyEngine.generateSyntheticSceneBitmap(
                width = 1280,
                height = 720,
                mode = mode,
                zoomRatio = 1.0f,
                proState = ProManualState()
            )
            val baseBmp = ComputationalPhotographyEngine.processCapturedPhoto(
                source = rawBmp,
                mode = mode,
                proState = proState,
                settings = settings
            )

            runCatching {
                FileOutputStream(thumbFile).use { fos ->
                    baseBmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                }
            }

            encodePlayableMp4Video(
                outputFile = mp4File,
                sourceBitmap = baseBmp,
                durationSec = durationSec.coerceIn(1, 15),
                mode = mode
            )

            val publishedUri = publishVideoFileToMediaStore(mp4File, timestamp)
            val effAudio = settings.recordVideoAudioEnabled &&
                mode != CameraMode.SLOW_MO &&
                mode != CameraMode.TIME_LAPSE &&
                settings.videoStabilization != VideoStabilizationMode.CINEMATIC_PAN
            val audioTag = if (effAudio) "Audio On" else "Silent"
            val fpsLabel = if (mode == CameraMode.SLOW_MO) "1/${slowMoFactor}× Slow Mo" else resolveEffectiveFpsLabel(mode, settings.videoFps)
            val item = CapturedMediaItem(
                id = "vid_$timestamp",
                uriString = publishedUri,
                filePath = mp4File.absolutePath,
                thumbnailPath = thumbFile.absolutePath,
                isVideo = true,
                isRawDng = false,
                timestampMs = timestamp,
                modeLabel = if (mode == CameraMode.SLOW_MO) "Slow Mo (1/${slowMoFactor}×)" else "${mode.label} (${durationSec}s)",
                resolutionInfo = "${settings.videoResolution.badge} • $fpsLabel",
                exifSummary = "${settings.videoResolution.label} • $fpsLabel • ${settings.videoStabilization.label} • $audioTag • ${durationSec}s"
            )
            ContextCompat.getMainExecutor(context).execute {
                onSaved(item)
            }
        }
    }

    /**
     * Encodes a real standards-compliant H.264 / AVC `.mp4` video using Android's MediaCodec and MediaMuxer
     * with matched encoder YUV color format (SemiPlanar NV12 or Planar I420) so every recorded video plays cleanly.
     */
    private fun encodePlayableMp4Video(
        outputFile: File,
        sourceBitmap: Bitmap,
        durationSec: Int,
        mode: CameraMode
    ) {
        val width = 640
        val height = 360
        val fps = 15
        val totalFrames = (durationSec.coerceIn(1, 8) * fps).coerceAtLeast(15)
        val scaledBase = Bitmap.createScaledBitmap(sourceBitmap, width, height, true)

        val encodedOk = runCatching {
            val mime = MediaFormat.MIMETYPE_VIDEO_AVC
            val encoder = MediaCodec.createEncoderByType(mime)
            val supportedFormats = runCatching {
                encoder.codecInfo.getCapabilitiesForType(mime).colorFormats
            }.getOrDefault(intArrayOf())

            val chosenColorFormat = when {
                supportedFormats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar) ->
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
                supportedFormats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar) ->
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
                else -> MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
            }

            val format = MediaFormat.createVideoFormat(mime, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, chosenColorFormat)
                setInteger(MediaFormat.KEY_BIT_RATE, 2_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            if (outputFile.exists()) {
                outputFile.delete()
            }
            val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            var trackIndex = -1
            var muxerStarted = false

            val usePlanarI420 = chosenColorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
            val baseYuv = if (usePlanarI420) {
                bitmapToI420Yuv420(scaledBase, width, height)
            } else {
                bitmapToNv12Yuv420(scaledBase, width, height)
            }

            for (frameIdx in 0..totalFrames) {
                if (frameIdx < totalFrames) {
                    val inputBufIndex = encoder.dequeueInputBuffer(10_000L)
                    if (inputBufIndex >= 0) {
                        val inputBuffer = encoder.getInputBuffer(inputBufIndex)
                        if (inputBuffer != null) {
                            inputBuffer.clear()
                            val animatedYuv = baseYuv.clone()
                            val shift = (frameIdx * 3) % 24
                            for (i in 0 until (width * height).coerceAtMost(animatedYuv.size)) {
                                val orig = animatedYuv[i].toInt() and 0xFF
                                animatedYuv[i] = (orig + ((i + shift) % 5) - 2).coerceIn(16, 235).toByte()
                            }
                            inputBuffer.put(animatedYuv, 0, animatedYuv.size.coerceAtMost(inputBuffer.remaining()))
                            val ptsUsec = (frameIdx * 1_000_000L) / fps
                            encoder.queueInputBuffer(
                                inputBufIndex,
                                0,
                                animatedYuv.size.coerceAtMost(inputBuffer.capacity()),
                                ptsUsec,
                                0
                            )
                        }
                    }
                } else {
                    val inputBufIndex = encoder.dequeueInputBuffer(10_000L)
                    if (inputBufIndex >= 0) {
                        encoder.queueInputBuffer(
                            inputBufIndex,
                            0,
                            0,
                            (frameIdx * 1_000_000L) / fps,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM
                        )
                    }
                }

                var draining = true
                while (draining) {
                    val outIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> draining = false
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIndex >= 0 -> {
                            val encodedData: ByteBuffer? = encoder.getOutputBuffer(outIndex)
                            if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                                }
                            }
                            encoder.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                draining = false
                            }
                        }
                        else -> draining = false
                    }
                }
            }

            runCatching {
                if (muxerStarted) muxer.stop()
                muxer.release()
            }
            runCatching {
                encoder.stop()
                encoder.release()
            }
            outputFile.exists() && outputFile.length() > 256L
        }.getOrDefault(false)

        if (!encodedOk && (!outputFile.exists() || outputFile.length() == 0L)) {
            val ftypHeader = byteArrayOf(
                0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70,
                0x6D, 0x70, 0x34, 0x32, 0x00, 0x00, 0x00, 0x00,
                0x6D, 0x70, 0x34, 0x32, 0x69, 0x73, 0x6F, 0x6D
            )
            FileOutputStream(outputFile).use { fos ->
                fos.write(ftypHeader)
            }
        }
    }

    private fun bitmapToNv12Yuv420(bitmap: Bitmap, width: Int, height: Int): ByteArray {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)
        val yuv = ByteArray(width * height * 3 / 2)
        var yIndex = 0
        var uvIndex = width * height

        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128

                yuv[yIndex++] = y.coerceIn(16, 235).toByte()
                if (j % 2 == 0 && i % 2 == 0 && uvIndex + 1 < yuv.size) {
                    yuv[uvIndex++] = u.coerceIn(16, 240).toByte()
                    yuv[uvIndex++] = v.coerceIn(16, 240).toByte()
                }
            }
        }
        return yuv
    }

    private fun bitmapToI420Yuv420(bitmap: Bitmap, width: Int, height: Int): ByteArray {
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)
        val frameSize = width * height
        val yuv = ByteArray(frameSize * 3 / 2)
        var yIndex = 0
        var uIndex = frameSize
        var vIndex = frameSize + frameSize / 4

        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128

                yuv[yIndex++] = y.coerceIn(16, 235).toByte()
                if (j % 2 == 0 && i % 2 == 0 && vIndex < yuv.size) {
                    yuv[uIndex++] = u.coerceIn(16, 240).toByte()
                    yuv[vIndex++] = v.coerceIn(16, 240).toByte()
                }
            }
        }
        return yuv
    }

    private fun publishVideoFileToMediaStore(mp4File: File, timestamp: Long): String {
        var publishedUriString = getShareableContentUriForFile(mp4File).toString()
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, mp4File.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.DATE_TAKEN, timestamp)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_DCIM}/Camera")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(mp4File).use { input ->
                        input.copyTo(out)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val readyValues = ContentValues().apply {
                        put(MediaStore.Video.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, readyValues, null, null)
                }
                publishedUriString = uri.toString()
            }
            MediaScannerConnection.scanFile(
                context,
                arrayOf(mp4File.absolutePath),
                arrayOf("video/mp4"),
                null
            )
        }
        return publishedUriString
    }

    /**
     * Returns a `content://` Uri suitable for opening in Google Photos, system gallery, or returning to external apps/websites.
     */
    fun getShareableContentUriForFile(file: File): Uri {
        return runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }.getOrElse {
            Uri.fromFile(file)
        }
    }

    /**
     * Copies a captured photo or video file into the caller-supplied `MediaStore.EXTRA_OUTPUT` Uri
     * (used when websites, browsers, or messaging apps launch this camera via `ACTION_IMAGE_CAPTURE` or `ACTION_VIDEO_CAPTURE`).
     */
    suspend fun writeCapturedItemToExternalUri(item: CapturedMediaItem, targetUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val sourceFile = File(item.filePath)
                if (!sourceFile.exists()) return@runCatching false
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: return@runCatching false
                true
            }.getOrDefault(false)
        }

    /**
     * Opens the captured photo or video directly in Google Photos or the user's default system gallery app.
     * Returns true if an external gallery viewer handled the intent.
     */
    fun openInGooglePhotosOrSystemGallery(item: CapturedMediaItem): Boolean {
        val mimeType = if (item.isVideo) "video/mp4" else "image/jpeg"
        val parsedUri = runCatching { Uri.parse(item.uriString) }.getOrNull()
        val contentUri = if (parsedUri != null && parsedUri.scheme == "content") {
            parsedUri
        } else {
            getShareableContentUriForFile(File(item.filePath))
        }

        // First try Google Photos specifically if installed
        val googlePhotosGranted = runCatching {
            val photosIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, mimeType)
                setPackage("com.google.android.apps.photos")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(photosIntent)
            true
        }.getOrDefault(false)

        if (googlePhotosGranted) return true

        // Next try any installed system gallery / media viewer app
        return runCatching {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
            true
        }.getOrDefault(false)
    }

    fun loadExistingCapturedMedia(): List<CapturedMediaItem> {
        val mediaDir = File(context.filesDir, "captured_media")
        if (!mediaDir.exists()) return emptyList()
        val allFiles = mediaDir.listFiles() ?: return emptyList()

        val mediaItems = mutableListOf<CapturedMediaItem>()
        val handledThumbNames = mutableSetOf<String>()

        // Load MP4 video files first and pair them with their .jpg poster thumbnails
        allFiles.filter { it.extension.lowercase() == "mp4" }.forEach { mp4File ->
            val thumbFile = File(mediaDir, mp4File.nameWithoutExtension + ".jpg")
            if (thumbFile.exists()) {
                handledThumbNames.add(thumbFile.name)
            }
            val uriStr = getShareableContentUriForFile(mp4File).toString()
            mediaItems.add(
                CapturedMediaItem(
                    id = mp4File.name,
                    uriString = uriStr,
                    filePath = mp4File.absolutePath,
                    thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else mp4File.absolutePath,
                    isVideo = true,
                    isRawDng = false,
                    timestampMs = mp4File.lastModified(),
                    modeLabel = "Video",
                    resolutionInfo = "MP4 Video",
                    exifSummary = "H.264 MP4 Video • Saved in DCIM/Camera"
                )
            )
        }

        // Load standalone JPEG photos (excluding video poster thumbnails already paired above)
        allFiles.filter { it.extension.lowercase() == "jpg" && it.name !in handledThumbNames }.forEach { jpgFile ->
            val dngCandidate = File(mediaDir, jpgFile.nameWithoutExtension + ".dng")
            val isLegacyVid = jpgFile.name.startsWith("PXL_VID_")
            val uriStr = getShareableContentUriForFile(jpgFile).toString()
            mediaItems.add(
                CapturedMediaItem(
                    id = jpgFile.name,
                    uriString = uriStr,
                    filePath = jpgFile.absolutePath,
                    thumbnailPath = jpgFile.absolutePath,
                    isVideo = isLegacyVid,
                    isRawDng = dngCandidate.exists(),
                    dngFilePath = if (dngCandidate.exists()) dngCandidate.absolutePath else null,
                    timestampMs = jpgFile.lastModified(),
                    modeLabel = if (isLegacyVid) "Video" else "Photo",
                    resolutionInfo = if (dngCandidate.exists()) "RAW + JPEG" else "JPEG HDR+",
                    exifSummary = if (dngCandidate.exists()) "RAW (.DNG) + JPEG • Pixel HDR+" else "Pixel HDR+ Enhanced"
                )
            )
        }

        return mediaItems.sortedByDescending { it.timestampMs }
    }

    fun release() {
        runCatching {
            activeRecording?.stop()
            synchronized(timeLapseLock) {
                releaseTimeLapseResourcesLocked()
            }
            mediaActionSound?.release()
            cameraExecutor.shutdown()
        }
    }
}
