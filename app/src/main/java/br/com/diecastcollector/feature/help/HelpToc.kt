package br.com.diecastcollector.feature.help

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R

/** Payload de navegação do sumário, da busca e da FAQ (contrato §2). */
public data class HelpDestination(
    public val topicId: String,
    public val blockId: String? = null,
    public val sectionId: String? = null,
)

/** Tags de teste novas; nenhuma tag existente muda. */
public object HelpTestTags {
    public const val TOC_ACTION: String = "help-toc-action"
    public const val TOC_PANEL: String = "help-toc-panel"
    public const val POSITION: String = "help-position"
    public const val PROGRESS: String = "help-progress"
    public const val HOME: String = "help-bottom-home"
    public const val PREVIOUS: String = "help-bottom-previous"
    public const val NEXT: String = "help-bottom-next"
    public const val CONTINUE_READING: String = "help-continue-reading"
    public fun group(id: String): String = "help-toc-group-$id"
    public fun topic(id: String): String = "help-toc-topic-$id"
    public fun section(topicId: String, sectionId: String): String =
        "help-toc-section-$topicId-$sectionId"
}

/**
 * Itens do sumário na mesma ordem da leitura: grupo → capítulo → seção.
 *
 * As seções só entram na lista quando o capítulo está expandido; o capítulo atual começa
 * expandido e os grupos começam abertos.
 */
internal fun LazyListScope.helpTocItems(
    manifest: ManualManifest,
    expandedGroups: Set<String>,
    expandedTopics: Set<String>,
    currentTopicId: String?,
    currentSectionId: String?,
    onToggleGroup: (String) -> Unit,
    onToggleTopic: (String) -> Unit,
    onOpenTopic: (HelpDestination) -> Unit,
) {
    manifest.groups
        .filter { manifest.topicsOf(it).isNotEmpty() }
        .forEach { group ->
            item(key = "toc-group-${group.id}") {
                TocGroupRow(
                    title = group.title,
                    expanded = group.id in expandedGroups,
                    onToggle = { onToggleGroup(group.id) },
                    testTag = HelpTestTags.group(group.id),
                )
            }
            if (group.id in expandedGroups) {
                manifest.topicsOf(group).forEach { topic ->
                    item(key = "toc-topic-${topic.id}") {
                        TocTopicRow(
                            topic = topic,
                            current = topic.id == currentTopicId,
                            expanded = topic.id in expandedTopics,
                            onToggle = { onToggleTopic(topic.id) },
                            onOpen = {
                                onOpenTopic(HelpDestination(topicId = topic.id))
                            },
                            testTag = HelpTestTags.topic(topic.id),
                        )
                    }
                    if (topic.id in expandedTopics) {
                        topic.sections.forEach { section ->
                            item(key = "toc-section-${topic.id}-${section.id}") {
                                TocSectionRow(
                                    title = section.title,
                                    current = topic.id == currentTopicId &&
                                        section.id == currentSectionId,
                                    onOpen = {
                                        onOpenTopic(
                                            HelpDestination(
                                                topicId = topic.id,
                                                sectionId = section.id,
                                            ),
                                        )
                                    },
                                    testTag = HelpTestTags.section(topic.id, section.id),
                                )
                            }
                        }
                    }
                }
            }
        }
}

@Composable
private fun TocGroupRow(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    val stateText = stringResource(
        if (expanded) R.string.common_expanded else R.string.common_collapsed,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onToggle)
            .testTag(testTag)
            .semantics {
                stateDescription = stateText
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = stringResource(
                if (expanded) R.string.help_collapse else R.string.help_expand,
            ),
        )
    }
}

@Composable
private fun TocTopicRow(
    topic: HelpTopicSummary,
    current: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
            .semantics { selected = current },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${topic.number}. ${topic.title}",
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            // O título é o alvo de toque do capítulo: 48 dp mesmo com uma linha de texto.
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(onClick = onOpen)
                .padding(start = 24.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
        )
        if (topic.sections.isNotEmpty()) {
            IconButton(onClick = onToggle, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.help_collapse else R.string.help_expand,
                    ),
                )
            }
        }
    }
}

@Composable
private fun TocSectionRow(
    title: String,
    current: Boolean,
    onOpen: () -> Unit,
    testTag: String,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onOpen)
            .testTag(testTag)
            .semantics { selected = current }
            .padding(start = 48.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
    )
}

/**
 * Painel/gaveta do sumário. O leitor escolhe como ele aparece; este composable só cuida
 * do conteúdo, fechamento e rolagem própria.
 */
@Composable
internal fun HelpTocPanel(
    manifest: ManualManifest,
    currentTopicId: String?,
    currentSectionId: String?,
    onOpenTopic: (HelpDestination) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allGroups = manifest.groups.map { it.id }.toSet()
    var expandedGroups by rememberSaveable { mutableStateOf(allGroups.toList()) }
    var expandedTopics by rememberSaveable {
        mutableStateOf(listOfNotNull(currentTopicId))
    }

    Surface(
        modifier = modifier
            .widthIn(min = 300.dp, max = 400.dp)
            .fillMaxHeight()
            .testTag(HelpTestTags.TOC_PANEL),
        tonalElevation = 3.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.help_toc_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.help_toc_close),
                    )
                }
            }
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                helpTocItems(
                    manifest = manifest,
                    expandedGroups = expandedGroups.toSet(),
                    expandedTopics = expandedTopics.toSet(),
                    currentTopicId = currentTopicId,
                    currentSectionId = currentSectionId,
                    onToggleGroup = { id ->
                        expandedGroups = if (id in expandedGroups) {
                            expandedGroups - id
                        } else {
                            expandedGroups + id
                        }
                    },
                    onToggleTopic = { id ->
                        expandedTopics = if (id in expandedTopics) {
                            expandedTopics - id
                        } else {
                            expandedTopics + id
                        }
                    },
                    onOpenTopic = { destination ->
                        onOpenTopic(destination)
                        onClose()
                    },
                )
            }
        }
    }
}

/** Cabeçalho auxiliar para listas que precisam de respiro entre o topo e a árvore. */
@Composable
internal fun TocSpacer() {
    Spacer(modifier = Modifier.padding(top = 4.dp))
}

/** Agrupamento usado por testes de modelo sem depender de Compose. */
internal fun tocGroups(manifest: ManualManifest): List<HelpGroup> =
    manifest.groups.filter { manifest.topicsOf(it).isNotEmpty() }
