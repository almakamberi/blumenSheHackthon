package com.blumen.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.blumen.app.data.Api
import com.blumen.app.data.ApiException
import com.blumen.app.data.currentLocation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class Screen { Login, Home, Countdown, Sent, Helper, LightWave }

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val api = Api(app)

    var screen by mutableStateOf(if (api.token == null) Screen.Login else Screen.Home)
        private set
    var busy by mutableStateOf(false)
        private set
    /** Resource id of the message to show, or null. */
    var errorRes by mutableStateOf<Int?>(null)
        private set
    var helperOptIn by mutableStateOf(false)
        private set

    var alertId by mutableStateOf<String?>(null)
        private set
    var notified by mutableIntStateOf(0)
        private set
    var onTheWay by mutableIntStateOf(0)
        private set

    // What a helper sees
    var helperLat by mutableStateOf<Double?>(null)
        private set
    var helperLng by mutableStateOf<Double?>(null)
        private set
    var helperAlertId by mutableStateOf<String?>(null)
        private set
    var distanceMeters by mutableStateOf<Int?>(null)
        private set
    var compassIndex by mutableIntStateOf(0)
        private set
    var thanked by mutableStateOf(false)
        private set
    var alertEnded by mutableStateOf(false)
        private set

    fun clearError() { errorRes = null }

    fun signIn(name: String, email: String, password: String, pin: String, register: Boolean) = launchSafe {
        val body = JSONObject().put("email", email).put("password", password)
        if (register) body.put("name", name).put("pin", pin)
        val res = api.call("POST", if (register) "register" else "login", body)
        api.token = res.getString("token")
        screen = Screen.Home
    }

    fun setHelper(on: Boolean) = launchSafe {
        api.call("POST", "helper/opt-in", JSONObject().put("opt_in", on))
        helperOptIn = on
        if (on) pingLocation()
    }

    fun pingLocation() = viewModelScope.launch {
        val loc = currentLocation(getApplication()) ?: return@launch
        try {
            val body = JSONObject().put("lat", loc.latitude).put("lng", loc.longitude)
            api.fcmToken?.let { body.put("fcm_token", it) }
            api.call("POST", "helper/ping", body)
        } catch (_: Exception) {
        }
    }

    fun startCountdown() { errorRes = null; screen = Screen.Countdown }

    fun cancelCountdown() { screen = Screen.Home }

    /** Returns true if the PIN was right. */
    suspend fun checkPin(pin: String): Boolean = try {
        api.call("POST", "pin/verify", JSONObject().put("pin", pin)); true
    } catch (e: ApiException) { false } catch (e: Exception) { false }

    fun sendAlert() = launchSafe {
        val loc = currentLocation(getApplication())
        if (loc == null) {
            errorRes = R.string.error_location
            screen = Screen.Home
            return@launchSafe
        }
        val res = api.call("POST", "alerts", JSONObject().put("lat", loc.latitude).put("lng", loc.longitude))
        alertId = res.getString("id")
        notified = res.optInt("phones_notified")
        onTheWay = 0
        screen = Screen.Sent
        pollStatus()
    }

    private fun pollStatus() = viewModelScope.launch {
        while (screen == Screen.Sent) {
            val id = alertId ?: return@launch
            try {
                val res = api.call("GET", "alerts/$id")
                notified = res.optInt("phones_notified")
                onTheWay = res.optInt("on_the_way")
            } catch (_: Exception) {
            }
            delay(3000)
        }
    }

    fun endAlert() = launchSafe {
        alertId?.let { api.call("POST", "alerts/$it/end") }
        alertId = null
        screen = Screen.Home
    }

    /** Called when a push arrives or the user taps the notification. */
    fun onPushAlert(id: String) = launchSafe {
        if (api.token == null) return@launchSafe
        thanked = false
        alertEnded = false
        val res = try {
            api.call("GET", "alerts/$id/helper")
        } catch (e: ApiException) {
            if (e.code == 410) { alertEnded = true; screen = Screen.Helper }
            throw e
        }
        helperAlertId = id
        helperLat = res.getDouble("lat")
        helperLng = res.getDouble("lng")
        val mine = currentLocation(getApplication())
        if (mine != null) {
            val out = FloatArray(2)
            android.location.Location.distanceBetween(mine.latitude, mine.longitude, helperLat!!, helperLng!!, out)
            distanceMeters = out[0].toInt()
            val bearing = (out[1] + 360f) % 360f
            compassIndex = (((bearing + 22.5f) / 45f).toInt()) % 8
        } else {
            distanceMeters = null
        }
        screen = Screen.LightWave
    }

    fun openHelper() { screen = Screen.Helper }

    fun respond(coming: Boolean) = launchSafe {
        val id = helperAlertId ?: return@launchSafe
        api.call("POST", "alerts/$id/respond", JSONObject().put("status", if (coming) "coming" else "cannot"))
        if (coming) thanked = true else screen = Screen.Home
    }

    fun dismissHelper() { screen = Screen.Home }

    private fun launchSafe(block: suspend () -> Unit) = viewModelScope.launch {
        busy = true
        try {
            block()
        } catch (e: ApiException) {
            if (!alertEnded) errorRes = R.string.error_generic
        } catch (e: Exception) {
            errorRes = R.string.error_generic
        } finally {
            busy = false
        }
    }
}
