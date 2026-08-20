package dev.vaggos.cmflangcompat.text

class EmojiSanitizer(
    private val mode: EmojiMode,
    private val support: EmojiSupport = EmojiSupport(),
    private val segmenter: GraphemeSegmenter = IcuGraphemeSegmenter(),
    private val classifier: EmojiClassifier = EmojiClassifier(),
) : TextProcessor {
    override fun process(input: String): String {
        if (mode == EmojiMode.PASS_THROUGH || input.isEmpty()) return input

        val segments = segmenter.segments(input)
        val output = StringBuilder(input.length)
        var skipNextHorizontalWhitespace = false

        segments.forEachIndexed { index, grapheme ->
            if (skipNextHorizontalWhitespace) {
                skipNextHorizontalWhitespace = false
                if (grapheme.isHorizontalWhitespace()) return@forEachIndexed
            }

            if (!classifier.isEmojiSequence(grapheme)) {
                output.append(grapheme)
                return@forEachIndexed
            }

            val replacement = when {
                grapheme in support.supported -> grapheme
                grapheme in support.unsupported -> ""
                mode == EmojiMode.STRIP_UNSUPPORTED -> ""
                else -> replacementFor(grapheme).orEmpty()
            }
            output.append(replacement)

            if (
                replacement.isEmpty() &&
                output.lastOrNull()?.isHorizontalWhitespace() == true &&
                segments.getOrNull(index + 1)?.isHorizontalWhitespace() == true
            ) {
                skipNextHorizontalWhitespace = true
            }
        }
        return output.toString()
    }

    private fun replacementFor(grapheme: String): String? {
        val withoutPresentation = grapheme.replace("\uFE0F", "")
        return when (withoutPresentation) {
            "😂", "🤣", "😅" -> ":D"
            "🙂", "😊" -> ":)"
            "😢", "😭" -> ":("
            "😉" -> ";)"
            "❤" -> "<3"
            "✅" -> "[OK]"
            "❌" -> "[X]"
            "⚠" -> "[!]"
            "🔥" -> "[fire]"
            "🎉" -> "[party]"
            else -> when (withoutPresentation.withoutSkinTone()) {
                "👍" -> "[OK]"
                "👎" -> "[NO]"
                else -> null
            }
        }
    }
}

private fun String.isHorizontalWhitespace(): Boolean = isNotEmpty() && all { it == ' ' || it == '\t' }

private fun Char.isHorizontalWhitespace(): Boolean = this == ' ' || this == '\t'

private fun String.withoutSkinTone(): String = buildString(length) {
    var index = 0
    while (index < this@withoutSkinTone.length) {
        val codePoint = this@withoutSkinTone.codePointAt(index)
        if (codePoint !in 0x1F3FB..0x1F3FF) appendCodePoint(codePoint)
        index += Character.charCount(codePoint)
    }
}
