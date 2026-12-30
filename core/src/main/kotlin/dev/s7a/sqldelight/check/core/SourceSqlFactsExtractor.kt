package dev.s7a.sqldelight.check.core

import dev.s7a.sqldelight.check.api.SourceFile
import dev.s7a.sqldelight.check.api.SourcePosition
import dev.s7a.sqldelight.check.api.SourceRange
import dev.s7a.sqldelight.check.api.SqlDialect
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.AliasBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.JoinModifier
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.TableReferenceBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatterns
import dev.s7a.sqldelight.check.api.sqlQuotedEndAt
import dev.s7a.sqldelight.check.rule.api.SqlFacts
import dev.s7a.sqldelight.check.rule.api.SqlJoinFacts
import dev.s7a.sqldelight.check.rule.api.SqlQualifiedReferenceFacts
import dev.s7a.sqldelight.check.rule.api.SqlResultColumnFacts
import dev.s7a.sqldelight.check.rule.api.SqlSelectFacts
import dev.s7a.sqldelight.check.rule.api.SqlStatementFacts
import dev.s7a.sqldelight.check.rule.api.SqlStatementKind
import dev.s7a.sqldelight.check.rule.api.SqlTableReferenceFacts
import java.util.ArrayDeque

/**
 * Conservative source scanner that populates stable SQL facts.
 *
 * This scanner is intentionally limited to facts that can be derived without
 * pretending to resolve names. SQLDelight-backed adapters can replace or enrich
 * this output while preserving the public rule-api model.
 */
internal object SourceSqlFactsExtractor {
    fun extract(
        file: SourceFile,
        dialect: SqlDialect,
        phaseTrace: ((AnalysisPhase, Long) -> Unit)? = null,
    ): SqlFacts {
        val content = file.content
        val scanner = measurePhase(phaseTrace, AnalysisPhase.Tokenization) { SqlSourceScanner(content) }
        if (scanner.sqlTokens().isEmpty()) return SqlFacts()

        val statements =
            measurePhase(phaseTrace, AnalysisPhase.FactExtraction) {
                scanner
                    .statementRanges()
                    .mapNotNull { range -> scanner.statementFacts(range, dialect.sourcePatterns) }
                    .toList()
            }
        return SqlFacts(statements = statements)
    }

    private fun SqlSourceScanner.statementFacts(
        range: OffsetRange,
        sourcePatterns: SqlDialectSourcePatterns,
    ): SqlStatementFacts? {
        val statementTokens = tokensIn(range)
        val leading = statementTokens.leadingSqlToken(content) ?: return null
        val kind = leading.statementKind(statementTokens)
        val select = if (kind == SqlStatementKind.Select) selectFacts(leading, range, statementTokens, sourcePatterns) else null
        val tables = tableReferences(range, statementTokens, sourcePatterns)
        val joins = joinFacts(range, statementTokens, tables, sourcePatterns)
        val qualifiedReferences = qualifiedReferences(range, statementTokens)
        return SqlStatementFacts(
            kind = kind,
            range = sourceRange(range.startOffset, range.endOffset),
            select = select,
            tableReferences = tables,
            joins = joins,
            qualifiedReferences = qualifiedReferences,
        )
    }

    private fun List<SqlToken>.leadingSqlToken(content: String): SqlToken? {
        val first = firstOrNull() ?: return null
        val offset = content.nextNonWhitespaceOffset(first.endOffset) ?: return first
        if (content[offset] != ':' || offset == content.lastIndex) return first
        val next = content[offset + 1]
        if (next == ':' || next.isIdentifierStart()) return first
        return getOrNull(1) ?: first
    }

    private fun SqlToken.statementKind(statementTokens: List<SqlToken>): SqlStatementKind =
        when (normalizedText) {
            "select" -> SqlStatementKind.Select
            "with" -> if (statementTokens.any { token -> token.isKeyword("select") }) SqlStatementKind.Select else SqlStatementKind.Other
            "insert" -> SqlStatementKind.Insert
            "update" -> SqlStatementKind.Update
            "delete" -> SqlStatementKind.Delete
            "create" -> SqlStatementKind.Create
            "alter" -> SqlStatementKind.Alter
            "drop" -> SqlStatementKind.Drop
            else -> SqlStatementKind.Other
        }

