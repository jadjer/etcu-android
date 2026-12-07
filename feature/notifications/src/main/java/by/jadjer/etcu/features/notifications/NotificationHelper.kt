package by.jadjer.etcu.features.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import by.jadjer.etcu.core.resources.R
import java.util.concurrent.ConcurrentHashMap

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ALERTS = "alerts"
        const val CHANNEL_CRUISE = "cruise"

        const val NOTIF_ID_ENGINE_TEMP = 1001
        const val NOTIF_ID_SERVO_TEMP = 1002
        const val NOTIF_ID_VOLTAGE = 1003
        const val NOTIF_ID_CRUISE = 1004
        const val NOTIF_ID_CRUISE_FAIL = 1005
        const val NOTIF_ID_ECU_DISCONNECT = 1006
        const val NOTIF_ID_SERVO_DISCONNECT = 1007
    }

    private val notificationManager = NotificationManagerCompat.from(context)
    private val activeNotifications = ConcurrentHashMap<Int, String>()

    /**
     * Тап по любому оповещению возвращает пользователя в приложение.
     *
     * Модуль не знает про активити приложения: берётся launcher-intent пакета,
     * поэтому фича не зависит от `:app`.
     */
    private val contentIntent: PendingIntent? = context.packageManager
        .getLaunchIntentForPackage(context.packageName)
        ?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        ?.let { launchIntent ->
            PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            context.getString(R.string.notif_channel_alerts),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_channel_alerts_desc)
        }

        val cruiseChannel = NotificationChannel(
            CHANNEL_CRUISE,
            context.getString(R.string.notif_channel_cruise),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notif_channel_cruise_desc)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(alertsChannel)
        manager.createNotificationChannel(cruiseChannel)
    }

    @SuppressLint("MissingPermission")
    fun showNotification(id: Int, channelId: String, title: String, message: String) {
        val contentKey = "$channelId|$title|$message"
        if (activeNotifications[id] == contentKey) return

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_throttle)
            .setContentTitle(title)
            .setContentText(message)
            .setOnlyAlertOnce(true)
            .setPriority(
                if (channelId == CHANNEL_ALERTS) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                },
            )

        if (contentIntent != null) {
            builder.setContentIntent(contentIntent)
        }

        when (id) {
            NOTIF_ID_CRUISE_FAIL -> {
                builder.setAutoCancel(true)
                builder.setTimeoutAfter(15000)
            }

            NOTIF_ID_ENGINE_TEMP,
            NOTIF_ID_SERVO_TEMP,
            NOTIF_ID_VOLTAGE,
            NOTIF_ID_CRUISE,
            NOTIF_ID_ECU_DISCONNECT,
            NOTIF_ID_SERVO_DISCONNECT,
            -> {
                builder.setAutoCancel(false)
                builder.setOngoing(true)
            }

            else -> {
                builder.setAutoCancel(true)
            }
        }

        try {
            notificationManager.notify(id, builder.build())
            activeNotifications[id] = contentKey
        } catch (_: SecurityException) {
            // Разрешение POST_NOTIFICATIONS не выдано — молча пропускаем.
        }
    }

    fun cancelNotification(id: Int) {
        notificationManager.cancel(id)
        activeNotifications.remove(id)
    }
}
