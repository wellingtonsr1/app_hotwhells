package br.com.diecastcollector.data.storage

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.receipt.ReceiptFixture
import br.com.diecastcollector.data.receipt.ReceiptRepositoryImpl
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.model.ReceiptEmitRequest
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptLogo
import br.com.diecastcollector.domain.model.ReceiptPreferences
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T069 — backup e controle de dados com comprovantes (SPEC 040, US6). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptBackupTest {

    private lateinit var context: android.content.Context
    private lateinit var fixture: ReceiptFixture
    private lateinit var backup: FileBackupService

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        fixture = ReceiptFixture(context, databaseName = "receipt-backup-test.db")
        backup = FileBackupService(context, fixture.database, fixture.clock)
        runBlocking {
            fixture.seedCatalog()
            fixture.insertPhoto("e1")
        }
    }

    @After
    public fun tearDown() {
        fixture.close()
    }

    @Test
    public fun `backup inclui tabelas de comprovante, foto congelada e logotipo sem cache`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val logo = ReceiptLogo(byteArrayOf(1, 2, 3), "image/png", 10, 10)
        val result = fixture.repository.emit(
            ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG, logo = logo),
        ).getOrThrow()
        val revision = fixture.repository.getRevision(result.revision.id)!!
        val snapshotPhoto = fixture.database.receiptDao()
            .findSnapshotItems("neg-1").firstNotNullOf { it.photoSnapshotPath }
        val temp = fixture.fileStore.newTempFile("comprovante-temp", "pdf").apply { writeText("temp") }

        val out = ByteArrayOutputStream()
        backup.create(out, "0.1.0 (1)", "Teste")
        temp.delete()
        val entries = zipEntries(out.toByteArray())

        assertThat(entries.keys).containsAtLeast(
            "data/negotiation_snapshot.json",
            "data/negotiation_snapshot_item.json",
            "data/negotiation_receipt.json",
            "data/negotiation_receipt_revision.json",
            snapshotPhoto,
            revision.logoSnapshotPath,
        )
        assertThat(entries.keys.none { it.contains("cacheDir") || it.startsWith("receipts/temp") }).isTrue()
        val manifest = JSONObject(entries.getValue("manifest.json").toString(Charsets.UTF_8))
        val counts = manifest.getJSONObject("counts")
        assertThat(counts.getInt("negotiation_receipt")).isEqualTo(1)
        assertThat(counts.getInt("negotiation_receipt_revision")).isEqualTo(1)
        assertThat(counts.getInt("negotiation_snapshot")).isEqualTo(1)
        assertThat(counts.getInt("negotiation_snapshot_item")).isAtLeast(1)
    }

    @Test
    public fun `referenced image paths reconhece fotos de snapshot e logos`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val logo = ReceiptLogo(byteArrayOf(4, 5), "image/png", 10, 10)
        fixture.repository.emit(ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG, logo = logo))
        val snapshotPhoto = fixture.database.receiptDao()
            .findSnapshotItems("neg-1").firstNotNullOf { it.photoSnapshotPath }
        val logoPath = fixture.repository.getRevisions(
            fixture.repository.getReceiptForNegotiation("neg-1")!!.id,
        ).single().logoSnapshotPath

        val dbFile = File(context.cacheDir, "refs-${System.nanoTime()}.db")
        try {
            fixture.database.openHelper.writableDatabase.execSQL("VACUUM INTO '${dbFile.absolutePath}'")
            val paths = android.database.sqlite.SQLiteDatabase.openDatabase(
                dbFile.absolutePath, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY,
            ).use { db -> br.com.diecastcollector.data.db.ReferencedImagePaths.read(db) }
            assertThat(paths).contains(snapshotPhoto)
            assertThat(paths).contains(logoPath)
        } finally {
            dbFile.delete()
        }
    }

    @Test
    public fun `limpar todos os dados remove comprovantes, arquivos e cache`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val logo = ReceiptLogo(byteArrayOf(1, 2, 3), "image/png", 10, 10)
        fixture.repository.emit(ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG, logo = logo))
        val temp = fixture.fileStore.newTempFile("comprovante-x", "png").apply { writeText("x") }

        fixture.repository.clearAllReceiptData().getOrThrow()

        assertThat(fixture.database.receiptDao().findReceiptForNegotiation("neg-1")).isNull()
        assertThat(fixture.database.receiptDao().findSnapshot("neg-1")).isNull()
        assertThat(temp.exists()).isFalse()
        assertThat(File(context.filesDir, "receipts").exists()).isFalse()
        assertThat(fixture.database.negotiationDao().findById("neg-1")).isNotNull()
        assertThat(fixture.database.exemplarDao().findById("e1")).isNotNull()
    }

    @Test
    public fun `restauracao de backup preserva comprovantes, revisoes, preferencias, logotipo e foto`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val logo = ReceiptLogo(byteArrayOf(1, 2, 3), "image/png", 10, 10)
        val emitted = fixture.repository.emit(
            ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG, logo = logo),
        ).getOrThrow()
        val snapshotPhoto = fixture.database.receiptDao().findSnapshotItems("neg-1")
            .firstNotNullOf { it.photoSnapshotPath }
        val logoPath = fixture.repository.getRevision(emitted.revision.id)!!.logoSnapshotPath!!
        fixture.repository.savePreferences(
            ReceiptPreferences(
                preferredFormat = ReceiptFormat.PNG,
                identity = ReceiptIdentity(displayName = "João", collectionName = "Coleção", alias = "joao"),
                logo = logo,
            ),
        ).getOrThrow()

        val out = ByteArrayOutputStream()
        backup.create(out, "0.1.0 (1)", "Teste")
        val packageFile = File(context.cacheDir, "receipt-backup-restore-${System.nanoTime()}.zip")
        packageFile.writeBytes(out.toByteArray())
        try {
            fixture.repository.clearAllReceiptData().getOrThrow()
            assertThat(fixture.database.receiptDao().findReceiptForNegotiation("neg-1")).isNull()
            assertThat(File(context.filesDir, logoPath).exists()).isFalse()

            val report = backup.restore(packageFile, RestoreMode.REPLACE)

            assertThat(report.resultState).isEqualTo("success")
            assertThat(report.afterCounts["negotiation_receipt"]).isEqualTo(1)
            assertThat(report.afterCounts["negotiation_receipt_revision"]).isEqualTo(1)
            assertThat(report.afterCounts["negotiation_snapshot"]).isEqualTo(1)
            val restored = Room.databaseBuilder(context, AppDatabase::class.java, "receipt-backup-test.db")
                .addCallback(AppDatabase.CALLBACK)
                .allowMainThreadQueries()
                .build()
            try {
                val receipt = restored.receiptDao().findReceiptForNegotiation("neg-1")
                assertThat(receipt).isNotNull()
                assertThat(receipt!!.currentRevision).isEqualTo(1)
                assertThat(restored.receiptDao().findSnapshot("neg-1")).isNotNull()
                val revisions = restored.receiptDao().findRevisions(receipt.id)
                assertThat(revisions).hasSize(1)
                assertThat(revisions.single().logoSnapshotPath).isEqualTo(logoPath)
                val preferences = restored.appSettingDao().findValue(ReceiptRepositoryImpl.PREFERENCES_KEY)
                assertThat(preferences).isNotNull()
                assertThat(preferences).contains("João")
                assertThat(File(context.filesDir, logoPath).exists()).isTrue()
                assertThat(File(context.filesDir, snapshotPhoto).exists()).isTrue()
            } finally {
                restored.close()
            }
        } finally {
            packageFile.delete()
        }
    }

    @Test
    public fun `restauracao com vinculo de comprovante invalido remove so o invalido e avisa`(): Unit = runBlocking {
        fixture.insertNegotiation()
        fixture.repository.emit(
            ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG),
        ).getOrThrow()
        // Simula backup manipulado: apaga a negociação mantendo snapshot/comprovante órfãos.
        val raw = fixture.database.openHelper.writableDatabase
        raw.execSQL("PRAGMA foreign_keys = OFF")
        raw.execSQL("DELETE FROM negotiation WHERE id = 'neg-1'")
        raw.execSQL("PRAGMA foreign_keys = ON")

        val out = ByteArrayOutputStream()
        backup.create(out, "0.1.0 (1)", "Teste")
        val packageFile = File(context.cacheDir, "receipt-backup-invalid-${System.nanoTime()}.zip")
        packageFile.writeBytes(out.toByteArray())
        try {
            val report = backup.restore(packageFile, RestoreMode.REPLACE)

            assertThat(report.warnings.any { it.contains("vínculo de negociação inválido") }).isTrue()
            val restored = Room.databaseBuilder(context, AppDatabase::class.java, "receipt-backup-test.db")
                .addCallback(AppDatabase.CALLBACK)
                .allowMainThreadQueries()
                .build()
            try {
                assertThat(restored.receiptDao().findReceiptForNegotiation("neg-1")).isNull()
                assertThat(restored.receiptDao().findSnapshot("neg-1")).isNull()
                // Dados válidos permanecem.
                assertThat(restored.exemplarDao().findById("e1")).isNotNull()
                assertThat(restored.manufacturerDao().findById("m1")).isNotNull()
            } finally {
                restored.close()
            }
        } finally {
            packageFile.delete()
        }
    }

    private fun zipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val result = mutableMapOf<String, ByteArray>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) result[entry.name] = zip.readBytes()
            }
        }
        return result
    }
}