    private fun SqlSourceScanner.selectFacts(
        leading: SqlToken,
        range: OffsetRange,
        statementTokens: List<SqlToken>,
        sourcePatterns: SqlDialectSourcePatterns,
    ): SqlSelectFacts? {
        val selectToken =
            if (leading.isKeyword("select")) {
                leading
            } else {
                statementTokens.firstOrNull { token -> token.isKeyword("select") && parenthesisDepthAt(token.startOffset) == 0 }
                    ?: return null
            }
        val selectDepth = parenthesisDepthAt(selectToken.startOffset)
        val fromToken =
            statementTokens.firstOrNull { token ->
                token.startOffset > selectToken.endOffset &&
                    token.startOffset < range.endOffset &&
                    token.isKeyword("from") &&
                    parenthesisDepthAt(token.startOffset) == selectDepth
            } ?: return null

        val columns = resultColumns(selectToken.endOffset, fromToken.startOffset, selectDepth, sourcePatterns)
        return SqlSelectFacts(
            selectListRange = sourceRange(selectToken.startOffset, fromToken.startOffset),
            resultColumns = columns,
        )
    }

    private fun SqlSourceScanner.resultColumns(
        startOffset: Int,
        endOffset: Int,
        depth: Int,
        sourcePatterns: SqlDialectSourcePatterns,
    ): List<SqlResultColumnFacts> =
        splitTopLevelSegments(startOffset, endOffset, depth)
            .map { segment ->
                val text = content.substring(segment.startOffset, segment.endOffset)
                val tokens = tokensIn(segment)
                val last = tokens.lastOrNull()
                SqlResultColumnFacts(
                    range = sourceRange(segment.startOffset, segment.endOffset),
                    alias =
                        if (last != null && parenthesisDepthAt(last.startOffset) == depth) {
                            tokens.aliasText(content, sourcePatterns)
                        } else {
                            null
                        },
                    wildcard = text.trim() == "*" || text.trim().endsWith(".*"),
                )
            }

    private fun List<SqlToken>.aliasText(content: String, sourcePatterns: SqlDialectSourcePatterns): String? {
        if (size < 2) return null
        val last = last()
        val previous = this[lastIndex - 1]
        if (previous.isKeyword("as")) return last.text
        if (sourcePatterns.matches(AliasBoundary, last)) return null
        var end = last.startOffset
        while (end > previous.endOffset && content[end - 1].isWhitespace()) end--
        if (end == last.startOffset || content[end - 1] in ".:+-*/%|&^<>=!~") return null
        return last.text
    }

    private fun SqlSourceScanner.tableReferences(
        range: OffsetRange,
        statementTokens: List<SqlToken>,
        sourcePatterns: SqlDialectSourcePatterns,
    ): List<SqlTableReferenceFacts> {
        val references = mutableListOf<SqlTableReferenceFacts>()
        val terms = statementTokens.map { it.normalizedText }
        statementTokens.forEachIndexed { index, token ->
            if (!token.isKeyword("from") && !token.isKeyword("join")) return@forEachIndexed
            if (parenthesisDepthAt(token.startOffset) != 0) return@forEachIndexed
            var boundary = range.endOffset
            for (next in index + 1 until statementTokens.size) {
                val offset = statementTokens[next].startOffset
                if (parenthesisDepthAt(offset) != 0) continue
                if (sourcePatterns.matches(TableReferenceBoundary, terms.subList(next, terms.size))) {
                    boundary = offset
                    break
                }
            }
            references += tableReferencesAfterKeyword(token.endOffset, boundary, sourcePatterns)
        }
        return references
    }

    private fun SqlSourceScanner.tableReferencesAfterKeyword(
        startOffset: Int,
        endOffset: Int,
        sourcePatterns: SqlDialectSourcePatterns,
    ): List<SqlTableReferenceFacts> =
        splitTopLevelSegments(startOffset, endOffset, depth = 0)
            .mapNotNull { segment -> tableReferenceInSegment(segment, sourcePatterns) }

