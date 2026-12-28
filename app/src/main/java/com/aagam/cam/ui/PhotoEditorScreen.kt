package com.aagam.cam.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aagam.cam.model.CameraProfiles
import com.aagam.cam.model.DateStampStyle
import com.aagam.cam.model.LightLeakStyle
import com.aagam.cam.model.PrintFrameStyle
import com.aagam.cam.processing.ImagePipeline

@Composable
fun PhotoEditorScreen(
    state: AagamCamUiState,
    onPickDoubleExposure: () -> Unit,
    viewModel: AagamCamViewModel,
) {
    val bitmap = state.editorBitmap ?: return
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    var holdingCompare by remember { mutableStateOf(false) }

    val colorFilter = remember(
        state.selectedProfile,
        state.filterSettings.intensity,
        state.filterSettings.warmth,
        holdingCompare,
    ) {
        if (holdingCompare) {
            null
        } else {
            val nativeMatrix = ImagePipeline.buildColorMatrix(
                profile = state.selectedProfile,
                intensity = state.filterSettings.intensity,
                extraWarmth = state.filterSettings.warmth,
            )
            ColorFilter.colorMatrix(ColorMatrix(nativeMatrix.array))
        }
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
            IconButton(onClick = viewModel::closeEditor) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to camera",
                    tint = Color.White,
                )
            }

            Text(
                text = if (holdingCompare) "ORIGINAL" else state.selectedProfile.name.uppercase(),
                color = Color.White,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    holdingCompare = true
                                    tryAwaitRelease()
                                    holdingCompare = false
                                },
                            )
                        },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = "Hold to compare",
                        tint = if (holdingCompare) Color(0xFFF59E0B) else Color.White,
                        modifier = Modifier.padding(8.dp),
                    )
                }

                IconButton(
                    onClick = {
                        if (state.doubleExposureBitmap != null) {
                            viewModel.clearDoubleExposure()
                        } else {
                            onPickDoubleExposure()
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = "Double Exposure",
                        tint = if (state.doubleExposureBitmap != null) Color(0xFFF472B6) else Color.White,
                    )
                }

                IconButton(onClick = viewModel::saveCurrentAsPreset) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Save preset",
                        tint = Color(0xFFFACC15),
                    )
                }

                IconButton(onClick = viewModel::openAsciiEditor) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = "ASCII Art",
                        tint = Color(0xFF4ADE80),
                    )
                }

                IconButton(
                    onClick = viewModel::exportEditedPhoto,
                    enabled = !state.isSaving,
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            color = Color(0xFF38BDF8),
                            strokeWidth = 2.dp,
                            modifier = Modifier.height(20.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Save photo",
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
            val frameStyle = state.filterSettings.printFrameStyle
            val frameBg = when (frameStyle) {
                PrintFrameStyle.WHITE, PrintFrameStyle.ROUND -> Color(0xFFF7F5F0)
                PrintFrameStyle.BLACK -> Color(0xFF141418)
                PrintFrameStyle.GOLD -> Color(0xFFD4AF5F)
                PrintFrameStyle.SAKURA_RED -> Color(0xFFF6D6DE)
                PrintFrameStyle.NONE -> Color.Transparent
            }
            val hasFrame = !holdingCompare && frameStyle != PrintFrameStyle.NONE
            Surface(
                color = if (hasFrame) frameBg else Color.Transparent,
                shape = RoundedCornerShape(if (frameStyle == PrintFrameStyle.ROUND) 20.dp else 6.dp),
            ) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Edited preview",
                    colorFilter = colorFilter,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.padding(
                        start = if (hasFrame) 14.dp else 0.dp,
                        end = if (hasFrame) 14.dp else 0.dp,
                        top = if (hasFrame) 14.dp else 0.dp,
                        bottom = if (hasFrame) 36.dp else 0.dp,
                    ),
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(CameraProfiles.all, key = { it.id }) { profile ->
                val selected = profile.id == state.selectedProfile.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) Color(0xFF23232A) else Color(0xFF151519),
                    border = BorderStroke(
                        1.dp,
                        if (selected) profile.badgeColor else Color(0xFF272730),
                    ),
                    modifier = Modifier.clickable { viewModel.selectProfile(profile) },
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

        Surface(
            color = Color(0xFF141418),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                AdjustmentSlider(
                    label = "Intensity",
                    value = state.filterSettings.intensity,
                    range = 0f..1f,
                    onChange = { v -> viewModel.updateFilterSettings { it.copy(intensity = v) } },
                )
                AdjustmentSlider(
                    label = "Bloom",
                    value = state.filterSettings.bloom,
                    range = 0f..1f,
                    onChange = { v -> viewModel.updateFilterSettings { it.copy(bloom = v) } },
                )
                AdjustmentSlider(
                    label = "Halation",
                    value = state.filterSettings.halation,
                    range = 0f..1f,
                    onChange = { v -> viewModel.updateFilterSettings { it.copy(halation = v) } },
                )
                AdjustmentSlider(
                    label = "Haze",
                    value = state.filterSettings.haze,
                    range = 0f..1f,
                    onChange = { v -> viewModel.updateFilterSettings { it.copy(haze = v) } },
                )
                if (state.doubleExposureBitmap != null) {
                    AdjustmentSlider(
                        label = "Blend",
                        value = state.doubleExposureAlpha,
                        range = 0f..1f,
                        onChange = viewModel::setDoubleExposureAlpha,
                    )
                }
                AdjustmentSlider(
                    label = "Chroma",
                    value = state.filterSettings.chromaticAberration,
                    range = 0f..1f,
                    onChange = { v -> viewModel.updateFilterSettings { it.copy(chromaticAberration = v) } },
                )
                AdjustmentSlider(
                    label = "Grain",
                    value = state.filterSettings.grain,
                    range = 0f..1f,
                    onChange = { v -> viewModel.updateFilterSettings { it.copy(grain = v) } },
                )
                AdjustmentSlider(
                    label = "Warmth",
                    value = state.filterSettings.warmth,
                    range = -0.35f..0.35f,
                    onChange = { v -> viewModel.updateFilterSettings { it.copy(warmth = v) } },
                )
                AdjustmentSlider(
                    label = "Vignette",
                    value = state.filterSettings.vignette,
                    range = 0f..1f,
                    onChange = { v -> viewModel.updateFilterSettings { it.copy(vignette = v) } },
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ToggleChip(
                        label = "Date: ${state.filterSettings.dateStampStyle.label}",
                        active = state.filterSettings.dateStampStyle != DateStampStyle.OFF,
                        onClick = viewModel::cycleDateStampStyle,
                    )
                    ToggleChip(
                        label = "Frame: ${state.filterSettings.printFrameStyle.label}",
                        active = state.filterSettings.printFrameStyle != PrintFrameStyle.NONE,
                        onClick = viewModel::cyclePrintFrameStyle,
                    )
                    ToggleChip(
                        label = "Leak: ${state.filterSettings.lightLeakStyle.label}",
                        active = state.filterSettings.lightLeakStyle != LightLeakStyle.NONE,
                        onClick = viewModel::cycleLightLeakStyle,
                    )
                    ToggleChip(
                        label = "Fisheye",
                        active = state.filterSettings.fisheye,
                        onClick = {
                            viewModel.updateFilterSettings { it.copy(fisheye = !it.fisheye) }
                        },
                    )
                    ToggleChip(
                        label = "Kira",
                        active = state.filterSettings.kiraSparkle,
                        onClick = {
                            viewModel.updateFilterSettings { it.copy(kiraSparkle = !it.kiraSparkle) }
                        },
                    )
                    ToggleChip(
                        label = "2MP Crunch",
                        active = state.filterSettings.digicamCrunch,
                        onClick = {
                            viewModel.updateFilterSettings { it.copy(digicamCrunch = !it.digicamCrunch) }
                        },
                    )
                    ToggleChip(
                        label = "Sticker",
                        active = state.filterSettings.stickerBorder,
                        onClick = {
                            viewModel.updateFilterSettings { it.copy(stickerBorder = !it.stickerBorder) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AdjustmentSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = Color(0xFFD4D4D8),
            fontSize = 12.sp,
            modifier = Modifier.weight(0.28f),
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(0.72f),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF38BDF8),
                activeTrackColor = Color(0xFF38BDF8),
            ),
        )
    }
}
