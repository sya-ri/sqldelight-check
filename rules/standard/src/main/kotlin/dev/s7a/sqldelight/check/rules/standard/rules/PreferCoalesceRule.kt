package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.Fix
import dev.s7a.sqldelight.check.api.FixSafety
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.api.TextEdit
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext

/**
 * Reports `IFNULL` and `NVL` calls that can be written as `COALESCE`.
 */
public class PreferCoalesceRule : Rule {
    override val id: RuleId = RuleId("prefer-coalesce")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        content
            .sqlTokens()
            .filter { token -> token.matches(context.database.dialect.sourcePatterns, SqlDialectSourcePatternRole.CoalesceAlternativeFunction) }
            .forEach { (val text, val startOffset, val endOffset) ->
                val parenthesisOffset = content.nextNonHorizontalWhitespaceOffset(endOffset) ?: return@forEach
                if (content[parenthesisOffset] != '(') return@forEach

                val range = content.rangeAtOffsets(startOffset, endOffset)
                reporter.report(
                    RuleDiagnostic(
                        severity = defaultSeverity,
                        message = "Use COALESCE instead of ${text.uppercase()}.",
                        file = context.file,
                        range = range,
                        database = context.database,
                        fixes =
                            listOf(
                                Fix(
                                    title = "Replace ${text.uppercase()} with COALESCE",
                                    safety = FixSafety.Unsafe,
                                    edits = listOf(TextEdit(range = range, replacement = "COALESCE")),
                                ),
                            ),
                    ),
                )
            }
    }
}
