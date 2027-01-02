package com.aagam.cam.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aagam.cam.R
import com.aagam.cam.model.CameraCategory
import com.aagam.cam.model.CameraProfile
import com.aagam.cam.model.CameraProfiles
import com.aagam.cam.model.DateStampStyle
import com.aagam.cam.model.LightLeakStyle
import com.aagam.cam.model.PrintFrameStyle
import com.aagam.cam.processing.CubeLut
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SheetBg = Color(0xFF23221F)
private val SheetTopHighlight = Color(0xFF47453F)
private val PillOliveFill = Color(0xFF646960)
private val PillOliveBorder = Color(0xFF3E423B)
private val PillOliveText = Color(0xFF171916)
private val DividerColor = Color(0xFF474640)
private val ActiveGold = Color(0xFFF4C14E)
private val ActiveLime = Color(0xFFB4E85C)
private val LabelWhite = Color(0xFFEAE7E1)
private val LabelMuted = Color(0xFF9C9A93)

private val HotCameraIds = setOf("grf", "z50", "gold", "sony_cybershot")
private val NewCameraIds = setOf("2000s", "sx70", "y2k_cyber", "dispo_f")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraLensShelfSheet(
    state: AagamCamUiState,
    onDismiss: () -> Unit,
    onSelectProfile: (CameraProfile) -> Unit,
    onSelectLut: (CubeLut) -> Unit,
    onApplyPreset: (SavedPreset) -> Unit,
    onImportLut: () -> Unit,
    onSavePreset: () -> Unit,
    onCycleDateStamp: () -> Unit,
    onCyclePrintFrame: () -> Unit,
    onCycleLightLeak: () -> Unit,
    onToggleKira: () -> Unit,
    onToggleFisheye: () -> Unit,
    onToggleCrunch: () -> Unit,
    onToggleSticker: () -> Unit,
    onClearEffects: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val retroFont = remember { FontFamily(Font(R.font.martian_mono)) }
    val haptic = LocalHapticFeedback.current

    val digicamList = remember { CameraProfiles.all.filter { it.category == CameraCategory.DIGICAM } }
    val filmList = remember { CameraProfiles.all.filter { it.category == CameraCategory.FILM } }
    val specialList = remember { CameraProfiles.all.filter { it.category == CameraCategory.SPECIAL } }

    val digicamRowState = rememberLazyListState()
    val filmRowState = rememberLazyListState()
    val specialRowState = rememberLazyListState()

    // Auto-scroll the active category row to bring the currently selected camera into view
    LaunchedEffect(state.selectedProfile.id) {
        when (state.selectedProfile.category) {
            CameraCategory.DIGICAM -> {
                val idx = digicamList.indexOfFirst { it.id == state.selectedProfile.id }
                if (idx >= 0) digicamRowState.scrollToItem((idx - 1).coerceAtLeast(0))
            }
            CameraCategory.FILM -> {
                val idx = filmList.indexOfFirst { it.id == state.selectedProfile.id }
                if (idx >= 0) filmRowState.scrollToItem((idx - 1).coerceAtLeast(0))
            }
            CameraCategory.SPECIAL -> {
                val idx = specialList.indexOfFirst { it.id == state.selectedProfile.id }
                if (idx >= 0) specialRowState.scrollToItem((idx - 1).coerceAtLeast(0))
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { RibbedHardwareHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 22.dp),
        ) {
            // Top bar: Digicam pill + Classic mode indicator + tactile hardware action buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RetroCategoryPill(
                        label = "Digicam",
                        fontFamily = retroFont,
                    )

                    // Classic / Active body LCD pill (matching reference top-left status capsule)
                    Surface(
                        color = Color(0xFF191917),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFF3E3D37)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 3.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFFE7E8EC), Color(0xFFB5B8C0)),
                                        ),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    tint = Color(0xFF23221F),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = state.selectedLut?.name?.take(10) ?: state.selectedProfile.name,
                                color = ActiveLime,
                                fontSize = 11.sp,
                                fontFamily = retroFont,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Right hardware circular recessed buttons: +LUT, Save Preset, Close
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HardwareCircleButton(
                        contentDescription = "Import .CUBE LUT",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                            onImportLut()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = "Import LUT",
                            tint = Color(0xFFD5D3CC),
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    HardwareCircleButton(
                        contentDescription = "Save current preset",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSavePreset()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = "Save Preset",
                            tint = ActiveGold,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    HardwareCircleButton(
                        contentDescription = "Close lens shelf",
                        onClick = onDismiss,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color(0xFFD5D3CC),
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }

            // Prominent retro LCD Camera Description Card (updates whenever any camera icon is clicked)
            CameraDescriptionCard(
                profile = state.selectedProfile,
                lut = state.selectedLut,
                retroFont = retroFont,
                onConfirm = onDismiss,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )

            // 1. DIGICAM CAROUSEL
            LazyRow(
                state = digicamRowState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(digicamList, key = { it.id }) { profile ->
                    val isSelected = profile.id == state.selectedProfile.id && state.selectedLut == null
                    LensShelfCameraItem(
                        profile = profile,
                        selected = isSelected,
                        retroFont = retroFont,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectProfile(profile)
                        },
                    )
                }
            }

            // 2. FILM SECTION
            RetroSectionDividerRow(
                label = "Film",
                fontFamily = retroFont,
                modifier = Modifier.padding(top = 6.dp),
            )
            LazyRow(
                state = filmRowState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filmList, key = { it.id }) { profile ->
                    val isSelected = profile.id == state.selectedProfile.id && state.selectedLut == null
                    LensShelfCameraItem(
                        profile = profile,
                        selected = isSelected,
                        retroFont = retroFont,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectProfile(profile)
                        },
                    )
                }
            }

            // 3. SPECIAL SECTION
            RetroSectionDividerRow(
                label = "Special",
                fontFamily = retroFont,
                modifier = Modifier.padding(top = 6.dp),
            )
            LazyRow(
                state = specialRowState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(specialList, key = { it.id }) { profile ->
                    val isSelected = profile.id == state.selectedProfile.id && state.selectedLut == null
                    LensShelfCameraItem(
                        profile = profile,
                        selected = isSelected,
                        retroFont = retroFont,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectProfile(profile)
                        },
                    )
                }
            }

            // 4. EFFECT SECTION (Matching the bottom tactile dial row in the reference image)
            RetroSectionDividerRow(
                label = "Effect",
                fontFamily = retroFont,
                modifier = Modifier.padding(top = 6.dp),
            )
            EffectDialRow(
                state = state,
                retroFont = retroFont,
                onCycleDateStamp = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCycleDateStamp()
                },
                onClearEffects = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClearEffects()
                },
                onToggleKira = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleKira()
                },
                onCyclePrintFrame = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCyclePrintFrame()
                },
                onCycleLightLeak = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCycleLightLeak()
                },
                onToggleFisheye = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleFisheye()
                },
                onToggleCrunch = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleCrunch()
                },
                onToggleSticker = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleSticker()
                },
            )

            // 5. SAVED PRESETS (shown when user has saved any)
            if (state.savedPresets.isNotEmpty()) {
                RetroSectionDividerRow(
                    label = "Presets",
                    fontFamily = retroFont,
                    modifier = Modifier.padding(top = 6.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.savedPresets, key = { it.id }) { preset ->
                        Surface(
                            color = Color(0xFF1A1A17),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ActiveGold.copy(alpha = 0.55f)),
                            modifier = Modifier.clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onApplyPreset(preset)
                                onDismiss()
                            },
                        ) {
                            Text(
                                text = preset.name,
                                color = ActiveGold,
                                fontSize = 11.sp,
                                fontFamily = retroFont,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // 6. IMPORTED LUTS (shown when user has imported any)
            if (state.importedLuts.isNotEmpty()) {
                RetroSectionDividerRow(
                    label = "LUTs",
                    fontFamily = retroFont,
                    modifier = Modifier.padding(top = 6.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.importedLuts) { lut ->
                        val selected = state.selectedLut?.name == lut.name
                        Surface(
                            color = if (selected) Color(0xFF282D33) else Color(0xFF1A1A17),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color(0xFF38BDF8) else Color(0xFF3D3C37),
                            ),
                            modifier = Modifier.clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectLut(lut)
                                onDismiss()
                            },
                        ) {
                            Text(
                                text = lut.name,
                                color = if (selected) Color(0xFF7DD3FC) else LabelWhite,
                                fontSize = 11.sp,
                                fontFamily = retroFont,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraDescriptionCard(
    profile: CameraProfile,
    lut: CubeLut?,
    retroFont: FontFamily,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0xFF191916),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ActiveGold.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        AnimatedContent(
            targetState = Pair(profile, lut),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "cameraDescriptionCard",
        ) { (activeProfile, activeLut) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF24231F))
                        .border(0.8.dp, Color(0xFF3A3934), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    CameraBodyIcon(
                        profile = activeProfile,
                        size = 34.dp,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = activeLut?.name ?: activeProfile.name,
                            color = ActiveGold,
                            fontSize = 13.sp,
                            fontFamily = retroFont,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            color = Color(0xFF2A2A25),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(0.6.dp, Color(0xFF474640)),
                        ) {
                            Text(
                                text = if (activeLut != null) "LUT" else activeProfile.era,
                                color = ActiveLime,
                                fontSize = 9.sp,
                                fontFamily = retroFont,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                        if (activeLut == null) {
                            Text(
                                text = activeProfile.category.label.uppercase(),
                                color = LabelMuted,
                                fontSize = 9.sp,
                                fontFamily = retroFont,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = activeLut?.let { "Custom 3D .CUBE color grading profile" }
                            ?: activeProfile.subtitle,
                        color = LabelWhite,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (activeLut == null) {
                        Spacer(modifier = Modifier.height(5.dp))
                        val tags = buildList {
                            when {
                                activeProfile.monochrome -> add("B&W")
                                activeProfile.warmth >= 0.08f -> add("WARM")
                                activeProfile.warmth <= -0.06f -> add("COOL")
                                else -> add("BALANCED")
                            }
                            if (activeProfile.defaultGrain >= 0.30f) add("HIGH GRAIN")
                            if (activeProfile.defaultBloom >= 0.32f) add("DREAM BLOOM")
                            if (activeProfile.scanlines) add("SCANLINES")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            tags.take(3).forEach { tag ->
                                Surface(
                                    color = Color(0xFF242420),
                                    shape = RoundedCornerShape(4.dp),
                                ) {
                                    Text(
                                        text = tag,
                                        color = LabelMuted,
                                        fontSize = 8.sp,
                                        fontFamily = retroFont,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = ActiveGold,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable(onClick = onConfirm),
                ) {
                    Text(
                        text = "USE",
                        color = Color(0xFF1A1916),
                        fontSize = 10.sp,
                        fontFamily = retroFont,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RibbedHardwareHandle() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.5.dp),
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(1.5.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(Color(0xFF56544D)),
            )
        }
    }
}

@Composable
private fun RetroCategoryPill(
    label: String,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1A1A17))
            .padding(1.5.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF6B7066), PillOliveFill, Color(0xFF555A51)),
                ),
            )
            .border(0.8.dp, PillOliveBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = PillOliveText,
            fontSize = 11.sp,
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
        )
    }
}

@Composable
private fun RetroSectionDividerRow(
    label: String,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RetroCategoryPill(label = label, fontFamily = fontFamily)
        Spacer(modifier = Modifier.width(12.dp))
        // Signature horizontal rule with tiny end-cap dots matching the reference UI
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp),
        ) {
            val midY = size.height / 2f
            val dotR = 1.6.dp.toPx()
            drawCircle(
                color = DividerColor,
                radius = dotR,
                center = Offset(dotR, midY),
            )
            drawLine(
                color = DividerColor,
                start = Offset(dotR * 3.5f, midY),
                end = Offset(size.width - dotR * 3.5f, midY),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = DividerColor,
                radius = dotR,
                center = Offset(size.width - dotR, midY),
            )
        }
    }
}

@Composable
private fun HardwareCircleButton(
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0xFF161614))
            .border(1.dp, Color(0xFF3E3D37), CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF3B3A35), Color(0xFF252421)),
                ),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun LensShelfCameraItem(
    profile: CameraProfile,
    selected: Boolean,
    retroFont: FontFamily,
    onClick: () -> Unit,
) {
    val tagText = when {
        profile.id in HotCameraIds -> "HOT!"
        profile.id in NewCameraIds -> "NEW"
        else -> null
    }
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(width = 80.dp, height = 58.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle warm backlight behind the selected camera body
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(width = 74.dp, height = 50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    ActiveGold.copy(alpha = 0.24f),
                                    Color.Transparent,
                                ),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            color = ActiveGold.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                        ),
                )
            }

            CameraBodyIcon(
                profile = profile,
                size = 48.dp,
            )

            // Crisp micro-tag (HOT! / NEW) positioned on top-right corner
            if (tagText != null) {
                val isHot = tagText == "HOT!"
                Surface(
                    color = if (isHot) Color(0xFFE06D2B) else Color(0xFF3E8EBF),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp),
                ) {
                    Text(
                        text = tagText,
                        color = Color.White,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.SansSerif,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = profile.name,
            color = if (selected) ActiveGold else LabelWhite,
            fontSize = 11.sp,
            fontFamily = retroFont,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(2.dp))

        if (selected) {
            Box(
                modifier = Modifier
                    .size(width = 14.dp, height = 2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(ActiveGold),
            )
        } else {
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@Composable
private fun EffectDialRow(
    state: AagamCamUiState,
    retroFont: FontFamily,
    onCycleDateStamp: () -> Unit,
    onClearEffects: () -> Unit,
    onToggleKira: () -> Unit,
    onCyclePrintFrame: () -> Unit,
    onCycleLightLeak: () -> Unit,
    onToggleFisheye: () -> Unit,
    onToggleCrunch: () -> Unit,
    onToggleSticker: () -> Unit,
) {
    val fs = state.filterSettings
    val dayOfMonth = remember { SimpleDateFormat("dd", Locale.US).format(Date()) }
    val dateActive = fs.dateStampStyle != DateStampStyle.OFF
    val hasAnyEffect = fs.kiraSparkle ||
        fs.fisheye ||
        fs.digicamCrunch ||
        fs.stickerBorder ||
        fs.printFrameStyle != PrintFrameStyle.NONE ||
        fs.lightLeakStyle != LightLeakStyle.NONE

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1. Date Stamp dial (with live day digits like the "23" dial in reference image)
        item {
            EffectDialButton(
                label = if (dateActive) "Date:${fs.dateStampStyle.label.take(4)}" else "Date Stamp",
                active = dateActive,
                isSquircle = false,
                retroFont = retroFont,
                onClick = onCycleDateStamp,
            ) {
                Text(
                    text = if (dateActive) dayOfMonth else "--",
                    color = if (dateActive) ActiveGold else Color(0xFFB5B2AA),
                    fontSize = 16.sp,
                    fontFamily = retroFont,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Subtle vertical divider separating Date Stamp from Effects (matching reference)
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 18.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(2.5.dp)
                        .clip(CircleShape)
                        .background(DividerColor),
                )
                Box(
                    modifier = Modifier
                        .width(1.2.dp)
                        .height(32.dp)
                        .background(DividerColor),
                )
                Box(
                    modifier = Modifier
                        .size(2.5.dp)
                        .clip(CircleShape)
                        .background(DividerColor),
                )
            }
        }

        // 2. None (clear optical/overlay effects)
        item {
            EffectDialButton(
                label = "None",
                active = !hasAnyEffect,
                isSquircle = false,
                retroFont = retroFont,
                onClick = onClearEffects,
            ) {
                Canvas(modifier = Modifier.size(22.dp)) {
                    val c = if (!hasAnyEffect) ActiveGold else Color(0xFF9C9A93)
                    val stroke = 2.dp.toPx()
                    drawCircle(
                        color = c,
                        radius = size.minDimension * 0.42f,
                        style = Stroke(width = stroke),
                    )
                    drawLine(
                        color = c,
                        start = Offset(size.width * 0.24f, size.height * 0.76f),
                        end = Offset(size.width * 0.76f, size.height * 0.24f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // 3. Kira Sparkle
        item {
            EffectDialButton(
                label = "Kira",
                active = fs.kiraSparkle,
                isSquircle = false,
                retroFont = retroFont,
                onClick = onToggleKira,
            ) {
                Canvas(modifier = Modifier.size(34.dp)) {
                    val starColor = if (fs.kiraSparkle) ActiveGold else Color(0xFFE2D8C0)
                    fun drawFourPointStar(cx: Float, cy: Float, r: Float, alpha: Float) {
                        val c = starColor.copy(alpha = alpha)
                        drawLine(c, Offset(cx - r, cy), Offset(cx + r, cy), 1.6.dp.toPx(), StrokeCap.Round)
                        drawLine(c, Offset(cx, cy - r), Offset(cx, cy + r), 1.6.dp.toPx(), StrokeCap.Round)
                        drawCircle(Color.White.copy(alpha = alpha), r * 0.22f, Offset(cx, cy))
                    }
                    drawFourPointStar(size.width * 0.42f, size.height * 0.42f, size.width * 0.28f, 0.95f)
                    drawFourPointStar(size.width * 0.72f, size.height * 0.68f, size.width * 0.16f, 0.75f)
                    drawFourPointStar(size.width * 0.24f, size.height * 0.72f, size.width * 0.12f, 0.6f)
                }
            }
        }

        // 4. Frame (squircle icon matching reference image)
        item {
            val frameActive = fs.printFrameStyle != PrintFrameStyle.NONE
            EffectDialButton(
                label = if (frameActive) fs.printFrameStyle.label else "Frame",
                active = frameActive,
                isSquircle = true,
                retroFont = retroFont,
                onClick = onCyclePrintFrame,
            ) {
                Canvas(modifier = Modifier.size(32.dp)) {
                    val strokeColor = if (frameActive) ActiveGold else Color(0xFFC4C2BA)
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                    // Polaroid inner photo window
                    drawRect(
                        color = strokeColor.copy(alpha = 0.25f),
                        topLeft = Offset(6.dp.toPx(), 6.dp.toPx()),
                        size = Size(size.width - 12.dp.toPx(), size.height - 15.dp.toPx()),
                    )
                }
            }
        }

        // 5. Light Leak (warm orange burn preview matching reference image)
        item {
            val leakActive = fs.lightLeakStyle != LightLeakStyle.NONE
            EffectDialButton(
                label = if (leakActive) fs.lightLeakStyle.label else "Light",
                active = leakActive,
                isSquircle = false,
                retroFont = retroFont,
                onClick = onCycleLightLeak,
            ) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFA834),
                                Color(0xFFE84C1E).copy(alpha = 0.78f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.34f, size.height * 0.48f),
                            radius = size.width * 0.56f,
                        ),
                    )
                }
            }
        }

        // 6. Fisheye lens warp
        item {
            EffectDialButton(
                label = "Fisheye",
                active = fs.fisheye,
                isSquircle = false,
                retroFont = retroFont,
                onClick = onToggleFisheye,
            ) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    val c = if (fs.fisheye) ActiveGold else Color(0xFFC4C2BA)
                    drawCircle(c, radius = size.minDimension * 0.44f, style = Stroke(width = 1.6.dp.toPx()))
                    drawCircle(c.copy(alpha = 0.65f), radius = size.minDimension * 0.26f, style = Stroke(width = 1.2.dp.toPx()))
                    drawCircle(Color(0xFF38BDF8).copy(alpha = 0.7f), radius = size.minDimension * 0.10f, center = Offset(size.width * 0.42f, size.height * 0.40f))
                }
            }
        }

        // 7. 2MP Digicam Crunch
        item {
            EffectDialButton(
                label = "2MP",
                active = fs.digicamCrunch,
                isSquircle = false,
                retroFont = retroFont,
                onClick = onToggleCrunch,
            ) {
                Text(
                    text = "2MP",
                    color = if (fs.digicamCrunch) ActiveGold else Color(0xFFC4C2BA),
                    fontSize = 11.sp,
                    fontFamily = retroFont,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // 8. Sticker Cutout Border
        item {
            EffectDialButton(
                label = "Sticker",
                active = fs.stickerBorder,
                isSquircle = true,
                retroFont = retroFont,
                onClick = onToggleSticker,
            ) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    val c = if (fs.stickerBorder) ActiveGold else Color(0xFFC4C2BA)
                    drawRoundRect(
                        color = c,
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(
                            width = 1.8.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectDialButton(
    label: String,
    active: Boolean,
    isSquircle: Boolean,
    retroFont: FontFamily,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val outerShape = if (isSquircle) RoundedCornerShape(16.dp) else CircleShape
    val innerShape = if (isSquircle) RoundedCornerShape(13.dp) else CircleShape

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(66.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(outerShape)
                .background(Color(0xFF151513))
                .border(
                    width = if (active) 1.5.dp else 1.dp,
                    color = if (active) ActiveGold else Color(0xFF3A3934),
                    shape = outerShape,
                )
                .padding(3.dp)
                .clip(innerShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF383733), Color(0xFF1F1E1B)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = if (active) ActiveGold else LabelWhite,
            fontSize = 10.sp,
            fontFamily = retroFont,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
