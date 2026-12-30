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
 * Reports multiline INSERT column and VALUES lists that do not use one item per line.
 */
public class InsertValuesNewlineRule : Rule {
    override val id: RuleId = RuleId("insert-values-newline")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        val tokens = content.sqlTokens().toList()
        val parenthesisDepths = content.computeParenthesisDepths()
        tokens.forEachIndexed { index, token ->
            if (!token.isTerm(SqlDialectSourceTerm.Insert)) return@forEachIndexed
            val statementEnd = content.statementEndAfter(token.startOffset)
            (val valuesStart = startOffset, val valuesEnd = endOffset) =
                tokens.firstTermAfter(index + 1, statementEnd, SqlDialectSourceTerm.Values) ?: return@forEachIndexed

            content.insertColumnListBetween(token.endOffset, valuesStart)?.let { list ->
                content.reportMisalignedInsertList(list, reporter, context, parenthesisDepths)
            }

            var open = content.skipWhitespaceAndComments(valuesEnd, statementEnd)
            while (open < statementEnd && content[open] == '(') {
                val close = content.matchingClosingParenthesisOffset(open) ?: break
                if (close >= statementEnd) break
                content.reportMisalignedInsertList(
                    ParenthesizedList(openOffset = open, closeOffset = close),
                    reporter,
                    context,
                    parenthesisDepths,
                )

                val comma = content.skipWhitespaceAndComments(close + 1, statementEnd)
                if (comma >= statementEnd || content[comma] != ',') break
                open = content.skipWhitespaceAndComments(comma + 1, statementEnd)
            }
        }
    }

    private fun String.reportMisalignedInsertList(
        list: ParenthesizedList,
        reporter: DiagnosticReporter,
        context: RuleContext,
        parenthesisDepths: IntArray,
    ) {
        val itemDepth = parenthesisDepths[list.openOffset] + 1
        val items = commaSeparatedClauseItems(list.openOffset + 1, list.closeOffset, itemDepth, parenthesisDepths)
        if (!isMultilineItemList(items)) return
        val misplacedItemStarts = misplacedItemStarts(items)
        if (misplacedItemStarts.isEmpty()) return
        reporter.report(
            RuleDiagnostic(
                severity = defaultSeverity,
                message = "Multiline INSERT column and VALUES lists should put each item on its own line.",
                file = context.file,
                range = rangeAtOffsets(list.openOffset, list.closeOffset + 1),
                database = context.database,
                fixes = listOf(startOwnLineFix(misplacedItemStarts, "Move INSERT list items to their own lines")),
            ),
        )
    }
}

private data class ParenthesizedList(
    val openOffset: Int,
    val closeOffset: Int,
)

private fun String.insertColumnListBetween(
    startOffset: Int,
    endOffset: Int,
): ParenthesizedList? {
    val open =
        sqlCharacters(startOffset)
            .takeWhile { character -> character.offset < endOffset }
            .firstOrNull { character -> character.value == '(' }
            ?: return null
    val close = matchingClosingParenthesisOffset(open.offset) ?: return null
    return if (close < endOffset) ParenthesizedList(openOffset = open.offset, closeOffset = close) else null
}
