package com.example.camera

import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.util.Range
import android.util.Size
import java.util.Locale

enum class TopLevelCategory {
    PHOTO,
    VIDEO
}

enum class ExternalCaptureRequestType {
    NONE,
    IMAGE_CAPTURE,
    VIDEO_CAPTURE
}

data class ExternalCaptureSession(
    val requestType: ExternalCaptureRequestType = ExternalCaptureRequestType.NONE,
    val targetOutputUri: Uri? = null,
    val videoQualityLimit: Int = 1,
    val durationLimitSec: Int = 0,
    val sizeLimitBytes: Long = 0L,
    val capturedItemForReview: CapturedMediaItem? = null,
    val capturedPreviewBitmap: Bitmap? = null
) {
    val isActive: Boolean
        get() = requestType != ExternalCaptureRequestType.NONE
}

/**
 * Optical Camera Lens Category for the intuitive Material 3 Viewfinder Lens Switcher
 * (`Ultra-Wide 0.5x`, `Wide 1x`, `Telephoto 5x`, `Macro`).
 */
enum class OpticalLensType(
    val shortName: String,
    val focalBadge: String,
    val defaultZoom: Float,
    val description: String
) {
    ULTRA_WIDE("Ultra-wide", "0.5x • 13mm", 0.5f, "114° expansive field of view"),
    WIDE("Wide", "1x • 24mm", 1.0f, "Main f/1.5 large-aperture sensor"),
    TELEPHOTO_2X("Optical 2x", "2x • 48mm", 2.0f, "Lossless in-sensor optical crop"),
    TELEPHOTO_5X("Telephoto", "5x • 120mm", 5.0f, "Periscope telephoto optical lens")
}

/**
 * Real Camera Modes:
 * - Primary Photo Modes: Portrait, Photo, Pro, Night, Panorama, plus More (Astrophotography, Macro Focus, Photo Sphere, Action Pan, Long Exposure, Add Me)
 * - Video Modes: Video, Pro Video, Cinematic, Slow Mo, Time Lapse, Night Video
 */
enum class CameraMode(
    val id: String,
    val label: String,
    val category: TopLevelCategory,
    val description: String,
    val isInMoreMenu: Boolean = false,
    val isProMode: Boolean = false
) {
    // Primary Photo modes
    PORTRAIT("portrait", "Portrait", TopLevelCategory.PHOTO, "Studio-grade depth of field with adjustable f-stop background bokeh"),
    PHOTO("photo", "Photo", TopLevelCategory.PHOTO, "HDR+ enhanced everyday photography with film & digital camera styles"),
    PRO_PHOTO("pro_photo", "Pro", TopLevelCategory.PHOTO, "Full manual ISO, Shutter, Aperture/Tone, Focus, WB & EV dial controls", isProMode = true),
    NIGHT_SIGHT("night_sight", "Night", TopLevelCategory.PHOTO, "Fast low-light Night Mode capture without multi-frame tripod waiting"),
    PANORAMA("panorama", "Panorama", TopLevelCategory.PHOTO, "Interactive 360-degree & wide multi-slice panoramic stitching"),

    // Photo modes grouped under "More"
    ASTROPHOTOGRAPHY("astrophotography", "Astrophotography", TopLevelCategory.PHOTO, "Takes many long-exposure photos and layers/stacks them for rich starry skies", isInMoreMenu = true),
    MACRO_FOCUS("macro_focus", "Macro Focus", TopLevelCategory.PHOTO, "Extreme 2cm close-up detail using Ultra-Wide auto-focus", isInMoreMenu = true),
    PHOTO_SPHERE("photo_sphere", "Photo Sphere", TopLevelCategory.PHOTO, "Immersive 360° spherical target-alignment capture", isInMoreMenu = true),
    ACTION_PAN("action_pan", "Action Pan", TopLevelCategory.PHOTO, "Keep fast moving subjects sharp with dynamic directional motion streaks", isInMoreMenu = true),
    LONG_EXPOSURE("long_exposure", "Long Exposure", TopLevelCategory.PHOTO, "Creative motion blur for moving waterfalls, crowds, or light trails", isInMoreMenu = true),
    ADD_ME("add_me", "Add Me", TopLevelCategory.PHOTO, "Take two photos and merge the photographer into the group shot", isInMoreMenu = true),

    // Video modes
    VIDEO("video", "Video", TopLevelCategory.VIDEO, "HDR 10-bit video with Super Steady stabilization"),
    PRO_VIDEO("pro_video", "Pro Video", TopLevelCategory.VIDEO, "Cinema manual ISO, Shutter angle, Focus plane, Kelvin WB & Film LUTs", isProMode = true),
    CINEMATIC_BLUR("cinematic_blur", "Cinematic", TopLevelCategory.VIDEO, "24 FPS shallow depth-of-field rack focus cinema mode"),
    SLOW_MO("slow_mo", "Slow Mo", TopLevelCategory.VIDEO, "120 FPS / 240 FPS high-speed motion capture"),
    TIME_LAPSE("time_lapse", "Time Lapse", TopLevelCategory.VIDEO, "Accelerate long scenes from 5x to 120x speed"),
    VIDEO_NIGHT_SIGHT("video_night_sight", "Night Video", TopLevelCategory.VIDEO, "Enhanced low-light video processing")
}

