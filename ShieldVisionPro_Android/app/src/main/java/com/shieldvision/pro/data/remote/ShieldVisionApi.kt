package com.shieldvision.pro.data.remote

import com.shieldvision.pro.data.model.*
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

interface ShieldVisionApi {

    // ── Auth ──────────────────────────────────────────────────────────────────

    @POST("api/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/logout")
    suspend fun logout(): Response<StatusResponse>

    // ── Users ─────────────────────────────────────────────────────────────────

    @GET("api/users")
    suspend fun getUsers(): Response<List<User>>

    @POST("api/users")
    suspend fun createUser(@Body request: CreateUserRequest): Response<User>

    @DELETE("api/users/{id}")
    suspend fun deleteUser(@Path("id") id: Int): Response<StatusResponse>

    @POST("api/users/{id}/toggle")
    suspend fun toggleUser(@Path("id") id: Int): Response<ToggleUserResponse>

    @Multipart
    @POST("api/users/bulk")
    suspend fun bulkImportUsers(@Part file: MultipartBody.Part): Response<BulkImportResponse>

    // ── Cameras ───────────────────────────────────────────────────────────────

    @GET("api/cameras")
    suspend fun getCameras(): Response<List<Camera>>

    @GET("api/cameras/my")
    suspend fun getMyCameras(): Response<List<Camera>>

    @GET("api/cameras/{id}")
    suspend fun getCamera(@Path("id") id: Int): Response<Camera>

    @POST("api/cameras")
    suspend fun createCamera(@Body request: CreateCameraRequest): Response<Camera>

    @PUT("api/cameras/{id}")
    suspend fun updateCamera(
        @Path("id") id: Int,
        @Body request: UpdateCameraRequest
    ): Response<Camera>

    @DELETE("api/cameras/{id}")
    suspend fun deleteCamera(@Path("id") id: Int): Response<StatusResponse>

    @GET("api/cameras/{id}/users")
    suspend fun getCameraUsers(@Path("id") id: Int): Response<List<CameraUser>>

    @PUT("api/cameras/{id}/users")
    suspend fun assignUsers(
        @Path("id") id: Int,
        @Body request: AssignUsersRequest
    ): Response<AssignUsersResponse>

    @DELETE("api/cameras/{id}/users/{uid}")
    suspend fun removeUserFromCamera(
        @Path("id") id: Int,
        @Path("uid") uid: Int
    ): Response<StatusResponse>

    @PUT("api/cameras/{id}/models")
    suspend fun setCameraModels(
        @Path("id") id: Int,
        @Body request: SetModelsRequest
    ): Response<Unit>

    @DELETE("api/cameras/{id}/models/{modelType}")
    suspend fun removeCameraModel(
        @Path("id") id: Int,
        @Path("modelType") modelType: String
    ): Response<StatusResponse>

    @POST("api/cameras/{id}/roi")
    suspend fun setRoi(
        @Path("id") id: Int,
        @Body request: RoiRequest
    ): Response<StatusResponse>

    @POST("api/cameras/{id}/stream/start")
    suspend fun startStream(@Path("id") id: Int): Response<StreamStatusResponse>

    @POST("api/cameras/{id}/stream/stop")
    suspend fun stopStream(@Path("id") id: Int): Response<StreamStatusResponse>

    // ── Alerts ────────────────────────────────────────────────────────────────

    @GET("api/alerts")
    suspend fun getAlerts(
        @Query("camera_id") cameraId: Int? = null,
        @Query("alert_type") alertType: String? = null,
        @Query("date_from") dateFrom: String? = null,
        @Query("date_to") dateTo: String? = null,
        @Query("limit") limit: Int = 100
    ): Response<List<Alert>>

    @DELETE("api/alerts/{id}")
    suspend fun deleteAlert(@Path("id") id: Int): Response<StatusResponse>

    @GET("api/alerts/stats")
    suspend fun getAlertStats(): Response<Map<String, Int>>

    // ── GPU ───────────────────────────────────────────────────────────────────

    @GET("api/gpu/status")
    suspend fun getGpuStatus(): Response<GpuStatus>
}
