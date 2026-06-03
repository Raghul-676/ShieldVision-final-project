package com.shieldvision.pro.ui.admin.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shieldvision.pro.data.model.CreateUserRequest
import com.shieldvision.pro.data.model.User
import com.shieldvision.pro.data.repository.UserRepository
import com.shieldvision.pro.utils.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class UsersUiState(
    val users: List<User>   = emptyList(),
    val isLoading: Boolean  = true,
    val error: String?      = null,
    val successMsg: String? = null
)

@HiltViewModel
class UsersViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsersUiState())
    val uiState: StateFlow<UsersUiState> = _uiState

    init { loadUsers() }

    fun loadUsers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val r = userRepository.getUsers()) {
                is Result.Success -> _uiState.update { it.copy(users = r.data, isLoading = false) }
                is Result.Error   -> _uiState.update { it.copy(error = r.message, isLoading = false) }
                else -> {}
            }
        }
    }

    fun createUser(username: String, email: String, password: String) {
        viewModelScope.launch {
            when (val r = userRepository.createUser(CreateUserRequest(username, email, password))) {
                is Result.Success -> { loadUsers(); _uiState.update { it.copy(successMsg = "User created") } }
                is Result.Error   -> _uiState.update { it.copy(error = r.message) }
                else -> {}
            }
        }
    }

    fun deleteUser(id: Int) {
        viewModelScope.launch {
            when (val r = userRepository.deleteUser(id)) {
                is Result.Success -> { loadUsers(); _uiState.update { it.copy(successMsg = "User deleted") } }
                is Result.Error   -> _uiState.update { it.copy(error = r.message) }
                else -> {}
            }
        }
    }

    fun toggleUser(id: Int) {
        viewModelScope.launch {
            when (val r = userRepository.toggleUser(id)) {
                is Result.Success -> loadUsers()
                is Result.Error   -> _uiState.update { it.copy(error = r.message) }
                else -> {}
            }
        }
    }

    fun bulkImport(csvFile: File) {
        viewModelScope.launch {
            when (val r = userRepository.bulkImport(csvFile)) {
                is Result.Success -> {
                    loadUsers()
                    _uiState.update { it.copy(successMsg = "Created: ${r.data.created.size}, Skipped: ${r.data.skipped.size}") }
                }
                is Result.Error -> _uiState.update { it.copy(error = r.message) }
                else -> {}
            }
        }
    }

    fun clearMessages() { _uiState.update { it.copy(error = null, successMsg = null) } }
}
