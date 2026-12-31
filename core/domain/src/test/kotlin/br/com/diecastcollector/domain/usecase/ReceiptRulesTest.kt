package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationSnapshotItem
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptBlockReason
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptLogo
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import java.time.Instant
import org.junit.Assert.assertThrows
import org.junit.Test

/** T019 (parte) — regras puras do comprovante (SPEC 040, US3/US4). */
public class ReceiptRulesTest {

    private val now: Instant = Instant.parse("2026-05-01T12:00:00Z")

    @Test
    public fun `elegibilidade so para concluida de venda ou troca`(): Unit {
        check(ReceiptRules.eligibility(false, null, null) == ReceiptBlockReason.NotFound)
        check(ReceiptRules.eligibility(true, NegotiationType.SALE, NegotiationStatus.OPEN) == ReceiptBlockReason.NotClosed)
        check(ReceiptRules.eligibility(true, NegotiationType.SALE, NegotiationStatus.RESERVED) == ReceiptBlockReason.NotClosed)
        check(ReceiptRules.eligibility(true, NegotiationType.SALE, NegotiationStatus.CANCELLED) == ReceiptBlockReason.Cancelled)
        check(ReceiptRules.eligibility(true, NegotiationType.SALE, NegotiationStatus.CLOSED) == null)
        check(ReceiptRules.eligibility(true, NegotiationType.TRADE, NegotiationStatus.CLOSED) == null)
    }

    @Test
    public fun `eligibility com tipo nulo e invalida`(): Unit {
        check(ReceiptRules.eligibility(true, null, NegotiationStatus.CLOSED) == ReceiptBlockReason.InvalidType)
    }

    @Test
    public fun `dados minimos exigem snapshot concluido com item identificavel`(): Unit {
        check(ReceiptRules.minimumDataBlock(null) == ReceiptBlockReason.MissingData)
        val base = snapshot()
        check(ReceiptRules.minimumDataBlock(base) == null)
        check(
            ReceiptRules.minimumDataBlock(
                base.copy(items = listOf(item().copy(modelName = null, internalCode = null, exemplarId = null))),
            ) == ReceiptBlockReason.MissingData,
        )
        check(
            ReceiptRules.minimumDataBlock(base.copy(negotiationStatus = NegotiationStatus.OPEN)) ==
                ReceiptBlockReason.MissingData,
        )
        check(
            ReceiptRules.minimumDataBlock(base.copy(negotiationStatus = NegotiationStatus.CANCELLED)) ==
                ReceiptBlockReason.MissingData,
        )
    }

    @Test
    public fun `codigo de exibicao usa prefixo CP e 12 hexadecimais maiusculos`(): Unit {
        val code = ReceiptRules.displayCodeFor("a1b2c3d4-e5f6-7890-abcd-ef1234567890")
        check(code == "CP-A1B2C3D4E5F6")
        check(ReceiptRules.isValidDisplayCode(code!!))
        check(!ReceiptRules.isValidDisplayCode("CP-123"))
        check(!ReceiptRules.isValidDisplayCode("CP-gggggggggggg"))
        check(ReceiptRules.displayCodeFor("abc") == null)
    }

    @Test
    public fun `identidade aceita texto opcional e recusa caracteres de controle ou excesso`(): Unit {
        val empty = ReceiptRules.normalizeIdentity(ReceiptIdentity("  ", "", null)).getOrThrow()
        check(empty == ReceiptIdentity(null, null, null))

        val valid = ReceiptRules.normalizeIdentity(ReceiptIdentity(" João ", "Coleção", "joao")).getOrThrow()
        check(valid == ReceiptIdentity("João", "Coleção", "joao"))

        check(ReceiptRules.normalizeIdentity(ReceiptIdentity("x".repeat(121), null, null)).isFailure)
        check(ReceiptRules.normalizeIdentity(ReceiptIdentity(null, "x".repeat(121), null)).isFailure)
        check(ReceiptRules.normalizeIdentity(ReceiptIdentity(null, null, "x".repeat(81))).isFailure)
    }

