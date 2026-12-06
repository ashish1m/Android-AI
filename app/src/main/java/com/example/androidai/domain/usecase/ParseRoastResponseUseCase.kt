package com.example.androidai.domain.usecase

import com.example.androidai.domain.model.ParsedRoast
import javax.inject.Inject

class ParseRoastResponseUseCase @Inject constructor() {

    private enum class Section { NONE, ROAST, FIX, SCORE }

    operator fun invoke(rawReply: String): ParsedRoast {
        if (rawReply.isBlank()) return ParsedRoast.Plain("")

        var currentSection = Section.NONE
        var hasRoast = false
        var hasFix = false
        var hasScore = false
        val roastLines = mutableListOf<String>()
        val fixLines = mutableListOf<String>()
        var parsedScore: Int? = null

        rawReply.lines().forEach { line ->
            val trimmedStart = line.trimStart()
            when {
                trimmedStart.startsWith(ROAST_PREFIX, ignoreCase = true) -> {
                    hasRoast = true
                    currentSection = Section.ROAST
                    val content = trimmedStart.substring(ROAST_PREFIX.length).trim()
                    if (content.isNotEmpty()) {
                        roastLines.add(content)
                    }
                }

                trimmedStart.startsWith(FIX_PREFIX, ignoreCase = true) -> {
                    hasFix = true
                    currentSection = Section.FIX
                    val content = trimmedStart.substring(FIX_PREFIX.length).trimStart()
                    if (content.isNotEmpty()) {
                        fixLines.add(content)
                    }
                }

                trimmedStart.startsWith(SCORE_PREFIX, ignoreCase = true) -> {
                    hasScore = true
                    currentSection = Section.SCORE
                    val content = trimmedStart.substring(SCORE_PREFIX.length).trim()
                    parsedScore = SCORE_REGEX.find(content)
                        ?.groupValues
                        ?.getOrNull(1)
                        ?.toIntOrNull()
                        ?.coerceIn(MIN_SCORE, MAX_SCORE)
                }

                else -> when (currentSection) {
                    Section.ROAST -> {
                        val trimmed = line.trim()
                        if (trimmed.isNotEmpty()) {
                            roastLines.add(trimmed)
                        }
                    }

                    Section.FIX -> {
                        fixLines.add(line)
                    }

                    Section.SCORE, Section.NONE -> Unit
                }
            }
        }

        val roast = roastLines.joinToString(separator = "\n").trim()
        val fix = cleanFixLines(fixLines)
        val score = parsedScore

        return if (hasRoast && hasFix && hasScore && score != null && roast.isNotEmpty() && fix.isNotEmpty()) {
            ParsedRoast.Structured(
                roast = roast,
                fix = fix,
                score = score,
            )
        } else {
            ParsedRoast.Plain(rawReply)
        }
    }

    private fun cleanFixLines(rawLines: List<String>): String {
        val trimmedBlankEdges = rawLines
            .dropWhile { it.isBlank() }
            .dropLastWhile { it.isBlank() }

        if (trimmedBlankEdges.isEmpty()) return ""

        val strippedFences = if (
            trimmedBlankEdges.size >= 2 &&
            trimmedBlankEdges.first().trimStart().startsWith(CODE_FENCE) &&
            trimmedBlankEdges.last().trim() == CODE_FENCE
        ) {
            trimmedBlankEdges.subList(1, trimmedBlankEdges.size - 1)
                .dropWhile { it.isBlank() }
                .dropLastWhile { it.isBlank() }
        } else {
            trimmedBlankEdges
        }

        return strippedFences.joinToString(separator = "\n")
    }

    private companion object {
        const val ROAST_PREFIX = "Roast:"
        const val FIX_PREFIX = "Fix:"
        const val SCORE_PREFIX = "Score:"
        const val CODE_FENCE = "```"
        const val MIN_SCORE = 0
        const val MAX_SCORE = 10
        val SCORE_REGEX = Regex("""(\d+)""")
    }
}
