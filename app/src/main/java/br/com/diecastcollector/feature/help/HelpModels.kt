package br.com.diecastcollector.feature.help

import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/**
 * Modelos do pacote de ajuda (contrato `manual-package.md` §1–§3, T1017).
 *
 * Nenhum texto de manual é escrito aqui: tudo o que estas classes carregam vem do pacote
 * gerado a partir de `docs/manual/MANUAL_USUARIO_COMPLETO.md` (FR-1011).
 */
public data class ManualManifest(
    public val manualVersion: String,
    public val declaredAt: String,
    public val sha256: String,
    public val stampCommit: String,
    public val stampDate: String,
    public val appVersionName: String,
    public val appVersionCode: Int,
    public val excludedHistorical: Int,
    public val groups: List<HelpGroup>,
    public val topics: List<HelpTopicSummary>,
) {

    public fun topic(topicId: String): HelpTopicSummary? = topics.firstOrNull { it.id == topicId }

    public fun group(groupId: String): HelpGroup? = groups.firstOrNull { it.id == groupId }

    /** Tópicos do grupo na ordem declarada pelo manifest; id desconhecido não vira entrada vazia. */
    public fun topicsOf(group: HelpGroup): List<HelpTopicSummary> = group.topicIds.mapNotNull(::topic)
}

public data class HelpGroup(
    public val id: String,
    public val title: String,
    public val order: Int,
    public val topicIds: List<String>,
)

public data class HelpTopicSummary(
    public val id: String,
    public val number: Int,
    public val title: String,
    public val groupId: String,
    public val order: Int,
    public val anchor: String,
    public val relation: String,
    public val screens: List<String>,
    public val covers: List<String>,
    public val subject: Boolean,
    public val blocks: Int,
    public val figures: List<String>,
    public val hasQuickHelp: Boolean,
    public val sections: List<HelpSectionSummary> = emptyList(),
)

/** Resumo de uma seção no manifest, sem os blocos (R-01). */
public data class HelpSectionSummary(
    public val id: String,
    public val title: String,
    public val anchor: String,
)

/** Um tópico completo, com as seções que existem no manual (FR-1014). */
public data class HelpTopic(
    public val id: String,
    public val number: Int,
    public val title: String,
    public val anchor: String,
    public val groupId: String,
    public val intro: List<HelpBlock>,
    public val sections: List<HelpSection>,
    public val figures: List<HelpFigure>,
    public val faq: List<HelpFaqItem>,
    public val elements: List<HelpElement>,
) {

    public val blocks: List<HelpBlock> get() = intro + sections.flatMap { it.blocks }
}

public data class HelpSection(
    public val id: String,
    public val title: String,
    public val anchor: String,
    public val blocks: List<HelpBlock>,
)

public sealed interface HelpBlock {
    public val id: String

    public data class Paragraph(override val id: String, public val text: String) : HelpBlock

    public data class Bullets(
        override val id: String,
        public val items: List<String>,
        public val ordered: Boolean,
    ) : HelpBlock

    public data class Table(
        override val id: String,
        public val header: List<String>,
        public val rows: List<List<String>>,
    ) : HelpBlock

    public data class Figure(
        override val id: String,
        public val path: String,
        public val alt: String,
        public val caption: String,
        public val missing: Boolean,
    ) : HelpBlock

    public data class Callout(
        override val id: String,
        public val text: String,
        public val tone: String,
    ) : HelpBlock
}

public data class HelpFigure(
    public val id: String,
    public val path: String,
    public val alt: String,
    public val caption: String,
    public val missing: Boolean,
)

public data class HelpFaqItem(
    public val id: String,
    public val kind: String,
    public val question: String,
    public val answer: String,
    public val blockId: String,
    public val groupId: String,
    public val topicId: String,
)

public data class HelpElement(
    public val id: String,
    public val label: String,
    public val text: String,
    public val rule: String?,
    public val example: String?,
    public val blockId: String,
)

/**
 * Pacote ausente, ilegível ou de esquema diferente do esperado.
 *
 * O código de correlação vai para o log e pode ser mostrado ao usuário para localizar o
 * problema (V.6): a tela mostra uma mensagem em pt-BR, nunca o stack trace.
 */
public class HelpPackageException(
    public val correlationId: String,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    public companion object {
        public fun of(message: String, cause: Throwable? = null): HelpPackageException =
            HelpPackageException(UUID.randomUUID().toString().take(8), message, cause)
    }
}

/** Decodificação do pacote (T1017). Esquema diferente de 1 é erro, não aviso. */
internal object HelpJson {

    private const val SCHEMA: Int = 1