    private fun SqlSourceScanner.tableReferenceInSegment(
        segment: OffsetRange,
        sourcePatterns: SqlDialectSourcePatterns,
    ): SqlTableReferenceFacts? {
        val open = nextSqlCharacterAfter(segment.startOffset)
        if (open?.value == '(' && open.offset < segment.endOffset) {
            val close = matchingClosingParenthesisOffset(open.offset) ?: return null
            val suffix = tokensIn(OffsetRange(close + 1, segment.endOffset))
            val alias = suffix.singleOrNull()?.text ?: suffix.aliasText(content, sourcePatterns)
            return SqlTableReferenceFacts(
                range = sourceRange(open.offset, segment.endOffset),
                alias = alias,
                subquery = true,
            )
        }

        val tokens = tokensIn(segment)
        val source = tokens.firstOrNull() ?: return null
        return SqlTableReferenceFacts(
            range = sourceRange(segment.startOffset, segment.endOffset),
            name = source.text,
            alias = tokens.aliasText(content, sourcePatterns),
            subquery = false,
        )
    }

    private fun SqlSourceScanner.joinFacts(
        range: OffsetRange,
        statementTokens: List<SqlToken>,
        references: List<SqlTableReferenceFacts>,
        sourcePatterns: SqlDialectSourcePatterns,
    ): List<SqlJoinFacts> =
        statementTokens
            .filter { token -> token.isKeyword("join") && parenthesisDepthAt(token.startOffset) == 0 }
            .mapNotNull { join ->
                val table = references.firstOrNull { reference -> offsetAt(reference.range.start) >= join.endOffset } ?: return@mapNotNull null
                SqlJoinFacts(
                    range = sourceRange(join.startOffset, offsetAt(table.range.end)),
                    kind = joinKindBefore(join, range.startOffset, statementTokens, sourcePatterns),
                    table = table,
                )
            }

    private fun joinKindBefore(
        join: SqlToken,
        statementStart: Int,
        statementTokens: List<SqlToken>,
        sourcePatterns: SqlDialectSourcePatterns,
    ): String {
        val modifiers =
            statementTokens
                .filter { token -> token.startOffset in statementStart..<join.startOffset }
                .takeLastWhile { token -> sourcePatterns.matches(JoinModifier, token) }
        return (modifiers.map { token -> token.text } + join.text).joinToString(" ")
    }

    private fun SqlSourceScanner.qualifiedReferences(
        range: OffsetRange,
        statementTokens: List<SqlToken>,
    ): List<SqlQualifiedReferenceFacts> =
        statementTokens
            .zipWithNext()
            .mapNotNull { (left, right) ->
                if (left.startOffset !in range.startOffset..<range.endOffset) return@mapNotNull null
                if (right.endOffset !in range.startOffset..range.endOffset) return@mapNotNull null
                val dot = nextSqlCharacterAfter(left.endOffset)
                if (dot?.value != '.' || dot.offset >= right.startOffset) return@mapNotNull null
                SqlQualifiedReferenceFacts(
                    range = sourceRange(left.startOffset, right.endOffset),
                    qualifier = left.text,
                    name = right.text,
                )
            }

    private fun SqlSourceScanner.statementRanges(): Sequence<OffsetRange> =
        sequence {
            var start = 0
            semicolonOffsets.forEach { offset ->
                content.trimmedRange(start, offset + 1)?.let { range -> yield(range) }
                start = offset + 1
            }
            content.trimmedRange(start, content.length)?.let { range -> yield(range) }
        }

    private fun SqlSourceScanner.splitTopLevelSegments(
        startOffset: Int,
        endOffset: Int,
        depth: Int,
    ): List<OffsetRange> {
        val ranges = mutableListOf<OffsetRange>()
        var start = startOffset
        val startIndex = characters.binarySearchFirstAtLeast(startOffset) { it.offset }
        for (index in startIndex until characters.size) {
            val character = characters[index]
            if (character.offset >= endOffset) break
            if (character.value == ',' && parenthesisDepthAt(character.offset) == depth) {
                content.trimmedRange(start, character.offset)?.let(ranges::add)
                start = character.offset + 1
            }
        }
        content.trimmedRange(start, endOffset)?.let(ranges::add)
        return ranges
    }

