package com.example.notely.sync.drive

import com.example.notely.sync.RemoteException
import com.example.notely.sync.SyncFailure
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the Drive access token to every call. No token means the user has to sign in, which is a
 * failure the app can show rather than a crash deep inside Retrofit.
 */
class AuthInterceptor(private val tokenProvider: () -> String?) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider() ?: throw RemoteException(SyncFailure.NeedsSignIn)
        val request = chain.request().newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        val response = chain.proceed(request)
        if (response.code == 401) {
            response.close()
            throw RemoteException(SyncFailure.NeedsSignIn)
        }
        return response
    }
}
