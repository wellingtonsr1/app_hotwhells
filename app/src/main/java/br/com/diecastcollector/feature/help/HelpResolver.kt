package br.com.diecastcollector.feature.help

/** Capítulo escolhido para a ajuda contextual e o ponto em que ele abre (D-08). */
public data class HelpTarget(
    public val topicId: String,
    public val openAtStart: Boolean,
)

/**
 * Resolve a rota atual para o capítulo da ajuda (T1030/T1019, FR-1016a).
 *
 * Precedência fixa: `tela` antes de `cobre`. Sem relação não há botão de ajuda — nunca se
 * escolhe capítulo por semelhança de nome. Capítulo de assunto não tem rota e por isso
 * nunca é devolvido aqui.
 */
public object HelpResolver {

    public fun resolve(routePattern: String?, manifest: ManualManifest): HelpTarget? {
        val route = normalize(routePattern) ?: return null
        manifest.topics.firstOrNull { route in it.screens }?.let { topic ->
            return HelpTarget(topic.id, openAtStart = false)
        }
        manifest.topics.firstOrNull { route in it.covers }?.let { topic ->
            return HelpTarget(topic.id, openAtStart = true)
        }
        return null
    }

    /** Padrão de rota sem query e sem barra final; rota vazia não resolve nada. */
    public fun normalize(routePattern: String?): String? =
        routePattern?.substringBefore('?')?.trimEnd('/')?.takeIf { it.isNotEmpty() }
}
