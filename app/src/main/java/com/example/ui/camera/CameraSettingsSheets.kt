package com.example.ui.camera

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.RawOn
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.camera.AspectRatioOption
import com.example.camera.CameraSettingsState
import com.example.camera.CapturedMediaItem
import com.example.camera.CustomUserProStyle
import com.example.camera.DeviceCameraLens
import com.example.camera.FlashMode
import com.example.camera.GridType
import com.example.camera.ProManualState
import com.example.camera.TimerMode
import com.example.camera.TopLevelCategory
import com.example.camera.VideoFps
import com.example.camera.VideoResolution
import com.example.camera.VideoStabilizationMode
import com.example.ui.theme.PixelBlack
import com.example.ui.theme.PixelRecordBrightRed
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Low-profile, flagship camera-native Quick Settings Sheet.
 * Replaces two-step boxy tiles with instant 1-tap inline segmented rows so the viewfinder stays visible.
 */
@Composable
fun QuickSettingsSheet(
    topCategory: TopLevelCategory,
    settings: CameraSettingsState,
    onUpdateSettings: ((CameraSettingsState) -> CameraSettingsState) -> Unit,
    onOpenFullSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var showStackSliders by remember(topCategory) { mutableStateOf(false) }

    Surface(
        color = cs.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 0.75.dp,
                color = cs.outlineVariant.copy(alpha = 0.28f),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            )
            .testTag("quick_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Subtle drag indicator
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(cs.onSurfaceVariant.copy(alpha = 0.35f))
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Minimal camera-style header: Title + All Settings tonal pill + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (topCategory == TopLevelCategory.PHOTO) "Photo" else "Video",
                    color = cs.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = cs.surfaceContainerHigh,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .clickable(onClick = onOpenFullSettings)
                            .testTag("more_settings_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "All settings",
                                color = cs.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close quick settings",
                            tint = cs.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (topCategory == TopLevelCategory.PHOTO) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickSegmentedRow(
                        label = "Flash",
                        icon = when (settings.flashMode) {
                            FlashMode.ON -> Icons.Default.FlashOn
                            FlashMode.AUTO -> Icons.Default.FlashAuto
                            FlashMode.NIGHT_SIGHT -> Icons.Default.NightlightRound
                            FlashMode.OFF -> Icons.Default.FlashOff
                        },
                        options = FlashMode.entries,
                        selected = settings.flashMode,
                        labelMapper = { it.label },
                        onSelect = { mode -> onUpdateSettings { it.copy(flashMode = mode) } }
                    )

                    QuickSegmentedRow(
                        label = "Timer",
                        icon = Icons.Default.Timer,
                        options = TimerMode.entries,
                        selected = settings.timerMode,
                        labelMapper = { it.label },
                        onSelect = { t -> onUpdateSettings { it.copy(timerMode = t) } }
                    )

                    QuickSegmentedRow(
                        label = "Ratio",
                        icon = Icons.Default.AspectRatio,
                        options = AspectRatioOption.entries,
                        selected = settings.aspectRatio,
                        labelMapper = { if (it == AspectRatioOption.RATIO_4_3) "4:3" else "16:9" },
                        onSelect = { r -> onUpdateSettings { it.copy(aspectRatio = r) } }
                    )

                    QuickSegmentedRow(
                        label = "Grid",
                        icon = Icons.Default.GridOn,
                        options = GridType.entries,
                        selected = settings.gridType,
                        labelMapper = {
                            when (it) {
                                GridType.NONE -> "Off"
                                GridType.THREE_BY_THREE -> "3×3"
                                GridType.FOUR_BY_FOUR -> "4×4"
                                GridType.GOLDEN_RATIO -> "Phi"
                            }
                        },
                        onSelect = { g -> onUpdateSettings { it.copy(gridType = g) } }
                    )

                    QuickSegmentedRow(
                        label = "Format",
                        icon = Icons.Default.RawOn,
                        options = listOf(false, true),
                        selected = settings.rawPlusJpegEnabled,
                        labelMapper = { if (it) "RAW+JPG" else "JPEG" },
                        onSelect = { raw -> onUpdateSettings { it.copy(rawPlusJpegEnabled = raw) } }
                    )

                    // Compact Stacking strip + toggleable 1–200 fine controls
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.width(74.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = if (settings.photoStackCount > 1) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Stack",
                                color = cs.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(listOf(1, 8, 16, 50, 100, 200)) { preset ->
                                val selected = settings.photoStackCount == preset
                                Surface(
                                    color = if (selected) cs.primary else cs.surfaceContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .clickable {
                                            onUpdateSettings { it.copy(photoStackCount = preset) }
                                        }
                                        .testTag("photo_stack_preset_$preset")
                                ) {
                                    Text(
                                        text = if (preset == 1) "Off" else "${preset}x",
                                        color = if (selected) cs.onPrimary else cs.onSurface,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            color = if (showStackSliders) cs.primaryContainer else cs.surfaceContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clickable { showStackSliders = !showStackSliders }
                                .testTag("quick_stack_fine_toggle")
                        ) {
                            Icon(
                                imageVector = if (showStackSliders) Icons.Default.KeyboardArrowUp else Icons.Default.Tune,
                                contentDescription = "Fine stacking controls",
                                tint = if (showStackSliders) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .size(15.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showStackSliders,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Surface(
                            color = cs.surfaceContainerLow,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expanded_quick_setting_tab")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                CompactStackSliderRow(
                                    label = "Photo stack",
                                    badge = if (settings.photoStackCount <= 1) "Off" else "${settings.photoStackCount}x",
                                    minFrames = 1,
                                    maxFrames = 200,
                                    currentFrames = settings.photoStackCount.coerceIn(1, 200),
                                    testTag = "photo_stack_slider",
                                    onSelect = { count ->
                                        onUpdateSettings { it.copy(photoStackCount = count) }
                                    }
                                )
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = cs.outlineVariant.copy(alpha = 0.25f)
                                )
                                CompactStackSliderRow(
                                    label = "Astro stack",
                                    badge = if (settings.astrophotographyAutoEnabled) "${settings.valastroStackCount}x" else "Off",
                                    minFrames = 6,
                                    maxFrames = 200,
                                    currentFrames = settings.valastroStackCount.coerceIn(6, 200),
                                    testTag = "astro_stack_slider",
                                    onSelect = { count ->
                                        onUpdateSettings {
                                            it.copy(
                                                astrophotographyAutoEnabled = true,
                                                valastroStackCount = count
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickSegmentedRow(
                        label = "Quality",
                        icon = Icons.Default.Hd,
                        options = VideoResolution.entries,
                        selected = settings.videoResolution,
                        labelMapper = { if (it == VideoResolution.UHD_4K) "4K UHD" else "1080p FHD" },
                        onSelect = { res -> onUpdateSettings { it.copy(videoResolution = res) } }
                    )

                    QuickSegmentedRow(
                        label = "FPS",
                        icon = Icons.Default.Speed,
                        options = VideoFps.entries,
                        selected = settings.videoFps,
                        labelMapper = {
                            when (it) {
                                VideoFps.AUTO -> "Auto"
                                VideoFps.FPS_24 -> "24"
                                VideoFps.FPS_30 -> "30"
                                VideoFps.FPS_60 -> "60"
                            }
                        },
                        onSelect = { fps -> onUpdateSettings { it.copy(videoFps = fps) } }
                    )

                    QuickSegmentedRow(
                        label = "Steady",
                        icon = Icons.Default.Videocam,
                        options = VideoStabilizationMode.entries,
                        selected = settings.videoStabilization,
                        labelMapper = {
                            when (it) {
                                VideoStabilizationMode.STANDARD -> "Std"
                                VideoStabilizationMode.LOCKED -> "Lock"
                                VideoStabilizationMode.ACTIVE -> "Steady"
                                VideoStabilizationMode.CINEMATIC_PAN -> "Pan"
                            }
                        },
                        onSelect = { stab -> onUpdateSettings { it.copy(videoStabilization = stab) } }
                    )

                    // Direct toggle pills row: Mic Audio, 10-bit HDR, Speech Enhance
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickTogglePill(
                            label = if (settings.recordVideoAudioEnabled) "Mic On" else "Muted",
                            icon = if (settings.recordVideoAudioEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                            active = settings.recordVideoAudioEnabled,
                            onClick = {
                                onUpdateSettings { it.copy(recordVideoAudioEnabled = !it.recordVideoAudioEnabled) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickTogglePill(
                            label = "10-bit HDR",
                            icon = Icons.Default.AutoAwesome,
                            active = settings.videoHdr10BitEnabled,
                            onClick = {
                                onUpdateSettings { it.copy(videoHdr10BitEnabled = !it.videoHdr10BitEnabled) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickTogglePill(
                            label = "Speech",
                            icon = Icons.Default.RecordVoiceOver,
                            active = settings.speechEnhancementEnabled,
                            onClick = {
                                onUpdateSettings { it.copy(speechEnhancementEnabled = !it.speechEnhancementEnabled) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun <T> QuickSegmentedRow(
    label: String,
    icon: ImageVector,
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.width(74.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = cs.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            color = cs.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                options.forEach { option ->
                    val isSelected = option == selected
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) cs.primary else Color.Transparent,
                        animationSpec = tween(140),
                        label = "seg_$label"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(pillColor)
                            .clickable { onSelect(option) }
                            .padding(vertical = 7.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = labelMapper(option),
                            color = if (isSelected) cs.onPrimary else cs.onSurface.copy(alpha = 0.85f),
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTogglePill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = if (active) cs.primaryContainer else cs.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                fontSize = 11.5.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactStackSliderRow(
    label: String,
    badge: String,
    minFrames: Int,
    maxFrames: Int,
    currentFrames: Int,
    testTag: String,
    onSelect: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = cs.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = badge,
                color = cs.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = currentFrames.toFloat().coerceIn(minFrames.toFloat(), maxFrames.toFloat()),
            onValueChange = { raw -> onSelect(raw.roundToInt().coerceIn(minFrames, maxFrames)) },
            valueRange = minFrames.toFloat()..maxFrames.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = cs.primary,
                activeTrackColor = cs.primary,
                inactiveTrackColor = cs.surfaceContainerHighest
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .testTag(testTag)
        )
    }
}

/**
 * Sleek dark Video Stabilization Selector Popup matching the redesigned camera sheets.
 */
@Composable
fun StabilizationPopupCard(
    selectedMode: VideoStabilizationMode,
    onSelectMode: (VideoStabilizationMode) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .border(0.75.dp, cs.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            .testTag("stabilization_popup_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stabilization",
                    color = cs.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainer)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = cs.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            VideoStabilizationMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) cs.primaryContainer.copy(alpha = 0.45f) else Color.Transparent)
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mode.label,
                            color = if (isSelected) cs.primary else cs.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = mode.description,
                            color = cs.onSurfaceVariant,
                            fontSize = 11.5.sp
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean, Flagship Camera-Native Full Settings Screen.
 * Replaces cluttered accordion boxes and verbose captions with calm, grouped dark tonal cards,
 * inline controls, and expandable drawers only for multi-step items (stacking, custom styles, lenses).
 */
@Composable
fun FullCameraSettingsScreen(
    settings: CameraSettingsState,
    proManual: ProManualState,
    customProStyles: List<CustomUserProStyle>,
    availableLenses: List<DeviceCameraLens>,
    onUpdateSettings: ((CameraSettingsState) -> CameraSettingsState) -> Unit,
    onSaveProStyle: (String) -> Unit,
    onApplyCustomProStyle: (CustomUserProStyle) -> Unit,
    onDeleteCustomProStyle: (String) -> Unit,
    onExportProStylesToUri: (Uri) -> Unit,
    onImportProStylesFromUri: (Uri) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val cs = MaterialTheme.colorScheme

    var photoStackExpanded by remember { mutableStateOf(false) }
    var astroStackExpanded by remember { mutableStateOf(false) }
    var customStylesExpanded by remember { mutableStateOf(false) }
    var hardwareLensesExpanded by remember { mutableStateOf(false) }
    var customStyleNameInput by remember { mutableStateOf("") }

    val exportProStylesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { targetUri: Uri? ->
        if (targetUri != null) {
            onExportProStylesToUri(targetUri)
        }
    }

    val importProStylesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { sourceUri: Uri? ->
        if (sourceUri != null) {
            onImportProStylesFromUri(sourceUri)
        }
    }

    Surface(
        color = PixelBlack,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("full_settings_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean minimalist Top App Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to camera",
                        tint = cs.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Camera settings",
                    color = cs.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // SECTION 1: GENERAL
                CameraSettingsSection(title = "GENERAL") {
                    CameraSettingsInlineSegmentedRow(
                        title = "Framing grid",
                        options = GridType.entries,
                        selected = settings.gridType,
                        labelMapper = {
                            when (it) {
                                GridType.NONE -> "Off"
                                GridType.THREE_BY_THREE -> "3×3"
                                GridType.FOUR_BY_FOUR -> "4×4"
                                GridType.GOLDEN_RATIO -> "Golden"
                            }
                        },
                        onSelect = { g -> onUpdateSettings { it.copy(gridType = g) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Horizon level",
                        checked = settings.showHorizonLeveler,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showHorizonLeveler = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Optical lens bar",
                        subtitle = "Quick 0.5× / 1× / 5× viewfinder buttons",
                        checked = settings.enableLensSwitcherPill,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(enableLensSwitcherPill = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Camera sounds",
                        checked = settings.cameraSoundsEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(cameraSoundsEnabled = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Save location",
                        checked = settings.saveLocationEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(saveLocationEnabled = v) } }
                    )
                }

                // SECTION 2: PHOTO & PRO
                CameraSettingsSection(title = "PHOTO & PRO") {
                    CameraSettingsSwitchRow(
                        title = "RAW + JPEG",
                        subtitle = "16-bit DNG alongside JPEG",
                        checked = settings.rawPlusJpegEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(rawPlusJpegEnabled = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Ultra HDR",
                        checked = settings.ultraHdrEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(ultraHdrEnabled = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Rich color (DCI-P3)",
                        checked = settings.richColorDciP3Enabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(richColorDciP3Enabled = v) } }
                    )
                    SettingsRowDivider()

                    // Expandable Photo Stacking (1–200 frames)
                    CameraSettingsExpandableRow(
                        title = "Photo stacking",
                        valueText = if (settings.photoStackCount <= 1) "Off" else "${settings.photoStackCount} frames",
                        expanded = photoStackExpanded,
                        onToggle = { photoStackExpanded = !photoStackExpanded }
                    ) {
                        SettingsStackCountControls(
                            presets = listOf(1, 8, 16, 25, 50, 100, 150, 200),
                            minFrames = 1,
                            maxFrames = 200,
                            currentFrames = settings.photoStackCount.coerceIn(1, 200),
                            presetLabelMapper = { if (it <= 1) "Off" else "${it}x" },
                            testTagPrefix = "settings_photo_stack",
                            onSelect = { count -> onUpdateSettings { it.copy(photoStackCount = count) } }
                        )
                    }
                    SettingsRowDivider()

                    // Astrophotography Toggle + Expandable Frame Count (6–200)
                    CameraSettingsSwitchRow(
                        title = "Astrophotography",
                        subtitle = if (settings.astrophotographyAutoEnabled) "${settings.valastroStackCount} stacked exposures" else null,
                        checked = settings.astrophotographyAutoEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(astrophotographyAutoEnabled = v) } }
                    )
                    AnimatedVisibility(visible = settings.astrophotographyAutoEnabled) {
                        Column {
                            SettingsRowDivider()
                            CameraSettingsExpandableRow(
                                title = "Astro frame count",
                                valueText = "${settings.valastroStackCount} frames",
                                expanded = astroStackExpanded,
                                onToggle = { astroStackExpanded = !astroStackExpanded }
                            ) {
                                SettingsStackCountControls(
                                    presets = listOf(8, 16, 32, 64, 100, 150, 200),
                                    minFrames = 6,
                                    maxFrames = 200,
                                    currentFrames = settings.valastroStackCount.coerceIn(6, 200),
                                    presetLabelMapper = { "${it}x" },
                                    testTagPrefix = "settings_astro_stack",
                                    onSelect = { count -> onUpdateSettings { it.copy(valastroStackCount = count) } }
                                )
                            }
                        }
                    }
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Live histogram",
                        checked = settings.showHistogram,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showHistogram = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Focus peaking",
                        checked = settings.focusPeakingOverlay,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(focusPeakingOverlay = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Zebra stripes",
                        checked = settings.zebraStripesOverlay,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(zebraStripesOverlay = v) } }
                    )
                }

                // SECTION 3: VIDEO
                CameraSettingsSection(title = "VIDEO") {
                    CameraSettingsInlineSegmentedRow(
                        title = "Resolution",
                        options = VideoResolution.entries,
                        selected = settings.videoResolution,
                        labelMapper = { if (it == VideoResolution.UHD_4K) "4K UHD" else "1080p" },
                        onSelect = { res -> onUpdateSettings { it.copy(videoResolution = res) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsInlineSegmentedRow(
                        title = "Frame rate",
                        options = VideoFps.entries,
                        selected = settings.videoFps,
                        labelMapper = {
                            when (it) {
                                VideoFps.AUTO -> "Auto"
                                VideoFps.FPS_24 -> "24"
                                VideoFps.FPS_30 -> "30"
                                VideoFps.FPS_60 -> "60"
                            }
                        },
                        onSelect = { fps -> onUpdateSettings { it.copy(videoFps = fps) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsInlineSegmentedRow(
                        title = "Stabilization",
                        options = VideoStabilizationMode.entries,
                        selected = settings.videoStabilization,
                        labelMapper = {
                            when (it) {
                                VideoStabilizationMode.STANDARD -> "Std"
                                VideoStabilizationMode.LOCKED -> "Lock"
                                VideoStabilizationMode.ACTIVE -> "Steady"
                                VideoStabilizationMode.CINEMATIC_PAN -> "Pan"
                            }
                        },
                        onSelect = { stab -> onUpdateSettings { it.copy(videoStabilization = stab) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Record audio",
                        checked = settings.recordVideoAudioEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(recordVideoAudioEnabled = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "10-bit HDR",
                        checked = settings.videoHdr10BitEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(videoHdr10BitEnabled = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Speech enhancement",
                        checked = settings.speechEnhancementEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(speechEnhancementEnabled = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "HEVC (H.265)",
                        checked = settings.highEfficiencyHevc,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(highEfficiencyHevc = v) } }
                    )
                    SettingsRowDivider()
                    CameraSettingsSwitchRow(
                        title = "Teleprompter",
                        checked = settings.teleprompterEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(teleprompterEnabled = v) } }
                    )
                    AnimatedVisibility(visible = settings.teleprompterEnabled) {
                        OutlinedTextField(
                            value = settings.teleprompterScript,
                            onValueChange = { script -> onUpdateSettings { it.copy(teleprompterScript = script) } },
                            placeholder = { Text("Enter script...", fontSize = 12.sp) },
                            minLines = 2,
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = cs.onSurface,
                                unfocusedTextColor = cs.onSurface,
                                focusedBorderColor = cs.primary,
                                unfocusedBorderColor = cs.outlineVariant.copy(alpha = 0.4f),
                                cursorColor = cs.primary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                // SECTION 4: PRESETS & HARDWARE
                CameraSettingsSection(title = "PRESETS & HARDWARE") {
                    CameraSettingsExpandableRow(
                        title = "Custom Pro styles",
                        valueText = if (customProStyles.isEmpty()) "None" else "${customProStyles.size} saved",
                        expanded = customStylesExpanded,
                        onToggle = { customStylesExpanded = !customStylesExpanded }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Save current Pro settings row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = customStyleNameInput,
                                    onValueChange = { customStyleNameInput = it },
                                    placeholder = {
                                        Text(
                                            text = "New preset name",
                                            color = cs.onSurfaceVariant,
                                            fontSize = 12.sp
                                        )
                                    },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = cs.onSurface,
                                        unfocusedTextColor = cs.onSurface,
                                        focusedBorderColor = cs.primary,
                                        unfocusedBorderColor = cs.outlineVariant.copy(alpha = 0.4f),
                                        cursorColor = cs.primary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_pro_style_name_input")
                                )
                                Button(
                                    onClick = {
                                        onSaveProStyle(customStyleNameInput)
                                        customStyleNameInput = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = Modifier.testTag("settings_save_pro_style_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BookmarkAdd,
                                        contentDescription = "Save preset",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Saved styles list
                            if (customProStyles.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    customProStyles.forEach { style ->
                                        val isActive = proManual.activeCustomStyleId == style.id
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isActive) cs.primaryContainer.copy(alpha = 0.45f)
                                                    else cs.surfaceContainer
                                                )
                                                .clickable { onApplyCustomProStyle(style) }
                                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = style.name,
                                                    color = if (isActive) cs.primary else cs.onSurface,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = style.summaryBadge(),
                                                    color = cs.onSurfaceVariant,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteCustomProStyle(style.id) },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete ${style.name}",
                                                    tint = cs.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Export / Import .json buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = cs.surfaceContainerHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            exportProStylesLauncher.launch("pixel_camera_pro_styles.json")
                                        }
                                        .testTag("export_pro_styles_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FileUpload,
                                            contentDescription = null,
                                            tint = cs.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Export JSON",
                                            color = cs.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Surface(
                                    color = cs.surfaceContainerHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            importProStylesLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                                        }
                                        .testTag("import_pro_styles_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FileDownload,
                                            contentDescription = null,
                                            tint = cs.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Import JSON",
                                            color = cs.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsRowDivider()

                    CameraSettingsExpandableRow(
                        title = "Camera hardware",
                        valueText = "${availableLenses.size} lenses",
                        expanded = hardwareLensesExpanded,
                        onToggle = { hardwareLensesExpanded = !hardwareLensesExpanded }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (availableLenses.isEmpty()) {
                                Text(
                                    text = "No Camera2 lenses reported",
                                    color = cs.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            } else {
                                availableLenses.forEach { lens ->
                                    val mp = (lens.maxJpegSize.width.toLong() * lens.maxJpegSize.height.toLong()) / 1_000_000.0
                                    val caps = buildList {
                                        if (lens.supportsManualSensor) add("Manual")
                                        if (lens.supportsRaw) add("RAW")
                                        add(String.format(Locale.US, "%.1fmm", lens.focalLengthMm))
                                        add(String.format(Locale.US, "%.1fMP", mp))
                                    }.joinToString(" • ")

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cs.surfaceContainer)
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lens.label,
                                                color = cs.onSurface,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = caps,
                                                color = cs.onSurfaceVariant,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Text(
                                            text = "ID ${lens.cameraId}",
                                            color = cs.primary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CameraSettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = cs.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
            modifier = Modifier.padding(start = 12.dp, bottom = 7.dp)
        )
        Surface(
            color = cs.surfaceContainerLow,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun CameraSettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = cs.onSurface,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = cs.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,
                checkedTrackColor = cs.primary,
                uncheckedThumbColor = cs.outline,
                uncheckedTrackColor = cs.surfaceContainerHighest,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun <T> CameraSettingsInlineSegmentedRow(
    title: String,
    options: List<T>,
    selected: T,
    labelMapper: (T) -> String,
    onSelect: (T) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            color = cs.onSurface,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium
        )
        Surface(
            color = cs.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                options.forEach { option ->
                    val isSelected = option == selected
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isSelected) cs.primary else Color.Transparent)
                            .clickable { onSelect(option) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = labelMapper(option),
                            color = if (isSelected) cs.onPrimary else cs.onSurface.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraSettingsExpandableRow(
    title: String,
    valueText: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    expandedContent: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = cs.onSurface,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = valueText,
                    color = cs.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            ) {
                expandedContent()
            }
        }
    }
}

@Composable
private fun SettingsStackCountControls(
    presets: List<Int>,
    minFrames: Int,
    maxFrames: Int,
    currentFrames: Int,
    presetLabelMapper: (Int) -> String,
    testTagPrefix: String,
    onSelect: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(presets) { preset ->
                val selected = currentFrames == preset
                Surface(
                    color = if (selected) cs.primary else cs.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clickable { onSelect(preset) }
                        .testTag("${testTagPrefix}_preset_$preset")
                ) {
                    Text(
                        text = presetLabelMapper(preset),
                        color = if (selected) cs.onPrimary else cs.onSurface,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        }
        Slider(
            value = currentFrames.toFloat().coerceIn(minFrames.toFloat(), maxFrames.toFloat()),
            onValueChange = { raw -> onSelect(raw.roundToInt().coerceIn(minFrames, maxFrames)) },
            valueRange = minFrames.toFloat()..maxFrames.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = cs.primary,
                activeTrackColor = cs.primary,
                inactiveTrackColor = cs.surfaceContainerHighest
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_slider")
        )
    }
}

/**
 * In-App Gallery & EXIF/RAW/Video Lightbox Viewer with native MP4 playback AND one-tap
 * "Open in Google Photos / Default Gallery" button.
 */
@Composable
fun InAppGalleryViewerDialog(
    mediaList: List<CapturedMediaItem>,
    onOpenInExternalGallery: (CapturedMediaItem) -> Unit,
    onDelete: (CapturedMediaItem) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    var selectedIdx by remember(mediaList.size) { mutableIntStateOf(0) }
    val currentItem = mediaList.getOrNull(selectedIdx.coerceIn(0, (mediaList.size - 1).coerceAtLeast(0)))

    Surface(
        color = PixelBlack,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("in_app_gallery_viewer")
    ) {
        if (currentItem == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No photos or videos captured yet", color = Color.White, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onClose) {
                        Text("Return to Camera")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to camera",
                                tint = Color.White
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = currentItem.modeLabel,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (currentItem.isRawDng) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "RAW DNG",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                if (currentItem.isVideo) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(PixelRecordBrightRed)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "MP4 VIDEO",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = currentItem.exifSummary,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { onOpenInExternalGallery(currentItem) },
                            modifier = Modifier.testTag("open_google_photos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = "Open in Google Photos / Gallery",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                runCatching {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = if (currentItem.isVideo) "video/mp4" else "image/jpeg"
                                        putExtra(Intent.EXTRA_TEXT, "${currentItem.modeLabel} • ${currentItem.exifSummary}")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share capture"))
                                }
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                        }
                        IconButton(onClick = { onDelete(currentItem) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                // Prominent "Open in Google Photos / Gallery" Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = { onOpenInExternalGallery(currentItem) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Open in Google Photos / Default Gallery",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Main Photo or Native MP4 Video Player Preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    val mediaFile = File(currentItem.filePath)
                    if (currentItem.isVideo && mediaFile.exists() && mediaFile.extension.lowercase() == "mp4") {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoPath(mediaFile.absolutePath)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        start()
                                    }
                                }
                            },
                            update = { vv ->
                                if (vv.tag != mediaFile.absolutePath) {
                                    vv.tag = mediaFile.absolutePath
                                    vv.setVideoPath(mediaFile.absolutePath)
                                    vv.start()
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = File(currentItem.thumbnailPath),
                            contentDescription = currentItem.modeLabel,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (currentItem.isVideo) {
                            Icon(
                                imageVector = Icons.Default.PlayCircleFilled,
                                contentDescription = "Play Video",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .size(68.dp)
                                    .clickable { onOpenInExternalGallery(currentItem) }
                            )
                        }
                    }
                }

                // Filmstrip Thumbnail Scrubber
                if (mediaList.size > 1) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        items(mediaList.size) { index ->
                            val item = mediaList[index]
                            val isSelected = index == selectedIdx
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedIdx = index }
                            ) {
                                AsyncImage(
                                    model = File(item.thumbnailPath),
                                    contentDescription = item.modeLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (item.isVideo) {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircleFilled,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .align(Alignment.Center)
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
