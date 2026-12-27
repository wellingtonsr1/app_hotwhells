package br.com.diecastcollector.data.storage

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.BrandEntity
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.db.entity.WishlistItemEntity
import br.com.diecastcollector.domain.backup.BackupCheckStatus
import br.com.diecastcollector.domain.backup.BackupException
import br.com.diecastcollector.domain.backup.BackupFailure
import br.com.diecastcollector.domain.backup.RestoreMode
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.security.MessageDigest
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.json.JSONArray
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pacote de backup (T108/T110, FR-140–FR-145) no banco real.
 *
 * Cobre o que o usuário arrisca perder: o manifesto declara contagens e hash conferíveis,
 * um byte alterado é recusado **sem gravar nada**, e a restauração devolve banco e fotos
 * exatamente como estavam.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class BackupServiceTest {

    @get:Rule
    public val temp: TemporaryFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var service: FileBackupService
    private val imagePath = "images/e1/front.jpg"

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(DB_NAME)
        context.filesDir.resolve("images").deleteRecursively()

        database = openDatabase()
        service = FileBackupService(
            context = context,
            database = database,
            clock = Clock.fixed(Instant.parse("2026-11-19T12:00:00Z"), ZoneOffset.UTC),
        )

        runBlocking { seed() }
        writeImage(ORIGINAL_IMAGE)
    }

    @After
    public fun tearDown() {
        runCatching { database.close() }
        context.deleteDatabase(DB_NAME)
        context.filesDir.resolve("images").deleteRecursively()
        context.cacheDir.listFiles { file -> file.name.startsWith("backup-") }
            ?.forEach { it.deleteRecursively() }
    }

    @Test
    public fun pacoteTrazManifestoFotosEContagens() = runBlocking {
        val packageFile = createPackage()

        val entries = entryNames(packageFile)
        assertThat(entries).containsAtLeast(
            "manifest.json",
            "README.txt",
            "data/diecast.db",
            imagePath,
            "data/exemplar.json",
            "CSV/exemplar.csv",
        )

        val manifest = JSONObject(readEntry(packageFile, "manifest.json").toString(Charsets.UTF_8))
        assertThat(manifest.getInt("format_version")).isEqualTo(1)
        assertThat(manifest.getInt("schema_version")).isEqualTo(AppDatabase.VERSION)
        assertThat(manifest.getString("app_version")).isEqualTo("0.1.0 (1)")
        assertThat(manifest.getJSONObject("counts").getInt("exemplar")).isEqualTo(1)
        assertThat(manifest.getJSONObject("counts").getInt("photo")).isEqualTo(1)
        assertThat(manifest.getJSONObject("counts").getInt("images")).isEqualTo(1)
        val declaredPaths = (0 until manifest.getJSONArray("files").length()).map { index ->
            manifest.getJSONArray("files").getJSONObject(index).getString("path")
        }
        assertThat(declaredPaths).containsAtLeast(
            "README.txt",
            "data/diecast.db",
            imagePath,
            "data/exemplar.json",
            "CSV/exemplar.csv",
        )
        assertThat(manifest.getInt("missing_images")).isEqualTo(0)

        // Exportação aberta: o mesmo conteúdo, legível sem o aplicativo (FR-142).
        val exemplarRows = JSONArray(
            readEntry(packageFile, "data/exemplar.json").toString(Charsets.UTF_8),
        )
        assertThat(exemplarRows.length()).isEqualTo(1)
        assertThat(exemplarRows.getJSONObject(0).getString("internal_code"))
            .isEqualTo("HW-0001")
        assertThat(exemplarRows.getJSONObject(0).isNull("location_id")).isTrue()

        val exemplarCsv = readEntry(packageFile, "CSV/exemplar.csv")
            .toString(Charsets.UTF_8)
            .trim()
            .lines()
        assertThat(exemplarCsv.first()).contains("internal_code")
        assertThat(exemplarCsv[1]).contains("HW-0001")

        val validated = service.inspect(packageFile)
        assertThat(validated.summary.imageCount).isEqualTo(1)
        assertThat(validated.summary.counts["variant"]).isEqualTo(1)
        assertThat(validated.summary.createdAt).isEqualTo(Instant.parse("2026-11-19T12:00:00Z"))
    }

    @Test
    public fun fotoAlteradaRecusaRestauracaoSemTocarNosDados() = runBlocking {
        val packageFile = createPackage()
        val tampered = temp.newFile("tampered.zip")
        rewrite(packageFile, tampered) { name, bytes ->
            if (name == imagePath) "corrompida".toByteArray() else bytes
        }

        val failure = runCatching { service.inspect(tampered) }.exceptionOrNull()

        assertThat(failure).isInstanceOf(BackupException::class.java)
        assertThat((failure as BackupException).failure).isEqualTo(BackupFailure.SIZE_MISMATCH)
        // Nada foi restaurado: o banco em memória continua com a linha semeada.
        assertThat(database.exemplarDao().countAll()).isEqualTo(1)
    }

    @Test
    public fun manifestoDeVersaoMaisNovaERecusado() = runBlocking {
        val packageFile = createPackage()
        val newer = temp.newFile("newer.zip")
        rewrite(packageFile, newer) { name, bytes ->
            if (name != "manifest.json") {
                bytes
            } else {
                JSONObject(bytes.toString(Charsets.UTF_8))
                    .put("schema_version", 99)
                    .toString()
                    .toByteArray()
            }
        }

        val failure = runCatching { service.inspect(newer) }.exceptionOrNull()

        assertThat((failure as BackupException).failure).isEqualTo(BackupFailure.NEWER_SCHEMA)
    }

    /**
     * Pacote criado antes das raridades (schema 4): não traz as cinco tabelas novas nem as
     * contagens delas no manifesto. A conferência só olha as tabelas que o pacote tem, e a
     * migração do Room cria as demais ao abrir o banco restaurado.
     */
    @Test
    public fun pacoteAnteriorSemAsTabelasDeRaridadeEAceito() = runBlocking {
        val packageFile = createPackage()

        val oldDbFile = temp.newFile("antigo.db")
        oldDbFile.writeBytes(readEntry(packageFile, "data/diecast.db"))
        SQLiteDatabase.openDatabase(oldDbFile.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.execSQL("PRAGMA foreign_keys=OFF")
            RARITY_TABLES.forEach { table ->
                db.execSQL("DROP TABLE IF EXISTS \"$table\"")
            }
            db.version = 4
        }
        val oldDb = oldDbFile.readBytes()

        val withOldDb = temp.newFile("banco-antigo.zip")
        rewrite(packageFile, withOldDb) { name, bytes ->
            if (name == "data/diecast.db") oldDb else bytes
        }
        val old = temp.newFile("antigo.zip")
        rewrite(withOldDb, old) { name, bytes ->
            if (name != "manifest.json") {
                bytes
            } else {
                val manifest = JSONObject(bytes.toString(Charsets.UTF_8)).put("schema_version", 4)
                val counts = manifest.getJSONObject("counts")
                RARITY_TABLES.forEach { counts.remove(it) }
                val files = manifest.getJSONArray("files")
                for (index in 0 until files.length()) {
                    val item = files.getJSONObject(index)
                    if (item.getString("path") == "data/diecast.db") {
                        item.put("bytes", oldDb.size.toLong())
                        item.put("sha256", sha256Of(oldDb))
                    }
                }
                manifest.toString().toByteArray()
            }
        }

        val validated = service.inspect(old)
        assertThat(validated.summary.schemaVersion).isEqualTo(4)
        assertThat(validated.summary.counts).doesNotContainKey("rarity_type")

        // Mesclar um pacote antigo não pode falhar por falta das tabelas novas.
        val oldReport = service.restore(old, RestoreMode.MERGE)
        assertThat(oldReport.backupSchemaVersion).isEqualTo(4)
        assertThat(oldReport.appSchemaVersion).isEqualTo(AppDatabase.VERSION)
        assertThat(oldReport.mode).isEqualTo(RestoreMode.MERGE)
        assertThat(database.exemplarDao().countAll()).isEqualTo(1)
    }

    @Test
    public fun mesclarJuntaOsDoisLadosSemSobrescrever() = runBlocking {
        val packageFile = createPackage()

        // Depois do backup o usuário apagou o exemplar original e cadastrou outro.
        database.photoDao().delete("p1")
        database.exemplarDao().deleteById("e1")
        database.exemplarDao().insert(
            ExemplarEntity(
                id = "e2",
                variantId = "v1",
                internalCode = "HW-0002",
                condition = "LOOSE",
                packagingCondition = null,
                locationId = null,
                status = "OWNED",
                notes = null,
                rowVersion = 0,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        context.filesDir.resolve("images").deleteRecursively()

        val report = service.restore(packageFile, RestoreMode.MERGE)

        // Os dois lados continuam lá: nada foi apagado nem sobrescrito.
        assertThat(database.exemplarDao().countAll()).isEqualTo(2)
        assertThat(database.exemplarDao().findById("e2")?.internalCode).isEqualTo("HW-0002")
        assertThat(database.exemplarDao().findById("e1")?.internalCode).isEqualTo("HW-0001")
        assertThat(database.photoDao().findById("p1")?.path).isEqualTo(imagePath)
        assertThat(context.filesDir.resolve(imagePath).readBytes()).isEqualTo(ORIGINAL_IMAGE)
        assertThat(report.afterCounts["exemplar"]).isEqualTo(2)

        // Fabricante com o mesmo nome é reaproveitado, não duplicado.
        val manufacturers = database.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM manufacturer")
            .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        assertThat(manufacturers).isEqualTo(1)

        val decisions = database.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM history_entry WHERE source = 'restore:merge'")
            .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        assertThat(decisions).isAtLeast(1)
    }

    @Test
    public fun mesclagemReemiteConsultaAbertaSemReiniciar() = runBlocking {
        val packageFile = createPackage()

        // A tela de coleção está aberta e já recebeu o estado atual (um exemplar).
        database.photoDao().delete("p1")
        database.exemplarDao().deleteById("e1")
        val emissions = Channel<List<ExemplarEntity>>(Channel.UNLIMITED)
        val collector = launch(Dispatchers.IO) {
            database.exemplarDao().observeOwned().collect { emissions.send(it) }
        }
        val initial = withTimeout(5_000) { emissions.receive() }
        assertThat(initial).isEmpty()
        // Deixa o observer do Room terminar de se registrar após a primeira emissão.
        delay(200)

        service.restore(packageFile, RestoreMode.MERGE)

        // Sem fechar/abrir o banco: a transação pelo Room faz o Room reconsultar.
        var merged: List<ExemplarEntity>? = null
        withTimeout(5_000) {
            while (merged == null) {
                val next = emissions.receive()
                if (next.any { it.internalCode == "HW-0001" }) merged = next
            }
        }
        assertThat(merged).hasSize(1)
        collector.cancel()
    }

    @Test
    public fun mesclarDuasVezesNaoDuplicaItens() = runBlocking {
        val packageFile = createPackage()

        database.photoDao().delete("p1")
        database.exemplarDao().deleteById("e1")

        service.restore(packageFile, RestoreMode.MERGE)
        service.restore(packageFile, RestoreMode.MERGE)

        // O código interno já existente é mantido; a segunda mesclagem não insere de novo.
        assertThat(database.exemplarDao().countAll()).isEqualTo(1)
        assertThat(database.photoDao().countByExemplar("e1")).isEqualTo(1)
    }

    @Test
    public fun restauracaoDevolveBancoEFotos() = runBlocking {
        val packageFile = createPackage()

        // Depois do backup o usuário mexe em tudo: apaga foto e exemplar, e troca a imagem.
        database.photoDao().delete("p1")
        database.exemplarDao().deleteById("e1")
        writeImage(NEW_IMAGE)

        val report = service.restore(packageFile)

        val restored = openDatabase()
        try {
            assertThat(restored.exemplarDao().countAll()).isEqualTo(1)
            assertThat(restored.manufacturerDao().findById("m1")?.name).isEqualTo("Hot Wheels")
            assertThat(restored.photoDao().findById("p1")?.path).isEqualTo(imagePath)
            assertThat(context.filesDir.resolve(imagePath).readBytes()).isEqualTo(ORIGINAL_IMAGE)
        } finally {
            restored.close()
        }
        assertThat(report.afterCounts["exemplar"]).isEqualTo(1)

        // Cópias de segurança do estado anterior ficam ao lado, para recuperação manual.
        val images = context.filesDir.resolve("images")
        assertThat(images.exists()).isTrue()
        assertThat(startsWithRestoreCopy(context.filesDir)).isTrue()
    }

    /**
     * Edição não destrutiva (FR-214, FR-225): o pacote precisa levar **as duas** imagens,
     * senão a restauração devolve um app sem a foto original.
     */
    @Test
    public fun pacoteIncluiOriginalEDerivadaDaFotoEditada() = runBlocking {
        val originalPath = "images/e1/front-original.jpg"
        val originalFile = context.filesDir.resolve(originalPath)
        originalFile.parentFile?.mkdirs()
        originalFile.writeBytes(ORIGINAL_IMAGE)
        database.openHelper.writableDatabase.execSQL(
            "UPDATE photo SET original_path = ? WHERE id = 'p1'",
            arrayOf(originalPath),
        )

        val packageFile = createPackage()
        val entries = entryNames(packageFile)
        val manifest = JSONObject(readEntry(packageFile, "manifest.json").toString(Charsets.UTF_8))

        assertThat(entries).containsAtLeast(imagePath, originalPath)
        assertThat(manifest.getJSONObject("counts").getInt("images")).isEqualTo(2)
        assertThat(manifest.getInt("missing_images")).isEqualTo(0)
    }

    /**
     * Foto da lista de desejos: ela não passa pela tabela `photo` e vive em
     * `wishlist_item.photo_path`. Sem essa coluna no pacote, restaurar devolvia o desejo
     * apontando para um arquivo ausente e a tela caía no ícone genérico.
     */
    @Test
    public fun pacoteIncluiFotoDoDesejoERestauracaoAMantem() = runBlocking {
        val wishPath = "images/wish-w1/front.jpg"
        context.filesDir.resolve(wishPath).apply {
            parentFile?.mkdirs()
            writeBytes(ORIGINAL_IMAGE)
        }
        database.wishlistDao().insert(
            WishlistItemEntity(
                id = "w1",
                modelId = null,
                variantId = null,
                freeText = "Pack Let's Race",
                maxPriceCents = 6000,
                foundPriceCents = null,
                store = null,
                referenceUrl = null,
                notes = null,
                photoPath = wishPath,
                convertedExemplarId = null,
                createdAt = 0,
                updatedAt = 0,
            ),
        )

        val packageFile = createPackage()
        val manifest = JSONObject(readEntry(packageFile, "manifest.json").toString(Charsets.UTF_8))

        assertThat(entryNames(packageFile)).contains(wishPath)
        // A foto do exemplar (p1) + a do desejo.
        assertThat(manifest.getJSONObject("counts").getInt("images")).isEqualTo(2)
        assertThat(manifest.getInt("missing_images")).isEqualTo(0)

        // Depois do backup, o usuário apaga o desejo e a foto, e restaura.
        database.openHelper.writableDatabase.execSQL("DELETE FROM wishlist_item WHERE id = 'w1'")
        context.filesDir.resolve(wishPath).delete()

        service.restore(packageFile)

        val restored = openDatabase()
        try {
            assertThat(restored.wishlistDao().findById("w1")?.photoPath).isEqualTo(wishPath)
        } finally {
            restored.close()
        }
        assertThat(context.filesDir.resolve(wishPath).readBytes()).isEqualTo(ORIGINAL_IMAGE)
    }

    // ---- Spec 033, T020: validação de backup ----

    @Test
    public fun backupValidoTrazValidacaoCompleta() = runBlocking<Unit> {
        val output = java.io.ByteArrayOutputStream()
        val summary = service.create(output, "0.1.0 (1)", "Teste")
        val validation = summary.validation

        assertThat(validation).isNotNull()
        assertThat(validation!!.validated).isTrue()
        assertThat(validation.items.map { it.check }).containsExactly(
            "FORMAT",
            "SCHEMA",
            "STRUCTURE",
            "DATABASE",
            "FOREIGN_KEYS",
            "COUNTS",
            "PHOTOS",
        ).inOrder()
        assertThat(validation.items.all { it.status == BackupCheckStatus.OK }).isTrue()
        assertThat(validation.warningCount).isEqualTo(0)
        // O destino só recebe o pacote já validado.
        assertThat(output.toByteArray().take(2)).containsExactly(
            'P'.code.toByte(),
            'K'.code.toByte(),
        ).inOrder()
    }

    @Test
    public fun contagemDivergenteNoManifestoEhRecusada() = runBlocking<Unit> {
        val packageFile = createPackage()
        val tampered = temp.newFile("contagem.zip")
        rewrite(packageFile, tampered) { name, bytes ->
            if (name != "manifest.json") {
                bytes
            } else {
                val manifest = JSONObject(bytes.toString(Charsets.UTF_8))
                manifest.getJSONObject("counts").put("exemplar", 99)
                manifest.toString().toByteArray()
            }
        }

        val failure = runCatching { service.inspect(tampered) }.exceptionOrNull()

        assertThat(failure).isInstanceOf(BackupException::class.java)
        assertThat((failure as BackupException).failure).isEqualTo(BackupFailure.COUNT_MISMATCH)
    }

    @Test
    public fun arquivoObrigatorioAusenteNoPacoteEhRecusado() = runBlocking<Unit> {
        val packageFile = createPackage()
        val missingEntry = temp.newFile("sem-entrada.zip")
        ZipOutputStream(missingEntry.outputStream()).use { output ->
            ZipInputStream(packageFile.inputStream()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory || entry.name == imagePath) continue
                    output.putNextEntry(ZipEntry(entry.name))
                    output.write(zip.readBytes())
                    output.closeEntry()
                }
            }
        }

        val failure = runCatching { service.inspect(missingEntry) }.exceptionOrNull()

        assertThat(failure).isInstanceOf(BackupException::class.java)
        assertThat((failure as BackupException).failure).isEqualTo(BackupFailure.MISSING_FILE)
    }

    @Test
    public fun fotoComMesmoTamanhoEHashDivergenteEhRecusada() = runBlocking<Unit> {
        val packageFile = createPackage()
        val tampered = temp.newFile("hash.zip")
        rewrite(packageFile, tampered) { name, bytes ->
            if (name == imagePath) {
                bytes.copyOf().also { it[0] = (it[0] + 1).toByte() }
            } else {
                bytes
            }
        }

        val failure = runCatching { service.inspect(tampered) }.exceptionOrNull()

        assertThat((failure as BackupException).failure).isEqualTo(BackupFailure.CHECKSUM_MISMATCH)
    }

    @Test
    public fun fotoAusenteNaOrigemGeraAvisoSemInvalidarOBackup() = runBlocking<Unit> {
        context.filesDir.resolve(imagePath).delete()

        val summary = service.create(java.io.ByteArrayOutputStream(), "0.1.0 (1)", "Teste")
        val validation = summary.validation!!

        assertThat(summary.missingImages).isEqualTo(1)
        assertThat(validation.validated).isTrue()
        assertThat(validation.warningCount).isEqualTo(1)
        val photos = validation.items.first { it.check == "PHOTOS" }
        assertThat(photos.status).isEqualTo(BackupCheckStatus.WARN)
        assertThat(photos.detail).contains("ausentes na origem=1")
    }

    @Test
    public fun falhaDeEscritaNoDestinoPreservaOBackupAnteriorERemoveTemporarios() = runBlocking<Unit> {
        val anterior = createPackage()
        val bytesAntes = anterior.readBytes()
        val falho = object : java.io.OutputStream() {
            override fun write(b: Int) {
                throw java.io.IOException("disco cheio")
            }
        }

        val failure = runCatching {
            service.create(falho, "0.1.0 (1)", "Teste")
        }.exceptionOrNull()

        assertThat(failure).isInstanceOf(BackupException::class.java)
        val backup = failure as BackupException
        assertThat(backup.failure).isEqualTo(BackupFailure.WRITE_FAILED)
        assertThat(backup.preserved).isTrue()
        assertThat(anterior.readBytes()).isEqualTo(bytesAntes)
        val leftovers = context.cacheDir.listFiles { file -> file.name.startsWith("backup-create-") }
        assertThat(leftovers.orEmpty()).isEmpty()
    }

    // ---- Spec 033, T028: relatório da restauração ----

    @Test
    public fun restauracaoReplaceDevolveRelatorioComAntesEDepois() = runBlocking<Unit> {
        val packageFile = createPackage()
        database.photoDao().delete("p1")
        database.exemplarDao().deleteById("e1")
        database.exemplarDao().insert(
            ExemplarEntity(
                id = "e2",
                variantId = "v1",
                internalCode = "HW-0002",
                condition = "LOOSE",
                packagingCondition = null,
                locationId = null,
                status = "OWNED",
                notes = null,
                rowVersion = 0,
                createdAt = 0,
                updatedAt = 0,
            ),
        )

        val report = service.restore(packageFile, RestoreMode.REPLACE)

        assertThat(report.mode).isEqualTo(RestoreMode.REPLACE)
        assertThat(report.backupSchemaVersion).isEqualTo(AppDatabase.VERSION)
        assertThat(report.appSchemaVersion).isEqualTo(AppDatabase.VERSION)
        assertThat(report.beforeCounts["exemplar"]).isEqualTo(1)
        assertThat(report.afterCounts["exemplar"]).isEqualTo(1)
        assertThat(report.restoredPhotos).isEqualTo(1)
        assertThat(report.warningCount).isEqualTo(0)
        assertThat(report.resultState).isEqualTo("success")
        assertThat(report.preserved).isTrue()
        assertThat(report.restoredAt).isEqualTo(Instant.parse("2026-11-19T12:00:00Z"))
    }

    @Test
    public fun mesclagemLeContagensDoBancoVivoEAvisaExemplarIgnorado() = runBlocking<Unit> {
        val packageFile = createPackage()
        database.photoDao().delete("p1")
        database.exemplarDao().deleteById("e1")
        // Código interno igual ao do pacote: a mesclagem mantém o atual e avisa.
        database.exemplarDao().insert(
            ExemplarEntity(
                id = "e2",
                variantId = "v1",
                internalCode = "HW-0001",
                condition = "LOOSE",
                packagingCondition = null,
                locationId = null,
                status = "OWNED",
                notes = null,
                rowVersion = 0,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        database.exemplarDao().insert(
            ExemplarEntity(
                id = "e3",
                variantId = "v1",
                internalCode = "HW-0003",
                condition = "LOOSE",
                packagingCondition = null,
                locationId = null,
                status = "OWNED",
                notes = null,
                rowVersion = 0,
                createdAt = 0,
                updatedAt = 0,
            ),
        )

        val report = service.restore(packageFile, RestoreMode.MERGE)

        assertThat(report.mode).isEqualTo(RestoreMode.MERGE)
        assertThat(report.beforeCounts["exemplar"]).isEqualTo(2)
        // O pacote declara 1 exemplar, mas o estado real depois da mesclagem tem 2.
        assertThat(report.afterCounts["exemplar"]).isEqualTo(2)
        assertThat(report.warningCount).isEqualTo(1)
        assertThat(report.warnings).containsExactly("HW-0001")
        assertThat(report.resultState).isEqualTo("success")
    }

    @Test
    public fun restauracaoComPacoteInvalidoPreservaOsDadosAnteriores() = runBlocking<Unit> {
        val packageFile = createPackage()
        val tampered = temp.newFile("restore-invalido.zip")
        rewrite(packageFile, tampered) { name, bytes ->
            if (name == imagePath) "corrompida".toByteArray() else bytes
        }

        val failure = runCatching {
            service.restore(tampered, RestoreMode.REPLACE)
        }.exceptionOrNull()

        assertThat(failure).isInstanceOf(BackupException::class.java)
        assertThat(database.exemplarDao().countAll()).isEqualTo(1)
        assertThat(database.photoDao().countByExemplar("e1")).isEqualTo(1)
        assertThat(context.filesDir.resolve(imagePath).readBytes()).isEqualTo(ORIGINAL_IMAGE)
    }

    @Test
    public fun cancelamentoDaRestauracaoPropagaECancelaSemApresentarSucesso() = runBlocking<Unit> {
        val packageFile = createPackage()
        val job = launch(kotlinx.coroutines.Dispatchers.Default, start = kotlinx.coroutines.CoroutineStart.LAZY) {
            service.restore(packageFile, RestoreMode.REPLACE)
        }
        job.cancel()
        val thrown = runCatching { job.join() }.exceptionOrNull()

        assertThat(job.isCancelled).isTrue()
        assertThat(thrown).isNull()
        assertThat(database.exemplarDao().countAll()).isEqualTo(1)
        assertThat(database.photoDao().countByExemplar("e1")).isEqualTo(1)
    }

    private fun createPackage(): File {
        val file = temp.newFile("backup.zip")
        file.outputStream().use { output ->
            runBlocking { service.create(output, "0.1.0 (1)", "Teste") }
        }
        return file
    }

    private fun openDatabase(): AppDatabase = Room
        .databaseBuilder(context, AppDatabase::class.java, DB_NAME)
        .addCallback(AppDatabase.CALLBACK)
        .addMigrations(
            AppDatabase.MIGRATION_1_2,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
        )
        .build()

    private suspend fun seed() {
        database.manufacturerDao().insert(
            ManufacturerEntity("m1", "Hot Wheels", "EUA", null, 0, 0),
        )
        database.brandDao().insert(BrandEntity("b1", "m1", "Hot Wheels", null))
        database.carModelDao().insert(
            CarModelEntity(
                id = "cm1",
                manufacturerId = "m1",
                name = "Twin Mill",
                scale = "1:64",
                brandId = "b1",
                realVehicleId = null,
                bodyType = null,
                material = null,
                countryOfManufacture = null,
                notes = null,
                archivedAt = null,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        database.variantDao().insert(
            VariantEntity(
                id = "v1",
                modelId = "cm1",
                fingerprint = "fp-1",
                seriesId = null,
                primaryColorId = null,
                wheelsType = null,
                baseType = null,
                decoration = null,
                releaseYear = 2024,
                collectionNumber = null,
                seriesNumber = null,
                edition = null,
                manufacturerCode = null,
                packagingType = null,
                archivedAt = null,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        database.exemplarDao().insert(
            ExemplarEntity(
                id = "e1",
                variantId = "v1",
                internalCode = "HW-0001",
                condition = "SEALED",
                packagingCondition = null,
                locationId = null,
                status = "OWNED",
                notes = null,
                rowVersion = 0,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        database.photoDao().insert(
            PhotoEntity(
                id = "p1",
                exemplarId = "e1",
                angle = "FRONT",
                path = imagePath,
                checksum = "abc",
                isPrimary = true,
                sortOrder = 0,
                width = 100,
                height = 100,
                bytes = ORIGINAL_IMAGE.size.toLong(),
                capturedAt = 0,
            ),
        )
    }

    private fun writeImage(bytes: ByteArray) {
        val file = context.filesDir.resolve(imagePath)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }

    private fun entryNames(packageFile: File): Set<String> {
        val names = mutableSetOf<String>()
        ZipInputStream(packageFile.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) names += entry.name
            }
        }
        return names
    }

    private fun sha256Of(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    private fun readEntry(packageFile: File, name: String): ByteArray {
        ZipInputStream(packageFile.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == name) return zip.readBytes()
            }
        }
        error("Entrada $name ausente no pacote.")
    }

    private fun rewrite(
        source: File,
        target: File,
        transform: (name: String, bytes: ByteArray) -> ByteArray,
    ) {
        ZipOutputStream(target.outputStream()).use { output ->
            ZipInputStream(source.inputStream()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val bytes = transform(entry.name, zip.readBytes())
                    output.putNextEntry(ZipEntry(entry.name))
                    output.write(bytes)
                    output.closeEntry()
                }
            }
        }
    }

    private fun startsWithRestoreCopy(directory: File): Boolean =
        directory.listFiles()?.any { it.name.startsWith("images.pre-restore-") } == true

    private companion object {
        val RARITY_TABLES = listOf(
            "rarity_classification_photo",
            "rarity_source",
            "rarity_classification",
            "rarity_type_manufacturer",
            "rarity_type",
        )

        const val DB_NAME = "backup-service-test.db"
        val ORIGINAL_IMAGE = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        val NEW_IMAGE = byteArrayOf(9, 9, 9, 9)
    }
}
