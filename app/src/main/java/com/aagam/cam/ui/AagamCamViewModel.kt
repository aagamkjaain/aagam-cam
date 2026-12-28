package com.aagam.cam.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aagam.cam.model.AspectRatioOption
import com.aagam.cam.model.CameraProfile
import com.aagam.cam.model.CameraProfiles
import com.aagam.cam.model.DateStampStyle
import com.aagam.cam.model.FilterSettings
import com.aagam.cam.model.FlashModeOption
import com.aagam.cam.model.TimerOption
import com.aagam.cam.processing.FilmRollItem
import com.aagam.cam.processing.ImagePipeline
import com.aagam.cam.processing.MediaStoreSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AagamCamUiState(
    val selectedProfile: CameraProfile = CameraProfiles.all.first(),
    val filterSettings: FilterSettings = FilterSettings(
        grain = CameraProfiles.all.first().defaultGrain,
        vignette = CameraProfiles.all.first().defaultVignette,
        bloom = CameraProfiles.all.first().defaultBloom,
        chromaticAberration = CameraProfiles.all.first().defaultChromaticAberration,
    ),
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val flashMode: FlashModeOption = FlashModeOption.OFF,
    val timerOption: TimerOption = TimerOption.OFF,
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    val zoomRatio: Float = 1.0f,
    val exposureOffset: Float = 0.0f,
    val showGrid: Boolean = false,
    val showGallery: Boolean = false,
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

    fun selectProfile(profile: CameraProfile) {
        _uiState.update { state ->
            state.copy(
                selectedProfile = profile,
                filterSettings = state.filterSettings.copy(
                    grain = profile.defaultGrain,
                    vignette = profile.defaultVignette,
                    bloom = profile.defaultBloom,
                    chromaticAberration = profile.defaultChromaticAberration,
                ),
            )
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

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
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
        val delaySecs = _uiState.value.timerOption.seconds
        if (delaySecs <= 0) {
            _uiState.update { it.copy(isCapturing = true) }
            onReadyToCapture()
            return
        }

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            for (sec in delaySecs downTo 1) {
                _uiState.update { it.copy(countdownSeconds = sec) }
                delay(1000L)
            }
            _uiState.update { it.copy(countdownSeconds = 0, isCapturing = true) }
            onReadyToCapture()
        }
    }

    fun handleCapturedBitmap(rawBitmap: Bitmap) {
        val snapshot = _uiState.value
        viewModelScope.launch {
            val savedUri = withContext(Dispatchers.Default) {
                val processed = ImagePipeline.processBitmap(
                    source = rawBitmap,
                    profile = snapshot.selectedProfile,
                    settings = snapshot.filterSettings,
                    aspectRatio = snapshot.aspectRatio,
                )
                rawBitmap.recycle()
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
                    isCapturing = false,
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
        _uiState.update {
            it.copy(
                isCapturing = false,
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
            state.copy(editorBitmap = null)
        }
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
