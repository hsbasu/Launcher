package org.fossify.home.helpers

const val DRAWER_ALPHABET = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ"

fun sectionLetter(normalizedTitle: String): Char =
    normalizedTitle.trimStart().firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

fun sectionStarts(letters: List<Char>): Map<Char, Int> = buildMap {
    letters.forEachIndexed { position, letter -> putIfAbsent(letter, position) }
}
