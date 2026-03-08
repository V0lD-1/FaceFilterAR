package com.app.facefitar.ui.camera

import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.lifecycle.ViewModel
import com.app.facefitar.data.model.Filter
import com.app.facefitar.data.repository.CameraRepository
import com.google.mlkit.vision.face.Face
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CameraViewModel(private val repository: CameraRepository = CameraRepository()) : ViewModel() {

    private val _filters = MutableStateFlow(repository.getAvailableFilters())
    val filters: StateFlow<List<Filter>> = _filters.asStateFlow()

    private val _selectedFilter = MutableStateFlow(_filters.value[0])
    val selectedFilter: StateFlow<Filter> = _selectedFilter.asStateFlow()

    private val _detectedFaces = MutableStateFlow<List<Face>>(emptyList())
    val detectedFaces: StateFlow<List<Face>> = _detectedFaces.asStateFlow()

    private val _imageRotation = MutableStateFlow(0)
    val imageRotation: StateFlow<Int> = _imageRotation.asStateFlow()

    private val _imageDimensions = MutableStateFlow(Pair(0, 0))
    val imageDimensions: StateFlow<Pair<Int, Int>> = _imageDimensions.asStateFlow()

    private val _captureState = MutableStateFlow<CaptureState>(CaptureState.Idle)
    val captureState: StateFlow<CaptureState> = _captureState.asStateFlow()

    private val _lastCapturedUri = MutableStateFlow<Uri?>(null)
    val lastCapturedUri: StateFlow<Uri?> = _lastCapturedUri.asStateFlow()

    private val _cameraSelector = MutableStateFlow(CameraSelector.DEFAULT_FRONT_CAMERA)
    val cameraSelector: StateFlow<CameraSelector> = _cameraSelector.asStateFlow()

    fun onFilterSelected(filter: Filter) {
        _selectedFilter.value = filter
    }

    fun onFacesDetected(faces: List<Face>, rotation: Int, width: Int, height: Int) {
        _detectedFaces.value = faces
        _imageRotation.value = rotation
        _imageDimensions.value = Pair(width, height)
    }

    fun toggleCamera() {
        _cameraSelector.value = if (_cameraSelector.value == CameraSelector.DEFAULT_FRONT_CAMERA) {
            CameraSelector.DEFAULT_BACK_CAMERA
        } else {
            CameraSelector.DEFAULT_FRONT_CAMERA
        }
    }

    fun onCaptureStarted() {
        _captureState.value = CaptureState.Capturing
    }

    fun onCaptureFinished(uri: Uri?) {
        if (uri != null) {
            _lastCapturedUri.value = uri
            _captureState.value = CaptureState.Success
        } else {
            _captureState.value = CaptureState.Error("Capture failed")
        }
    }

    fun resetCaptureState() {
        _captureState.value = CaptureState.Idle
    }
}

sealed class CaptureState {
    object Idle : CaptureState()
    object Capturing : CaptureState()
    object Success : CaptureState()
    data class Error(val message: String) : CaptureState()
}
