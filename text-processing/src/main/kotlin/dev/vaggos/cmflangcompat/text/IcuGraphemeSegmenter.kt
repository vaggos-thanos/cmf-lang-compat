package dev.vaggos.cmflangcompat.text

import com.ibm.icu.text.BreakIterator
import com.ibm.icu.util.ULocale

class IcuGraphemeSegmenter : GraphemeSegmenter {
    override fun segments(input: String): List<String> {
        if (input.isEmpty()) return emptyList()
        val iterator = BreakIterator.getCharacterInstance(ULocale.ROOT)
        iterator.setText(input)
        val result = mutableListOf<String>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            result += input.substring(start, end)
            start = end
            end = iterator.next()
        }
        return result
    }
}
