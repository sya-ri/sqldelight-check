package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports `GROUP BY` and `ORDER BY` clauses that mix ordinal and named references.
 */
public class ConsistentColumnReferencesRule : Rule {
    override val id: RuleId = RuleId("consistent-column-references")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        for (clause in context.byClauses()) {
            if (clause.keyword.parenthesisDepth != 0) continue
            val ordinals = context.ordinalReferences(clause)
            if (ordinals.isEmpty() || ordinals.size == clause.items.size) continue
            val clauseName = "${clause.keyword.token.text.uppercase()} BY"
            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message =
                        "$clauseName should not mix ordinal column references " +
                            "with named or expression references.",
                    file = context.file,
                    range = content.rangeAtOffsets(clause.keyword.token.startOffset, clause.by.endOffset),
                    database = context.database,
                ),
            )
        }
    }
}