/**
 * Interactive Panorama Sweep State for real multi-slice panoramic stitching.
 */
data class PanoramaSweepState(
    val isSweeping: Boolean = false,
    val capturedSlices: List<Bitmap> = emptyList(),
    val targetSlices: Int = 5,
    val currentPitchDegrees: Float = 0f,
    val progressFraction: Float = 0f,
    val directionRight: Boolean = true,
    val statusHint: String = "Tap Shutter, then pan slowly across the horizon arrows"
)

/**
 * Interactive 9-point 360° Photo Sphere capture state.
 */
data class PhotoSphereState(
    val isCapturing: Boolean = false,
    val capturedTiles: Map<Int, Bitmap> = emptyMap(),
    val totalTargets: Int = 9,
    val statusHint: String = "Tap Shutter to align & capture 360° points (0/9)"
) {
    val nextTargetIndex: Int
        get() = (0 until totalTargets).firstOrNull { it !in capturedTiles.keys } ?: totalTargets
}

enum class SlowMoSpeed(val factor: Int, val badge: String, val label: String) {
    HALF_2X(2, "1/2×", "1/2× Slow (60→30fps)"),
    QUARTER_4X(4, "1/4×", "1/4× Slow (120→30fps)")
}

enum class TimeLapseSpeed(val multiplier: Int, val badge: String, val intervalMs: Long) {
    X5(5, "5×", 167L),
    X10(10, "10×", 333L),
    X30(30, "30×", 1000L),
    X60(60, "60×", 2000L),
    X120(120, "120×", 4000L)
}

/**
 * User-saved Custom Pro Style Preset containing full Pro manual configuration + base film look.
 * Can be saved inside the Styles drawer, exported as a `.json` file from Settings, and imported from `.json` files in Settings.
 */
data class CustomUserProStyle(
    val id: String,
    val name: String,
    val baseFilmStyleId: String = CameraFilmStyle.STANDARD.id,
    val isoSensitivity: Int = 400,
    val isIsoManual: Boolean = true,
    val shutterSpeedNs: Long = 8_333_333L,
    val isShutterManual: Boolean = false,
    val simulatedApertureFStop: Float = 1.5f,
    val focusDistanceDiopters: Float = 2.0f,
    val isFocusManual: Boolean = false,
    val whiteBalanceKelvin: Int = 5200,
    val isWhiteBalanceManual: Boolean = true,
    val evCompensation: Float = 0.0f,
    val shadowBoost: Float = 0.0f,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val baseFilmStyle: CameraFilmStyle
        get() = CameraFilmStyle.entries.firstOrNull { it.id == baseFilmStyleId } ?: CameraFilmStyle.STANDARD

    fun summaryBadge(): String {
        val isoStr = if (isIsoManual) "ISO $isoSensitivity" else "A-ISO"
        val wbStr = if (isWhiteBalanceManual) "${whiteBalanceKelvin}K" else "AWB"
        val evStr = if (evCompensation == 0f) "0EV" else String.format(Locale.US, "%+.1fEV", evCompensation)
        return "$isoStr • $wbStr • $evStr • ${baseFilmStyle.label}"
    }
}

/**
 * Preset Camera Looks, OG Film Cameras, and Classic Digital Camera Styles.
 */
