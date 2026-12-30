package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.sqlQuotedEndAt

internal data class BlockComment(
    val startOffset: Int,
    val endOffset: Int,
)

internal fun String.blockComments(): Sequence<BlockComment> =
    sequence {
        var index = 0
        while (index < length) {
            val quotedEnd = sqlQuotedEndAt(index)
            index =
                when {
                    quotedEnd != null -> quotedEnd
                    startsWith("--", index) -> skipLineComment(index)
                    startsWith("/*", index) -> {
                        val end = skipBlockComment(index)
                        yield(BlockComment(startOffset = index, endOffset = end))
                        end
                    }
                    else -> index + 1
                }
        }
    }
