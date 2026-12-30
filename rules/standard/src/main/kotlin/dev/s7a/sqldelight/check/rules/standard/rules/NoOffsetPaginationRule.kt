package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext

/**
 * Reports `OFFSET` pagination, which should usually be replaced with keyset pagination.
 */
public class NoOffsetPaginationRule : Rule {
    override val id: RuleId = RuleId("no-offset-pagination")
    override val defaultSeverity: Severity = Severity.Info
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        val parenthesisDepths = content.computeParenthesisDepths()
        content.sqlTokens()
            .filter { token ->
                token.isTerm(SqlDialectSourceTerm.Offset) &&
                    parenthesisDepths[token.startOffset] == 0 &&
                    content.previousSqlCharacterBefore(token.startOffset)?.value != ':'
            }
            .forEach { (val startOffset, val endOffset) ->
                reporter.report(
                    RuleDiagnostic(
                        severity = defaultSeverity,
                        message = "Prefer keyset pagination over OFFSET pagination for stable and scalable paging.",
                        file = context.file,
                        range = content.rangeAtOffsets(startOffset, endOffset),
                        database = context.database,
                    ),
                )
            }
    }
}
