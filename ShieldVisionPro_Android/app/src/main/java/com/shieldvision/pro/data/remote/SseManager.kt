package com.shieldvision.pro.data.remote

import com.google.gson.Gson
import com.shieldvision.pro.data.model.SseAlert
import com.shieldvision.pro.utils.SessionManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SseManager @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val sessionManager: SessionManager,
    private val gson: Gson
) {
    fun observeAlerts(cameraId: Int? = null): Flow<SseAlert> = callbackFlow {
        val path = if (cameraId != null) "api/events/camera/$cameraId" else "api/events"

        var currentSource: EventSource? = null

        fun connect() {
            val baseUrl = sessionManager.getBaseUrlBlocking() ?: "http://10.0.2.2:5001"
            val token   = sessionManager.getTokenBlocking() ?: ""

            val request = Request.Builder()
                .url("$baseUrl/$path")
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Accept", "text/event-stream")
                .build()

            currentSource = EventSources.createFactory(okHttpClient)
                .newEventSource(request, object : EventSourceListener() {

                    override fun onEvent(
                        eventSource: EventSource,
                        id: String?,
                        type: String?,
                        data: String
                    ) {
                        if (data.isBlank() || data == "{}") return
                        try {
                            val alert = gson.fromJson(data, SseAlert::class.java)
                            if (alert?.type == "ALERT") trySend(alert)
                        } catch (e: Exception) {
                            Timber.w(e, "SSE parse error")
                        }
                    }

                    override fun onFailure(
                        eventSource: EventSource,
                        t: Throwable?,
                        response: Response?
                    ) {
                        Timber.w("SSE failure: ${t?.message} — reconnecting in 3s")
                        // Reconnect after delay instead of closing the flow
                        launch {
                            delay(3000)
                            if (isActive) connect()
                        }
                    }

                    override fun onClosed(eventSource: EventSource) {
                        Timber.d("SSE closed — reconnecting in 3s")
                        launch {
                            delay(3000)
                            if (isActive) connect()
                        }
                    }
                })
        }

        connect()

        awaitClose { currentSource?.cancel() }
    }
}
