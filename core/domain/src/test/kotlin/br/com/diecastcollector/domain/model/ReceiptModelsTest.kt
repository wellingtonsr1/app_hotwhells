package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertThrows
import org.junit.Test

/** T019 (parte) — invariantes dos modelos de comprovante (SPEC 040, data-model.md). */
public class ReceiptModelsTest {

    private val now: Instant = Instant.parse("2026-05-01T12:00:00Z")

    @Test
    public fun `opcoes padrao escondem participantes e exibem o restante`(): Unit {
        val options = ReceiptOptions()
        assertThat(options.includeParticipants).isFalse()
        assertThat(options.includePhotos).isTrue()
        assertThat(options.includeValues).isTrue()
        assertThat(options.includeNotes).isTrue()
        assertThat(options.includeAppBranding).isTrue()
        assertThat(options.includeManufacturerCode).isTrue()
        assertThat(options.includeCondition).isTrue()
    }

    @Test
    public fun `preferencias padrao usam PDF e identidade vazia`(): Unit {
        val preferences = ReceiptPreferences()
        assertThat(preferences.preferredFormat).isEqualTo(ReceiptFormat.PDF)
        assertThat(preferences.identity).isEqualTo(ReceiptIdentity())
        assertThat(preferences.logo).isNull()
        assertThat(preferences.options).isEqualTo(ReceiptOptions())
    }

    @Test
    public fun `item exige quantidade positiva`(): Unit {
        val failure = assertThrows(IllegalArgumentException::class.java) {
            item(quantity = 0)
        }
        assertThat(failure.message).contains("Quantidade")
    }

    @Test
    public fun `item exige valor estimado e data juntos`(): Unit {
        assertThrows(IllegalArgumentException::class.java) {
            item(estimatedValue = MoneyCents(10_000), estimatedDate = null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            item(estimatedValue = null, estimatedDate = IsoDate(LocalDate.of(2026, 4, 1)))
        }
        val valid = item(
            estimatedValue = MoneyCents(10_000),
            estimatedDate = IsoDate(LocalDate.of(2026, 4, 1)),
        )
        assertThat(valid.estimatedValue).isEqualTo(MoneyCents(10_000))
        assertThat(valid.estimatedValueDate).isEqualTo(IsoDate(LocalDate.of(2026, 4, 1)))
    }

    @Test
    public fun `item identificavel tem exemplar, codigo interno ou modelo`(): Unit {
        assertThat(item().isIdentifiable).isFalse()
        assertThat(item().copy(modelName = "Twin Mill").isIdentifiable).isTrue()
        assertThat(item().copy(internalCode = "HW-001").isIdentifiable).isTrue()
        assertThat(item().copy(exemplarId = "e1").isIdentifiable).isTrue()
    }

    @Test
    public fun `comprovante e revisao exigem numeracao positiva`(): Unit {
        assertThrows(IllegalArgumentException::class.java) {
            Receipt("r1", "n1", "CP-AAAAAAAAAAAA", now, now, currentRevision = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            ReceiptRevision(
                id = "v1",
                requestId = "req",
                receiptId = "r1",
                revisionNumber = 0,
                issuedAt = now,
                format = ReceiptFormat.PDF,
                snapshotSource = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
                options = ReceiptOptions(),
                identity = ReceiptIdentity(),
                contentHash = "hash",
            )
        }
    }

    @Test
    public fun `logotipo compara conteudo e tipo`(): Unit {
        val first = ReceiptLogo(byteArrayOf(1, 2, 3), "image/png", 10, 10)
        val second = ReceiptLogo(byteArrayOf(1, 2, 3), "image/png", 10, 10)
        assertThat(first).isEqualTo(second)
        assertThat(first.hashCode()).isEqualTo(second.hashCode())
        assertThat(first).isNotEqualTo(ReceiptLogo(byteArrayOf(1, 2, 4), "image/png", 10, 10))
    }

    @Test
    public fun `snapshot ordena itens por papel e ordem`(): Unit {
        val snapshot = NegotiationSnapshot(
            negotiationId = "n1",
            source = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
            capturedAt = now,
            negotiationType = NegotiationType.TRADE,
            negotiationStatus = NegotiationStatus.CLOSED,
            startedAt = now,
            closedAt = now,
            items = listOf(
                item(id = "b", role = ReceiptItemRole.DELIVERED, order = 2),
                item(id = "a", role = ReceiptItemRole.DELIVERED, order = 1),
                item(id = "c", role = ReceiptItemRole.RECEIVED, order = 1),
            ),
        )
        assertThat(snapshot.itemsFor(ReceiptItemRole.DELIVERED).map { it.id }).containsExactly("a", "b").inOrder()
        assertThat(snapshot.itemsFor(ReceiptItemRole.RECEIVED).map { it.id }).containsExactly("c")
    }

    @Test
    public fun `motivos de bloqueio tem mensagem propria`(): Unit {
        assertThat(ReceiptBlockReason.NotClosed.message).contains("não foi concluída")
        assertThat(ReceiptBlockReason.Cancelled.message).contains("cancelada")
        assertThat(ReceiptBlockReason.InvalidType.message).contains("não gera comprovante")
        assertThat(ReceiptBlockReason.MissingData.message).contains("dados suficientes")
    }

    private fun item(
        id: String = "i1",
        role: ReceiptItemRole = ReceiptItemRole.DELIVERED,
        order: Int = 1,
        exemplarId: String? = null,
        internalCode: String? = null,
        modelName: String? = null,
        quantity: Int = 1,
        estimatedValue: MoneyCents? = null,
        estimatedDate: IsoDate? = null,
    ): NegotiationSnapshotItem = NegotiationSnapshotItem(
        id = id,
        negotiationId = "n1",
        role = role,
        sortOrder = order,
        exemplarId = exemplarId,
        internalCode = internalCode,
        modelName = modelName,
        quantity = quantity,
        estimatedValue = estimatedValue,
        estimatedValueDate = estimatedDate,
    )
}
