package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptBlockReason
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptLogo
import br.com.diecastcollector.domain.model.ReceiptOptions
import java.security.MessageDigest

/**
 * Regras puras de comprovante: elegibilidade, dados mínimos, código de exibição,
 * defaults, validação de identidade/logotipo, participantes, formatação BRL e hash.
 */
public object ReceiptRules {

    public const val MAX_LOGO_BYTES: Int = 256 * 1024
    public const val MAX_LOGO_DIMENSION: Int = 512
    public const val MAX_DISPLAY_NAME: Int = 120
    public const val MAX_COLLECTION_NAME: Int = 120
    public const val MAX_ALIAS: Int = 80
    public const val MAX_SNAPSHOT_ITEMS: Int = 500
    public val ALLOWED_LOGO_MIME: Set<String> = setOf("image/png", "image/jpeg", "image/webp")

    private val DISPLAY_CODE_REGEX: Regex = Regex("^CP-[0-9A-F]{12}$")

    /** Formatos aceitos em preferências: `PRINT` é só formato de revisão de impressão. */
    public fun isPreferenceFormat(format: ReceiptFormat): Boolean =
        format == ReceiptFormat.PDF || format == ReceiptFormat.PNG

    /** Defaults das opções: participantes desligados; demais ligados. */
    public fun defaultOptions(): ReceiptOptions = ReceiptOptions()

    /** Elegibilidade: apenas negociação concluída de venda ou troca. */
    public fun eligibility(
        negotiationExists: Boolean,
        type: NegotiationType?,
        status: NegotiationStatus?,
    ): ReceiptBlockReason? = when {
        !negotiationExists -> ReceiptBlockReason.NotFound
        type != NegotiationType.SALE && type != NegotiationType.TRADE ->
            ReceiptBlockReason.InvalidType
        status == NegotiationStatus.OPEN || status == NegotiationStatus.RESERVED ->
            ReceiptBlockReason.NotClosed
        status == NegotiationStatus.CANCELLED -> ReceiptBlockReason.Cancelled
        status != NegotiationStatus.CLOSED -> ReceiptBlockReason.NotClosed
        else -> null
    }

    /** Dados mínimos: negociação concluída, tipo, data e ao menos um item identificável. */
    public fun minimumDataBlock(snapshot: NegotiationSnapshot?): ReceiptBlockReason? {
        if (snapshot == null) return ReceiptBlockReason.MissingData
        if (snapshot.negotiationType != NegotiationType.SALE &&
            snapshot.negotiationType != NegotiationType.TRADE
        ) {
            return ReceiptBlockReason.InvalidType
        }
        if (snapshot.negotiationStatus != NegotiationStatus.CLOSED) {
            return ReceiptBlockReason.MissingData
        }
        if (snapshot.items.isEmpty() || snapshot.items.none { it.isIdentifiable }) {
            return ReceiptBlockReason.MissingData
        }
        return null
    }

    /**
     * Código de exibição a partir de um UUID: `CP-` + 12 hex maiúsculos.
     * Normaliza hífens/espaços e verifica o resultado; devolve `null` se inválido.
     */
    public fun displayCodeFor(id: String): String? {
        val hex = id.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
        if (hex.length < 12) return null
        val code = "CP-" + hex.take(12)
        return code.takeIf(::isValidDisplayCode)
    }

    public fun isValidDisplayCode(code: String): Boolean = DISPLAY_CODE_REGEX.matches(code)

    /** Valida e normaliza a identidade (campos opcionais; vazios viram nulo). */
    public fun normalizeIdentity(identity: ReceiptIdentity): Result<ReceiptIdentity> {
        val displayName = identity.displayName?.trim()?.takeIf { it.isNotEmpty() }
        val collectionName = identity.collectionName?.trim()?.takeIf { it.isNotEmpty() }
        val alias = identity.alias?.trim()?.takeIf { it.isNotEmpty() }
        if (displayName != null && displayName.length > MAX_DISPLAY_NAME) {
            return Result.failure(DomainError.Validation("Nome de exibição deve ter até $MAX_DISPLAY_NAME caracteres."))
        }
        if (collectionName != null && collectionName.length > MAX_COLLECTION_NAME) {
            return Result.failure(DomainError.Validation("Nome da coleção deve ter até $MAX_COLLECTION_NAME caracteres."))
        }
        if (alias != null && alias.length > MAX_ALIAS) {
            return Result.failure(DomainError.Validation("Nome comercial/apelido deve ter até $MAX_ALIAS caracteres."))
        }
        return Result.success(ReceiptIdentity(displayName, collectionName, alias))
    }

