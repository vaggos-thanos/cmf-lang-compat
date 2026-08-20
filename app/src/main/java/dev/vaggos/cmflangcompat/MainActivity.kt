package dev.vaggos.cmflangcompat

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import dev.vaggos.cmflangcompat.notification.NotificationChannels
import dev.vaggos.cmflangcompat.packages.AndroidAppPackageSource
import dev.vaggos.cmflangcompat.packages.AppPickerRepository
import dev.vaggos.cmflangcompat.ui.CmfLangCompatApp

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val observed = { getSharedPreferences("observed_packages", MODE_PRIVATE).getStringSet("packages", emptySet()).orEmpty() }
        val apps = AppPickerRepository(AndroidAppPackageSource(packageManager, observed), packageName).apps()
        setContent {
            CmfLangCompatApp(
                repository = (application as CmfLangCompatApplication).settingsRepository,
                appPackages = apps,
                openListenerSettings = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                requestNotificationPermission = { if (android.os.Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                sendTestNotification = ::sendTestNotification,
            )
        }
    }

    private fun sendTestNotification() {
        NotificationChannels.create(this)
        val notification = Notification.Builder(this, NotificationChannels.TEST)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("CMF LangCompat")
            .setContentText("Δοκιμή: Θα έρθω σε λίγο 😅")
            .build()
        getSystemService(NotificationManager::class.java).notify(9001, notification)
    }
}
