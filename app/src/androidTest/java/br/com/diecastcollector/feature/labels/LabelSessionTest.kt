package br.com.diecastcollector.feature.labels

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.label.LabelOrientation
import br.com.diecastcollector.domain.label.LabelTemplates
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Persistência da sessão (T062, FR-4026, cenário 4 da US4, P-01-A).
 *
 * O ajuste de tamanho sobrevive a sair da tela e voltar porque vive na sessão em memória;
 * nada é gravado em ficheiro ou preferência. A seleção é guardada à parte, no estado salvo
 * da tela, e a prévia recebe-a ao abrir.
 */
@RunWith(AndroidJUnit4::class)
public class LabelSessionTest {

    private fun arquivosDeDados(context: android.content.Context): Set<String> {
        val raiz = context.dataDir
        return raiz.walkTopDown()
            .filter { it.isFile }
            .map { it.relativeTo(raiz).path }
            .toSet()
    }

    @Test
    public fun ajusteDeTamanhoSobreviveASairEVoltarSemGravarFicheiro() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val store = LabelSessionStore()
        store.reset()
        val antes = arquivosDeDados(contexto)

        val ajustado = LabelTemplates.configFor(LabelTemplates.CAIXA).copy(
            labelWidthMm = 65f,
            labelHeightMm = 38f,
            marginMm = 8f,
            orientation = LabelOrientation.LANDSCAPE,
        )
        store.updateConfig(ajustado)

        // Nova leitura da sessão simula a tela ser fechada e aberta pelo mesmo ponto de entrada.
        assertThat(store.config.value).isEqualTo(ajustado)
        assertThat(store.config.value.labelWidthMm).isWithin(0.01f).of(65f)
        assertThat(store.config.value.marginMm).isWithin(0.01f).of(8f)
        assertThat(store.config.value.orientation).isEqualTo(LabelOrientation.LANDSCAPE)

        // Nenhum ficheiro novo nem preferência alterada.
        assertThat(arquivosDeDados(contexto)).isEqualTo(antes)
    }

    @Test
    public fun selecaoDaTelaChegaIntactaAPreviaEPodeSerReaberta() {
        val store = LabelSessionStore()
        store.reset()
        val ids = listOf(
            "00000000-0000-4000-8000-000000000001",
            "00000000-0000-4000-8000-000000000002",
        )
        val copias = mapOf(ids[0] to 3, ids[1] to 1)

        store.rememberSelection(ids, copias)

        assertThat(store.selectionIds).isEqualTo(ids)
        assertThat(store.copiesById).isEqualTo(copias)
        // A prévia lê a seleção e a configuração da sessão sem perder nada ao recriar.
        val estado = LabelsUiState(
            available = ids.map { id ->
                br.com.diecastcollector.domain.label.LabelItem(
                    type = br.com.diecastcollector.domain.label.LabelType.EXEMPLAR,
                    entityId = id,
                    code = "HW-${id.takeLast(6)}",
                    name = "Porsche",
                )
            },
            selectedIds = store.selectionIds,
            copiesById = store.copiesById,
            config = store.config.value,
        )
        assertThat(estado.totalLabels).isEqualTo(4)
        assertThat(estado.hasSelection).isTrue()
    }

    @Test
    public fun reiniciarSessaoNaoDeixaResiduo() {
        val store = LabelSessionStore()
        store.updateConfig(LabelTemplates.configFor(LabelTemplates.ESTANTE).copy(marginMm = 12f))
        store.rememberSelection(listOf("id-1"), mapOf("id-1" to 2))

        store.reset()

        assertThat(store.config.value).isEqualTo(LabelTemplates.configFor())
        assertThat(store.selectionIds).isEmpty()
        assertThat(store.copiesById).isEmpty()
    }
}
