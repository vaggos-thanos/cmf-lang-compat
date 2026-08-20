package dev.vaggos.cmflangcompat.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TextCompatibilityPipelineTest {
    @Test
    fun `runs Greek and emoji processors in configured order`() {
        val pipeline = TextCompatibilityPipeline(
            listOf(
                GreekTransliterator(),
                EmojiSanitizer(EmojiMode.SAFE_REPLACE),
            ),
        )

        assertEquals(
            "Giorgos: Tha ertho se ligo :D",
            pipeline.process("Γιώργος: Θα έρθω σε λίγο 😅"),
        )
    }

    @Test
    fun `preserves unrelated text and locally supported emoji`() {
        val pipeline = TextCompatibilityPipeline(
            listOf(
                GreekTransliterator(),
                EmojiSanitizer(
                    EmojiMode.SAFE_REPLACE,
                    EmojiSupport(supported = setOf("👩🏽‍💻")),
                ),
            ),
        )
        val latinDecomposed = "Cafe\u0301"

        assertEquals("$latinDecomposed  42", pipeline.process("$latinDecomposed  42"))
        assertEquals("Kalimera 👩🏽‍💻", pipeline.process("Καλημέρα 👩🏽‍💻"))
    }

    @Test
    fun `accepts future processors without changing consumers`() {
        val appendA = TextProcessor { "$it-A" }
        val appendB = TextProcessor { "$it-B" }

        assertEquals("input-A-B", TextCompatibilityPipeline(listOf(appendA, appendB)).process("input"))
    }
}
