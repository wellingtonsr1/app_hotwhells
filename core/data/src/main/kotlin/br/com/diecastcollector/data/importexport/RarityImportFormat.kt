package br.com.diecastcollector.data.importexport

import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RaritySourceDraft
import br.com.diecastcollector.domain.model.RarityStatus
import java.text.Normalizer

/**
 * Formato das colunas de raridade no CSV (contrato `rarity-import-export.md` §2).
 *
 * Só cuida de texto: a existência e o estado do tipo dependem do banco e são validados em
 * `CsvImportService`. `confirmada` exige fonte de categoria elegível **e** título; sem isso a
 * linha é recusada e nenhuma classificação dela é gravada.
 */
public object RarityImportFormat {

    public const val COLUMN_TYPES: String = "raridades"
    public const val COLUMN_STATUS: String = "raridade_situacao"
    public const val COLUMN_SOURCE: String = "raridade_fonte"
    public const val COLUMN_ERROR_CARS: String = "error_cars"

    /** Colunas reconhecidas pelo importador, inclusive a de exportação sem uso na entrada. */
    public val COLUMNS: Set<String> = setOf(
        COLUMN_TYPES,
        COLUMN_STATUS,
        COLUMN_SOURCE,
        COLUMN_ERROR_CARS,
    )

    private val statuses: Map<String, RarityStatus> = mapOf(
        "confirmada" to RarityStatus.CONFIRMED,
        "informada" to RarityStatus.REPORTED,
        "pendente" to RarityStatus.PENDING,
        "contestada" to RarityStatus.DISPUTED,
    )

    private val categories: Map<String, RaritySourceCategory> = mapOf(
        "oficial" to RaritySourceCategory.MANUFACTURER_OFFICIAL,
        "distribuidor" to RaritySourceCategory.DISTRIBUTOR,
        "publicacao" to RaritySourceCategory.SPECIALIST_PUBLICATION,
        "colecionador" to RaritySourceCategory.COLLECTOR,
        "usuario" to RaritySourceCategory.USER,
        "outra" to RaritySourceCategory.OTHER,
    )

    /** Texto comparável: sem caixa, sem acento e com espaços normalizados. */
    public fun normalize(value: String): String =
        Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()

    /** Tipos da linha, separados por `;`; vazio quando não há classificação. */
    public fun typeTokens(raw: String?): List<String> =
        raw.orEmpty().split(';').map { it.trim() }.filter { it.isNotEmpty() }

    /** Situação pedida; ausente vale «informada». */
    public fun status(raw: String?): RarityStatus =
        statuses[normalize(raw.orEmpty())] ?: RarityStatus.REPORTED

    /** Fonte no formato `título|categoria|referência`. */
    public fun source(raw: String?): RaritySourceDraft? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        val parts = text.split('|').map { it.trim() }
        val title = parts.firstOrNull().orEmpty()
        if (title.isEmpty()) return null
        val category = parts.getOrNull(1)?.let { categories[normalize(it)] }
            ?: RaritySourceCategory.OTHER
        val reference = parts.getOrNull(2)?.takeIf { it.isNotEmpty() }
        return RaritySourceDraft(category = category, title = title, reference = reference)
    }

    /** Erros de formato/situação/fonte que não dependem do catálogo de tipos. */
    public fun problems(line: Int, values: Map<String, String>): List<ImportProblem> {
        val problems = ArrayList<ImportProblem>()
        val tokens = typeTokens(values[COLUMN_TYPES])
        if (tokens.isEmpty()) return problems

        val rawStatus = values[COLUMN_STATUS]?.trim().orEmpty()
        if (rawStatus.isNotEmpty() && normalize(rawStatus) !in statuses) {
            problems += ImportProblem(
                line = line,
                field = COLUMN_STATUS,
                code = ImportErrorCode.RARITY_INVALID_STATUS,
                message = "Situação desconhecida (use confirmada, informada, pendente ou contestada).",
                value = rawStatus,
            )
        }

        val rawSource = values[COLUMN_SOURCE]?.trim().orEmpty()
        val source = source(rawSource)
        if (rawSource.isNotEmpty() && source == null) {
            problems += ImportProblem(
                line = line,
                field = COLUMN_SOURCE,
                code = ImportErrorCode.RARITY_SOURCE_INVALID,
                message = "Fonte sem título (formato: título|categoria|referência).",
                value = rawSource,
            )
        }

        val requested = status(rawStatus)
        if (requested == RarityStatus.CONFIRMED && (source == null || !source.category.isEligible)) {
            problems += ImportProblem(
                line = line,
                field = COLUMN_SOURCE,
                code = ImportErrorCode.RARITY_SOURCE_INELIGIBLE,
                message = "Para confirmar, use fonte oficial, de distribuidor ou especializada.",
                value = rawSource,
            )
        }
        // Sem coluna de observação no CSV, «contestada» sem fonte não tem sustentação e o
        // domínio a rebaixaria para «informada» em silêncio. Recusar é explícito.
        if (requested == RarityStatus.DISPUTED && source == null) {
            problems += ImportProblem(
                line = line,
                field = COLUMN_SOURCE,
                code = ImportErrorCode.RARITY_DISPUTE_WITHOUT_SOURCE,
                message = "Para contestar, informe a fonte da contestação em raridade_fonte.",
                value = rawSource,
            )
        }
        return problems
    }
}
