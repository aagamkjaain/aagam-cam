package com.aagam.cam.processing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import com.aagam.cam.model.AspectRatioOption
import com.aagam.cam.model.CameraProfile
import com.aagam.cam.model.FilterSettings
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
            val sat = 1f - t
            matrix.setSaturation(sat)
        } else {
            val targetSat = lerp(1f, profile.saturation, t)
            matrix.setSaturation(targetSat)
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

        if (settings.vignette > 0.01f) {
            drawVignette(canvas, width, height, settings.vignette)
        }

        if (settings.grain > 0.01f) {
            applyFilmGrain(output, settings.grain)
        }

        if (settings.dateStampEnabled) {
            drawDateStamp(canvas, width, height)
        }

        return if (settings.printFrameEnabled) {
            val framed = wrapInPrintFrame(output)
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

    private fun drawDateStamp(canvas: Canvas, width: Int, height: Int) {
        val dateText = SimpleDateFormat("''yy MM dd", Locale.US).format(Date())
        val textSize = max(20f, min(width, height) * 0.036f)
        val marginX = width * 0.045f
        val marginY = height * 0.045f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 255, 118, 36)
            this.textSize = textSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.08f
            setShadowLayer(textSize * 0.22f, 0f, 0f, Color.argb(180, 255, 68, 0))
        }
        canvas.drawText(dateText, width - marginX, height - marginY, paint)
    }

    private fun wrapInPrintFrame(photo: Bitmap): Bitmap {
        val sidePad = (photo.width * 0.055f).roundToInt().coerceAtLeast(24)
        val topPad = sidePad
        val bottomPad = (photo.height * 0.14f).roundToInt().coerceAtLeast(sidePad * 2)

        val totalW = photo.width + sidePad * 2
        val totalH = photo.height + topPad + bottomPad

        val framed = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(framed)
        canvas.drawColor(Color.rgb(247, 245, 240))

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 217, 210)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val dst = Rect(sidePad, topPad, sidePad + photo.width, topPad + photo.height)
        canvas.drawBitmap(photo, null, dst, null)
        canvas.drawRect(dst, borderPaint)

        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 116, 110)
            textSize = max(18f, bottomPad * 0.20f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        canvas.drawText(
            "AAGAM CAM",
            totalW / 2f,
            totalH - bottomPad * 0.36f,
            captionPaint,
        )
        return framed
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
