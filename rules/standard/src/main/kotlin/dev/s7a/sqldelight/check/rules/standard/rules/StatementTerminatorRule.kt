package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SourceFileKind
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.SqlDelightStatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.StatementContinuation
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.StatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.api.SqlSourceTokenContext
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports SQL statements that are not terminated by a semicolon.
 */
public class StatementTerminatorRule : Rule {
    override val id: RuleId = RuleId("statement-terminator")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        val sourcePatterns = context.database.dialect.sourcePatterns
        val query = context.file.kind == SourceFileKind.Query
        val role = if (query) SqlDelightStatementStart else StatementStart
        val labels = if (query) content.sharedSqlDelightLabels().mapTo(mutableSetOf()) { it.startOffset } else emptySet()
        val tokens = context.sourceStructure.tokens
        var start: SqlSourceTokenContext? = null

        fun finishStatement(boundary: Int) {
            val first = start ?: return
            start = null
            val end = content.sqlCodeEnd(first.token.startOffset, boundary)
            if (end <= first.token.startOffset || content[end - 1] == ';') return
            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message = "Statement should be terminated by a semicolon.",
                    file = context.file,
                    range = content.rangeAtOffsets(end - 1, end),
                    database = context.database,
                    fixes = listOf(content.insertTokenFix(end, ";", "Insert statement terminator")),
                ),
            )
        }

        for (candidate in tokens) {
            if (candidate.parenthesisDepth != 0 || candidate.caseDepth != 0) continue
            val token = candidate.token
            when {
                token.text == ";" -> start = null
                token.startOffset in labels || (query && token.text == "}") -> finishStatement(token.startOffset)
                candidate.matches(role) && content.isFirstNonWhitespaceAt(token.startOffset) -> {
                    val previous = start
                    if (previous != null) {
                        val pair = listOf(previous.token.normalizedText, token.normalizedText)
                        if (sourcePatterns.matches(StatementContinuation, pair) || candidate.followsSetOperator(tokens)) continue
                        finishStatement(token.startOffset)
                    }
                    start = candidate
                }
            }
        }
        finishStatement(content.length)
    }
}

private fun SqlSourceTokenContext.followsSetOperator(tokens: List<SqlSourceTokenContext>): Boolean {
    val previous = tokens.getOrNull(index - 1) ?: return false
    val operator =
        if (previous.isSourceTerm(SqlDialectSourceTerm.All) || previous.isSourceTerm(SqlDialectSourceTerm.Distinct)) {
            tokens.getOrNull(index - 2)
        } else {
            previous
        }
    return operator?.matches(SqlDialectSourcePatternRole.SetOperator) == true
}
