package dev.vaggos.cmflangcompat.notification

data class ParsedMessage(val text: String, val sender: String? = null, val timestamp: Long = 0)

data class ParsedNotification(
    val sourcePackage: String,
    val sourceKey: String,
    val sourceId: Int,
    val sourceTag: String?,
    val postedAt: Long,
    val category: String?,
    val flags: Int,
    val appLabel: String,
    val title: String?,
    val body: String?,
    val subText: String? = null,
    val summary: String? = null,
    val conversationTitle: String? = null,
    val messages: List<ParsedMessage> = emptyList(),
) {
    fun textFields(): Sequence<String> = sequenceOf(title, body, subText, summary, conversationTitle)
        .filterNotNull() + messages.asSequence().flatMap { sequenceOf(it.sender, it.text).filterNotNull() }
}

enum class SkipReason { OWN_PACKAGE, MASTER_DISABLED, PACKAGE_NOT_SELECTED, CATEGORY_EXCLUDED, NO_RELEVANT_TEXT }

sealed interface NotificationDecision {
    data object Process : NotificationDecision
    data class Skip(val reason: SkipReason) : NotificationDecision
}
