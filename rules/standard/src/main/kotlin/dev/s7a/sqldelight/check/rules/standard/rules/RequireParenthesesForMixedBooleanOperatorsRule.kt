package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.api.SqlSourceTokenContext
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports predicates that mix same-level AND and OR without explicit grouping.
 */
public class RequireParenthesesForMixedBooleanOperatorsRule : Rule {
    override val id: RuleId = RuleId("require-parentheses-for-mixed-boolean-operators")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        val structure = context.sourceStructure
        val predicates = ArrayDeque<Predicate?>()
        predicates.addLast(null)
        for (candidate in structure.tokens) {
            val token = candidate.token
            when {
                token.text == "(" -> predicates.addLast(if (predicates.last() != null) Predicate(candidate.caseDepth) else null)
                token.text == ")" -> if (predicates.size > 1) predicates.removeLast()
                candidate.matches(SqlDialectSourcePatternRole.PredicateStart) ->
                    predicates[predicates.lastIndex] = Predicate(candidate.caseDepth)
                token.text == ";" || candidate.matches(SqlDialectSourcePatternRole.PredicateBoundary) ||
                    candidate.matches(SqlDialectSourcePatternRole.SelectListStart) -> predicates[predicates.lastIndex] = null
                else -> {
                    val predicate = predicates.last() ?: continue
                    val first = predicate.mixedWith(candidate) ?: continue
                    reporter.report(
                        RuleDiagnostic(
                            severity = defaultSeverity,
                            message = "Use parentheses when mixing AND and OR in the same predicate.",
                            file = context.file,
                            range = content.rangeAtOffsets(first.token.startOffset, token.endOffset),
                            database = context.database,
                        ),
                    )
                }
            }
        }
    }
}

private class Predicate(private val caseDepth: Int) {
    private var between = false
    private var first: SqlSourceTokenContext? = null
    private var reported = false

    fun mixedWith(candidate: SqlSourceTokenContext): SqlSourceTokenContext? {
        if (reported || candidate.caseDepth != caseDepth) return null
        when {
            candidate.isSourceTerm(SqlDialectSourceTerm.Between) -> between = true
            candidate.isSourceTerm(SqlDialectSourceTerm.And) && between -> between = false
            candidate.matches(SqlDialectSourcePatternRole.BooleanOperator) -> {
                val previous = first
                if (previous == null) {
                    first = candidate
                } else if (previous.token.normalizedText != candidate.token.normalizedText) {
                    reported = true
                    return previous
                }
            }
        }
        return null
    }
}
