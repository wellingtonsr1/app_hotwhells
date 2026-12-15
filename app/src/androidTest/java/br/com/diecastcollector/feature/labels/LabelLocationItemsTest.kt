package br.com.diecastcollector.feature.locations

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.InventoryItem
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Conteúdo da localização tem as duas entradas: etiqueta da localização e dos itens. */
@RunWith(AndroidJUnit4::class)
public class LabelLocationItemsTest {

    @get:Rule
    public val compose = createComposeRule()

    @Test
    public fun botoesEtiquetamLocalizacaoEItens() {
        var localizacao = 0
        var itens = 0
        compose.setContent {
            LocationContentsContent(
                state = LocationContentsUiState(
                    loading = false,
                    locationId = "c3d4e5f6-7a8b-4c9d-8e0f-1a2b3c4d5e6f",
                    name = "Caixa 03",
                    items = listOf(
                        InventoryItem(
                            exemplarId = "e1",
                            variantId = "v1",
                            title = "Porsche 911",
                            internalCode = "HW-000123",
                            condition = Condition.LOOSE,
                            locationName = "Caixa 03",
                        ),
                    ),
                ),
                onBack = {},
                onOpenExemplar = {},
                onLabel = { localizacao++ },
                onLabelItems = { itens++ },
            )
        }

        compose.onNodeWithTag("location_label").performClick()
        compose.onNodeWithTag("location_label_items").performClick()
        compose.waitForIdle()

        assertThat(localizacao).isEqualTo(1)
        assertThat(itens).isEqualTo(1)
    }
}
