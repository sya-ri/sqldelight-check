package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.Fix
import dev.s7a.sqldelight.check.api.FixSafety
import dev.s7a.sqldelight.check.api.RuleDiagnostic
import dev.s7a.sqldelight.check.api.RuleId
import dev.s7a.sqldelight.check.api.Severity
import dev.s7a.sqldelight.check.api.SourceFileKind
import dev.s7a.sqldelight.check.api.SourcePosition
import dev.s7a.sqldelight.check.api.SourceRange
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole
import dev.s7a.sqldelight.check.api.SqlSourceBlock
import dev.s7a.sqldelight.check.api.SqlSourceBlockKind
import dev.s7a.sqldelight.check.api.SqlSourceStructure
import dev.s7a.sqldelight.check.api.SqlSourceTokenContext
import dev.s7a.sqldelight.check.api.TextEdit
import dev.s7a.sqldelight.check.rule.api.DiagnosticReporter
import dev.s7a.sqldelight.check.rule.api.Rule
import dev.s7a.sqldelight.check.rule.api.RuleContext
import dev.s7a.sqldelight.check.rule.api.positiveIntOption

private const val DEFAULT_INDENT_SIZE = 4

/**
 * Reports SQL lines whose indentation does not match their source structure.
 *
 * Clause contents are indented one level. Multiline expressions, subqueries and
 * CASE blocks align their closing token with the line that opened the block.
 */
public class SourceIndentationRule : Rule {
    private val indentSizeOption by positiveIntOption("indentSize", DEFAULT_INDENT_SIZE)

    override val id: RuleId = RuleId("source-indentation")
    override val defaultSeverity: Severity = Severity.Warning
    override val defaultEnable: Boolean = true

    override fun run(
        context: RuleContext,
        reporter: DiagnosticReporter,
    ) {
        val content = context.file.content
        val indentSize = context.options[indentSizeOption]
        val layout = SourceLayout(context.sourceStructure, content, context.file.kind == SourceFileKind.Query)
        val mappedTypes = content.mappedTypeNames(context.database.dialect.sourcePatterns).toList()
        content.linesWithRanges().forEach { line ->
            val first = line.firstNonWhitespaceOffset ?: return@forEach
            val level = layout.consumeLine(first, line.endOffset) ?: return@forEach
            if (line.startsInsideLiteralOrComment) return@forEach
            if (mappedTypes.hasBindingStartAt(first) || mappedTypes.containsOffset(first)) return@forEach

            val actualLength = first - line.startOffset
            val expectedLength = level * indentSize
            if (actualLength == expectedLength && line.text.take(actualLength).all { it == ' ' }) return@forEach
            val range = SourceRange(SourcePosition(line.number, 1), SourcePosition(line.number, actualLength + 1))
            reporter.report(
                RuleDiagnostic(
                    severity = defaultSeverity,
                    message = "SQL source indentation should match its layout.",
                    file = context.file,
                    range = range,
                    database = context.database,
                    fixes =
                        listOf(
                            Fix(
                                title = "Align SQL source indentation",
                                safety = FixSafety.Safe,
                                edits = listOf(TextEdit(range = range, replacement = " ".repeat(expectedLength))),
                            ),
                        ),
                ),
            )
        }
    }
}