enum class CameraFilmStyle(
    val id: String,
    val label: String,
    val categoryTag: String,
    val subtitle: String,
    val rScale: Float,
    val gScale: Float,
    val bScale: Float,
    val saturation: Float,
    val contrastBoost: Float,
    val warmthOffset: Float,
    val vignetteStrength: Float,
    val grainStrength: Float
) {
    STANDARD(
        id = "standard",
        label = "Standard",
        categoryTag = "PIXEL",
        subtitle = "True-to-life Pixel HDR+ color science",
        rScale = 1.0f, gScale = 1.0f, bScale = 1.0f,
        saturation = 1.04f, contrastBoost = 0f, warmthOffset = 0f,
        vignetteStrength = 0f, grainStrength = 0f
    ),
    WARM_GOLD(
        id = "warm_gold",
        label = "Warm",
        categoryTag = "PRESET",
        subtitle = "Golden hour amber glow & soft skin tones",
        rScale = 1.18f, gScale = 1.04f, bScale = 0.80f,
        saturation = 1.18f, contrastBoost = 10f, warmthOffset = 18f,
        vignetteStrength = 0.14f, grainStrength = 0f
    ),
    COOL_CHROME(
        id = "cool_chrome",
        label = "Cool",
        categoryTag = "PRESET",
        subtitle = "Crisp sapphire blues & clean metallic highlights",
        rScale = 0.82f, gScale = 1.02f, bScale = 1.22f,
        saturation = 1.12f, contrastBoost = 12f, warmthOffset = -16f,
        vignetteStrength = 0.12f, grainStrength = 0f
    ),
    KODAK_GOLD_200(
        id = "kodak_gold_200",
        label = "Kodak 200",
        categoryTag = "OG FILM",
        subtitle = "Vintage 35mm warm yellow-gold emulsion & subtle halation",
        rScale = 1.20f, gScale = 1.09f, bScale = 0.76f,
        saturation = 1.24f, contrastBoost = 16f, warmthOffset = 22f,
        vignetteStrength = 0.28f, grainStrength = 0.24f
    ),
    FUJI_SUPERIA_400(
        id = "fuji_superia",
        label = "Fuji 400",
        categoryTag = "OG FILM",
        subtitle = "Iconic 90s film stock with lush emerald greens & cool shadows",
        rScale = 0.90f, gScale = 1.18f, bScale = 1.04f,
        saturation = 1.22f, contrastBoost = 14f, warmthOffset = -4f,
        vignetteStrength = 0.24f, grainStrength = 0.22f
    ),
    CINESTILL_800T(
        id = "cinestill_800t",
        label = "800T Neon",
        categoryTag = "OG FILM",
        subtitle = "Tungsten motion picture film for cinematic teal shadows & halation",
        rScale = 0.84f, gScale = 1.07f, bScale = 1.26f,
        saturation = 1.28f, contrastBoost = 22f, warmthOffset = -18f,
        vignetteStrength = 0.34f, grainStrength = 0.26f
    ),
    ILFORD_HP5_BW(
        id = "ilford_hp5",
        label = "Ilford B&W",
        categoryTag = "OG FILM",
        subtitle = "Classic silver-gelatin monochrome with deep rich blacks",
        rScale = 1.04f, gScale = 1.02f, bScale = 0.96f,
        saturation = 0.0f, contrastBoost = 34f, warmthOffset = 0f,
        vignetteStrength = 0.36f, grainStrength = 0.30f
    ),
    CYBERSHOT_CCD_2004(
        id = "ccd_2004",
        label = "2004 CCD",
        categoryTag = "DIGICAM",
        subtitle = "Early 2000s Y2K CCD sensor punchy flash look & crisp bloom",
        rScale = 1.12f, gScale = 1.05f, bScale = 1.15f,
        saturation = 1.40f, contrastBoost = 24f, warmthOffset = 8f,
        vignetteStrength = 0.20f, grainStrength = 0.14f
    ),
    RICOH_GR_POSITIVE(
        id = "ricoh_gr",
        label = "GR Street",
        categoryTag = "DIGICAM",
        subtitle = "High-contrast street photography positive film simulation",
        rScale = 1.10f, gScale = 0.98f, bScale = 0.88f,
        saturation = 1.18f, contrastBoost = 34f, warmthOffset = -6f,
        vignetteStrength = 0.32f, grainStrength = 0.10f
    )
}

