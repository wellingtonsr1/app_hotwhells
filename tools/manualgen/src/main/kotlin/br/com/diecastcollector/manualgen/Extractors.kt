package br.com.diecastcollector.manualgen

/**
 * Extratores do manual (T1011): linha da tabela de elementos → `ElementHelp`;
 * «Problemas comuns» e «Mensagens e situações especiais» → itens de FAQ.
 * Nada é inventado: `rule`/`example` só existem quando a fonte os traz (FR-1030).
 */
internal object ElementExtractor {

    fun extract(chapter: Chapter, content: ParsedContent, topicId: String, groupId: String): List<ElementHelp> {
        val meta = chapter.meta ?: return emptyList()
        if (meta.elementos.isEmpty()) return emptyList()

        val table = content.sections.firstOrNull { it.id == "elementos" }
            ?.blocks?.filterIsInstance<TableBlock>()?.firstOrNull() ?: return emptyList()
        val rules = content.sections.firstOrNull { it.id == "regras" }?.blocks.orEmpty()
        val examples = content.sections.firstOrNull { it.id == "exemplos" }?.blocks.orEmpty()

        return meta.elementos.map { (id, label) ->
            val row = table.rows.firstOrNull {
                normalizeTerm(plainText(it.firstOrNull().orEmpty())) == normalizeTerm(label)
            }
            val text = row.orEmpty()
                .map { plainText(it) }
                .filter { it.isNotEmpty() && it != "-" && it != "—" }
                .joinToString(" — ")
            ElementHelp(
                id = id,
                label = label,
                text = text.ifEmpty { label },
                rule = firstMention(rules, label),
                example = firstMention(examples, label),
                blockId = table.id,
                line = meta.line,
            )
        }
    }

    private fun firstMention(blocks: List<Block>, label: String): String? {
        val needle = normalizeTerm(label)
        return blocks.asSequence()
            .mapNotNull { block ->
                when (block) {
                    is TextBlock -> block.text
                    is ListBlock -> block.items.firstOrNull { normalizeTerm(it).contains(needle) }
                    is CalloutBlock -> block.text
                    else -> null
                }
            }
            .firstOrNull { normalizeTerm(it).contains(needle) }
            ?.removePrefix("-")
            ?.trim()
    }
}

internal object FaqExtractor {

    fun extract(chapter: Chapter, content: ParsedContent, topicId: String, groupId: String): List<FaqItem> {
        val items = mutableListOf<FaqItem>()

        fun add(kind: String, blockId: String, question: String, answer: String) {
            if (question.isBlank()) return
            items += FaqItem(
                id = "$blockId#${items.size}",
                kind = kind,
                question = question,
                answer = answer,
                blockId = blockId,
                topicId = topicId,
                groupId = groupId,
            )
        }

        content.sections.forEach { section ->
            when (section.id) {
                "problemas" -> section.blocks.forEach { block ->
                    if (block is TableBlock) {
                        block.rows.forEach { row ->
                            val symptom = plainText(row.getOrNull(0).orEmpty())
                            val cause = plainText(row.getOrNull(1).orEmpty())
                            val action = plainText(row.getOrNull(2).orEmpty())
                            add("problema", block.id, symptom, joinAnswer(cause, action))
                        }
                    }
                }

                "mensagens" -> section.blocks.forEach { block ->
                    when (block) {
                        is TableBlock -> block.rows.forEach { row ->
                            val message = plainText(row.getOrNull(0).orEmpty()).trim('«', '»', '"')
                            val whenIt = plainText(row.getOrNull(1).orEmpty())
                            val action = plainText(row.getOrNull(2).orEmpty())
                            add("mensagem", block.id, message, joinAnswer(whenIt, action))
                        }
                        is ListBlock -> block.items.forEach { item ->
                            val parts = item.split("—", limit = 2)
                            add(
                                "mensagem",
                                block.id,
                                plainText(parts[0]).trim('«', '»', '"'),
                                plainText(parts.getOrElse(1) { "" }),
                            )
                        }
                        else -> Unit
                    }
                }

                else -> Unit
            }
        }

        return items
    }

    private fun joinAnswer(first: String, second: String): String =
        listOf(first, second).filter { it.isNotEmpty() && it != "-" && it != "—" }.joinToString(" — ")
}
