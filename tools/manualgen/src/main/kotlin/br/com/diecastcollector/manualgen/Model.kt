package br.com.diecastcollector.manualgen

import java.text.Normalizer

/** Modelo do pacote (contrato `manual-package.md` §1–§3). */

internal data class HelpMeta(
    val tela: String?,
    val cobre: List<String>,
    val assunto: Boolean,
    val historico: Boolean,
    val elementos: Map<String, String>,
    val line: Int,
) {
    val relation: String
        get() = when {
            historico -> "assunto"
            tela != null -> "tela"
            cobre.isNotEmpty() -> "mãe"
            else -> "assunto"
        }
}

internal data class Chapter(
    val number: Int,
    val title: String,
    val titleLine: Int,
    val meta: HelpMeta?,
    val body: List<String>,
    val bodyStartLine: Int,
) {
    val anchor: String get() = slugify("$number. $title")
    val id: String get() = "%02d-%s".format(number, slugify(title))
}

internal sealed interface Block {
    val id: String
}

internal data class TextBlock(override val id: String, val text: String) : Block
internal data class ListBlock(override val id: String, val items: List<String>, val ordered: Boolean) : Block
internal data class TableBlock(
    override val id: String,
    val header: List<String>,
    val rows: List<List<String>>,
) : Block

internal data class FigureBlock(
    override val id: String,
    val path: String,
    val alt: String,
    val caption: String,
    val missing: Boolean,
    val line: Int,
) : Block

internal data class CalloutBlock(override val id: String, val text: String, val tone: String) : Block

internal data class Section(val id: String, val title: String, val anchor: String, val blocks: List<Block>)

internal data class ElementHelp(
    val id: String,
    val label: String,
    val text: String,
    val rule: String?,
    val example: String?,
    val blockId: String,
    val line: Int,
)

internal data class FaqItem(
    val id: String,
    val kind: String,
    val question: String,
    val answer: String,
    val blockId: String,
    val topicId: String,
    val groupId: String,
)

internal data class FigureEntry(
    val path: String,
    val sha256: String,
    val bytes: Long,
    val width: Int?,
    val height: Int?,
    val usedBy: List<String>,
)

internal data class Topic(
    val id: String,
    val number: Int,
    val title: String,
    val anchor: String,
    val groupId: String,
    val relation: String,
    val screens: List<String>,
    val covers: List<String>,
    val subject: Boolean,
    val intro: List<Block>,
    val sections: List<Section>,
    val elements: List<ElementHelp>,
    val faq: List<FaqItem>,
) {
    val blocks: List<Block> get() = intro + sections.flatMap { it.blocks }
    val figureBlocks: List<FigureBlock> get() = blocks.filterIsInstance<FigureBlock>()
}

internal data class Group(val id: String, val title: String, val order: Int, val topics: List<String>)

/** Erro de uso/entrada do gerador: mensagem já em pt-BR, sem stack trace na saída. */
internal class ManualgenException(message: String) : RuntimeException(message)

/** Slug no padrão de âncora do GitHub, igual ao usado no sumário do manual. */
internal fun slugify(text: String): String =
    stripDiacritics(text)
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')

/** Texto sem marcação inline, para comparação de rótulos e busca. */
internal fun plainText(text: String): String =
    text.replace(Regex("\\[([^]]*)]\\([^)]*\\)"), "$1")
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .replace(Regex("(?<!\\w)[*_](\\S[^*_]*)[*_](?!\\w)"), "$1")
        .trim()

internal fun stripDiacritics(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

/** Termo normalizado da busca: minúsculo, sem diacríticos, sem pontuação. */
internal fun normalizeTerm(text: String): String =
    stripDiacritics(text).lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

/** Tokens de 2 a 40 caracteres, como o índice espera. */
internal fun tokens(text: String): List<String> =
    normalizeTerm(text).split(' ').filter { it.length in 2..40 }
