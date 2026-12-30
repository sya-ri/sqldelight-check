package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.api.SqlSourceBlockKind
import dev.s7a.sqldelight.check.api.SqlSourceToken
import dev.s7a.sqldelight.check.api.SqlSourceTokenContext
import dev.s7a.sqldelight.check.rule.api.RuleContext

internal data class ClauseItem(
    val startOffset: Int,
    val endOffset: Int,
)

internal fun String.commaSeparatedClauseItems(
    startOffset: Int,
    endOffset: Int,
    depth: Int,
    parenthesisDepths: IntArray,
): List<ClauseItem> {
    val items = mutableListOf<ClauseItem>()
    var itemStart = startOffset
    sqlCharacters(startOffset)
        .takeWhile { character -> character.offset < endOffset }
        .forEach { character ->
            if (character.value == ',' && parenthesisDepths[character.offset] == depth) {
                trimmedClauseItem(itemStart, character.offset)?.let(items::add)
                itemStart = character.offset + 1
            }
        }
    trimmedClauseItem(itemStart, endOffset)?.let(items::add)
    return items
}

private fun String.trimmedClauseItem(
    startOffset: Int,
    endOffset: Int,
): ClauseItem? {
    val start = skipWhitespaceAndComments(startOffset, endOffset)
    val end = sqlCodeEnd(start, endOffset)
    return if (start < end) ClauseItem(startOffset = start, endOffset = end) else null
}

internal fun String.isMultilineItemList(items: List<ClauseItem>): Boolean =
    items.size > 1 && hasNewlineBetween(items.first().startOffset, items.last().endOffset)

// Inserting another newline after a leading comma would leave the comma
// on a line of its own. Only the comma position rules may move that token.
internal fun String.isListItemOnOwnLine(offset: Int): Boolean {
    val start = inlineWhitespaceStartBefore(offset)
    if (start == 0 || this[start - 1] == '\n') return true
    return this[start - 1] == ',' && isFirstNonWhitespaceAt(start - 1)
}

internal fun String.misplacedItemStarts(items: List<ClauseItem>): List<Int> =
    items.mapNotNull { item -> item.startOffset.takeUnless { isListItemOnOwnLine(it) } }

internal val windowFrameStarts = setOf("rows", "range", "groups")

internal data class ByClause(
    val keyword: SqlSourceTokenContext,
    val by: SqlSourceToken,
    val endOffset: Int,
    val items: List<ClauseItem>,
)

/** Keep each GROUP BY or ORDER BY within its enclosing expression, including window functions. */
internal fun RuleContext.byClauses(term: SqlDialectSourceTerm? = null): List<ByClause> = buildList {
    val tokens = sourceStructure.tokens
    val content = file.content
    for (block in sourceStructure.blocks) {
        if (block.kind != SqlSourceBlockKind.Clause) continue
        val keyword = tokens[block.startTokenIndex]
        if (term != null && !keyword.isSourceTerm(term)) continue
        val boundary =
            when {
                keyword.isSourceTerm(SqlDialectSourceTerm.Order) -> SqlDialectSourcePatternRole.OrderByBoundary
                keyword.isSourceTerm(SqlDialectSourceTerm.Group) -> SqlDialectSourcePatternRole.GroupByBoundary
                else -> continue
            }
        val by = tokens.getOrNull(keyword.index + 1)?.takeIf { it.isSourceTerm(SqlDialectSourceTerm.By) } ?: continue
        val items = mutableListOf<ClauseItem>()
        var start = by.token.endOffset
        var end = tokens.getOrNull(block.endTokenIndex)?.token?.startOffset ?: content.length
        for (index in by.index + 1 until block.endTokenIndex) {
            val candidate = tokens[index]
            if (candidate.parenthesisDepth != keyword.parenthesisDepth || candidate.caseDepth != keyword.caseDepth) continue
            val token = candidate.token
            if (token.text == ";" || candidate.matches(boundary) ||
                (candidate.parenthesisDepth > 0 && token.normalizedText in windowFrameStarts)
            ) {
                end = token.startOffset
                break
            }
            if (token.text == ",") {
                content.trimmedClauseItem(start, token.startOffset)?.let(items::add)
                start = token.endOffset
            }
        }
        content.trimmedClauseItem(start, end)?.let(items::add)
        add(ByClause(keyword, by.token, end, items))
    }
}

internal data class OrderByItem(
    val expression: ClauseItem,
    val direction: SqlSourceToken?,
    val hasNullOrdering: Boolean,
)

/** Recognize suffixes only at the end of the expression, outside any nested query. */
internal fun RuleContext.orderByItem(item: ClauseItem): OrderByItem {
    val content = file.content
    var end = item.endOffset
    val last = sourceStructure.contextAtOffset(end - 1)
    val nulls = if (last != null && (last.isSourceTerm(SqlDialectSourceTerm.First) || last.isSourceTerm(SqlDialectSourceTerm.Last))) {
        sourceStructure.tokens.getOrNull(last.index - 1)?.takeIf {
            it.token.startOffset > item.startOffset && it.isSourceTerm(SqlDialectSourceTerm.Nulls) &&
                content.skipWhitespaceAndComments(it.token.endOffset, last.token.startOffset) == last.token.startOffset
        }
    } else {
        null
    }
    if (nulls != null) end = content.sqlCodeEnd(item.startOffset, nulls.token.startOffset)
    val direction = sourceStructure.contextAtOffset(end - 1)?.takeIf {
        it.token.startOffset > item.startOffset && (it.isSourceTerm(SqlDialectSourceTerm.Asc) || it.isSourceTerm(SqlDialectSourceTerm.Desc))
    }
    if (direction != null) end = content.sqlCodeEnd(item.startOffset, direction.token.startOffset)
    return OrderByItem(ClauseItem(item.startOffset, end), direction?.token, nulls != null)
}

internal fun RuleContext.ordinalReferences(clause: ByClause): List<ClauseItem> =
    clause.items.mapNotNull { item ->
        val expression = if (clause.keyword.isSourceTerm(SqlDialectSourceTerm.Order)) orderByItem(item).expression else item
        expression.takeIf { (val startOffset, val endOffset) ->
            file.content.substring(startOffset, endOffset).matches(ordinalReference)
        }
    }

private val ordinalReference = Regex("[0-9]+")
