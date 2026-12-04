package br.com.diecastcollector.feature.help

import kotlin.math.roundToInt

/** Regras puras de posição e progresso (FR-2013, FR-2028, R-06). */

public fun progressPercent(position: Int, total: Int): Int {
    if (total <= 0 || position <= 0) return 0
    return (position.toDouble() / total * 100).roundToInt().coerceIn(0, 100)
}

/** Posição 1-based do tópico na ordem editorial; `null` quando ele não pertence ao manual. */
public fun positionOf(topicId: String, orderedTopics: List<HelpTopicSummary>): Int? =
    orderedTopics.indexOfFirst { it.id == topicId }
        .takeIf { it >= 0 }
        ?.plus(1)

public fun previousTopicId(topicId: String, orderedTopics: List<HelpTopicSummary>): String? {
    val index = orderedTopics.indexOfFirst { it.id == topicId }
    return if (index > 0) orderedTopics[index - 1].id else null
}

public fun nextTopicId(topicId: String, orderedTopics: List<HelpTopicSummary>): String? {
    val index = orderedTopics.indexOfFirst { it.id == topicId }
    return if (index >= 0) orderedTopics.getOrNull(index + 1)?.id else null
}

/**
 * Valida a posição salva contra o manifest atual.
 *
 * - tópico removido/ilegível → `null` (a ação de retomar não aparece);
 * - seção removida → a posição volta ao início do capítulo;
 * - caso válido → a própria posição.
 */
public fun validateReadingPosition(
    position: StoredReadingPosition,
    manifest: ManualManifest,
): StoredReadingPosition? {
    val topic = manifest.topic(position.topicId) ?: return null
    val sectionExists = position.sectionId == null ||
        topic.sections.any { section -> section.id == position.sectionId }
    return if (sectionExists) position else position.copy(sectionId = null)
}
