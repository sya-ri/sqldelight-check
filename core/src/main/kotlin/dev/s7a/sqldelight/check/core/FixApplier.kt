package dev.s7a.sqldelight.check.core

import dev.s7a.sqldelight.check.api.Diagnostic
import dev.s7a.sqldelight.check.api.Fix
import dev.s7a.sqldelight.check.api.FixSafety
import dev.s7a.sqldelight.check.api.SourcePosition
import dev.s7a.sqldelight.check.api.TextEdit
import java.util.TreeMap

/**
 * Applies non-overlapping text edits from diagnostics.
 */
public class FixApplier {
    /**
     * Applies the first allowed fix from each diagnostic to [content].
     */
    public fun apply(
        content: String,
        diagnostics: List<Diagnostic>,
        allowUnsafe: Boolean,
    ): FixApplicationResult {
        val candidates = mutableListOf<FixCandidate>()
        val skippedFixes = mutableListOf<SkippedFix>()
        val lines by lazy(LazyThreadSafetyMode.NONE) { LineOffsets(content) }

        diagnostics.forEach { diagnostic ->
            val fix =
                diagnostic.fixes.firstOrNull { candidate ->
                    candidate.safety == FixSafety.Safe || allowUnsafe
                }
            if (fix == null) {
                skippedFixes += diagnostic.fixes.map { skippedFix ->
                    skippedFix.toSkippedFix(diagnostic, FixSkipReason.Unsafe)
                }
                return@forEach
            }

            val edits =
                fix.edits
                    .mapIndexedNotNull { index, edit -> edit.toOffsetEdit(lines, index) }
                    .sortedBy { edit -> edit.startOffset }
            if (edits.isEmpty() || edits.size != fix.edits.size) {
                skippedFixes += fix.toSkippedFix(diagnostic, FixSkipReason.InvalidRange)
                return@forEach
            }
            if (edits.hasOverlap()) {
                skippedFixes += fix.toSkippedFix(diagnostic, FixSkipReason.OverlappingEdits)
                return@forEach
            }
            candidates += FixCandidate(diagnostic = diagnostic, fix = fix, edits = edits)
        }

        val selected = mutableListOf<FixCandidate>()
        // A multi-edit fix owns only the spans it changes. For example, moving
        // SELECT targets must still allow formatting inside each expression.
        val occupied = TreeMap<Int, Int>()
        candidates
            .sortedBy { candidate -> candidate.edits.first().startOffset }
            .forEach { candidate ->
                if (candidate.edits.any { occupied.overlaps(it) }) {
                    skippedFixes += candidate.toSkippedFix(FixSkipReason.OverlappingCandidate)
                } else {
                    candidate.edits.forEach { (val startOffset, val endOffset) -> occupied[startOffset] = endOffset }
                    selected += candidate
                }
            }

        val builder = StringBuilder(content)
        selected
            .flatMap { candidate -> candidate.edits }
            .sortedWith(
                compareByDescending<OffsetEdit> { edit -> edit.startOffset }
                    .thenByDescending { edit -> edit.index },
            )
            .forEach { (val startOffset, val endOffset, val replacement) ->
                builder.replace(startOffset, endOffset, replacement)
            }

        return FixApplicationResult(
            content = builder.toString(),
            appliedFixes = selected.size,
            skippedFixes = skippedFixes.size,
            skippedFixDetails = skippedFixes,
        )
    }
}

private data class FixCandidate(
    val diagnostic: Diagnostic,
    val fix: Fix,
    val edits: List<OffsetEdit>,
) {
    fun toSkippedFix(reason: FixSkipReason): SkippedFix = fix.toSkippedFix(diagnostic, reason)
}

private fun TreeMap<Int, Int>.overlaps(edit: OffsetEdit): Boolean {
    val previous = floorEntry(edit.startOffset)
    // Competing insertions at one offset (e.g. a space and a newline) conflict too.
    if (previous != null && (previous.key == edit.startOffset || previous.value > edit.startOffset)) return true
    val next = higherKey(edit.startOffset) ?: return false
    return next < edit.endOffset
}

private data class OffsetEdit(
    val startOffset: Int,
    val endOffset: Int,
    val replacement: String,
    val index: Int,
)

private fun TextEdit.toOffsetEdit(
    lines: LineOffsets,
    index: Int,
): OffsetEdit? {
    val start = lines.offsetAt(range.start) ?: return null
    val end = lines.offsetAt(range.end) ?: return null
    if (end < start) return null
    return OffsetEdit(startOffset = start, endOffset = end, replacement = replacement, index = index)
}

private fun List<OffsetEdit>.hasOverlap(): Boolean =
    zipWithNext().any { [left, right] -> right.startOffset < left.endOffset }

private fun Fix.toSkippedFix(
    diagnostic: Diagnostic,
    reason: FixSkipReason,
): SkippedFix =
    SkippedFix(
        ruleId = diagnostic.ruleId,
        file = diagnostic.file,
        title = title,
        reason = reason,
    )

private class LineOffsets(content: String) {
    private val length = content.length
    private val starts = buildList {
        add(0)
        content.forEachIndexed { index, character -> if (character == '\n') add(index + 1) }
    }

    fun offsetAt(position: SourcePosition): Int? {
        val start = starts.getOrNull(position.line - 1) ?: return null
        val end = starts.getOrNull(position.line)?.minus(1) ?: length
        if (position.column < 1 || position.column - 1 > end - start) return null
        return start + (position.column - 1)
    }
}
