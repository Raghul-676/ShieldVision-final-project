package com.shieldvision.pro.data.remote

import com.shieldvision.pro.utils.SessionManager
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val sessionManager: SessionManager
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token    = sessionManager.getTokenBlocking()
        val savedUrl = sessionManager.getBaseUrlBlocking()
        val base     = if (!savedUrl.isNullOrBlank()) savedUrl.trimEnd('/')
                       else "http://10.0.2.2:5001"

        val original   = chain.request()
        val parsedBase = "$base/".toHttpUrlOrNull()

        val newRequest = original.newBuilder().apply {
            // Rewrite host + port + scheme dynamically
            if (parsedBase != null) {
                val newUrl = original.url.newBuilder()
                    .scheme(parsedBase.scheme)
                    .host(parsedBase.host)
                    .port(parsedBase.port)
                    .build()
                url(newUrl)
            }
            val isFeed   = original.url.encodedPath.contains("/feed")
            val isEvents = original.url.encodedPath.contains("/events")
            // Don't force JSON headers on streaming endpoints
            if (!isFeed && !isEvents) {
                header("Accept", "application/json")
                if (original.body?.contentType()?.type != "multipart") {
                    header("Content-Type", "application/json")
                }
            }
            // Attach JWT token
            if (!token.isNullOrBlank()) {
                header("Authorization", "Bearer $token")
            }
        }.build()

        return chain.proceed(newRequest)
    }
}
