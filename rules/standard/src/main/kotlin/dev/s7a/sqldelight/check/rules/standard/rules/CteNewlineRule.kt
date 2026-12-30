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
 * Reports multiline WITH clauses whose CTE definitions do not start their own line.
 */
public class CteNewlineRule : Rule {
    override val id: RuleId = RuleId("cte-newline")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        val structure = context.sourceStructure
        for (with in structure.tokens) {
            if (with.parenthesisDepth != 0 || !with.isSourceTerm(SqlDialectSourceTerm.With)) continue
            val next = structure.tokens.getOrNull(with.index + 1) ?: continue
            val header = if (next.token.normalizedText == "recursive") next else with
            val starts = mutableListOf(header.token.endOffset)
            var mainStatement: Int? = null
            for (index in header.index + 1 until structure.tokens.size) {
                val token = structure.tokens[index]
                if (token.statementIndex != with.statementIndex) break
                if (token.parenthesisDepth != 0) continue
                if (token.matches(SqlDialectSourcePatternRole.SqlDelightExecutableStatementStart)) {
                    mainStatement = token.token.startOffset
                    break
                }
                if (token.token.text == ",") starts += token.token.endOffset
            }
            if (mainStatement == null || starts.size < 2) continue
            if (!content.hasNewlineBetween(header.token.endOffset, mainStatement)) continue
            val misplacedCteStarts = starts
                .map { content.skipWhitespaceAndComments(it, mainStatement) }
                .filter { it < mainStatement && !content.isListItemOnOwnLine(it) }
            if (misplacedCteStarts.isEmpty()) continue

            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message = "Multiline WITH clauses should put each CTE definition on its own line.",
                    file = context.file,
                    range = content.rangeAtOffsets(with.token.startOffset, mainStatement),
                    database = context.database,
                    fixes = listOf(content.startOwnLineFix(misplacedCteStarts, "Move CTE definitions to their own lines")),
                ),
            )
        }
    }
}