    /** Valida o logotipo: tipo, tamanho e dimensões. Logotipo inválido nunca bloqueia a emissão. */
    public fun validateLogo(logo: ReceiptLogo): Result<ReceiptLogo> {
        val failure = when {
            logo.mimeType.lowercase() !in ALLOWED_LOGO_MIME ->
                "O logotipo precisa ser PNG, JPEG ou WebP."
            logo.sizeBytes > MAX_LOGO_BYTES ->
                "O logotipo deve ter até 256 KB."
            logo.width <= 0 || logo.height <= 0 ||
                logo.width > MAX_LOGO_DIMENSION || logo.height > MAX_LOGO_DIMENSION ->
                "O logotipo deve ter até 512×512 px."
            else -> null
        }
        return if (failure == null) Result.success(logo) else Result.failure(DomainError.Validation(failure))
    }

    /** Valida opções de emissão (não há combinação inválida no contrato atual). */
    public fun validateOptions(options: ReceiptOptions): Result<ReceiptOptions> = Result.success(options)

    /** Participante do comprovante (rótulo e nome já normalizado). */
    public data class Participant(val label: String, val name: String)

    /**
     * Participantes conforme o tipo. Lado sem nome é omitido; nunca inventa pagador.
     * Venda: vendedor = colecionador, comprador = contraparte.
     * Troca: ambos são participantes (colecionador e contraparte).
     */
    public fun participantsFor(
        type: NegotiationType,
        collectorName: String?,
        counterparty: String?,
        includeParticipants: Boolean,
    ): List<Participant> {
        if (!includeParticipants) return emptyList()
        val collector = collectorName?.trim()?.takeIf { it.isNotEmpty() }
        val other = counterparty?.trim()?.takeIf { it.isNotEmpty() }
        return when (type) {
            NegotiationType.SALE -> listOfNotNull(
                collector?.let { Participant("Vendedor", it) },
                other?.let { Participant("Comprador", it) },
            )
            NegotiationType.TRADE -> listOfNotNull(
                collector?.let { Participant("Participante", it) },
                other?.let { Participant("Participante", it) },
            )
        }
    }

    /** Formatação BRL em pt-BR: `R$ 1.234,56` (sem afirmar pagamento). */
    public fun formatBrl(cents: Long): String {
        require(cents >= 0L) { "Valor não pode ser negativo." }
        val units = cents / 100
        val fraction = (cents % 100).toString().padStart(2, '0')
        val grouped = units.toString()
            .reversed()
            .chunked(3)
            .joinToString(".")
            .reversed()
        return "R$ $grouped,$fraction"
    }

    /** Hash canônico de snapshot + opções + identidade + logotipo da revisão. */
    public fun contentHash(
        snapshot: NegotiationSnapshot,
        options: ReceiptOptions,
        identity: ReceiptIdentity,
        logoSha256: String?,
    ): String {
        val canonical = buildString {
            append("v1|").append(snapshot.negotiationId).append('|')
            append(snapshot.source.name).append('|')
            append(snapshot.negotiationType.name).append('|')
            append(snapshot.negotiationStatus.name).append('|')
            append(snapshot.startedAt.toEpochMilli()).append('|')
            append(snapshot.closedAt.toEpochMilli()).append('|')
            append(snapshot.counterparty.orEmpty()).append('|')
            append(snapshot.channel.orEmpty()).append('|')
            append(snapshot.amount?.cents ?: -1).append('|')
            append(snapshot.currency.orEmpty()).append('|')
            append(snapshot.notes.orEmpty()).append('|')
            append(snapshot.deliveredExemplarId.orEmpty()).append('|')
            append(snapshot.receivedExemplarId.orEmpty()).append('|')
            snapshot.items.sortedWith(compareBy({ it.role.ordinal }, { it.sortOrder })).forEach { item ->
                append(item.role.name).append(',').append(item.sortOrder).append(',')
                append(item.exemplarId.orEmpty()).append(',').append(item.internalCode.orEmpty()).append(',')
                append(item.modelName.orEmpty()).append(',').append(item.manufacturerName.orEmpty()).append(',')
                append(item.seriesName.orEmpty()).append(',').append(item.scale.orEmpty()).append(',')
                append(item.manufacturerCode.orEmpty()).append(',').append(item.colorName.orEmpty()).append(',')
                append(item.variantName.orEmpty()).append(',').append(item.condition?.name.orEmpty()).append(',')
                append(item.quantity).append(',').append(item.estimatedValue?.cents ?: -1).append(',')
                append(item.estimatedValueDate?.toIsoString().orEmpty()).append(',')
                append(item.notes.orEmpty()).append(',').append(item.photoSnapshotPath.orEmpty()).append(',')
                append(item.photoSha256.orEmpty()).append(',').append(item.photoUnavailable).append(';')
            }
            append('|').append(options).append('|').append(identity).append('|').append(logoSha256.orEmpty())
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
