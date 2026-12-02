package br.com.diecastcollector.manualgen

import java.io.File

/**
 * Parser do corpo do capítulo (T1009): seções `### Título`, parágrafos, listas, passos,
 * tabelas pipe, citações (callout) e `<figure>`/`<figcaption>`.
 *
 * Nenhuma biblioteca de Markdown: o manual usa um subconjunto estável e a geração precisa
 * falhar com capítulo e linha (`contracts/source-markup.md` §4).
 */
internal data class ParsedContent(val intro: List<Block>, val sections: List<Section>)

private val TABLE_SEPARATOR = Regex("^\\|?[\\s:|-]+\\|?$")
private val LIST_ITEM = Regex("^[-*] .*")
private val STEP_ITEM = Regex("^\\d+\\. .*")

internal fun parseContent(chapter: Chapter, capturasDir: File): ParsedContent {
    val intro = mutableListOf<Block>()
    val sections = mutableListOf<Section>()
    var blocks: MutableList<Block> = intro
    var sectionId = "intro"
    var blockIndex = 0
    var figureIndex = 0

    fun nextBlockId(): String = "%02d#%s#%d".format(chapter.number, sectionId, blockIndex++)

    fun nextFigureId(): String = "%02d#fig#%d".format(chapter.number, ++figureIndex)

    fun startSection(title: String) {
        sectionId = canonicalSectionId(title)
        blockIndex = 0
        val list = mutableListOf<Block>()
        blocks = list
        sections += Section(sectionId, title, slugify(title), list)
    }

    var index = 0
    while (index < chapter.body.size) {
        val raw = chapter.body[index]
        val line = raw.trim()
        val lineNo = chapter.bodyStartLine + index

        when {
            line.isEmpty() || line == "---" || line.startsWith("<div") ||
                line == "</div>" || line.startsWith("## ") || line.startsWith("```") -> index++

            line.startsWith("### ") -> {
                startSection(line.removePrefix("### ").trim())
                index++
            }

            line.startsWith("<figure") -> {
                val collected = mutableListOf<String>()
                while (index < chapter.body.size) {
                    collected += chapter.body[index]
                    val closing = chapter.body[index].trim() == "</figure>"
                    index++
                    if (closing) break
                }
                blocks += parseFigure(nextFigureId(), collected.joinToString("\n"), lineNo, capturasDir)
            }

            line.startsWith(">") -> {
                val text = StringBuilder(line.removePrefix(">").trim())
                index++
                while (index < chapter.body.size && chapter.body[index].trim().startsWith(">")) {
                    text.append(' ').append(chapter.body[index].trim().removePrefix(">").trim())
                    index++
                }
                val content = text.toString().trim()
                if (!content.startsWith("**Tela**") && !content.startsWith("**Arquivo**")) {
                    val tone = if (Regex("atenção|aviso|importante", RegexOption.IGNORE_CASE).containsMatchIn(content)) {
                        "attention"
                    } else {
                        "info"
                    }
                    blocks += CalloutBlock(nextBlockId(), content, tone)
                }
            }

            line.startsWith("|") -> {
                val header = mutableListOf<String>()
                val rows = mutableListOf<List<String>>()
                while (index < chapter.body.size && chapter.body[index].trim().startsWith("|")) {
                    val cells = splitRow(chapter.body[index])
                    when {
                        TABLE_SEPARATOR.matches(chapter.body[index].trim()) -> Unit
                        header.isEmpty() -> header += cells
                        else -> rows += cells
                    }
                    index++
                }
                if (header.isNotEmpty()) {
                    blocks += TableBlock(nextBlockId(), header, rows)
                }
            }

            LIST_ITEM.matches(line) || STEP_ITEM.matches(line) -> {
                val ordered = STEP_ITEM.matches(line)
                val items = mutableListOf<String>()
                val marker = if (ordered) STEP_ITEM else LIST_ITEM
                while (index < chapter.body.size) {
                    val candidate = chapter.body[index].trim()
                    when {
                        marker.matches(candidate) -> items += candidate.substringAfter(' ').trim()
                        candidate.isEmpty() -> break
                        chapter.body[index].startsWith("  ") && items.isNotEmpty() ->
                            items[items.lastIndex] = items.last() + " " + candidate
                        else -> break
                    }
                    index++
                }
                blocks += ListBlock(nextBlockId(), items, ordered)
            }

            else -> {
                val paragraph = StringBuilder(line)
                index++
                while (index < chapter.body.size) {
                    val candidate = chapter.body[index].trim()
                    val stops = candidate.isEmpty() || candidate.startsWith("### ") ||
                        candidate.startsWith("|") || candidate.startsWith(">") ||
                        candidate.startsWith("<figure") || candidate.startsWith("<div") ||
                        candidate == "---" || candidate.startsWith("```") ||
                        LIST_ITEM.matches(candidate) || STEP_ITEM.matches(candidate)
                    if (stops) break
                    paragraph.append(' ').append(candidate)
                    index++
                }
                blocks += TextBlock(nextBlockId(), paragraph.toString().replace(Regex("\\s+"), " ").trim())
            }
        }
    }

    return ParsedContent(intro.toList(), sections.toList())
}

private fun splitRow(raw: String): List<String> =
    raw.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

private fun parseFigure(id: String, html: String, line: Int, capturasDir: File): FigureBlock {
    val src = Regex("<img[^>]*\\ssrc=\"([^\"]*)\"").find(html)?.groupValues?.get(1).orEmpty()
    val alt = Regex("<img[^>]*\\salt=\"([^\"]*)\"").find(html)?.groupValues?.get(1).orEmpty()
    val caption = Regex("<figcaption>(.*?)</figcaption>", RegexOption.DOT_MATCHES_ALL)
        .find(html)?.groupValues?.get(1)?.trim().orEmpty()
    val name = File(src).name
    return FigureBlock(
        id = id,
        path = name,
        alt = alt.trim(),
        caption = caption,
        missing = src.isEmpty() || !File(capturasDir, name).isFile,
        line = line,
    )
}

/** Identificador curto de seção usado nos `blockId` do contrato (§2). */
internal fun canonicalSectionId(title: String): String = when (normalizeTerm(title)) {
    "finalidade" -> "finalidade"
    "como acessar" -> "acesso"
    "como utilizar" -> "utilizar"
    "identificacao visual" -> "visual"
    "elementos da tela" -> "elementos"
    "regras e validacoes" -> "regras"
    "mensagens e situacoes especiais" -> "mensagens"
    "problemas comuns" -> "problemas"
    "exemplos" -> "exemplos"
    "dicas" -> "dicas"
    "assuntos relacionados" -> "relacionados"
    else -> slugify(title).ifEmpty { "secao" }
}
