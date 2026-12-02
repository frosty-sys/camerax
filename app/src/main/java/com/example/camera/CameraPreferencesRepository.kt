package com.example.camera

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.cameraDataStore: DataStore<Preferences> by preferencesDataStore(name = "pixel_camera_prefs")

class CameraPreferencesRepository(private val context: Context) {

    private object Keys {
        val FLASH_MODE = stringPreferencesKey("flash_mode")
        val TIMER_MODE = stringPreferencesKey("timer_mode")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val GRID_TYPE = stringPreferencesKey("grid_type")
        val RAW_PLUS_JPEG = booleanPreferencesKey("raw_plus_jpeg")
        val ULTRA_HDR = booleanPreferencesKey("ultra_hdr")
        val RICH_COLOR = booleanPreferencesKey("rich_color")
        val ASTRO_AUTO = booleanPreferencesKey("astro_auto")
        val ASTRO_STACK_COUNT = intPreferencesKey("astro_stack_count")
        val TOP_SHOT = booleanPreferencesKey("top_shot")
        val PORTRAIT_BLUR = floatPreferencesKey("portrait_blur")
        val VIDEO_RESOLUTION = stringPreferencesKey("video_resolution")
        val VIDEO_FPS = stringPreferencesKey("video_fps")
        val VIDEO_STABILIZATION = stringPreferencesKey("video_stabilization")
        val VIDEO_HDR_10BIT = booleanPreferencesKey("video_hdr_10bit")
        val RECORD_VIDEO_AUDIO = booleanPreferencesKey("record_video_audio")
        val SPEECH_ENHANCEMENT = booleanPreferencesKey("speech_enhancement")
        val TELEPROMPTER_ENABLED = booleanPreferencesKey("teleprompter_enabled")
        val TELEPROMPTER_SCRIPT = stringPreferencesKey("teleprompter_script")
        val SHOW_HORIZON = booleanPreferencesKey("show_horizon")
        val SHOW_HISTOGRAM = booleanPreferencesKey("show_histogram")
        val FOCUS_PEAKING = booleanPreferencesKey("focus_peaking")
        val ZEBRA_STRIPES = booleanPreferencesKey("zebra_stripes")
        val CAMERA_SOUNDS = booleanPreferencesKey("camera_sounds")
        val SAVE_LOCATION = booleanPreferencesKey("save_location")
        val HIGH_EFFICIENCY_HEVC = booleanPreferencesKey("high_efficiency_hevc")
        val FREQUENT_FACES = booleanPreferencesKey("frequent_faces")
        val ENABLE_LENS_SWITCHER_PILL = booleanPreferencesKey("enable_lens_switcher_pill")
        val CUSTOM_PRO_STYLES_JSON = stringPreferencesKey("custom_pro_styles_json")
    }

    val settingsFlow: Flow<CameraSettingsState> = context.cameraDataStore.data.map { prefs ->
        CameraSettingsState(
            flashMode = prefs[Keys.FLASH_MODE]?.let { runCatching { FlashMode.valueOf(it) }.getOrNull() } ?: FlashMode.OFF,
            timerMode = prefs[Keys.TIMER_MODE]?.let { runCatching { TimerMode.valueOf(it) }.getOrNull() } ?: TimerMode.OFF,
            aspectRatio = prefs[Keys.ASPECT_RATIO]?.let { runCatching { AspectRatioOption.valueOf(it) }.getOrNull() } ?: AspectRatioOption.RATIO_4_3,
            gridType = prefs[Keys.GRID_TYPE]?.let { runCatching { GridType.valueOf(it) }.getOrNull() } ?: GridType.THREE_BY_THREE,
            rawPlusJpegEnabled = prefs[Keys.RAW_PLUS_JPEG] ?: false,
            ultraHdrEnabled = prefs[Keys.ULTRA_HDR] ?: true,
            richColorDciP3Enabled = prefs[Keys.RICH_COLOR] ?: true,
            astrophotographyAutoEnabled = prefs[Keys.ASTRO_AUTO] ?: true,
            valastroStackCount = prefs[Keys.ASTRO_STACK_COUNT] ?: 12,
            topShotMotionPhoto = prefs[Keys.TOP_SHOT] ?: false,
            portraitBlurStrength = prefs[Keys.PORTRAIT_BLUR] ?: 0.65f,
            videoResolution = prefs[Keys.VIDEO_RESOLUTION]?.let { runCatching { VideoResolution.valueOf(it) }.getOrNull() } ?: VideoResolution.FHD_1080P,
            videoFps = prefs[Keys.VIDEO_FPS]?.let { runCatching { VideoFps.valueOf(it) }.getOrNull() } ?: VideoFps.FPS_30,
            videoStabilization = prefs[Keys.VIDEO_STABILIZATION]?.let { runCatching { VideoStabilizationMode.valueOf(it) }.getOrNull() } ?: VideoStabilizationMode.STANDARD,
            videoHdr10BitEnabled = prefs[Keys.VIDEO_HDR_10BIT] ?: false,
            recordVideoAudioEnabled = prefs[Keys.RECORD_VIDEO_AUDIO] ?: true,
            speechEnhancementEnabled = prefs[Keys.SPEECH_ENHANCEMENT] ?: false,
            teleprompterEnabled = prefs[Keys.TELEPROMPTER_ENABLED] ?: false,
            teleprompterScript = prefs[Keys.TELEPROMPTER_SCRIPT]
                ?: "Hi everyone! Today's look is all about this stunning cobalt blue dress. I'm absolutely obsessed with the detail and sharpness from this manual lens setup!",
            showHorizonLeveler = prefs[Keys.SHOW_HORIZON] ?: true,
            showHistogram = prefs[Keys.SHOW_HISTOGRAM] ?: false,
            focusPeakingOverlay = prefs[Keys.FOCUS_PEAKING] ?: false,
            zebraStripesOverlay = prefs[Keys.ZEBRA_STRIPES] ?: false,
            cameraSoundsEnabled = prefs[Keys.CAMERA_SOUNDS] ?: true,
            saveLocationEnabled = prefs[Keys.SAVE_LOCATION] ?: false,
            highEfficiencyHevc = prefs[Keys.HIGH_EFFICIENCY_HEVC] ?: true,
            frequentFacesEnabled = prefs[Keys.FREQUENT_FACES] ?: true,
            enableLensSwitcherPill = prefs[Keys.ENABLE_LENS_SWITCHER_PILL] ?: false
        )
    }

