package com.shieldvision.pro.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shieldvision.pro.data.repository.AuthRepository
import com.shieldvision.pro.utils.Result
import com.shieldvision.pro.utils.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val isLoading: Boolean  = false,
    val error: String?      = null,
    val navigateTo: String? = null,
    val urlSaved: Boolean   = false
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Username and password required")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            when (val result = authRepository.login(username, password)) {
                is Result.Success -> {
                    val dest = if (result.data.role == "admin") "admin" else "user"
                    _uiState.value = _uiState.value.copy(isLoading = false, navigateTo = dest)
                }
                is Result.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false, error = result.message
                )
                else -> {}
            }
        }
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }

    fun getSavedUrl(): String =
        sessionManager.getBaseUrlBlocking() ?: "http://10.0.2.2:5001"

    fun saveBaseUrl(url: String) {
        viewModelScope.launch {
            sessionManager.saveBaseUrl(url.trimEnd('/'))
            _uiState.value = _uiState.value.copy(urlSaved = true)
        }
    }

    fun clearError() { _uiState.value = _uiState.value.copy(error = null) }
}
