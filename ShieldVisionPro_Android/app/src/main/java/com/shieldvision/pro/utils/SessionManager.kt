package com.shieldvision.pro.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "session")

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val KEY_TOKEN    = stringPreferencesKey("jwt_token")
        val KEY_ROLE     = stringPreferencesKey("role")
        val KEY_USERNAME = stringPreferencesKey("username")
        val KEY_BASE_URL = stringPreferencesKey("base_url")
    }

    // In-memory cache so AuthInterceptor never blocks or misses the token
    @Volatile private var cachedToken: String?   = null
    @Volatile private var cachedRole: String?    = null
    @Volatile private var cachedBaseUrl: String? = null

    init {
        // Pre-load cache from DataStore on creation (runs on Hilt singleton init)
        runBlocking {
            cachedToken   = context.dataStore.data.first()[KEY_TOKEN]
            cachedRole    = context.dataStore.data.first()[KEY_ROLE]
            cachedBaseUrl = context.dataStore.data.first()[KEY_BASE_URL]
        }
    }

    val token: Flow<String?>    = context.dataStore.data.map { it[KEY_TOKEN] }
    val role: Flow<String?>     = context.dataStore.data.map { it[KEY_ROLE] }
    val username: Flow<String?> = context.dataStore.data.map { it[KEY_USERNAME] }
    val baseUrl: Flow<String?>  = context.dataStore.data.map { it[KEY_BASE_URL] }

    suspend fun saveSession(token: String, role: String, username: String) {
        cachedToken = token
        cachedRole  = role
        context.dataStore.edit {
            it[KEY_TOKEN]    = token
            it[KEY_ROLE]     = role
            it[KEY_USERNAME] = username
        }
    }

    suspend fun saveBaseUrl(url: String) {
        cachedBaseUrl = url.trimEnd('/')
        context.dataStore.edit { it[KEY_BASE_URL] = url.trimEnd('/') }
    }

    suspend fun clearSession() {
        cachedToken   = null
        cachedRole    = null
        context.dataStore.edit { it.clear() }
    }

    fun getTokenBlocking(): String?   = cachedToken
    fun getRoleBlocking(): String?    = cachedRole
    fun getBaseUrlBlocking(): String? = cachedBaseUrl
    fun isLoggedIn(): Boolean         = !cachedToken.isNullOrBlank()
}