    val customProStylesFlow: Flow<List<CustomUserProStyle>> = context.cameraDataStore.data.map { prefs ->
        val rawJson = prefs[Keys.CUSTOM_PRO_STYLES_JSON]
        if (rawJson.isNullOrBlank()) {
            getDefaultStarterProStyles()
        } else {
            parseProStylesFromJson(rawJson).ifEmpty { getDefaultStarterProStyles() }
        }
    }

    suspend fun saveSettings(state: CameraSettingsState) {
        context.cameraDataStore.edit { prefs ->
            prefs[Keys.FLASH_MODE] = state.flashMode.name
            prefs[Keys.TIMER_MODE] = state.timerMode.name
            prefs[Keys.ASPECT_RATIO] = state.aspectRatio.name
            prefs[Keys.GRID_TYPE] = state.gridType.name
            prefs[Keys.RAW_PLUS_JPEG] = state.rawPlusJpegEnabled
            prefs[Keys.ULTRA_HDR] = state.ultraHdrEnabled
            prefs[Keys.RICH_COLOR] = state.richColorDciP3Enabled
            prefs[Keys.ASTRO_AUTO] = state.astrophotographyAutoEnabled
            prefs[Keys.ASTRO_STACK_COUNT] = state.valastroStackCount
            prefs[Keys.TOP_SHOT] = state.topShotMotionPhoto
            prefs[Keys.PORTRAIT_BLUR] = state.portraitBlurStrength
            prefs[Keys.VIDEO_RESOLUTION] = state.videoResolution.name
            prefs[Keys.VIDEO_FPS] = state.videoFps.name
            prefs[Keys.VIDEO_STABILIZATION] = state.videoStabilization.name
            prefs[Keys.VIDEO_HDR_10BIT] = state.videoHdr10BitEnabled
            prefs[Keys.RECORD_VIDEO_AUDIO] = state.recordVideoAudioEnabled
            prefs[Keys.SPEECH_ENHANCEMENT] = state.speechEnhancementEnabled
            prefs[Keys.TELEPROMPTER_ENABLED] = state.teleprompterEnabled
            prefs[Keys.TELEPROMPTER_SCRIPT] = state.teleprompterScript
            prefs[Keys.SHOW_HORIZON] = state.showHorizonLeveler
            prefs[Keys.SHOW_HISTOGRAM] = state.showHistogram
            prefs[Keys.FOCUS_PEAKING] = state.focusPeakingOverlay
            prefs[Keys.ZEBRA_STRIPES] = state.zebraStripesOverlay
            prefs[Keys.CAMERA_SOUNDS] = state.cameraSoundsEnabled
            prefs[Keys.SAVE_LOCATION] = state.saveLocationEnabled
            prefs[Keys.HIGH_EFFICIENCY_HEVC] = state.highEfficiencyHevc
            prefs[Keys.FREQUENT_FACES] = state.frequentFacesEnabled
            prefs[Keys.ENABLE_LENS_SWITCHER_PILL] = state.enableLensSwitcherPill
        }
    }

