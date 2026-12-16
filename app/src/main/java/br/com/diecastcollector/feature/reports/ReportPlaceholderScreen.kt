package br.com.diecastcollector.feature.reports

import androidx.compose.runtime.Composable

/**
 * Tela mínima dos relatórios na fundação (T005).
 *
 * Garante rota, `SubscreenTopBar` com ajuda e estado padrão; cada fase seguinte troca o
 * conteúdo pela tela real do relatório (T012, T016, T021, T025, T029, T033).
 */
@Composable
internal fun ReportPlaceholderScreen(
    title: String,
    onBack: () -> Unit,
) {
    ReportScreenScaffold(title = title, onBack = onBack) {
        ReportStateMessage(state = ReportScreenState.Empty)
    }
}
