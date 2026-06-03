package com.shieldvision.pro.data.repository

import com.shieldvision.pro.data.model.*
import com.shieldvision.pro.data.remote.ShieldVisionApi
import com.shieldvision.pro.utils.Result
import com.shieldvision.pro.utils.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CameraRepository @Inject constructor(private val api: ShieldVisionApi) {

    suspend fun getCameras()                          = safeApiCall { api.getCameras() }
    suspend fun getMyCameras()                         = safeApiCall { api.getMyCameras() }
    suspend fun getCamera(id: Int)                    = safeApiCall { api.getCamera(id) }
    suspend fun createCamera(req: CreateCameraRequest) = safeApiCall { api.createCamera(req) }
    suspend fun updateCamera(id: Int, req: UpdateCameraRequest) = safeApiCall { api.updateCamera(id, req) }
    suspend fun deleteCamera(id: Int)                 = safeApiCall { api.deleteCamera(id) }

    suspend fun getCameraUsers(id: Int)               = safeApiCall { api.getCameraUsers(id) }
    suspend fun assignUsers(id: Int, userIds: List<Int>) =
        safeApiCall { api.assignUsers(id, AssignUsersRequest(userIds)) }
    suspend fun removeUserFromCamera(cameraId: Int, userId: Int) =
        safeApiCall { api.removeUserFromCamera(cameraId, userId) }

    suspend fun setCameraModels(id: Int, models: List<String>) =
        safeApiCall { api.setCameraModels(id, SetModelsRequest(models)) }
    suspend fun removeCameraModel(id: Int, modelType: String) =
        safeApiCall { api.removeCameraModel(id, modelType) }

    suspend fun setRoi(id: Int, modelType: String, roi: List<Float>?) =
        safeApiCall { api.setRoi(id, RoiRequest(modelType, roi)) }

    suspend fun startStream(id: Int) = safeApiCall { api.startStream(id) }
    suspend fun stopStream(id: Int)  = safeApiCall { api.stopStream(id) }
}
