package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.api.SqlSourceBlockKind
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports comma-separated FROM sources that should be written as explicit joins.
 */
public class NoImplicitCrossJoinCommaRule : Rule {
    override val id: RuleId = RuleId("no-implicit-cross-join-comma")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        val structure = context.sourceStructure
        for (clause in structure.blocks) {
            if (clause.kind != SqlSourceBlockKind.Clause) continue
            val from = structure.tokens[clause.startTokenIndex]
            if (!from.isSourceTerm(SqlDialectSourceTerm.From)) continue
            for (candidate in structure.tokensInBlock(clause)) {
                if (candidate.parenthesisDepth != from.parenthesisDepth || candidate.caseDepth != from.caseDepth) continue
                if (candidate.matches(SqlDialectSourcePatternRole.TableReferenceBoundary)) break
                if (candidate.token.text != ",") continue
                val comma = candidate.token.startOffset
                val replacementEnd = content.inlineWhitespaceEndAfter(comma + 1)
                reporter.report(
                    RuleDiagnostic(
                        severity = defaultSeverity,
                        message = "Use explicit JOIN syntax instead of comma-separated FROM sources.",
                        file = context.file,
                        range = content.rangeAtOffsets(comma, comma + 1),
                        database = context.database,
                        fixes = listOf(content.replaceTokenFix(comma, replacementEnd, " CROSS JOIN ", "Use CROSS JOIN")),
                    ),
                )
            }
        }
    }
}
