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

    var screen by mutableStateOf(if (!api.signedIn) Screen.Login else Screen.Home)
        private set
    var busy by mutableStateOf(false)
        private set
    /** Resource id of the message to show, or null. */
    var errorRes by mutableStateOf<Int?>(null)
        private set
    var helperOptIn by mutableStateOf(api.helperOn)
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
        if (register) {
            api.signUp(name, email, password)
            api.rpc("set_pin", JSONObject().put("p_pin", pin))
        } else {
            api.signIn(email, password)
        }
        screen = Screen.Home
    }

    fun setHelper(on: Boolean) = launchSafe {
        api.rpc("set_helper", JSONObject().put("p_on", on))
        api.helperOn = on
        helperOptIn = on
        if (on) pingLocation()
    }

    fun pingLocation() = viewModelScope.launch {
        val loc = currentLocation(getApplication()) ?: return@launch
        try {
            val body = JSONObject().put("p_lat", loc.latitude).put("p_lng", loc.longitude)
                .put("p_token", api.fcmToken ?: JSONObject.NULL)
            api.rpc("ping_location", body)
        } catch (_: Exception) {
        }
    }

    fun startCountdown() { errorRes = null; screen = Screen.Countdown }

    fun cancelCountdown() { screen = Screen.Home }

    /** Returns true if the PIN was right. */
    suspend fun checkPin(pin: String): Boolean = try {
        api.rpc("verify_pin", JSONObject().put("p_pin", pin)).trim() == "true"
    } catch (e: Exception) { false }

    fun sendAlert() = launchSafe {
        val loc = currentLocation(getApplication())
        if (loc == null) {
            errorRes = R.string.error_location
            screen = Screen.Home
            return@launchSafe
        }
        val res = api.sendAlert(loc.latitude, loc.longitude)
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
                val rows = api.rpcRows("alert_status", JSONObject().put("p_alert", id))
                if (rows.length() > 0) {
                    notified = rows.getJSONObject(0).optInt("notified_count")
                    onTheWay = rows.getJSONObject(0).optInt("on_the_way")
                }
            } catch (_: Exception) {
            }
            delay(3000)
        }
    }

    fun endAlert() = launchSafe {
        alertId?.let { api.rpc("end_alert", JSONObject().put("p_alert", it)) }
        alertId = null
        screen = Screen.Home
    }

    /** Called when a push arrives or the user taps the notification. */
    fun onPushAlert(id: String) = launchSafe {
        if (!api.signedIn) return@launchSafe
        thanked = false
        alertEnded = false
        val rows = api.rpcRows("get_helper_alert", JSONObject().put("p_alert", id))
        if (rows.length() == 0) {
            // The alert has ended, or it was not sent to this phone.
            alertEnded = true
            screen = Screen.Helper
            return@launchSafe
        }
        val res = rows.getJSONObject(0)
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
        api.rpc("respond_to_alert", JSONObject().put("p_alert", id).put("p_status", if (coming) "coming" else "cannot"))
        if (coming) thanked = true else screen = Screen.Home
    }

    fun dismissHelper() { screen = Screen.Home }

    private fun launchSafe(block: suspend () -> Unit) = viewModelScope.launch {
        busy = true
        try {
            block()
        } catch (e: ApiException) {
            errorRes = R.string.error_generic
        } catch (e: Exception) {
            errorRes = R.string.error_generic
        } finally {
            busy = false
        }
    }
}
