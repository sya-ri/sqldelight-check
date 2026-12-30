package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.AliasBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatterns
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.rule.api.RuleContext

internal data class ResultColumnAlias(
    val selectStartOffset: Int,
    val targetStartOffset: Int,
    val targetEndOffset: Int,
    val token: SqlToken,
    val usesAs: Boolean,
)

internal fun RuleContext.resultColumnAliases(): List<ResultColumnAlias> = buildList {
    for ((val select, val targets) in sourceSelectClauseTargets()) {
        for (target in targets) {
            (val token, val usesAs) = target.aliasIn(file.content, database.dialect.sourcePatterns) ?: continue
            add(
                ResultColumnAlias(
                    selectStartOffset = select.startOffset,
                    targetStartOffset = target.startOffset,
                    targetEndOffset = target.endOffset,
                    token = token,
                    usesAs = usesAs,
                ),
            )
        }
    }
}

internal data class TargetAlias(
    val token: SqlToken,
    val usesAs: Boolean,
)

internal fun SourceSelectTarget.aliasIn(
    content: String,
    sourcePatterns: SqlDialectSourcePatterns,
): TargetAlias? {
    val targetText = content.substring(startOffset, endOffset)
    val tokens = targetText.sqlTokens().toList()
    val name = tokens.lastOrNull() ?: return null
    if (name.startOffset == 0 || name.endOffset != targetText.length) return null

    val last = name.toSourceToken(startOffset)
    val previous = tokens.getOrNull(tokens.lastIndex - 1)
    if (previous?.isTerm(SqlDialectSourceTerm.As) == true) return TargetAlias(token = last, usesAs = true)
    if (last.matches(sourcePatterns, AliasBoundary) || !targetText[name.startOffset - 1].isWhitespace()) return null
    val before = targetText.sqlCodeEnd(0, name.startOffset)
    if (before == 0 || targetText[before - 1] in ".:+-*/%|&^<>=!~") return null
    if (previous?.endOffset == before && previous.normalizedText in infixKeywords) return null
    return TargetAlias(token = last, usesAs = false)
}

private fun SqlToken.toSourceToken(baseOffset: Int): SqlToken =
    SqlToken(
        text = text,
        startOffset = baseOffset + startOffset,
        endOffset = baseOffset + endOffset,
    )

private val infixKeywords = setOf("and", "or", "is", "not", "in", "like", "between", "collate", "escape")
