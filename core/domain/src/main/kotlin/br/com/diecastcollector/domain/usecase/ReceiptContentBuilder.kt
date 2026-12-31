package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationSnapshotItem
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptBlock
import br.com.diecastcollector.domain.model.ReceiptDocument
import br.com.diecastcollector.domain.model.ReceiptField
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Monta o `ReceiptDocument` a partir do snapshot congelado, das opções e da identidade.
 *
 * Somente campos registrados entram no documento: campo ausente é omitido, nunca vira
 * `0`, `R$ 0,00`, `N/A` ou data de emissão. Nenhuma regra de anúncio participa.
 */
public object ReceiptContentBuilder {

    private val DATE_TIME_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())

    private val DATE_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())

    public fun build(
        snapshot: NegotiationSnapshot,
        options: ReceiptOptions,
        identity: ReceiptIdentity,
        displayCode: String,
        revisionNumber: Int,
        logoPath: String? = null,
        zone: ZoneId = ZoneId.systemDefault(),
    ): ReceiptDocument {
        val blocks = mutableListOf<ReceiptBlock>()
        val legacy = snapshot.source == ReceiptSnapshotSource.LEGACY_AT_EMISSION
        if (legacy) blocks += ReceiptBlock.Notice(ReceiptDocument.LEGACY_NOTICE)
        when (snapshot.negotiationType) {
            NegotiationType.SALE -> appendSale(blocks, snapshot, options, identity, zone)
            NegotiationType.TRADE -> appendTrade(blocks, snapshot, options, identity, zone)
        }
        val normalizedIdentity = identity.copy(
            displayName = identity.displayName?.trim()?.takeIf { it.isNotEmpty() },
            collectionName = identity.collectionName?.trim()?.takeIf { it.isNotEmpty() },
            alias = identity.alias?.trim()?.takeIf { it.isNotEmpty() },
        )
        return ReceiptDocument(
            title = ReceiptDocument.TITLE,
            subtitle = when (snapshot.negotiationType) {
                NegotiationType.SALE -> ReceiptDocument.SUBTITLE_SALE
                NegotiationType.TRADE -> ReceiptDocument.SUBTITLE_TRADE
            },
            displayCode = displayCode,
            revisionNumber = revisionNumber,
            negotiationId = snapshot.negotiationId,
            dateTimeText = formatDateTime(snapshot.closedAt, zone),
            identity = normalizedIdentity,
            logoPath = logoPath,
            includeAppBranding = options.includeAppBranding,
            snapshotSource = snapshot.source,
            legacyNotice = if (legacy) ReceiptDocument.LEGACY_NOTICE else null,
            blocks = blocks,
            disclaimer = ReceiptDocument.DISCLAIMER,
        )
    }

    private fun appendSale(
        blocks: MutableList<ReceiptBlock>,
        snapshot: NegotiationSnapshot,
        options: ReceiptOptions,
        identity: ReceiptIdentity,
        zone: ZoneId,
    ) {
        blocks += ReceiptBlock.Heading("Miniaturas vendidas")
        val delivered = snapshot.itemsFor(ReceiptItemRole.DELIVERED)
        if (delivered.isEmpty()) {
            blocks += ReceiptBlock.Paragraph("Nenhum item informado.")
        } else {
            delivered.forEach { item ->
                blocks += itemBlock(item, options, includeEstimated = false, zone = zone)
            }
        }
        if (options.includeValues && snapshot.amount != null) {
            blocks += ReceiptBlock.SummaryLine(
                label = "Valor registrado da negociação",
                value = ReceiptRules.formatBrl(snapshot.amount.cents),
                emphasized = true,
            )
        }
        appendParticipants(blocks, snapshot, options, identity)
        appendNegotiationNotes(blocks, snapshot, options)
    }

    private fun appendTrade(
        blocks: MutableList<ReceiptBlock>,
        snapshot: NegotiationSnapshot,
        options: ReceiptOptions,
        identity: ReceiptIdentity,
        zone: ZoneId,
    ) {
        val delivered = snapshot.itemsFor(ReceiptItemRole.DELIVERED)
        val received = snapshot.itemsFor(ReceiptItemRole.RECEIVED)
        blocks += ReceiptBlock.Heading("Miniaturas entregues")
        if (delivered.isEmpty()) {
            blocks += ReceiptBlock.Paragraph("Nenhum item entregue informado.")
        } else {
            delivered.forEach { item ->
                blocks += itemBlock(item, options, includeEstimated = true, zone = zone)
            }
        }
        blocks += ReceiptBlock.Heading("Miniaturas recebidas")
        if (received.isEmpty()) {
            blocks += ReceiptBlock.Paragraph("Nenhum exemplar recebido informado.")
        } else {
            received.forEach { item ->
                blocks += itemBlock(item, options, includeEstimated = true, zone = zone)
            }
        }
        if (options.includeValues) {
            val deliveredSum = sumEstimates(delivered)
            val receivedSum = sumEstimates(received)
            var hasSummary = false
            if (deliveredSum != null) {
                hasSummary = true
                blocks += ReceiptBlock.SummaryLine(
                    label = "Valor estimado — entregues",
                    value = ReceiptRules.formatBrl(deliveredSum),
                )
            }
            if (receivedSum != null) {
                hasSummary = true
                blocks += ReceiptBlock.SummaryLine(
                    label = "Valor estimado — recebidas",
                    value = ReceiptRules.formatBrl(receivedSum),
                )
            }
            if (deliveredSum != null && receivedSum != null) {
                hasSummary = true
                val diff = deliveredSum - receivedSum
                val value = when {
                    diff == 0L -> ReceiptRules.formatBrl(0L)
                    diff > 0L -> "${ReceiptRules.formatBrl(diff)} a mais nas entregues"
                    else -> "${ReceiptRules.formatBrl(-diff)} a mais nas recebidas"
                }
                blocks += ReceiptBlock.SummaryLine(label = "Diferença estimada", value = value)
            }
            if (snapshot.amount != null) {
                hasSummary = true
                blocks += ReceiptBlock.SummaryLine(
                    label = "Valor informado na negociação",
                    value = ReceiptRules.formatBrl(snapshot.amount.cents),
                    note = if (snapshot.amount.cents > 0L) "Complemento informado" else null,
                    emphasized = true,
                )
            }
            if (hasSummary) {
                // Resumo já emitido em linhas próprias; nada mais a acrescentar.
            }
        }
        appendParticipants(blocks, snapshot, options, identity)
        appendNegotiationNotes(blocks, snapshot, options)
    }

    private fun sumEstimates(items: List<NegotiationSnapshotItem>): Long? {
        val values = items.mapNotNull { it.estimatedValue?.cents }
        return if (values.isEmpty()) null else values.sum()
    }

    private fun itemBlock(
        item: NegotiationSnapshotItem,
        options: ReceiptOptions,
        includeEstimated: Boolean,
        zone: ZoneId,
    ): ReceiptBlock.Item {
        val fields = mutableListOf<ReceiptField>()
        item.modelName?.takeIf { it.isNotBlank() }?.let { fields += ReceiptField("Modelo", it) }
        item.manufacturerName?.takeIf { it.isNotBlank() }?.let { fields += ReceiptField("Fabricante", it) }
        if (options.includeSeries) {
            item.seriesName?.takeIf { it.isNotBlank() }?.let { fields += ReceiptField("Série", it) }
        }
        if (options.includeScale) {
            item.scale?.takeIf { it.isNotBlank() }?.let { fields += ReceiptField("Escala", it) }
        }
        if (options.includeManufacturerCode) {
            item.manufacturerCode?.takeIf { it.isNotBlank() }?.let {
                fields += ReceiptField("Código do fabricante", it)
            }
        }
        if (options.includeColor) {
            item.colorName?.takeIf { it.isNotBlank() }?.let { fields += ReceiptField("Cor", it) }
        }
        if (options.includeVariant) {
            item.variantName?.takeIf { it.isNotBlank() }?.let {
                fields += ReceiptField("Variante", it)
            }
        }
        if (options.includeCondition) {
            item.condition?.let { fields += ReceiptField("Estado de conservação", conditionLabel(it)) }
        }
        fields += ReceiptField("Quantidade", item.quantity.toString())
        if (includeEstimated && options.includeValues && item.estimatedValue != null &&
            item.estimatedValueDate != null
        ) {
            val dateText = DATE_FORMAT.withZone(zone).format(item.estimatedValueDate.value.atStartOfDay(zone).toInstant())
            fields += ReceiptField(
                "Valor estimado",
                "${ReceiptRules.formatBrl(item.estimatedValue.cents)} (avaliação de $dateText)",
            )
        }
        if (options.includeNotes) {
            item.notes?.takeIf { it.isNotBlank() }?.let { fields += ReceiptField("Observações", it) }
        }
        val showPhoto = options.includePhotos
        val photoPath = if (showPhoto && !item.photoUnavailable) {
            item.photoSnapshotPath?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val unavailable = showPhoto && photoPath == null
        return ReceiptBlock.Item(
            lines = fields,
            photoPath = photoPath,
            photoUnavailable = unavailable,
            showPhoto = showPhoto,
        )
    }

    private fun appendParticipants(
        blocks: MutableList<ReceiptBlock>,
        snapshot: NegotiationSnapshot,
        options: ReceiptOptions,
        identity: ReceiptIdentity,
    ) {
        val participants = ReceiptRules.participantsFor(
            type = snapshot.negotiationType,
            collectorName = identity.displayName,
            counterparty = snapshot.counterparty,
            includeParticipants = options.includeParticipants,
        )
        if (participants.isEmpty()) return
        blocks += ReceiptBlock.Heading("Participantes", secondary = true)
        participants.forEach { participant ->
            blocks += ReceiptBlock.FieldLine(ReceiptField(participant.label, participant.name))
        }
    }

    private fun appendNegotiationNotes(
        blocks: MutableList<ReceiptBlock>,
        snapshot: NegotiationSnapshot,
        options: ReceiptOptions,
    ) {
        if (!options.includeNotes) return
        val notes = snapshot.notes?.trim()?.takeIf { it.isNotEmpty() } ?: return
        blocks += ReceiptBlock.Heading("Observações", secondary = true)
        blocks += ReceiptBlock.Paragraph(notes)
    }

    public fun conditionLabel(condition: Condition): String = when (condition) {
        Condition.SEALED -> "Lacrado"
        Condition.LOOSE -> "Solto"
        Condition.DAMAGED -> "Danificado"
        Condition.RESTORED -> "Restaurado"
        Condition.INCOMPLETE -> "Incompleto"
    }

    /**
     * Data legível da negociação no fuso local. Horário 00:00 indica data sem hora
     * informada (ex.: venda concluída só com data) e aparece apenas como data (P-002).
     */
    public fun formatDateTime(instant: Instant, zone: ZoneId = ZoneId.systemDefault()): String {
        val local = instant.atZone(zone)
        return if (local.hour == 0 && local.minute == 0) {
            DATE_FORMAT.withZone(zone).format(instant)
        } else {
            DATE_TIME_FORMAT.withZone(zone).format(instant)
        }
    }

    /** Texto de resumo textual acessível do documento (ordem do documento). */
    public fun accessibleSummary(document: ReceiptDocument): String = buildString {
        appendLine(document.title)
        appendLine(document.subtitle)
        if (document.revisionNumber > 1) {
            appendLine("Comprovante ${document.displayCode} · rev. ${document.revisionNumber}")
        } else {
            appendLine("Comprovante ${document.displayCode}")
        }
        appendLine("Data/hora: ${document.dateTimeText}")
        document.identity.displayName?.let { appendLine("Nome de exibição: $it") }
        document.identity.collectionName?.let { appendLine("Coleção: $it") }
        document.identity.alias?.let { appendLine("Nome comercial: $it") }
        document.legacyNotice?.let { appendLine(it) }
        document.blocks.forEach { block ->
            when (block) {
                is ReceiptBlock.Heading -> appendLine(block.text)
                is ReceiptBlock.Paragraph -> appendLine(block.text)
                is ReceiptBlock.FieldLine -> appendLine("${block.field.label}: ${block.field.value}")
                is ReceiptBlock.SummaryLine -> {
                    append("${block.label}: ${block.value}")
                    block.note?.let { append(" ($it)") }
                    appendLine()
                }
                is ReceiptBlock.Notice -> appendLine(block.text)
                is ReceiptBlock.Item -> {
                    if (block.showPhoto) {
                        appendLine(if (block.photoPath != null) "Foto do exemplar" else "Sem foto")
                    }
                    block.lines.forEach { appendLine("${it.label}: ${it.value}") }
                }
            }
        }
        appendLine(document.disclaimer)
    }

    @Suppress("unused")
    private val unusedDateFormat: DateTimeFormatter = DATE_TIME_FORMAT
}
