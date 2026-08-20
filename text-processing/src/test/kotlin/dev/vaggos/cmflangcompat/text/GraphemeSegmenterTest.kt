package dev.vaggos.cmflangcompat.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.junit.jupiter.api.Test

class GraphemeSegmenterTest {
    private val segmenter = IcuGraphemeSegmenter()

    @ParameterizedTest
    @ValueSource(strings = ["👨‍👩‍👧‍👦", "👩🏽‍💻", "🇬🇷", "1️⃣", "👍🏽", "❤️", "e\u0301", "α\u0301"])
    fun `returns one extended grapheme for an atomic sequence`(input: String) {
        assertEquals(listOf(input), segmenter.segments(input))
    }

    @Test
    fun `segments adjacent content without changing source substrings`() {
        assertEquals(listOf("A", "👩🏽‍💻", "🇬🇷", "B"), segmenter.segments("A👩🏽‍💻🇬🇷B"))
        assertEquals(listOf("🇬🇷", "🇨🇾", "X"), segmenter.segments("🇬🇷🇨🇾X"))
    }

    @Test
    fun `does not crash or repair malformed UTF-16`() {
        val malformed = "A\uD83DB\uDC00C"
        assertEquals(malformed, segmenter.segments(malformed).joinToString(""))
    }
}
