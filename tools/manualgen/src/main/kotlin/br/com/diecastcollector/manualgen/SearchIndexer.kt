package br.com.diecastcollector.manualgen

/**
 * Índice invertido pronto para o app (T1012, R-06): normalização feita uma vez na geração,
 * postagens por bloco e `inTitle` para títulos/section titles.
 */
internal data class Posting(val topicId: String, val blockId: String, val inTitle: Boolean)

internal object SearchIndexer {

    fun build(topics: List<Topic>): Map<String, List<Posting>> {
        val index = sortedMapOf<String, LinkedHashMap<Pair<String, String>, Boolean>>()

        fun post(term: String, topicId: String, blockId: String, inTitle: Boolean) {
            if (term.length !in 2..40) return
            val postings = index.getOrPut(term) { LinkedHashMap() }
            val key = topicId to blockId
            postings[key] = (postings[key] ?: false) || inTitle
        }

        topics.forEach { topic ->
            val firstBlock = topic.blocks.firstOrNull()?.id ?: return@forEach
            tokens(topic.title).forEach { post(it, topic.id, firstBlock, true) }

            topic.sections.forEach { section ->
                val sectionBlock = section.blocks.firstOrNull()?.id ?: firstBlock
                tokens(section.title).forEach { post(it, topic.id, sectionBlock, true) }
                section.blocks.forEach { block -> indexBlock(block, topic.id, ::post) }
            }
            topic.intro.forEach { block -> indexBlock(block, topic.id, ::post) }

            topic.faq.forEach { item ->
                tokens(item.question).forEach { post(it, topic.id, item.blockId, true) }
                tokens(item.answer).forEach { post(it, topic.id, item.blockId, false) }
            }
        }

        return index.mapValues { (_, postings) ->
            postings.entries
                .sortedWith(compareBy({ it.key.first }, { it.key.second }))
                .map { Posting(it.key.first, it.key.second, it.value) }
        }
    }

    private fun indexBlock(
        block: Block,
        topicId: String,
        post: (String, String, String, Boolean) -> Unit,
    ) {
        when (block) {
            is TextBlock -> tokens(block.text).forEach { post(it, topicId, block.id, false) }
            is ListBlock -> block.items.forEach { item ->
                tokens(item).forEach { post(it, topicId, block.id, false) }
            }
            is TableBlock -> {
                block.header.forEach { cell -> tokens(cell).forEach { post(it, topicId, block.id, true) } }
                block.rows.forEach { row ->
                    row.forEach { cell -> tokens(cell).forEach { post(it, topicId, block.id, false) } }
                }
            }
            is CalloutBlock -> tokens(block.text).forEach { post(it, topicId, block.id, false) }
            is FigureBlock -> {
                tokens(block.caption).forEach { post(it, topicId, block.id, false) }
                tokens(block.alt).forEach { post(it, topicId, block.id, false) }
            }
        }
    }
}
