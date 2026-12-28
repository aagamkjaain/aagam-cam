package com.aagam.cam.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

enum class AsciiTheme(val label: String, val bg: Int, val fg: Int) {
    PHOSPHOR("Matrix", AndroidColor.rgb(8, 14, 10), AndroidColor.rgb(74, 222, 128)),
    AMBER("Amber", AndroidColor.rgb(16, 12, 8), AndroidColor.rgb(251, 191, 36)),
    MONO("Mono", AndroidColor.rgb(14, 14, 18), AndroidColor.rgb(240, 240, 244)),
}

@Composable
fun AsciiArtScreen(
    sourceBitmap: Bitmap,
    isSaving: Boolean,
    onExportAscii: (Bitmap) -> Unit,
    onBack: () -> Unit,
) {
    var columns by remember { mutableFloatStateOf(72f) }
    var theme by remember { mutableStateOf(AsciiTheme.PHOSPHOR) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(sourceBitmap, columns, theme) {
        val rendered = withContext(Dispatchers.Default) {
            renderAsciiBitmap(
                source = sourceBitmap,
                cols = columns.roundToInt(),
                theme = theme,
                outputWidth = 1080,
            )
        }
        previewBitmap = rendered
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0F))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                )
            }

            Text(
                text = "ASCII GENERATOR",
                color = Color.White,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )

            IconButton(
                enabled = !isSaving,
                onClick = {
                    val exportBmp = renderAsciiBitmap(
                        source = sourceBitmap,
                        cols = columns.roundToInt(),
                        theme = theme,
                        outputWidth = 1600,
                    )
                    onExportAscii(exportBmp)
                },
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color(0xFF38BDF8),
                        strokeWidth = 2.dp,
                        modifier = Modifier.height(20.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Save ASCII art",
                        tint = Color(0xFF38BDF8),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            previewBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "ASCII preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141418))
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Density ${columns.roundToInt()}",
                    color = Color(0xFFD4D4D8),
                    fontSize = 12.sp,
                    modifier = Modifier.weight(0.32f),
                )
                Slider(
                    value = columns,
                    onValueChange = { columns = it },
                    valueRange = 40f..110f,
                    modifier = Modifier.weight(0.68f),
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF4ADE80),
                        activeTrackColor = Color(0xFF4ADE80),
                    ),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AsciiTheme.entries.forEach { t ->
                    ToggleChip(
                        label = t.label,
                        active = theme == t,
                        onClick = { theme = t },
                    )
                }
            }
        }
    }
}

private fun renderAsciiBitmap(
    source: Bitmap,
    cols: Int,
    theme: AsciiTheme,
    outputWidth: Int,
): Bitmap {
    val ramp = "@%#*+=-:. "
    val aspect = source.height.toFloat() / source.width.toFloat()
    val rows = (cols * aspect * 0.54f).roundToInt().coerceAtLeast(16)
    val small = Bitmap.createScaledBitmap(source, cols, rows, true)

    val charW = outputWidth.toFloat() / cols.toFloat()
    val charH = charW / 0.54f
    val outH = (rows * charH).roundToInt().coerceAtLeast(64)

    val out = Bitmap.createBitmap(outputWidth, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(theme.bg)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.fg
        textSize = charH * 0.92f
        typeface = Typeface.MONOSPACE
    }

    val pixels = IntArray(cols * rows)
    small.getPixels(pixels, 0, cols, 0, 0, cols, rows)
    small.recycle()

    val sb = StringBuilder(cols)
    for (y in 0 until rows) {
        sb.setLength(0)
        val rowOffset = y * cols
        for (x in 0 until cols) {
            val px = pixels[rowOffset + x]
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val lum = (r * 77 + g * 150 + b * 29) shr 8
            val idx = ((255 - lum) * (ramp.length - 1)) / 255
            sb.append(ramp[idx.coerceIn(0, ramp.length - 1)])
        }
        canvas.drawText(sb.toString(), 0f, (y + 1) * charH, paint)
    }
    return out
}
