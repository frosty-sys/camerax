package com.example.ui.camera

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Exposure
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.camera.CameraFilmStyle
import com.example.camera.CustomUserProStyle
import com.example.camera.ProManualState
import com.example.camera.ProParameterTab
import com.example.ui.theme.PixelAccentLavender
import com.example.ui.theme.PixelOnAccentDark
import com.example.ui.theme.PixelProGold
import com.example.ui.theme.PixelSuperSteadyGreen
import com.example.ui.theme.PixelSurfaceContainer
import com.example.ui.theme.PixelSurfaceDark
import java.util.Locale
import kotlin.math.roundToInt

private val SHUTTER_STOPS = listOf(
    125_000L to "1/8000",
    250_000L to "1/4000",
    500_000L to "1/2000",
    1_000_000L to "1/1000",
    2_000_000L to "1/500",
    4_000_000L to "1/250",
    8_333_333L to "1/120",
    16_666_666L to "1/60",
    33_333_333L to "1/30",
    66_666_666L to "1/15",
    250_000_000L to "0.3s",
    500_000_000L to "0.5s",
    1_000_000_000L to "1s",
    4_000_000_000L to "4s",
    8_000_000_000L to "8s"
)

private val VIDEO_SHUTTER_STOPS = listOf(
    125_000L to "1/8000",
    250_000L to "1/4000",
    500_000L to "1/2000",
    1_000_000L to "1/1000",
    2_000_000L to "1/500",
    4_000_000L to "1/250",
    8_333_333L to "1/120",
    16_666_666L to "1/60",
    33_333_333L to "1/30",
    41_666_667L to "1/24"
)

private val ISO_STOPS = listOf(50, 100, 200, 400, 800, 1250, 1600, 3200, 6400)
private val WB_STOPS = listOf(2500, 3200, 4300, 5200, 6000, 7000, 8500)
private val EV_STOPS = listOf(-3.0f, -2.0f, -1.0f, -0.5f, 0.0f, 0.5f, 1.0f, 2.0f, 3.0f)
private val FOCUS_STOPS = listOf(
    10.0f to "Macro",
    7.0f to "Close",
    5.0f to "Mid",
    2.0f to "Far",
    0.0f to "∞ Inf"
)

/**
 * Custom Pro Photo / Pro Video On-Screen HUD matching the uploaded reference photo (`/public/assets/aistudio/images_57c052fb.jpg`) 1:1,
 * now with smooth continuous drag + Slider + `-`/`+` step buttons + quick-tap value stops, AND one-tap "Save Pro Config to Styles".
 */
