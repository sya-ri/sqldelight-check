package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports multiline SELECT lists that do not put every target on its own line.
 */
public class SelectTargetNewlineRule : Rule {
    override val id: RuleId = RuleId("select-target-newline")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        context.sourceSelectClauseTargets().forEach { clause ->
            if (clause.targets.size < 2) return@forEach
            if (!content.hasNewlineBetween(clause.targets.first().startOffset, clause.targets.last().endOffset)) return@forEach
            val misplacedTargetStarts =
                clause.targets.mapIndexedNotNull { index, target ->
                    // A modifier such as DISTINCT can already start the first
                    // target line. Moving it beside SELECT must not leave a gap.
                    val onOwnLine =
                        if (index == 0) {
                            content.hasNewlineBetween(clause.select.endOffset, target.startOffset)
                        } else {
                            content.isListItemOnOwnLine(target.startOffset)
                        }
                    if (onOwnLine) null else target.startOffset
                }
            if (misplacedTargetStarts.isEmpty()) return@forEach

            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message = "Multiline SELECT lists should put each result expression on its own line.",
                    file = context.file,
                    range = content.rangeAtOffsets(clause.select.startOffset, clause.listEndOffset),
                    database = context.database,
                    fixes = listOf(content.startOwnLineFix(misplacedTargetStarts, "Move SELECT targets to their own lines")),
                ),
            )
        }
    }
}
