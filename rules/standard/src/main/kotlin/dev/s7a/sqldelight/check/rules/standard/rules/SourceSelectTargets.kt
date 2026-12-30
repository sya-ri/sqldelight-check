package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.api.SqlSourceToken
import dev.s7a.sqldelight.check.rule.api.RuleContext

internal data class SourceSelectClauseTargets(
    val select: SqlSourceToken,
    val listEndOffset: Int,
    val targets: List<SourceSelectTarget>,
)

internal data class SourceSelectTarget(
    val startOffset: Int,
    val endOffset: Int,
    val commaOffset: Int?,
)

internal fun RuleContext.sourceSelectClauseTargets(): List<SourceSelectClauseTargets> = buildList {
    val content = file.content
    val tokens = sourceStructure.tokens
    for (select in tokens) {
        if (!select.isSourceTerm(SqlDialectSourceTerm.Select)) continue
        val targets = mutableListOf<SourceSelectTarget>()
        var start = content.selectListStart(select.token.endOffset, content.length)
        var end = content.length
        for (index in select.index + 1 until tokens.size) {
            val candidate = tokens[index]
            val token = candidate.token
            if (token.startOffset < start) continue
            if (candidate.statementIndex != select.statementIndex) {
                end = token.startOffset
                break
            }
            if (candidate.parenthesisDepth != select.parenthesisDepth || candidate.caseDepth != select.caseDepth) continue
            if (token.text == ")" || token.text == ";" ||
                candidate.matches(SqlDialectSourcePatternRole.MajorClauseStart) ||
                candidate.matches(SqlDialectSourcePatternRole.SetOperator)
            ) {
                end = token.startOffset
                break
            }
            if (token.text == ",") {
                content.trimmedSelectTarget(start, token.startOffset, token.startOffset)?.let(targets::add)
                start = token.endOffset
            }
        }
        content.trimmedSelectTarget(start, end, commaOffset = null)?.let(targets::add)
        if (targets.isNotEmpty()) add(SourceSelectClauseTargets(select.token, end, targets))
    }
}

private fun String.selectListStart(startOffset: Int, endOffset: Int): Int {
    val start = skipWhitespaceAndComments(startOffset, endOffset)
    val modifier = identifierTokenAt(start) ?: return start
    if (modifier.isTerm(SqlDialectSourceTerm.All)) return modifier.endOffset
    if (!modifier.isTerm(SqlDialectSourceTerm.Distinct)) return start
    val on = identifierTokenAt(skipWhitespaceAndComments(modifier.endOffset, endOffset))
    if (on == null || !on.isTerm(SqlDialectSourceTerm.On)) return modifier.endOffset
    val open = skipWhitespaceAndComments(on.endOffset, endOffset)
    val close = matchingClosingParenthesisOffset(open) ?: return modifier.endOffset
    return if (close < endOffset) close + 1 else modifier.endOffset
}

private fun String.trimmedSelectTarget(
    startOffset: Int,
    endOffset: Int,
    commaOffset: Int?,
): SourceSelectTarget? {
    val start = skipWhitespaceAndComments(startOffset, endOffset)
    val end = sqlCodeEnd(start, endOffset)
    return if (start < end) SourceSelectTarget(startOffset = start, endOffset = end, commaOffset = commaOffset) else null
}
