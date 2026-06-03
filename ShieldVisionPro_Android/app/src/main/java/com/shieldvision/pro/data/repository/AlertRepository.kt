package com.shieldvision.pro.data.repository

import com.shieldvision.pro.data.remote.ShieldVisionApi
import com.shieldvision.pro.utils.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlertRepository @Inject constructor(private val api: ShieldVisionApi) {

    suspend fun getAlerts(
        cameraId: Int?   = null,
        alertType: String? = null,
        dateFrom: String?  = null,
        dateTo: String?    = null,
        limit: Int         = 100
    ) = safeApiCall { api.getAlerts(cameraId, alertType, dateFrom, dateTo, limit) }

    suspend fun deleteAlert(id: Int) = safeApiCall { api.deleteAlert(id) }
    suspend fun getAlertStats()      = safeApiCall { api.getAlertStats() }
    suspend fun getGpuStatus()       = safeApiCall { api.getGpuStatus() }
}
