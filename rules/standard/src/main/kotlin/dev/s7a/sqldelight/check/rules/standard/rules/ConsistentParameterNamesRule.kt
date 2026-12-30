package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SourceFileKind
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports repeated predicates on the same column that use different named parameters.
 */
public class ConsistentParameterNamesRule : Rule {
    override val id: RuleId = RuleId("consistent-parameter-names")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        if (context.file.kind != SourceFileKind.Query) return

        val content = context.file.content
        val seen = mutableMapOf<Triple<Int, String, String>, NamedParameterPredicate>()
        context.namedParameterPredicates().forEach { predicate ->
            val key = Triple(predicate.statementIndex, predicate.column.lowercase(), predicate.operator.lowercase())
            val previous = seen[key]
            if (previous == null) {
                seen[key] = predicate
            } else if (previous.parameter != predicate.parameter) {
                reporter.report(
                    RuleDiagnostic(
                        severity = defaultSeverity,
                        message = "Use the same named parameter for repeated ${predicate.column} predicates.",
                        file = context.file,
                        range = content.rangeAtOffsets(predicate.parameterStartOffset, predicate.parameterEndOffset),
                        database = context.database,
                    ),
                )
            }
        }
    }
}

private data class NamedParameterPredicate(
    val column: String,
    val operator: String,
    val parameter: String,
    val statementIndex: Int,
    val parameterStartOffset: Int,
    val parameterEndOffset: Int,
)

private fun RuleContext.namedParameterPredicates(): Sequence<NamedParameterPredicate> =
    sequence {
        val tokens = sourceStructure.tokens
        for (candidate in tokens) {
            val token = candidate.token
            if (!token.text.first().isIdentifierStart()) continue
            (val operatorText = text, val operatorEnd = endOffset) =
                file.content.nextComparisonOperatorAfter(token.endOffset) ?: continue
            (val name, val startOffset, val endOffset) = file.content.namedParameterAfter(operatorEnd) ?: continue
            val previous = tokens.getOrNull(candidate.index - 1)
            if (previous != null && parameterColumnPrefixTerms.any { previous.isSourceTerm(it) }) continue
            yield(
                NamedParameterPredicate(
                    column = token.text,
                    operator = operatorText,
                    parameter = name,
                    statementIndex = candidate.statementIndex,
                    parameterStartOffset = startOffset,
                    parameterEndOffset = endOffset,
                ),
            )
        }
    }

private val parameterColumnPrefixTerms =
    setOf(
        SqlDialectSourceTerm.From,
        SqlDialectSourceTerm.Join,
        SqlDialectSourceTerm.As,
    )

private data class ParameterComparisonOperator(
    val text: String,
    val endOffset: Int,
)

private data class NamedParameter(
    val name: String,
    val startOffset: Int,
    val endOffset: Int,
)

private fun String.nextComparisonOperatorAfter(offset: Int): ParameterComparisonOperator? {
    val index = nextNonHorizontalWhitespaceOffset(offset) ?: return null
    return when {
        startsWith(">=", index) -> ParameterComparisonOperator(">=", index + 2)
        startsWith("<=", index) -> ParameterComparisonOperator("<=", index + 2)
        startsWith("<>", index) -> ParameterComparisonOperator("<>", index + 2)
        startsWith("!=", index) -> ParameterComparisonOperator("!=", index + 2)
        getOrNull(index) == '=' -> ParameterComparisonOperator("=", index + 1)
        else -> null
    }
}

private fun String.namedParameterAfter(offset: Int): NamedParameter? {
    val start = nextNonHorizontalWhitespaceOffset(offset) ?: return null
    if (getOrNull(start) != ':') return null
    val nameStart = start + 1
    if (getOrNull(nameStart)?.isLetter() != true && getOrNull(nameStart) != '_') return null
    var end = nameStart + 1
    while (getOrNull(end)?.let { character -> character == '_' || character.isLetterOrDigit() } == true) {
        end++
    }
    return NamedParameter(name = substring(nameStart, end), startOffset = start, endOffset = end)
}
