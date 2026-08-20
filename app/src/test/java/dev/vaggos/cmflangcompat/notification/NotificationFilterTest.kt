package dev.vaggos.cmflangcompat.notification

import android.app.Notification
import dev.vaggos.cmflangcompat.settings.CompatibilitySettings
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationFilterTest {
    private val filter = NotificationFilter()
    private val base = ParsedNotification("chat.app", "key", 1, null, 1L, null, 0, "Chat", "μήνυμα", null)
    private val enabled = CompatibilitySettings(fixerEnabled = true, selectedPackages = setOf("chat.app"))

    @Test fun `processes selected Greek and emoji notifications`() {
        assertEquals(NotificationDecision.Process, filter.evaluate(base, enabled, "self"))
        assertEquals(NotificationDecision.Process, filter.evaluate(base.copy(title = "hello 👨‍👩‍👧‍👦"), enabled, "self"))
    }

    @Test fun `skips own disabled unselected and irrelevant notifications`() {
        assertSkip(SkipReason.OWN_PACKAGE, base.copy(sourcePackage = "self"), enabled)
        assertSkip(SkipReason.MASTER_DISABLED, base, enabled.copy(fixerEnabled = false))
        assertSkip(SkipReason.PACKAGE_NOT_SELECTED, base.copy(sourcePackage = "other"), enabled)
        assertSkip(SkipReason.NO_RELEVANT_TEXT, base.copy(title = "English only"), enabled)
    }

    @Test fun `skips intrusive categories unless advanced handling is enabled`() {
        val ongoing = base.copy(flags = Notification.FLAG_ONGOING_EVENT)
        assertSkip(SkipReason.CATEGORY_EXCLUDED, ongoing, enabled)
        assertEquals(NotificationDecision.Process, filter.evaluate(ongoing, enabled.copy(advancedCategories = true), "self"))
    }

    private fun assertSkip(reason: SkipReason, notification: ParsedNotification, settings: CompatibilitySettings) {
        assertEquals(reason, (filter.evaluate(notification, settings, "self") as NotificationDecision.Skip).reason)
    }
}
