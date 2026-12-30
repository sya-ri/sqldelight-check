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
 * Reports multiline WHERE predicates whose same-level boolean operators do not start their own line.
 */
public class WhereConditionNewlineRule : Rule {
    override val id: RuleId = RuleId("where-condition-newline")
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
            val where = structure.tokens[clause.startTokenIndex]
            if (!where.isSourceTerm(SqlDialectSourceTerm.Where)) continue
            if (!content.hasNewlineBetween(where.token.endOffset, clause.endOffset)) continue

            var pendingBetween = false
            for (candidate in structure.tokensInBlock(clause)) {
                if (candidate.parenthesisDepth != where.parenthesisDepth || candidate.caseDepth != where.caseDepth) continue
                when {
                    candidate.matches(SqlDialectSourcePatternRole.PredicateBoundary) && candidate != where -> break
                    candidate.isSourceTerm(SqlDialectSourceTerm.Between) -> pendingBetween = true
                    candidate.isSourceTerm(SqlDialectSourceTerm.And) && pendingBetween -> pendingBetween = false
                    candidate.matches(SqlDialectSourcePatternRole.BooleanOperator) -> {
                        val token = candidate.token
                        if (content.isFirstNonWhitespaceAt(token.startOffset)) continue
                        reporter.report(
                            RuleDiagnostic(
                                severity = defaultSeverity,
                                message = "Multiline WHERE boolean operators should start their own line.",
                                file = context.file,
                                range = content.rangeAtOffsets(token.startOffset, token.endOffset),
                                database = context.database,
                                fixes = listOf(content.startOwnLineFix(token.startOffset, "Move boolean operator to its own line")),
                            ),
                        )
                    }
                }
            }
        }
    }
}
