package dev.vaggos.cmflangcompat.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class GreekTransliteratorTest {
    @ParameterizedTest
    @CsvSource(
        "Γιώργος,Giorgos",
        "Καλημέρα,Kalimera",
        "Θανάσης,Thanasis",
        "Χρήστος,Xristos",
        "Πού είσαι;,Pou eisai?",
        "Θα έρθω σε λίγο,Tha ertho se ligo",
        "Αύριο,Avrio",
        "Ευχαριστώ,Efcharisto",
        "Μπάμπης,Babis",
        "Ντίνος,Dinos",
        "Αγγελική,Angeliki",
        "Ψάχνω,Psachno",
        "Ξέχασα,Ksechasa",
    )
    fun `readable mode transliterates required Greek examples`(input: String, expected: String) {
        assertEquals(expected, GreekTransliterator().process(input))
    }

    @Test
    fun `detector recognizes Greek blocks but not Latin combining text`() {
        assertTrue(GreekDetector.containsGreek("English και Ελληνικά"))
        assertTrue(GreekDetector.containsGreek("ᾍ"))
        assertFalse(GreekDetector.containsGreek("Cafe\u0301 😀"))
    }

    @Test
    fun `processing preserves non Greek UTF-16 content exactly`() {
        val latinDecomposed = "Cafe\u0301"
        val input = "$latinDecomposed https://x.test/δοκιμή?q=😀  42"

        assertEquals(
            "$latinDecomposed https://x.test/dokimi?q=😀  42",
            GreekTransliterator().process(input),
        )
    }

    @Test
    fun `literal mode avoids phonetic digraph rules`() {
        assertEquals(
            "Mpairaki",
            GreekTransliterator(GreekTransliterationMode.LITERAL).process("Μπαιράκι"),
        )
    }

    @Test
    fun `empty input and final sigma remain deterministic`() {
        assertEquals("", GreekTransliterator().process(""))
        assertEquals("Odysseas", GreekTransliterator().process("Οδυσσέας"))
    }
}
