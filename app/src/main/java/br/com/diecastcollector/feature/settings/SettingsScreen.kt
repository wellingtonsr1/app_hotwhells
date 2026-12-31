package br.com.diecastcollector.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.SelectionRadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.PhotoIntegrity
import br.com.diecastcollector.data.diagnostics.ExportFailure
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.ui.theme.ThemeMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Ajustes (T132, T133, T120).
 *
 * Só entram aqui opções que já existem de verdade. Importação e relatórios dependem do
 * restante da US10 e não aparecem como item desabilitado sem explicação.
 *
 * O lembrete de backup segue o mesmo formato das demais opções — título e uma linha de
 * situação — e abre os detalhes (último backup, intervalo e atalho) ao toque.
 */
@Composable
public fun SettingsRoute(
    onAbout: () -> Unit,
    onPrivacy: () -> Unit,
    onLocations: () -> Unit,
    onBackup: () -> Unit,
    onDataControl: () -> Unit,
    onReports: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
    onHelp: () -> Unit = {},
    onDiagnostics: () -> Unit = {},
    onRarityTypes: () -> Unit = {},
    onReceipts: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val reminder by viewModel.reminder.collectAsState()
    val appearance by viewModel.appearance.collectAsState()
    val appearanceWriteFailed by viewModel.appearanceWriteFailed.collectAsState()
    val diagnostics by viewModel.diagnostics.collectAsState()
    val photoIntegrity by viewModel.photoIntegrity.collectAsState()
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(DIAGNOSTICS_EXPORT_MIME),
    ) { uri -> uri?.let(viewModel::exportDiagnostics) }
    SettingsScreen(
        onHelp = onHelp,
        onAbout = onAbout,
        onPrivacy = onPrivacy,
        onLocations = onLocations,
        onBackup = onBackup,
        onDataControl = onDataControl,
        onDiagnostics = onDiagnostics,
        onRarityTypes = onRarityTypes,
        onReceipts = onReceipts,
        onReports = onReports,
        onImport = onImport,
        modifier = modifier,
        reminder = reminder,
        onIntervalChange = viewModel::setIntervalDays,
        appearance = appearance,
        onAppearanceChange = viewModel::setAppearance,
        appearanceWriteFailed = appearanceWriteFailed,
        diagnostics = diagnostics,
        photoIntegrity = photoIntegrity,
        onExportDiagnostics = { exportLauncher.launch(diagnosticsExportFileName()) },
    )
}

