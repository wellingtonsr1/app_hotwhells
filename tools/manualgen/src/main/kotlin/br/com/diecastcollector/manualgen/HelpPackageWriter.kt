package br.com.diecastcollector.manualgen

import java.io.File
import java.security.MessageDigest

internal data class Stamp(val commit: String, val date: String, val dirty: Boolean)

internal data class PackageInput(
    val sourceSha256: String,
    val manualVersion: String,
    val declaredAt: String,
    val stamp: Stamp,
    val appVersionName: String,
    val appVersionCode: Int,
    val topics: List<Topic>,
    val groups: List<Group>,
    val excludedHistorical: List<String>,
    val chaptersWithElements: Set<Int>,
)

/**
 * Escreve `manifest.json`, `topics/<id>.json`, `figures/<nome original>` e `search.json`
 * (T1013). Chaves em ordem fixa e nenhum horário de relógio: mesma fonte + mesmo commit
 * produzem os mesmos bytes (contrato §4).
 */
internal class HelpPackageWriter(
    private val outputDir: File,
    private val capturasDir: File,
) {

    fun write(input: PackageInput, search: Map<String, List<Posting>>): PackageSummary {
        resetDirectory(outputDir)
        val topicsDir = File(outputDir, "topics").apply { mkdirs() }
        val figuresDir = File(outputDir, "figures").apply { mkdirs() }

        val figureEntries = copyFigures(input.topics, figuresDir)
        input.topics.forEach { topic ->
            val json = topicJson(topic).render()
            checkSize("tópico ${topic.id}", json, 120 * 1024)
            File(topicsDir, "${topic.id}.json").writeText(json, Charsets.UTF_8)
        }

        val searchJson = obj(
            "schema" to num(1),
            "normalization" to str("lower+strip-diacritics+hyphen-split"),
            "terms" to J.Obj(
                search.entries.map { (term, postings) ->
                    term to arr(
                        postings.map { posting ->
                            arr(
                                str(posting.topicId),
                                str(posting.blockId),
                                num(if (posting.inTitle) 1 else 0),
                            )
                        },
                    )
                },
            ),
        ).compact()
        checkSize("search.json", searchJson, 800 * 1024)
        File(outputDir, "search.json").writeText(searchJson, Charsets.UTF_8)

        val manifest = manifestJson(input, figureEntries, search.size).render()
        checkSize("manifest.json", manifest, 400 * 1024)
        File(outputDir, "manifest.json").writeText(manifest, Charsets.UTF_8)

        val total = outputDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        if (total > 12L * 1024 * 1024) {
            throw ManualgenException(
                "pacote com ${total / 1024} KB passa do limite de 12 MB (NFR-1002, SC-1013): reveja as figuras",
            )
        }

        return PackageSummary(
            topics = input.topics.size,
            figures = figureEntries.size,
            missingFigures = input.topics.sumOf { topic -> topic.figureBlocks.count { it.missing } },
            terms = search.size,
            bytes = total,
        )
    }

    internal fun manifestJson(input: PackageInput, figures: List<FigureEntry>, termCount: Int): J {
        return obj(
            "schema" to num(1),
            "manual" to obj(
                "version" to str(input.manualVersion),
                "declaredAt" to str(input.declaredAt),
                "sha256" to str(input.sourceSha256),
            ),
            "stamp" to obj(
                "commit" to str(input.stamp.commit),
                "date" to str(input.stamp.date),
                "dirty" to bool(input.stamp.dirty),
            ),
            "app" to obj(
                "versionName" to str(input.appVersionName),
                "versionCode" to num(input.appVersionCode),
            ),
            "excluded" to obj(
                "historical" to num(input.excludedHistorical.size),
                "historicalChapters" to arr(input.excludedHistorical.map { str(it) }),
            ),
            "groups" to arr(
                input.groups.map { group ->
                    obj(
                        "id" to str(group.id),
                        "title" to str(group.title),
                        "order" to num(group.order),
                        "topics" to arr(group.topics.map { str(it) }),
                    )
                },
            ),
            "topics" to arr(
                input.topics.map { topic ->
                    obj(
                        "id" to str(topic.id),
                        "number" to num(topic.number),
                        "title" to str(topic.title),
                        "group" to str(topic.groupId),
                        "order" to num(topic.number),
                        "anchor" to str(topic.anchor),
                        "relation" to str(topic.relation),
                        "screens" to arr(topic.screens.map { str(it) }),
                        "covers" to arr(topic.covers.map { str(it) }),
                        "subject" to bool(topic.subject),
                        "blocks" to num(topic.blocks.size),
                        "sections" to arr(
                            topic.sections.map { section ->
                                obj(
                                    "id" to str(section.id),
                                    "title" to str(section.title),
                                    "anchor" to str(section.anchor),
                                )
                            },
                        ),
                        "figures" to arr(topic.figureBlocks.filterNot { it.missing }.map { str(it.path) }),
                        "hasQuickHelp" to bool(topic.elements.isNotEmpty()),
                    )
                },
            ),
            "figures" to arr(
                figures.map { figure ->
                    obj(
                        "path" to str(figure.path),
                        "sha256" to str(figure.sha256),
                        "bytes" to num(figure.bytes),
                        "width" to (figure.width?.let { num(it) } ?: J.Null),
                        "height" to (figure.height?.let { num(it) } ?: J.Null),
                        "usedBy" to arr(figure.usedBy.map { str(it) }),
                    )
                },
            ),
            "search" to obj("terms" to num(termCount)),
        )
    }

    private fun topicJson(topic: Topic): J = obj(
        "id" to str(topic.id),
        "number" to num(topic.number),
        "title" to str(topic.title),
        "anchor" to str(topic.anchor),
        "group" to str(topic.groupId),
        "relation" to str(topic.relation),
        "screens" to arr(topic.screens.map { str(it) }),
        "covers" to arr(topic.covers.map { str(it) }),
        "subject" to bool(topic.subject),
        "intro" to arr(topic.intro.map { blockJson(it) }),
        "sections" to arr(
            topic.sections.map { section ->
                obj(
                    "id" to str(section.id),
                    "title" to str(section.title),
                    "anchor" to str(section.anchor),
                    "blocks" to arr(section.blocks.map { blockJson(it) }),
                )
            },
        ),
        "figures" to arr(
            topic.figureBlocks.map { figure ->
                obj(
                    "id" to str(figure.id),
                    "path" to str(figure.path),
                    "alt" to str(figure.alt),
                    "caption" to str(figure.caption),
                    "missing" to bool(figure.missing),
                )
            },
        ),
        "faq" to arr(
            topic.faq.map { item ->
                obj(
                    "id" to str(item.id),
                    "kind" to str(item.kind),
                    "question" to str(item.question),
                    "answer" to str(item.answer),
                    "blockId" to str(item.blockId),
                    "group" to str(item.groupId),
                    "topicId" to str(item.topicId),
                )
            },
        ),
        "elements" to arr(
            topic.elements.map { element ->
                obj(
                    "id" to str(element.id),
                    "label" to str(element.label),
                    "text" to str(element.text),
                    "rule" to strOrNull(element.rule),
                    "example" to strOrNull(element.example),
                    "blockId" to str(element.blockId),
                )
            },
        ),
    )

    private fun blockJson(block: Block): J = when (block) {
        is TextBlock -> obj("id" to str(block.id), "kind" to str("paragraph"), "text" to str(block.text))
        is ListBlock -> obj(
            "id" to str(block.id),
            "kind" to str(if (block.ordered) "steps" else "list"),
            "items" to arr(block.items.map { str(it) }),
            "ordered" to bool(block.ordered),
        )
        is TableBlock -> obj(
            "id" to str(block.id),
            "kind" to str("table"),
            "header" to arr(block.header.map { str(it) }),
            "rows" to arr(block.rows.map { row -> arr(row.map { str(it) }) }),
        )
        is FigureBlock -> obj(
            "id" to str(block.id),
            "kind" to str("figure"),
            "figureId" to str(block.id),
            "path" to str(block.path),
            "alt" to str(block.alt),
            "caption" to str(block.caption),
            "missing" to bool(block.missing),
        )
        is CalloutBlock -> obj(
            "id" to str(block.id),
            "kind" to str("callout"),
            "text" to str(block.text),
            "tone" to str(block.tone),
        )
    }

    private fun copyFigures(topics: List<Topic>, figuresDir: File): List<FigureEntry> {
        val usedBy = sortedMapOf<String, MutableList<String>>()
        topics.forEach { topic ->
            topic.figureBlocks.filterNot { it.missing }.forEach { figure ->
                usedBy.getOrPut(figure.path) { mutableListOf() }.add(topic.id)
            }
        }

        return usedBy.map { (path, topicIds) ->
            val source = File(capturasDir, path)
            if (!source.isFile) {
                throw ManualgenException("figura «$path» referenciada mas ausente em ${capturasDir.path}")
            }
            val bytes = source.readBytes()
            val target = File(figuresDir, path)
            if (!target.isFile || !target.readBytes().contentEquals(bytes)) {
                target.writeBytes(bytes)
            }
            val dimensions = imageSize(bytes)
            FigureEntry(
                path = path,
                sha256 = sha256(bytes),
                bytes = bytes.size.toLong(),
                width = dimensions?.first,
                height = dimensions?.second,
                usedBy = topicIds,
            )
        }
    }

    private fun resetDirectory(dir: File) {
        if (dir.exists()) {
            dir.walkBottomUp().forEach { file -> if (file != dir) file.delete() }
        } else {
            dir.mkdirs()
        }
    }

    private fun checkSize(name: String, content: String, limit: Int) {
        val size = content.toByteArray(Charsets.UTF_8).size
        if (size > limit) {
            throw ManualgenException("$name com $size bytes passa do limite de $limit bytes (contrato §4)")
        }
    }
}

