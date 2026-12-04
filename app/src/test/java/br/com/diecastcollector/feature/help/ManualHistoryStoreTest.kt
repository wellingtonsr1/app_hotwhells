package br.com.diecastcollector.feature.help

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.nio.file.Files
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * «Continuar de onde parei» (T1020, FR-1008, NFR-1008, D-06).
 *
 * DataStore em diretório temporário: o teste prova limite de 5, ordem do mais recente,
 * remoção de duplicata e limpeza, sem tocar no banco nem no backup da coleção.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35]) // org.json é o do Android: sem Robolectric os stubs lançam
public class ManualHistoryStoreTest {

    private val directory: File = Files.createTempDirectory("manual-history").toFile()
    private val scope = CoroutineScope(SupervisorJob())
    private var now: Instant = Instant.parse("2026-12-02T12:00:00Z")

    private fun store(scope: CoroutineScope = this.scope): ManualHistoryStore {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(directory, "manual_history.preferences_pb") },
        )
        return ManualHistoryStore(
            dataStore = dataStore,
            clock = object : Clock() {
                override fun getZone() = ZoneOffset.UTC
                override fun withZone(zone: java.time.ZoneId) = this
                override fun instant(): Instant = now
            },
        )
    }

    @After
    public fun tearDown() {
        scope.cancel()
        directory.deleteRecursively()
    }

    @Test
    public fun `guarda no maximo cinco entradas mais recente primeiro`() = runBlocking {
        val store = store()
        (1..7).forEach { index ->
            now = now.plusSeconds(60)
            store.recordRead("topic-$index", "Tópico $index")
        }

        val history = store.history()
        assertThat(history).hasSize(ManualHistoryStore.LIMIT)
        assertThat(history.map { it.topicId })
            .containsExactly("topic-7", "topic-6", "topic-5", "topic-4", "topic-3").inOrder()
    }

    @Test
    public fun `reler nao duplica e sobe ao topo`() = runBlocking {
        val store = store()
        store.recordRead("a", "A")
        store.recordRead("b", "B")
        store.recordRead("a", "A")

        assertThat(store.history().map { it.topicId }).containsExactly("a", "b").inOrder()
    }

    @Test
    public fun `limpar esvazia o historico`() = runBlocking {
        val store = store()
        store.recordRead("a", "A")
        store.recordPosition("a", "regras")
        store.clearHistory()

        assertThat(store.history()).isEmpty()
        assertThat(store.lastPosition()).isNull()
    }

    @Test
    public fun `json corrompido vira historico e posicao vazios`(): Unit = runBlocking {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(directory, "manual_history.preferences_pb") },
        )
        dataStore.edit { preferences ->
            preferences[stringPreferencesKey("manual_history")] = "{"
            preferences[stringPreferencesKey("manual_last_position")] = "{"
        }
        val store = ManualHistoryStore(
            dataStore = dataStore,
            clock = object : Clock() {
                override fun getZone() = ZoneOffset.UTC
                override fun withZone(zone: java.time.ZoneId) = this
                override fun instant(): Instant = now
            },
        )

        assertThat(store.history()).isEmpty()
        assertThat(store.lastPosition()).isNull()
        Unit
    }

    @Test
    public fun `posicao guarda secao e preserva lista de cinco`(): Unit = runBlocking {
        val store = store()
        store.recordRead("a", "A")
        store.recordPosition("a", "regras")

        val position = store.lastPosition()
        assertThat(position?.topicId).isEqualTo("a")
        assertThat(position?.sectionId).isEqualTo("regras")
        assertThat(store.history().map { it.topicId }).containsExactly("a")
        Unit
    }

    @Test
    public fun `posicao sem secao e aceita`(): Unit = runBlocking {
        val store = store()
        store.recordPosition("a", null)

        assertThat(store.lastPosition()?.topicId).isEqualTo("a")
        assertThat(store.lastPosition()?.sectionId).isNull()
        Unit
    }

    @Test
    public fun `sobrevive a instancia nova do store`(): Unit = runBlocking {
        // Um arquivo de DataStore só admite um dono por vez (ADR-006): fecha o primeiro
        // escopo antes de abrir o segundo, como acontece ao reabrir o app.
        val firstScope = CoroutineScope(SupervisorJob())
        store(firstScope).recordRead("a", "A")
        // O cancelamento do escopo libera o arquivo de forma assíncrona: espera o Job
        // terminar antes de abrir o segundo DataStore (ADR-006).
        firstScope.coroutineContext[Job]?.cancelAndJoin()

        val reopenedScope = CoroutineScope(SupervisorJob())
        try {
            assertThat(store(reopenedScope).history().map { it.topicId }).containsExactly("a")
        } finally {
            reopenedScope.cancel()
        }
    }
}
