package com.example.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Displays server-originated FolioVault notifications in Android's system tray.
 * Delivery requires Firebase project configuration and server-side token registration.
 */
class FolioVaultMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val title = message.notification?.title
            ?: data["title"]
            ?: "FolioVault"
        val body = message.notification?.body
            ?: data["body"]
            ?: "You have a secure access update."
        showSystemNotification(
            title = title,
            body = body,
            notificationId = data["notification_id"]?.hashCode() ?: System.currentTimeMillis().toInt(),
            notificationType = data["notification_type"],
            relatedId = data["related_id"],
            grantId = data["grant_id"],
            notificationIdValue = data["notification_id"],
        )
    }

    private fun showSystemNotification(
        title: String,
        body: String,
        notificationId: Int,
        notificationType: String?,
        relatedId: String?,
        grantId: String?,
        notificationIdValue: String?,
    ) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notification_type", notificationType)
            putExtra("related_id", relatedId)
            putExtra("grant_id", grantId)
            putExtra("notification_id", notificationIdValue)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(
            this,
            MainActivity.FOLIOVAULT_NOTIFICATION_CHANNEL_ID,
        )
            .setSmallIcon(R.drawable.ic_foliovault_mark)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }
}