@Composable
fun ProModeInlineHud(
    proState: ProManualState,
    customProStyles: List<CustomUserProStyle>,
    isVideoMode: Boolean = false,
    onSelectTab: (ProParameterTab) -> Unit,
    onUpdatePro: ((ProManualState) -> ProManualState) -> Unit,
    onSaveProStyle: (String) -> Unit,
    onApplyCustomProStyle: (CustomUserProStyle) -> Unit,
    onDeleteCustomProStyle: (String) -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab = proState.activeTab
    var isSavingPresetBarOpen by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    val activeShutterStops = if (isVideoMode) VIDEO_SHUTTER_STOPS else SHUTTER_STOPS

    val isCurrentTabManual = when (activeTab) {
        ProParameterTab.ISO -> proState.isIsoManual
        ProParameterTab.SHUTTER_SPEED -> proState.isShutterManual
        ProParameterTab.COLOR_TONE -> proState.filmStyle != CameraFilmStyle.STANDARD || proState.activeCustomStyleId != null
        ProParameterTab.FOCUS -> proState.isFocusManual
        ProParameterTab.WHITE_BALANCE -> proState.isWhiteBalanceManual
        ProParameterTab.BRIGHTNESS -> proState.evCompensation != 0f
    }

    val activeValueDisplay = when (activeTab) {
        ProParameterTab.ISO -> proState.formatIso()
        ProParameterTab.SHUTTER_SPEED -> proState.formatShutterSpeed()
        ProParameterTab.COLOR_TONE -> proState.formatTone()
        ProParameterTab.FOCUS -> proState.formatFocus()
        ProParameterTab.WHITE_BALANCE -> proState.formatWb()
        ProParameterTab.BRIGHTNESS -> "${proState.formatEv()} EV"
    }

    val cs = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(cs.surface.copy(alpha = 0.92f))
            .padding(top = 4.dp, bottom = 3.dp)
            .testTag("pro_inline_hud")
    ) {
        // 1. Always-Accessible Compact Header Row: Left Reset + Save pill, Center Quick-Stops Dropdown, Right MANUAL/AUTO pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (proState.hasAnyManualOverride) {
                        IconButton(
                            onClick = onResetAll,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainer)
                                .testTag("pro_reset_all")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset Pro controls",
                                tint = cs.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Surface(
                        color = if (isSavingPresetBarOpen) cs.primary else cs.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .clickable { isSavingPresetBarOpen = !isSavingPresetBarOpen }
                            .testTag("pro_save_to_styles_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BookmarkAdd,
                                contentDescription = "Save Pro Config to Styles",
                                tint = if (isSavingPresetBarOpen) cs.onPrimary else cs.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Save",
                                color = if (isSavingPresetBarOpen) cs.onPrimary else cs.primary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Center: Quick-Stop / Preset Dropdown (Macro/Close/Mid/Far/Inf, ISO, Shutter, WB, EV, Tone)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                ) {
                    ProParameterQuickStopsDropdown(
                        activeTab = activeTab,
                        proState = proState,
                        activeValueDisplay = activeValueDisplay,
                        shutterStops = activeShutterStops,
                        onUpdatePro = onUpdatePro
                    )
                }

                // Compact Tonal Spot pill "MANUAL" / "AUTO" button
                Surface(
                    color = if (isCurrentTabManual) cs.primary else cs.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .clickable {
                            when (activeTab) {
                                ProParameterTab.ISO -> onUpdatePro { it.copy(isIsoManual = !it.isIsoManual, activeCustomStyleId = null) }
                                ProParameterTab.SHUTTER_SPEED -> onUpdatePro { it.copy(isShutterManual = !it.isShutterManual, activeCustomStyleId = null) }
                                ProParameterTab.COLOR_TONE -> onUpdatePro { it.copy(filmStyle = CameraFilmStyle.STANDARD, activeCustomStyleId = null) }
                                ProParameterTab.FOCUS -> onUpdatePro { it.copy(isFocusManual = !it.isFocusManual, activeCustomStyleId = null) }
                                ProParameterTab.WHITE_BALANCE -> onUpdatePro { it.copy(isWhiteBalanceManual = !it.isWhiteBalanceManual, activeCustomStyleId = null) }
                                ProParameterTab.BRIGHTNESS -> onUpdatePro { it.copy(evCompensation = 0f, activeCustomStyleId = null) }
                            }
                        }
                        .testTag("pro_auto_manual_pill")
                ) {
                    Text(
                        text = if (isCurrentTabManual) "MANUAL" else "AUTO",
                        color = if (isCurrentTabManual) cs.onPrimary else cs.onSurface,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            // Inline "Save Current Pro Config as Style" input bar when toggled
            AnimatedVisibility(visible = isSavingPresetBarOpen) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surface)
                        .border(1.dp, cs.primary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        placeholder = {
                            Text(
                                "Style name (e.g. Night Street 800)",
                                color = cs.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = cs.onSurface,
                            unfocusedTextColor = cs.onSurface,
                            focusedBorderColor = cs.primary,
                            unfocusedBorderColor = cs.outlineVariant,
                            cursorColor = cs.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pro_style_name_input")
                    )
                    Button(
                        onClick = {
                            onSaveProStyle(presetNameInput)
                            presetNameInput = ""
                            isSavingPresetBarOpen = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        modifier = Modifier.testTag("confirm_save_pro_style_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // 2. Collapsible Active Parameter Fine Scale / Compact Style Strip
            AnimatedVisibility(
                visible = proState.isScaleDialExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                when (activeTab) {
                    ProParameterTab.COLOR_TONE -> {
                        FilmAndDigicamStyleCarousel(
                            selectedStyle = proState.filmStyle,
                            activeCustomStyleId = proState.activeCustomStyleId,
                            customProStyles = customProStyles,
                            compactInlineStrip = true,
                            onSelectStyle = { style ->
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
                            },
                            onApplyCustomProStyle = onApplyCustomProStyle,
                            onDeleteCustomProStyle = onDeleteCustomProStyle
                        )
                    }

                    ProParameterTab.FOCUS -> {
                        val fraction = (1f - (proState.focusDistanceDiopters / 10f)).coerceIn(0f, 1f)
                        ProFineTickScale(
                            fraction = fraction,
                            showFocusEndIcons = true,
                            onStepDelta = { dir ->
                                val nextDiopters = (proState.focusDistanceDiopters - dir * 0.5f).coerceIn(0f, 10f)
                                onUpdatePro {
                                    it.copy(
                                        isFocusManual = true,
                                        focusDistanceDiopters = nextDiopters,
                                        activeCustomStyleId = null
                                    )
                                }
                            },
                            onFractionChanged = { newFrac ->
                                val diopters = ((1f - newFrac) * 10f).coerceIn(0f, 10f)
                                onUpdatePro {
                                    it.copy(
                                        isFocusManual = true,
                                        focusDistanceDiopters = diopters,
                                        activeCustomStyleId = null
                                    )
                                }
                            }
                        )
                    }

                    ProParameterTab.ISO -> {
                        val currentIdx = ISO_STOPS.indexOfFirst { it >= proState.isoSensitivity }.let {
                            if (it == -1) ISO_STOPS.lastIndex else it
                        }
                        val fraction = currentIdx.toFloat() / (ISO_STOPS.size - 1).coerceAtLeast(1)
                        ProFineTickScale(
                            fraction = fraction,
                            showFocusEndIcons = false,
                            onStepDelta = { dir ->
                                val nextIdx = (currentIdx + dir).coerceIn(0, ISO_STOPS.lastIndex)
                                onUpdatePro {
                                    it.copy(
                                        isIsoManual = true,
                                        isoSensitivity = ISO_STOPS[nextIdx],
                                        activeCustomStyleId = null
                                    )
                                }
                            },
                            onFractionChanged = { newFrac ->
                                val idx = (newFrac * (ISO_STOPS.size - 1)).roundToInt().coerceIn(0, ISO_STOPS.lastIndex)
                                onUpdatePro {
                                    it.copy(
                                        isIsoManual = true,
                                        isoSensitivity = ISO_STOPS[idx],
                                        activeCustomStyleId = null
                                    )
                                }
                            }
                        )
                    }

                    ProParameterTab.SHUTTER_SPEED -> {
                        val currentIdx = activeShutterStops.indexOfFirst { it.first >= proState.shutterSpeedNs }.let {
                            if (it == -1) activeShutterStops.lastIndex else it
                        }
                        val fraction = currentIdx.toFloat() / (activeShutterStops.size - 1).coerceAtLeast(1)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ProFineTickScale(
                                    fraction = fraction,
                                    showFocusEndIcons = false,
                                    onStepDelta = { dir ->
                                        val nextIdx = (currentIdx + dir).coerceIn(0, activeShutterStops.lastIndex)
                                        onUpdatePro {
                                            it.copy(
                                                isShutterManual = true,
                                                shutterSpeedNs = activeShutterStops[nextIdx].first,
                                                activeCustomStyleId = null
                                            )
                                        }
                                    },
                                    onFractionChanged = { newFrac ->
                                        val idx = (newFrac * (activeShutterStops.size - 1)).roundToInt().coerceIn(0, activeShutterStops.lastIndex)
                                        onUpdatePro {
                                            it.copy(
                                                isShutterManual = true,
                                                shutterSpeedNs = activeShutterStops[idx].first,
                                                activeCustomStyleId = null
                                            )
                                        }
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        onUpdatePro {
                                            val nextF = when {
                                                it.simulatedApertureFStop < 1.7f -> 2.0f
                                                it.simulatedApertureFStop < 2.3f -> 2.8f
                                                else -> 1.5f
                                            }
                                            it.copy(simulatedApertureFStop = nextF, activeCustomStyleId = null)
                                        }
                                    }
                                    .testTag("pro_aperture_toggle_pill")
                            ) {
                                Text(
                                    text = proState.formatAperture(),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    ProParameterTab.WHITE_BALANCE -> {
                        val fraction = ((proState.whiteBalanceKelvin - 2300f) / (9000f - 2300f)).coerceIn(0f, 1f)
                        ProFineTickScale(
                            fraction = fraction,
                            showFocusEndIcons = false,
                            onStepDelta = { dir ->
                                val nextK = (proState.whiteBalanceKelvin + dir * 200).coerceIn(2300, 9000)
                                onUpdatePro {
                                    it.copy(
                                        isWhiteBalanceManual = true,
                                        whiteBalanceKelvin = nextK,
                                        activeCustomStyleId = null
                                    )
                                }
                            },
                            onFractionChanged = { newFrac ->
                                val rawK = 2300f + newFrac * (9000f - 2300f)
                                val snappedK = ((rawK / 100f).roundToInt() * 100).coerceIn(2300, 9000)
                                onUpdatePro {
                                    it.copy(
                                        isWhiteBalanceManual = true,
                                        whiteBalanceKelvin = snappedK,
                                        activeCustomStyleId = null
                                    )
                                }
                            }
                        )
                    }

                    ProParameterTab.BRIGHTNESS -> {
                        val fraction = ((proState.evCompensation + 4.0f) / 8.0f).coerceIn(0f, 1f)
                        ProFineTickScale(
                            fraction = fraction,
                            showFocusEndIcons = false,
                            onStepDelta = { dir ->
                                val nextEv = ((proState.evCompensation + dir * 0.3f) * 10f).roundToInt() / 10f
                                onUpdatePro {
                                    it.copy(
                                        evCompensation = nextEv.coerceIn(-4.0f, 4.0f),
                                        activeCustomStyleId = null
                                    )
                                }
                            },
                            onFractionChanged = { newFrac ->
                                val rawEv = -4.0f + newFrac * 8.0f
                                val snappedEv = (rawEv * 10f).roundToInt() / 10f
                                onUpdatePro {
                                    it.copy(
                                        evCompensation = snappedEv.coerceIn(-4.0f, 4.0f),
                                        activeCustomStyleId = null
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // 3. Symmetric 6-Column Pro Parameter Strip (ISO | Shutter | Tone | MF | WB | EV)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProColumnItem(
                isSelected = activeTab == ProParameterTab.ISO,
                isManual = proState.isIsoManual,
                topGlyph = { tint ->
                    Text(
                        text = "ISO",
                        color = tint,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                primaryValue = proState.formatIso(),
                secondaryValue = null,
                onClick = { onSelectTab(ProParameterTab.ISO) },
                testTag = "pro_col_iso"
            )

            ProColumnItem(
                isSelected = activeTab == ProParameterTab.SHUTTER_SPEED,
                isManual = proState.isShutterManual,
                topGlyph = { tint ->
                    Icon(
                        imageVector = Icons.Default.Camera,
                        contentDescription = "Shutter and Aperture",
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                },
                primaryValue = proState.formatShutterSpeed(),
                secondaryValue = null,
                onClick = { onSelectTab(ProParameterTab.SHUTTER_SPEED) },
                testTag = "pro_col_shutter"
            )

            ProColumnItem(
                isSelected = activeTab == ProParameterTab.COLOR_TONE,
                isManual = proState.filmStyle != CameraFilmStyle.STANDARD || proState.activeCustomStyleId != null,
                topGlyph = { tint ->
                    Icon(
                        imageVector = Icons.Default.FilterVintage,
                        contentDescription = "Color Tone and Film Style",
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                },
                primaryValue = proState.formatTone(),
                secondaryValue = null,
                onClick = { onSelectTab(ProParameterTab.COLOR_TONE) },
                testTag = "pro_col_tone"
            )

            ProColumnItem(
                isSelected = activeTab == ProParameterTab.FOCUS,
                isManual = proState.isFocusManual,
                topGlyph = { tint ->
                    Icon(
                        imageVector = Icons.Default.CenterFocusStrong,
                        contentDescription = "Manual Focus",
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                },
                primaryValue = proState.formatFocus(),
                secondaryValue = null,
                onClick = { onSelectTab(ProParameterTab.FOCUS) },
                testTag = "pro_col_focus"
            )

            ProColumnItem(
                isSelected = activeTab == ProParameterTab.WHITE_BALANCE,
                isManual = proState.isWhiteBalanceManual,
                topGlyph = { tint ->
                    Text(
                        text = "WB",
                        color = tint,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                primaryValue = proState.formatWb(),
                secondaryValue = null,
                onClick = { onSelectTab(ProParameterTab.WHITE_BALANCE) },
                testTag = "pro_col_wb"
            )

            ProColumnItem(
                isSelected = activeTab == ProParameterTab.BRIGHTNESS,
                isManual = proState.evCompensation != 0f,
                topGlyph = { tint ->
                    Icon(
                        imageVector = Icons.Default.Exposure,
                        contentDescription = "Exposure Value",
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                },
                primaryValue = proState.formatEv(),
                secondaryValue = null,
                onClick = { onSelectTab(ProParameterTab.BRIGHTNESS) },
                testTag = "pro_col_ev"
            )
        }
    }
}

/**
 * Compact Material 3 Tonal Spot Quick-Stops Dropdown for Pro Photo & Pro Video mode.
 * Houses Focus presets (`Macro`, `Close`, `Mid`, `Far`, `∞ Inf`), ISO stops, Shutter stops,
 * White Balance presets, and EV compensation stops without consuming a separate vertical row.
 */
@Composable
private fun ProParameterQuickStopsDropdown(
    activeTab: ProParameterTab,
    proState: ProManualState,
    activeValueDisplay: String,
    shutterStops: List<Pair<Long, String>> = SHUTTER_STOPS,
    onUpdatePro: ((ProManualState) -> ProManualState) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var expanded by remember(activeTab) { mutableStateOf(false) }

    val shortTabTitle = when (activeTab) {
        ProParameterTab.FOCUS -> "Focus"
        ProParameterTab.ISO -> "ISO"
        ProParameterTab.SHUTTER_SPEED -> "Shutter"
        ProParameterTab.WHITE_BALANCE -> "WB"
        ProParameterTab.BRIGHTNESS -> "EV"
        ProParameterTab.COLOR_TONE -> "Tone"
    }

    val focusPresetLabel = if (proState.isFocusManual) {
        FOCUS_STOPS.minByOrNull { kotlin.math.abs(proState.focusDistanceDiopters - it.first) }
            ?.takeIf { kotlin.math.abs(proState.focusDistanceDiopters - it.first) < 0.8f }
            ?.second ?: activeValueDisplay
    } else {
        activeValueDisplay
    }

    val displayBadge = when (activeTab) {
        ProParameterTab.FOCUS -> focusPresetLabel
        ProParameterTab.SHUTTER_SPEED -> proState.formatShutterSpeed()
        else -> activeValueDisplay
    }

    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (expanded) cs.primaryContainer else cs.surfaceContainerHigh)
                .border(
                    width = 1.dp,
                    color = if (expanded) cs.primary else cs.primary.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { expanded = !expanded }
                .padding(horizontal = 8.dp, vertical = 3.dp)
                .testTag("pro_quick_stops_dropdown_button")
        ) {
            Text(
                text = shortTabTitle,
                color = if (expanded) cs.onPrimaryContainer else cs.onSurface.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = displayBadge,
                color = if (expanded) cs.onPrimaryContainer else cs.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = "Select $shortTabTitle preset",
                tint = if (expanded) cs.onPrimaryContainer else cs.primary,
                modifier = Modifier.size(15.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = cs.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .testTag("pro_quick_stops_dropdown_menu")
        ) {
            when (activeTab) {
                ProParameterTab.FOCUS -> {
                    FOCUS_STOPS.forEachIndexed { idx, stop ->
                        val selected = proState.isFocusManual &&
                            kotlin.math.abs(proState.focusDistanceDiopters - stop.first) < 0.8f
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stop.second,
                                    color = if (selected) cs.primary else cs.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                expanded = false
                                onUpdatePro {
                                    it.copy(
                                        isFocusManual = true,
                                        focusDistanceDiopters = stop.first,
                                        activeCustomStyleId = null
                                    )
                                }
                            },
                            modifier = Modifier.testTag("pro_quick_stop_item_$idx")
                        )
                    }
                }

                ProParameterTab.ISO -> {
                    ISO_STOPS.forEachIndexed { idx, stop ->
                        val selected = proState.isIsoManual && proState.isoSensitivity == stop
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "ISO $stop",
                                    color = if (selected) cs.primary else cs.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                                }
                            } else null,
                            onClick = {
                                expanded = false
                                onUpdatePro {
                                    it.copy(isIsoManual = true, isoSensitivity = stop, activeCustomStyleId = null)
                                }
                            },
                            modifier = Modifier.testTag("pro_quick_stop_item_$idx")
                        )
                    }
                }

                ProParameterTab.SHUTTER_SPEED -> {
                    shutterStops.forEachIndexed { idx, stop ->
                        val selected = proState.isShutterManual && proState.shutterSpeedNs == stop.first
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stop.second,
                                    color = if (selected) cs.primary else cs.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                                }
                            } else null,
                            onClick = {
                                expanded = false
                                onUpdatePro {
                                    it.copy(isShutterManual = true, shutterSpeedNs = stop.first, activeCustomStyleId = null)
                                }
                            },
                            modifier = Modifier.testTag("pro_quick_stop_item_$idx")
                        )
                    }
                }

                ProParameterTab.WHITE_BALANCE -> {
                    WB_STOPS.forEachIndexed { idx, stop ->
                        val selected = proState.isWhiteBalanceManual && kotlin.math.abs(proState.whiteBalanceKelvin - stop) <= 150
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${stop}K",
                                    color = if (selected) cs.primary else cs.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                                }
                            } else null,
                            onClick = {
                                expanded = false
                                onUpdatePro {
                                    it.copy(isWhiteBalanceManual = true, whiteBalanceKelvin = stop, activeCustomStyleId = null)
                                }
                            },
                            modifier = Modifier.testTag("pro_quick_stop_item_$idx")
                        )
                    }
                }

                ProParameterTab.BRIGHTNESS -> {
                    EV_STOPS.forEachIndexed { idx, stop ->
                        val selected = kotlin.math.abs(proState.evCompensation - stop) < 0.12f
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (stop == 0f) "0.0 EV" else String.format(Locale.US, "%+.1f EV", stop),
                                    color = if (selected) cs.primary else cs.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                                }
                            } else null,
                            onClick = {
                                expanded = false
                                onUpdatePro {
                                    it.copy(evCompensation = stop, activeCustomStyleId = null)
                                }
                            },
                            modifier = Modifier.testTag("pro_quick_stop_item_$idx")
                        )
                    }
                }

                ProParameterTab.COLOR_TONE -> {
                    CameraFilmStyle.entries.forEachIndexed { idx, style ->
                        val selected = proState.activeCustomStyleId == null && proState.filmStyle == style
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${style.categoryTag} • ${style.label}",
                                    color = if (selected) cs.primary else cs.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            },
                            trailingIcon = if (selected) {
                                {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                                }
                            } else null,
                            onClick = {
                                expanded = false
                                onUpdatePro {
                                    it.copy(filmStyle = style, activeCustomStyleId = null)
                                }
                            },
                            modifier = Modifier.testTag("pro_quick_stop_item_$idx")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProColumnItem(
    isSelected: Boolean,
    isManual: Boolean,
    topGlyph: @Composable (Color) -> Unit,
    primaryValue: String,
    secondaryValue: String?,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    val activeAccent = cs.primary
    val tintColor = when {
        isSelected || isManual -> activeAccent
        else -> cs.onSurface
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) cs.primaryContainer.copy(alpha = 0.45f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 5.dp, vertical = 2.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(17.dp)
        ) {
            topGlyph(tintColor)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = primaryValue,
            color = tintColor,
            fontSize = 10.sp,
            fontWeight = if (isSelected || isManual) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        if (secondaryValue != null) {
            Text(
                text = secondaryValue,
                color = tintColor.copy(alpha = 0.9f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * Compact Interactive Fine-Tick Ruler Scale with:
 * - `-` and `+` fine-step adjustment buttons on left & right
 * - `rememberUpdatedState` continuous drag gesture + overlaid Material 3 `Slider`
 * - Tonal Spot primary circle indicator above the active tick mark
 * - Optional Macro Flower icon on the left & Mountain Infinity icon on the right
 */
@Composable
private fun ProFineTickScale(
    fraction: Float,
    showFocusEndIcons: Boolean,
    onStepDelta: (Int) -> Unit,
    onFractionChanged: (Float) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val activeAccent = cs.primary
    val latestFraction by rememberUpdatedState(fraction.coerceIn(0f, 1f))
    val latestOnFractionChanged by rememberUpdatedState(onFractionChanged)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
    ) {
        // Fine Step Decrease (-) Button
        Surface(
            color = cs.surfaceContainer,
            shape = CircleShape,
            modifier = Modifier
                .size(30.dp)
                .clickable { onStepDelta(-1) }
                .testTag("pro_scale_step_minus")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Decrease value",
                    tint = cs.onSurface,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Center Interactive Ruler with exact 1:1 finger tracking (no misaligned invisible Slider)
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .padding(horizontal = 4.dp)
                .testTag("pro_parameter_slider")
        ) {
            val widthPx = constraints.maxWidth.coerceAtLeast(1).toFloat()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(widthPx) {
                        detectTapGestures { offset ->
                            val newFrac = (offset.x / widthPx).coerceIn(0f, 1f)
                            latestOnFractionChanged(newFrac)
                        }
                    }
                    .pointerInput(widthPx) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val newFrac = (change.position.x / widthPx).coerceIn(0f, 1f)
                            latestOnFractionChanged(newFrac)
                        }
                    }
            ) {
                // Top row: Macro flower (left), active indicator dot, Mountain infinity (right)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(13.dp)
                ) {
                    if (showFocusEndIcons) {
                        Icon(
                            imageVector = Icons.Default.LocalFlorist,
                            contentDescription = "Macro Close-up Focus",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier
                                .size(12.dp)
                                .align(Alignment.CenterStart)
                        )
                        Icon(
                            imageVector = Icons.Default.Landscape,
                            contentDescription = "Infinity Landscape Focus",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier
                                .size(12.dp)
                                .align(Alignment.CenterEnd)
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(13.dp)
                    ) {
                        val dotX = latestFraction * size.width
                        drawCircle(
                            color = activeAccent,
                            radius = 4.dp.toPx(),
                            center = Offset(dotX, size.height / 2f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Fine vertical ruler ticks aligned 1:1 with touch track
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(17.dp)
                ) {
                    val totalTicks = 65
                    val w = size.width
                    val h = size.height
                    val activeTickIndex = (latestFraction * (totalTicks - 1)).roundToInt()

                    for (i in 0 until totalTicks) {
                        val x = (i.toFloat() / (totalTicks - 1)) * w
                        val isActive = i == activeTickIndex
                        val isEdgeOrCenter = i == 0 || i == totalTicks - 1 || i == totalTicks / 2 || i % 8 == 0
                        val tickTop = when {
                            isActive -> 0f
                            isEdgeOrCenter -> h * 0.15f
                            else -> h * 0.38f
                        }
                        val tickColor = when {
                            isActive -> activeAccent
                            isEdgeOrCenter -> Color.White
                            else -> Color.White.copy(alpha = 0.72f)
                        }
                        drawLine(
                            color = tickColor,
                            start = Offset(x, tickTop),
                            end = Offset(x, h),
                            strokeWidth = if (isActive || isEdgeOrCenter) 1.8.dp.toPx() else 1.1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Fine Step Increase (+) Button
        Surface(
            color = cs.surfaceContainer,
            shape = CircleShape,
            modifier = Modifier
                .size(30.dp)
                .clickable { onStepDelta(1) }
                .testTag("pro_scale_step_plus")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Increase value",
                    tint = cs.onSurface,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/**
 * Interactive Horizontal Carousel for:
 * 1. User-Saved Custom Pro Styles (`USER PRO` badge, full ISO/Shutter/WB/EV/Film config)
 * 2. Preset Camera Looks, OG Film Cameras, and Classic Digital Cameras (`Standard`, `Warm`, `Kodak 200`, `Fuji 400`, `2004 CCD`, etc.)
 */
@Composable
fun FilmAndDigicamStyleCarousel(
    selectedStyle: CameraFilmStyle,
    activeCustomStyleId: String? = null,
    customProStyles: List<CustomUserProStyle> = emptyList(),
    compactInlineStrip: Boolean = false,
    onSelectStyle: (CameraFilmStyle) -> Unit,
    onApplyCustomProStyle: (CustomUserProStyle) -> Unit = {},
    onDeleteCustomProStyle: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    if (compactInlineStrip) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
            modifier = modifier
                .fillMaxWidth()
                .testTag("film_style_carousel")
        ) {
            if (customProStyles.isNotEmpty()) {
                items(customProStyles, key = { "custom_${it.id}" }) { customStyle ->
                    val isSelected = activeCustomStyleId == customStyle.id
                    Surface(
                        color = if (isSelected) cs.primary else cs.secondaryContainer.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) cs.onPrimaryContainer else cs.primary.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onApplyCustomProStyle(customStyle) }
                            .testTag("custom_pro_style_chip_${customStyle.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = "PRO",
                                    color = if (isSelected) cs.onPrimary.copy(alpha = 0.78f) else cs.primary,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = customStyle.name,
                                    color = if (isSelected) cs.onPrimary else cs.onSecondaryContainer,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete custom style",
                                tint = if (isSelected) cs.onPrimary.copy(alpha = 0.75f) else cs.onSecondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(12.dp)
                                    .clickable { onDeleteCustomProStyle(customStyle.id) }
                            )
                        }
                    }
                }
            }

            items(CameraFilmStyle.entries, key = { it.id }) { style ->
                val isSelected = activeCustomStyleId == null && style == selectedStyle
                val swatchColor = when (style) {
                    CameraFilmStyle.STANDARD -> Color(0xFFDDE3EA)
                    CameraFilmStyle.WARM_GOLD -> Color(0xFFFFB74D)
                    CameraFilmStyle.COOL_CHROME -> Color(0xFF64B5F6)
                    CameraFilmStyle.KODAK_GOLD_200 -> Color(0xFFFFC107)
                    CameraFilmStyle.FUJI_SUPERIA_400 -> Color(0xFF4CAF50)
                    CameraFilmStyle.CINESTILL_800T -> Color(0xFF00BCD4)
                    CameraFilmStyle.ILFORD_HP5_BW -> Color(0xFF9E9E9E)
                    CameraFilmStyle.CYBERSHOT_CCD_2004 -> Color(0xFFFF7043)
                    CameraFilmStyle.RICOH_GR_POSITIVE -> Color(0xFFE57373)
                }
                Surface(
                    color = if (isSelected) cs.primary else cs.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) cs.onPrimaryContainer.copy(alpha = 0.55f) else cs.outlineVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectStyle(style) }
                        .testTag("film_style_chip_${style.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    1.dp,
                                    if (isSelected) cs.onPrimary.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.4f),
                                    CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = style.categoryTag,
                                color = if (isSelected) cs.onPrimary.copy(alpha = 0.78f) else cs.primary,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = style.label,
                                color = if (isSelected) cs.onPrimary else cs.onSurface,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        return
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("film_style_carousel")
    ) {
        // 1. Built-in Presets, OG Film & Digicam Styles (always immediately visible first!)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("builtin_film_styles_row")
        ) {
            items(CameraFilmStyle.entries, key = { it.id }) { style ->
                val isSelected = activeCustomStyleId == null && style == selectedStyle
                val badgeColor = when (style.categoryTag) {
                    "OG FILM" -> cs.primary
                    "DIGICAM" -> cs.tertiary
                    "PRESET" -> cs.secondary
                    else -> cs.onSurfaceVariant
                }
                val swatchColor = when (style) {
                    CameraFilmStyle.STANDARD -> Color(0xFFDDE3EA)
                    CameraFilmStyle.WARM_GOLD -> Color(0xFFFFB74D)
                    CameraFilmStyle.COOL_CHROME -> Color(0xFF64B5F6)
                    CameraFilmStyle.KODAK_GOLD_200 -> Color(0xFFFFC107)
                    CameraFilmStyle.FUJI_SUPERIA_400 -> Color(0xFF4CAF50)
                    CameraFilmStyle.CINESTILL_800T -> Color(0xFF00BCD4)
                    CameraFilmStyle.ILFORD_HP5_BW -> Color(0xFF9E9E9E)
                    CameraFilmStyle.CYBERSHOT_CCD_2004 -> Color(0xFFFF7043)
                    CameraFilmStyle.RICOH_GR_POSITIVE -> Color(0xFFE57373)
                }

                Surface(
                    color = if (isSelected) cs.primary else cs.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) cs.onPrimaryContainer.copy(alpha = 0.55f) else cs.outlineVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectStyle(style) }
                        .testTag("film_style_chip_${style.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    1.dp,
                                    if (isSelected) cs.onPrimary.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.4f),
                                    CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = style.categoryTag,
                                color = if (isSelected) cs.onPrimary.copy(alpha = 0.78f) else badgeColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = style.label,
                                color = if (isSelected) cs.onPrimary else cs.onSurface,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // 2. Saved & Imported Custom Pro Presets in their own dedicated row
        if (customProStyles.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_pro_styles_row")
            ) {
                items(customProStyles, key = { it.id }) { customStyle ->
                    val isSelected = activeCustomStyleId == customStyle.id
                    Surface(
                        color = if (isSelected) cs.primary else cs.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) cs.onPrimaryContainer else cs.primary.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onApplyCustomProStyle(customStyle) }
                            .testTag("custom_pro_style_chip_${customStyle.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = "PRO • ${customStyle.summaryBadge()}",
                                    color = if (isSelected) cs.onPrimary.copy(alpha = 0.78f) else cs.primary,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = customStyle.name,
                                    color = if (isSelected) cs.onPrimary else cs.onSecondaryContainer,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete custom style",
                                tint = if (isSelected) cs.onPrimary.copy(alpha = 0.75f) else cs.onSecondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onDeleteCustomProStyle(customStyle.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating Film, Digicam & Custom Pro Styles Sheet (accessible from the bottom-right Styles icon button).
 * Uses the unified Material 3 Tonal Spot color scheme across every button, chip, border, and surface.
 */
@Composable
fun FilmStylesPopupSheet(
    proState: ProManualState,
    customProStyles: List<CustomUserProStyle>,
    onSelectStyle: (CameraFilmStyle) -> Unit,
    onSaveCurrentProConfig: (String) -> Unit,
    onApplyCustomProStyle: (CustomUserProStyle) -> Unit,
    onDeleteCustomProStyle: (String) -> Unit,
    onOpenSettingsForExportImport: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var newStyleName by remember { mutableStateOf("") }
    var showSaveInput by remember { mutableStateOf(false) }

    Surface(
        color = cs.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        tonalElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                cs.primary.copy(alpha = 0.4f),
                RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
            )
            .testTag("film_styles_popup_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeCustom = customProStyles.firstOrNull { it.id == proState.activeCustomStyleId }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Styles, OG Film & Custom Pro Configs",
                        color = cs.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (activeCustom != null) {
                            "${activeCustom.name} • ${activeCustom.summaryBadge()}"
                        } else {
                            "${proState.filmStyle.label}: ${proState.filmStyle.subtitle}"
                        },
                        color = cs.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainer)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close styles",
                        tint = cs.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Bar: Save Current Pro Config into Styles + Export/Import in Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showSaveInput = !showSaveInput },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_save_pro_style_toggle")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Save Pro Config in Styles",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Button(
                    onClick = onOpenSettingsForExportImport,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.secondaryContainer,
                        contentColor = cs.onSecondaryContainer
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("sheet_export_import_styles_button")
                ) {
                    Text(
                        text = "Export / Import Files",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            AnimatedVisibility(visible = showSaveInput) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    OutlinedTextField(
                        value = newStyleName,
                        onValueChange = { newStyleName = it },
                        placeholder = {
                            Text(
                                "Custom style name (e.g. Astro Warm 1600)",
                                color = cs.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        },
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
                    Button(
                        onClick = {
                            onSaveCurrentProConfig(newStyleName)
                            newStyleName = ""
                            showSaveInput = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FilmAndDigicamStyleCarousel(
                selectedStyle = proState.filmStyle,
                activeCustomStyleId = proState.activeCustomStyleId,
                customProStyles = customProStyles,
                onSelectStyle = onSelectStyle,
                onApplyCustomProStyle = onApplyCustomProStyle,
                onDeleteCustomProStyle = onDeleteCustomProStyle
            )
        }
    }
}
