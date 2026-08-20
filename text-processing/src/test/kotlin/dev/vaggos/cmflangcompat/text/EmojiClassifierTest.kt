package dev.vaggos.cmflangcompat.text

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class EmojiClassifierTest {
    private val classifier = EmojiClassifier()

    @ParameterizedTest
    @ValueSource(strings = ["👨‍👩‍👧‍👦", "👩🏽‍💻", "🇬🇷", "1️⃣", "👍🏽", "❤️", "❤", "🔥"])
    fun `recognizes complete emoji grapheme shapes`(input: String) {
        assertTrue(classifier.isEmojiSequence(input))
    }

    @ParameterizedTest
    @ValueSource(strings = ["e\u0301", "#", "™", "\uFE0F", "🇬", "A‍B", "\uD83D"])
    fun `rejects non emoji and incomplete sequence shapes`(input: String) {
        assertFalse(classifier.isEmojiSequence(input))
    }
}
