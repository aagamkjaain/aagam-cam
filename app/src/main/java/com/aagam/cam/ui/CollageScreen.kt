package com.aagam.cam.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.aagam.cam.model.CameraProfile
import com.aagam.cam.model.CameraProfiles
import com.aagam.cam.model.FilterSettings
import com.aagam.cam.processing.ImagePipeline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

enum class CollageLayout(val label: String, val maxPhotos: Int) {
    TWO_HORIZONTAL("2x1", 2),
    TWO_VERTICAL("1x2", 2),
    FOUR_GRID("2x2", 4),
    FOUR_STRIP("1x4", 4),
}

enum class CollageBg(val label: String, val colorInt: Int) {
    CREAM("Cream", AndroidColor.rgb(245, 243, 238)),
    BLACK("Black", AndroidColor.rgb(20, 20, 24)),
    SAKURA("Sakura", AndroidColor.rgb(246, 214, 222)),
    GOLD("Gold", AndroidColor.rgb(212, 175, 95)),
}

@Composable
fun CollageScreen(
    bitmaps: List<Bitmap>,
    selectedProfile: CameraProfile,
    filterSettings: FilterSettings,
    isSaving: Boolean,
    onSelectProfile: (CameraProfile) -> Unit,
    onPickPhotos: () -> Unit,
    onExportCollage: (Bitmap) -> Unit,
    onBack: () -> Unit,
) {
    var layout by remember { mutableStateOf(CollageLayout.FOUR_GRID) }
    var bg by remember { mutableStateOf(CollageBg.CREAM) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(bitmaps, layout, bg, selectedProfile) {
        if (bitmaps.isEmpty()) {
            previewBitmap = null
            return@LaunchedEffect
        }
        val rendered = withContext(Dispatchers.Default) {
            renderCollageBitmap(
                sources = bitmaps,
                layout = layout,
                bg = bg,
                profile = selectedProfile,
                settings = filterSettings,
                cellSize = 540,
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
                text = "COLLAGE / SPLICE",
                color = Color.White,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )

            Row {
                IconButton(onClick = onPickPhotos) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = "Pick photos",
                        tint = Color.White,
                    )
                }
                IconButton(
                    enabled = bitmaps.isNotEmpty() && !isSaving,
                    onClick = {
                        val out = renderCollageBitmap(
                            sources = bitmaps,
                            layout = layout,
                            bg = bg,
                            profile = selectedProfile,
                            settings = filterSettings,
                            cellSize = 1080,
                        )
                        onExportCollage(out)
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
                            contentDescription = "Save collage",
                            tint = Color(0xFF38BDF8),
                        )
                    }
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
            val bmp = previewBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Collage preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Surface(
                    color = Color(0xFF16161C),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF2D2D38)),
                    modifier = Modifier.clickable { onPickPhotos() },
                ) {
                    Text(
                        text = "Tap to pick 2–4 photos",
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    )
                }
            }
        }

        // Layout & Background selectors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CollageLayout.entries.forEach { opt ->
                ToggleChip(
                    label = opt.label,
                    active = layout == opt,
                    onClick = { layout = opt },
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            ToggleChip(
                label = bg.label,
                active = true,
                onClick = {
                    val vals = CollageBg.entries
                    bg = vals[(vals.indexOf(bg) + 1) % vals.size]
                },
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(CameraProfiles.all, key = { it.id }) { profile ->
                val selected = profile.id == selectedProfile.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) Color(0xFF23232A) else Color(0xFF151519),
                    border = BorderStroke(
                        1.dp,
                        if (selected) profile.badgeColor else Color(0xFF272730),
                    ),
                    modifier = Modifier.clickable { onSelectProfile(profile) },
                ) {
                    Text(
                        text = profile.name,
                        color = if (selected) Color.White else Color(0xFFA1A1AA),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

private fun renderCollageBitmap(
    sources: List<Bitmap>,
    layout: CollageLayout,
    bg: CollageBg,
    profile: CameraProfile,
    settings: FilterSettings,
    cellSize: Int,
): Bitmap {
    val (cols, rows) = when (layout) {
        CollageLayout.TWO_HORIZONTAL -> 2 to 1
        CollageLayout.TWO_VERTICAL -> 1 to 2
        CollageLayout.FOUR_GRID -> 2 to 2
        CollageLayout.FOUR_STRIP -> 1 to 4
    }
    val cellW = cellSize
    val cellH = (cellSize * 0.75f).roundToInt()
    val gap = (cellSize * 0.04f).roundToInt().coerceAtLeast(14)
    val footerH = (gap * 2.4f).roundToInt()

    val totalW = cols * cellW + (cols + 1) * gap
    val totalH = rows * cellH + (rows + 1) * gap + footerH

    val out = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(bg.colorInt)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val totalCells = cols * rows
    for (idx in 0 until totalCells) {
        val src = sources[idx % sources.size]
        val filtered = ImagePipeline.processBitmap(
            source = src,
            profile = profile,
            settings = settings.copy(printFrameStyle = com.aagam.cam.model.PrintFrameStyle.NONE),
            aspectRatio = com.aagam.cam.model.AspectRatioOption.RATIO_4_3,
            maxDimension = cellSize,
        )
        val col = idx % cols
        val row = idx / cols
        val left = gap + col * (cellW + gap)
        val top = gap + row * (cellH + gap)
        canvas.drawBitmap(filtered, null, Rect(left, top, left + cellW, top + cellH), paint)
        filtered.recycle()
    }

    val captionColor = if (bg == CollageBg.BLACK) {
        AndroidColor.rgb(185, 185, 195)
    } else {
        AndroidColor.rgb(95, 92, 88)
    }
    val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = captionColor
        textSize = max(18f, footerH * 0.36f)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.14f
    }
    canvas.drawText(
        "AAGAM CAM • SPLICE",
        totalW / 2f,
        totalH - footerH * 0.38f,
        captionPaint,
    )
    return out
}
