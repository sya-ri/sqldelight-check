package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SqlDialectSourceTerm
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.rangeAtOffsets

/**
 * Reports computed SELECT targets that do not have a result column alias.
 */
public class RequireResultColumnAliasRule : Rule {
    override val id: RuleId = RuleId("require-result-column-alias")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        context.sourceSelectClauseTargets().forEach { clause ->
            clause.targets.forEach { target ->
                if (!target.requiresAlias(content)) return@forEach
                if (target.aliasIn(content, context.database.dialect.sourcePatterns) != null) return@forEach

                reporter.report(
                    RuleDiagnostic(
                        severity = defaultSeverity,
                        message = "Computed SELECT result columns should have an alias.",
                        file = context.file,
                        range = content.rangeAtOffsets(target.startOffset, target.endOffset),
                        database = context.database,
                    ),
                )
            }
        }
    }
}

private fun SourceSelectTarget.requiresAlias(content: String): Boolean {
    val text = content.substring(startOffset, endOffset)
    if (text == "*") return false
    val tokens = text.sqlTokens().toList()
    if (text.isSimpleColumnReference()) return false
    if (tokens.lastOrNull()?.isTerm(SqlDialectSourceTerm.As) == true && text.last() in "\"`]") return false
    return text.any { character -> character in "()+-*/|<>= " } || tokens.any { token -> token.isTerm(SqlDialectSourceTerm.Case) }
}

private fun String.isSimpleColumnReference(): Boolean =
    all { character -> character.isLetterOrDigit() || character == '_' || character == '.' || character == '"' || character == '`' }
