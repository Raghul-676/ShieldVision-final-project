package com.shieldvision.pro.data.repository

import com.shieldvision.pro.data.model.LoginRequest
import com.shieldvision.pro.data.model.LoginResponse
import com.shieldvision.pro.data.remote.ShieldVisionApi
import com.shieldvision.pro.utils.Result
import com.shieldvision.pro.utils.SessionManager
import com.shieldvision.pro.utils.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: ShieldVisionApi,
    private val sessionManager: SessionManager
) {
    suspend fun login(username: String, password: String): Result<LoginResponse> {
        val result = safeApiCall { api.login(LoginRequest(username, password)) }
        if (result is Result.Success) {
            sessionManager.saveSession(
                token    = result.data.token,
                role     = result.data.role,
                username = username
            )
        }
        return result
    }

    suspend fun logout() {
        safeApiCall { api.logout() }
        sessionManager.clearSession()
    }
}
