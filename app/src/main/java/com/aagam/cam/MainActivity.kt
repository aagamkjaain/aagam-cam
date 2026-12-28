package com.aagam.cam

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aagam.cam.ui.AagamCamViewModel
import com.aagam.cam.ui.AsciiArtScreen
import com.aagam.cam.ui.CameraScreen
import com.aagam.cam.ui.CollageScreen
import com.aagam.cam.ui.GalleryScreen
import com.aagam.cam.ui.PhotoEditorScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: AagamCamViewModel = viewModel()
            val state by viewModel.uiState.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }

            var hasCameraPermission by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.CAMERA,
                    ) == PackageManager.PERMISSION_GRANTED,
                )
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions(),
            ) { results ->
                hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.CAMERA,
                    ) == PackageManager.PERMISSION_GRANTED
            }

            val galleryPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia(),
            ) { uri ->
                if (uri != null) {
                    viewModel.openUriInEditor(uri)
                }
            }

            val lutPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                if (uri != null) {
                    viewModel.importCubeLut(uri)
                }
            }

            val collagePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
            ) { uris ->
                if (uris.isNotEmpty()) {
                    viewModel.openCollageWithUris(uris)
                }
            }

            val doubleExposurePicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia(),
            ) { uri ->
                if (uri != null) {
                    viewModel.setDoubleExposureUri(uri)
                }
            }

            LaunchedEffect(Unit) {
                if (!hasCameraPermission) {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.CAMERA,
                            Manifest.permission.RECORD_AUDIO,
                        ),
                    )
                }
            }

            LaunchedEffect(state.statusMessage) {
                val msg = state.statusMessage ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(msg)
                viewModel.clearStatusMessage()
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(snackbarHostState) },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when {
                        state.editorBitmap != null && state.showAsciiEditor -> {
                            AsciiArtScreen(
                                sourceBitmap = state.editorBitmap!!,
                                isSaving = state.isSaving,
                                onExportAscii = viewModel::exportAsciiBitmap,
                                onBack = viewModel::closeAsciiEditor,
                            )
                        }
                        state.editorBitmap != null -> {
                            PhotoEditorScreen(
                                state = state,
                                onPickDoubleExposure = {
                                    doubleExposurePicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                },
                                viewModel = viewModel,
                            )
                        }
                        state.showCollage -> {
                            CollageScreen(
                                bitmaps = state.collageBitmaps,
                                selectedProfile = state.selectedProfile,
                                filterSettings = state.filterSettings,
                                isSaving = state.isSaving,
                                onSelectProfile = viewModel::selectProfile,
                                onPickPhotos = {
                                    collagePicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                },
                                onExportCollage = viewModel::exportCollageBitmap,
                                onBack = viewModel::closeCollage,
                            )
                        }
                        state.showGallery -> {
                            GalleryScreen(
                                items = state.filmRoll,
                                onBack = viewModel::closeGallery,
                                onSelectPhoto = { item -> viewModel.openUriInEditor(item.uri) },
                                onImportFromSystem = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                },
                                onOpenCollage = {
                                    collagePicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                },
                            )
                        }
                        else -> {
                            CameraScreen(
                                state = state,
                                hasCameraPermission = hasCameraPermission,
                                onRequestPermission = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.CAMERA,
                                            Manifest.permission.RECORD_AUDIO,
                                        ),
                                    )
                                },
                                onOpenGalleryPicker = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                },
                                onOpenFilmRoll = viewModel::openGallery,
                                onImportLut = { lutPicker.launch(arrayOf("*/*")) },
                                viewModel = viewModel,
                            )
                        }
                    }
                }
            }
        }
    }
}
