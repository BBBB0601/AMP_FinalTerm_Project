package com.example.myapplication.util

object DimensionsParser {
    data class ParsedDimensions(val width: Float, val depth: Float, val height: Float)

    private val labeledWidthRegex = Regex(
        """(?:가로|너비|폭|w)\s*[:=]?\s*(\d+(?:\.\d+)?)\s*(mm|cm|m)?""",
        RegexOption.IGNORE_CASE
    )
    private val labeledDepthRegex = Regex(
        """(?:깊이|세로|두께|d)\s*[:=]?\s*(\d+(?:\.\d+)?)\s*(mm|cm|m)?""",
        RegexOption.IGNORE_CASE
    )
    private val labeledHeightRegex = Regex(
        """(?:높이|h)\s*[:=]?\s*(\d+(?:\.\d+)?)\s*(mm|cm|m)?""",
        RegexOption.IGNORE_CASE
    )

    private val orderedExplicitRegex = Regex(
        """(?:가로|너비|폭|w)?\s*[:=]?\s*(\d+(?:\.\d+)?)\s*(mm|cm|m)?\s*[\*x×,/·]\s*(?:깊이|세로|d)?\s*[:=]?\s*(\d+(?:\.\d+)?)\s*(mm|cm|m)?\s*[\*x×,/·]\s*(?:높이|h)?\s*[:=]?\s*(\d+(?:\.\d+)?)\s*(mm|cm|m)?""",
        RegexOption.IGNORE_CASE
    )

    private val simpleTripleRegex = Regex(
        """(\d+(?:\.\d+)?)\s*[\*x×]\s*(\d+(?:\.\d+)?)\s*[\*x×]\s*(\d+(?:\.\d+)?)\s*(mm|cm|m)?""",
        RegexOption.IGNORE_CASE
    )

    fun parseText(text: String): ParsedDimensions? {
        if (text.isBlank()) return null

        val normalized = text
            .replace("\n", " ")
            .replace("(", " ")
            .replace(")", " ")
            .trim()

        // 1. 순서와 무관하게 라벨(가로/폭/W, 깊이/세로/D, 높이/H)이 모두 명시된 경우 우선 추출
        val wMatch = labeledWidthRegex.find(normalized)
        val dMatch = labeledDepthRegex.find(normalized)
        val hMatch = labeledHeightRegex.find(normalized)
        if (wMatch != null && dMatch != null && hMatch != null) {
            val w = toCm(wMatch.groupValues[1], wMatch.groupValues[2])
            val d = toCm(dMatch.groupValues[1], dMatch.groupValues[2])
            val h = toCm(hMatch.groupValues[1], hMatch.groupValues[2])
            if (w != null && d != null && h != null) {
                return ParsedDimensions(w, d, h)
            }
        }

        // 2. 구분자(*, x, ×, ,, /)로 연결된 3개 치수 추출
        val compact = normalized.replace(" ", "")
        val explicitMatch = orderedExplicitRegex.find(compact)
        if (explicitMatch != null) {
            val g = explicitMatch.groupValues
            val trailingUnit = g[6].ifBlank { g[4].ifBlank { g[2] } }
            val w = toCm(g[1], g[2].ifBlank { trailingUnit })
            val d = toCm(g[3], g[4].ifBlank { trailingUnit })
            val h = toCm(g[5], g[6].ifBlank { trailingUnit })
            if (w != null && d != null && h != null) {
                return ParsedDimensions(w, d, h)
            }
        }

        // 3. 단순 W x D x H 패턴 추출
        val simpleMatch = simpleTripleRegex.find(compact)
        if (simpleMatch != null) {
            val g = simpleMatch.groupValues
            val unit = g[4]
            val w = toCm(g[1], unit)
            val d = toCm(g[2], unit)
            val h = toCm(g[3], unit)
            if (w != null && d != null && h != null) {
                return ParsedDimensions(w, d, h)
            }
        }

        return null
    }

    private fun toCm(rawNumber: String, unit: String): Float? {
        val value = rawNumber.toFloatOrNull() ?: return null
        return when (unit.lowercase()) {
            "mm" -> value / 10f
            "m" -> value * 100f
            else -> value
        }
    }
}
