package com.aagam.cam.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.res.ResourcesCompat
import com.aagam.cam.R
import org.json.JSONArray
import org.json.JSONObject
import androidx.camera.core.CameraSelector
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aagam.cam.model.AspectRatioOption
import com.aagam.cam.model.CameraProfile
import com.aagam.cam.model.CameraProfiles
import com.aagam.cam.model.DateStampStyle
import com.aagam.cam.model.FilterSettings
import com.aagam.cam.model.FlashModeOption
import com.aagam.cam.model.LightLeakStyle
import com.aagam.cam.model.PrintFrameStyle
import com.aagam.cam.model.TimerOption
import com.aagam.cam.processing.BoothMode
import com.aagam.cam.processing.CubeLut
import com.aagam.cam.processing.CubeLutParser
import com.aagam.cam.processing.FilmRollItem
import com.aagam.cam.processing.ImagePipeline
import com.aagam.cam.processing.MediaStoreSaver
import com.aagam.cam.processing.PhotoBoothStitcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CaptureMode(val label: String) {
    PHOTO("CAM"),
    VIDEO("REC"),
    LIVE("LIVE"),
}

data class SavedPreset(
    val id: String,
    val name: String,
    val profileId: String,
    val settings: FilterSettings,
)

data class AagamCamUiState(
    val selectedProfile: CameraProfile = CameraProfiles.all.first(),
    val filterSettings: FilterSettings = FilterSettings(
        grain = CameraProfiles.all.first().defaultGrain,
        vignette = CameraProfiles.all.first().defaultVignette,
        bloom = CameraProfiles.all.first().defaultBloom,
        chromaticAberration = CameraProfiles.all.first().defaultChromaticAberration,
    ),
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val captureMode: CaptureMode = CaptureMode.PHOTO,
    val isRecording: Boolean = false,
    val recordingSeconds: Long = 0L,
    val flashMode: FlashModeOption = FlashModeOption.OFF,
    val timerOption: TimerOption = TimerOption.OFF,
    val boothMode: BoothMode = BoothMode.SINGLE,
    val boothShotIndex: Int = 0,
    val minimalMode: Boolean = false,
    val importedLuts: List<CubeLut> = emptyList(),
    val selectedLut: CubeLut? = null,
    val savedPresets: List<SavedPreset> = emptyList(),
    val showAsciiEditor: Boolean = false,
    val doubleExposureBitmap: Bitmap? = null,
    val doubleExposureAlpha: Float = 0.55f,
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    val zoomRatio: Float = 1.0f,
    val exposureOffset: Float = 0.0f,
    val showGrid: Boolean = false,
    val soundEnabled: Boolean = true,
    val printAnimationEnabled: Boolean = true,
    val developingPreview: Bitmap? = null,
    val showGallery: Boolean = false,
    val showCollage: Boolean = false,
    val collageBitmaps: List<Bitmap> = emptyList(),
    val filmRoll: List<FilmRollItem> = emptyList(),
    val countdownSeconds: Int = 0,
    val isCapturing: Boolean = false,
    val isSaving: Boolean = false,
    val editorBitmap: Bitmap? = null,
    val lastSavedUri: Uri? = null,
    val statusMessage: String? = null,
)

class AagamCamViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AagamCamUiState())
    val uiState: StateFlow<AagamCamUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var recordingTimerJob: Job? = null
    private val pendingBoothFrames = mutableListOf<Bitmap>()
    private val prefs by lazy {
        getApplication<Application>().getSharedPreferences("aagam_cam_presets", Context.MODE_PRIVATE)
    }
    private val retroTypeface: Typeface? by lazy {
        runCatching { ResourcesCompat.getFont(getApplication(), R.font.martian_mono) }.getOrNull()
    }

    init {
        loadSavedPresets()
    }

    fun selectProfile(profile: CameraProfile) {
        _uiState.update { state ->
            state.copy(
                selectedProfile = profile,
                selectedLut = null,
                filterSettings = state.filterSettings.copy(
                    grain = profile.defaultGrain,
                    vignette = profile.defaultVignette,
                    bloom = profile.defaultBloom,
                    chromaticAberration = profile.defaultChromaticAberration,
                ),
            )
        }
    }

    fun selectLut(lut: CubeLut?) {
        _uiState.update { it.copy(selectedLut = lut) }
    }

    fun importCubeLut(uri: Uri) {
        viewModelScope.launch {
            val lut = withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                var name = "Custom LUT"
                app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) {
                        name = c.getString(idx) ?: name
                    }
                }
                CubeLutParser.parseFromUri(app, uri, name)
            }
            _uiState.update { state ->
                if (lut != null) {
                    state.copy(
                        importedLuts = state.importedLuts + lut,
                        selectedLut = lut,
                        statusMessage = "Imported LUT: ${lut.name}",
                    )
                } else {
                    state.copy(statusMessage = "Invalid .cube 3D LUT file")
                }
            }
        }
    }

    fun updateFilterSettings(transform: (FilterSettings) -> FilterSettings) {
        _uiState.update { it.copy(filterSettings = transform(it.filterSettings)) }
    }

    fun cycleDateStampStyle() {
        val values = DateStampStyle.entries
        _uiState.update { state ->
            val next = values[(values.indexOf(state.filterSettings.dateStampStyle) + 1) % values.size]
            state.copy(filterSettings = state.filterSettings.copy(dateStampStyle = next))
        }
    }

    fun cyclePrintFrameStyle() {
        val values = PrintFrameStyle.entries
        _uiState.update { state ->
            val next = values[(values.indexOf(state.filterSettings.printFrameStyle) + 1) % values.size]
            state.copy(filterSettings = state.filterSettings.copy(printFrameStyle = next))
        }
    }

    fun cycleLightLeakStyle() {
        val values = LightLeakStyle.entries
        _uiState.update { state ->
            val next = values[(values.indexOf(state.filterSettings.lightLeakStyle) + 1) % values.size]
            state.copy(filterSettings = state.filterSettings.copy(lightLeakStyle = next))
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun dismissDevelopingPreview() {
        _uiState.update { state ->
            state.developingPreview?.recycle()
            state.copy(developingPreview = null)
        }
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleMinimalMode() {
        _uiState.update { it.copy(minimalMode = !it.minimalMode) }
    }

    fun toggleCaptureMode() {
        if (_uiState.value.isRecording || _uiState.value.isCapturing) return
        _uiState.update { state ->
            val values = CaptureMode.entries
            val next = values[(values.indexOf(state.captureMode) + 1) % values.size]
            state.copy(
                captureMode = next,
                statusMessage = when (next) {
                    CaptureMode.PHOTO -> "Photo Mode"
                    CaptureMode.VIDEO -> "Camcorder Video Mode"
                    CaptureMode.LIVE -> "Live Photo Mode (2s motion + still)"
                },
            )
        }
    }

    fun onRecordingStarted() {
        recordingTimerJob?.cancel()
        _uiState.update { it.copy(isRecording = true, recordingSeconds = 0L) }
        recordingTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(recordingSeconds = it.recordingSeconds + 1L) }
            }
        }
    }

    fun onRecordingFinished(saved: Boolean, message: String? = null) {
        recordingTimerJob?.cancel()
        _uiState.update {
            it.copy(
                isRecording = false,
                recordingSeconds = 0L,
                statusMessage = message ?: if (saved) {
                    "Video saved to Movies/AagamCam"
                } else {
                    "Video recording failed"
                },
            )
        }
    }

    fun cycleBoothMode() {
        val values = BoothMode.entries
        _uiState.update { state ->
            val next = values[(values.indexOf(state.boothMode) + 1) % values.size]
            state.copy(
                boothMode = next,
                statusMessage = when (next) {
                    BoothMode.SINGLE -> "Single shot mode"
                    BoothMode.FOUR_GRID -> "4-shot burst: 2x2 Grid"
                    BoothMode.FOUR_STRIP -> "4-shot burst: 1x4 Strip"
                },
            )
        }
    }

    fun cycleAspectRatio() {
        val values = AspectRatioOption.entries
        _uiState.update { state ->
            val next = values[(values.indexOf(state.aspectRatio) + 1) % values.size]
            state.copy(aspectRatio = next)
        }
    }

    fun cycleFlashMode() {
        val values = FlashModeOption.entries
        _uiState.update { state ->
            val next = values[(values.indexOf(state.flashMode) + 1) % values.size]
            state.copy(flashMode = next)
        }
    }

    fun cycleTimer() {
        val values = TimerOption.entries
        _uiState.update { state ->
            val next = values[(values.indexOf(state.timerOption) + 1) % values.size]
            state.copy(timerOption = next)
        }
    }

    fun toggleCameraLens() {
        _uiState.update { state ->
            val next = if (state.lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
            state.copy(lensFacing = next, zoomRatio = 1.0f)
        }
    }

    fun setZoomRatio(zoom: Float) {
        _uiState.update { it.copy(zoomRatio = zoom.coerceIn(1f, 4f)) }
    }

    fun setExposureOffset(offset: Float) {
        _uiState.update { it.copy(exposureOffset = offset.coerceIn(-1f, 1f)) }
    }

    fun openGallery() {
        _uiState.update { it.copy(showGallery = true) }
        refreshFilmRoll()
    }

    fun closeGallery() {
        _uiState.update { it.copy(showGallery = false) }
    }

    fun openCollageWithUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                uris.take(4).mapNotNull { uri ->
                    MediaStoreSaver.loadOrientedBitmap(getApplication(), uri, maxDimension = 1200)
                }
            }
            _uiState.update { state ->
                state.collageBitmaps.forEach { it.recycle() }
                state.copy(
                    collageBitmaps = loaded,
                    showCollage = loaded.isNotEmpty(),
                    showGallery = false,
                )
            }
        }
    }

    fun closeCollage() {
        _uiState.update { state ->
            state.collageBitmaps.forEach { it.recycle() }
            state.copy(collageBitmaps = emptyList(), showCollage = false)
        }
    }

    fun exportCollageBitmap(collage: Bitmap) {
        val profileId = _uiState.value.selectedProfile.id
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val savedUri = withContext(Dispatchers.IO) {
                val uri = MediaStoreSaver.saveBitmap(
                    context = getApplication(),
                    bitmap = collage,
                    profileId = "${profileId}_collage",
                )
                collage.recycle()
                uri
            }
            _uiState.update {
                it.copy(
                    isSaving = false,
                    lastSavedUri = savedUri ?: it.lastSavedUri,
                    statusMessage = if (savedUri != null) {
                        "Collage saved to Pictures/AagamCam"
                    } else {
                        "Failed to save collage"
                    },
                )
            }
            if (savedUri != null) refreshFilmRoll()
        }
    }

    fun refreshFilmRoll() {
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) {
                MediaStoreSaver.listAagamCamPhotos(getApplication())
            }
            _uiState.update { it.copy(filmRoll = items) }
        }
    }

    fun triggerCapture(onReadyToCapture: () -> Unit) {
        if (_uiState.value.isCapturing || _uiState.value.countdownSeconds > 0) return
        pendingBoothFrames.forEach { it.recycle() }
        pendingBoothFrames.clear()

        val delaySecs = _uiState.value.timerOption.seconds
        if (delaySecs <= 0) {
            _uiState.update { it.copy(isCapturing = true, boothShotIndex = 1) }
            onReadyToCapture()
            return
        }

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            for (sec in delaySecs downTo 1) {
                _uiState.update { it.copy(countdownSeconds = sec) }
                delay(1000L)
            }
            _uiState.update { it.copy(countdownSeconds = 0, isCapturing = true, boothShotIndex = 1) }
            onReadyToCapture()
        }
    }

    fun handleCapturedBitmap(
        rawBitmap: Bitmap,
        onNeedNextBoothShot: () -> Unit,
    ) {
        val snapshot = _uiState.value
        val needed = snapshot.boothMode.shotCount

        if (needed > 1 && pendingBoothFrames.size + 1 < needed) {
            pendingBoothFrames.add(rawBitmap)
            val nextIdx = pendingBoothFrames.size + 1
            _uiState.update { it.copy(boothShotIndex = nextIdx) }
            viewModelScope.launch {
                delay(650L)
                onNeedNextBoothShot()
            }
            return
        }

        pendingBoothFrames.add(rawBitmap)
        val framesToProcess = pendingBoothFrames.toList()
        pendingBoothFrames.clear()

        viewModelScope.launch {
            var previewCopy: Bitmap? = null
            val savedUri = withContext(Dispatchers.Default) {
                val processedFrames = framesToProcess.map { frame ->
                    val processed = ImagePipeline.processBitmap(
                        source = frame,
                        profile = snapshot.selectedProfile,
                        settings = snapshot.filterSettings,
                        aspectRatio = snapshot.aspectRatio,
                        customLut = snapshot.selectedLut,
                        stampTypeface = retroTypeface,
                        maxDimension = if (framesToProcess.size > 1) 1200 else 2400,
                    )
                    frame.recycle()
                    processed
                }

                val finalBitmap = if (processedFrames.size > 1) {
                    val stitched = PhotoBoothStitcher.stitch(processedFrames, snapshot.boothMode)
                    processedFrames.forEach { it.recycle() }
                    stitched
                } else {
                    processedFrames.first()
                }

                if (snapshot.printAnimationEnabled) {
                    previewCopy = ImagePipeline.scaleDownIfNeeded(finalBitmap, 720)
                    if (previewCopy === finalBitmap) {
                        previewCopy = finalBitmap.copy(Bitmap.Config.ARGB_8888, false)
                    }
                }

                val uri = MediaStoreSaver.saveBitmap(
                    context = getApplication(),
                    bitmap = finalBitmap,
                    profileId = snapshot.selectedProfile.id,
                )
                finalBitmap.recycle()
                uri
            }
            _uiState.update {
                it.developingPreview?.recycle()
                it.copy(
                    isCapturing = false,
                    boothShotIndex = 0,
                    developingPreview = if (savedUri != null) previewCopy else null,
                    lastSavedUri = savedUri ?: it.lastSavedUri,
                    statusMessage = if (savedUri != null) {
                        "Saved to Pictures/AagamCam"
                    } else {
                        "Failed to save photo"
                    },
                )
            }
            if (savedUri != null) refreshFilmRoll()
        }
    }

    fun onCaptureFailed(message: String) {
        pendingBoothFrames.forEach { it.recycle() }
        pendingBoothFrames.clear()
        _uiState.update {
            it.copy(
                isCapturing = false,
                boothShotIndex = 0,
                countdownSeconds = 0,
                statusMessage = message,
            )
        }
    }

    fun openUriInEditor(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                MediaStoreSaver.loadOrientedBitmap(getApplication(), uri, maxDimension = 1800)
            }
            _uiState.update {
                if (bitmap != null) {
                    it.copy(editorBitmap = bitmap, showGallery = false)
                } else {
                    it.copy(statusMessage = "Unable to load selected photo")
                }
            }
        }
    }

    fun closeEditor() {
        _uiState.update { state ->
            state.editorBitmap?.recycle()
            state.doubleExposureBitmap?.recycle()
            state.copy(
                editorBitmap = null,
                doubleExposureBitmap = null,
                showAsciiEditor = false,
            )
        }
    }

    fun setDoubleExposureUri(uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                MediaStoreSaver.loadOrientedBitmap(getApplication(), uri, maxDimension = 1400)
            }
            _uiState.update { state ->
                state.doubleExposureBitmap?.recycle()
                if (bmp != null) {
                    state.copy(
                        doubleExposureBitmap = bmp,
                        statusMessage = "Double exposure layer added",
                    )
                } else {
                    state.copy(statusMessage = "Unable to load overlay photo")
                }
            }
        }
    }

    fun clearDoubleExposure() {
        _uiState.update { state ->
            state.doubleExposureBitmap?.recycle()
            state.copy(doubleExposureBitmap = null)
        }
    }

    fun setDoubleExposureAlpha(alpha: Float) {
        _uiState.update { it.copy(doubleExposureAlpha = alpha.coerceIn(0f, 1f)) }
    }

    fun openAsciiEditor() {
        _uiState.update { it.copy(showAsciiEditor = true) }
    }

    fun closeAsciiEditor() {
        _uiState.update { it.copy(showAsciiEditor = false) }
    }

    fun exportAsciiBitmap(asciiBitmap: Bitmap) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val savedUri = withContext(Dispatchers.IO) {
                val uri = MediaStoreSaver.saveBitmap(
                    context = getApplication(),
                    bitmap = asciiBitmap,
                    profileId = "ascii",
                )
                asciiBitmap.recycle()
                uri
            }
            _uiState.update {
                it.copy(
                    isSaving = false,
                    lastSavedUri = savedUri ?: it.lastSavedUri,
                    statusMessage = if (savedUri != null) {
                        "ASCII art saved to Pictures/AagamCam"
                    } else {
                        "Failed to save ASCII art"
                    },
                )
            }
            if (savedUri != null) refreshFilmRoll()
        }
    }

    fun saveCurrentAsPreset() {
        val state = _uiState.value
        val idx = state.savedPresets.size + 1
        val preset = SavedPreset(
            id = "preset_${System.currentTimeMillis()}",
            name = "${state.selectedProfile.name} #$idx",
            profileId = state.selectedProfile.id,
            settings = state.filterSettings,
        )
        val updated = state.savedPresets + preset
        persistPresets(updated)
        _uiState.update {
            it.copy(
                savedPresets = updated,
                statusMessage = "Saved preset: ${preset.name}",
            )
        }
    }

    fun applyPreset(preset: SavedPreset) {
        val profile = CameraProfiles.all.find { it.id == preset.profileId } ?: CameraProfiles.all.first()
        _uiState.update {
            it.copy(
                selectedProfile = profile,
                selectedLut = null,
                filterSettings = preset.settings,
                statusMessage = "Applied ${preset.name}",
            )
        }
    }

    private fun loadSavedPresets() {
        val raw = prefs.getString("presets_json", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        SavedPreset(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            profileId = obj.getString("profileId"),
                            settings = FilterSettings(
                                intensity = obj.optDouble("intensity", 1.0).toFloat(),
                                grain = obj.optDouble("grain", 0.25).toFloat(),
                                warmth = obj.optDouble("warmth", 0.0).toFloat(),
                                vignette = obj.optDouble("vignette", 0.28).toFloat(),
                                bloom = obj.optDouble("bloom", 0.20).toFloat(),
                                chromaticAberration = obj.optDouble("chroma", 0.15).toFloat(),
                                dateStampStyle = DateStampStyle.entries.getOrElse(
                                    obj.optInt("dateStamp", 1),
                                ) { DateStampStyle.CLASSIC_LCD },
                                printFrameStyle = PrintFrameStyle.entries.getOrElse(
                                    obj.optInt("frame", 0),
                                ) { PrintFrameStyle.NONE },
                            ),
                        ),
                    )
                }
            }
            _uiState.update { it.copy(savedPresets = list) }
        }
    }

    private fun persistPresets(presets: List<SavedPreset>) {
        val arr = JSONArray()
        presets.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("profileId", p.profileId)
                    put("intensity", p.settings.intensity.toDouble())
                    put("grain", p.settings.grain.toDouble())
                    put("warmth", p.settings.warmth.toDouble())
                    put("vignette", p.settings.vignette.toDouble())
                    put("bloom", p.settings.bloom.toDouble())
                    put("chroma", p.settings.chromaticAberration.toDouble())
                    put("dateStamp", p.settings.dateStampStyle.ordinal)
                    put("frame", p.settings.printFrameStyle.ordinal)
                },
            )
        }
        prefs.edit().putString("presets_json", arr.toString()).apply()
    }

    fun exportEditedPhoto() {
        val snapshot = _uiState.value
        val source = snapshot.editorBitmap ?: return
        if (snapshot.isSaving) return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val savedUri = withContext(Dispatchers.Default) {
                val processed = ImagePipeline.processBitmap(
                    source = source,
                    profile = snapshot.selectedProfile,
                    settings = snapshot.filterSettings,
                    aspectRatio = null,
                    customLut = snapshot.selectedLut,
                    doubleExposureOverlay = snapshot.doubleExposureBitmap,
                    doubleExposureAlpha = snapshot.doubleExposureAlpha,
                    stampTypeface = retroTypeface,
                    maxDimension = 2400,
                )
                val uri = MediaStoreSaver.saveBitmap(
                    context = getApplication(),
                    bitmap = processed,
                    profileId = snapshot.selectedProfile.id,
                )
                processed.recycle()
                uri
            }
            _uiState.update {
                it.copy(
                    isSaving = false,
                    lastSavedUri = savedUri ?: it.lastSavedUri,
                    statusMessage = if (savedUri != null) {
                        "Edited photo saved to Pictures/AagamCam"
                    } else {
                        "Export failed"
                    },
                )
            }
            if (savedUri != null) refreshFilmRoll()
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
