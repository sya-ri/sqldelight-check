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
 * Reports ORDER BY items with explicit direction but no explicit NULL ordering.
 */
public class RequireExplicitNullOrderingRule : Rule {
    override val id: RuleId = RuleId("require-explicit-null-ordering")
    override val defaultSeverity: Severity = Severity.Info
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        for (clause in context.byClauses(SqlDialectSourceTerm.Order)) {
            for (item in clause.items) {
                val order = context.orderByItem(item)
                val direction = order.direction ?: continue
                if (order.hasNullOrdering) continue
                reporter.report(
                    RuleDiagnostic(
                        severity = defaultSeverity,
                        message = "Specify NULLS FIRST or NULLS LAST with explicit ORDER BY direction.",
                        file = context.file,
                        range = content.rangeAtOffsets(direction.startOffset, direction.endOffset),
                        database = context.database,
                    ),
                )
            }
        }
    }
}
