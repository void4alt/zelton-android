package app.zelton.tools.engine

enum class DiffType { SAME, ADDED, REMOVED }

data class DiffLine(val type: DiffType, val text: String, val lineA: Int?, val lineB: Int?)

data class DiffResult(val lines: List<DiffLine>, val added: Int, val removed: Int) {
    fun unified(): String = buildString {
        lines.forEach { line ->
            val prefix = when (line.type) {
                DiffType.SAME -> "  "
                DiffType.ADDED -> "+ "
                DiffType.REMOVED -> "- "
            }
            append(prefix).append(line.text).append('\n')
        }
    }
}

object DiffEngine {

    fun diff(left: String, right: String, ignoreWhitespace: Boolean = false): DiffResult {
        val a = left.lines()
        val b = right.lines()
        val na = a.size
        val nb = b.size
        val key: (String) -> String = if (ignoreWhitespace) { s -> s.trim().replace(Regex("\\s+"), " ") } else { s -> s }

        val lcs = Array(na + 1) { IntArray(nb + 1) }
        for (i in 1..na) {
            for (j in 1..nb) {
                lcs[i][j] = if (key(a[i - 1]) == key(b[j - 1])) lcs[i - 1][j - 1] + 1
                else maxOf(lcs[i - 1][j], lcs[i][j - 1])
            }
        }

        val result = mutableListOf<DiffLine>()
        var i = na
        var j = nb
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && key(a[i - 1]) == key(b[j - 1]) -> {
                    result.add(DiffLine(DiffType.SAME, a[i - 1], i, j)); i--; j--
                }
                j > 0 && (i == 0 || lcs[i][j - 1] >= lcs[i - 1][j]) -> {
                    result.add(DiffLine(DiffType.ADDED, b[j - 1], null, j)); j--
                }
                else -> {
                    result.add(DiffLine(DiffType.REMOVED, a[i - 1], i, null)); i--
                }
            }
        }
        result.reverse()
        val added = result.count { it.type == DiffType.ADDED }
        val removed = result.count { it.type == DiffType.REMOVED }
        return DiffResult(result, added, removed)
    }
}
