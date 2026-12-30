package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.Fix
import dev.s7a.sqldelight.check.api.FixSafety
import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SourceFileKind
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.SqlDelightStatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.StatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatterns
import dev.s7a.sqldelight.check.api.TextEdit
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports adjacent top-level statements that are not separated by a blank line.
 */
public class BlankLineBetweenStatementsRule : Rule {
    override val id: RuleId = RuleId("blank-line-between-statements")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        val lines = content.linesWithRanges()
        content.statementEndOffsets(includeGroupMembers = false).forEach { endOffset ->
            val endLine = lines.lineContaining(endOffset) ?: return@forEach
            val nextLine = lines.getOrNull(endLine.number) ?: return@forEach
            if (!nextLine.startsSqlDelightStatementOrLabel(context.file.kind, context.database.dialect.sourcePatterns)) return@forEach

            val range = content.rangeAtOffsets(nextLine.startOffset, nextLine.startOffset)
            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message = "Statements should be separated by one blank line.",
                    file = context.file,
                    range = range,
                    database = context.database,
                    fixes =
                        listOf(
                            Fix(
                                title = "Insert blank line between statements",
                                safety = FixSafety.Safe,
                                edits = listOf(TextEdit(range = range, replacement = "\n")),
                            ),
                        ),
                ),
            )
        }
    }
}

private fun LineInfo.startsSqlDelightStatementOrLabel(
    kind: SourceFileKind,
    sourcePatterns: SqlDialectSourcePatterns,
): Boolean {
    val trimmed = text.trimStart()
    if (trimmed.isEmpty()) return false
    if (kind == SourceFileKind.Query && sqlDelightStatementLabelRegex.matches(text)) return true
    val token = trimmed.takeWhile { character -> character == '_' || character.isLetterOrDigit() }
    val role = if (kind == SourceFileKind.Query) SqlDelightStatementStart else StatementStart
    return sourcePatterns.matches(role, listOf(token))
}

private val sqlDelightStatementLabelRegex = Regex("""\s*[A-Za-z_][A-Za-z0-9_]*\s*[:{]\s*""")
