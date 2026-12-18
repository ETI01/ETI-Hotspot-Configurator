package com.elecom.hotspot

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class RestResult(
    val ok: Boolean,
    val code: Int,
    val body: String
)

class RouterOsRestClient(
    private val connectTimeoutMs: Int = 8000,
    private val readTimeoutMs: Int = 12000
) {
    suspend fun request(
        baseUrl: String,
        path: String,
        method: String = "GET",
        username: String,
        password: String,
        payload: JSONObject? = null
    ): RestResult = withContext(Dispatchers.IO) {
        val normalizedBase = baseUrl.trim().trimEnd('/')
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        val url = URL("$normalizedBase/rest$normalizedPath")

        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            doInput = true
            val token = Base64.encodeToString(
                "$username:$password".toByteArray(StandardCharsets.UTF_8),
                Base64.NO_WRAP
            )
            setRequestProperty("Authorization", "Basic $token")
            setRequestProperty("Accept", "application/json")
            if (payload != null && method != "GET" && method != "DELETE") {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }

        try {
            if (conn.doOutput && payload != null) {
                OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = if (stream != null) {
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }

            RestResult(ok = code in 200..299, code = code, body = responseText)
        } catch (e: Exception) {
            RestResult(ok = false, code = -1, body = e.message ?: "Network error")
        } finally {
            conn.disconnect()
        }
    }
}