private class SourceLayout(
    private val structure: SqlSourceStructure,
    private val content: String,
    private val allowGroups: Boolean,
) {
    private val multilineStatements =
        structure.blocks
            .filter { it.kind == SqlSourceBlockKind.Statement && content.hasNewlineBetween(it.startOffset, it.endOffset) }
            .mapTo(mutableSetOf()) { it.statementIndex }
    private val openingBlocks =
        structure.blocks
            .filter {
                it.kind == SqlSourceBlockKind.ParenthesizedExpression ||
                    it.kind == SqlSourceBlockKind.Subquery ||
                    it.kind == SqlSourceBlockKind.CaseExpression
            }
            .associateBy { it.startTokenIndex }

    private val scopes = ArrayDeque<Scope>().apply { add(Scope(level = 0)) }
    private var tokenIndex = 0

    fun consumeLine(first: Int, end: Int): Int? {
        val next = structure.tokens.getOrNull(tokenIndex) ?: return null
        val token = next.takeIf { it.token.startOffset == first }
        val level = scopes.last().lineLevel(token, structure)
        val inGroup = scopes.size > 1 && scopes[1].block == null
        while (tokenIndex < structure.tokens.size && structure.tokens[tokenIndex].token.startOffset < end) {
            consumeToken(structure.tokens[tokenIndex++], level)
        }
        if (!inGroup && next.statementIndex !in multilineStatements) return null
        // Source tokens omit literals, quoted names and named binds.
        if (token == null && content[first] !in valuePrefixes) return null
        return level
    }

    private fun consumeToken(token: SqlSourceTokenContext, level: Int) {
        val block = openingBlocks[token.index]
        val scope = scopes.last()
        when {
            scope.closesAt(token) -> scopes.removeLast()
            block != null -> scopes.addLast(Scope(level + 1, block))
            allowGroups && token.token.text == "{" -> scopes.addLast(Scope(level + 1))
            token.token.text == ";" -> scope.inClause = false
            token.startsClause() -> scope.inClause = true
        }
    }
}

private const val valuePrefixes = ":'\"`[$"

private class Scope(
    val level: Int,
    val block: SqlSourceBlock? = null,
) {
    var inClause = false

    fun closesAt(token: SqlSourceTokenContext): Boolean =
        if (block != null) token.index == block.endTokenIndex - 1 else level > 0 && token.token.text == "}"

    fun lineLevel(token: SqlSourceTokenContext?, structure: SqlSourceStructure): Int {
        if (token != null && closesAt(token)) return level - 1
        if (block?.kind == SqlSourceBlockKind.CaseExpression) {
            return if (token?.token?.normalizedText in caseBranches) level else level + 1
        }
        if (token?.token?.normalizedText == "on") {
            val statement = structure.tokensInStatement(token.statementIndex).first()
            if (token.parenthesisDepth == 0 && statement.matches(SqlDialectSourcePatternRole.CreateIndexStatementStart)) return level + 1
            if (token.parenthesisDepth == 1 && block?.kind == SqlSourceBlockKind.ParenthesizedExpression &&
                statement.matches(SqlDialectSourcePatternRole.CreateTableStatementStart)
            ) {
                return level + 1
            }
        }
        if (token?.startsClause() == true) return level
        if (block?.kind == SqlSourceBlockKind.ParenthesizedExpression) {
            val introducer = structure.tokens.getOrNull(block.startTokenIndex - 1)?.token?.normalizedText
            if (introducer == "over" && inClause) {
                return if (token?.token?.normalizedText in windowFrameStarts) level else level + 1
            }
            if (token != null && token.matches(SqlDialectSourcePatternRole.BooleanOperator) &&
                introducer == "check"
            ) {
                return level + 1
            }
            if (token != null && token.isColumnConstraintContinuation(structure)) return level + 1
            return level
        }
        return if (inClause) level + 1 else level
    }
}

private fun SqlSourceTokenContext.isColumnConstraintContinuation(structure: SqlSourceStructure): Boolean {
    if (parenthesisDepth != 1 || !matches(SqlDialectSourcePatternRole.ColumnConstraintStart)) return false
    val previous = structure.tokens.getOrNull(index - 1) ?: return false
    return previous.token.text != "," &&
        previous.token.text != "(" &&
        structure.tokensInStatement(statementIndex).first().matches(SqlDialectSourcePatternRole.CreateTableStatementStart)
}

private fun SqlSourceTokenContext.startsClause(): Boolean =
    matches(SqlDialectSourcePatternRole.ClauseBoundary) ||
        matches(SqlDialectSourcePatternRole.MajorClauseStart) ||
        matches(SqlDialectSourcePatternRole.SqlDelightExecutableStatementStart) ||
        matches(SqlDialectSourcePatternRole.SelectListStart) ||
        token.normalizedText == "with"

private val caseBranches = setOf("when", "then", "else")