internal data class PackageSummary(
    val topics: Int,
    val figures: Int,
    val missingFigures: Int,
    val terms: Int,
    val bytes: Long,
)

internal fun sha256(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

/** Dimensões de PNG ou JPEG sem biblioteca de imagem (só metadados). */
internal fun imageSize(bytes: ByteArray): Pair<Int, Int>? {
    fun byte(at: Int) = bytes[at].toInt() and 0xFF
    fun be(at: Int) = (byte(at) shl 24) or (byte(at + 1) shl 16) or (byte(at + 2) shl 8) or byte(at + 3)

    if (bytes.size > 24 && byte(0) == 0x89 && byte(1) == 'P'.code) {
        return be(16) to be(20)
    }
    if (bytes.size > 4 && byte(0) == 0xFF && byte(1) == 0xD8) {
        var index = 2
        while (index + 9 < bytes.size) {
            if (byte(index) != 0xFF) {
                index++
                continue
            }
            val marker = byte(index + 1)
            val length = (byte(index + 2) shl 8) or byte(index + 3)
            if (marker in 0xC0..0xCF && marker != 0xC4 && marker != 0xC8 && marker != 0xCC) {
                val height = (byte(index + 5) shl 8) or byte(index + 6)
                val width = (byte(index + 7) shl 8) or byte(index + 8)
                return width to height
            }
            index += 2 + length
        }
    }
    return null
}
