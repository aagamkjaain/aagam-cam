package com.aagam.cam.processing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.aagam.cam.model.AspectRatioOption
import com.aagam.cam.model.CameraProfile
import com.aagam.cam.model.DateStampStyle
import com.aagam.cam.model.FilterSettings
import com.aagam.cam.model.LightLeakStyle
import com.aagam.cam.model.PrintFrameStyle
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ImagePipeline {

    fun buildColorMatrix(
        profile: CameraProfile,
        intensity: Float,
        extraWarmth: Float,
    ): ColorMatrix {
        val t = intensity.coerceIn(0f, 1f)
        val matrix = ColorMatrix()

        if (profile.monochrome) {
            matrix.setSaturation(1f - t)
        } else {
            matrix.setSaturation(lerp(1f, profile.saturation, t))
        }

        val contrast = lerp(1f, profile.contrast, t)
        val fadeOffset = lerp(0f, profile.fade * 255f, t)
        val translate = (-0.5f * contrast + 0.5f) * 255f + fadeOffset

        val totalWarmth = (profile.warmth * t + extraWarmth).coerceIn(-0.45f, 0.45f)
        val rScale = contrast * (1f + totalWarmth * 0.28f)
        val gScale = contrast * (1f + profile.tintGreen * t * 0.25f)
        val bScale = contrast * (1f - totalWarmth * 0.28f)

        val toneMatrix = ColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, translate,
                0f, gScale, 0f, 0f, translate,
                0f, 0f, bScale, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        matrix.postConcat(toneMatrix)
        return matrix
    }

    fun processBitmap(
        source: Bitmap,
        profile: CameraProfile,
        settings: FilterSettings,
        aspectRatio: AspectRatioOption? = null,
        customLut: CubeLut? = null,
        doubleExposureOverlay: Bitmap? = null,
        doubleExposureAlpha: Float = 0.5f,
        stampTypeface: Typeface? = null,
        maxDimension: Int = 2400,
    ): Bitmap {
        val cropped = if (aspectRatio != null) {
            cropToAspect(source, aspectRatio.ratio)
        } else {
            source
        }

        val scaled = scaleDownIfNeeded(cropped, maxDimension)
        if (cropped !== source && cropped !== scaled) {
            cropped.recycle()
        }

        val width = scaled.width
        val height = scaled.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val colorMatrix = buildColorMatrix(
            profile = profile,
            intensity = settings.intensity,
            extraWarmth = settings.warmth,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(scaled, 0f, 0f, paint)

        if (scaled !== source) {
            scaled.recycle()
        }

        if (customLut != null) {
            CubeLutParser.applyLut(output, customLut, settings.intensity)
        }

        if (doubleExposureOverlay != null && doubleExposureAlpha > 0.01f) {
            applyDoubleExposure(canvas, output, doubleExposureOverlay, doubleExposureAlpha)
        }

        if (settings.haze > 0.02f) {
            applySoftHaze(canvas, output, settings.haze)
        }

        if (settings.bloom > 0.02f) {
            applyHighlightBloom(canvas, output, settings.bloom)
        }

        if (settings.halation > 0.02f) {
            applyFilmHalation(canvas, output, settings.halation)
        }

        if (!profile.monochrome && settings.chromaticAberration > 0.02f) {
            applyChromaticAberration(output, settings.chromaticAberration)
        }

        if (settings.fisheye) {
            applyFisheyeWarp(output)
        }

        if (settings.kiraSparkle) {
            applyKiraSparkles(canvas, output)
        }

        if (profile.scanlines) {
            drawVhsScanlines(canvas, width, height)
        }

        if (settings.vignette > 0.01f) {
            drawVignette(canvas, width, height, settings.vignette)
        }

        if (settings.grain > 0.01f) {
            applyFilmGrain(output, settings.grain)
        }

        if (settings.lightLeakStyle != LightLeakStyle.NONE) {
            applyLightLeak(canvas, width, height, settings.lightLeakStyle)
        }

        if (settings.digicamCrunch) {
            applyDigicamCrunch(canvas, output)
        }

        if (settings.stickerBorder) {
            val stickered = wrapInStickerCutout(output)
            output.recycle()
            return stickered
        }

        if (settings.dateStampStyle != DateStampStyle.OFF) {
            drawDateStamp(canvas, width, height, settings.dateStampStyle, stampTypeface)
        }

        return if (settings.printFrameStyle != PrintFrameStyle.NONE) {
            val framed = wrapInPrintFrame(output, settings.printFrameStyle, stampTypeface)
            output.recycle()
            framed
        } else {
            output
        }
    }

    fun cropToAspect(source: Bitmap, targetRatio: Float): Bitmap {
        val srcW = source.width
        val srcH = source.height
        val currentRatio = srcW.toFloat() / srcH.toFloat()

        val cropW: Int
        val cropH: Int
        if (currentRatio > targetRatio) {
            cropH = srcH
            cropW = (srcH * targetRatio).roundToInt().coerceIn(1, srcW)
        } else {
            cropW = srcW
            cropH = (srcW / targetRatio).roundToInt().coerceIn(1, srcH)
        }

        if (cropW == srcW && cropH == srcH) return source

        val x = (srcW - cropW) / 2
        val y = (srcH - cropH) / 2
        return Bitmap.createBitmap(source, x, y, cropW, cropH)
    }

    fun scaleDownIfNeeded(source: Bitmap, maxDimension: Int): Bitmap {
        val maxSide = max(source.width, source.height)
        if (maxSide <= maxDimension) return source
        val scale = maxDimension.toFloat() / maxSide.toFloat()
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun wrapInStickerCutout(photo: Bitmap): Bitmap {
        val pad = (min(photo.width, photo.height) * 0.045f).roundToInt().coerceAtLeast(24)
        val totalW = photo.width + pad * 2
        val totalH = photo.height + pad * 2
        val out = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.rgb(22, 22, 26))

        val outerRect = RectF(
            pad * 0.5f,
            pad * 0.5f,
            totalW - pad * 0.5f,
            totalH - pad * 0.5f,
        )
        val innerRect = RectF(
            pad.toFloat(),
            pad.toFloat(),
            (pad + photo.width).toFloat(),
            (pad + photo.height).toFloat(),
        )
        val radius = min(photo.width, photo.height) * 0.08f
        val stickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 249, 246)
            setShadowLayer(pad * 0.45f, 0f, pad * 0.18f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawRoundRect(outerRect, radius + pad * 0.4f, radius + pad * 0.4f, stickerPaint)

        val clipPath = Path().apply {
            addRoundRect(innerRect, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(photo, null, innerRect, null)
        canvas.restore()
        return out
    }

    private fun applyLightLeak(
        canvas: Canvas,
        width: Int,
        height: Int,
        leakStyle: LightLeakStyle,
    ) {
        val (cx, cy, colors) = when (leakStyle) {
            LightLeakStyle.WARM_EDGE -> Triple(
                width * 0.08f,
                height * 0.25f,
                intArrayOf(
                    Color.argb(190, 255, 130, 40),
                    Color.argb(95, 255, 190, 80),
                    Color.TRANSPARENT,
                ),
            )
            LightLeakStyle.AMBER_STREAK -> Triple(
                width * 0.92f,
                height * 0.45f,
                intArrayOf(
                    Color.argb(200, 255, 165, 35),
                    Color.argb(110, 255, 95, 35),
                    Color.TRANSPARENT,
                ),
            )
            LightLeakStyle.CRIMSON_BURN -> Triple(
                width * 0.15f,
                height * 0.85f,
                intArrayOf(
                    Color.argb(215, 240, 42, 62),
                    Color.argb(110, 255, 115, 45),
                    Color.TRANSPARENT,
                ),
            )
            LightLeakStyle.NONE -> return
        }

        val radius = max(width, height) * 0.65f
        val gradient = RadialGradient(
            cx,
            cy,
            radius,
            colors,
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = gradient
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    private fun applyDoubleExposure(
        canvas: Canvas,
        base: Bitmap,
        overlay: Bitmap,
        alpha: Float,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.alpha = (alpha.coerceIn(0f, 1f) * 230).roundToInt()
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        canvas.drawBitmap(
            overlay,
            null,
            Rect(0, 0, base.width, base.height),
            paint,
        )
    }

    private fun applySoftHaze(canvas: Canvas, bitmap: Bitmap, amount: Float) {
        val smallW = (bitmap.width / 14).coerceAtLeast(24)
        val smallH = (bitmap.height / 14).coerceAtLeast(24)
        val blurred = Bitmap.createScaledBitmap(bitmap, smallW, smallH, true)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (amount.coerceIn(0f, 1f) * 120).roundToInt()
            xfermode = PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
        }
        canvas.drawBitmap(
            blurred,
            null,
            Rect(0, 0, bitmap.width, bitmap.height),
            paint,
        )
        blurred.recycle()
    }

    private fun applyDigicamCrunch(canvas: Canvas, bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val targetW = min(w, 960)
        val targetH = ((h.toFloat() / w.toFloat()) * targetW).roundToInt().coerceAtLeast(1)
        val lowRes = Bitmap.createScaledBitmap(bitmap, targetW, targetH, false)
        val baos = ByteArrayOutputStream()
        lowRes.compress(Bitmap.CompressFormat.JPEG, 42, baos)
        lowRes.recycle()
        val bytes = baos.toByteArray()
        val decoded = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return
        val paint = Paint().apply { isFilterBitmap = false }
        canvas.drawBitmap(decoded, null, Rect(0, 0, w, h), paint)
        decoded.recycle()
    }

    private fun applyFilmHalation(canvas: Canvas, bitmap: Bitmap, amount: Float) {
        val smallW = (bitmap.width / 12).coerceAtLeast(32)
        val smallH = (bitmap.height / 12).coerceAtLeast(32)
        val downsampled = Bitmap.createScaledBitmap(bitmap, smallW, smallH, true)
        val pixels = IntArray(smallW * smallH)
        downsampled.getPixels(pixels, 0, smallW, 0, 0, smallW, smallH)

        for (i in pixels.indices) {
            val px = pixels[i]
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val lum = (r * 77 + g * 150 + b * 29) shr 8
            if (lum < 195) {
                pixels[i] = 0
            } else {
                val boost = ((lum - 195) / 60f).coerceIn(0f, 1f)
                val a = (boost * 240).roundToInt()
                pixels[i] = (a shl 24) or (255 shl 16) or (72 shl 8) or 28
            }
        }
        downsampled.setPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        val soft = Bitmap.createScaledBitmap(downsampled, smallW / 2, smallH / 2, true)
        downsampled.recycle()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (amount.coerceIn(0f, 1f) * 165).roundToInt()
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        canvas.drawBitmap(soft, null, Rect(0, 0, bitmap.width, bitmap.height), paint)
        soft.recycle()
    }

    private fun applyFisheyeWarp(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val src = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)
        val dst = IntArray(w * h)

        val cx = w / 2f
        val cy = h / 2f
        val maxR = kotlin.math.hypot(cx.toDouble(), cy.toDouble()).toFloat()

        for (y in 0 until h) {
            val dy = (y - cy) / maxR
            val rowOffset = y * w
            for (x in 0 until w) {
                val dx = (x - cx) / maxR
                val r = kotlin.math.sqrt(dx * dx + dy * dy)
                if (r < 1f) {
                    val nr = r * (0.68f + 0.32f * r * r)
                    val factor = if (r > 0.0001f) nr / r else 1f
                    val sx = (cx + dx * factor * maxR).roundToInt().coerceIn(0, w - 1)
                    val sy = (cy + dy * factor * maxR).roundToInt().coerceIn(0, h - 1)
                    dst[rowOffset + x] = src[sy * w + sx]
                } else {
                    dst[rowOffset + x] = Color.rgb(8, 8, 10)
                }
            }
        }
        bitmap.setPixels(dst, 0, w, 0, 0, w, h)
    }

    private fun applyKiraSparkles(canvas: Canvas, bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val step = max(18, min(w, h) / 40)
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 255, 250, 235)
            strokeCap = Paint.Cap.ROUND
            setShadowLayer(step * 0.5f, 0f, 0f, Color.argb(180, 255, 235, 190))
        }

        var drawn = 0
        for (y in step until (h - step) step step) {
            for (x in step until (w - step) step step) {
                val px = pixels[y * w + x]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                val lum = (r * 77 + g * 150 + b * 29) shr 8
                if (lum > 240 && drawn < 18) {
                    val arm = min(w, h) * 0.026f
                    starPaint.strokeWidth = max(2f, arm * 0.09f)
                    canvas.drawLine(x - arm, y.toFloat(), x + arm, y.toFloat(), starPaint)
                    canvas.drawLine(x.toFloat(), y - arm, x.toFloat(), y + arm, starPaint)
                    drawn++
                }
            }
        }
    }

    private fun applyHighlightBloom(canvas: Canvas, bitmap: Bitmap, amount: Float) {
        val smallW = (bitmap.width / 10).coerceAtLeast(32)
        val smallH = (bitmap.height / 10).coerceAtLeast(32)
        val downsampled = Bitmap.createScaledBitmap(bitmap, smallW, smallH, true)

        val pixels = IntArray(smallW * smallH)
        downsampled.getPixels(pixels, 0, smallW, 0, 0, smallW, smallH)

        // Isolate highlights above luminance threshold
        for (i in pixels.indices) {
            val px = pixels[i]
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val lum = (r * 77 + g * 150 + b * 29) shr 8
            if (lum < 175) {
                pixels[i] = 0
            } else {
                val boost = ((lum - 175) / 80f).coerceIn(0f, 1f)
                val a = (boost * 255).roundToInt()
                pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        downsampled.setPixels(pixels, 0, smallW, 0, 0, smallW, smallH)

        // Second pass upscale/downsample for soft halation spread
        val soft = Bitmap.createScaledBitmap(downsampled, smallW / 2, smallH / 2, true)
        downsampled.recycle()

        val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (amount.coerceIn(0f, 1f) * 145).roundToInt()
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        canvas.drawBitmap(
            soft,
            null,
            Rect(0, 0, bitmap.width, bitmap.height),
            bloomPaint,
        )
        soft.recycle()
    }

    private fun applyChromaticAberration(bitmap: Bitmap, amount: Float) {
        val w = bitmap.width
        val h = bitmap.height
        val shift = (amount.coerceIn(0f, 1f) * max(w, h) * 0.0035f).roundToInt().coerceAtLeast(1)
        val src = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)
        val dst = src.copyOf()

        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in shift until (w - shift)) {
                val idx = rowOffset + x
                val left = src[idx - shift]
                val right = src[idx + shift]
                val center = src[idx]
                val a = center and 0xFF000000.toInt()
                val r = (left ushr 16) and 0xFF
                val g = (center ushr 8) and 0xFF
                val b = right and 0xFF
                dst[idx] = a or (r shl 16) or (g shl 8) or b
            }
        }
        bitmap.setPixels(dst, 0, w, 0, 0, w, h)
    }

    private fun drawVhsScanlines(canvas: Canvas, width: Int, height: Int) {
        val step = max(4, height / 240)
        val paint = Paint().apply {
            color = Color.argb(38, 12, 14, 18)
            strokeWidth = max(1f, step * 0.4f)
        }
        var y = 0f
        while (y < height) {
            canvas.drawLine(0f, y, width.toFloat(), y, paint)
            y += step
        }
    }

    private fun drawVignette(canvas: Canvas, width: Int, height: Int, strength: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = max(width, height) * 0.72f
        val edgeAlpha = (strength.coerceIn(0f, 1f) * 185).roundToInt()

        val gradient = RadialGradient(
            cx,
            cy,
            radius,
            intArrayOf(
                Color.TRANSPARENT,
                Color.TRANSPARENT,
                Color.argb(edgeAlpha, 6, 6, 8),
            ),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = gradient
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    private fun applyFilmGrain(bitmap: Bitmap, amount: Float) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val strength = (amount.coerceIn(0f, 1f) * 34f).roundToInt()
        if (strength <= 0) return

        var seed = 0x5DEECE66DL
        for (i in pixels.indices) {
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val rand = ((seed ushr 32).toInt() and 0xFF) - 128
            val delta = (rand * strength) shr 7

            val px = pixels[i]
            val a = px ushr 24
            val r = ((px ushr 16) and 0xFF) + delta
            val g = ((px ushr 8) and 0xFF) + delta
            val b = (px and 0xFF) + delta

            val cr = min(255, max(0, r))
            val cg = min(255, max(0, g))
            val cb = min(255, max(0, b))
            pixels[i] = (a shl 24) or (cr shl 16) or (cg shl 8) or cb
        }

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun drawDateStamp(
        canvas: Canvas,
        width: Int,
        height: Int,
        style: DateStampStyle,
        stampTypeface: Typeface?,
    ) {
        val dateText = SimpleDateFormat(style.pattern, Locale.US)
            .format(Date())
            .uppercase(Locale.US)
        val textSize = max(20f, min(width, height) * 0.036f)
        val marginX = width * 0.045f
        val marginY = height * 0.045f

        val textColor = when (style) {
            DateStampStyle.CLASSIC_LCD -> Color.argb(235, 255, 118, 36)
            DateStampStyle.DIGICAM_DOT -> Color.argb(235, 245, 245, 245)
            DateStampStyle.FILM_TEXT -> Color.argb(235, 255, 178, 72)
            DateStampStyle.OFF -> return
        }
        val glowColor = when (style) {
            DateStampStyle.CLASSIC_LCD -> Color.argb(180, 255, 68, 0)
            DateStampStyle.DIGICAM_DOT -> Color.argb(160, 0, 0, 0)
            DateStampStyle.FILM_TEXT -> Color.argb(160, 255, 110, 0)
            DateStampStyle.OFF -> return
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.textSize = textSize
            typeface = stampTypeface ?: Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.08f
            setShadowLayer(textSize * 0.22f, 0f, 0f, glowColor)
        }
        canvas.drawText(dateText, width - marginX, height - marginY, paint)
    }

    private fun wrapInPrintFrame(
        photo: Bitmap,
        frameStyle: PrintFrameStyle,
        stampTypeface: Typeface?,
    ): Bitmap {
        val sidePad = (photo.width * 0.06f).roundToInt().coerceAtLeast(24)
        val topPad = sidePad
        val bottomPad = (photo.height * 0.15f).roundToInt().coerceAtLeast(sidePad * 2)

        val totalW = photo.width + sidePad * 2
        val totalH = photo.height + topPad + bottomPad

        val bgColor = when (frameStyle) {
            PrintFrameStyle.WHITE, PrintFrameStyle.ROUND -> Color.rgb(247, 245, 240)
            PrintFrameStyle.BLACK -> Color.rgb(20, 20, 24)
            PrintFrameStyle.GOLD -> Color.rgb(212, 175, 95)
            PrintFrameStyle.SAKURA_RED -> Color.rgb(246, 214, 222)
            PrintFrameStyle.NONE -> Color.rgb(247, 245, 240)
        }
        val strokeColor = when (frameStyle) {
            PrintFrameStyle.BLACK -> Color.rgb(55, 55, 62)
            PrintFrameStyle.GOLD -> Color.rgb(160, 125, 45)
            PrintFrameStyle.SAKURA_RED -> Color.rgb(218, 122, 148)
            else -> Color.rgb(220, 217, 210)
        }
        val textColor = when (frameStyle) {
            PrintFrameStyle.BLACK -> Color.rgb(185, 185, 195)
            PrintFrameStyle.GOLD -> Color.rgb(68, 52, 16)
            PrintFrameStyle.SAKURA_RED -> Color.rgb(164, 48, 82)
            else -> Color.rgb(120, 116, 110)
        }

        val framed = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(framed)
        canvas.drawColor(bgColor)

        val dstRect = RectF(
            sidePad.toFloat(),
            topPad.toFloat(),
            (sidePad + photo.width).toFloat(),
            (topPad + photo.height).toFloat(),
        )

        if (frameStyle == PrintFrameStyle.ROUND) {
            val cornerRadius = min(photo.width, photo.height) * 0.12f
            val path = Path().apply {
                addRoundRect(dstRect, cornerRadius, cornerRadius, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(path)
            canvas.drawBitmap(photo, null, dstRect, null)
            canvas.restore()

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = strokeColor
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRoundRect(dstRect, cornerRadius, cornerRadius, borderPaint)
        } else {
            val dst = Rect(sidePad, topPad, sidePad + photo.width, topPad + photo.height)
            canvas.drawBitmap(photo, null, dst, null)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = strokeColor
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRect(dst, borderPaint)
        }

        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = max(18f, bottomPad * 0.20f)
            typeface = stampTypeface ?: Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        val caption = when (frameStyle) {
            PrintFrameStyle.SAKURA_RED -> "AAGAM CAM • SAKURA"
            PrintFrameStyle.GOLD -> "AAGAM CAM • GOLD"
            else -> "AAGAM CAM"
        }
        canvas.drawText(
            caption,
            totalW / 2f,
            totalH - bottomPad * 0.36f,
            captionPaint,
        )
        return framed
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
