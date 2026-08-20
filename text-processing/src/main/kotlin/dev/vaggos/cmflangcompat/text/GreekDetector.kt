package dev.vaggos.cmflangcompat.text

object GreekDetector {
    fun containsGreek(input: CharSequence): Boolean {
        var index = 0
        while (index < input.length) {
            val codePoint = Character.codePointAt(input, index)
            if (isGreek(codePoint)) return true
            index += Character.charCount(codePoint)
        }
        return false
    }

    internal fun isGreek(codePoint: Int): Boolean =
        codePoint in 0x0370..0x03FF || codePoint in 0x1F00..0x1FFF
}
