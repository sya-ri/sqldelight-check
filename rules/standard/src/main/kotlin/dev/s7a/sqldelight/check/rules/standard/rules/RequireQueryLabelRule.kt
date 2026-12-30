package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SourceFileKind
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports executable SQLDelight statements in `.sq` files that are not introduced by a query label.
 */
public class RequireQueryLabelRule : Rule {
    override val id: RuleId = RuleId("require-query-label")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        if (context.file.kind != SourceFileKind.Query) return

        val content = context.file.content
        var inGroup = false
        var atStart = true
        for (candidate in context.sourceStructure.tokens) {
            if (candidate.parenthesisDepth != 0) continue
            val token = candidate.token
            when (token.text) {
                "{" -> inGroup = true
                "}" -> inGroup = false
            }
            val startsStatement = atStart && !inGroup
            atStart = token.text == ";" || token.text == "}"
            if (!startsStatement || !candidate.matches(SqlDialectSourcePatternRole.SqlDelightExecutableStatementStart)) continue
            if (!content.isFirstNonWhitespaceAt(token.startOffset)) continue

            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message = "Executable statements in .sq files should be introduced by a SQLDelight query label.",
                    file = context.file,
                    range = content.rangeAtOffsets(token.startOffset, token.endOffset),
                    database = context.database,
                ),
            )
        }
    }
}
