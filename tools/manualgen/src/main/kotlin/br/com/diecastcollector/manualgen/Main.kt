package br.com.diecastcollector.manualgen

import java.io.File

/**
 * CLI do gerador do pacote de ajuda (spec 012, T1002/T1014).
 *
 * Uso:
 * ```
 * manualgen --source <MANUAL_USUARIO_COMPLETO.md> --output <dir> --app-version "<nome (versionCode N)>"
 *           [--routes <arquivo com um padrão de rota por linha>]
 * ```
 *
 * O manual é a fonte; o pacote é saída de build — nada de conteúdo no código (FR-1011).
 */
fun main(args: Array<String>) {
    try {
        generate(parseArgs(args.toList()))
    } catch (error: ManualgenException) {
        System.err.println("manualgen: ${error.message}")
        kotlin.system.exitProcess(1)
    }
}

internal data class Options(
    val source: String,
    val output: String,
    val appVersion: String,
    val routes: String?,
)

private fun generate(options: Options) {
    val source = File(options.source)
    if (!source.isFile) fail("fonte não encontrada: ${source.path}")
    if (options.appVersion.isBlank()) fail("--app-version não pode ser vazio")

    val capturasDir = File(source.parentFile, "capturas")
    if (!capturasDir.isDirectory) fail("pasta de capturas não encontrada em ${capturasDir.path}")

    val text = source.readText(Charsets.UTF_8).replace("\r\n", "\n")
    val chapters = parseChapters(text.lines())
    if (chapters.isEmpty()) fail("nenhum capítulo «# N. Título» encontrado em ${source.path}")

    val contents = chapters.associate { it.number to parseContent(it, capturasDir) }
    val routes = readRoutes(options.routes)
    Validator(routes).validate(chapters, contents)

    val topics = chapters.filter { it.meta?.historico != true }.map { chapter ->
        val content = contents.getValue(chapter.number)
        val group = GROUP_RANGES.firstOrNull { chapter.number in it.numbers }?.id
            ?: fail("capítulo ${chapter.number} («${chapter.title}») não está em nenhum grupo editorial")
        Topic(
            id = chapter.id,
            number = chapter.number,
            title = chapter.title,
            anchor = chapter.anchor,
            groupId = group,
            relation = chapter.meta?.relation ?: "assunto",
            screens = listOfNotNull(chapter.meta?.tela),
            covers = chapter.meta?.cobre.orEmpty(),
            subject = chapter.meta?.assunto == true,
            intro = content.intro,
            sections = content.sections,
            elements = ElementExtractor.extract(chapter, content, chapter.id, group),
            faq = FaqExtractor.extract(chapter, content, chapter.id, group),
        )
    }

    val groups = GROUP_RANGES.mapNotNull { range ->
        val ids = topics.filter { it.number in range.numbers }.map { it.id }
        if (ids.isEmpty()) null else Group(range.id, range.title, range.order, ids)
    }

    val repository = repositoryRoot(source)
    val stamp = Stamp(
        commit = git(repository, "rev-parse", "--short", "HEAD") ?: "desconhecido",
        date = git(repository, "log", "-1", "--format=%cI") ?: "desconhecida",
        dirty = git(repository, "status", "--porcelain")?.isNotEmpty() ?: true,
    )

    val manualVersion = Regex("\\*\\*Versão documentada\\*\\*: (.+)")
        .find(text)?.groupValues?.get(1)?.trim()
        ?: fail("cabeçalho sem «**Versão documentada**: …»")
    val declaredAt = Regex("árvore de trabalho em (\\d{4}-\\d{2}-\\d{2})")
        .find(text)?.groupValues?.get(1)
        ?: "desconhecida"
    val version = Regex("^(.+?)\\s*\\(versionCode (\\d+)\\)$").matchEntire(options.appVersion.trim())
    val appVersionName = version?.groupValues?.get(1)?.trim() ?: options.appVersion.trim()
    val appVersionCode = version?.groupValues?.get(2)?.toInt() ?: 0

    val input = PackageInput(
        sourceSha256 = sha256(source.readBytes()),
        manualVersion = manualVersion,
        declaredAt = declaredAt,
        stamp = stamp,
        appVersionName = appVersionName,
        appVersionCode = appVersionCode,
        topics = topics,
        groups = groups,
        excludedHistorical = chapters.filter { it.meta?.historico == true }.map { it.id },
        chaptersWithElements = chapters.filter { !it.meta?.elementos.isNullOrEmpty() }.map { it.number }.toSet(),
    )

    val search = SearchIndexer.build(topics)
    val summary = HelpPackageWriter(File(options.output), capturasDir).write(input, search)

    println(
        "manualgen: ${summary.topics} tópicos, ${summary.figures} figuras " +
            "(${summary.missingFigures} ausentes), ${summary.terms} termos, " +
            "${summary.bytes / 1024} KB em ${options.output}",
    )
}

