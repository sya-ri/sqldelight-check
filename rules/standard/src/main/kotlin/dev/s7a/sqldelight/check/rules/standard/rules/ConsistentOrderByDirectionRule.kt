package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.Fix
import dev.s7a.sqldelight.check.api.FixSafety
import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.api.TextEdit
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports `ORDER BY` clauses that mix explicit and implicit sort directions.
 */
public class ConsistentOrderByDirectionRule : Rule {
    override val id: RuleId = RuleId("consistent-order-by-direction")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        for ((val keyword, val by, val endOffset, val items) in context.byClauses(SqlDialectSourceTerm.Order)) {
            if (items.size < 2) continue
            if (context.sourceStructure.contextAtOffset(endOffset)?.isSourceTerm(SqlDialectSourceTerm.Using) == true) continue
            val orderItems = items.map { context.orderByItem(it) }
            if (orderItems.all { it.direction != null } || orderItems.none { it.direction != null }) continue

            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message = "ORDER BY should specify ASC/DESC for all columns or for none of them.",
                    file = context.file,
                    range = content.rangeAtOffsets(keyword.token.startOffset, by.endOffset),
                    database = context.database,
                    fixes = listOf(content.addImplicitAscFix(orderItems)),
                ),
            )
        }
    }
}

private fun String.addImplicitAscFix(items: List<OrderByItem>): Fix =
    Fix(
        title = "Add ASC to implicit ORDER BY directions",
        safety = FixSafety.Safe,
        edits =
            items
                .filter { item -> item.direction == null }
                .map { item ->
                    val end = item.expression.endOffset
                    TextEdit(range = rangeAtOffsets(end, end), replacement = " ASC")
                },
    )
