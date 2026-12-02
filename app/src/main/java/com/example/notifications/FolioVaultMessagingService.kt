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
import com.example.data.VaultRepository
import com.example.security.AndroidKeystoreDeviceKeyManager
import com.example.security.InMemoryTokenVault
import com.example.security.SecureBindingStore
import com.example.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Displays server-originated FolioVault notifications in Android's system tray.
 * Delivery requires Firebase project configuration and server-side token registration.
 */
class FolioVaultMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        // Owner credentials are persisted securely, so refresh the Owner's
        // server-side FCM registration even when the Activity is not open.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val repository = VaultRepository(
                    bindingStore = SecureBindingStore(applicationContext),
                    keyManager = AndroidKeystoreDeviceKeyManager(),
                    tokenVault = InMemoryTokenVault(),
                )
                if (repository.restoreOwnerSession()) {
                    repository.ownerRegisterPushToken(repository.loadSavedServerUrl(), token)
                }
                // FCM token rotation can occur while the app is closed. Use a fresh
                // device-key challenge for each saved grant; this does not renew access.
                repository.loadBindings().forEach { binding ->
                    repository.recipientRegisterPushTokenWithChallenge(binding, token)
                }
            }
        }
    }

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
            deviceId = data["device_id"],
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
        deviceId: String?,
        notificationIdValue: String?,
    ) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notification_type", notificationType)
            putExtra("related_id", relatedId)
            putExtra("grant_id", grantId)
            putExtra("device_id", deviceId)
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
