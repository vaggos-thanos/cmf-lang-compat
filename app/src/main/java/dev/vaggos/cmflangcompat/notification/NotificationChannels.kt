package dev.vaggos.cmflangcompat.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {
    const val SILENT = "compatibility_silent"
    const val DEBUG = "compatibility_debug"
    const val TEST = "compatibility_test"

    fun create(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(SILENT, "Compatible notifications", NotificationManager.IMPORTANCE_LOW).apply {
                    setSound(null, null); enableVibration(false); setShowBadge(false)
                },
                NotificationChannel(DEBUG, "Visible compatibility debug", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(TEST, "Compatibility tests", NotificationManager.IMPORTANCE_DEFAULT),
            ),
        )
    }
}
