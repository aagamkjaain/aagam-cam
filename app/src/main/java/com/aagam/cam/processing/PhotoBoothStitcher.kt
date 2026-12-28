package com.aagam.cam.processing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import kotlin.math.max
import kotlin.math.roundToInt

enum class BoothMode(val label: String, val shotCount: Int) {
    SINGLE("1x", 1),
    FOUR_GRID("2x2", 4),
    FOUR_STRIP("1x4", 4),
}

object PhotoBoothStitcher {

    fun stitch(frames: List<Bitmap>, mode: BoothMode): Bitmap {
        require(frames.isNotEmpty())
        if (frames.size == 1 || mode == BoothMode.SINGLE) return frames.first()

        val cellW = frames.first().width
        val cellH = frames.first().height
        val gap = (minOf(cellW, cellH) * 0.035f).roundToInt().coerceAtLeast(16)
        val footerH = (gap * 2.4f).roundToInt()

        val (cols, rows) = when (mode) {
            BoothMode.FOUR_GRID -> 2 to 2
            BoothMode.FOUR_STRIP -> 1 to 4
            BoothMode.SINGLE -> 1 to 1
        }

        val totalW = cols * cellW + (cols + 1) * gap
        val totalH = rows * cellH + (rows + 1) * gap + footerH

        val out = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.rgb(245, 243, 238))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        frames.take(cols * rows).forEachIndexed { index, frame ->
            val col = index % cols
            val row = index / cols
            val left = gap + col * (cellW + gap)
            val top = gap + row * (cellH + gap)
            canvas.drawBitmap(frame, null, Rect(left, top, left + cellW, top + cellH), paint)
        }

        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(95, 92, 88)
            textSize = max(20f, footerH * 0.36f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText(
            "AAGAM CAM • BOOTH",
            totalW / 2f,
            totalH - footerH * 0.38f,
            captionPaint,
        )

        return out
    }
}
