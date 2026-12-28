package com.aagam.cam.processing

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CubeLut(
    val name: String,
    val size: Int,
    val data: FloatArray, // size * size * size * 3 (RGB)
)

object CubeLutParser {

    fun parseFromUri(context: Context, uri: Uri, displayName: String): CubeLut? {
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            val reader = BufferedReader(InputStreamReader(stream))
            var size = 0
            val values = ArrayList<Float>()
            var title = displayName.substringBeforeLast('.')

            reader.forEachLine { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                when {
                    line.startsWith("TITLE", ignoreCase = true) -> {
                        title = line.substringAfter(" ").trim().trim('"').ifEmpty { title }
                    }
                    line.startsWith("LUT_3D_SIZE", ignoreCase = true) -> {
                        size = line.substringAfter(" ").trim().toIntOrNull() ?: 0
                    }
                    line.startsWith("DOMAIN_", ignoreCase = true) -> Unit
                    else -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 3) {
                            val r = parts[0].toFloatOrNull()
                            val g = parts[1].toFloatOrNull()
                            val b = parts[2].toFloatOrNull()
                            if (r != null && g != null && b != null) {
                                values.add(r.coerceIn(0f, 1f))
                                values.add(g.coerceIn(0f, 1f))
                                values.add(b.coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }

            if (size in 2..64 && values.size >= size * size * size * 3) {
                CubeLut(
                    name = title.take(18),
                    size = size,
                    data = values.subList(0, size * size * size * 3).toFloatArray(),
                )
            } else {
                null
            }
        }
    }

    fun applyLut(bitmap: Bitmap, lut: CubeLut, intensity: Float = 1f) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val n = lut.size
        val maxIdx = n - 1
        val data = lut.data
        val t = intensity.coerceIn(0f, 1f)

        for (i in pixels.indices) {
            val px = pixels[i]
            val a = px and 0xFF000000.toInt()
            val rIn = ((px ushr 16) and 0xFF) / 255f
            val gIn = ((px ushr 8) and 0xFF) / 255f
            val bIn = (px and 0xFF) / 255f

            val ri = (rIn * maxIdx).roundToInt().coerceIn(0, maxIdx)
            val gi = (gIn * maxIdx).roundToInt().coerceIn(0, maxIdx)
            val bi = (bIn * maxIdx).roundToInt().coerceIn(0, maxIdx)

            val lutOffset = ((bi * n * n) + (gi * n) + ri) * 3
            val lr = data[lutOffset]
            val lg = data[lutOffset + 1]
            val lb = data[lutOffset + 2]

            val rOut = ((rIn + (lr - rIn) * t) * 255f).roundToInt().coerceIn(0, 255)
            val gOut = ((gIn + (lg - gIn) * t) * 255f).roundToInt().coerceIn(0, 255)
            val bOut = ((bIn + (lb - bIn) * t) * 255f).roundToInt().coerceIn(0, 255)

            pixels[i] = a or (min(255, max(0, rOut)) shl 16) or
                (min(255, max(0, gOut)) shl 8) or min(255, max(0, bOut))
        }

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }
}
