package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SourceFileKind
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports simple column predicates whose SQLDelight parameter names do not match the column name.
 */
public class ParameterNameMatchesColumnRule : Rule {
    override val id: RuleId = RuleId("parameter-name-matches-column")
    override val defaultSeverity: Severity = Severity.Info
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        if (context.file.kind != SourceFileKind.Query) return

        val content = context.file.content
        val tokens = context.sourceStructure.tokens
        for (index in 1 until tokens.size) {
            val equals = tokens[index].token
            if (equals.text != "=") continue
            val column = tokens[index - 1].token
            if (!column.text.first().isIdentifierStart()) continue
            if (content.skipWhitespaceAndComments(column.endOffset, equals.startOffset) != equals.startOffset) continue
            val colon = content.skipWhitespaceAndComments(equals.endOffset, content.length)
            if (content.getOrNull(colon) != ':') continue
            val parameter = content.identifierTokenAt(colon + 1) ?: continue
            val expected = column.text.toLowerCamelFromSnake()
            if (expected == parameter.text) continue

            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message = "Parameter ':${parameter.text}' should match column '${column.text}' as ':$expected'.",
                    file = context.file,
                    range = content.rangeAtOffsets(parameter.startOffset, parameter.endOffset),
                    database = context.database,
                ),
            )
        }
    }
}

private fun String.toLowerCamelFromSnake(): String {
    val parts = split('_').filter { part -> part.isNotEmpty() }
    if (parts.isEmpty()) return this
    return parts.first().lowercase() + parts.drop(1).joinToString("") { part -> part.lowercase().replaceFirstChar { it.uppercase() } }
}
