package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatterns
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.api.sqlQuotedEndAt

internal data class SqlToken(
    val text: String,
    val startOffset: Int,
    val endOffset: Int,
) {
    val normalizedText: String = text.lowercase()
}

/** Start scanning at a known token boundary, preserving absolute source offsets. */
internal fun String.sqlTokens(startOffset: Int = 0): Sequence<SqlToken> =
    sequence {
        var index = startOffset
        while (index < length) {
            val quotedEnd = sqlQuotedEndAt(index)
            index =
                when {
                    quotedEnd != null -> quotedEnd
                    startsWith("--", index) -> skipLineComment(index)
                    startsWith("/*", index) -> skipBlockComment(index)
                    this@sqlTokens[index].isIdentifierStart() -> {
                        val start = index
                        index++
                        while (index < length && this@sqlTokens[index].isIdentifierPart()) {
                            index++
                        }
                        if (getOrNull(start - 1) != ':' || getOrNull(start - 2) == ':') {
                            yield(SqlToken(text = substring(start, index), startOffset = start, endOffset = index))
                        }
                        index
                    }
                    else -> index + 1
                }
        }
    }

internal fun String.identifierTokenAt(offset: Int): SqlToken? {
    if (offset !in indices || !this[offset].isIdentifierStart()) return null
    var end = offset + 1
    while (end < length && this[end].isIdentifierPart()) {
        end++
    }
    return SqlToken(text = substring(offset, end), startOffset = offset, endOffset = end)
}

internal fun SqlToken.isTerm(term: SqlDialectSourceTerm): Boolean =
    normalizedText == term.normalizedText

internal fun SqlToken.matches(
    sourcePatterns: SqlDialectSourcePatterns,
    role: SqlDialectSourcePatternRole,
): Boolean =
    sourcePatterns.matches(role, listOf(normalizedText))

internal fun List<SqlToken>.containsTermPair(
    first: SqlDialectSourceTerm,
    second: SqlDialectSourceTerm,
): Boolean =
    asSequence()
        .zipWithNext()
        .any { [left, right] -> left.isTerm(first) && right.isTerm(second) }

internal fun List<SqlToken>.firstTermAfter(
    startIndex: Int,
    statementEnd: Int,
    term: SqlDialectSourceTerm,
): SqlToken? {
    for (index in startIndex until size) {
        val token = this[index]
        if (token.startOffset >= statementEnd) break
        if (token.isTerm(term)) return token
    }
    return null
}

internal fun List<SqlToken>.firstBoundaryOffsetAfter(
    startIndex: Int,
    statementEnd: Int,
    sourcePatterns: SqlDialectSourcePatterns,
    role: SqlDialectSourcePatternRole,
): Int =
    firstBoundaryOffsetAfter(startIndex, statementEnd, sourcePatterns, setOf(role))

internal fun List<SqlToken>.firstBoundaryOffsetAfter(
    startIndex: Int,
    statementEnd: Int,
    sourcePatterns: SqlDialectSourcePatterns,
    roles: Set<SqlDialectSourcePatternRole>,
): Int {
    for (index in startIndex until size) {
        val offset = this[index].startOffset
        if (offset >= statementEnd) break
        if (roles.any { role -> sourcePatterns.matches(role, normalizedTextsFrom(index)) }) return offset
    }
    return statementEnd
}

internal fun List<SqlToken>.lastTermBefore(
    offset: Int,
    terms: Set<SqlDialectSourceTerm>,
): SqlDialectSourceTerm? =
    asSequence()
        .takeWhile { token -> token.startOffset < offset }
        .mapNotNull { token -> terms.firstOrNull { term -> token.isTerm(term) } }
        .lastOrNull()

// A dialect pattern consumes only a prefix. Avoid copying the rest of the
// file for every candidate boundary.
internal fun List<SqlToken>.normalizedTextsFrom(start: Int): List<String> =
    object : AbstractList<String>() {
        override val size: Int = this@normalizedTextsFrom.size - start

        override fun get(index: Int): String = this@normalizedTextsFrom[start + index].normalizedText
    }
