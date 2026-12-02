package br.com.diecastcollector.manualgen

/**
 * Leitura da fonte: capítulos `# N. Título`, bloco `<!-- help … -->` (T1009/T1010).
 *
 * O bloco é documental: não aparece no Markdown renderizado nem no PDF
 * (`contracts/source-markup.md` §1).
 */

private val CHAPTER_TITLE = Regex("^# (\\d+)\\. (.+?)\\s*$")

internal fun parseChapters(lines: List<String>): List<Chapter> {
    val heads = mutableListOf<Pair<Int, MatchResult>>()
    lines.forEachIndexed { index, line ->
        CHAPTER_TITLE.matchEntire(line)?.let { heads += index to it }
    }

    return heads.mapIndexed { position, (start, match) ->
        val next = heads.getOrNull(position + 1)?.first ?: lines.size
        var stop = next
        for (index in start + 1 until next) {
            // Os apêndices usam `##`; não fazem parte do capítulo 35.
            if (lines[index].startsWith("## ")) {
                stop = index
                break
            }
        }
        val body = lines.subList(start + 1, stop)
        val (meta, consumed) = parseHelpBlock(body, start + 2)
        Chapter(
            number = match.groupValues[1].toInt(),
            title = match.groupValues[2].trim(),
            titleLine = start + 1,
            meta = meta,
            body = body.drop(consumed),
            bodyStartLine = start + 2 + consumed,
        )
    }
}

/** Lê o bloco `help` logo após o título e devolve quantas linhas ele ocupa. */
private fun parseHelpBlock(body: List<String>, firstLine: Int): Pair<HelpMeta?, Int> {
    var index = 0
    while (index < body.size && body[index].isBlank()) index++
    if (index >= body.size || body[index].trim() != "<!-- help") {
        return null to 0
    }

    val start = index
    var tela: String? = null
    val cobre = mutableListOf<String>()
    var assunto = false
    var historico = false
    val elementos = LinkedHashMap<String, String>()
    var inElementos = false

    index++
    while (index < body.size && !body[index].trim().startsWith("-->")) {
        val raw = body[index]
        val text = raw.trim()
        when {
            text.isEmpty() -> Unit
            inElementos && raw.startsWith(" ") && text.contains(":") -> {
                val (id, label) = text.split(":", limit = 2)
                elementos[id.trim()] = label.trim()
            }
            text.startsWith("elementos:") -> inElementos = true
            text.startsWith("tela:") -> {
                inElementos = false
                tela = text.removePrefix("tela:").trim().ifEmpty { null }
            }
            text.startsWith("cobre:") -> {
                inElementos = false
                cobre += text.removePrefix("cobre:").trim()
                    .split(",").map { it.trim() }.filter { it.isNotEmpty() }
            }
            text.startsWith("assunto:") -> {
                inElementos = false
                assunto = text.removePrefix("assunto:").trim() == "true"
            }
            text.startsWith("historico:") -> {
                inElementos = false
                historico = text.removePrefix("historico:").trim() == "true"
            }
            else -> throw ManualgenException(
                "linha ${firstLine + index}: campo desconhecido no bloco help: «$text»",
            )
        }
        index++
    }

    if (index >= body.size) {
        throw ManualgenException("bloco help sem o fechamento «-->» a partir da linha $firstLine")
    }

    return HelpMeta(
        tela = tela,
        cobre = cobre,
        assunto = assunto,
        historico = historico,
        elementos = elementos,
        line = firstLine + start,
    ) to (index + 1)
}
