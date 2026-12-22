package com.example.notely.sync.drive

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * Adds the Drive access token to every call.
 *
 * A missing or rejected token comes back as a 401 response, never as an exception. This runs on
 * OkHttp's own dispatcher thread, where a throw reaches the default uncaught handler and kills the
 * process; that is exactly what crashed 0.14 whenever the token had gone stale. The sync engine
 * reads the 401 as NeedsSignIn, which is a state the app shows as a sign-in prompt.
 */
class AuthInterceptor(private val tokenProvider: () -> String?) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        if (token.isNullOrBlank()) return unauthorized(chain, "no token on this device")
        val response = chain.proceed(
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        )
        if (response.code == 401) {
            response.close()
            return unauthorized(chain, "Google rejected the token")
        }
        return response
    }

    private fun unauthorized(chain: Interceptor.Chain, detail: String): Response = Response.Builder()
        .request(chain.request())
        .protocol(Protocol.HTTP_1_1)
        .code(401)
        .message("Unauthorized")
        .body(("""{"error":"needs_sign_in","detail":"$detail"}""").toResponseBody("application/json".toMediaType()))
        .build()
}
