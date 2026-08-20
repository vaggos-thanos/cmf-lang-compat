package dev.vaggos.cmflangcompat.text

data class EmojiSupport(
    val supported: Set<String> = emptySet(),
    val unsupported: Set<String> = emptySet(),
)
