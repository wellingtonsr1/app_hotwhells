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

/** Última posição de leitura: capítulo e, quando houver, seção (FR-2025–FR-2028). */
public data class StoredReadingPosition(
    public val topicId: String,
    public val sectionId: String?,
    public val updatedAt: Instant,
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

    public suspend fun lastPosition(): StoredReadingPosition? {
        val raw = dataStore.data.map { it[POSITION_KEY] }.first()
        return decodePosition(raw)
    }

    /** Grava a posição sem tocar na lista de cinco; ambas vivem na mesma transação. */
    public suspend fun recordPosition(topicId: String, sectionId: String?) {
        if (topicId.isBlank()) return
        dataStore.edit { preferences ->
            preferences[POSITION_KEY] = encodePosition(
                StoredReadingPosition(topicId, sectionId, clock.instant()),
            )
        }
    }

    public suspend fun clearHistory() {
        dataStore.edit { preferences ->
            preferences.remove(KEY)
            preferences.remove(POSITION_KEY)
        }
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

    private fun decodePosition(raw: String?): StoredReadingPosition? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val item = JSONObject(raw)
            val topicId = item.optString("topicId").takeIf { it.isNotBlank() }
                ?: return@runCatching null
            StoredReadingPosition(
                topicId = topicId,
                sectionId = if (item.isNull("sectionId")) {
                    null
                } else {
                    item.optString("sectionId").takeIf { it.isNotBlank() }
                },
                updatedAt = runCatching { Instant.parse(item.getString("updatedAt")) }
                    .getOrDefault(Instant.EPOCH),
            )
        }.getOrNull()
    }

    private fun encodePosition(position: StoredReadingPosition): String = JSONObject()
        .put("topicId", position.topicId)
        .put("sectionId", position.sectionId ?: JSONObject.NULL)
        .put("updatedAt", position.updatedAt.toString())
        .toString()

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
        private val POSITION_KEY = stringPreferencesKey("manual_last_position")
    }
}
