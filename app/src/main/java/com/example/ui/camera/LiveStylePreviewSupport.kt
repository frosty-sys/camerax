package com.example.ui.camera

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.os.Build
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.camera.CameraFilmStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/**
 * Applies the real-time Film/Digicam/Pro [ColorMatrix] directly to CameraX's [PreviewView]
 * so the live hardware camera viewfinder immediately previews every Style, B&W monochrome look,
 * Kelvin White Balance, EV, ISO, and Shutter change at 60 FPS across Android 6 (API 23) – Android 16 (API 36).
 *
 * - Android 12+ (API 31+): Uses GPU-accelerated `View.setRenderEffect(RenderEffect.createColorFilterEffect(...))`.
 * - Android 6–11 (API 23–30): Applies hardware-layered `Paint(colorFilter)` directly to `PreviewView`'s
 *   internal `TextureView` (in `COMPATIBLE` mode) and attaches a child listener so re-bound surfaces
 *   immediately receive the active filter.
 */
fun applyLivePreviewColorMatrix(
    previewView: PreviewView,
    colorMatrix: ColorMatrix,
    isNeutral: Boolean
) {
    val filter = if (isNeutral) null else ColorMatrixColorFilter(colorMatrix)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val effect = if (filter != null) {
            RenderEffect.createColorFilterEffect(filter)
        } else {
            null
        }
        previewView.setRenderEffect(effect)
        // Clear any legacy layer paint
        if (previewView.layerType != View.LAYER_TYPE_NONE) {
            previewView.setLayerType(View.LAYER_TYPE_NONE, null)
        }
        previewView.invalidate()
    } else {
        val layerPaint = if (filter != null) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = filter }
        } else {
            null
        }
        applyLegacyColorPaintToPreviewTree(previewView, layerPaint)
        previewView.setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
            override fun onChildViewAdded(parent: View?, child: View?) {
                if (child != null) {
                    applyLegacyColorPaintToView(child, layerPaint)
                }
            }

            override fun onChildViewRemoved(parent: View?, child: View?) = Unit
        })
    }
}

private fun applyLegacyColorPaintToPreviewTree(root: ViewGroup, paint: Paint?) {
    var appliedToTexture = false
    for (i in 0 until root.childCount) {
        val child = root.getChildAt(i)
        if (child is TextureView) {
            applyLegacyColorPaintToView(child, paint)
            appliedToTexture = true
        } else if (child is ViewGroup) {
            applyLegacyColorPaintToPreviewTree(child, paint)
        }
    }
    if (!appliedToTexture) {
        applyLegacyColorPaintToView(root, paint)
    } else if (root.layerType != View.LAYER_TYPE_NONE) {
        root.setLayerType(View.LAYER_TYPE_NONE, null)
    }
}

private fun applyLegacyColorPaintToView(view: View, paint: Paint?) {
    if (paint != null) {
        if (view.layerType != View.LAYER_TYPE_HARDWARE) {
            view.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
        } else {
            view.setLayerPaint(paint)
        }
    } else {
        view.setLayerPaint(null)
        if (view !is TextureView && view.layerType != View.LAYER_TYPE_NONE) {
            view.setLayerType(View.LAYER_TYPE_NONE, null)
        }
    }
    view.invalidate()
}

/**
 * Lightweight pass-through viewfinder overlay that renders the optical finishing effects
 * of the active [CameraFilmStyle] in real time over the live camera stream:
 * - Authentic lens vignette
 * - Analog emulsion film grain texture
 * - CineStill 800T warm tungsten highlight halation bloom
 * - Sony Cybershot 2004 CCD orange `'04 MM dd` date stamp
 */
@Composable
fun LiveFilmStyleFinishOverlay(
    style: CameraFilmStyle,
    isCompactLayout: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (style == CameraFilmStyle.STANDARD) return

    val grainPoints = remember(style.id) {
        if (style.grainStrength <= 0.01f) {
            emptyList()
        } else {
            val rng = Random(style.id.hashCode())
            val count = (220 * style.grainStrength / 0.25f).toInt().coerceIn(80, 260)
            List(count) {
                Triple(rng.nextFloat(), rng.nextFloat(), it % 2 == 0)
            }
        }
    }

    val ccdDateStamp = remember {
        "'04 " + SimpleDateFormat("MM dd", Locale.US).format(Date())
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            if (style.vignetteStrength > 0.01f) {
                val radius = maxOf(w, h) * 0.72f
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.62f to Color.Black.copy(alpha = (style.vignetteStrength * 0.22f).coerceIn(0f, 0.28f)),
                            1.0f to Color.Black.copy(alpha = (style.vignetteStrength * 0.68f).coerceIn(0f, 0.62f))
                        ),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = radius
                    )
                )
            }

            if (style == CameraFilmStyle.CINESTILL_800T) {
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x28FF442A),
                            0.5f to Color(0x10FF5E38),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.30f),
                        radius = maxOf(w, h) * 0.52f
                    )
                )
            }

            if (grainPoints.isNotEmpty()) {
                val lightAlpha = (style.grainStrength * 0.20f).coerceIn(0.03f, 0.14f)
                val darkAlpha = (style.grainStrength * 0.18f).coerceIn(0.03f, 0.12f)
                val lightColor = Color(0xFFF6EFE0).copy(alpha = lightAlpha)
                val darkColor = Color(0xFF100E0E).copy(alpha = darkAlpha)
                val dotRadius = 1.dp.toPx()
                grainPoints.forEach { (nx, ny, isLight) ->
                    drawCircle(
                        color = if (isLight) lightColor else darkColor,
                        radius = dotRadius,
                        center = Offset(nx * w, ny * h)
                    )
                }
            }
        }

        if (style == CameraFilmStyle.CYBERSHOT_CCD_2004) {
            Text(
                text = ccdDateStamp,
                style = TextStyle(
                    color = Color(0xFFFF981C),
                    fontSize = if (isCompactLayout) 11.sp else 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    shadow = Shadow(color = Color.Black, offset = Offset(1.5f, 1.5f), blurRadius = 3f)
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = if (isCompactLayout) 10.dp else 16.dp,
                        bottom = if (isCompactLayout) 10.dp else 56.dp
                    )
            )
        }
    }
}
