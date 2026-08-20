package dev.vaggos.cmflangcompat.settings

import dev.vaggos.cmflangcompat.text.EmojiMode
import dev.vaggos.cmflangcompat.text.GreekTransliterationMode

enum class CloneVisibility { SILENT, VISIBLE_DEBUG }

data class CompatibilitySettings(
    val fixerEnabled: Boolean = false,
    val greekTransliterationMode: GreekTransliterationMode = GreekTransliterationMode.READABLE,
    val emojiMode: EmojiMode = EmojiMode.SAFE_REPLACE,
    val selectedPackages: Set<String> = emptySet(),
    val supportedEmoji: Set<String> = emptySet(),
    val unsupportedEmoji: Set<String> = emptySet(),
    val advancedCategories: Boolean = false,
    val cloneVisibility: CloneVisibility = CloneVisibility.SILENT,
)
