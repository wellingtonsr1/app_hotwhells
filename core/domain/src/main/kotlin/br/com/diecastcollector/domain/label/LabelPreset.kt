package br.com.diecastcollector.domain.label

/**
 * Contexto de abertura da geração de etiquetas (FR-4047).
 *
 * O ponto de entrada diz o que o usuário está a ver — um exemplar, uma localização ou os
 * itens de uma variante — e a tela de seleção começa com esses registros já marcados.
 * O formato é texto curto, próprio para a rota: `TIPO:id`, separado por vírgula.
 */
public object LabelPreset {

    /** Tipos de contexto que a rota aceita. */
    public enum class Type(public val tag: String) {
        EXEMPLAR("EX"),
        LOCATION("LC"),
        VARIANT("VR"),
        /** Todos os exemplares de uma localização e da sua subárvore (FR-4013). */
        LOCATION_ITEMS("LI"),
    }

    private const val SEPARATOR: String = ","
    private const val TAG_SEPARATOR: Char = ':'

    public fun forExemplar(id: String): String = "${Type.EXEMPLAR.tag}$TAG_SEPARATOR$id"

    public fun forLocation(id: String): String = "${Type.LOCATION.tag}$TAG_SEPARATOR$id"

    public fun forLocationItems(id: String): String = "${Type.LOCATION_ITEMS.tag}$TAG_SEPARATOR$id"

    /** Variante: todos os exemplares dela entram na seleção. */
    public fun forVariant(id: String): String = "${Type.VARIANT.tag}$TAG_SEPARATOR$id"

    /** Junta os contextos numa única rota, sem repetir ids e sem reordenar. */
    public fun encode(presets: List<String>): String =
        idsOf(presets.joinToString(SEPARATOR)).let { ids ->
            // Repetição não acrescenta nada: a primeira ocorrência manda.
            ids.joinToString(SEPARATOR) { id -> presets.first { it.substringAfter(TAG_SEPARATOR) == id } }
        }

    /** Ids do contexto, sem repetição e na ordem recebida. */
    public fun idsOf(preset: String): List<String> =
        preset.split(SEPARATOR)
            .mapNotNull { parte -> parte.substringAfter(TAG_SEPARATOR, "").takeIf(String::isNotBlank) }
            .distinct()

    /** Tipo do primeiro contexto; `null` quando o texto não traz um tipo conhecido. */
    public fun typeOf(preset: String): Type? =
        Type.entries.firstOrNull { tipo -> preset.startsWith("${tipo.tag}$TAG_SEPARATOR") }

    /** `true` quando o id veio de uma variante e precisa de expansão para exemplares. */
    public fun isVariant(preset: String): Boolean = typeOf(preset) == Type.VARIANT
}
