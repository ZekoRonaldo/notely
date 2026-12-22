package com.example.notely

import com.example.notely.sync.drive.AuthInterceptor
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The interceptor that crashed 0.14. It runs on OkHttp's dispatcher thread, so anything it throws is
 * a process kill: a missing or rejected token has to come back as a 401 response instead.
 */
class AuthInterceptorTest {

    private lateinit var server: HttpServer
    private var seenAuthorization: String? = null
    private var port = 0

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/drive") { exchange ->
            seenAuthorization = exchange.requestHeaders.getFirst("Authorization")
            val code = if (exchange.requestURI.path.endsWith("/reject")) 401 else 200
            val body = if (code == 200) """{"ok":true}""" else """{"error":"unauthorized"}"""
            val bytes = body.toByteArray()
            exchange.sendResponseHeaders(code, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        port = server.address.port
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    private fun client(token: String?) = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor { token })
        .build()

    private fun get(path: String, token: String?) = client(token)
        .newCall(Request.Builder().url("http://127.0.0.1:$port$path").build())
        .execute()

    @Test
    fun noTokenComesBackAsA401ResponseAndNotAnException() {
        get("/drive", token = null).use { response ->
            assertEquals(401, response.code)
            assertTrue(
                "the body has to say why, so the app can show a sign-in prompt",
                response.body?.string()?.contains("needs_sign_in") == true
            )
        }
        assertNull("nothing was sent to Google without a token", seenAuthorization)
    }

    @Test
    fun aTokenIsAddedToTheRequest() {
        get("/drive", token = "abc123").use { response ->
            assertEquals(200, response.code)
        }
        assertEquals("Bearer abc123", seenAuthorization)
    }

    @Test
    fun aTokenGoogleRejectsComesBackAsA401Response() {
        get("/drive/reject", token = "stale").use { response ->
            assertEquals(401, response.code)
            assertTrue(response.body?.string()?.contains("needs_sign_in") == true)
        }
    }
}