    private fun SqlSourceScanner.tokensIn(range: OffsetRange): List<SqlToken> {
        val allTokens = sqlTokens()
        val low = allTokens.binarySearchFirstAtLeast(range.startOffset) { it.startOffset }
        var high = low
        while (high < allTokens.size && allTokens[high].startOffset < range.endOffset) high++
        return allTokens.subList(low, high)
    }

    private fun String.trimmedRange(
        startOffset: Int,
        endOffset: Int,
    ): OffsetRange? {
        var start = startOffset
        var end = endOffset
        while (start < end && this[start].isWhitespace()) start++
        while (end > start && this[end - 1].isWhitespace()) end--
        return if (start < end) OffsetRange(start, end) else null
    }
}

private data class OffsetRange(
    val startOffset: Int,
    val endOffset: Int,
)

private data class SqlToken(
    val text: String,
    val startOffset: Int,
    val endOffset: Int,
) {
    val normalizedText: String = text.lowercase()
}

private fun SqlDialectSourcePatterns.matches(
    role: SqlDialectSourcePatternRole,
    token: SqlToken,
): Boolean =
    matches(role, listOf(token.normalizedText))

private data class SqlCharacter(
    val value: Char,
    val offset: Int,
)

private class SqlSourceScanner(val content: String) {
    val characters: List<SqlCharacter>
    private val tokens: List<SqlToken>
    private val parenthesisDepths: IntArray
    private val matchingClosingParentheses: Map<Int, Int>
    private val lineStarts: IntArray
    val semicolonOffsets: IntArray

    init {
        val characterList = ArrayList<SqlCharacter>()
        val tokenList = ArrayList<SqlToken>()
        val depths = IntArray(content.length + 1)
        val openParenOffsets = ArrayDeque<Int>()
        val closingParenMap = HashMap<Int, Int>()
        val lineStartList = ArrayList<Int>()
        lineStartList.add(0)
        val semicolonList = ArrayList<Int>()
        var parenDepth = 0
        var index = 0

        while (index < content.length) {
            val ch = content[index]
            val quoteEnd = content.sqlQuotedEndAt(index)
            when {
                ch == '-' && index + 1 < content.length && content[index + 1] == '-' -> {
                    depths[index] = parenDepth
                    depths[index + 1] = parenDepth
                    index += 2
                    while (index < content.length) {
                        depths[index] = parenDepth
                        if (content[index] == '\n') {
                            lineStartList.add(index + 1)
                            index++
                            break
                        }
                        index++
                    }
                }
                ch == '/' && index + 1 < content.length && content[index + 1] == '*' -> {
                    depths[index] = parenDepth
                    depths[index + 1] = parenDepth
                    index += 2
                    while (index < content.length) {
                        depths[index] = parenDepth
                        if (content[index] == '\n') lineStartList.add(index + 1)
                        if (content[index] == '*' && index + 1 < content.length && content[index + 1] == '/') {
                            depths[index + 1] = parenDepth
                            index += 2
                            break
                        }
                        index++
                    }
                }
                quoteEnd != null -> {
                    while (index < quoteEnd) {
                        depths[index] = parenDepth
                        if (content[index] == '\n') lineStartList.add(index + 1)
                        index++
                    }
                }
                ch.isIdentifierStart() -> {
                    val start = index
                    depths[index] = parenDepth
                    index++
                    while (index < content.length && content[index].isIdentifierPart()) {
                        depths[index] = parenDepth
                        index++
                    }
                    if (content.getOrNull(start - 1) != ':' || content.getOrNull(start - 2) == ':') {
                        tokenList.add(SqlToken(text = content.substring(start, index), startOffset = start, endOffset = index))
                    }
                }
                ch == '(' -> {
                    depths[index] = parenDepth
                    openParenOffsets.addLast(index)
                    parenDepth++
                    characterList.add(SqlCharacter('(', index))
                    index++
                }
                ch == ')' -> {
                    depths[index] = parenDepth
                    if (parenDepth > 0) parenDepth--
                    if (openParenOffsets.isNotEmpty()) closingParenMap[openParenOffsets.removeLast()] = index
                    characterList.add(SqlCharacter(')', index))
                    index++
                }
                ch == '\n' -> {
                    depths[index] = parenDepth
                    lineStartList.add(index + 1)
                    characterList.add(SqlCharacter('\n', index))
                    index++
                }
                ch == ';' -> {
                    depths[index] = parenDepth
                    semicolonList.add(index)
                    characterList.add(SqlCharacter(';', index))
                    index++
                }
                else -> {
                    depths[index] = parenDepth
                    characterList.add(SqlCharacter(ch, index))
                    index++
                }
            }
        }
        depths[content.length] = parenDepth

        characters = characterList
        tokens = tokenList
        parenthesisDepths = depths
        matchingClosingParentheses = closingParenMap
        lineStarts = lineStartList.toIntArray()
        semicolonOffsets = semicolonList.toIntArray()
    }

