package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.model.AdClosureReason
import br.com.diecastcollector.domain.model.AdClosureTarget
import br.com.diecastcollector.domain.model.AdClosureValidationError
import br.com.diecastcollector.domain.model.AdExemplarBlock
import br.com.diecastcollector.domain.model.AdShareBlock
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.model.ExemplarStatus
import com.google.common.truth.Truth.assertThat
import org.junit.Test

public class AdvertisementClosureRulesTest {

    private fun target(status: ExemplarStatus?): AdClosureTarget = AdClosureTarget(
        exemplarId = "e1",
        internalCode = "A1",
        modelName = "Camaro",
        status = status,
    )

    @Test
    public fun `outro motivo exige descricao e limite de 200`() {
        assertThat(AdvertisementRules.validateClosure(AdClosureReason.OTHER, " "))
            .contains(AdClosureValidationError.CLOSURE_DESCRIPTION_REQUIRED)
        assertThat(AdvertisementRules.validateClosure(AdClosureReason.OTHER, "x".repeat(201)))
            .contains(AdClosureValidationError.CLOSURE_DESCRIPTION_TOO_LONG)
        assertThat(AdvertisementRules.validateClosure(AdClosureReason.OTHER, "Sem interesse"))
            .isEmpty()
        assertThat(AdvertisementRules.validateClosure(AdClosureReason.GAVE_UP, null)).isEmpty()
        assertThat(AdvertisementRules.validateClosure(AdClosureReason.SOLD, null))
            .contains(AdClosureValidationError.CLOSURE_REASON_INVALID)
    }

    @Test
    public fun `reativacao exige todos os exemplares existentes e owned`() {
        assertThat(AdvertisementRules.canReactivate(listOf(target(ExemplarStatus.OWNED)))).isNull()
        assertThat(AdvertisementRules.canReactivate(listOf(target(ExemplarStatus.SOLD))))
            .isEqualTo(AdExemplarBlock.NOT_OWNED)
        assertThat(AdvertisementRules.canReactivate(listOf(target(null))))
            .isEqualTo(AdExemplarBlock.MISSING)
    }

    @Test
    public fun `compartilhamento exige anuncio ativo e exemplares owned`() {
        assertThat(AdvertisementRules.canShare(AdvertisementStatus.AVAILABLE, listOf(target(ExemplarStatus.OWNED))))
            .isNull()
        assertThat(AdvertisementRules.canShare(AdvertisementStatus.CLOSED, listOf(target(ExemplarStatus.OWNED))))
            .isEqualTo(AdShareBlock.NOT_ACTIVE)
        assertThat(AdvertisementRules.canShare(AdvertisementStatus.RESERVED, listOf(target(ExemplarStatus.TRADED))))
            .isEqualTo(AdShareBlock.NOT_OWNED)
        assertThat(AdvertisementRules.canShare(AdvertisementStatus.RESERVED, listOf(target(null))))
            .isEqualTo(AdShareBlock.MISSING)
    }

    @Test
    public fun `closure targets ignora itens fora do acervo`() {
        val items = listOf(target(ExemplarStatus.OWNED), target(ExemplarStatus.SOLD), target(null))
        assertThat(AdvertisementRules.closureTargets(items)).hasSize(1)
    }
}
