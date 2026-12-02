package br.com.diecastcollector.manualgen

/**
 * Invariantes de `contracts/manual-package.md` §1 e `source-markup.md` §1 (T1010).
 *
 * A lista de rotas do host só existe quando `--routes` é passado (T1016 gera essa lista
 * do código); sem ela, as regras que dependem do host não são avaliadas — nunca
 * "aprovadas por omissão".
 */
internal class Validator(private val routes: List<String>?) {

    fun validate(chapters: List<Chapter>, contents: Map<Int, ParsedContent>) {
        val errors = mutableListOf<String>()

        fun error(chapter: Chapter, line: Int, message: String) {
            errors += "capítulo ${chapter.number} (linha $line): $message"
        }

        val screens = mutableMapOf<String, Int>()
        val covers = mutableMapOf<String, Int>()
        val elementIds = mutableMapOf<String, Int>()

        chapters.forEach { chapter ->
            val meta = chapter.meta
            if (meta == null) {
                error(chapter, chapter.titleLine, "falta o bloco <!-- help --> com tela, cobre ou assunto")
                return@forEach
            }
            val content = contents[chapter.number]
                ?: throw ManualgenException("capítulo ${chapter.number}: conteúdo não analisado")

            val hasRelation = meta.tela != null || meta.cobre.isNotEmpty() || meta.assunto
            if (!hasRelation) {
                error(chapter, meta.line, "o bloco help não declara tela, cobre nem assunto: true")
            }
            if (meta.assunto && (meta.tela != null || meta.cobre.isNotEmpty())) {
                error(chapter, meta.line, "assunto: true não convive com tela/cobre")
            }

            meta.tela?.let { route ->
                val previous = screens.put(route, chapter.number)
                if (previous != null) error(chapter, meta.line, "a rota «$route» já é tela do capítulo $previous")
                if (covers.containsKey(route)) {
                    error(chapter, meta.line, "a rota «$route» já é cobre do capítulo ${covers[route]}")
                }
            }
            meta.cobre.forEach { route ->
                val previous = covers.put(route, chapter.number)
                if (previous != null) error(chapter, meta.line, "a rota «$route» já é cobre do capítulo $previous")
                if (screens.containsKey(route)) {
                    error(chapter, meta.line, "a rota «$route» já é tela do capítulo ${screens[route]}")
                }
            }

            if (routes != null) {
                meta.tela?.let { route ->
                    if (route !in routes) error(chapter, meta.line, "tela «$route» não existe no host de navegação")
                }
                meta.cobre.filterNot { it in routes }.forEach { route ->
                    error(chapter, meta.line, "cobre «$route» não existe no host de navegação")
                }
            }

            val elementTable = content.sections
                .firstOrNull { it.id == "elementos" }
                ?.blocks?.filterIsInstance<TableBlock>()?.firstOrNull()
            val labels = elementTable?.rows.orEmpty()
                .map { plainText(it.firstOrNull().orEmpty()).lowercase() }
                .toSet()

            if (meta.elementos.isNotEmpty()) {
                if (meta.tela == null) {
                    error(chapter, meta.line, "elementos: exige um capítulo com tela")
                }
                if (elementTable == null) {
                    error(chapter, meta.line, "elementos: exige a seção «Elementos da tela» com tabela")
                }
                meta.elementos.forEach { (id, label) ->
                    if (!Regex("^[a-z0-9]+(-[a-z0-9]+)*$").matches(id)) {
                        error(chapter, meta.line, "identificador de elemento «$id» não está em kebab-case")
                    }
                    val previous = elementIds.put(id, chapter.number)
                    if (previous != null) {
                        error(chapter, meta.line, "identificador de elemento «$id» repetido (capítulo $previous)")
                    }
                    if (label.lowercase() !in labels) {
                        error(
                            chapter,
                            meta.line,
                            "elemento «$id» aponta para o rótulo «$label», que não existe na tabela «Elementos da tela»",
                        )
                    }
                }
            }

            content.sections.filter { it.blocks.isEmpty() }.forEach {
                error(chapter, chapter.titleLine, "seção «${it.title}» está vazia")
            }
            (content.intro + content.sections.flatMap { it.blocks }).filterIsInstance<FigureBlock>().forEach { figure ->
                if (figure.alt.isBlank()) {
                    error(chapter, figure.line, "figura «${figure.path}» sem texto alternativo (alt vazio ou ausente)")
                }
            }
        }

        if (routes != null) {
            val declared = screens.keys + covers.keys
            val missing = routes.filterNot { it in declared }
            if (missing.isNotEmpty()) {
                errors += "rotas do host sem capítulo: ${missing.joinToString(", ")}"
            }
        }

        validateAnchors(chapters, contents, errors)

        if (errors.isNotEmpty()) {
            throw ManualgenException(
                "a fonte não passou na validação (${errors.size} problema(s)):\n" +
                    errors.take(40).joinToString("\n") { "  - $it" } +
                    if (errors.size > 40) "\n  - …" else "",
            )
        }
    }

    private fun validateAnchors(
        chapters: List<Chapter>,
        contents: Map<Int, ParsedContent>,
        errors: MutableList<String>,
    ) {
        val anchors = mutableSetOf<String>()
        chapters.forEach { chapter ->
            anchors += chapter.anchor
            contents[chapter.number]?.sections?.forEach { anchors += it.anchor }
        }
        val link = Regex("]\\(#([^)]+)\\)")
        chapters.forEach { chapter ->
            chapter.body.forEachIndexed { index, raw ->
                link.findAll(raw).forEach { match ->
                    val target = match.groupValues[1]
                    if (target !in anchors) {
                        errors += "capítulo ${chapter.number} (linha ${chapter.bodyStartLine + index}): " +
                            "link interno «#$target» não resolve para capítulo ou seção"
                    }
                }
            }
        }
    }
}
