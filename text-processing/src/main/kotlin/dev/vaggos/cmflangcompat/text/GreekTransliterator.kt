package dev.vaggos.cmflangcompat.text

import java.text.Normalizer
import java.util.Locale

class GreekTransliterator(
    private val mode: GreekTransliterationMode = GreekTransliterationMode.READABLE,
) : TextProcessor {
    override fun process(input: String): String {
        if (input.isEmpty()) return input

        val output = StringBuilder(input.length)
        var index = 0
        var previousWasGreek = false
        while (index < input.length) {
            val codePoint = input.codePointAt(index)
            if (!GreekDetector.isGreek(codePoint)) {
                if (codePoint == ';'.code && previousWasGreek) {
                    output.append('?')
                } else {
                    output.appendCodePoint(codePoint)
                }
                previousWasGreek = false
                index += Character.charCount(codePoint)
                continue
            }

            val units = mutableListOf<GreekUnit>()
            while (index < input.length) {
                val base = input.codePointAt(index)
                if (!GreekDetector.isGreek(base)) break
                val start = index
                index += Character.charCount(base)
                while (index < input.length && isCombiningMark(input.codePointAt(index))) {
                    index += Character.charCount(input.codePointAt(index))
                }
                units += GreekUnit.from(input.substring(start, index))
            }
            output.append(transliterateUnits(units))
            previousWasGreek = true
        }
        return output.toString()
    }

    private fun transliterateUnits(units: List<GreekUnit>): String {
        val output = StringBuilder(units.size * 2)
        var index = 0
        while (index < units.size) {
            val current = units[index]
            val next = units.getOrNull(index + 1)
            val pair = next?.takeUnless { it.hasDiaeresis }?.let { current.letter + it.letter }
            val readable = if (mode == GreekTransliterationMode.READABLE) {
                readablePair(pair, units.getOrNull(index + 2)?.letter)
            } else {
                null
            }

            if (readable != null) {
                output.append(applyCase(readable, current, next!!))
                index += 2
            } else {
                output.append(singleLetter(current))
                index++
            }
        }
        return output.toString()
    }

    private fun readablePair(pair: String?, following: String?): String? = when (pair) {
        "ου" -> "ou"
        "αι" -> "ai"
        "ει" -> "ei"
        "οι" -> "oi"
        "μπ" -> "b"
        "ντ" -> "d"
        "γκ" -> "g"
        "γγ" -> "ng"
        "τσ" -> "ts"
        "τζ" -> "tz"
        "αυ" -> if (following in VOICELESS) "af" else "av"
        "ευ" -> if (following in VOICELESS) "ef" else "ev"
        else -> null
    }

    private fun singleLetter(unit: GreekUnit): String {
        if (unit.uppercase && unit.letter == "χ") return "X"
        val mapped = LETTERS[unit.letter] ?: unit.letter
        return if (unit.uppercase) mapped.replaceFirstChar { it.titlecase(Locale.ROOT) } else mapped
    }

    private fun applyCase(value: String, first: GreekUnit, second: GreekUnit): String = when {
        first.uppercase && second.uppercase -> value.uppercase(Locale.ROOT)
        first.uppercase -> value.replaceFirstChar { it.titlecase(Locale.ROOT) }
        else -> value
    }

    private data class GreekUnit(
        val letter: String,
        val uppercase: Boolean,
        val hasDiaeresis: Boolean,
    ) {
        companion object {
            fun from(source: String): GreekUnit {
                val normalized = Normalizer.normalize(source, Normalizer.Form.NFD)
                val base = normalized.codePoints().filter { !isCombiningMark(it) }.findFirst().orElseThrow()
                return GreekUnit(
                    letter = String(Character.toChars(base)).lowercase(Locale.ROOT),
                    uppercase = Character.isUpperCase(base),
                    hasDiaeresis = normalized.codePoints().anyMatch { it == 0x0308 },
                )
            }
        }
    }

    private companion object {
        val VOICELESS = setOf("θ", "κ", "ξ", "π", "σ", "ς", "τ", "φ", "χ", "ψ")
        val LETTERS = mapOf(
            "α" to "a", "β" to "v", "γ" to "g", "δ" to "d", "ε" to "e",
            "ζ" to "z", "η" to "i", "θ" to "th", "ι" to "i", "κ" to "k",
            "λ" to "l", "μ" to "m", "ν" to "n", "ξ" to "ks", "ο" to "o",
            "π" to "p", "ρ" to "r", "σ" to "s", "ς" to "s", "τ" to "t",
            "υ" to "y", "φ" to "f", "χ" to "ch", "ψ" to "ps", "ω" to "o",
        )
    }
}

private fun isCombiningMark(codePoint: Int): Boolean = when (Character.getType(codePoint)) {
    Character.NON_SPACING_MARK.toInt(),
    Character.COMBINING_SPACING_MARK.toInt(),
    Character.ENCLOSING_MARK.toInt(),
    -> true
    else -> false
}