    fun sqlTokens(): List<SqlToken> = tokens

    fun parenthesisDepthAt(offset: Int): Int = parenthesisDepths[offset.coerceIn(0, content.length)]

    fun nextSqlCharacterAfter(offset: Int): SqlCharacter? {
        val startIndex = characters.binarySearchFirstAtLeast(offset) { it.offset }
        for (index in startIndex until characters.size) {
            val character = characters[index]
            if (!character.value.isWhitespace()) return character
        }
        return null
    }

    fun matchingClosingParenthesisOffset(openOffset: Int): Int? =
        if (content.getOrNull(openOffset) == '(') matchingClosingParentheses[openOffset] else null

    fun sourceRange(
        startOffset: Int,
        endOffset: Int,
    ): SourceRange =
        SourceRange(
            start = positionAt(startOffset),
            end = positionAt(endOffset),
        )

    fun offsetAt(position: SourcePosition): Int {
        if (position.line !in 1..lineStarts.size || position.column < 1) return content.length
        val offset = lineStarts[position.line - 1] + position.column - 1
        return if (offset in 0..content.length) offset else content.length
    }

    private fun positionAt(offset: Int): SourcePosition {
        val boundedOffset = offset.coerceIn(0, content.length)
        var low = 0
        var high = lineStarts.lastIndex
        while (low <= high) {
            val middle = (low + high).ushr(1)
            if (lineStarts[middle] <= boundedOffset) {
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        val lineStart = lineStarts[high.coerceAtLeast(0)]
        return SourcePosition(
            line = high.coerceAtLeast(0) + 1,
            column = boundedOffset - lineStart + 1,
        )
    }
}

private fun String.nextNonWhitespaceOffset(offset: Int): Int? {
    var index = offset
    while (index < length && this[index].isWhitespace()) index++
    return if (index < length) index else null
}

private inline fun <T> List<T>.binarySearchFirstAtLeast(targetOffset: Int, crossinline getOffset: (T) -> Int): Int {
    var low = 0
    var high = size
    while (low < high) {
        val mid = (low + high).ushr(1)
        if (getOffset(this[mid]) < targetOffset) low = mid + 1 else high = mid
    }
    return low
}

private fun SqlToken.isKeyword(value: String): Boolean = text.equals(value, ignoreCase = true)

private fun Char.isIdentifierStart(): Boolean = this == '_' || isLetter()

private fun Char.isIdentifierPart(): Boolean = this == '_' || isLetterOrDigit()

private inline fun <T> measurePhase(
    noinline phaseTrace: ((AnalysisPhase, Long) -> Unit)?,
    phase: AnalysisPhase,
    block: () -> T,
): T {
    if (phaseTrace == null) return block()
    val start = System.nanoTime()
    return try {
        block()
    } finally {
        phaseTrace(phase, System.nanoTime() - start)
    }
}
