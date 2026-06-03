package com.shieldvision.pro.data.repository

import com.shieldvision.pro.data.model.CreateUserRequest
import com.shieldvision.pro.data.remote.ShieldVisionApi
import com.shieldvision.pro.utils.safeApiCall
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(private val api: ShieldVisionApi) {

    suspend fun getUsers()                              = safeApiCall { api.getUsers() }
    suspend fun createUser(req: CreateUserRequest)      = safeApiCall { api.createUser(req) }
    suspend fun deleteUser(id: Int)                     = safeApiCall { api.deleteUser(id) }
    suspend fun toggleUser(id: Int)                     = safeApiCall { api.toggleUser(id) }

    suspend fun bulkImport(csvFile: File) = safeApiCall {
        val requestBody = csvFile.asRequestBody("text/csv".toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", csvFile.name, requestBody)
        api.bulkImportUsers(part)
    }
}
