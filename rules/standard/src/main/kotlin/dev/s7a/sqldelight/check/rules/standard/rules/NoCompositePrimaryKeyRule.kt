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
 * Reports CREATE TABLE constraints that declare composite primary keys.
 */
public class NoCompositePrimaryKeyRule : Rule {
    override val id: RuleId = RuleId("no-composite-primary-key")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = false

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        val tokens = content.sqlTokens().toList()
        val parenthesisDepths = content.computeParenthesisDepths()
        val bodies = content.createTableBodies(tokens, parenthesisDepths)
        bodies.forEach { (val openOffset, val closeOffset, val itemDepth) ->
            content.commaSeparatedClauseItems(openOffset + 1, closeOffset, itemDepth, parenthesisDepths)
                .mapNotNull { item -> content.compositePrimaryKeyToken(item, itemDepth, parenthesisDepths) }
                .forEach { (val startOffset, val endOffset) ->
                    reporter.report(
                        RuleDiagnostic(
                            severity = defaultSeverity,
                            message = "Avoid composite primary keys and use a single-column primary key.",
                            file = context.file,
                            range = content.rangeAtOffsets(startOffset, endOffset),
                            database = context.database,
                        ),
                    )
                }
        }
    }
}

private fun String.compositePrimaryKeyToken(
    item: ClauseItem,
    itemDepth: Int,
    parenthesisDepths: IntArray,
): SqlToken? {
    val itemTokens =
        sqlTokens()
            .dropWhile { token -> token.startOffset < item.startOffset }
            .takeWhile { token -> token.startOffset < item.endOffset }
            .filter { token -> parenthesisDepths[token.startOffset] == itemDepth }
            .toList()
    val primary =
        itemTokens
            .zipWithNext()
            .firstOrNull { [left, right] ->
                left.isTerm(SqlDialectSourceTerm.Primary) && right.normalizedText == "key"
            }
            ?.first
            ?: return null
    val key = itemTokens.getOrNull(itemTokens.indexOf(primary) + 1) ?: return null
    val open =
        sqlCharacters()
            .dropWhile { character -> character.offset < key.endOffset }
            .takeWhile { character -> character.offset < item.endOffset }
            .firstOrNull { (val offset, val value) ->
                value == '(' && parenthesisDepths[offset] == itemDepth
            }
            ?: return null
    val close = matchingClosingParenthesisOffset(open.offset)?.takeIf { it <= item.endOffset } ?: return null
    val columnDepth = parenthesisDepths[open.offset] + 1
    val hasMultipleColumns =
        sqlCharacters()
            .dropWhile { character -> character.offset <= open.offset }
            .takeWhile { character -> character.offset < close }
            .any { (val offset, val value) -> value == ',' && parenthesisDepths[offset] == columnDepth }
    return if (hasMultipleColumns) primary else null
}
