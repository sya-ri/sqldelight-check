package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.sqlQuotedEndAt

internal data class LineComment(
    val startOffset: Int,
    val endOffset: Int,
)

internal fun String.lineComments(): Sequence<LineComment> =
    sequence {
        var index = 0
        while (index < length) {
            val quotedEnd = sqlQuotedEndAt(index)
            index =
                when {
                    quotedEnd != null -> quotedEnd
                    startsWith("--", index) -> {
                        val end = skipLineComment(index)
                        yield(LineComment(startOffset = index, endOffset = end))
                        end
                    }
                    startsWith("/*", index) -> skipBlockComment(index)
                    else -> index + 1
                }
        }
    }
