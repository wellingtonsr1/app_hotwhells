package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RaritySourceDraft
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Regras puras de raridade (FR-3068, FR-3072, FR-3074, FR-3102; RN-03, RN-08).
 */
public class RarityRulesTest {

    private val variantType = RarityType(
        id = "rarity-sth",
        code = "STH",
        name = "Super Treasure Hunt (STH)",
        family = RarityFamily.TREASURE_HUNT,
    )

    private val exemplarType = RarityType(
        id = "rarity-error-car",
        code = "ERROR_CAR",
        name = "Error Car",
        family = RarityFamily.OTHER,
        targetScope = RarityTargetScope.EXEMPLAR,
    )

    private fun source(category: RaritySourceCategory) =
        RaritySourceDraft(category = category, title = "Fonte")

    private fun draft(
        status: RarityStatus = RarityStatus.REPORTED,
        exemplarId: String? = null,
        sources: List<RaritySourceDraft> = emptyList(),
        notes: String? = null,
    ) = RarityClassificationDraft(
        typeId = variantType.id,
        variantId = "v1",
        exemplarId = exemplarId,
        status = status,
        sources = sources,
        notes = notes,
    )

    @Test
    public fun `situacao mais forte segue a ordem do modelo`() {
        assertThat(
            RarityRules.strongest(
                listOf(RarityStatus.PENDING, RarityStatus.CONFIRMED, RarityStatus.DISPUTED),
            ),
        ).isEqualTo(RarityStatus.CONFIRMED)
        assertThat(RarityRules.strongest(emptyList())).isEqualTo(RarityStatus.PENDING)
        assertThat(
            RarityRules.compareStrength(RarityStatus.DISPUTED, RarityStatus.REPORTED),
        ).isGreaterThan(0)
    }

    @Test
    public fun `somente oficial distribuidor e publicacao confirmam`() {
        val eligible = listOf(
            RaritySourceCategory.MANUFACTURER_OFFICIAL,
            RaritySourceCategory.DISTRIBUTOR,
            RaritySourceCategory.SPECIALIST_PUBLICATION,
        )
        val ineligible = listOf(
            RaritySourceCategory.COLLECTOR,
            RaritySourceCategory.USER,
            RaritySourceCategory.OTHER,
        )
        eligible.forEach { category ->
            assertThat(RarityRules.isEligibleSource(source(category))).isTrue()
        }
        ineligible.forEach { category ->
            assertThat(RarityRules.isEligibleSource(source(category))).isFalse()
        }
    }

    @Test
    public fun `confirmada sem fonte elegivel e recusada`() {
        val error = runCatching {
            RarityRules.requireValidDraft(
                draft(
                    status = RarityStatus.CONFIRMED,
                    sources = listOf(source(RaritySourceCategory.COLLECTOR)),
                ),
                variantType,
            )
        }.exceptionOrNull()

        assertThat(error).isInstanceOf(DomainError.Validation::class.java)
    }

    @Test
    public fun `confirmada com fonte elegivel passa`() {
        RarityRules.requireValidDraft(
            draft(
                status = RarityStatus.CONFIRMED,
                sources = listOf(source(RaritySourceCategory.MANUFACTURER_OFFICIAL)),
            ),
            variantType,
        )
    }

    @Test
    public fun `confirmada sem fonte nenhuma e rebaixada para informada`() {
        assertThat(RarityRules.settleStatus(RarityStatus.CONFIRMED, emptyList()))
            .isEqualTo(RarityStatus.REPORTED)
    }

    @Test
    public fun `contestada sem fonte exige observacao justificando`() {
        val short = runCatching {
            RarityRules.requireValidDraft(
                draft(status = RarityStatus.DISPUTED, notes = "curta"),
                variantType,
            )
        }.exceptionOrNull()
        assertThat(short).isInstanceOf(DomainError.Validation::class.java)

        RarityRules.requireValidDraft(
            draft(
                status = RarityStatus.DISPUTED,
                notes = "Foto do catálogo oficial mostra outro acabamento.",
            ),
            variantType,
        )
    }

    @Test
    public fun `escopo do tipo e respeitado`() {
        val variantWithExemplar = runCatching {
            RarityRules.requireValidDraft(draft(exemplarId = "e1"), variantType)
        }.exceptionOrNull()
        val exemplarWithoutTarget = runCatching {
            RarityRules.requireValidDraft(draft(), exemplarType)
        }.exceptionOrNull()

        assertThat(variantWithExemplar).isInstanceOf(DomainError.Validation::class.java)
        assertThat(exemplarWithoutTarget).isInstanceOf(DomainError.Validation::class.java)
    }

    @Test
    public fun `tiragem zero ou negativa e recusada`() {
        assertThat(runCatching { RarityRules.requireValidQuantity(0) }.isFailure).isTrue()
        assertThat(runCatching { RarityRules.requireValidQuantity(-3) }.isFailure).isTrue()
        assertThat(RarityRules.requireValidQuantity(5000)).isEqualTo(5000)
        assertThat(RarityRules.requireValidQuantity(null)).isNull()
    }

    @Test
    public fun `ano fora do intervalo e recusado`() {
        assertThat(runCatching { RarityRules.requireValidYear(1899) }.isFailure).isTrue()
        assertThat(runCatching { RarityRules.requireValidYear(2101) }.isFailure).isTrue()
        assertThat(RarityRules.requireValidYear(2024)).isEqualTo(2024)
    }

    @Test
    public fun `nome do tipo e normalizado sem caixa e acento`() {
        assertThat(RarityRules.normalizeName("Edição Limitada"))
            .isEqualTo("edicao limitada")
        assertThat(runCatching { RarityRules.requireValidTypeName(" ") }.isFailure).isTrue()
        assertThat(runCatching { RarityRules.requireValidTypeName("a".repeat(81)) }.isFailure).isTrue()
    }

    @Test
    public fun `codigo de edicao acima do limite e recusado`() {
        assertThat(runCatching { RarityRules.requireValidEditionCode("x".repeat(61)) }.isFailure)
            .isTrue()
        assertThat(RarityRules.requireValidEditionCode("  ")).isNull()
    }
}
