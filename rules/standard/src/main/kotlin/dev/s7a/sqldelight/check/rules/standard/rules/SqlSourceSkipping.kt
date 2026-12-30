package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.sqlQuotedEndAt

internal fun String.skipLineComment(start: Int): Int {
    val newline = indexOf('\n', startIndex = start + 2)
    return if (newline == -1) length else newline + 1
}

internal fun String.skipBlockComment(start: Int): Int {
    val end = indexOf("*/", startIndex = start + 2)
    return if (end == -1) length else end + 2
}

internal fun String.skipWhitespaceAndComments(offset: Int, end: Int): Int {
    var index = offset
    while (index < end) {
        index =
            when {
                this[index].isWhitespace() -> index + 1
                startsWith("--", index) -> skipLineComment(index)
                startsWith("/*", index) -> skipBlockComment(index)
                else -> break
            }
    }
    return index
}

/** The end of the last SQL expression, excluding comments and whitespace. */
internal fun String.sqlCodeEnd(start: Int, end: Int): Int {
    var index = start
    var last = start
    while (index < end) {
        index = skipWhitespaceAndComments(index, end)
        if (index >= end) break
        index = sqlQuotedEndAt(index) ?: (index + 1)
        last = index
    }
    return last
}

internal fun Char.isIdentifierStart(): Boolean = this == '_' || isLetter()

internal fun Char.isIdentifierPart(): Boolean = this == '_' || isLetterOrDigit()

/** Calls [action] for ranges of SQL text outside literals, including comments. */
internal inline fun String.forEachUnquotedRange(action: (Int, Int) -> Unit) {
    var start = 0
    var index = 0
    while (index < length) {
        val end = sqlQuotedEndAt(index)
        index =
            when {
                end != null -> {
                    action(start, index)
                    start = end
                    end
                }
                startsWith("--", index) -> skipLineComment(index)
                startsWith("/*", index) -> skipBlockComment(index)
                else -> index + 1
            }
    }
    action(start, length)
}
