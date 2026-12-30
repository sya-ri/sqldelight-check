package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.sqlQuotedEndAt

internal data class SqlCharacter(
    val value: Char,
    val offset: Int,
)

/** [startOffset] must be a known SQL boundary outside any comment or quoted text. */
internal fun String.sqlCharacters(startOffset: Int = 0): Sequence<SqlCharacter> =
    sequence {
        var index = startOffset
        while (index < length) {
            val current = this@sqlCharacters[index]
            val quotedEnd = sqlQuotedEndAt(index)
            index =
                when {
                    quotedEnd != null -> quotedEnd
                    startsWith("--", index) -> skipLineComment(index)
                    startsWith("/*", index) -> skipBlockComment(index)
                    else -> {
                        yield(SqlCharacter(current, index))
                        index + 1
                    }
                }
        }
    }

internal fun String.statementEndAfter(offset: Int): Int =
    sqlCharacters(offset)
        .firstOrNull { character -> character.value == ';' }
        ?.offset
        ?: length

internal fun String.statementEndOffsets(includeGroupMembers: Boolean): List<Int> {
    var depth = 0
    var inGroup = false
    val offsets = mutableListOf<Int>()
    sqlCharacters().forEach { character ->
        when (character.value) {
            '(' -> depth++
            ')' -> depth = (depth - 1).coerceAtLeast(0)
            '{' -> if (depth == 0) inGroup = true
            '}' -> if (depth == 0 && inGroup) {
                inGroup = false
                offsets += character.offset
            }
            ';' -> if (depth == 0 && (!inGroup || includeGroupMembers)) offsets += character.offset
        }
    }
    return offsets
}

internal fun String.sqlParenthesisDepthAt(offset: Int): Int {
    var depth = 0
    sqlCharacters()
        .takeWhile { character -> character.offset < offset }
        .forEach { character ->
            when (character.value) {
                '(' -> depth++
                ')' -> if (depth > 0) depth--
            }
        }
    return depth
}

/**
 * Computes the parenthesis depth at every position in a single O(N) pass.
 *
 * The returned array has size `length + 1`. `result[i]` equals the number of unmatched `(`
 * characters that appear before offset `i` in non-quoted, non-comment SQL text — the same
 * value that [sqlParenthesisDepthAt] would return for that offset.
 * Positions inside quoted strings or block comments retain the depth current at the start
 * of the quoted section.
 *
 * Pre-computing once and using O(1) array lookups is preferable to repeated
 * [sqlParenthesisDepthAt] calls inside loops.
 */
internal fun String.computeParenthesisDepths(): IntArray {
    val depths = IntArray(length + 1)
    var depth = 0
    var nextIndex = 0
    sqlCharacters().forEach { character ->
        while (nextIndex <= character.offset) {
            depths[nextIndex++] = depth
        }
        when (character.value) {
            '(' -> depth++
            ')' -> if (depth > 0) depth--
        }
    }
    while (nextIndex <= length) {
        depths[nextIndex++] = depth
    }
    return depths
}

internal fun String.previousSqlCharacterBefore(offset: Int): SqlCharacter? =
    sqlCharacters()
        .takeWhile { character -> character.offset < offset }
        .filterNot { character -> character.value.isWhitespace() }
        .lastOrNull()

internal fun String.nextSqlCharacterAfter(offset: Int): SqlCharacter? =
    sqlCharacters(offset)
        .firstOrNull { character -> !character.value.isWhitespace() }

internal fun String.matchingClosingParenthesisOffset(openOffset: Int): Int? {
    return matchingClosingDelimiterOffset(openOffset, open = '(', close = ')')
}

internal fun String.matchingClosingBraceOffset(openOffset: Int): Int? {
    return matchingClosingDelimiterOffset(openOffset, open = '{', close = '}')
}

private fun String.matchingClosingDelimiterOffset(
    openOffset: Int,
    open: Char,
    close: Char,
): Int? {
    if (getOrNull(openOffset) != open) return null

    var depth = 0
    sqlCharacters(openOffset)
        .forEach { character ->
            when (character.value) {
                open -> depth++
                close -> {
                    depth--
                    if (depth == 0) return character.offset
                }
            }
        }
    return null
}