    suspend fun saveCustomProStyles(styles: List<CustomUserProStyle>) {
        val jsonStr = serializeProStylesToJson(styles)
        context.cameraDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_PRO_STYLES_JSON] = jsonStr
        }
    }

    suspend fun exportProStylesToUri(styles: List<CustomUserProStyle>, targetUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val jsonPayload = serializeProStylesToJson(styles)
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(jsonPayload.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: return@runCatching false
                true
            }.getOrDefault(false)
        }

    suspend fun importProStylesFromUri(sourceUri: Uri): List<CustomUserProStyle>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: return@runCatching null
                val parsed = parseProStylesFromJson(text)
                if (parsed.isEmpty()) null else parsed
            }.getOrNull()
        }

    fun serializeProStylesToJson(styles: List<CustomUserProStyle>): String {
        val root = JSONObject()
        root.put("schema", "pixel_camera_pro_styles_v1")
        root.put("exportedAtMs", System.currentTimeMillis())
        val arr = JSONArray()
        styles.forEach { style ->
            val obj = JSONObject().apply {
                put("id", style.id)
                put("name", style.name)
                put("baseFilmStyleId", style.baseFilmStyleId)
                put("isoSensitivity", style.isoSensitivity)
                put("isIsoManual", style.isIsoManual)
                put("shutterSpeedNs", style.shutterSpeedNs)
                put("isShutterManual", style.isShutterManual)
                put("simulatedApertureFStop", style.simulatedApertureFStop.toDouble())
                put("focusDistanceDiopters", style.focusDistanceDiopters.toDouble())
                put("isFocusManual", style.isFocusManual)
                put("whiteBalanceKelvin", style.whiteBalanceKelvin)
                put("isWhiteBalanceManual", style.isWhiteBalanceManual)
                put("evCompensation", style.evCompensation.toDouble())
                put("shadowBoost", style.shadowBoost.toDouble())
                put("createdAtMs", style.createdAtMs)
            }
            arr.put(obj)
        }
        root.put("styles", arr)
        return root.toString(2)
    }

    fun parseProStylesFromJson(jsonText: String): List<CustomUserProStyle> {
        return runCatching {
            val trimmed = jsonText.trim()
            val arr = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                val root = JSONObject(trimmed)
                root.optJSONArray("styles") ?: JSONArray()
            }
            val result = mutableListOf<CustomUserProStyle>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                result.add(
                    CustomUserProStyle(
                        id = obj.optString("id", "custom_${System.currentTimeMillis()}_$i"),
                        name = obj.optString("name", "Custom Pro #${i + 1}"),
                        baseFilmStyleId = obj.optString("baseFilmStyleId", CameraFilmStyle.STANDARD.id),
                        isoSensitivity = obj.optInt("isoSensitivity", 400).coerceIn(50, 6400),
                        isIsoManual = obj.optBoolean("isIsoManual", true),
                        shutterSpeedNs = obj.optLong("shutterSpeedNs", 8_333_333L),
                        isShutterManual = obj.optBoolean("isShutterManual", false),
                        simulatedApertureFStop = obj.optDouble("simulatedApertureFStop", 1.5).toFloat(),
                        focusDistanceDiopters = obj.optDouble("focusDistanceDiopters", 2.0).toFloat(),
                        isFocusManual = obj.optBoolean("isFocusManual", false),
                        whiteBalanceKelvin = obj.optInt("whiteBalanceKelvin", 5200).coerceIn(2000, 10000),
                        isWhiteBalanceManual = obj.optBoolean("isWhiteBalanceManual", true),
                        evCompensation = obj.optDouble("evCompensation", 0.0).toFloat().coerceIn(-4f, 4f),
                        shadowBoost = obj.optDouble("shadowBoost", 0.0).toFloat().coerceIn(-1f, 1f),
                        createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis())
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun getDefaultStarterProStyles(): List<CustomUserProStyle> = listOf(
        CustomUserProStyle(
            id = "preset_golden_kodak",
            name = "Golden Hour 35mm",
            baseFilmStyleId = CameraFilmStyle.KODAK_GOLD_200.id,
            isoSensitivity = 200,
            isIsoManual = true,
            shutterSpeedNs = 4_000_000L, // 1/250s
            isShutterManual = true,
            simulatedApertureFStop = 1.5f,
            focusDistanceDiopters = 1.5f,
            isFocusManual = false,
            whiteBalanceKelvin = 5800,
            isWhiteBalanceManual = true,
            evCompensation = 0.3f,
            shadowBoost = 0.2f
        ),
        CustomUserProStyle(
            id = "preset_cyberpunk_neon",
            name = "Neon Night 800T",
            baseFilmStyleId = CameraFilmStyle.CINESTILL_800T.id,
            isoSensitivity = 1600,
            isIsoManual = true,
            shutterSpeedNs = 16_666_666L, // 1/60s
            isShutterManual = true,
            simulatedApertureFStop = 1.5f,
            focusDistanceDiopters = 0.5f,
            isFocusManual = false,
            whiteBalanceKelvin = 3800,
            isWhiteBalanceManual = true,
            evCompensation = -0.4f,
            shadowBoost = -0.2f
        )
    )
}
