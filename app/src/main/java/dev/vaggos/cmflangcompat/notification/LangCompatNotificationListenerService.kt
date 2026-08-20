package dev.vaggos.cmflangcompat.notification

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.vaggos.cmflangcompat.CmfLangCompatApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class LangCompatNotificationListenerService : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        getSharedPreferences("observed_packages", MODE_PRIVATE).edit()
            .putStringSet("packages", getSharedPreferences("observed_packages", MODE_PRIVATE).getStringSet("packages", emptySet()).orEmpty() + sbn.packageName)
            .apply()
        scope.launch {
            val app = application as CmfLangCompatApplication
            val parsed = NotificationParser(this@LangCompatNotificationListenerService).parse(sbn)
            val settings = app.settingsRepository.current()
            if (NotificationFilter().evaluate(parsed, settings, packageName) == NotificationDecision.Process) {
                NotificationCloneManager(this@LangCompatNotificationListenerService, CloneIdentityRepository(app.database)).clone(parsed, settings)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        scope.launch {
            val app = application as CmfLangCompatApplication
            NotificationCloneManager(this@LangCompatNotificationListenerService, CloneIdentityRepository(app.database))
                .remove(sbn.packageName, sbn.key)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