enum class FlashMode(val label: String) {
    OFF("Off"),
    AUTO("Auto"),
    ON("On"),
    NIGHT_SIGHT("Night")
}

enum class TimerMode(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    THREE_SEC(3, "3s"),
    TEN_SEC(10, "10s")
}

enum class AspectRatioOption(val label: String, val ratioFloat: Float) {
    RATIO_4_3("Wide (4:3)", 4f / 3f),
    RATIO_16_9("Full (16:9)", 16f / 9f)
}

enum class GridType(val label: String) {
    NONE("Off"),
    THREE_BY_THREE("3x3"),
    FOUR_BY_FOUR("4x4"),
    GOLDEN_RATIO("Golden Ratio")
}

enum class VideoResolution(val label: String, val badge: String, val width: Int, val height: Int) {
    FHD_1080P("Full HD (1080p)", "FHD", 1920, 1080),
    UHD_4K("4K (Ultra HD)", "4K", 3840, 2160)
}

enum class VideoFps(val fps: Int, val label: String) {
    AUTO(0, "Auto"),
    FPS_24(24, "24 FPS"),
    FPS_30(30, "30 FPS"),
    FPS_60(60, "60 FPS")
}

enum class VideoStabilizationMode(val label: String, val description: String) {
    STANDARD("Standard", "For light movement (Default)"),
    LOCKED("Locked", "For faraway stationary subjects (2x+ zoom)"),
    ACTIVE("Super Steady", "For heavy movement and action shots (FHD)"),
    CINEMATIC_PAN("Cinematic Pan", "Half-speed smooth panning shots (Muted audio)")
}

enum class ProParameterTab(val label: String, val shortCode: String, val unitHint: String) {
    ISO("ISO sensitivity", "ISO", "Sensor light gain"),
    SHUTTER_SPEED("Shutter speed", "SEC", "Exposure duration & F-stop"),
    COLOR_TONE("Color & Film Style", "TONE", "Presets, OG Film & Digital Camera looks"),
    FOCUS("Manual focus", "MF", "Macro closeup to infinity"),
    WHITE_BALANCE("White balance", "WB", "Color temperature in Kelvin"),
    BRIGHTNESS("Exposure value", "EV", "Scene brightness compensation")
}

data class ProManualState(
    val activeTab: ProParameterTab = ProParameterTab.FOCUS,
    val isScaleDialExpanded: Boolean = true,
    val filmStyle: CameraFilmStyle = CameraFilmStyle.STANDARD,
    val activeCustomStyleId: String? = null,
    val simulatedApertureFStop: Float = 1.5f,
    val evCompensation: Float = 0f,
    val shadowBoost: Float = 0f,
    val whiteBalanceKelvin: Int = 5200,
    val isWhiteBalanceManual: Boolean = false,
    val focusDistanceDiopters: Float = 2.0f,
    val isFocusManual: Boolean = false,
    val focusPeakingEnabled: Boolean = true,
    val shutterSpeedNs: Long = 16_666_666L,
    val isShutterManual: Boolean = false,
    val isoSensitivity: Int = 400,
    val isIsoManual: Boolean = false
) {
    val hasAnyManualOverride: Boolean
        get() = evCompensation != 0f ||
            shadowBoost != 0f ||
            isWhiteBalanceManual ||
            isFocusManual ||
            isShutterManual ||
            isIsoManual ||
            filmStyle != CameraFilmStyle.STANDARD ||
            activeCustomStyleId != null

    /**
     * Returns the effective Pro manual state for a given [CameraMode].
     * Manual ISO/Shutter/Focus/WB/EV locks only apply in Pro Photo, Pro Video, or when a Custom Pro Style is active;
     * standard Photo/Video modes keep Auto exposure/focus/WB while preserving any selected Film Style.
     */
    fun effectiveForMode(mode: CameraMode): ProManualState {
        if (mode.isProMode || activeCustomStyleId != null) {
            return if (mode.category == TopLevelCategory.VIDEO && isShutterManual && shutterSpeedNs > 41_666_667L) {
                copy(shutterSpeedNs = 33_333_333L)
            } else {
                this
            }
        }
        return ProManualState(
            activeTab = activeTab,
            isScaleDialExpanded = isScaleDialExpanded,
            filmStyle = filmStyle
        )
    }

    fun formatShutterSpeed(): String {
        val seconds = shutterSpeedNs / 1_000_000_000.0
        val speedStr = if (seconds >= 0.3) {
            String.format(Locale.US, "%.1fs", seconds)
        } else {
            val denom = (1.0 / seconds).toInt().coerceAtLeast(1)
            "1/$denom"
        }
        return if (!isShutterManual) "A $speedStr" else speedStr
    }

    fun formatAperture(): String = String.format(Locale.US, "F%.1f", simulatedApertureFStop)
    fun formatIso(): String = if (!isIsoManual) "A $isoSensitivity" else "$isoSensitivity"
    fun formatWb(): String = if (!isWhiteBalanceManual) "A ${whiteBalanceKelvin}K" else "${whiteBalanceKelvin}K"
    fun formatFocus(): String = if (!isFocusManual) "AF" else String.format(Locale.US, "MF %.1f", focusDistanceDiopters)
    fun formatEv(): String = if (evCompensation == 0f) "0.0" else String.format(Locale.US, "%+.1f", evCompensation)
    fun formatTone(): String = filmStyle.label
}

