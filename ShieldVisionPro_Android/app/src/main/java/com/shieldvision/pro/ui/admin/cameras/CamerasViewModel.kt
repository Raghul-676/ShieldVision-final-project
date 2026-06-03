package com.shieldvision.pro.ui.admin.cameras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shieldvision.pro.data.model.*
import com.shieldvision.pro.data.repository.CameraRepository
import com.shieldvision.pro.data.repository.UserRepository
import com.shieldvision.pro.utils.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CamerasUiState(
    val cameras: List<Camera>   = emptyList(),
    val allUsers: List<User>    = emptyList(),
    val isLoading: Boolean      = true,
    val error: String?          = null,
    val successMsg: String?     = null
)

@HiltViewModel
class CamerasViewModel @Inject constructor(
    private val cameraRepository: CameraRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CamerasUiState())
    val uiState: StateFlow<CamerasUiState> = _uiState

    init { loadAll() }

    fun loadAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val cameras = (cameraRepository.getCameras() as? Result.Success)?.data ?: emptyList()
            val users   = (userRepository.getUsers()    as? Result.Success)?.data ?: emptyList()
            _uiState.update { it.copy(cameras = cameras, allUsers = users, isLoading = false) }
        }
    }

    fun addCamera(name: String, rtspUrl: String, location: String, models: List<String>) {
        viewModelScope.launch {
            val req = CreateCameraRequest(name, rtspUrl, location, models)
            when (val r = cameraRepository.createCamera(req)) {
                is Result.Success -> { loadAll(); _uiState.update { it.copy(successMsg = "Camera added") } }
                is Result.Error   -> _uiState.update { it.copy(error = r.message) }
                else -> {}
            }
        }
    }

    fun updateCamera(id: Int, name: String, rtspUrl: String, location: String, isActive: Boolean, models: List<String>) {
        viewModelScope.launch {
            val req = UpdateCameraRequest(name, rtspUrl, location, isActive, models)
            when (val r = cameraRepository.updateCamera(id, req)) {
                is Result.Success -> { loadAll(); _uiState.update { it.copy(successMsg = "Camera updated") } }
                is Result.Error   -> _uiState.update { it.copy(error = r.message) }
                else -> {}
            }
        }
    }

    fun deleteCamera(id: Int) {
        viewModelScope.launch {
            when (val r = cameraRepository.deleteCamera(id)) {
                is Result.Success -> { loadAll(); _uiState.update { it.copy(successMsg = "Camera deleted") } }
                is Result.Error   -> _uiState.update { it.copy(error = r.message) }
                else -> {}
            }
        }
    }

    fun assignUsers(cameraId: Int, userIds: List<Int>) {
        viewModelScope.launch {
            when (val r = cameraRepository.assignUsers(cameraId, userIds)) {
                is Result.Success -> _uiState.update { it.copy(successMsg = "Users assigned") }
                is Result.Error   -> _uiState.update { it.copy(error = r.message) }
                else -> {}
            }
        }
    }

    suspend fun getCameraUsers(cameraId: Int): List<CameraUser> =
        (cameraRepository.getCameraUsers(cameraId) as? Result.Success)?.data ?: emptyList()

    fun clearMessages() { _uiState.update { it.copy(error = null, successMsg = null) } }
}
