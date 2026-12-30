package dev.s7a.sqldelight.check.api

/**
 * Returns the offset immediately after a SQL quoted range that starts at [start].
 *
 * The scanner treats doubled quote characters as escaped quotes, except for
 * backtick-quoted identifiers where the first closing backtick ends the range.
 */
public fun String.skipSqlQuoted(
    start: Int,
    quote: Char,
): Int {
    var index = start + 1
    while (index < length) {
        if (this[index] == quote) {
            if (quote != '`' && index + 1 < length && this[index + 1] == quote) {
                index += 2
            } else {
                return index + 1
            }
        } else {
            index++
        }
    }
    return length
}

/**
 * Returns the offset immediately after a bracket-quoted SQL identifier.
 *
 * Doubled closing brackets are treated as escaped bracket characters inside
 * the quoted identifier.
 */
public fun String.skipSqlBracketQuoted(start: Int): Int {
    var index = start + 1
    while (index < length) {
        if (this[index] == ']') {
            if (index + 1 < length && this[index + 1] == ']') {
                index += 2
            } else {
                return index + 1
            }
        } else {
            index++
        }
    }
    return length
}

/**
 * Returns the exclusive end offset of a string literal or quoted identifier
 * starting at [start], or null when the character does not start a quoted range.
 * Supports SQL quotes, bracketed names and PostgreSQL dollar-quoted strings.
 * Unterminated ranges extend to the end of the source.
 */
public fun String.sqlQuotedEndAt(start: Int): Int? =
    when (val quote = getOrNull(start)) {
        '\'', '"', '`' -> skipSqlQuoted(start, quote)
        '[' -> skipSqlBracketQuoted(start)
        '$' -> skipDollarQuoted(start)
        else -> null
    }

private fun String.skipDollarQuoted(start: Int): Int? {
    val endOfTag = indexOf('$', startIndex = start + 1)
    if (endOfTag == -1) return null
    val tag = substring(start + 1, endOfTag)
    if (tag.isNotEmpty() && tag.first() != '_' && !tag.first().isLetter()) return null
    if (tag.any { character -> character != '_' && !character.isLetterOrDigit() }) return null

    val delimiter = substring(start, endOfTag + 1)
    val end = indexOf(delimiter, startIndex = endOfTag + 1)
    return if (end == -1) length else end + delimiter.length
}
