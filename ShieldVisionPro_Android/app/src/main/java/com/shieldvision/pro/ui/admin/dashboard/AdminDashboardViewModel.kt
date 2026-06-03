package com.shieldvision.pro.ui.admin.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shieldvision.pro.data.model.Alert
import com.shieldvision.pro.data.remote.SseManager
import com.shieldvision.pro.data.repository.AlertRepository
import com.shieldvision.pro.data.repository.CameraRepository
import com.shieldvision.pro.data.repository.UserRepository
import com.shieldvision.pro.utils.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardStats(
    val totalCameras: Int = 0,
    val totalUsers: Int   = 0,
    val totalAlerts: Int  = 0,
    val intrusion: Int    = 0,
    val fire: Int         = 0,
    val violence: Int     = 0
)

data class AdminDashboardUiState(
    val stats: DashboardStats     = DashboardStats(),
    val alerts: List<Alert>       = emptyList(),
    val isLoading: Boolean        = true,
    val error: String?            = null
)

@HiltViewModel
class AdminDashboardViewModel @Inject constructor(
    private val cameraRepository: CameraRepository,
    private val userRepository: UserRepository,
    private val alertRepository: AlertRepository,
    private val sseManager: SseManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState

    init {
        loadDashboard()
        observeLiveAlerts()
    }

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val cameras = (cameraRepository.getCameras() as? Result.Success)?.data ?: emptyList()
            val users   = (userRepository.getUsers()   as? Result.Success)?.data ?: emptyList()
            val alerts  = (alertRepository.getAlerts(limit = 30) as? Result.Success)?.data ?: emptyList()
            val stats   = (alertRepository.getAlertStats() as? Result.Success)?.data ?: emptyMap()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    alerts    = alerts,
                    stats     = DashboardStats(
                        totalCameras = cameras.size,
                        totalUsers   = users.size,
                        totalAlerts  = alerts.size,
                        intrusion    = stats["intrusion"] ?: 0,
                        fire         = stats["fire"] ?: 0,
                        violence     = stats["violence"] ?: 0
                    )
                )
            }
        }
    }

    private fun observeLiveAlerts() {
        viewModelScope.launch {
            sseManager.observeAlerts()
                .catch { }
                .collect { sseAlert ->
                    val newAlert = Alert(
                        id = 0, cameraId = sseAlert.cameraId, cameraName = sseAlert.cameraName,
                        alertType = sseAlert.alertType, confidence = sseAlert.confidence,
                        timestamp = sseAlert.timestamp, roiTriggered = false
                    )
                    _uiState.update { state ->
                        state.copy(alerts = (listOf(newAlert) + state.alerts).take(30))
                    }
                }
        }
    }
}
