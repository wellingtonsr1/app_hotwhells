package br.com.diecastcollector.domain.label

import br.com.diecastcollector.domain.model.Location
import br.com.diecastcollector.domain.model.LocationNode
import br.com.diecastcollector.domain.model.LocationType
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

/**
 * Seleção de localização com subárvore (T049, FR-4013, US3 cenário 4).
 *
 * Quando a localização tem sublocalizações, o app pergunta se inclui a subárvore e mostra a
 * contagem de cada opção. Sem sublocalização não há pergunta.
 */
public class LabelSubtreeSelectionTest {

    private fun local(id: String, name: String, type: LocationType, parentId: String? = null): Location =
        Location(
            id = id,
            type = type,
            name = name,
            parentId = parentId,
            createdAt = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
        )

    private val estante = LocationNode(
        location = local("0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19", "Estante A", LocationType.SHELF),
        exemplarCount = 2,
        children = listOf(
            LocationNode(
                location = local(
                    "1b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
                    "Caixa 1",
                    LocationType.CRATE,
                    "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
                ),
                exemplarCount = 3,
                children = listOf(
                    LocationNode(
                        location = local(
                            "2b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
                            "Gaveta 1",
                            LocationType.DRAWER,
                            "1b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
                        ),
                        exemplarCount = 1,
                    ),
                ),
            ),
        ),
    )

    private val caixaVazia = LocationNode(
        location = local("3b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19", "Caixa 2", LocationType.CRATE),
        exemplarCount = 4,
    )

    @Test
    public fun `localizacao com sublocalizacoes pergunta e mostra as duas contagens`() {
        val opcoes = LabelSubtreeSelection.options(estante)

        assertThat(opcoes.asksUser).isTrue()
        assertThat(opcoes.directCount).isEqualTo(2)
        assertThat(opcoes.subtreeCount).isEqualTo(6)
    }

    @Test
    public fun `localizacao sem sublocalizacoes nao pergunta`() {
        val opcoes = LabelSubtreeSelection.options(caixaVazia)

        assertThat(opcoes.asksUser).isFalse()
        assertThat(opcoes.directCount).isEqualTo(4)
        assertThat(opcoes.subtreeCount).isEqualTo(4)
    }

    @Test
    public fun `ids incluem a subarvore so quando a opcao e escolhida`() {
        assertThat(LabelSubtreeSelection.locationIds(estante, includeSubtree = false))
            .containsExactly("0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19")
        assertThat(LabelSubtreeSelection.locationIds(estante, includeSubtree = true)).containsExactly(
            "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
            "1b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
            "2b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
        ).inOrder()
    }
}
