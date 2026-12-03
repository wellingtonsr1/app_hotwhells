package br.com.diecastcollector.feature.help

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import br.com.diecastcollector.di.ManualHistoryDataStore
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/** Último tópico consultado: título e instante do acesso (D-06). */
public data class HistoryEntry(
    public val topicId: String,
    public val title: String,
    public val readAt: Instant,
)

/**
 * «Continuar de onde parei» (T1020, FR-1008, NFR-1008).
 *
 * Preferência local no DataStore próprio `manual_history`: no máximo 5 entradas, mais
 * recente primeiro. Não entra no banco da coleção nem no backup (D-06, FR-1035). JSON
 * corrompido é tratado como histórico vazio — nunca derruba a central.
 */
@Singleton
public class ManualHistoryStore @Inject constructor(
    @ManualHistoryDataStore private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
) {

    public suspend fun history(): List<HistoryEntry> {
        val raw = dataStore.data.map { it[KEY] }.first()
        return decode(raw)
    }

    /** Grava a leitura: tópico repetido sobe ao topo, sem duplicar, e a lista corta em [LIMIT]. */
    public suspend fun recordRead(topicId: String, title: String) {
        val entry = HistoryEntry(topicId, title, clock.instant())
        dataStore.edit { preferences ->
            val current = decode(preferences[KEY])
                .filterNot { it.topicId == topicId }
            preferences[KEY] = encode(listOf(entry) + current)
        }
    }

    public suspend fun clearHistory() {
        dataStore.edit { preferences -> preferences.remove(KEY) }
    }

    private fun decode(raw: String?): List<HistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val topicId = item.optString("topicId").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                HistoryEntry(
                    topicId = topicId,
                    title = item.optString("title"),
                    readAt = runCatching { Instant.parse(item.getString("readAt")) }
                        .getOrDefault(Instant.EPOCH),
                )
            }.take(LIMIT)
        }.getOrElse { emptyList() }
    }

    private fun encode(entries: List<HistoryEntry>): String {
        val array = JSONArray()
        entries.take(LIMIT).forEach { entry ->
            array.put(
                JSONObject()
                    .put("topicId", entry.topicId)
                    .put("title", entry.title)
                    .put("readAt", entry.readAt.toString()),
            )
        }
        return array.toString()
    }

    public companion object {
        public const val LIMIT: Int = 5
        private val KEY = stringPreferencesKey("manual_history")
    }
}
