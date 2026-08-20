package dev.vaggos.cmflangcompat.notification

import android.app.Notification
import android.content.Context
import android.os.UserHandle
import android.service.notification.StatusBarNotification
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationParserTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun `extracts title big text and stable source identity`() {
        val notification = Notification.Builder(context, "test")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Τίτλος")
            .setStyle(Notification.BigTextStyle().bigText("Μεγάλο μήνυμα"))
            .build()
        val parsed = NotificationParser(context).parse(sbn(notification, "source.pkg", 7, "tag"))
        assertEquals("source.pkg", parsed.sourcePackage)
        assertEquals(7, parsed.sourceId)
        assertEquals("tag", parsed.sourceTag)
        assertEquals("Τίτλος", parsed.title)
        assertEquals("Μεγάλο μήνυμα", parsed.body)
    }

    @Test fun `treats absent extras as absent`() {
        val parsed = NotificationParser(context).parse(sbn(Notification(), "source.pkg", 1, null))
        assertNull(parsed.title)
        assertNull(parsed.body)
    }

    private fun sbn(notification: Notification, pkg: String, id: Int, tag: String?) =
        StatusBarNotification(pkg, pkg, id, tag, 1000, 0, 0, notification, UserHandle.getUserHandleForUid(1000), 123L)
}
