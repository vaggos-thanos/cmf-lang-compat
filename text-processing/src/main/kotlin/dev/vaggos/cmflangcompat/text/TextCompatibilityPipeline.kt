package dev.vaggos.cmflangcompat.text

class TextCompatibilityPipeline(
    processors: List<TextProcessor>,
) : TextProcessor {
    private val processors = processors.toList()

    override fun process(input: String): String =
        processors.fold(input) { compatibleText, processor -> processor.process(compatibleText) }
}