private fun readRoutes(path: String?): List<String>? {
    if (path == null) return null
    val file = File(path)
    if (!file.isFile) fail("lista de rotas não encontrada: $path")
    return file.readLines().map { it.trim() }.filter { it.isNotEmpty() }
}

/** Lê os argumentos e falha em pt-BR quando faltar algum obrigatório (T1002). */
internal fun parseArgs(args: List<String>): Options {
    val values = mutableMapOf<String, String>()
    var index = 0
    while (index < args.size) {
        val name = args[index]
        if (!name.startsWith("--")) {
            fail("argumento inesperado: «$name» (use --source, --output, --app-version e --routes)")
        }
        val value = args.getOrNull(index + 1)
        if (value == null || value.startsWith("--")) {
            fail("falta o valor de $name")
        }
        values[name] = value
        index += 2
    }

    val known = setOf("--source", "--output", "--app-version", "--routes")
    val unknown = values.keys - known
    if (unknown.isNotEmpty()) {
        fail("argumento desconhecido: ${unknown.joinToString(", ")} (use ${known.joinToString(", ")})")
    }

    return Options(
        source = values["--source"] ?: fail("falta --source (caminho do manual em Markdown)"),
        output = values["--output"] ?: fail("falta --output (diretório do pacote gerado)"),
        appVersion = values["--app-version"] ?: fail("falta --app-version (versão do app na geração)"),
        routes = values["--routes"],
    )
}

/** Grupo editorial do índice (D-07); não há agrupamento no Markdown, então vive aqui. */
private data class GroupRange(val id: String, val title: String, val order: Int, val numbers: Set<Int>)

private val GROUP_RANGES = listOf(
    GroupRange("introducao", "Introdução e primeiros passos", 1, (1..4).toSet()),
    // O capítulo 36 (tela do modelo) pertence a «Cadastro e edição» (D-07), não ao exemplo
    // ponta a ponta do 35: por isso entra no grupo do acervo mesmo com número maior.
    GroupRange("acervo", "Acervo", 2, (5..15).toSet() + 36),
    GroupRange("colecoes", "Coleções e séries", 3, (16..19).toSet()),
    // O capítulo 41 (anúncios visuais) nasce dos duplicados e do detalhe do exemplar.
    // O capítulo 42 (comprovantes particulares) nasce das negociações concluídas (spec 040).
    GroupRange("consulta", "Código de barras, duplicados e anúncios", 4, (20..22).toSet() + 41 + 42),
    GroupRange("desejos", "Lista de desejos", 5, (23..24).toSet()),
    GroupRange("financeiro", "Financeiro", 6, setOf(25)),
    // O capítulo 37 (etiquetas e identificação física) acompanha as localizações: a
    // etiqueta identifica onde o exemplar está e também o próprio exemplar (spec 023).
    GroupRange("localizacoes", "Localizações", 7, (26..27).toSet() + 37),
    // O capítulo 38 (relatórios analíticos) fica no grupo de Ajustes: o módulo abre em
    // Ajustes → Relatórios e mantém a exportação do inventário (spec 025).
    GroupRange("ajustes", "Ajustes, dados e privacidade", 8, (28..34).toSet() + 38 + 39 + 40),
    GroupRange("exemplos", "Exemplo completo", 9, setOf(35)),
)

private fun repositoryRoot(source: File): File? {
    var directory: File? = source.absoluteFile.parentFile
    while (directory != null && !File(directory, ".git").exists()) {
        directory = directory.parentFile
    }
    return directory
}

private fun git(repository: File?, vararg args: String): String? {
    if (repository == null) return null
    return try {
        val process = ProcessBuilder(listOf("git") + args)
            .directory(repository)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText().trim()
        if (process.waitFor() == 0) output else null
    } catch (error: Exception) {
        null
    }
}

private fun fail(message: String): Nothing = throw ManualgenException(message)
