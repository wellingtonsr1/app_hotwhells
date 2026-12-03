package br.com.diecastcollector.feature.help

import java.text.Normalizer

/**
 * Trecho e destaque da pesquisa sobre o texto original (FR-1023, FR-1024).
 *
 * A comparação é feita em texto normalizado (minúsculas, sem acento), mas os intervalos
 * devolvidos apontam para o texto **original**: o destaque não altera uma vírgula do que o
 * manual diz. Só a primeira ocorrência de cada palavra do termo é destacada no bloco.
 */
internal object SearchText {

    /** Ocorrências dos termos do pedido, em ordem e sem sobreposição. */
    fun ranges(text: String, query: String): List<IntRange> {
        val tokens = ManualSearchIndex.tokens(query)
        if (tokens.isEmpty()) return emptyList()
        val (normalized, origins) = normalizeWithMap(text)
        val found = mutableListOf<IntRange>()
        tokens.forEach { token ->
            var from = 0
            while (from <= normalized.length - token.length) {
                val at = normalized.indexOf(token, from)
                if (at < 0) break
                val originalStart = origins[at]
                val originalEnd = origins[at + token.length - 1]
                found += originalStart..originalEnd
                from = at + token.length
                if (found.size >= MAX_RANGES) return@forEach
            }
        }
        return found.sortedBy { it.first }.distinct()
    }

    /** Janela curta do texto em volta da primeira ocorrência, com reticências. */
    fun snippet(text: String, query: String, window: Int = 140): String {
        val flat = plain(text).replace(Regex("\\s+"), " ").trim()
        val match = ranges(flat, query).firstOrNull()
            ?: return if (flat.length <= window) flat else flat.take(window).trimEnd() + "…"

        val start = (match.first - 40).coerceAtLeast(0)
        var end = (start + window).coerceAtMost(flat.length)
        // Não termina no meio de uma palavra legível.
        if (end < flat.length) {
            val space = flat.lastIndexOf(' ', end)
            if (space > match.last) end = space
        }
        val piece = flat.substring(start, end).trim()
        return (if (start > 0) "…" else "") + piece + (if (end < flat.length) "…" else "")
    }

    /** Texto legível do trecho: sem marcação inline, que não pertence a uma citação curta. */
    private fun plain(text: String): String =
        text.replace(Regex("\\[([^]]*)]\\([^)]*\\)"), "$1")
            .replace("**", "")
            .replace("`", "")

    private const val MAX_RANGES: Int = 8

    /** Texto normalizado + índice de cada caractere normalizado no original. */
    private fun normalizeWithMap(text: String): Pair<String, List<Int>> {
        val normalized = StringBuilder(text.length)
        val origins = ArrayList<Int>(text.length)
        text.forEachIndexed { index, char ->
            val decomposed = Normalizer.normalize(char.toString(), Normalizer.Form.NFD)
            decomposed.forEach { part ->
                if (!isMark(part)) {
                    normalized.append(part.lowercaseChar())
                    origins += index
                }
            }
        }
        return normalized.toString() to origins
    }

    private fun isMark(char: Char): Boolean =
        Character.getType(char) == Character.NON_SPACING_MARK.toInt()
}
