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
 * Reports multiline ORDER BY clauses that do not put every ordering expression on its own line.
 */
public class OrderByTargetNewlineRule : Rule {
    override val id: RuleId = RuleId("order-by-target-newline")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        for (clause in context.byClauses(SqlDialectSourceTerm.Order)) {
            val items = clause.items
            if (!content.isMultilineItemList(items)) continue
            val misplacedItemStarts = content.misplacedItemStarts(items)
            if (misplacedItemStarts.isEmpty()) continue

            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message = "Multiline ORDER BY clauses should put each ordering expression on its own line.",
                    file = context.file,
                    range = content.rangeAtOffsets(clause.keyword.token.startOffset, clause.endOffset),
                    database = context.database,
                    fixes = listOf(content.startOwnLineFix(misplacedItemStarts, "Move ORDER BY targets to their own lines")),
                ),
            )
        }
    }
}
