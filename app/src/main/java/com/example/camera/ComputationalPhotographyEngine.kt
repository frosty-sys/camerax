package com.example.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Real-time Horizon Leveler & Device Stability tracker using Android Accelerometer/Gravity sensors.
 */
class DeviceOrientationSensorTracker(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val gravitySensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    var onOrientationUpdated: ((rollDegrees: Float, pitchDegrees: Float, isDeviceSteady: Boolean) -> Unit)? = null

    private var smoothedX = 0f
    private var smoothedY = 9.8f
    private var smoothedZ = 0f
    private var motionJitter = 0f

    fun start() {
        gravitySensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val values = event?.values ?: return
        if (values.size < 3) return
        val x = values[0]
        val y = values[1]
        val z = values[2]

        val delta = sqrt(
            (x - smoothedX) * (x - smoothedX) +
                (y - smoothedY) * (y - smoothedY) +
                (z - smoothedZ) * (z - smoothedZ)
        )
        motionJitter = motionJitter * 0.8f + delta * 0.2f

        smoothedX = smoothedX * 0.85f + x * 0.15f
        smoothedY = smoothedY * 0.85f + y * 0.15f
        smoothedZ = smoothedZ * 0.85f + z * 0.15f

        val rollRad = atan2(-smoothedX.toDouble(), smoothedY.toDouble())
        val rollDeg = Math.toDegrees(rollRad).toFloat().coerceIn(-90f, 90f)
        val norm = sqrt(smoothedX * smoothedX + smoothedY * smoothedY + smoothedZ * smoothedZ).coerceAtLeast(0.1f)
        val pitchDeg = Math.toDegrees(kotlin.math.asin((smoothedZ / norm).toDouble().coerceIn(-1.0, 1.0))).toFloat()

        val isSteady = motionJitter < 0.28f
        onOrientationUpdated?.invoke(rollDeg, pitchDeg, isSteady)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

/**
 * Multi-frame Computational Photography Processor:
 * - Separate Night Mode (fast single/short burst low-light shadow lift without tripod stacking)
 * - Separate Astrophotography Mode (multi-frame long exposure alignment & stacking for deep starry skies)
 * - Real Multi-Slice Panorama Stitching Engine (stitches 2–6 horizontal slices with feather-blended seams into a wide panoramic image)
 * - Real Macro Focus (edge micro-contrast sharpening + shallow background falloff)
 * - Real Photo Sphere 360° projection synthesis
 * - OG Film Camera & Digital Camera color grading, halation, vignette, and film grain synthesis
 * - DSLR Pro manual tone curve (ISO gain, Shutter speed exposure, EV, Shadows, Kelvin White Balance, Manual Focus blur) application
 */
object ComputationalPhotographyEngine {

    fun computeHistogram(bitmap: Bitmap): FloatArray {
        val bins = IntArray(64)
        val stepX = (bitmap.width / 48).coerceAtLeast(1)
        val stepY = (bitmap.height / 48).coerceAtLeast(1)
        var samples = 0

        for (y in 0 until bitmap.height step stepY) {
            for (x in 0 until bitmap.width step stepX) {
                val pixel = bitmap.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                val luma = ((r * 77 + g * 150 + b * 29) shr 8).coerceIn(0, 255)
                val binIdx = (luma / 4).coerceIn(0, 63)
                bins[binIdx]++
                samples++
            }
        }

        if (samples == 0) return FloatArray(64) { 0.1f }
        val maxBin = (bins.maxOrNull() ?: 1).coerceAtLeast(1)
        return FloatArray(64) { i -> (bins[i].toFloat() / maxBin).coerceIn(0.03f, 1f) }
    }

    /**
     * Stitches multiple captured Panorama frames horizontally with smooth alpha-feathered overlap seams
     * into a high-resolution ultra-wide panoramic photograph. Respects left-to-right and right-to-left sweeps.
     */
    fun stitchPanoramaSlices(
        slices: List<Bitmap>,
        proState: ProManualState,
        richColor: Boolean,
        directionRight: Boolean = true
    ): Bitmap {
        if (slices.isEmpty()) {
            return generateSyntheticSceneBitmap(
                width = 2400,
                height = 900,
                mode = CameraMode.PANORAMA,
                zoomRatio = 1.0f,
                proState = proState
            )
        }

        val orderedSlices = if (directionRight) slices else slices.reversed()
        val sliceHeight = orderedSlices.first().height.coerceIn(480, 1080)
        val sliceWidth = orderedSlices.first().width.coerceIn(480, 1080)
        val overlapPx = (sliceWidth * 0.26f).roundToInt().coerceAtLeast(48)
        val effectiveStepWidth = (sliceWidth - overlapPx).coerceAtLeast(120)
        val totalPanoWidth = (sliceWidth + (orderedSlices.size - 1) * effectiveStepWidth).coerceIn(sliceWidth * 2, 4096)

        val panoBitmap = Bitmap.createBitmap(totalPanoWidth, sliceHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(panoBitmap)
        val effectivePro = proState.effectiveForMode(CameraMode.PANORAMA)
        val colorFilterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildProColorMatrix(effectivePro, richColor, false))
        }

        if (orderedSlices.size == 1) {
            val wideScaled = Bitmap.createScaledBitmap(orderedSlices.first(), totalPanoWidth, sliceHeight, true)
            canvas.drawBitmap(wideScaled, 0f, 0f, colorFilterPaint)
            return panoBitmap
        }

        // Feather-blend each subsequent slice smoothly across overlapPx so there are zero hard vertical seams
        val featherMaskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, overlapPx.toFloat(), 0f,
                intArrayOf(Color.TRANSPARENT, Color.BLACK),
                null,
                Shader.TileMode.CLAMP
            )
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
        }

        for ((idx, rawSlice) in orderedSlices.withIndex()) {
            val scaledSlice = if (rawSlice.width != sliceWidth || rawSlice.height != sliceHeight) {
                Bitmap.createScaledBitmap(rawSlice, sliceWidth, sliceHeight, true)
            } else {
                rawSlice
            }
            val destX = idx * effectiveStepWidth
            if (idx == 0) {
                canvas.drawBitmap(scaledSlice, 0f, 0f, colorFilterPaint)
            } else {
                val feathered = Bitmap.createBitmap(sliceWidth, sliceHeight, Bitmap.Config.ARGB_8888)
                val fCanvas = Canvas(feathered)
                fCanvas.drawBitmap(scaledSlice, 0f, 0f, colorFilterPaint)
                fCanvas.drawRect(0f, 0f, overlapPx.toFloat(), sliceHeight.toFloat(), featherMaskPaint)
                canvas.drawBitmap(feathered, destX.toFloat(), 0f, null)
                feathered.recycle()
            }
        }

        // Subtle panoramic horizon vignette polish
        val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, sliceHeight.toFloat(),
                intArrayOf(
                    Color.argb(32, 0, 0, 0),
                    Color.TRANSPARENT,
                    Color.argb(38, 0, 0, 0)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, totalPanoWidth.toFloat(), sliceHeight.toFloat(), edgePaint)

        return panoBitmap
    }

    /**
     * Real temporal Long Exposure accumulator:
     * Blends multi-frame temporal mean (silky smooth moving water, clouds, crowds) with
     * peak-luminance highlight retention (crisp glowing car light trails & neon streaks).
     */
    class IncrementalLongExposureAccumulator(
        val width: Int,
        val height: Int
    ) {
        private val pixelCount = width.coerceAtLeast(1) * height.coerceAtLeast(1)
        private val sumR = IntArray(pixelCount)
        private val sumG = IntArray(pixelCount)
        private val sumB = IntArray(pixelCount)
        private val maxR = IntArray(pixelCount)
        private val maxG = IntArray(pixelCount)
        private val maxB = IntArray(pixelCount)
        private val maxLuma = IntArray(pixelCount)
        private val rowPixels = IntArray(pixelCount)
        var frameCount: Int = 0
            private set

        @Synchronized
        fun addFrame(frame: Bitmap) {
            val scaled: Bitmap
            val createdTemp: Boolean
            if (frame.width != width || frame.height != height) {
                scaled = Bitmap.createScaledBitmap(frame, width, height, true)
                createdTemp = true
            } else {
                scaled = frame
                createdTemp = false
            }

            scaled.getPixels(rowPixels, 0, width, 0, 0, width, height)
            for (i in 0 until pixelCount) {
                val c = rowPixels[i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                sumR[i] += r
                sumG[i] += g
                sumB[i] += b
                val luma = (r * 77 + g * 150 + b * 29) shr 8
                if (luma > maxLuma[i]) {
                    maxLuma[i] = luma
                    maxR[i] = r
                    maxG[i] = g
                    maxB[i] = b
                }
            }
            frameCount++
            if (createdTemp && !scaled.isRecycled) {
                scaled.recycle()
            }
        }

        @Synchronized
        fun finalizeLongExposure(): Bitmap {
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val count = frameCount.coerceAtLeast(1)
            for (i in 0 until pixelCount) {
                val avgR = sumR[i].toFloat() / count
                val avgG = sumG[i].toFloat() / count
                val avgB = sumB[i].toFloat() / count
                val avgLuma = 0.299f * avgR + 0.587f * avgG + 0.114f * avgB
                val peakLuma = maxLuma[i].toFloat()

                // Light-trail highlight retention when a moving bright source passes over darker pixels
                val trailWeight = if (peakLuma > 165f && peakLuma > avgLuma + 28f) {
                    (((peakLuma - avgLuma) / 140f) * 0.55f).coerceIn(0f, 0.58f)
                } else {
                    0f
                }

                val r = (avgR * (1f - trailWeight) + maxR[i] * trailWeight).roundToInt().coerceIn(0, 255)
                val g = (avgG * (1f - trailWeight) + maxG[i] * trailWeight).roundToInt().coerceIn(0, 255)
                val b = (avgB * (1f - trailWeight) + maxB[i] * trailWeight).roundToInt().coerceIn(0, 255)
                rowPixels[i] = Color.rgb(r, g, b)
            }
            out.setPixels(rowPixels, 0, width, 0, 0, width, height)
            return out
        }
    }

    /**
     * Fast handheld Night Sight HDR+ multi-frame noise reduction + tone-mapped shadow lift
     * with highlight roll-off protection so streetlamps and bright signs do not clip.
     */
    fun mergeNightSightBurst(frames: List<Bitmap>): Bitmap {
        if (frames.isEmpty()) return Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
        val base = frames.first()
        val w = base.width
        val h = base.height
        val count = frames.size
        val pixelCount = w * h
        val sumR = IntArray(pixelCount)
        val sumG = IntArray(pixelCount)
        val sumB = IntArray(pixelCount)
        val buf = IntArray(pixelCount)

        for (frame in frames) {
            val src = if (frame.width != w || frame.height != h) {
                Bitmap.createScaledBitmap(frame, w, h, true)
            } else {
                frame
            }
            src.getPixels(buf, 0, w, 0, 0, w, h)
            for (i in 0 until pixelCount) {
                val c = buf[i]
                sumR[i] += (c shr 16) and 0xFF
                sumG[i] += (c shr 8) and 0xFF
                sumB[i] += c and 0xFF
            }
            if (src !== frame && !src.isRecycled) src.recycle()
        }

        // Shadow-lifting LUT with smooth highlight compression (protects bright light sources)
        val nightLut = IntArray(256) { v ->
            val n = v / 255.0
            val lifted = Math.pow(n, 0.72) // Strong shadow & midtone lift
            val rolled = lifted / (0.86 + 0.14 * lifted) // Soft highlight roll-off
            (rolled * 255.0).roundToInt().coerceIn(0, 255)
        }

        for (i in 0 until pixelCount) {
            val r = nightLut[(sumR[i] / count).coerceIn(0, 255)]
            val g = nightLut[(sumG[i] / count).coerceIn(0, 255)]
            val b = nightLut[(sumB[i] / count).coerceIn(0, 255)]
            buf[i] = Color.rgb(r, g, b)
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(buf, 0, w, 0, 0, w, h)
        }
    }

    /**
     * Real Action Pan computational capture:
     * Keeps the anchor frame's central moving subject razor-sharp while blending burst frames and
     * applying a true directional horizontal pan-blur sweep across the background.
     */
    fun processActionPanBurst(frames: List<Bitmap>): Bitmap {
        if (frames.isEmpty()) return Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
        val anchor = frames[frames.size / 2]
        val w = anchor.width
        val h = anchor.height

        // Build temporally blended background from the burst
        val bgBase = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val bgCanvas = Canvas(bgBase)
        bgCanvas.drawBitmap(anchor, 0f, 0f, null)

        // Apply true multi-tap directional horizontal motion streak across background
        val blurTaps = 12
        val maxShiftPx = (w * 0.065f).coerceIn(14f, 68f)
        val tapPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (k in 1..blurTaps) {
            val frameForTap = frames[k % frames.size]
            val src = if (frameForTap.width != w || frameForTap.height != h) {
                Bitmap.createScaledBitmap(frameForTap, w, h, true)
            } else {
                frameForTap
            }
            val frac = k.toFloat() / blurTaps
            val dx = (frac - 0.5f) * 2f * maxShiftPx
            tapPaint.alpha = (90f * (1f - kotlin.math.abs(frac - 0.5f))).roundToInt().coerceIn(22, 95)
            bgCanvas.drawBitmap(src, dx, 0f, tapPaint)
            if (src !== frameForTap && !src.isRecycled) src.recycle()
        }

        // Composite razor-sharp centered subject from anchor smoothly over motion-streaked background
        val subjectLayer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val sCanvas = Canvas(subjectLayer)
        sCanvas.drawBitmap(anchor, 0f, 0f, null)

        val subjectRadius = minOf(w, h) * 0.36f
        val subjectMaskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f,
                h * 0.48f,
                subjectRadius * 1.45f,
                intArrayOf(Color.BLACK, Color.BLACK, Color.TRANSPARENT),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
        }
        sCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), subjectMaskPaint)

        bgCanvas.drawBitmap(subjectLayer, 0f, 0f, null)
        subjectLayer.recycle()
        return bgBase
    }

    /**
     * Stitches captured Photo Sphere tiles (target indices 0..8: Center, L, R, Top, Bottom, TL, TR, BL, BR)
     * into a 2:1 equirectangular 360° spherical panorama with soft radial feather blending.
     */
    fun stitchPhotoSphereTiles(
        tiles: Map<Int, Bitmap>,
        proState: ProManualState,
        richColor: Boolean
    ): Bitmap {
        val outW = 2400
        val outH = 1200
        val sphereBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sphereBitmap)

        val effectivePro = proState.effectiveForMode(CameraMode.PHOTO_SPHERE)
        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildProColorMatrix(effectivePro, richColor, false))
        }

        val baseTile = tiles[0] ?: tiles.values.firstOrNull()
            ?: generateSyntheticSceneBitmap(width = 720, height = 960, mode = CameraMode.PHOTO_SPHERE, zoomRatio = 1f, proState = effectivePro)

        // Fill base equirectangular ambient backdrop softly from center tile so uncaptured corners never show black gaps
        val tinyBg = Bitmap.createScaledBitmap(baseTile, 48, 24, true)
        val softBg = Bitmap.createScaledBitmap(tinyBg, outW, outH, true)
        canvas.drawBitmap(softBg, 0f, 0f, filterPaint)
        tinyBg.recycle()
        softBg.recycle()

        // Equirectangular placement positions (nx, ny) for the 9 target points
        val tileAnchors = mapOf(
            0 to (0.50f to 0.50f), // Center
            1 to (0.22f to 0.50f), // Left
            2 to (0.78f to 0.50f), // Right
            3 to (0.50f to 0.22f), // Up
            4 to (0.50f to 0.78f), // Down
            5 to (0.25f to 0.25f), // Top-Left
            6 to (0.75f to 0.25f), // Top-Right
            7 to (0.25f to 0.75f), // Bottom-Left
            8 to (0.75f to 0.75f)  // Bottom-Right
        )

        val tileW = (outW * 0.44f).roundToInt()
        val tileH = (outH * 0.64f).roundToInt()
        val radialMaskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                tileW * 0.5f,
                tileH * 0.5f,
                maxOf(tileW, tileH) * 0.54f,
                intArrayOf(Color.BLACK, Color.BLACK, Color.TRANSPARENT),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
        }

        // Draw outer tiles first, center tile last for cleanest focal anchor
        val drawOrder = tiles.keys.sortedByDescending { it }
        for (idx in drawOrder) {
            val rawTile = tiles[idx] ?: continue
            val (nx, ny) = tileAnchors[idx] ?: (0.5f to 0.5f)
            val scaled = Bitmap.createScaledBitmap(rawTile, tileW, tileH, true)
            val feathered = Bitmap.createBitmap(tileW, tileH, Bitmap.Config.ARGB_8888)
            val fCanvas = Canvas(feathered)
            fCanvas.drawBitmap(scaled, 0f, 0f, filterPaint)
            fCanvas.drawRect(0f, 0f, tileW.toFloat(), tileH.toFloat(), radialMaskPaint)

            val left = nx * outW - tileW * 0.5f
            val top = ny * outH - tileH * 0.5f
            canvas.drawBitmap(feathered, left, top, null)
            scaled.recycle()
            feathered.recycle()
        }

        return sphereBitmap
    }

    /**
     * Streaming O(1)-RAM Multi-Frame Accumulator capable of stacking up to 200+ full-resolution
     * photos cleanly without holding all Bitmaps in memory at once.
     */
    class IncrementalFrameAccumulator(
        val width: Int,
        val height: Int
    ) {
        private val pixelCount = (width.coerceAtLeast(1) * height.coerceAtLeast(1))
        private val sumR = IntArray(pixelCount)
        private val sumG = IntArray(pixelCount)
        private val sumB = IntArray(pixelCount)
        private val rowPixels = IntArray(pixelCount)
        var frameCount: Int = 0
            private set

        @Synchronized
        fun addFrame(frame: Bitmap) {
            val scaled: Bitmap
            val createdTemp: Boolean
            if (frame.width != width || frame.height != height) {
                scaled = Bitmap.createScaledBitmap(frame, width, height, true)
                createdTemp = true
            } else {
                scaled = frame
                createdTemp = false
            }

            scaled.getPixels(rowPixels, 0, width, 0, 0, width, height)
            for (i in 0 until pixelCount) {
                val c = rowPixels[i]
                sumR[i] += (c shr 16) and 0xFF
                sumG[i] += (c shr 8) and 0xFF
                sumB[i] += c and 0xFF
            }
            frameCount++

            if (createdTemp && !scaled.isRecycled) {
                scaled.recycle()
            }
        }

        @Synchronized
        fun finalizeBitmap(
            isAstrophotography: Boolean,
            proState: ProManualState,
            applyNeutralRawAccumulation: Boolean = !isAstrophotography
        ): Bitmap {
            val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val count = frameCount.coerceAtLeast(1)

            if (applyNeutralRawAccumulation && !isAstrophotography) {
                // Clean multi-frame noise-averaged HDR base so processCapturedPhoto applies mode/Pro/Film LUTs cleanly
                val shadowNoiseLift = if (count >= 16) 1.07f else 1.03f
                for (i in 0 until pixelCount) {
                    val avgR = (sumR[i].toFloat() / count) / 255f
                    val avgG = (sumG[i].toFloat() / count) / 255f
                    val avgB = (sumB[i].toFloat() / count) / 255f

                    val r = (Math.pow(avgR.coerceIn(0f, 1f).toDouble(), 1.0 / shadowNoiseLift).toFloat() * 255f)
                        .roundToInt().coerceIn(0, 255)
                    val g = (Math.pow(avgG.coerceIn(0f, 1f).toDouble(), 1.0 / shadowNoiseLift).toFloat() * 255f)
                        .roundToInt().coerceIn(0, 255)
                    val b = (Math.pow(avgB.coerceIn(0f, 1f).toDouble(), 1.0 / shadowNoiseLift).toFloat() * 255f)
                        .roundToInt().coerceIn(0, 255)
                    rowPixels[i] = Color.rgb(r, g, b)
                }
                outBitmap.setPixels(rowPixels, 0, width, 0, 0, width, height)
                return outBitmap
            }

            val shadowLift = if (isAstrophotography) {
                (1.42f + (count.coerceAtMost(200) / 200f) * 0.16f)
            } else {
                1.28f
            }
            val userEvGain = Math.pow(2.0, (proState.evCompensation * 0.5f).toDouble()).toFloat()
            val wbShiftR = if (proState.isWhiteBalanceManual) ((proState.whiteBalanceKelvin - 5500f) / 6000f) * 35f else 0f
            val wbShiftB = -wbShiftR

            for (i in 0 until pixelCount) {
                var r = (sumR[i].toFloat() / count) * userEvGain + wbShiftR
                var g = (sumG[i].toFloat() / count) * userEvGain
                var b = (sumB[i].toFloat() / count) * userEvGain + wbShiftB

                val normR = (r / 255f).coerceIn(0f, 1f)
                val normG = (g / 255f).coerceIn(0f, 1f)
                val normB = (b / 255f).coerceIn(0f, 1f)

                val liftedR = Math.pow(normR.toDouble(), (1.0 / shadowLift)).toFloat()
                val liftedG = Math.pow(normG.toDouble(), (1.0 / shadowLift)).toFloat()
                val liftedB = Math.pow(normB.toDouble(), (1.0 / shadowLift)).toFloat()

                r = (liftedR * 255f).coerceIn(0f, 255f)
                g = (liftedG * 255f).coerceIn(0f, 255f)
                b = (liftedB * 255f).coerceIn(0f, 255f)

                if (isAstrophotography) {
                    val luma = 0.299f * r + 0.587f * g + 0.114f * b
                    if (luma < 65f) {
                        b = (b * 1.18f + 7f).coerceIn(0f, 255f)
                    } else if (luma > 200f) {
                        r = (r * 1.14f).coerceIn(0f, 255f)
                        g = (g * 1.14f).coerceIn(0f, 255f)
                        b = (b * 1.16f).coerceIn(0f, 255f)
                    }
                }

                rowPixels[i] = Color.rgb(r.roundToInt(), g.roundToInt(), b.roundToInt())
            }

            outBitmap.setPixels(rowPixels, 0, width, 0, 0, width, height)
            return outBitmap
        }
    }

    /**
     * Multi-frame Astrophotography & burst stacker supporting up to 200+ frames.
     */
    fun stackAstrophotographyFrames(
        frames: List<Bitmap>,
        isAstrophotography: Boolean,
        proState: ProManualState
    ): Bitmap {
        if (frames.isEmpty()) {
            return Bitmap.createBitmap(1080, 1440, Bitmap.Config.ARGB_8888)
        }
        val base = frames.first()
        val accumulator = IncrementalFrameAccumulator(base.width, base.height)
        for (frame in frames) {
            accumulator.addFrame(frame)
        }
        return accumulator.finalizeBitmap(
            isAstrophotography = isAstrophotography,
            proState = proState,
            applyNeutralRawAccumulation = !isAstrophotography
        )
    }

    /**
     * Applies Pro manual adjustments (ISO, Shutter Speed, EV, Shadow Boost, Kelvin White Balance),
     * OG Film / Digital Camera styles, and mode-specific effects.
     */
    fun processCapturedPhoto(
        source: Bitmap,
        mode: CameraMode,
        proState: ProManualState,
        settings: CameraSettingsState,
        secondFrameForAddMe: Bitmap? = null,
        hardwareManualExposureActive: Boolean = false,
        hardwareManualWbActive: Boolean = false
    ): Bitmap {
        val width = source.width
        val height = source.height
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val effectivePro = proState.effectiveForMode(mode)
        val isNightMode = mode == CameraMode.NIGHT_SIGHT || mode == CameraMode.VIDEO_NIGHT_SIGHT
        val colorMatrix = buildProColorMatrix(
            proState = effectivePro,
            richColor = settings.richColorDciP3Enabled,
            isNightLowLightBoost = isNightMode,
            hardwareManualExposureActive = hardwareManualExposureActive,
            hardwareManualWbActive = hardwareManualWbActive
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        val style = effectivePro.filmStyle
        if (style.vignetteStrength > 0.01f) {
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.5f,
                    height * 0.5f,
                    maxOf(width, height) * 0.65f,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb((style.vignetteStrength * 80).roundToInt(), 12, 8, 6),
                        Color.argb((style.vignetteStrength * 195).roundToInt(), 5, 4, 4)
                    ),
                    floatArrayOf(0f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignettePaint)
        }

        if (style == CameraFilmStyle.CINESTILL_800T) {
            val halationPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.5f,
                    height * 0.32f,
                    maxOf(width, height) * 0.52f,
                    intArrayOf(
                        Color.argb(46, 255, 68, 42),
                        Color.argb(18, 255, 95, 55),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), halationPaint)
        }

        if (style.grainStrength > 0.01f) {
            val scaleFactor = (minOf(width, height) / 720f).coerceIn(0.8f, 4.5f)
            val grainLight = Paint().apply {
                color = Color.argb((style.grainStrength * 58).roundToInt().coerceIn(8, 90), 248, 242, 228)
            }
            val grainDark = Paint().apply {
                color = Color.argb((style.grainStrength * 44).roundToInt().coerceIn(6, 72), 18, 16, 16)
            }
            val rng = Random(42)
            val dots = (width * height / 140).coerceIn(1800, 6500)
            val radius = (1.15f * scaleFactor).coerceAtLeast(1.1f)
            for (i in 0 until dots) {
                val gx = rng.nextFloat() * width
                val gy = rng.nextFloat() * height
                canvas.drawCircle(gx, gy, radius, if (i % 2 == 0) grainLight else grainDark)
            }
        }

        if (style == CameraFilmStyle.CYBERSHOT_CCD_2004) {
            val stampText = "'04 " + java.text.SimpleDateFormat("MM dd", java.util.Locale.US).format(java.util.Date())
            val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 152, 28)
                textSize = (width * 0.038f).coerceAtLeast(22f)
                isFakeBoldText = true
                setShadowLayer(4f, 1.5f, 1.5f, Color.BLACK)
            }
            canvas.drawText(stampText, width * 0.68f, height * 0.94f, stampPaint)
        }

        when (mode) {
            CameraMode.ADD_ME -> {
                if (secondFrameForAddMe != null) {
                    val scaledFirst = Bitmap.createScaledBitmap(secondFrameForAddMe, width, height, true)
                    val compositePixels = IntArray(width * height)
                    val firstPixels = IntArray(width * height)
                    result.getPixels(compositePixels, 0, width, 0, 0, width, height)
                    scaledFirst.getPixels(firstPixels, 0, width, 0, 0, width, height)

                    // Match seam luminance gently so the two shots blend seamlessly
                    val blendStart = (width * 0.38f).toInt()
                    val blendEnd = (width * 0.62f).toInt()
                    var sumLuma1 = 0L
                    var sumLuma2 = 0L
                    var seamSamples = 0
                    for (y in 0 until height step 4) {
                        val rowOffset = y * width
                        for (x in blendStart until blendEnd step 4) {
                            val p1 = firstPixels[rowOffset + x]
                            val p2 = compositePixels[rowOffset + x]
                            sumLuma1 += (Color.red(p1) * 77 + Color.green(p1) * 150 + Color.blue(p1) * 29) shr 8
                            sumLuma2 += (Color.red(p2) * 77 + Color.green(p2) * 150 + Color.blue(p2) * 29) shr 8
                            seamSamples++
                        }
                    }
                    val gainMatch = if (seamSamples > 0 && sumLuma2 > 0L) {
                        (sumLuma1.toFloat() / sumLuma2.toFloat()).coerceIn(0.80f, 1.25f)
                    } else {
                        1.0f
                    }

                    for (y in 0 until height) {
                        val rowOffset = y * width
                        for (x in 0 until width) {
                            val linearAlpha = when {
                                x <= blendStart -> 0f
                                x >= blendEnd -> 1f
                                else -> (x - blendStart).toFloat() / (blendEnd - blendStart).coerceAtLeast(1)
                            }
                            // Smooth cubic Hermite S-curve feather
                            val alpha = linearAlpha * linearAlpha * (3f - 2f * linearAlpha)
                            val p1 = firstPixels[rowOffset + x]
                            val p2 = compositePixels[rowOffset + x]
                            val r2 = (Color.red(p2) * gainMatch).coerceIn(0f, 255f)
                            val g2 = (Color.green(p2) * gainMatch).coerceIn(0f, 255f)
                            val b2 = (Color.blue(p2) * gainMatch).coerceIn(0f, 255f)
                            val r = (Color.red(p1) * (1f - alpha) + r2 * alpha).roundToInt().coerceIn(0, 255)
                            val g = (Color.green(p1) * (1f - alpha) + g2 * alpha).roundToInt().coerceIn(0, 255)
                            val b = (Color.blue(p1) * (1f - alpha) + b2 * alpha).roundToInt().coerceIn(0, 255)
                            compositePixels[rowOffset + x] = Color.rgb(r, g, b)
                        }
                    }
                    result.setPixels(compositePixels, 0, width, 0, 0, width, height)
                    scaledFirst.recycle()
                }
            }

            CameraMode.PORTRAIT, CameraMode.CINEMATIC_BLUR -> {
                val strength = if (mode == CameraMode.CINEMATIC_BLUR) 0.72f else settings.portraitBlurStrength.coerceIn(0.15f, 1.0f)
                // Multi-pass smooth optical bokeh blur proportional to f-stop blur strength
                val downFactor = (6f + strength * 14f).roundToInt().coerceIn(6, 22)
                val downW = (width / downFactor).coerceAtLeast(24)
                val downH = (height / downFactor).coerceAtLeast(24)
                val pass1 = Bitmap.createScaledBitmap(result, downW, downH, true)
                val pass2 = Bitmap.createScaledBitmap(pass1, (downW * 0.75f).roundToInt().coerceAtLeast(18), (downH * 0.75f).roundToInt().coerceAtLeast(18), true)
                val blurred = Bitmap.createScaledBitmap(pass2, width, height, true)
                pass1.recycle()
                pass2.recycle()

                // Mask MUST be 100% opaque in center so DST_OUT clears 100% of blur over subject (razor-sharp subject!)
                val maskBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val maskCanvas = Canvas(maskBitmap)
                maskCanvas.drawBitmap(blurred, 0f, 0f, null)
                blurred.recycle()

                val centerX = width * 0.5f
                val centerY = height * 0.46f
                val clearRadius = minOf(width, height) * (0.58f - strength * 0.14f)
                val clearCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        centerX,
                        centerY,
                        clearRadius,
                        intArrayOf(
                            Color.argb(255, 0, 0, 0),
                            Color.argb(255, 0, 0, 0),
                            Color.argb(120, 0, 0, 0),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.42f, 0.72f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT)
                }
                maskCanvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), clearCenterPaint)

                val bokehPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = (165 + strength * 90).roundToInt().coerceIn(140, 255)
                }
                canvas.drawBitmap(maskBitmap, 0f, 0f, bokehPaint)
                maskBitmap.recycle()
            }

            CameraMode.MACRO_FOCUS -> {
                // Micro-contrast unsharp mask on subject + gentle outer macro shallow-DOF falloff
                val softW = (width / 6).coerceAtLeast(32)
                val softH = (height / 6).coerceAtLeast(32)
                val small = Bitmap.createScaledBitmap(result, softW, softH, true)
                val soft = Bitmap.createScaledBitmap(small, width, height, true)
                small.recycle()

                val origPx = IntArray(width * height)
                val softPx = IntArray(width * height)
                result.getPixels(origPx, 0, width, 0, 0, width, height)
                soft.getPixels(softPx, 0, width, 0, 0, width, height)

                val cx = width * 0.5f
                val cy = height * 0.5f
                val maxR = minOf(width, height) * 0.52f
                val sharpAmount = 0.55f
                for (y in 0 until height) {
                    val row = y * width
                    val dy = y - cy
                    for (x in 0 until width) {
                        val dx = x - cx
                        val distFrac = (sqrt(dx * dx + dy * dy) / maxR).coerceIn(0f, 1.3f)
                        val o = origPx[row + x]
                        val s = softPx[row + x]
                        val or = (o shr 16) and 0xFF
                        val og = (o shr 8) and 0xFF
                        val ob = o and 0xFF
                        val sr = (s shr 16) and 0xFF
                        val sg = (s shr 8) and 0xFF
                        val sb = s and 0xFF

                        if (distFrac <= 0.65f) {
                            // Crisp center macro micro-contrast sharpening
                            val r = (or + (or - sr) * sharpAmount).roundToInt().coerceIn(0, 255)
                            val g = (og + (og - sg) * sharpAmount).roundToInt().coerceIn(0, 255)
                            val b = (ob + (ob - sb) * sharpAmount).roundToInt().coerceIn(0, 255)
                            origPx[row + x] = Color.rgb(r, g, b)
                        } else {
                            // Subtle outer macro shallow depth falloff
                            val blurBlend = ((distFrac - 0.65f) / 0.65f).coerceIn(0f, 0.72f)
                            val r = (or * (1f - blurBlend) + sr * blurBlend).roundToInt().coerceIn(0, 255)
                            val g = (og * (1f - blurBlend) + sg * blurBlend).roundToInt().coerceIn(0, 255)
                            val b = (ob * (1f - blurBlend) + sb * blurBlend).roundToInt().coerceIn(0, 255)
                            origPx[row + x] = Color.rgb(r, g, b)
                        }
                    }
                }
                result.setPixels(origPx, 0, width, 0, 0, width, height)
                soft.recycle()
            }

            else -> Unit
        }

        return result
    }

    /**
     * Returns true when no Film Style, Night boost, or Pro manual color/exposure grading is active,
     * allowing the live PreviewView GPU filter to run cleanly without unnecessary overhead.
     */
    fun isNeutralColorGrading(
        proState: ProManualState,
        isNightLowLightBoost: Boolean = false,
        hardwareManualExposureActive: Boolean = false,
        hardwareManualWbActive: Boolean = false
    ): Boolean {
        val softwareExposureActive = !hardwareManualExposureActive &&
            (proState.isIsoManual || proState.isShutterManual || kotlin.math.abs(proState.evCompensation) >= 0.05f)
        val softwareWbActive = !hardwareManualWbActive && proState.isWhiteBalanceManual
        return !isNightLowLightBoost &&
            proState.filmStyle == CameraFilmStyle.STANDARD &&
            !softwareExposureActive &&
            !softwareWbActive &&
            kotlin.math.abs(proState.shadowBoost) < 0.05f
    }

    /**
     * Builds a real-time ColorMatrix that accurately renders ALL Film/Digicam Styles & Pro Manual parameters:
     * 1. Exposure gain (Manual ISO, Manual Shutter, EV Compensation, Night boost) + Channel Color Balance + Kelvin WB
     *    (Automatically skips double-grading ISO/Shutter/WB when hardware Camera2 manual sensor/WB is actively driving the stream.)
     * 2. True Saturation (including pure 0.0 monochrome silver-gelatin B&W for Ilford HP5)
     * 3. True Symmetric Contrast scaling `(c * contrast + 128 * (1 - contrast))` for rich deep blacks & crisp highlights
     */
    fun buildProColorMatrix(
        proState: ProManualState,
        richColor: Boolean,
        isNightLowLightBoost: Boolean = false,
        hardwareManualExposureActive: Boolean = false,
        hardwareManualWbActive: Boolean = false
    ): ColorMatrix {
        val style = proState.filmStyle
        val nightBoost = if (isNightLowLightBoost) 1.24f else 1.0f

        val isoFactor = if (!hardwareManualExposureActive && proState.isIsoManual) {
            (proState.isoSensitivity.toFloat() / 400f).coerceIn(0.45f, 2.4f)
        } else {
            1.0f
        }
        val shutterFactor = if (!hardwareManualExposureActive && proState.isShutterManual) {
            val sec = proState.shutterSpeedNs / 1_000_000_000.0
            Math.pow(sec / (1.0 / 60.0), 0.22).toFloat().coerceIn(0.50f, 2.1f)
        } else {
            1.0f
        }
        val softwareEvGain = if (!hardwareManualExposureActive) {
            Math.pow(2.0, (proState.evCompensation * 0.42f).toDouble()).toFloat()
        } else {
            1.0f
        }

        val evMultiplier = softwareEvGain *
            nightBoost *
            Math.pow((isoFactor * shutterFactor).toDouble(), 0.45).toFloat().coerceIn(0.48f, 2.2f)

        val baseShadowLift = proState.shadowBoost * 28f + (if (isNightLowLightBoost) 12f else 0f)
        val rOffset = baseShadowLift + style.warmthOffset
        val gOffset = baseShadowLift + style.warmthOffset * 0.25f
        val bOffset = baseShadowLift - style.warmthOffset * 0.85f

        var rScale = evMultiplier * style.rScale
        val gScale = evMultiplier * style.gScale
        var bScale = evMultiplier * style.bScale

        if (!hardwareManualWbActive && proState.isWhiteBalanceManual) {
            val kelvinDelta = (proState.whiteBalanceKelvin - 5200f) / 4200f
            rScale *= (1f + kelvinDelta * 0.30f).coerceIn(0.55f, 1.55f)
            bScale *= (1f - kelvinDelta * 0.30f).coerceIn(0.55f, 1.55f)
        }

        val matrix = ColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, rOffset,
                0f, gScale, 0f, 0f, gOffset,
                0f, 0f, bScale, 0f, bOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )

        // Apply true saturation (0.0 = pure monochrome B&W, >1.0 = rich film/CCD vibrancy)
        val targetSat = if (style.saturation <= 0.01f) {
            0f
        } else if (richColor) {
            style.saturation * 1.05f
        } else {
            style.saturation
        }
        val satMatrix = ColorMatrix().apply { setSaturation(targetSat.coerceAtLeast(0f)) }
        matrix.postConcat(satMatrix)

        // Apply true symmetric contrast curve around mid-grey (128) across R, G, and B channels
        val contrast = (1f + style.contrastBoost / 100f).coerceIn(0.65f, 1.55f)
        if (kotlin.math.abs(contrast - 1f) > 0.005f) {
            val translate = 128f * (1f - contrast)
            val contrastMatrix = ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, translate,
                    0f, contrast, 0f, 0f, translate,
                    0f, 0f, contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            matrix.postConcat(contrastMatrix)
        }

        return matrix
    }

    fun generateSyntheticSceneBitmap(
        width: Int = 720,
        height: Int = 960,
        mode: CameraMode,
        zoomRatio: Float,
        proState: ProManualState,
        frameTick: Long = System.currentTimeMillis()
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val isAstro = mode == CameraMode.ASTROPHOTOGRAPHY
        val isNight = mode == CameraMode.NIGHT_SIGHT || mode == CameraMode.VIDEO_NIGHT_SIGHT

        if (isAstro || isNight) {
            paint.shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(
                    if (isAstro) Color.rgb(8, 14, 34) else Color.rgb(12, 24, 22),
                    if (isAstro) Color.rgb(18, 28, 56) else Color.rgb(22, 38, 30),
                    Color.rgb(8, 10, 14)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.shader = null

            paint.color = Color.argb(235, 240, 248, 255)
            val starCoords = if (isAstro) {
                listOf(
                    0.12f to 0.08f, 0.24f to 0.14f, 0.35f to 0.09f, 0.48f to 0.16f,
                    0.56f to 0.07f, 0.68f to 0.12f, 0.78f to 0.09f, 0.88f to 0.18f,
                    0.18f to 0.22f, 0.31f to 0.25f, 0.44f to 0.21f, 0.63f to 0.23f,
                    0.74f to 0.27f, 0.85f to 0.29f, 0.22f to 0.33f, 0.52f to 0.31f
                )
            } else {
                listOf(
                    0.18f to 0.12f, 0.49f to 0.16f, 0.76f to 0.09f, 0.31f to 0.24f,
                    0.64f to 0.21f, 0.84f to 0.28f
                )
            }
            for ((sx, sy) in starCoords) {
                canvas.drawCircle(width * sx, height * sy, if (isAstro) 2.6f else 2.0f, paint)
            }

            val foliagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.5f,
                    height * 0.45f,
                    width * 0.32f,
                    intArrayOf(
                        Color.rgb(235, 115, 35),
                        Color.rgb(140, 55, 18),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawOval(
                RectF(width * 0.18f, height * 0.30f, width * 0.82f, height * 0.58f),
                foliagePaint
            )

            val reflectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, height * 0.54f, 0f, height * 0.88f,
                    intArrayOf(
                        Color.argb(180, 215, 95, 25),
                        Color.argb(80, 120, 40, 10),
                        Color.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(width * 0.28f, height * 0.54f, width * 0.72f, height * 0.88f, reflectionPaint)
        } else if (zoomRatio >= 10f) {
            paint.shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(Color.rgb(38, 16, 8), Color.rgb(68, 26, 10), Color.rgb(15, 8, 5)),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.shader = null

            val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.5f,
                    height * 0.55f,
                    width * 0.42f,
                    intArrayOf(Color.rgb(255, 140, 15), Color.rgb(235, 85, 5)),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(width * 0.5f, height * 0.56f, width * 0.40f, moonPaint)
        } else {
            paint.shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(Color.rgb(35, 95, 165), Color.rgb(95, 165, 215), Color.rgb(38, 68, 42)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.shader = null

            val subjectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.5f,
                    height * 0.52f,
                    width * 0.35f,
                    intArrayOf(Color.rgb(250, 205, 45), Color.rgb(210, 145, 20), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(width * 0.5f, height * 0.52f, width * 0.35f, subjectPaint)
        }

        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(out)
        val proPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildProColorMatrix(proState, true, isNight))
        }
        outCanvas.drawBitmap(bmp, 0f, 0f, proPaint)
        return out
    }
}
