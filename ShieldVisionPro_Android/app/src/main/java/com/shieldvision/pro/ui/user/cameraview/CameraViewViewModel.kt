package com.shieldvision.pro.ui.user.cameraview

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shieldvision.pro.data.model.Alert
import com.shieldvision.pro.data.model.Camera
import com.shieldvision.pro.data.model.SseAlert
import com.shieldvision.pro.data.remote.SseManager
import com.shieldvision.pro.data.repository.AlertRepository
import com.shieldvision.pro.data.repository.CameraRepository
import com.shieldvision.pro.utils.Result
import com.shieldvision.pro.utils.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CameraViewUiState(
    val camera: Camera?            = null,
    val isStreaming: Boolean       = false,
    val streamUrl: String          = "",
    val alerts: List<SseAlert>     = emptyList(),
    val isLoading: Boolean         = true,
    val error: String?             = null
)

@HiltViewModel
class CameraViewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val cameraRepository: CameraRepository,
    private val alertRepository: AlertRepository,
    private val sseManager: SseManager,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val cameraId: Int = checkNotNull(savedStateHandle.get<String>("cameraId")?.toIntOrNull()) { "Missing cameraId" }

    private val _uiState = MutableStateFlow(CameraViewUiState())
    val uiState: StateFlow<CameraViewUiState> = _uiState

    init {
        loadCamera()
        loadRecentAlerts()
        observeCameraAlerts()
    }

    private fun loadCamera() {
        viewModelScope.launch {
            when (val r = cameraRepository.getCamera(cameraId)) {
                is Result.Success -> {
                    val baseUrl = sessionManager.getBaseUrlBlocking() ?: "http://10.0.2.2:5001"
                    val token   = sessionManager.getTokenBlocking() ?: ""
                    _uiState.update {
                        it.copy(
                            camera      = r.data,
                            streamUrl   = "$baseUrl/api/cameras/$cameraId/feed?token=$token",
                            isStreaming  = true,
                            isLoading   = false
                        )
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message, isLoading = false) }
                else -> {}
            }
        }
    }

    private fun loadRecentAlerts() {
        viewModelScope.launch {
            val alerts = (alertRepository.getAlerts(cameraId = cameraId, limit = 40) as? Result.Success)?.data ?: emptyList()
            // Seed the unified list with DB alerts as SseAlert objects
            val seeded = alerts.map {
                SseAlert(
                    type       = "ALERT",
                    cameraId   = it.cameraId,
                    cameraName = it.cameraName,
                    alertType  = it.alertType,
                    confidence = it.confidence,
                    timestamp  = it.timestamp
                )
            }
            _uiState.update { it.copy(alerts = seeded) }
        }
    }

    fun startStream() {
        viewModelScope.launch {
            val result = cameraRepository.startStream(cameraId)
            android.util.Log.d("CameraView", "startStream result: $result")
            when (result) {
                is Result.Success -> _uiState.update { it.copy(isStreaming = true) }
                is Result.Error   -> _uiState.update { it.copy(error = "Failed to start stream: ${result.message}") }
                else -> {}
            }
        }
    }

    fun stopStream() {
        viewModelScope.launch {
            cameraRepository.stopStream(cameraId)
            _uiState.update { it.copy(isStreaming = false) }
        }
    }

    fun setRoi(modelType: String, roi: List<Float>?) {
        viewModelScope.launch {
            cameraRepository.setRoi(cameraId, modelType, roi)
        }
    }

    private fun observeCameraAlerts() {
        viewModelScope.launch {
            sseManager.observeAlerts(cameraId)
                .catch { }
                .collect { alert ->
                    _uiState.update { state ->
                        state.copy(alerts = (listOf(alert) + state.alerts).take(40))
                    }
                }
        }
    }

    fun clearError() { _uiState.update { it.copy(error = null) } }

    override fun onCleared() {
        super.onCleared()
    }
}
