package dev.s7a.sqldelight.check.rules.standard

import dev.s7a.sqldelight.check.rules.standard.rules.LineEndingLfRule
import dev.s7a.sqldelight.check.rules.standard.rules.MIGRATION_SQM_PATH
import dev.s7a.sqldelight.check.rules.standard.rules.MaxBlankLinesRule
import dev.s7a.sqldelight.check.rules.standard.rules.NoBlankLineAfterQueryLabelRule
import dev.s7a.sqldelight.check.rules.standard.rules.NoBlankLinesInStatementRule
import dev.s7a.sqldelight.check.rules.standard.rules.NoTabIndentationRule
import dev.s7a.sqldelight.check.rules.standard.rules.NoTrailingWhitespaceRule
import dev.s7a.sqldelight.check.rules.standard.rules.PLAYER_SQ_PATH
import dev.s7a.sqldelight.check.rules.standard.rules.SourceIndentationRule
import dev.s7a.sqldelight.check.rules.standard.rules.cleanMigrationSqm
import dev.s7a.sqldelight.check.rules.standard.rules.cleanPlayerSq
import dev.s7a.sqldelight.check.rules.standard.rules.diagnostics
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Compatibility tests for SQLDelight-specific `.sq` and `.sqm` syntax shared by the standard rules.
 */
class StandardSqlDelightSyntaxCompatibilityTest {
    @Test
    fun `layout rules preserve whitespace and parentheses inside multiline literals`() {
        val rules = listOf(
            NoTrailingWhitespaceRule(),
            NoTabIndentationRule(),
            NoBlankLinesInStatementRule(),
            NoBlankLineAfterQueryLabelRule(),
            MaxBlankLinesRule(),
            LineEndingLfRule(),
            SourceIndentationRule(),
        )
        for (quote in listOf("'", "\$\$", "\$body\$")) {
            val literal = "${quote}first  \r\nlabel:\n\n\n\t:raw\n ) AND ( id, ''\n${quote}"
            val content = "getItems:\nSELECT\n    $literal AS value,\n    :id AS id\nFROM items;\n"
            for (rule in rules) {
                assertEquals(emptyList(), rule.diagnostics(content), "${rule.id} inside $quote")
            }
        }
    }

    @Test
    fun `standard rules accept clean sq files with sqldelight declarations`() {
        StandardRuleSetProvider().ruleProviders().forEach { provider ->
            val rule = provider.create()

            assertEquals(
                emptyList(),
                rule.diagnostics(cleanPlayerSq, path = PLAYER_SQ_PATH),
                "${rule.id} should accept SQLDelight imports, column adapters, and named queries.",
            )
        }
    }

    @Test
    fun `standard rules accept clean sqm migration files`() {
        StandardRuleSetProvider().ruleProviders().forEach { provider ->
            val rule = provider.create()

            assertEquals(
                emptyList(),
                rule.diagnostics(cleanMigrationSqm, path = MIGRATION_SQM_PATH),
                "${rule.id} should accept SQLDelight migration files.",
            )
        }
    }
}
