package br.com.diecastcollector.domain.model

/**
 * Escopo da vitrine (spec 036, FR-002).
 *
 * `All` é o acervo inteiro (aberto pelo Catálogo); `Collection` são os exemplares
 * vinculados aos itens de uma coleção (aberto pelo detalhe dela).
 */
public sealed interface ShowcaseScope {
    public data object All : ShowcaseScope

    public data class Collection(public val collectionId: String) : ShowcaseScope
}

/**
 * Um exemplar pronto para a vitrine: foto principal e legenda de apoio.
 *
 * A legenda tem fabricante, modelo e nome da variante — nunca valores, localização ou
 * notas (FR-005, FR-012).
 */
public data class ShowcaseItem(
    public val exemplarId: String,
    public val manufacturerName: String,
    public val modelName: String,
    public val variantLabel: String?,
    public val photoPath: String,
) {
    public val caption: String
        get() = listOfNotNull(
            manufacturerName.takeIf { it.isNotBlank() },
            modelName.takeIf { it.isNotBlank() },
            variantLabel?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
}

/**
 * Regra de avançar e voltar com ciclo (FR-008), sem depender de interface.
 *
 * Com um item só, o índice fica parado em 0. Com lista vazia, retorna -1.
 */
public object ShowcasePager {
    public fun next(index: Int, size: Int): Int = when {
        size <= 0 -> -1
        size == 1 -> 0
        index < 0 -> 0
        else -> (index + 1) % size
    }

    public fun previous(index: Int, size: Int): Int = when {
        size <= 0 -> -1
        size == 1 -> 0
        index <= 0 -> size - 1
        else -> (index - 1) % size
    }
}
