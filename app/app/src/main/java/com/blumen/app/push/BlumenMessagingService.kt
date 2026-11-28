package com.blumen.app.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.blumen.app.MainActivity
import com.blumen.app.R
import com.blumen.app.data.Api
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/** Receives pushes. The visible text is deliberately neutral so a lock screen reveals nothing. */
class BlumenMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        Api(this).fcmToken = token
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val alertId = message.data["alert_id"] ?: return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "alerts"
        manager.createNotificationChannel(
            NotificationChannel(channelId, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_HIGH)
        )

        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("alert_id", alertId)
        val pending = PendingIntent.getActivity(
            this, alertId.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setFullScreenIntent(pending, true)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        manager.notify(alertId.hashCode(), notification)
    }
}
