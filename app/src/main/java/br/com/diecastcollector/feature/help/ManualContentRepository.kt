package br.com.diecastcollector.feature.help

/** Superfície de leitura da ajuda (T1017): manifest, tópico e índice de busca. */
public interface ManualContentRepository {

    /** Manifest decodificado uma vez e memorizado durante a vida do repositório. */
    public suspend fun manifest(): ManualManifest

    /** Tópico decodificado sob demanda; nenhum capítulo inteiro fica em memória sem uso. */
    public suspend fun topic(topicId: String): HelpTopic

    /** Índice invertido gerado na compilação; carregado na primeira busca. */
    public suspend fun searchIndex(): ManualSearchIndex

    /** Ajuda rápida por identificador: `elementos:` de todos os capítulos (T1035). */
    public suspend fun elements(): Map<String, HelpElementRef>

    /** Itens de «Problemas comuns»/«Mensagens» de todos os capítulos (T1038, D-05). */
    public suspend fun faq(): List<HelpFaqItem>
}

/** Onde vive o elemento e o texto que o manual traz para ele. */
public data class HelpElementRef(
    public val topicId: String,
    public val topicTitle: String,
    public val element: HelpElement,
)
