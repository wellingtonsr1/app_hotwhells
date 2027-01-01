package br.com.diecastcollector.feature.locations

import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.InventoryItem
import br.com.diecastcollector.domain.model.Location
import br.com.diecastcollector.domain.model.LocationType
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant

/** Regras puras da movimentação em lote (T008; FR-829, FR-837; D-041-06/08). */
public class LocationBatchRulesTest {

    @Test
    public fun `normalizeMoveNote trima e converte branco em nulo`(): Unit {
        assertThat(normalizeMoveNote(null)).isNull()
        assertThat(normalizeMoveNote("")).isNull()
        assertThat(normalizeMoveNote("   \t ")).isNull()
        assertThat(normalizeMoveNote("  Reorganização  ")).isEqualTo("Reorganização")
    }

    @Test
    public fun `visibleItems usa o predicado de pesquisa sem alterar os demais`(): Unit {
        val items = listOf(
            item("e1", "Porsche 911", "loc1", 0L),
            item("e2", "Twin Mill", "loc1", 0L),
        )

        assertThat(visibleItems(items, "").map { it.exemplarId }).containsExactly("e1", "e2").inOrder()
        assertThat(visibleItems(items, "  ").map { it.exemplarId }).containsExactly("e1", "e2").inOrder()
        assertThat(visibleItems(items, "911").map { it.exemplarId }).containsExactly("e1")
    }

    @Test
    public fun `invalidSelectedIds sinaliza ausentes, mudanca de origem e de versao`(): Unit {
        val selected = linkedMapOf(
            "ok" to SelectedItem("ok", "loc1", 2L),
            "sumiu" to SelectedItem("sumiu", "loc1", 0L),
            "mudouOrigem" to SelectedItem("mudouOrigem", "loc1", 0L),
            "mudouVersao" to SelectedItem("mudouVersao", "loc1", 0L),
            "semLocal" to SelectedItem("semLocal", null, 0L),
        )
        val current = listOf(
            item("ok", "Porsche 911", "loc1", 2L),
            item("mudouOrigem", "Twin Mill", "loc2", 0L),
            item("mudouVersao", "Deora", "loc1", 1L),
        )

        assertThat(invalidSelectedIds(selected, current))
            .containsExactly("sumiu", "mudouOrigem", "mudouVersao", "semLocal")
        assertThat(invalidSelectedIds(emptyMap(), current)).isEmpty()
    }

    @Test
    public fun `groupSelectionByOrigin agrupa por origem e coloca sem localizacao por ultimo`(): Unit {
        val selected = listOf(
            SelectedItem("e1", "locB", 0L),
            SelectedItem("e2", "locA", 1L),
            SelectedItem("e3", null, 0L),
            SelectedItem("e4", "locB", 2L),
        )
        val labels = mapOf("locA" to "Caixa Preta", "locB" to "Estante / Prateleira")

        val origins = groupSelectionByOrigin(selected) { labels[it] }

        // Ordem por nome/caminho (ui-contract «Confirmação») e «Sem localização» ao final.
        assertThat(origins.map { it.locationId }).containsExactly("locA", "locB", null).inOrder()
        assertThat(origins.map { it.count }).containsExactly(1, 2, 1).inOrder()
        assertThat(origins.last().label).isNull()
        assertThat(origins[0].label).isEqualTo("Caixa Preta")
    }

    @Test
    public fun `selectedAtDestinationCount nao conta quando o destino e sem localizacao`(): Unit {
        val selected = listOf(
            SelectedItem("e1", "loc1", 0L),
            SelectedItem("e2", "loc2", 0L),
            SelectedItem("e3", null, 0L),
        )

        assertThat(selectedAtDestinationCount(selected, "loc1")).isEqualTo(1)
        assertThat(selectedAtDestinationCount(selected, "loc9")).isEqualTo(0)
        assertThat(selectedAtDestinationCount(selected, null)).isEqualTo(0)
    }

    @Test
    public fun `locationLabelsById monta o caminho hierarquico e tolera pai ausente ou ciclo`(): Unit {
        val locations = listOf(
            location("root", "Estante A", null),
            location("shelf", "Prateleira 1", "root"),
            location("drawer", "Gaveta 2", "shelf"),
            location("orphan", "Caixa 9", "pai-arquivado"),
            location("a", "A", "b"),
            location("b", "B", "a"),
        )

        val labels = locationLabelsById(locations)

        assertThat(labels["root"]).isEqualTo("Estante A")
        assertThat(labels["shelf"]).isEqualTo("Estante A / Prateleira 1")
        assertThat(labels["drawer"]).isEqualTo("Estante A / Prateleira 1 / Gaveta 2")
        assertThat(labels["orphan"]).isEqualTo("Caixa 9")
        // Ciclo: entra uma vez no pai e quebra sem repetir o próprio nó.
        assertThat(labels["a"]).isEqualTo("B / A")
        assertThat(labels["b"]).isEqualTo("B")
    }

    @Test
    public fun `destinationOptions percorre as ativas em pre-ordem com caminho`(): Unit {
        val active = listOf(
            location("root", "Estante A", null),
            location("root2", "Caixa B", null),
            location("shelf", "Prateleira 1", "root"),
            location("drawer", "Gaveta 2", "shelf"),
        )

        val options = destinationOptions(active)

        assertThat(options.map { it.id }).containsExactly("root", "shelf", "drawer", "root2").inOrder()
        assertThat(options.first { it.id == "drawer" }.label)
            .isEqualTo("Estante A / Prateleira 1 / Gaveta 2")
        assertThat(options.first { it.id == "root2" }.label).isEqualTo("Caixa B")
    }

    @Test
    public fun `selecao codificada preserva itens, origem nula e versao`(): Unit {
        val selected = linkedMapOf(
            "e1" to SelectedItem("e1", "loc1", 3L),
            "e2" to SelectedItem("e2", null, 0L),
            "e3" to SelectedItem("e3", "loc2", 7L),
        )

        val decoded = decodeBatchSelection(encodeBatchSelection(selected))

        assertThat(decoded).isEqualTo(selected)
        assertThat(decodeBatchSelection(null)).isEmpty()
        assertThat(decodeBatchSelection("lixo\nsem-tabs\nid\tloc\tversao")).isEmpty()
    }

    private fun item(
        id: String,
        title: String,
        locationId: String?,
        rowVersion: Long,
    ): InventoryItem = InventoryItem(
        exemplarId = id,
        variantId = "v-$id",
        title = title,
        internalCode = "HW-$id",
        condition = Condition.LOOSE,
        locationName = locationId,
        locationId = locationId,
        rowVersion = rowVersion,
    )

    private fun location(id: String, name: String, parentId: String?): Location = Location(
        id = id,
        type = LocationType.SHELF,
        name = name,
        parentId = parentId,
        archivedAt = null,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )
}
