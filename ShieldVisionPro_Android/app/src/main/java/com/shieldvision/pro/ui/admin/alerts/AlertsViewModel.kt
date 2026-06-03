package com.shieldvision.pro.ui.admin.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shieldvision.pro.data.model.Alert
import com.shieldvision.pro.data.model.Camera
import com.shieldvision.pro.data.remote.SseManager
import com.shieldvision.pro.data.repository.AlertRepository
import com.shieldvision.pro.data.repository.CameraRepository
import com.shieldvision.pro.utils.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlertsUiState(
    val alerts: List<Alert>   = emptyList(),
    val cameras: List<Camera> = emptyList(),
    val isLoading: Boolean    = true,
    val error: String?        = null,
    val filterCameraId: Int?    = null,
    val filterAlertType: String? = null,
    val filterDateFrom: String?  = null,
    val filterDateTo: String?    = null
)

@HiltViewModel
class AlertsViewModel @Inject constructor(
    private val alertRepository: AlertRepository,
    private val cameraRepository: CameraRepository,
    private val sseManager: SseManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlertsUiState())
    val uiState: StateFlow<AlertsUiState> = _uiState

    init {
        loadCameras()
        loadAlerts()
        observeLiveAlerts()
    }

    private fun loadCameras() {
        viewModelScope.launch {
            val cameras = (cameraRepository.getCameras() as? Result.Success)?.data ?: emptyList()
            _uiState.update { it.copy(cameras = cameras) }
        }
    }

    fun loadAlerts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val s = _uiState.value
            when (val r = alertRepository.getAlerts(s.filterCameraId, s.filterAlertType, s.filterDateFrom, s.filterDateTo, 200)) {
                is Result.Success -> _uiState.update { it.copy(alerts = r.data, isLoading = false) }
                is Result.Error   -> _uiState.update { it.copy(error = r.message, isLoading = false) }
                else -> {}
            }
        }
    }

    fun applyFilters(cameraId: Int?, alertType: String?, dateFrom: String?, dateTo: String?) {
        _uiState.update { it.copy(filterCameraId = cameraId, filterAlertType = alertType, filterDateFrom = dateFrom, filterDateTo = dateTo) }
        loadAlerts()
    }

    fun clearFilters() {
        _uiState.update { it.copy(filterCameraId = null, filterAlertType = null, filterDateFrom = null, filterDateTo = null) }
        loadAlerts()
    }

    fun deleteAlert(id: Int) {
        viewModelScope.launch {
            alertRepository.deleteAlert(id)
            _uiState.update { it.copy(alerts = it.alerts.filter { a -> a.id != id }) }
        }
    }

    private fun observeLiveAlerts() {
        viewModelScope.launch {
            sseManager.observeAlerts()
                .catch { }
                .collect { sseAlert ->
                    val s = _uiState.value
                    // Only prepend if it matches active filters
                    val matchesCamera = s.filterCameraId == null || s.filterCameraId == sseAlert.cameraId
                    val matchesType   = s.filterAlertType == null || s.filterAlertType == sseAlert.alertType
                    if (!matchesCamera || !matchesType) return@collect

                    val newAlert = Alert(
                        id           = 0,
                        cameraId     = sseAlert.cameraId,
                        cameraName   = sseAlert.cameraName,
                        alertType    = sseAlert.alertType,
                        confidence   = sseAlert.confidence,
                        timestamp    = sseAlert.timestamp,
                        roiTriggered = false
                    )
                    _uiState.update { state ->
                        state.copy(alerts = (listOf(newAlert) + state.alerts).take(200))
                    }
                }
        }
    }
}
