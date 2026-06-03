package com.shieldvision.pro.data.model

import com.google.gson.annotations.SerializedName

// ── Auth ──────────────────────────────────────────────────────────────────────

data class LoginRequest(
    val username: String,
    val password: String
)

data class LoginResponse(
    val role: String,
    val redirect: String,
    val token: String,
    @SerializedName("expires_in") val expiresIn: Int
)

// ── User ──────────────────────────────────────────────────────────────────────

data class User(
    val id: Int,
    val username: String,
    val email: String,
    val role: String,
    @SerializedName("is_active") val isActive: Boolean,
    @SerializedName("created_at") val createdAt: String
)

data class CreateUserRequest(
    val username: String,
    val email: String,
    val password: String
)

data class ToggleUserResponse(
    @SerializedName("is_active") val isActive: Boolean
)

data class BulkImportResponse(
    val created: List<String>,
    val skipped: List<String>
)

// ── Camera ────────────────────────────────────────────────────────────────────

data class Camera(
    val id: Int,
    val name: String,
    @SerializedName("rtsp_url") val rtspUrl: String,
    val location: String,
    @SerializedName("is_active") val isActive: Boolean,
    val models: List<CameraModel>,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("created_by") val createdBy: Int?
)

data class CameraModel(
    @SerializedName("model_type") val modelType: String,
    val roi: List<Float>?,
    @SerializedName("is_enabled") val isEnabled: Boolean
)

data class CreateCameraRequest(
    val name: String,
    @SerializedName("rtsp_url") val rtspUrl: String,
    val location: String,
    val models: List<String>
)

data class UpdateCameraRequest(
    val name: String,
    @SerializedName("rtsp_url") val rtspUrl: String,
    val location: String,
    @SerializedName("is_active") val isActive: Boolean,
    val models: List<String>
)

data class AssignUsersRequest(
    @SerializedName("user_ids") val userIds: List<Int>
)

data class AssignUsersResponse(
    @SerializedName("camera_id") val cameraId: Int,
    val assigned: List<Int>,
    val skipped: List<Int>
)

data class CameraUser(
    @SerializedName("user_id") val userId: Int,
    val username: String,
    val email: String,
    @SerializedName("is_active") val isActive: Boolean,
    @SerializedName("assigned_at") val assignedAt: String
)

data class SetModelsRequest(
    val models: List<String>
)

data class RoiRequest(
    @SerializedName("model_type") val modelType: String,
    val roi: List<Float>?
)

data class StreamStatusResponse(
    val status: String,
    @SerializedName("camera_id") val cameraId: Int
)

// ── Alert ─────────────────────────────────────────────────────────────────────

data class Alert(
    val id: Int,
    @SerializedName("camera_id") val cameraId: Int,
    @SerializedName("camera_name") val cameraName: String,
    @SerializedName("alert_type") val alertType: String,
    val confidence: Float?,
    val timestamp: String,
    @SerializedName("roi_triggered") val roiTriggered: Boolean
)

data class AlertStats(
    val intrusion: Int = 0,
    val fire: Int = 0,
    val violence: Int = 0
)

// ── SSE Event ─────────────────────────────────────────────────────────────────

data class SseAlert(
    val type: String,
    @SerializedName("camera_id") val cameraId: Int,
    @SerializedName("camera_name") val cameraName: String,
    @SerializedName("alert_type") val alertType: String,
    val confidence: Float?,
    val timestamp: String
)

// ── GPU ───────────────────────────────────────────────────────────────────────

data class GpuStatus(
    val available: Boolean,
    val name: String?,
    @SerializedName("vram_total_gb") val vramTotalGb: Float?,
    @SerializedName("vram_used_gb") val vramUsedGb: Float?,
    @SerializedName("vram_free_gb") val vramFreeGb: Float?,
    val fp16: Boolean
)

// ── Generic ───────────────────────────────────────────────────────────────────

data class StatusResponse(val status: String)
data class ErrorResponse(val error: String)
