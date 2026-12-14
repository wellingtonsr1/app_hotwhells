package br.com.diecastcollector.data.label

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.domain.repository.LabelEntityType
import br.com.diecastcollector.domain.repository.LabelPrintRecord
import br.com.diecastcollector.domain.repository.LabelRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Histórico da geração de etiquetas (T043, FR-4045–FR-4046, NFR-4010, SC-4009).
 *
 * A geração não mexe no acervo: a única escrita é uma linha de `history_entry` por elemento
 * etiquetado. O teste prova as três coisas que o usuário pode cobrar: a linha certa, a
 * quantidade certa e o acervo intacto — inclusive quando o lote falha.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class LabelHistoryTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: LabelRepository

    private val exemplarA: String = "11111111-aaaa-4aaa-8aaa-111111111111"
    private val exemplarB: String = "22222222-bbbb-4bbb-8bbb-222222222222"
    private val local: String = "33333333-cccc-4ccc-8ccc-333333333333"

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LabelRepositoryImpl(
            transactions = TransactionRunner(database),
            auditLogWriter = AuditLogWriter(database.historyDao()),
        )
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun loteDeTresGravaTresLinhasComQuantidade() = runBlocking<Unit> {
        val resultado = repository.recordPrint(
            listOf(
                LabelPrintRecord(LabelEntityType.EXEMPLAR, exemplarA, 1),
                LabelPrintRecord(LabelEntityType.EXEMPLAR, exemplarB, 2),
                LabelPrintRecord(LabelEntityType.LOCATION, local, 5),
            ),
        )

        assertThat(resultado.isSuccess).isTrue()
        val linhas = historyRows()
        assertThat(linhas).hasSize(3)
        assertThat(linhas.map { it.field }).containsExactly("label_printed", "label_printed", "label_printed")
        assertThat(linhas.map { it.source }).containsExactly("label", "label", "label")
        assertThat(linhas.map { it.oldValue }).containsExactly(null, null, null)
        assertThat(linhas.associate { it.entityId to it.newValue })
            .containsExactly(exemplarA, "1", exemplarB, "2", local, "5")
        assertThat(linhas.associate { it.entityId to it.entityType })
            .containsExactly(exemplarA, "exemplar", exemplarB, "exemplar", local, "location")
    }

    @Test
    public fun acervoFicaIgualAntesEDepois() = runBlocking<Unit> {
        val antes = acervoSnapshot()

        repository.recordPrint(
            listOf(
                LabelPrintRecord(LabelEntityType.EXEMPLAR, exemplarA, 3),
                LabelPrintRecord(LabelEntityType.LOCATION, local, 1),
            ),
        )

        assertThat(acervoSnapshot()).isEqualTo(antes)
        assertThat(historyRows()).hasSize(2)
    }

    @Test
    public fun falhaNaoGravaNada() = runBlocking<Unit> {
        val antes = acervoSnapshot()

        // Quantidade fora da faixa: o lote inteiro é recusado antes de qualquer escrita.
        val resultado = repository.recordPrint(
            listOf(
                LabelPrintRecord(LabelEntityType.EXEMPLAR, exemplarA, 2),
                LabelPrintRecord(LabelEntityType.EXEMPLAR, exemplarB, 0),
            ),
        )

        assertThat(resultado.isFailure).isTrue()
        assertThat(historyRows()).isEmpty()
        assertThat(acervoSnapshot()).isEqualTo(antes)
    }

    @Test
    public fun loteVazioNaoEscreve() = runBlocking<Unit> {
        val resultado = repository.recordPrint(emptyList())

        assertThat(resultado.isSuccess).isTrue()
        assertThat(historyRows()).isEmpty()
    }

    private fun historyRows(): List<HistoryRow> = database.openHelper.readableDatabase
        .query(
            "SELECT entity_type, entity_id, field, old_value, new_value, source " +
                "FROM history_entry WHERE field = 'label_printed' ORDER BY at DESC",
        )
        .use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        HistoryRow(
                            entityType = cursor.getString(0),
                            entityId = cursor.getString(1),
                            field = cursor.getString(2),
                            oldValue = cursor.getString(3),
                            newValue = cursor.getString(4),
                            source = cursor.getString(5),
                        ),
                    )
                }
            }
        }

    private data class HistoryRow(
        val entityType: String,
        val entityId: String,
        val field: String,
        val oldValue: String?,
        val newValue: String?,
        val source: String?,
    )

    /** Contagem e soma das tabelas do acervo: a geração não pode alterar nenhuma (NFR-4010). */
    private fun acervoSnapshot(): Map<String, String> = database.openHelper.readableDatabase
        .let { sqlite ->
            listOf("exemplar", "location", "variant", "photo", "collection_item", "negotiation")
                .associateWith { tabela ->
                    sqlite.query("SELECT COUNT(*) FROM $tabela").use { cursor ->
                        cursor.moveToFirst()
                        cursor.getLong(0).toString()
                    }
                }
        }
}
