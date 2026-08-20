package dev.vaggos.cmflangcompat.text

import com.ibm.icu.text.UnicodeSet

class EmojiClassifier {
    fun isEmojiSequence(grapheme: String): Boolean {
        if (grapheme.isEmpty()) return false
        val codePoints = grapheme.codePoints().toArray()
        if (codePoints.size == 2 && codePoints.all(REGIONAL_INDICATORS::contains)) return true
        if (isKeycap(codePoints)) return true
        if (!EXTENDED_PICTOGRAPHIC.contains(codePoints.first())) return false
        if (codePoints.first() in TEXT_DEFAULT_SYMBOLS && VS16 !in codePoints) return false

        var index = 1
        var expectsPictograph = false
        while (index < codePoints.size) {
            val codePoint = codePoints[index]
            when {
                expectsPictograph && EXTENDED_PICTOGRAPHIC.contains(codePoint) -> expectsPictograph = false
                expectsPictograph -> return false
                codePoint == ZERO_WIDTH_JOINER -> expectsPictograph = true
                VARIATION_SELECTORS.contains(codePoint) -> Unit
                EMOJI_MODIFIERS.contains(codePoint) -> Unit
                isCombining(codePoint) -> Unit
                else -> return false
            }
            index++
        }
        return !expectsPictograph
    }

    private fun isKeycap(codePoints: IntArray): Boolean {
        if (codePoints.size !in 2..3 || codePoints.last() != COMBINING_KEYCAP) return false
        if (codePoints.first() !in KEYCAP_BASES) return false
        return codePoints.size == 2 || codePoints[1] == VS16
    }

    private companion object {
        const val ZERO_WIDTH_JOINER = 0x200D
        const val VS16 = 0xFE0F
        const val COMBINING_KEYCAP = 0x20E3
        val KEYCAP_BASES = setOf('#'.code, '*'.code) + ('0'.code..'9'.code)
        val TEXT_DEFAULT_SYMBOLS = setOf(0x00A9, 0x00AE, 0x2122)
        val REGIONAL_INDICATORS = UnicodeSet("[:Regional_Indicator:]").freeze()
        val EXTENDED_PICTOGRAPHIC = UnicodeSet("[:Extended_Pictographic:]").freeze()
        val EMOJI_MODIFIERS = UnicodeSet("[:Emoji_Modifier:]").freeze()
        val VARIATION_SELECTORS = UnicodeSet("[:Variation_Selector:]").freeze()
    }
}

private fun isCombining(codePoint: Int): Boolean = when (Character.getType(codePoint)) {
    Character.NON_SPACING_MARK.toInt(),
    Character.COMBINING_SPACING_MARK.toInt(),
    Character.ENCLOSING_MARK.toInt(),
    -> true
    else -> false
}
