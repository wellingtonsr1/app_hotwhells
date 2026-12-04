package br.com.diecastcollector.feature.help

/**
 * Lista tipada e estável do capítulo (R-04).
 *
 * A mesma lista alimenta a `LazyColumn` e o cálculo da seção visível: título, introdução,
 * cabeçalhos de seção, blocos e o link final. Nenhuma posição é inferida por índice fixo.
 */
public sealed interface ChapterItem {
    public val key: String

    public data class Title(
        public val number: Int,
        public val title: String,
    ) : ChapterItem {
        override val key: String get() = "title"
    }

    public data class IntroBlock(public val block: HelpBlock) : ChapterItem {
        override val key: String get() = "intro-${block.id}"
    }

    public data class SectionHeader(
        public val sectionId: String,
        public val title: String,
    ) : ChapterItem {
        override val key: String get() = "section-$sectionId"
    }

    public data class Block(
        public val sectionId: String?,
        public val block: HelpBlock,
    ) : ChapterItem {
        override val key: String get() = "block-${block.id}"
    }
}

public fun chapterItems(topic: HelpTopic): List<ChapterItem> = buildList {
    add(ChapterItem.Title(topic.number, topic.title))
    topic.intro.forEach { block -> add(ChapterItem.IntroBlock(block)) }
    topic.sections.forEach { section ->
        add(ChapterItem.SectionHeader(section.id, section.title))
        section.blocks.forEach { block -> add(ChapterItem.Block(section.id, block)) }
    }
}

/** Índice do cabeçalho da seção na lista do capítulo; `null` se ela não existe. */
public fun sectionItemIndex(topic: HelpTopic, sectionId: String?): Int? {
    if (sectionId.isNullOrBlank()) return null
    var index = 1 + topic.intro.size
    topic.sections.forEach { section ->
        if (section.id == sectionId) return index
        index += 1 + section.blocks.size
    }
    return null
}

/** Seção do item visível; título, introdução e link final não pertencem a uma seção. */
public fun sectionAt(itemIndex: Int, items: List<ChapterItem>): String? =
    when (val item = items.getOrNull(itemIndex)) {
        is ChapterItem.SectionHeader -> item.sectionId
        is ChapterItem.Block -> item.sectionId
        else -> null
    }
