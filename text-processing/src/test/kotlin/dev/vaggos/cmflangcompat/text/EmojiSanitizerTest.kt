package dev.vaggos.cmflangcompat.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class EmojiSanitizerTest {
    @ParameterizedTest
    @CsvSource(
        "😂,:D", "🤣,:D", "😅,:D", "🙂,:)", "😊,:)", "😢,:(", "😭,:(", "😉,;)",
        "❤,<3", "❤️,<3", "👍,[OK]", "👍🏽,[OK]", "👎,[NO]", "👎🏻,[NO]", "✅,[OK]",
        "❌,[X]", "⚠,[!]", "⚠️,[!]", "🔥,[fire]", "🎉,[party]",
    )
    fun `safe replace uses documented readable mappings`(input: String, expected: String) {
        assertEquals(expected, sanitizer(EmojiMode.SAFE_REPLACE).process(input))
    }

    @Test
    fun `fresh safe mode removes unknown emoji as complete graphemes`() {
        assertEquals("A B", sanitizer(EmojiMode.SAFE_REPLACE).process("A 👨‍👩‍👧‍👦 B"))
        assertEquals("before,after", sanitizer(EmojiMode.SAFE_REPLACE).process("before,🇬🇷after"))
    }

    @Test
    fun `strip mode removes mapped and unknown unsupported emoji`() {
        assertEquals("A B", sanitizer(EmojiMode.STRIP_UNSUPPORTED).process("A 😂👨‍👩‍👧‍👦 B"))
        assertEquals("A\n  B", sanitizer(EmojiMode.STRIP_UNSUPPORTED).process("A\n🔥  B"))
    }

    @Test
    fun `supported exact graphemes pass and unsupported decisions win over mappings`() {
        assertEquals(
            "👍🏽 👩🏽‍💻",
            sanitizer(
                EmojiMode.SAFE_REPLACE,
                supported = setOf("👍🏽", "👩🏽‍💻"),
                unsupported = setOf("👍"),
            ).process("👍🏽 👩🏽‍💻"),
        )
        assertEquals("", sanitizer(EmojiMode.SAFE_REPLACE, unsupported = setOf("😂")).process("😂"))
    }

    @Test
    fun `pass through and non emoji formatting remain byte exact`() {
        val input = "  Cafe\u0301\nhttps://x.test/a  b 👨‍👩‍👧‍👦 \uD83D"
        assertEquals(input, sanitizer(EmojiMode.PASS_THROUGH).process(input))
        assertEquals("https://x.test/a  b", sanitizer(EmojiMode.STRIP_UNSUPPORTED).process("https://x.test/a  b"))
    }

    private fun sanitizer(
        mode: EmojiMode,
        supported: Set<String> = emptySet(),
        unsupported: Set<String> = emptySet(),
    ) = EmojiSanitizer(mode, EmojiSupport(supported, unsupported))
}
