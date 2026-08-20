package dev.vaggos.cmflangcompat.text

fun interface GraphemeSegmenter {
    fun segments(input: String): List<String>
}
