package br.com.diecastcollector.data.search

/**
 * Prepara o termo digitado para o índice FTS (spec 019, FR-1901–FR-1906).
 *
 * O índice quebra o conteúdo em sequências alfanuméricas (`F-150` → `f`, `150`), então a
 * consulta precisa emitir um prefixo por sequência e justapor tudo — a conjunção implícita
 * do FTS4 no SQLite do Android. Todas as partes precisam existir no item, sem exigir ordem.
 *
 * A caixa e o acento não são tratados aqui: o tokenizador do índice já os normaliza, e
 * duplicar essa regra criaria uma segunda fonte de verdade.
 *
 * Devolve `null` quando não há nenhuma sequência alfanumérica; nesse caso a busca deve
 * mostrar a listagem normal, não o estado de nenhum resultado.
 */
internal fun buildSearchMatch(query: String): String? {
    val tokens = query
        .split(NON_ALPHANUMERIC)
        .filter { it.isNotEmpty() }
    return if (tokens.isEmpty()) null else tokens.joinToString(" ") { "$it*" }
}

/** Mesmo critério de separador do tokenizador do índice: tudo que não é letra/número. */
private val NON_ALPHANUMERIC = Regex("[^\\p{L}\\p{N}]+")
