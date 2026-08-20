package dev.vaggos.cmflangcompat.notification

import android.app.Notification
import android.content.Context
import android.os.Bundle
import android.os.Build
import android.os.Parcelable
import android.service.notification.StatusBarNotification

class NotificationParser(private val context: Context) {
    fun parse(sbn: StatusBarNotification): ParsedNotification {
        val notification = sbn.notification
        val extras = notification.extras ?: Bundle.EMPTY
        val messages = parseMessages(extras)
        return ParsedNotification(
            sourcePackage = sbn.packageName,
            sourceKey = sbn.key,
            sourceId = sbn.id,
            sourceTag = sbn.tag,
            postedAt = sbn.postTime,
            category = notification.category,
            flags = notification.flags,
            appLabel = appLabel(sbn.packageName),
            title = extras.text(Notification.EXTRA_TITLE_BIG) ?: extras.text(Notification.EXTRA_TITLE),
            body = extras.text(Notification.EXTRA_BIG_TEXT) ?: extras.text(Notification.EXTRA_TEXT),
            subText = extras.text(Notification.EXTRA_SUB_TEXT) ?: extras.text(Notification.EXTRA_INFO_TEXT),
            summary = extras.text(Notification.EXTRA_SUMMARY_TEXT),
            conversationTitle = extras.text(Notification.EXTRA_CONVERSATION_TITLE),
            messages = messages,
        )
    }

    private fun Bundle.text(key: String): String? = runCatching { getCharSequence(key)?.toString() }.getOrNull()

    private fun parseMessages(extras: Bundle): List<ParsedMessage> = runCatching {
        val bundles = extras.messageArray()
        if (Build.VERSION.SDK_INT >= 30) {
            Notification.MessagingStyle.Message.getMessagesFromBundleArray(bundles).orEmpty().mapNotNull { message ->
                message.text?.toString()?.let {
                    val sender = if (Build.VERSION.SDK_INT >= 28) message.senderPerson?.name?.toString() else message.sender?.toString()
                    ParsedMessage(it, sender, message.timestamp)
                }
            }
        } else {
            bundles.orEmpty().filterIsInstance<Bundle>().mapNotNull { bundle ->
                bundle.getCharSequence("text")?.toString()?.let {
                    ParsedMessage(it, bundle.getCharSequence("sender")?.toString(), bundle.getLong("time"))
                }
            }
        }
    }.getOrDefault(emptyList())

    @Suppress("DEPRECATION")
    private fun Bundle.messageArray(): Array<Parcelable>? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableArray(Notification.EXTRA_MESSAGES, Parcelable::class.java)
        else getParcelableArray(Notification.EXTRA_MESSAGES)

    private fun appLabel(packageName: String): String = runCatching {
        val info = context.packageManager.getApplicationInfo(packageName, 0)
        context.packageManager.getApplicationLabel(info).toString()
    }.getOrDefault(packageName)
}
