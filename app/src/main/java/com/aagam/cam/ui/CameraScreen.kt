package com.aagam.cam.ui

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.aagam.cam.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aagam.cam.model.CameraCategory
import com.aagam.cam.model.CameraProfile
import com.aagam.cam.model.CameraProfiles
import com.aagam.cam.model.DateStampStyle
import com.aagam.cam.model.FlashModeOption
import com.aagam.cam.model.LightLeakStyle
import com.aagam.cam.model.PrintFrameStyle
import com.aagam.cam.processing.BoothMode
import com.aagam.cam.processing.ImagePipeline
import com.aagam.cam.processing.ShutterSoundPlayer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    state: AagamCamUiState,
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenGalleryPicker: () -> Unit,
    onOpenFilmRoll: () -> Unit,
    onImportLut: () -> Unit,
    viewModel: AagamCamViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    var showControlsDrawer by remember { mutableStateOf(false) }
    var showCameraShelf by remember { mutableStateOf(false) }
    var inspectedProfile by remember { mutableStateOf<CameraProfile?>(null) }
    var inspectNonce by remember { mutableStateOf(0) }
    LaunchedEffect(inspectedProfile, inspectNonce) {
        if (inspectedProfile != null) {
            kotlinx.coroutines.delay(2800L)
            inspectedProfile = null
        }
    }
    var selectedStripCategory by remember { mutableStateOf(state.selectedProfile.category) }
    LaunchedEffect(state.selectedProfile.category) {
        selectedStripCategory = state.selectedProfile.category
    }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var liveFrame by remember { mutableStateOf<ImageBitmap?>(null) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val liveFrameFont = remember { FontFamily(Font(R.font.martian_mono)) }
    val soundPlayer = remember { ShutterSoundPlayer() }

    val liveColorFilter = remember(
        state.selectedProfile,
        state.filterSettings.intensity,
        state.filterSettings.warmth,
    ) {
        val nativeMatrix = ImagePipeline.buildColorMatrix(
            profile = state.selectedProfile,
            intensity = state.filterSettings.intensity,
            extraWarmth = state.filterSettings.warmth,
        )
        ColorFilter.colorMatrix(ColorMatrix(nativeMatrix.array))
    }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(hasCameraPermission, state.lensFacing, state.captureMode) {
        if (!hasCameraPermission) return@LaunchedEffect
        liveFrame = null
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val cameraProvider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val mirror = state.lensFacing == CameraSelector.LENS_FACING_FRONT
            val analysis = ImageAnalysis.Builder()
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { imageAnalysis ->
                    imageAnalysis.setAnalyzer(analysisExecutor) { image ->
                        try {
                            val bmp = imageProxyToBitmap(image = image, mirror = mirror)
                            val imgBmp = bmp.asImageBitmap()
                            mainExecutor.execute {
                                liveFrame = imgBmp
                            }
                        } finally {
                            image.close()
                        }
                    }
                }

            val selector = CameraSelector.Builder()
                .requireLensFacing(state.lensFacing)
                .build()

            try {
                cameraProvider.unbindAll()
                if (state.captureMode == CaptureMode.VIDEO || state.captureMode == CaptureMode.LIVE) {
                    val recorder = Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(Quality.HD))
                        .build()
                    val vCapture = VideoCapture.withOutput(recorder)
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        vCapture,
                        analysis,
                    )
                    boundCamera = camera
                    videoCapture = vCapture
                    imageCapture = null
                } else {
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        capture,
                        analysis,
                    )
                    boundCamera = camera
                    imageCapture = capture
                    videoCapture = null
                }
            } catch (e: Exception) {
                viewModel.onCaptureFailed("Camera unavailable: ${e.localizedMessage}")
            }
        }, mainExecutor)
    }

    LaunchedEffect(state.flashMode, imageCapture) {
        imageCapture?.flashMode = when (state.flashMode) {
            FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
        }
    }

    LaunchedEffect(state.zoomRatio, boundCamera) {
        boundCamera?.cameraControl?.setZoomRatio(state.zoomRatio)
    }

    LaunchedEffect(state.exposureOffset, boundCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        val range = cam.cameraInfo.exposureState.exposureCompensationRange
        val idx = (state.exposureOffset * (range.upper - range.lower) / 2f).roundToInt()
            .coerceIn(range.lower, range.upper)
        cam.cameraControl.setExposureCompensationIndex(idx)
    }

    DisposableEffect(Unit) {
        onDispose {
            activeRecording?.stop()
            boundCamera = null
            analysisExecutor.shutdown()
            soundPlayer.release()
        }
    }

    if (showCameraShelf) {
        CameraLensShelfSheet(
            state = state,
            onDismiss = { showCameraShelf = false },
            onSelectProfile = viewModel::selectProfile,
            onSelectLut = viewModel::selectLut,
            onApplyPreset = viewModel::applyPreset,
            onImportLut = onImportLut,
            onSavePreset = viewModel::saveCurrentAsPreset,
            onCycleDateStamp = viewModel::cycleDateStampStyle,
            onCyclePrintFrame = viewModel::cyclePrintFrameStyle,
            onCycleLightLeak = viewModel::cycleLightLeakStyle,
            onToggleKira = {
                viewModel.updateFilterSettings { it.copy(kiraSparkle = !it.kiraSparkle) }
            },
            onToggleFisheye = {
                viewModel.updateFilterSettings { it.copy(fisheye = !it.fisheye) }
            },
            onToggleCrunch = {
                viewModel.updateFilterSettings { it.copy(digicamCrunch = !it.digicamCrunch) }
            },
            onToggleSticker = {
                viewModel.updateFilterSettings { it.copy(stickerBorder = !it.stickerBorder) }
            },
            onClearEffects = {
                viewModel.updateFilterSettings {
                    it.copy(
                        kiraSparkle = false,
                        fisheye = false,
                        digicamCrunch = false,
                        stickerBorder = false,
                        printFrameStyle = PrintFrameStyle.NONE,
                        lightLeakStyle = LightLeakStyle.NONE,
                    )
                }
            },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF132552)),
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_brushed_navy),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        // Subtle metallic bevel highlight at top & vignette at edges
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.14f),
                        0.06f to Color.Transparent,
                        0.92f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.35f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopCameraBar(
                state = state,
                onCycleFlash = viewModel::cycleFlashMode,
                onCycleAspect = viewModel::cycleAspectRatio,
                onCycleBooth = viewModel::cycleBoothMode,
                onToggleVideoMode = viewModel::toggleCaptureMode,
                onCycleTimer = viewModel::cycleTimer,
                onToggleGrid = viewModel::toggleGrid,
                onToggleMinimal = viewModel::toggleMinimalMode,
                onToggleTune = { showControlsDrawer = !showControlsDrawer },
            )

            // Glossy black LCD viewfinder bezel (Sony Cyber-shot back style)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A0B0F))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF5A7AC2), Color(0xFF101D40), Color(0xFF3E5E9F)),
                        ),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
            if (hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f / state.aspectRatio.ratio)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF09090B), RoundedCornerShape(12.dp))
                        .pointerInput(boundCamera) {
                            detectTapGestures { offset ->
                                val factory = previewView.meteringPointFactory
                                val point = factory.createPoint(offset.x, offset.y)
                                val action = FocusMeteringAction.Builder(point).build()
                                boundCamera?.cameraControl?.startFocusAndMetering(action)
                                soundPlayer.playFocus(state.soundEnabled)
                            }
                        },
                ) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (liveFrame != null) 0f else 1f),
                    )

                    liveFrame?.let { frame ->
                        Image(
                            bitmap = frame,
                            contentDescription = "Live filtered viewfinder",
                            colorFilter = liveColorFilter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Subtle LCD glass sheen & micro-scan texture
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.06f),
                                0.14f to Color.Transparent,
                                1f to Color.Transparent,
                            ),
                        )
                        var y = 0f
                        while (y < size.height) {
                            drawLine(
                                color = Color.Black.copy(alpha = 0.05f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f,
                            )
                            y += 4f
                        }
                    }

                    // Live VHS scanlines preview
                    if (state.selectedProfile.scanlines) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            var y = 0f
                            while (y < size.height) {
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.16f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.5f,
                                )
                                y += 6f
                            }
                        }
                    }

                    // Live dynamic CCD grain overlay (1/4-res procedural noise matching gu/c.java)
                    if (state.filterSettings.grain > 0.02f) {
                        val grainAlpha = (state.filterSettings.grain * 0.28f).coerceIn(0f, 0.30f)
                        val grainBmp = remember(liveFrame) {
                            val gw = 160
                            val gh = 213
                            val gPix = IntArray(gw * gh)
                            var seed = System.nanoTime()
                            for (i in gPix.indices) {
                                seed = seed * 6364136223846793005L + 1442695040888963407L
                                val v = (seed ushr 32).toInt() and 0xFF
                                gPix[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
                            }
                            Bitmap.createBitmap(gPix, gw, gh, Bitmap.Config.ARGB_8888).asImageBitmap()
                        }
                        Image(
                            bitmap = grainBmp,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(grainAlpha),
                        )
                    }

                    // Live Light Leak preview
                    if (state.filterSettings.lightLeakStyle != LightLeakStyle.NONE) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val (cx, cy, leakColors) = when (state.filterSettings.lightLeakStyle) {
                                LightLeakStyle.WARM_EDGE -> Triple(
                                    size.width * 0.08f,
                                    size.height * 0.25f,
                                    listOf(
                                        Color(0x99FF8228),
                                        Color(0x4DFFBE50),
                                        Color.Transparent,
                                    ),
                                )
                                LightLeakStyle.AMBER_STREAK -> Triple(
                                    size.width * 0.92f,
                                    size.height * 0.45f,
                                    listOf(
                                        Color(0x99FFA523),
                                        Color(0x4DFF5F23),
                                        Color.Transparent,
                                    ),
                                )
                                LightLeakStyle.CRIMSON_BURN -> Triple(
                                    size.width * 0.15f,
                                    size.height * 0.85f,
                                    listOf(
                                        Color(0x99F02A3E),
                                        Color(0x4DFF732D),
                                        Color.Transparent,
                                    ),
                                )
                                LightLeakStyle.NONE -> Triple(0f, 0f, listOf(Color.Transparent, Color.Transparent))
                            }
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = leakColors,
                                    center = Offset(cx, cy),
                                    radius = max(size.width, size.height) * 0.65f,
                                ),
                            )
                        }
                    }

                    // Live radial vignette preview
                    if (state.filterSettings.vignette > 0.01f) {
                        val edgeAlpha = (state.filterSettings.vignette.coerceIn(0f, 1f) * 0.72f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val radius = max(size.width, size.height) * 0.72f
                            drawRect(
                                brush = Brush.radialGradient(
                                    0f to Color.Transparent,
                                    0.52f to Color.Transparent,
                                    1f to Color(0xFF060608).copy(alpha = edgeAlpha),
                                    center = center,
                                    radius = radius,
                                ),
                            )
                        }
                    }

                    // Rule-of-thirds grid overlay
                    if (state.showGrid) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val gridColor = Color.White.copy(alpha = 0.25f)
                            drawLine(gridColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1f)
                            drawLine(gridColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1f)
                            drawLine(gridColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1f)
                            drawLine(gridColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1f)
                        }
                    }

                    // Center AF bracket [   ] (Cyber-shot LCD reticle)
                    if (!state.minimalMode) {
                        Canvas(
                            modifier = Modifier
                                .size(76.dp)
                                .align(Alignment.Center),
                        ) {
                            val arm = 14.dp.toPx()
                            val stroke = 2.dp.toPx()
                            val c = Color.White.copy(alpha = 0.85f)
                            // Top-left
                            drawLine(c, Offset(0f, 0f), Offset(arm, 0f), stroke)
                            drawLine(c, Offset(0f, 0f), Offset(0f, arm), stroke)
                            // Top-right
                            drawLine(c, Offset(size.width - arm, 0f), Offset(size.width, 0f), stroke)
                            drawLine(c, Offset(size.width, 0f), Offset(size.width, arm), stroke)
                            // Bottom-left
                            drawLine(c, Offset(0f, size.height - arm), Offset(0f, size.height), stroke)
                            drawLine(c, Offset(0f, size.height), Offset(arm, size.height), stroke)
                            // Bottom-right
                            drawLine(c, Offset(size.width - arm, size.height), Offset(size.width, size.height), stroke)
                            drawLine(c, Offset(size.width, size.height - arm), Offset(size.width, size.height), stroke)
                        }

                        // Left vertical OSD icon strip (Cyber-shot LCD menu)
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x990A0D14))
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            LcdOsdButton(
                                selected = state.captureMode != CaptureMode.PHOTO,
                                onClick = viewModel::toggleCaptureMode,
                            ) {
                                Icon(
                                    imageVector = if (state.captureMode == CaptureMode.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.PhotoCamera,
                                    contentDescription = "Mode",
                                    tint = if (state.captureMode == CaptureMode.VIDEO) Color(0xFFEF4444) else Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            LcdOsdButton(
                                selected = state.flashMode != FlashModeOption.OFF,
                                onClick = viewModel::cycleFlashMode,
                            ) {
                                Icon(
                                    imageVector = when (state.flashMode) {
                                        FlashModeOption.OFF -> Icons.Rounded.FlashOff
                                        FlashModeOption.AUTO -> Icons.Rounded.FlashAuto
                                        FlashModeOption.ON -> Icons.Rounded.FlashOn
                                    },
                                    contentDescription = "Flash",
                                    tint = if (state.flashMode == FlashModeOption.OFF) Color(0xFFD4D4D8) else Color(0xFFFACC15),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            LcdOsdButton(
                                selected = state.timerOption.seconds > 0,
                                onClick = viewModel::cycleTimer,
                            ) {
                                Text(
                                    text = if (state.timerOption.seconds > 0) "${state.timerOption.seconds}s" else "⏱",
                                    color = if (state.timerOption.seconds > 0) Color(0xFF38BDF8) else Color(0xFFD4D4D8),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            LcdOsdButton(
                                selected = state.showGrid,
                                onClick = viewModel::toggleGrid,
                            ) {
                                Icon(
                                    imageVector = if (state.showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                                    contentDescription = "Grid",
                                    tint = if (state.showGrid) Color(0xFF60A5FA) else Color(0xFFD4D4D8),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            LcdOsdButton(
                                selected = showControlsDrawer,
                                onClick = { showControlsDrawer = !showControlsDrawer },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    tint = if (showControlsDrawer) Color(0xFF60A5FA) else Color(0xFFD4D4D8),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        // Top-left retro HUD badge (tap to open camera shelf)
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 48.dp, top = 8.dp)
                                .clickable { showCameraShelf = true },
                        ) {
                            val badgeTitle = state.selectedLut?.let { "LUT: ${it.name}" }
                                ?: "${state.selectedProfile.name.uppercase()} • 12M"
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                CameraBodyIcon(
                                    profile = state.selectedProfile,
                                    size = 16.dp,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = badgeTitle,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        // Top-right Battery + Shot counter + Zoom HUD (matching ui.png)
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BatteryFull,
                                        contentDescription = "Battery",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${(398 - state.filmRoll.size).coerceAtLeast(1)}  ${"%.1f".format(state.zoomRatio)}x",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    if (state.captureMode == CaptureMode.VIDEO || state.captureMode == CaptureMode.LIVE) {
                        val mins = state.recordingSeconds / 60
                        val secs = state.recordingSeconds % 60
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp),
                        ) {
                            Text(
                                text = when {
                                    state.captureMode == CaptureMode.LIVE && state.isRecording -> "◉ LIVE • CAPTURING"
                                    state.captureMode == CaptureMode.LIVE -> "◉ LIVE • READY"
                                    state.isRecording -> "● REC %02d:%02d".format(mins, secs)
                                    else -> "CAMCORDER • STBY"
                                },
                                color = if (state.isRecording) Color(0xFFEF4444) else Color(0xFFFACC15),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    } else if (state.boothShotIndex > 0 && state.boothMode.shotCount > 1) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp),
                        ) {
                            Text(
                                text = "BOOTH ${state.boothShotIndex}/${state.boothMode.shotCount}",
                                color = Color(0xFFFACC15),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    // Bottom-right ISO AUTO pill + LCD date stamp preview
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                    ) {
                        if (!state.minimalMode) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = if (state.exposureOffset == 0f) "ISO\nAUTO" else "EV\n${"%+.1f".format(state.exposureOffset)}",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    lineHeight = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (state.filterSettings.dateStampStyle != DateStampStyle.OFF) {
                            val dateText = remember(state.filterSettings.dateStampStyle) {
                                SimpleDateFormat(
                                    state.filterSettings.dateStampStyle.pattern,
                                    Locale.US,
                                ).format(Date()).uppercase(Locale.US)
                            }
                            val stampColor = when (state.filterSettings.dateStampStyle) {
                                DateStampStyle.CLASSIC_LCD -> Color(0xFFFF7624)
                                DateStampStyle.DIGICAM_DOT -> Color(0xFFF5F5F5)
                                DateStampStyle.FILM_TEXT -> Color(0xFFFFB248)
                                DateStampStyle.OFF -> Color.Transparent
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = dateText,
                                color = stampColor,
                                fontSize = 13.sp,
                                fontFamily = liveFrameFont,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (state.countdownSeconds > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = state.countdownSeconds.toString(),
                                color = Color.White,
                                fontSize = 68.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }

                    state.developingPreview?.let { devBmp ->
                        var developed by remember(devBmp) { mutableStateOf(false) }
                        LaunchedEffect(devBmp) {
                            developed = true
                            kotlinx.coroutines.delay(2400L)
                            viewModel.dismissDevelopingPreview()
                        }
                        val photoAlpha by animateFloatAsState(
                            targetValue = if (developed) 1f else 0.12f,
                            animationSpec = tween(durationMillis = 950),
                            label = "printDevelopAlpha",
                        )
                        Surface(
                            color = Color(0xFFF7F5F0),
                            shape = RoundedCornerShape(8.dp),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .size(width = 92.dp, height = 114.dp)
                                .clickable {
                                    viewModel.dismissDevelopingPreview()
                                    state.lastSavedUri?.let { viewModel.openUriInEditor(it) }
                                },
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Image(
                                    bitmap = devBmp.asImageBitmap(),
                                    contentDescription = "Developing print",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .alpha(photoAlpha),
                                )
                                Text(
                                    text = "DEVELOPING",
                                    color = Color(0xFF71717A),
                                    fontSize = 7.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                    if (showControlsDrawer) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            QuickControlsDrawer(
                                state = state,
                                onExposureChange = viewModel::setExposureOffset,
                                onZoomChange = viewModel::setZoomRatio,
                                onCycleDateStamp = viewModel::cycleDateStampStyle,
                                onCyclePrintFrame = viewModel::cyclePrintFrameStyle,
                                onCycleLightLeak = viewModel::cycleLightLeakStyle,
                                onToggleSound = viewModel::toggleSound,
                            )
                        }
                    }

                    // Retro LCD Camera Description Toast when tapping a camera icon in the strip
                    androidx.compose.animation.AnimatedVisibility(
                        visible = inspectedProfile != null && !showControlsDrawer,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(250)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        inspectedProfile?.let { info ->
                            Surface(
                                color = Color(0xE6181816),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFF4C14E).copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { inspectedProfile = null },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CameraBodyIcon(
                                        profile = info,
                                        size = 30.dp,
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = info.name,
                                                color = Color(0xFFF4C14E),
                                                fontSize = 12.sp,
                                                fontFamily = liveFrameFont,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "${info.era} • ${info.category.label.uppercase()}",
                                                color = Color(0xFFB4E85C),
                                                fontSize = 9.sp,
                                                fontFamily = liveFrameFont,
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = info.subtitle,
                                            color = Color(0xFFEAE7E1),
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                PermissionCard(
                    onRequestPermission = onRequestPermission,
                    onOpenGalleryPicker = onOpenGalleryPicker,
                )
            }
                }
                Text(
                    text = "A A G A M",
                    color = Color(0xFFB8C4DC),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 1.dp),
                )
            }

            // Brushed-navy lower control deck (Cyber-shot hardware controls)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.16f),
                                Color.Black.copy(alpha = 0.34f),
                            ),
                        ),
                    ),
            ) {

            Column(modifier = Modifier.fillMaxWidth()) {
                // Segregated camera profile selector deck (Category pills + Filtered lens carousel + Full Shelf trigger)
                val stripProfiles = remember(selectedStripCategory) {
                    CameraProfiles.all.filter { it.category == selectedStripCategory }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xB30A1122))
                        .border(0.6.dp, Color(0xFF4C6CAD).copy(alpha = 0.45f))
                        .padding(top = 5.dp, bottom = 4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf(
                                CameraCategory.DIGICAM,
                                CameraCategory.FILM,
                                CameraCategory.SPECIAL,
                            ).forEach { category ->
                                val active = selectedStripCategory == category
                                Surface(
                                    color = if (active) Color(0xFF646960) else Color(0xFF141B2E),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (active) Color(0xFF8C9286) else Color(0xFF334770),
                                    ),
                                    modifier = Modifier.clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedStripCategory = category
                                    },
                                ) {
                                    Text(
                                        text = category.label,
                                        color = if (active) Color(0xFF141713) else Color(0xFFB8C4DC),
                                        fontSize = 10.sp,
                                        fontFamily = liveFrameFont,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }

                        Surface(
                            color = Color(0xFF1D1E22),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, Color(0xFFF4C14E).copy(alpha = 0.65f)),
                            modifier = Modifier.clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showCameraShelf = true
                            },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "All lenses & effects",
                                    tint = Color(0xFFF4C14E),
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "LENS",
                                    color = Color(0xFFF4C14E),
                                    fontSize = 9.sp,
                                    fontFamily = liveFrameFont,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(stripProfiles, key = { it.id }) { profile ->
                            val selected = profile.id == state.selectedProfile.id && state.selectedLut == null
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) Color(0xFF282722) else Color(0xFF161A26),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color(0xFFF4C14E) else Color(0xFF2D3852),
                                ),
                                modifier = Modifier.clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.selectProfile(profile)
                                    inspectedProfile = profile
                                    inspectNonce++
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CameraBodyIcon(
                                        profile = profile,
                                        size = 22.dp,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = profile.name,
                                        color = if (selected) Color(0xFFF4C14E) else Color(0xFFD4D8E2),
                                        fontSize = 11.sp,
                                        fontFamily = liveFrameFont,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }

                // Cyber-shot tactile brushed-silver hardware control row
                val triggerShutter: () -> Unit = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (state.captureMode == CaptureMode.VIDEO || state.captureMode == CaptureMode.LIVE) {
                        val rec = activeRecording
                        if (rec != null) {
                            rec.stop()
                            activeRecording = null
                        } else {
                            if (state.captureMode == CaptureMode.LIVE) {
                                liveFrame?.asAndroidBitmap()?.let { frameBmp ->
                                    val stillCopy = frameBmp.copy(Bitmap.Config.ARGB_8888, false)
                                    viewModel.handleCapturedBitmap(stillCopy) {}
                                }
                            }
                            videoCapture?.let { vCapture ->
                                val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                                val prefix = if (state.captureMode == CaptureMode.LIVE) "AAGAM_LIVE" else "AAGAM_VHS"
                                val values = ContentValues().apply {
                                    put(MediaStore.Video.Media.DISPLAY_NAME, "${prefix}_$ts.mp4")
                                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        put(
                                            MediaStore.Video.Media.RELATIVE_PATH,
                                            "${Environment.DIRECTORY_MOVIES}/AagamCam",
                                        )
                                    }
                                }
                                val outputOpts = MediaStoreOutputOptions.Builder(
                                    context.contentResolver,
                                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                                ).setContentValues(values).build()

                                val hasAudio = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED

                                val pending = vCapture.output
                                    .prepareRecording(context, outputOpts)
                                    .apply {
                                        if (hasAudio) withAudioEnabled()
                                    }

                                val isLiveMode = state.captureMode == CaptureMode.LIVE
                                val mainExec = ContextCompat.getMainExecutor(context)
                                activeRecording = pending.start(mainExec) { event ->
                                    when (event) {
                                        is VideoRecordEvent.Start -> {
                                            soundPlayer.playRecordStart(state.soundEnabled)
                                            viewModel.onRecordingStarted()
                                            if (isLiveMode) {
                                                previewView.postDelayed({
                                                    activeRecording?.stop()
                                                }, 2000L)
                                            }
                                        }
                                        is VideoRecordEvent.Finalize -> {
                                            activeRecording = null
                                            soundPlayer.playRecordStop(state.soundEnabled)
                                            viewModel.onRecordingFinished(
                                                saved = !event.hasError(),
                                                message = when {
                                                    event.hasError() -> "Recording error (${event.error})"
                                                    isLiveMode -> "Live Photo + 2s clip saved"
                                                    else -> null
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        imageCapture?.let { capture ->
                            fun snapOne() {
                                soundPlayer.playShutter(state.soundEnabled)
                                capture.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bmp = imageProxyToBitmap(
                                                image = image,
                                                mirror = state.lensFacing == CameraSelector.LENS_FACING_FRONT,
                                            )
                                            image.close()
                                            viewModel.handleCapturedBitmap(bmp) { snapOne() }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            viewModel.onCaptureFailed(
                                                "Capture failed: ${exception.localizedMessage}",
                                            )
                                        }
                                    },
                                )
                            }
                            viewModel.triggerCapture { snapOne() }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left cluster: W | T Zoom Rocker + Playback + MENU buttons
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        // W | T brushed-silver zoom rocker pill
                        Row(
                            modifier = Modifier
                                .width(114.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFFE5E7EE),
                                            Color(0xFFB4BAC8),
                                            Color(0xFF939AA9),
                                        ),
                                    ),
                                )
                                .border(1.5.dp, Color(0xFF1B2336), RoundedCornerShape(18.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setZoomRatio(state.zoomRatio - 0.5f)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "W",
                                    color = Color(0xFF1F2430),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.SansSerif,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(18.dp)
                                    .background(Color(0xFF6B7280).copy(alpha = 0.45f)),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.setZoomRatio(state.zoomRatio + 0.5f)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "T",
                                    color = Color(0xFF1F2430),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.SansSerif,
                                )
                            }
                        }

                        // Playback [▷] + MENU brushed-silver pills
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SilverMetallicPill(
                                onClick = onOpenFilmRoll,
                                modifier = Modifier.size(width = 48.dp, height = 34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Film roll",
                                    tint = Color(0xFF1F2430),
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            SilverMetallicPill(
                                onClick = { showCameraShelf = true },
                                modifier = Modifier.size(width = 58.dp, height = 34.dp),
                            ) {
                                Text(
                                    text = "MENU",
                                    color = Color(0xFF1F2430),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.SansSerif,
                                )
                            }
                        }
                    }

                    // Center: Circular Brushed-Silver D-Pad Wheel (DISP / Flash / Timer / Grid / OK Shutter)
                    CyberShotDPad(
                        isVideoMode = state.captureMode == CaptureMode.VIDEO,
                        isRecording = state.isRecording,
                        isCapturing = state.isCapturing,
                        enabled = hasCameraPermission && !state.isCapturing,
                        onTop = viewModel::toggleMinimalMode,
                        onLeft = viewModel::cycleFlashMode,
                        onRight = viewModel::cycleTimer,
                        onBottom = viewModel::toggleGrid,
                        onCenter = triggerShutter,
                    )

                    // Right: Flip Camera + Film Roll Thumbnail
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        SilverMetallicPill(
                            onClick = { viewModel.toggleCameraLens() },
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = "Switch camera",
                                tint = Color(0xFF1F2430),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        SilverMetallicPill(
                            onClick = { showControlsDrawer = !showControlsDrawer },
                            modifier = Modifier.size(44.dp),
                            shape = CircleShape,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Controls",
                                tint = Color(0xFF1F2430),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun LcdOsdButton(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) Color(0xFF1D3557).copy(alpha = 0.78f) else Color(0xFF121622).copy(alpha = 0.72f))
            .border(
                width = if (selected) 1.4.dp else 0.8.dp,
                color = if (selected) Color(0xFF60A5FA) else Color.White.copy(alpha = 0.25f),
                shape = RoundedCornerShape(6.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun SilverMetallicPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(17.dp),
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    // 3D recessed dark well around brushed-silver button
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0A1122))
            .padding(2.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF3F5FA),
                        Color(0xFFCFD5E2),
                        Color(0xFF9BA3B4),
                        Color(0xFF7B8396),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), Color(0xFF4A5368)),
                ),
                shape = shape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun CyberShotDPad(
    isVideoMode: Boolean,
    isRecording: Boolean,
    isCapturing: Boolean,
    enabled: Boolean,
    onTop: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onBottom: () -> Unit,
    onCenter: () -> Unit,
) {
    // Deep recessed outer well
    Box(
        modifier = Modifier
            .size(126.dp)
            .clip(CircleShape)
            .background(Color(0xFF091020))
            .border(1.dp, Color(0xFF4F72BA).copy(alpha = 0.4f), CircleShape)
            .padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Outer brushed-silver wheel with concentric lathe rings
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFDCE0EA),
                            Color(0xFF9AA2B3),
                            Color(0xFFF2F4F9),
                            Color(0xFF8C94A6),
                            Color(0xFFDCE0EA),
                        ),
                    ),
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.8f), Color(0xFF485166)),
                    ),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Concentric machined lathe rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = center
                for (frac in listOf(0.46f, 0.42f, 0.37f, 0.32f)) {
                    drawCircle(
                        color = Color(0xFF525A6E).copy(alpha = 0.16f),
                        radius = size.minDimension * frac,
                        center = c,
                        style = Stroke(width = 1f),
                    )
                }
            }

            // Top: DISP
            Text(
                text = "DISP",
                color = Color(0xFF1A202E),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .clickable(onClick = onTop),
            )
            // Left: Flash
            Icon(
                imageVector = Icons.Rounded.FlashOn,
                contentDescription = "Flash",
                tint = Color(0xFF1A202E),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp)
                    .size(16.dp)
                    .clickable(onClick = onLeft),
            )
            // Right: Timer
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = "Timer",
                tint = Color(0xFF1A202E),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
                    .size(16.dp)
                    .clickable(onClick = onRight),
            )
            // Bottom: Grid
            Icon(
                imageVector = Icons.Rounded.GridOn,
                contentDescription = "Grid",
                tint = Color(0xFF1A202E),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .size(15.dp)
                    .clickable(onClick = onBottom),
            )

            // Sunken inner ring groove + convex OK / Shutter button
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2B3242))
                    .padding(3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = when {
                                    isRecording -> listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
                                    isCapturing -> listOf(Color(0xFFFBBF24), Color(0xFFD97706))
                                    isVideoMode -> listOf(Color(0xFFF87171), Color(0xFFDC2626))
                                    else -> listOf(Color(0xFFF6F7FB), Color(0xFFC8CFDD), Color(0xFF9AA2B3))
                                },
                            ),
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = 0.85f), Color(0xFF4E576C)),
                            ),
                            shape = CircleShape,
                        )
                        .clickable(enabled = enabled, onClick = onCenter),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isRecording) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White),
                        )
                    } else {
                        Text(
                            text = if (isVideoMode) "REC" else "OK",
                            color = if (isVideoMode) Color.White else Color(0xFF1A202E),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.SansSerif,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopCameraBar(
    state: AagamCamUiState,
    onCycleFlash: () -> Unit,
    onCycleAspect: () -> Unit,
    onCycleBooth: () -> Unit,
    onToggleVideoMode: () -> Unit,
    onCycleTimer: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleMinimal: () -> Unit,
    onToggleTune: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { onToggleMinimal() },
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (state.isCapturing) Color(0xFFEF4444) else Color(0xFF4ADE80)),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (state.minimalMode) "AagamCam • MIN" else "AagamCam",
                color = if (state.minimalMode) Color(0xFF7DD3FC) else Color(0xFFE8EEF8),
                fontSize = 15.sp,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = Color(0xAA0C152B),
                border = BorderStroke(0.8.dp, Color(0xFF5679BD).copy(alpha = 0.5f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.clickable { onCycleAspect() },
            ) {
                Text(
                    text = state.aspectRatio.label,
                    color = Color(0xFFE8EEF8),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            Surface(
                color = if (state.boothMode == BoothMode.SINGLE) Color(0xAA0C152B) else Color(0xCC272734),
                border = BorderStroke(
                    0.8.dp,
                    if (state.boothMode == BoothMode.SINGLE) Color(0xFF5679BD).copy(alpha = 0.5f) else Color(0xFFFACC15),
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.clickable { onCycleBooth() },
            ) {
                Text(
                    text = state.boothMode.label,
                    color = if (state.boothMode == BoothMode.SINGLE) Color(0xFFB8C4DC) else Color(0xFFFACC15),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            Surface(
                color = when (state.captureMode) {
                    CaptureMode.PHOTO -> Color(0xAA0C152B)
                    CaptureMode.VIDEO -> Color(0xCC451215)
                    CaptureMode.LIVE -> Color(0xCC3B3010)
                },
                border = BorderStroke(
                    0.8.dp,
                    when (state.captureMode) {
                        CaptureMode.PHOTO -> Color(0xFF5679BD).copy(alpha = 0.5f)
                        CaptureMode.VIDEO -> Color(0xFFEF4444)
                        CaptureMode.LIVE -> Color(0xFFFACC15)
                    },
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.clickable { onToggleVideoMode() },
            ) {
                Text(
                    text = state.captureMode.label,
                    color = when (state.captureMode) {
                        CaptureMode.PHOTO -> Color(0xFFE8EEF8)
                        CaptureMode.VIDEO -> Color(0xFFFCA5A5)
                        CaptureMode.LIVE -> Color(0xFFFDE047)
                    },
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickControlsDrawer(
    state: AagamCamUiState,
    onExposureChange: (Float) -> Unit,
    onZoomChange: (Float) -> Unit,
    onCycleDateStamp: () -> Unit,
    onCyclePrintFrame: () -> Unit,
    onCycleLightLeak: () -> Unit,
    onToggleSound: () -> Unit,
) {
    Surface(
        color = Color(0xCC111115),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFF343642)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "EV ${"%.1f".format(state.exposureOffset)}",
                    color = Color(0xFFADEA4C),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "ZOOM ${"%.1f".format(state.zoomRatio)}x",
                    color = Color(0xFF38BDF8),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
            }
            // Ticked ruler marks under EV slider
            Box(modifier = Modifier.fillMaxWidth()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp),
                ) {
                    val ticks = 20
                    for (i in 0..ticks) {
                        val x = size.width * (i.toFloat() / ticks)
                        val tall = i % 5 == 0
                        drawLine(
                            color = Color.White.copy(alpha = if (tall) 0.45f else 0.2f),
                            start = Offset(x, if (tall) 0f else 4f),
                            end = Offset(x, size.height),
                            strokeWidth = if (tall) 2f else 1f,
                        )
                    }
                }
                Slider(
                    value = state.exposureOffset,
                    onValueChange = onExposureChange,
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFADEA4C),
                        activeTrackColor = Color(0xFFADEA4C),
                    ),
                )
            }
            Slider(
                value = state.zoomRatio,
                onValueChange = onZoomChange,
                valueRange = 1f..4f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF38BDF8),
                    activeTrackColor = Color(0xFF38BDF8),
                ),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ToggleChip(
                    label = "Date: ${state.filterSettings.dateStampStyle.label}",
                    active = state.filterSettings.dateStampStyle != DateStampStyle.OFF,
                    onClick = onCycleDateStamp,
                )
                ToggleChip(
                    label = "Frame: ${state.filterSettings.printFrameStyle.label}",
                    active = state.filterSettings.printFrameStyle != PrintFrameStyle.NONE,
                    onClick = onCyclePrintFrame,
                )
                ToggleChip(
                    label = "Leak: ${state.filterSettings.lightLeakStyle.label}",
                    active = state.filterSettings.lightLeakStyle != LightLeakStyle.NONE,
                    onClick = onCycleLightLeak,
                )
                ToggleChip(
                    label = if (state.soundEnabled) "Sound: ON" else "Sound: OFF",
                    active = state.soundEnabled,
                    onClick = onToggleSound,
                )
            }
        }
    }
}

@Composable
fun ToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) Color(0xFF272733) else Color(0xFF191920),
        border = BorderStroke(1.dp, if (active) Color(0xFFF59E0B) else Color(0xFF2D2D38)),
        modifier = Modifier.clickable { onClick() },
    ) {
        Text(
            text = label,
            color = if (active) Color(0xFFFBBF24) else Color(0xFFA1A1AA),
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun PermissionCard(
    onRequestPermission: () -> Unit,
    onOpenGalleryPicker: () -> Unit,
) {
    Surface(
        color = Color(0xFF16161C),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF2C2C36)),
        modifier = Modifier.padding(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Camera Permission Needed",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Allow camera access to shoot with Aagam Cam's CCD & film profiles, or import a photo from your gallery.",
                color = Color(0xFFA1A1AA),
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF38BDF8),
                    modifier = Modifier.clickable { onRequestPermission() },
                ) {
                    Text(
                        text = "Enable Camera",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF272730),
                    modifier = Modifier.clickable { onOpenGalleryPicker() },
                ) {
                    Text(
                        text = "Import Photo",
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy, mirror: Boolean): Bitmap {
    val raw = image.toBitmap()
    val rotation = image.imageInfo.rotationDegrees.toFloat()
    val matrix = Matrix().apply {
        if (rotation != 0f) postRotate(rotation)
        if (mirror) postScale(-1f, 1f)
    }
    if (matrix.isIdentity) return raw
    val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    if (transformed !== raw) raw.recycle()
    return transformed
}
