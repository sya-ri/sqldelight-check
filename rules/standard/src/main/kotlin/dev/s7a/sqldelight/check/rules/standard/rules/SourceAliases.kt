package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.TableReferenceBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatterns
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm

internal data class TableReference(
    val statementStartOffset: Int,
    val depth: Int,
    val introducedBy: TableReferenceIntroducer,
    val sourceStartOffset: Int,
    val sourceEndOffset: Int,
    val tableName: String?,
    val alias: SqlToken?,
    val aliasUsesAs: Boolean,
    val isSubquery: Boolean,
)

internal enum class TableReferenceIntroducer {
    From,
    Join,
}

internal fun String.tableReferences(
    sourcePatterns: SqlDialectSourcePatterns = SqlDialectSourcePatterns.SourceScannerDefault,
): List<TableReference> {
    val tokens = sqlTokens().toList()
    val parenthesisDepths = computeParenthesisDepths()
    val references = mutableListOf<TableReference>()
    var statementStart = 0
    var statementEnd = statementEndAfter(statementStart)
    tokens.forEachIndexed { index, token ->
        if (!token.isTerm(SqlDialectSourceTerm.From) && !token.isTerm(SqlDialectSourceTerm.Join)) return@forEachIndexed

        val depth = parenthesisDepths[token.startOffset]
        while (statementEnd < token.startOffset) {
            statementStart = statementEnd + 1
            statementEnd = statementEndAfter(statementStart)
        }
        var boundaryIndex = index + 1
        while (boundaryIndex < tokens.size) {
            val next = tokens[boundaryIndex]
            if (next.startOffset >= statementEnd || parenthesisDepths[next.startOffset] < depth) break
            if (parenthesisDepths[next.startOffset] == depth &&
                sourcePatterns.matches(TableReferenceBoundary, tokens.normalizedTextsFrom(boundaryIndex))
            ) {
                break
            }
            boundaryIndex++
        }
        val boundary = minOf(statementEnd, tokens.getOrNull(boundaryIndex)?.startOffset ?: length)
        references +=
            tableReferencesAfterKeyword(
                tokens = tokens.subList(index + 1, boundaryIndex),
                startOffset = token.endOffset,
                boundaryOffset = boundary,
                depth = depth,
                statementStart = statementStart,
                introducedBy = if (token.isTerm(SqlDialectSourceTerm.Join)) TableReferenceIntroducer.Join else TableReferenceIntroducer.From,
                parenthesisDepths = parenthesisDepths,
            )
    }
    return references
}

private fun String.tableReferencesAfterKeyword(
    tokens: List<SqlToken>,
    startOffset: Int,
    boundaryOffset: Int,
    depth: Int,
    statementStart: Int,
    introducedBy: TableReferenceIntroducer,
    parenthesisDepths: IntArray,
): List<TableReference> {
    val references = mutableListOf<TableReference>()
    var segmentStart = startOffset
    sqlCharacters(startOffset)
        .takeWhile { character -> character.offset < boundaryOffset }
        .forEach { (val offset, val value) ->
            if (parenthesisDepths[offset] != depth) return@forEach
            if (value != ',' && value != ')') return@forEach
            tableReferenceInSegment(tokens, segmentStart, offset, depth, statementStart, introducedBy, parenthesisDepths)
                ?.let(references::add)
            if (value == ')') return references
            segmentStart = offset + 1
        }
    tableReferenceInSegment(tokens, segmentStart, boundaryOffset, depth, statementStart, introducedBy, parenthesisDepths)?.let(references::add)
    return references
}

private fun String.tableReferenceInSegment(
    tokens: List<SqlToken>,
    startOffset: Int,
    endOffset: Int,
    depth: Int,
    statementStart: Int,
    introducedBy: TableReferenceIntroducer,
    parenthesisDepths: IntArray,
): TableReference? {
    val open = nextSqlCharacterAfter(startOffset)
    if (open?.value == '(' && open.offset < endOffset) {
        val closeOffset = matchingClosingParenthesisOffset(open.offset) ?: return null
        if (closeOffset >= endOffset) return null
        val select =
            tokens.firstOrNull { token ->
                token.startOffset > open.offset &&
                    token.startOffset < closeOffset &&
                    token.isTerm(SqlDialectSourceTerm.Select) &&
                    parenthesisDepths[token.startOffset] == depth + 1
            } ?: return null
        if (tokens.any { token -> token.startOffset in (open.offset + 1)..<select.startOffset }) return null

        val alias = aliasAfterSource(tokens, closeOffset + 1, endOffset, depth, parenthesisDepths)
        return TableReference(
            statementStartOffset = statementStart,
            depth = depth,
            introducedBy = introducedBy,
            sourceStartOffset = open.offset,
            sourceEndOffset = closeOffset + 1,
            tableName = null,
            alias = alias?.token,
            aliasUsesAs = alias?.usesAs == true,
            isSubquery = true,
        )
    }

    val segmentTokens =
        tokens.filter { (val tokenStart = startOffset, val tokenEnd = endOffset) ->
            tokenStart >= startOffset &&
                tokenEnd <= endOffset &&
                parenthesisDepths[tokenStart] == depth
        }
    (val sourceStart = startOffset, val sourceEnd = endOffset) = segmentTokens.firstOrNull() ?: return null

    val sourceTokens = qualifiedIdentifierTokens(segmentTokens)
    val tableName = sourceTokens.last().text
    val alias = aliasAfterSource(tokens, sourceTokens.last().endOffset, endOffset, depth, parenthesisDepths)
    return TableReference(
        statementStartOffset = statementStart,
        depth = depth,
        introducedBy = introducedBy,
        sourceStartOffset = sourceStart,
        sourceEndOffset = sourceEnd,
        tableName = tableName,
        alias = alias?.token,
        aliasUsesAs = alias?.usesAs == true,
        isSubquery = false,
    )
}

private fun String.qualifiedIdentifierTokens(segmentTokens: List<SqlToken>): List<SqlToken> {
    val sourceTokens = mutableListOf(segmentTokens.first())
    var previous = segmentTokens.first()
    segmentTokens.drop(1).forEach { token ->
        val dot = nextSqlCharacterAfter(previous.endOffset)
        if (dot?.value != '.' || dot.offset >= token.startOffset) return sourceTokens
        sourceTokens += token
        previous = token
    }
    return sourceTokens
}

private data class AliasToken(
    val token: SqlToken,
    val usesAs: Boolean,
)

private fun aliasAfterSource(
    tokens: List<SqlToken>,
    startOffset: Int,
    endOffset: Int,
    depth: Int,
    parenthesisDepths: IntArray,
): AliasToken? {
    val aliasTokens =
        tokens.filter { (val tokenStart = startOffset, val tokenEnd = endOffset) ->
            tokenStart >= startOffset &&
                tokenEnd <= endOffset &&
                parenthesisDepths[tokenStart] == depth
        }
    if (aliasTokens.isEmpty()) return null
    val first = aliasTokens.first()
    return if (first.isTerm(SqlDialectSourceTerm.As)) {
        aliasTokens.getOrNull(1)?.let { token -> AliasToken(token = token, usesAs = true) }
    } else {
        AliasToken(token = first, usesAs = false)
    }
}
