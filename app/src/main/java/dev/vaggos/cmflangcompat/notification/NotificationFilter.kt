package dev.vaggos.cmflangcompat.notification

import android.app.Notification
import dev.vaggos.cmflangcompat.settings.CompatibilitySettings
import dev.vaggos.cmflangcompat.text.EmojiClassifier
import dev.vaggos.cmflangcompat.text.GreekDetector
import dev.vaggos.cmflangcompat.text.IcuGraphemeSegmenter

class NotificationFilter(
    private val emojiClassifier: EmojiClassifier = EmojiClassifier(),
) {
    private val segmenter = IcuGraphemeSegmenter()

    fun evaluate(parsed: ParsedNotification, settings: CompatibilitySettings, ownPackage: String): NotificationDecision {
        if (parsed.sourcePackage == ownPackage) return NotificationDecision.Skip(SkipReason.OWN_PACKAGE)
        if (!settings.fixerEnabled) return NotificationDecision.Skip(SkipReason.MASTER_DISABLED)
        if (parsed.sourcePackage !in settings.selectedPackages) return NotificationDecision.Skip(SkipReason.PACKAGE_NOT_SELECTED)
        if (!settings.advancedCategories && isExcluded(parsed)) return NotificationDecision.Skip(SkipReason.CATEGORY_EXCLUDED)
        val relevant = parsed.textFields().any { text ->
            GreekDetector.containsGreek(text) || segmenter.segments(text).any(emojiClassifier::isEmojiSequence)
        }
        return if (relevant) NotificationDecision.Process else NotificationDecision.Skip(SkipReason.NO_RELEVANT_TEXT)
    }

    private fun isExcluded(parsed: ParsedNotification): Boolean =
        parsed.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE) != 0 ||
            parsed.category in EXCLUDED_CATEGORIES

    private companion object {
        val EXCLUDED_CATEGORIES = setOf(
            Notification.CATEGORY_TRANSPORT,
            Notification.CATEGORY_NAVIGATION,
            Notification.CATEGORY_PROGRESS,
            Notification.CATEGORY_CALL,
            Notification.CATEGORY_ALARM,
        )
    }
}
