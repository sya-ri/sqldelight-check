package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports top-level JOIN clauses that do not start their own line in multiline statements.
 */
public class JoinNewlineRule : Rule {
    override val id: RuleId = RuleId("join-newline")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        val structure = context.sourceStructure
        for (join in structure.tokens) {
            if (join.parenthesisDepth != 0 || !join.isSourceTerm(SqlDialectSourceTerm.Join)) continue
            val statement = structure.tokensInStatement(join.statementIndex)
            val start = statement.firstOrNull { it.matches(SqlDialectSourcePatternRole.SqlDelightStatementStart) } ?: continue
            if (!content.hasNewlineBetween(start.token.startOffset, statement.last().token.endOffset)) continue

            var first = join
            while (first.index > 0) {
                val previous = structure.tokens[first.index - 1]
                if (!previous.matches(SqlDialectSourcePatternRole.JoinModifier)) break
                if (content.substring(previous.token.endOffset, first.token.startOffset).isNotBlank()) break
                first = previous
            }
            val clauseStart = first.token.startOffset
            if (content.isFirstNonWhitespaceAt(clauseStart)) continue

            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message = "JOIN clauses should start their own line in multiline statements.",
                    file = context.file,
                    range = content.rangeAtOffsets(clauseStart, join.token.endOffset),
                    database = context.database,
                    fixes = listOf(content.startOwnLineFix(clauseStart, "Move JOIN clause to its own line")),
                ),
            )
        }
    }
}
