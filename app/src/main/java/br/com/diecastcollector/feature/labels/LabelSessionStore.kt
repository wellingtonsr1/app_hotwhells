package br.com.diecastcollector.feature.labels

import br.com.diecastcollector.domain.label.LabelSheetConfig
import br.com.diecastcollector.domain.label.LabelTemplates
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Sessão da geração de etiquetas, só em memória (T026, D9, P-01-A, FR-4026).
 *
 * Guarda a configuração para ela sobreviver a sair da tela e voltar: ajustar tamanho, abrir
 * o detalhe de um exemplar e voltar não perde o ajuste. Nada vai para ficheiro, DataStore,
 * preferências ou tabela; quando o processo termina, a sessão termina.
 *
 * Guarda também a última seleção para a tela de prévia, que é outra rota e por isso outro
 * `SavedStateHandle`. A seleção continua a viver no `SavedStateHandle` da tela de seleção.
 */
@Singleton
public class LabelSessionStore @Inject constructor() {

    private val _config = MutableStateFlow(LabelTemplates.configFor())

    public val config: StateFlow<LabelSheetConfig> = _config.asStateFlow()

    public var selectionIds: List<String> = emptyList()
        private set

    public var copiesById: Map<String, Int> = emptyMap()
        private set

    public fun updateConfig(config: LabelSheetConfig) {
        _config.value = config
    }

    public fun rememberSelection(ids: List<String>, copies: Map<String, Int>) {
        selectionIds = ids
        copiesById = copies
    }

    public fun reset() {
        _config.value = LabelTemplates.configFor()
        selectionIds = emptyList()
        copiesById = emptyMap()
    }
}