data class DeviceCameraLens(
    val cameraId: String,
    val lensFacing: Int,
    val focalLengthMm: Float,
    val zoomEquivalent: Float,
    val label: String,
    val opticalType: OpticalLensType = OpticalLensType.WIDE,
    val supportsRaw: Boolean,
    val supportsManualSensor: Boolean,
    val isoRange: Range<Int>,
    val exposureTimeRangeNs: Range<Long>,
    val minFocusDistance: Float,
    val maxDigitalZoom: Float,
    val sensorActiveArraySize: Rect?,
    val maxJpegSize: Size
)

data class CameraSettingsState(
    val flashMode: FlashMode = FlashMode.OFF,
    val timerMode: TimerMode = TimerMode.OFF,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val gridType: GridType = GridType.THREE_BY_THREE,
    val rawPlusJpegEnabled: Boolean = false,
    val ultraHdrEnabled: Boolean = true,
    val richColorDciP3Enabled: Boolean = true,
    val astrophotographyAutoEnabled: Boolean = true,
    val valastroStackCount: Int = 12,
    val photoStackCount: Int = 1,
    val topShotMotionPhoto: Boolean = false,
    val portraitBlurStrength: Float = 0.65f,
    val videoResolution: VideoResolution = VideoResolution.FHD_1080P,
    val videoFps: VideoFps = VideoFps.FPS_30,
    val videoStabilization: VideoStabilizationMode = VideoStabilizationMode.STANDARD,
    val videoHdr10BitEnabled: Boolean = false,
    val recordVideoAudioEnabled: Boolean = true,
    val speechEnhancementEnabled: Boolean = false,
    val teleprompterEnabled: Boolean = false,
    val teleprompterScript: String = "Hi everyone! Today's look is all about this stunning cobalt blue dress. I'm absolutely obsessed with the detail and sharpness from this manual lens setup!",
    val showHorizonLeveler: Boolean = true,
    val showHistogram: Boolean = false,
    val focusPeakingOverlay: Boolean = false,
    val zebraStripesOverlay: Boolean = false,
    val cameraSoundsEnabled: Boolean = true,
    val saveLocationEnabled: Boolean = false,
    val highEfficiencyHevc: Boolean = true,
    val frequentFacesEnabled: Boolean = true,
    val enableLensSwitcherPill: Boolean = false
)

data class CapturedMediaItem(
    val id: String,
    val uriString: String,
    val filePath: String,
    val thumbnailPath: String = filePath,
    val isVideo: Boolean,
    val isRawDng: Boolean,
    val dngFilePath: String? = null,
    val timestampMs: Long,
    val modeLabel: String,
    val resolutionInfo: String,
    val exifSummary: String
)

data class AstrophotographyState(
    val isCapturing: Boolean = false,
    val currentFrame: Int = 0,
    val totalFrames: Int = 12,
    val remainingSeconds: Int = 0,
    val statusMessage: String = "",
    val title: String = "Astrophotography",
    val isPhotoStackMode: Boolean = false
)

data class AddMeCompositeState(
    val step: Int = 0,
    val firstFrameBitmap: android.graphics.Bitmap? = null
)