    fun manifest(json: JSONObject): ManualManifest {
        val schema = json.optInt("schema", -1)
        if (schema != SCHEMA) {
            throw HelpPackageException.of("Pacote de ajuda com esquema $schema; esperado $SCHEMA.")
        }
        val manual = json.getJSONObject("manual")
        val stamp = json.getJSONObject("stamp")
        val app = json.getJSONObject("app")
        val excluded = json.getJSONObject("excluded")
        return ManualManifest(
            manualVersion = manual.getString("version"),
            declaredAt = manual.getString("declaredAt"),
            sha256 = manual.getString("sha256"),
            stampCommit = stamp.getString("commit"),
            stampDate = stamp.getString("date"),
            appVersionName = app.getString("versionName"),
            appVersionCode = app.getInt("versionCode"),
            excludedHistorical = excluded.getInt("historical"),
            groups = json.getJSONArray("groups").map { group ->
                HelpGroup(
                    id = group.getString("id"),
                    title = group.getString("title"),
                    order = group.getInt("order"),
                    topicIds = group.getJSONArray("topics").strings(),
                )
            }.sortedBy { it.order },
            topics = json.getJSONArray("topics").map { topic ->
                HelpTopicSummary(
                    id = topic.getString("id"),
                    number = topic.getInt("number"),
                    title = topic.getString("title"),
                    groupId = topic.getString("group"),
                    order = topic.getInt("order"),
                    anchor = topic.getString("anchor"),
                    relation = topic.getString("relation"),
                    screens = topic.getJSONArray("screens").strings(),
                    covers = topic.getJSONArray("covers").strings(),
                    subject = topic.getBoolean("subject"),
                    blocks = topic.getInt("blocks"),
                    figures = topic.getJSONArray("figures").strings(),
                    hasQuickHelp = topic.getBoolean("hasQuickHelp"),
                    sections = topic.optJSONArray("sections")?.let { array ->
                        (0 until array.length()).map { index ->
                            val section = array.getJSONObject(index)
                            val id = section.getString("id")
                            HelpSectionSummary(
                                id = id,
                                title = section.optString("title"),
                                anchor = section.optString("anchor", id),
                            )
                        }
                    }.orEmpty(),
                )
            },
        )
    }

    fun topic(json: JSONObject): HelpTopic = HelpTopic(
        id = json.getString("id"),
        number = json.getInt("number"),
        title = json.getString("title"),
        anchor = json.getString("anchor"),
        groupId = json.optString("group"),
        intro = json.getJSONArray("intro").map(::block),
        sections = json.getJSONArray("sections").map { section ->
            HelpSection(
                id = section.getString("id"),
                title = section.getString("title"),
                anchor = section.getString("anchor"),
                blocks = section.getJSONArray("blocks").map(::block),
            )
        },
        figures = json.array("figures") { figure ->
            HelpFigure(
                id = figure.getString("id"),
                path = figure.getString("path"),
                alt = figure.getString("alt"),
                caption = figure.getString("caption"),
                missing = figure.optBoolean("missing"),
            )
        },
        faq = json.array("faq") { item ->
            HelpFaqItem(
                id = item.getString("id"),
                kind = item.getString("kind"),
                question = item.getString("question"),
                answer = item.getString("answer"),
                blockId = item.getString("blockId"),
                groupId = item.getString("group"),
                topicId = item.getString("topicId"),
            )
        },
        elements = json.array("elements") { element ->
            HelpElement(
                id = element.getString("id"),
                label = element.getString("label"),
                text = element.getString("text"),
                rule = element.stringOrNull("rule"),
                example = element.stringOrNull("example"),
                blockId = element.getString("blockId"),
            )
        },
    )

    private fun block(json: JSONObject): HelpBlock {
        val id = json.getString("id")
        return when (val kind = json.getString("kind")) {
            "paragraph" -> HelpBlock.Paragraph(id, json.getString("text"))
            "list" -> HelpBlock.Bullets(id, json.getJSONArray("items").strings(), ordered = false)
            "steps" -> HelpBlock.Bullets(id, json.getJSONArray("items").strings(), ordered = true)
            "table" -> HelpBlock.Table(
                id = id,
                header = json.getJSONArray("header").strings(),
                rows = json.getJSONArray("rows").mapArray { row -> row.strings() },
            )
            "figure" -> HelpBlock.Figure(
                id = id,
                path = json.getString("path"),
                alt = json.getString("alt"),
                caption = json.getString("caption"),
                missing = json.optBoolean("missing"),
            )
            "callout" -> HelpBlock.Callout(id, json.getString("text"), json.optString("tone", "info"))
            else -> throw HelpPackageException.of("Bloco de tipo desconhecido no pacote: «$kind».")
        }
    }
}

private fun JSONObject.stringOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

private fun <T> JSONArray.map(transform: (JSONObject) -> T): List<T> =
    (0 until length()).map { index -> transform(getJSONObject(index)) }

private fun <T> JSONArray.mapArray(transform: (JSONArray) -> T): List<T> =
    (0 until length()).map { index -> transform(getJSONArray(index)) }

private fun <T> JSONObject.array(key: String, transform: (JSONObject) -> T): List<T> {
    val array = optJSONArray(key) ?: return emptyList()
    return (0 until array.length()).map { index -> transform(array.getJSONObject(index)) }
}

private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