    @Test
    public fun `logotipo valida tipo, tamanho e dimensoes`(): Unit {
        check(ReceiptRules.validateLogo(logo()).isSuccess)
        check(ReceiptRules.validateLogo(logo(mime = "image/gif")).isFailure)
        check(ReceiptRules.validateLogo(logo(bytes = ByteArray(ReceiptRules.MAX_LOGO_BYTES + 1))).isFailure)
        check(ReceiptRules.validateLogo(logo(width = 513)).isFailure)
        check(ReceiptRules.validateLogo(logo(height = 513)).isFailure)
        check(ReceiptRules.validateLogo(logo(width = 0)).isFailure)
    }

    @Test
    public fun `formato de preferencia nao aceita impressao direta`(): Unit {
        check(ReceiptRules.isPreferenceFormat(ReceiptFormat.PDF))
        check(ReceiptRules.isPreferenceFormat(ReceiptFormat.PNG))
        check(!ReceiptRules.isPreferenceFormat(ReceiptFormat.PRINT))
    }

    @Test
    public fun `participantes ficam desligados por padrao e omitem nome do colecionador`(): Unit {
        val off = ReceiptRules.participantsFor(NegotiationType.SALE, "João", "Ana", includeParticipants = false)
        check(off.isEmpty())

        val on = ReceiptRules.participantsFor(NegotiationType.SALE, "João", "Ana", includeParticipants = true)
        check(on.map { it.label to it.name } == listOf("Vendedor" to "João", "Comprador" to "Ana"))

        val noCollector = ReceiptRules.participantsFor(NegotiationType.SALE, null, "Ana", includeParticipants = true)
        check(noCollector.map { it.name } == listOf("Ana"))

        val trade = ReceiptRules.participantsFor(NegotiationType.TRADE, "João", "Ana", includeParticipants = true)
        check(trade.map { it.name } == listOf("João", "Ana"))

        val none = ReceiptRules.participantsFor(NegotiationType.TRADE, null, null, includeParticipants = true)
        check(none.isEmpty())
    }

    @Test
    public fun `formata valores em real`(): Unit {
        check(ReceiptRules.formatBrl(0) == "R$ 0,00")
        check(ReceiptRules.formatBrl(5) == "R$ 0,05")
        check(ReceiptRules.formatBrl(1_234) == "R$ 12,34")
        check(ReceiptRules.formatBrl(123_456_789) == "R$ 1.234.567,89")
        assertThrows(IllegalArgumentException::class.java) { ReceiptRules.formatBrl(-1) }
    }

    @Test
    public fun `hash de conteudo muda quando opcao ou item muda`(): Unit {
        val base = hash(options = ReceiptOptions())
        check(base == hash(options = ReceiptOptions()))
        check(base != hash(options = ReceiptOptions(includeParticipants = true)))
        check(base != hash(options = ReceiptOptions(includePhotos = false)))
        check(base != hash(options = ReceiptOptions(), extraItem = true))
        check(base == hash(options = ReceiptOptions(), logoSha = null))
        check(base != hash(options = ReceiptOptions(), logoSha = "abc"))
    }

    private fun hash(
        options: ReceiptOptions,
        extraItem: Boolean = false,
        logoSha: String? = null,
    ): String {
        val items = if (extraItem) listOf(item(), item().copy(id = "i2", sortOrder = 2)) else listOf(item())
        return ReceiptRules.contentHash(snapshot().copy(items = items), options, ReceiptIdentity("João"), logoSha)
    }

    private fun logo(
        bytes: ByteArray = byteArrayOf(1, 2, 3),
        mime: String = "image/png",
        width: Int = 100,
        height: Int = 100,
    ): ReceiptLogo = ReceiptLogo(bytes, mime, width, height)

    private fun snapshot(): NegotiationSnapshot = NegotiationSnapshot(
        negotiationId = "n1",
        source = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
        capturedAt = now,
        negotiationType = NegotiationType.SALE,
        negotiationStatus = NegotiationStatus.CLOSED,
        startedAt = now,
        closedAt = now,
        amount = br.com.diecastcollector.domain.model.MoneyCents(12_000),
        items = listOf(item()),
    )

    private fun item(): NegotiationSnapshotItem = NegotiationSnapshotItem(
        id = "i1",
        negotiationId = "n1",
        role = ReceiptItemRole.DELIVERED,
        sortOrder = 1,
        exemplarId = "e1",
        modelName = "Twin Mill",
    )
}
