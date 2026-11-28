package com.blumen.app.data

import android.content.Context
import com.blumen.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ApiException(val code: Int, message: String) : Exception(message)

/** Talks to Supabase: login (Auth), database functions (REST rpc) and the send-alert edge function. */
class Api(context: Context) {
    private val prefs = context.getSharedPreferences("blumen", Context.MODE_PRIVATE)

    private var accessToken: String?
        get() = prefs.getString("access", null)
        set(value) = prefs.edit().putString("access", value).apply()

    private var refreshToken: String?
        get() = prefs.getString("refresh", null)
        set(value) = prefs.edit().putString("refresh", value).apply()

    val signedIn: Boolean get() = refreshToken != null

    var fcmToken: String?
        get() = prefs.getString("fcm", null)
        set(value) = prefs.edit().putString("fcm", value).apply()

    var helperOn: Boolean
        get() = prefs.getBoolean("helper", false)
        set(value) = prefs.edit().putBoolean("helper", value).apply()

    suspend fun signUp(name: String, email: String, password: String) {
        val body = JSONObject().put("email", email).put("password", password)
            .put("data", JSONObject().put("name", name))
        saveSession(send("POST", "auth/v1/signup", body.toString(), authed = false))
    }

    suspend fun signIn(email: String, password: String) {
        val body = JSONObject().put("email", email).put("password", password)
        saveSession(send("POST", "auth/v1/token?grant_type=password", body.toString(), authed = false))
    }

    fun signOut() {
        accessToken = null
        refreshToken = null
        helperOn = false
    }

    /** Calls a database function. Returns the raw response text. */
    suspend fun rpc(name: String, args: JSONObject = JSONObject()): String =
        authed("POST", "rest/v1/rpc/$name", args.toString())

    suspend fun rpcRows(name: String, args: JSONObject = JSONObject()): JSONArray = JSONArray(rpc(name, args))

    suspend fun sendAlert(lat: Double, lng: Double): JSONObject =
        JSONObject(authed("POST", "functions/v1/send-alert", JSONObject().put("lat", lat).put("lng", lng).toString()))

    private fun saveSession(text: String) {
        val res = JSONObject(text)
        // With "Confirm email" switched on in Supabase there is no session yet.
        if (!res.has("access_token")) throw ApiException(0, "no session returned")
        accessToken = res.getString("access_token")
        refreshToken = res.getString("refresh_token")
    }

    private suspend fun authed(method: String, path: String, body: String?): String =
        try {
            send(method, path, body, authed = true)
        } catch (e: ApiException) {
            if (e.code != 401 || refreshToken == null) throw e
            saveSession(
                send("POST", "auth/v1/token?grant_type=refresh_token",
                    JSONObject().put("refresh_token", refreshToken).toString(), authed = false)
            )
            send(method, path, body, authed = true)
        }

    private suspend fun send(method: String, path: String, body: String?, authed: Boolean): String =
        withContext(Dispatchers.IO) {
            val conn = URL(BuildConfig.SUPABASE_URL + path).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = method
                conn.connectTimeout = 8000
                conn.readTimeout = 10000
                conn.setRequestProperty("apikey", BuildConfig.SUPABASE_ANON_KEY)
                conn.setRequestProperty("Authorization", "Bearer " + ((if (authed) accessToken else null) ?: BuildConfig.SUPABASE_ANON_KEY))
                conn.setRequestProperty("Accept", "application/json")
                if (body != null) {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.outputStream.use { it.write(body.toByteArray()) }
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) throw ApiException(code, text)
                text.ifBlank { "{}" }
            } finally {
                conn.disconnect()
            }
        }
}
