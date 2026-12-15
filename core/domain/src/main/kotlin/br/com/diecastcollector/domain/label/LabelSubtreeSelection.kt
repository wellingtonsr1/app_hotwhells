package br.com.diecastcollector.domain.label

import br.com.diecastcollector.domain.model.LocationNode

/**
 * Opções de seleção de uma localização com sublocalizações (spec 023, FR-4013, US3 cenário 4).
 *
 * Quando a localização tem sublocalizações, o usuário escolhe entre os exemplares diretamente
 * nela ou os de toda a subárvore. A contagem de cada opção é derivada do nó, sem consulta e
 * sem contador armazenado.
 */
public object LabelSubtreeSelection {

    /** Contagens mostradas ao usuário para decidir se inclui a subárvore. */
    public data class Options(
        public val directCount: Int,
        public val subtreeCount: Int,
        public val hasChildren: Boolean,
    ) {
        /** Só pergunta quando há sublocalização; sem filhos a subárvore é a própria localização. */
        public val asksUser: Boolean
            get() = hasChildren
    }

    public fun options(node: LocationNode): Options = Options(
        directCount = node.exemplarCount,
        subtreeCount = node.subtreeExemplarCount,
        hasChildren = node.children.isNotEmpty(),
    )

    /**
     * Ids das localizações abrangidas: só a própria ou ela e toda a subárvore, conforme a
     * escolha. A ordem é a da árvore, sem repetição.
     */
    public fun locationIds(node: LocationNode, includeSubtree: Boolean): List<String> {
        if (!includeSubtree) return listOf(node.id)
        val ids = mutableListOf<String>()
        fun visitar(atual: LocationNode) {
            ids += atual.id
            atual.children.forEach(::visitar)
        }
        visitar(node)
        return ids.distinct()
    }
}
