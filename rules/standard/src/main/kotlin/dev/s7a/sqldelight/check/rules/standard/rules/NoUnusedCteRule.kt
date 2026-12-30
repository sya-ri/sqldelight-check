package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports common table expressions that are never referenced later in the statement.
 *
 * The rule handles explicit `WITH name AS (...)` clauses and leaves recursive or
 * ambiguous CTE layouts alone until SQLDelight-derived facts are richer.
 */
public class NoUnusedCteRule : Rule {
    override val id: RuleId = RuleId("no-unused-cte")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        content.cteBlocks().forEach { (val ctes, val blockEnd = endOffset) ->
            ctes.forEach { (val name, val startOffset, val endOffset) ->
                val used =
                    content.sqlTokens(endOffset)
                        .takeWhile { it.startOffset < blockEnd }
                        .any { it.text.equals(name, ignoreCase = true) }
                if (used) return@forEach
                reporter.report(
                    RuleDiagnostic(
                        severity = defaultSeverity,
                        message = "CTE '$name' is not referenced by the main query.",
                        file = context.file,
                        range = content.rangeAtOffsets(startOffset, endOffset),
                        database = context.database,
                    ),
                )
            }
        }
    }
}

private data class CteBlock(
    val ctes: List<CteDefinition>,
    val endOffset: Int,
)

private data class CteDefinition(
    val name: String,
    val startOffset: Int,
    val endOffset: Int,
)

private fun String.cteBlocks(): List<CteBlock> {
    val tokens = sqlTokens().toList()
    val parenthesisDepths = computeParenthesisDepths()
    return tokens
        .filter { token -> token.isTerm(SqlDialectSourceTerm.With) && parenthesisDepths[token.startOffset] == 0 }
        .mapNotNull { withToken -> cteBlockAfter(withToken, tokens) }
}

private fun String.cteBlockAfter(
    withToken: SqlToken,
    tokens: List<SqlToken>,
): CteBlock? {
    val ctes = mutableListOf<CteDefinition>()
    var index = tokens.indexOf(withToken) + 1
    while (index < tokens.size) {
        (val text, val startOffset) = tokens.getOrNull(index) ?: return null
        val asToken = tokens.getOrNull(index + 1) ?: return null
        if (!asToken.isTerm(SqlDialectSourceTerm.As)) return null
        (val opening = value, val openOffset = offset) = nextSqlCharacterAfter(asToken.endOffset) ?: return null
        if (opening != '(') return null
        val close = matchingClosingParenthesisOffset(openOffset) ?: return null
        ctes += CteDefinition(name = text, startOffset = startOffset, endOffset = close + 1)

        (val value, val offset) = nextSqlCharacterAfter(close + 1) ?: return null
        if (value != ',') {
            return CteBlock(ctes = ctes, endOffset = statementEndAfter(offset))
        }
        index = tokens.indexOfFirst { token -> token.startOffset > offset }
        if (index == -1) return null
    }
    return null
}
