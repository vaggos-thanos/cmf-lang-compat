package dev.vaggos.cmflangcompat.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.vaggos.cmflangcompat.R
import dev.vaggos.cmflangcompat.settings.CloneVisibility
import dev.vaggos.cmflangcompat.settings.CompatibilitySettings
import dev.vaggos.cmflangcompat.text.EmojiSanitizer
import dev.vaggos.cmflangcompat.text.EmojiSupport
import dev.vaggos.cmflangcompat.text.GreekTransliterator
import dev.vaggos.cmflangcompat.text.TextCompatibilityPipeline

class NotificationCloneManager(
    private val context: Context,
    private val identities: CloneIdentityRepository,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    suspend fun clone(parsed: ParsedNotification, settings: CompatibilitySettings): CloneIdentity? {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return null
        NotificationChannels.create(context)
        val pipeline = TextCompatibilityPipeline(
            listOf(
                GreekTransliterator(settings.greekTransliterationMode),
                EmojiSanitizer(settings.emojiMode, EmojiSupport(settings.supportedEmoji, settings.unsupportedEmoji)),
            ),
        )
        val identity = identities.getOrAllocate(parsed.sourcePackage, parsed.sourceKey)
        val channel = if (settings.cloneVisibility == CloneVisibility.VISIBLE_DEBUG) NotificationChannels.DEBUG else NotificationChannels.SILENT
        val title = parsed.title?.let(pipeline::process) ?: parsed.appLabel
        val body = parsed.body?.let(pipeline::process).orEmpty()
        val notification = Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${parsed.appLabel}: $title")
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setWhen(parsed.postedAt)
            .setShowWhen(true)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .build()
        manager.notify(identity.tag, identity.id, notification)
        return identity
    }

    suspend fun remove(sourcePackage: String, sourceKey: String) {
        identities.remove(sourcePackage, sourceKey)?.let { manager.cancel(it.tag, it.id) }
    }
}
