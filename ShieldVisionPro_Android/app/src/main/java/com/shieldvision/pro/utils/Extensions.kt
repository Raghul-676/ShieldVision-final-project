package com.shieldvision.pro.utils

import retrofit2.Response

sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val message: String) : Result<Nothing>()
    object Loading : Result<Nothing>()
}

suspend fun <T> safeApiCall(call: suspend () -> Response<T>): Result<T> {
    return try {
        val response = call()
        android.util.Log.d("safeApiCall", "code=${response.code()} body=${response.body()} errorBody=${response.errorBody()?.string()}")
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) Result.Success(body)
            else @Suppress("UNCHECKED_CAST") Result.Success(Unit as T)
        } else {
            Result.Error("Error ${response.code()}: ${response.message()}")
        }
    } catch (e: Exception) {
        android.util.Log.e("safeApiCall", "exception: ${e.message}", e)
        Result.Error(e.message ?: "Unknown error")
    }
}

fun String.toAlertColor(): Long = when (this) {
    "intrusion" -> 0xFF00B4D8
    "fire"      -> 0xFFFF6B35
    "violence"  -> 0xFFEF233C
    else        -> 0xFF6C757D
}

fun String.toAlertEmoji(): String = when (this) {
    "intrusion" -> "🛡️"
    "fire"      -> "🔥"
    "violence"  -> "🥊"
    else        -> "⚠️"
}

fun Float.toConfidencePercent(): String = "%.1f%%".format(this * 100)

/** Convert ISO-8601 UTC timestamp to local time display string. */
fun String.toLocalTimeDisplay(): String {
    return try {
        val odt      = java.time.OffsetDateTime.parse(this)
        val local    = odt.atZoneSameInstant(java.time.ZoneId.systemDefault())
        local.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
    } catch (_: Exception) {
        take(19).replace("T", " ")
    }
}
