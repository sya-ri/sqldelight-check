package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports ordinal references in `GROUP BY` and `ORDER BY` clauses.
 */
public class NoOrderByOrdinalRule : Rule {
    override val id: RuleId = RuleId("no-order-by-ordinal")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        for (clause in context.byClauses()) {
            if (clause.keyword.parenthesisDepth != 0) continue
            for ((val startOffset, val endOffset) in context.ordinalReferences(clause)) {
                reporter.report(
                    RuleDiagnostic(
                        severity = defaultSeverity,
                        message = "${clause.keyword.token.text.uppercase()} BY should reference columns by name instead of ordinal.",
                        file = context.file,
                        range = content.rangeAtOffsets(startOffset, endOffset),
                        database = context.database,
                    ),
                )
            }
        }
    }
}
