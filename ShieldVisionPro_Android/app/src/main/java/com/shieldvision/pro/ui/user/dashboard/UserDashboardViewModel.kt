package com.shieldvision.pro.ui.user.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shieldvision.pro.data.model.Alert
import com.shieldvision.pro.data.model.Camera
import com.shieldvision.pro.data.model.SseAlert
import com.shieldvision.pro.data.remote.SseManager
import com.shieldvision.pro.data.repository.AlertRepository
import com.shieldvision.pro.data.repository.CameraRepository
import com.shieldvision.pro.utils.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserDashboardUiState(
    val cameras: List<Camera>      = emptyList(),
    val alerts: List<Alert>        = emptyList(),
    val liveAlerts: List<SseAlert> = emptyList(),
    val isLoading: Boolean         = true
)

@HiltViewModel
class UserDashboardViewModel @Inject constructor(
    private val cameraRepository: CameraRepository,
    private val alertRepository: AlertRepository,
    private val sseManager: SseManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(UserDashboardUiState())
    val uiState: StateFlow<UserDashboardUiState> = _uiState

    init {
        loadData()
        observeLiveAlerts()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val cameras = (cameraRepository.getMyCameras() as? Result.Success)?.data ?: emptyList()
            val alerts  = (alertRepository.getAlerts(limit = 50) as? Result.Success)?.data ?: emptyList()
            _uiState.update { it.copy(cameras = cameras, alerts = alerts, isLoading = false) }
        }
    }

    private fun observeLiveAlerts() {
        viewModelScope.launch {
            sseManager.observeAlerts()
                .catch { }
                .collect { alert ->
                    val newAlert = Alert(
                        id = 0, cameraId = alert.cameraId, cameraName = alert.cameraName,
                        alertType = alert.alertType, confidence = alert.confidence,
                        timestamp = alert.timestamp, roiTriggered = false
                    )
                    _uiState.update { state ->
                        state.copy(alerts = (listOf(newAlert) + state.alerts).take(50))
                    }
                }
        }
    }
}