@Composable
public fun SettingsScreen(
    onAbout: () -> Unit,
    onPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
    onHelp: () -> Unit = {},
    onLocations: () -> Unit = {},
    onBackup: () -> Unit = {},
    onDataControl: () -> Unit = {},
    onDiagnostics: () -> Unit = {},
    onRarityTypes: () -> Unit = {},
    onReceipts: () -> Unit = {},
    onReports: () -> Unit = {},
    onImport: () -> Unit = {},
    reminder: BackupReminder? = null,
    onIntervalChange: (Int) -> Unit = {},
    appearance: ThemeMode = ThemeMode.SYSTEM,
    onAppearanceChange: (ThemeMode) -> Unit = {},
    appearanceWriteFailed: Boolean = false,
    diagnostics: DiagnosticsUiState = DiagnosticsUiState(),
    photoIntegrity: PhotoIntegrity = PhotoIntegrity(),
    onExportDiagnostics: () -> Unit = {},
    now: Instant = Instant.now(),
) {
    var showReminder by remember { mutableStateOf(false) }

    Scaffold(modifier = modifier.fillMaxSize()) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Título na mesma largura de leitura do corpo (720 dp), centralizado.
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                    )
                    HelpTopBarAction()
                }
            }
            // T369: os 8 cartões param de esticar em E e a coluna rola dentro da altura
            // disponível.
            FormColumn(
                modifier = Modifier.weight(1f),
                scrollable = true,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
        // Spec 006, FR-402: seção dentro de Ajustes, sem rota nova. Fica na mesma
        // FormColumn das demais opções, herdando o limite de 720 dp e a rolagem (Spec 005).
        // Spec 018, FR-011: Aparência fica isolada no topo, com o mesmo cabeçalho de grupo
        // das outras seções; o cartão em si se chama «Esquema de cores».
        SettingsSectionHeader(
            title = stringResource(R.string.settings_appearance),
            icon = Icons.Filled.Palette,
            accent = GroupAccent.APPEARANCE,
        )
        AppearanceSection(
            appearance = appearance,
            onAppearanceChange = onAppearanceChange,
            writeFailed = appearanceWriteFailed,
        )

        // Spec 018, FR-002/FR-003: grupo Dados e backup, nesta ordem.
        SettingsSectionHeader(
            title = stringResource(R.string.settings_group_data_backup),
            icon = Icons.Filled.Storage,
            accent = GroupAccent.DATA,
        )
        SettingsGroupCard {
            SettingsRow(
                title = stringResource(R.string.settings_backup),
                subtitle = stringResource(R.string.settings_backup_subtitle),
                icon = Icons.Filled.Archive,
                onClick = onBackup,
            )
            if (reminder != null) {
                val overdue = reminder.isOverdue(now)
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_backup_reminder),
                    subtitle = reminderSummary(reminder, overdue),
                    icon = Icons.Filled.Notifications,
                    subtitleColor = if (overdue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    // Abre um diálogo, não uma tela: sem chevron de navegação.
                    showChevron = false,
                    onClick = { showReminder = true },
                )
            }
            SettingsDivider()
            SettingsRow(
                title = stringResource(R.string.receipt_preferences_title),
                subtitle = stringResource(R.string.receipt_preferences_subtitle),
                icon = Icons.Filled.MenuBook,
                onClick = onReceipts,
                modifier = Modifier.testTag(br.com.diecastcollector.feature.receipts.ReceiptTags.SETTINGS),
            )
            SettingsDivider()
            SettingsRow(
                title = stringResource(R.string.settings_data_control),
                subtitle = stringResource(R.string.settings_data_control_subtitle),
                icon = Icons.Filled.Storage,
                onClick = onDataControl,
            )
            SettingsDivider()
            SettingsRow(
                title = stringResource(R.string.rarity_types_title),
                subtitle = stringResource(R.string.rarity_types_subtitle),
                icon = Icons.Filled.Star,
                onClick = onRarityTypes,
            )
        }
        // Spec 017, FR-004 / spec 018, FR-012: avisos condicionais depois dos três
        // cartões e antes do texto informativo. Intervalo 0 suprime o aviso.
        reminder?.let { current ->
            BackupWarningCard(
                reminder = current,
                onCreateBackup = onBackup,
                now = now,
            )
        }
        PhotoMissingCard(
            integrity = photoIntegrity,
            onRestoreBackup = onBackup,
        )
        // Spec 018, FR-004/FR-005: texto informativo integral, não interativo, como fecho
        // do grupo Dados e backup.
        Text(
            text = stringResource(R.string.backup_promise_shared),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Spec 018, FR-006: grupo Organização da coleção.
        SettingsSectionHeader(
            title = stringResource(R.string.settings_group_collection),
            icon = Icons.Filled.Folder,
            accent = GroupAccent.COLLECTION,
        )
        SettingsGroupCard {
            SettingsRow(
                title = stringResource(R.string.locations_open),
                subtitle = stringResource(R.string.locations_open_subtitle),
                icon = Icons.Filled.Place,
                onClick = onLocations,
            )
        }

        // Spec 018, FR-007: Importar planilha antes de Relatórios.
        SettingsSectionHeader(
            title = stringResource(R.string.settings_group_import_reports),
            icon = Icons.Filled.UploadFile,
            accent = GroupAccent.IMPORT,
        )
        SettingsGroupCard {
            SettingsRow(
                title = stringResource(R.string.import_open),
                subtitle = stringResource(R.string.import_open_subtitle),
                icon = Icons.Filled.UploadFile,
                onClick = onImport,
            )
            SettingsDivider()
            SettingsRow(
                title = stringResource(R.string.reports_open),
                subtitle = stringResource(R.string.reports_open_subtitle),
                icon = Icons.Filled.BarChart,
                onClick = onReports,
            )
        }

        // Diagnóstico em seção própria (Ferramentas e suporte), antes de Ajuda, privacidade
        // e informações, que mantém apenas as três linhas de navegação.
        SettingsSectionHeader(
            title = stringResource(R.string.settings_group_tools_support),
            icon = Icons.Filled.Build,
            accent = GroupAccent.TOOLS,
        )
        SettingsGroupCard {
            DiagnosticsSection(
                state = diagnostics,
                onExport = onExportDiagnostics,
                onOpen = onDiagnostics,
            )
        }

        // Spec 018, FR-008/FR-011: Ajuda e Manual → Política de privacidade → Sobre o app.
        SettingsSectionHeader(
            title = stringResource(R.string.settings_group_help_privacy),
            icon = Icons.Filled.Info,
            accent = GroupAccent.HELP,
        )
        SettingsGroupCard {
            // Spec 012, FR-1001: a central de ajuda é uma opção de Ajustes, não uma sexta
            // aba (D-01). Mesma forma das demais linhas, com alvo de 48 dp.
            SettingsRow(
                title = stringResource(R.string.help_entry_title),
                subtitle = stringResource(R.string.help_entry_subtitle),
                icon = Icons.Filled.MenuBook,
                onClick = onHelp,
            )
            SettingsDivider()
            SettingsRow(
                title = stringResource(R.string.settings_privacy),
                subtitle = stringResource(R.string.settings_privacy_subtitle),
                icon = Icons.Filled.Security,
                onClick = onPrivacy,
            )
            SettingsDivider()
            SettingsRow(
                title = stringResource(R.string.settings_about),
                subtitle = stringResource(R.string.settings_about_subtitle),
                icon = Icons.Filled.Info,
                onClick = onAbout,
            )
        }
        }
    }
    }

    if (showReminder && reminder != null) {
        AlertDialog(
            onDismissRequest = { showReminder = false },
            title = { Text(stringResource(R.string.settings_backup_reminder)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = reminder.lastBackupAt?.let { last ->
                            stringResource(
                                R.string.settings_backup_reminder_last,
                                REMINDER_DATE.format(last),
                            )
                        } ?: stringResource(R.string.settings_backup_reminder_never),
                    )
                    if (reminder.isOverdue(now)) {
                        Text(
                            text = reminder.daysSinceLast(now)?.let { days ->
                                pluralStringResource(
                                    R.plurals.settings_backup_reminder_overdue,
                                    days.toInt(),
                                    days,
                                )
                            } ?: stringResource(R.string.settings_backup_reminder_overdue_never),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_backup_reminder_choose),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    BackupReminder.INTERVAL_OPTIONS.forEach { days ->
                        TextButton(
                            onClick = {
                                onIntervalChange(days)
                                showReminder = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (days == 0) {
                                    stringResource(R.string.settings_backup_reminder_off)
                                } else {
                                    pluralStringResource(
                                        R.plurals.settings_backup_reminder_every,
                                        days,
                                        days,
                                    )
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReminder = false
                        onBackup()
                    },
                ) {
                    Text(stringResource(R.string.settings_backup_now))
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminder = false }) {
                    Text(stringResource(R.string.settings_backup_reminder_close))
                }
            },
        )
    }
}

/**
 * Seção **Diagnóstico** (Spec 015, US2).
 *
 * O arquivo é técnico e limitado; a tela informa o que ele contém e nunca mostra caminho
 * ou URI do destino. O botão tem alvo de 48 dp e o estado de exportação é textual.
 */
@Composable
private fun DiagnosticsSection(
    state: DiagnosticsUiState,
    onExport: () -> Unit,
    onOpen: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.BugReport,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    text = stringResource(R.string.settings_diagnostics_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = stringResource(R.string.settings_diagnostics_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = diagnosticsStatus(state),
                style = MaterialTheme.typography.bodyMedium,
            )
            AppActionButton(
                label = stringResource(R.string.diagnostics_open),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onOpen,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            )
            AppActionButton(
                label = if (state.exporting) {
                    stringResource(R.string.settings_diagnostics_exporting)
                } else {
                    stringResource(R.string.settings_diagnostics_export)
                },
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onExport,
                enabled = !state.exporting,
                loading = state.exporting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            )
            diagnosticsMessage(state)?.let { message ->
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (message.isError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    // O resultado da exportação surge depois da ação; como região viva, o
                    // leitor de tela o anuncia sem exigir que o usuário volte ao cartão (T062).
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
    }
}

private data class DiagnosticsMessage(val text: String, val isError: Boolean)

@Composable
private fun diagnosticsStatus(state: DiagnosticsUiState): String {
    val summary = state.summary
    if (summary.eventCount == 0) return stringResource(R.string.settings_diagnostics_empty)
    val count = pluralStringResource(
        R.plurals.settings_diagnostics_events,
        summary.eventCount,
        summary.eventCount,
    )
    val oldest = summary.oldestTimestamp?.let { DIAGNOSTICS_DATE.format(it) }
        ?: stringResource(R.string.settings_diagnostics_no_date)
    return stringResource(R.string.settings_diagnostics_status, count, oldest)
}

@Composable
private fun diagnosticsMessage(state: DiagnosticsUiState): DiagnosticsMessage? =
    when (val result = state.result) {
        null -> null
        is DiagnosticsExportUiResult.Success -> DiagnosticsMessage(
            text = stringResource(
                R.string.settings_diagnostics_success,
                pluralStringResource(
                    R.plurals.settings_diagnostics_events,
                    result.eventCount,
                    result.eventCount,
                ),
                (result.bytes / 1024).coerceAtLeast(1),
            ),
            isError = false,
        )

        DiagnosticsExportUiResult.Empty -> DiagnosticsMessage(
            text = stringResource(R.string.settings_diagnostics_empty_export),
            isError = false,
        )

        is DiagnosticsExportUiResult.Failure -> DiagnosticsMessage(
            text = when {
                // O documento criado pelo SAF não pôde ser removido (FR-3042/C10).
                result.leftoverPossible ->
                    stringResource(R.string.settings_diagnostics_failure_write_empty)
                result.reason == ExportFailure.OPEN_FAILED ->
                    stringResource(R.string.settings_diagnostics_failure_open)
                else -> stringResource(R.string.settings_diagnostics_failure_write)
            },
            isError = true,
        )
    }

/**
 * Seção **Aparência** (Spec 006, FR-401–FR-403, FR-424, FR-425).
 *
 * Seleção única com [RadioButton]: a marca não depende só de cor e o grupo é anunciado
 * como seleção única pelo leitor de tela. Cada linha inteira é tocável e tem no mínimo
 * 48 dp de altura, mesmo com fonte ampliada.
 */
@Composable
private fun AppearanceSection(
    appearance: ThemeMode,
    onAppearanceChange: (ThemeMode) -> Unit,
    writeFailed: Boolean,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_appearance_color_scheme),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.settings_appearance_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { mode ->
                    val selected = appearance == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onAppearanceChange(mode) },
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SelectionRadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(mode.labelRes()),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
            if (writeFailed) {
                Text(
                    text = stringResource(R.string.settings_appearance_write_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_appearance_system
    ThemeMode.LIGHT -> R.string.settings_appearance_light
    ThemeMode.DARK -> R.string.settings_appearance_dark
}

/** Uma linha, como as outras opções: intervalo + situação. */
@Composable
private fun reminderSummary(reminder: BackupReminder, overdue: Boolean): String {
    if (!reminder.enabled) return stringResource(R.string.settings_backup_reminder_off)
    val interval = pluralStringResource(
        R.plurals.settings_backup_reminder_every,
        reminder.intervalDays,
        reminder.intervalDays,
    )
    val status = when {
        reminder.lastBackupAt == null -> stringResource(R.string.settings_backup_reminder_status_none)
        overdue -> stringResource(R.string.settings_backup_reminder_status_overdue)
        else -> stringResource(R.string.settings_backup_reminder_status_ok)
    }
    return "$interval · $status"
}

/** Identidade visual de cada grupo; as cores mudam com o tema para manter contraste. */
private enum class GroupAccent(val light: Long, val dark: Long) {
    APPEARANCE(0xFF9C2D5B, 0xFFF0B6CC),
    DATA(0xFF006874, 0xFF56D4E6),
    COLLECTION(0xFF2E6B30, 0xFF7BD389),
    IMPORT(0xFF7A5900, 0xFFFFC857),
    TOOLS(0xFF3D6470, 0xFF8CD7E8),
    HELP(0xFF5B3F9E, 0xFFC0AAFF),
}

@Composable
private fun GroupAccent.color(): Color {
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return Color(if (darkTheme) dark else light)
}

/**
 * Cabeçalho de grupo da tela Ajustes (spec 018, FR-009).
 *
 * Ícone e texto usam o acento do grupo; o texto é anunciado como cabeçalho pelo leitor de
 * tela e o conjunto não é clicável. As cores do claro foram escolhidas para ficar acima de
 * 4,5:1 sobre o fundo.
 */
@Composable
private fun SettingsSectionHeader(title: String, icon: ImageVector, accent: GroupAccent) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent.color(),
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = accent.color(),
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** Cartão único do grupo: linhas separadas por divisória, sem cartões soltos. */
@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(content = content)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    showChevron: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor,
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

private val REMINDER_DATE: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())

private val DIAGNOSTICS_DATE: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())
