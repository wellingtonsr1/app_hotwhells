package br.com.diecastcollector.feature.reports

import android.net.Uri
import android.os.Looper
import androidx.room.Room
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.importexport.ReportFormat
import br.com.diecastcollector.data.repository.ReportsRepository
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.io.IOException
import java.io.OutputStream
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Estado da geração do inventário: sucesso, falha, cancelamento do seletor e limpeza do aviso.
 *
 * O aviso precisa chegar à tela em todos os casos — inclusive quando o usuário fecha o seletor
 * de arquivo sem escolher destino.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ReportsViewModelTest {

    private val application get() = RuntimeEnvironment.getApplication()
    private lateinit var database: AppDatabase
    private lateinit var viewModel: ReportsViewModel
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        viewModel = ReportsViewModel(application, ReportsRepository(database))
        tempDir = File(application.cacheDir, "reports-test-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        database.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun cancelarSeletorInformaQueNadaFoiGerado() {
        viewModel.cancel()

        val state = viewModel.state.value
        assertThat(state.cancelled).isTrue()
        assertThat(state.created).isNull()
        assertThat(state.failure).isNull()
        assertThat(state.busy).isFalse()
    }

    @Test
    fun fecharAvisoDeCancelamentoLimpaOEstado() {
        viewModel.cancel()

        viewModel.clearMessage()

        assertThat(viewModel.state.value.cancelled).isFalse()
    }

    @Test
    fun geracaoComSucessoInformaOArquivo() {
        val target = File(tempDir, "inventario.csv")

        viewModel.generate(Uri.fromFile(target), ReportFormat.CSV)
        val state = awaitResult()

        assertThat(state.failure).isNull()
        assertThat(state.created).isNotNull()
        assertThat(state.created?.fileName).endsWith(".csv")
        assertThat(target.isFile).isTrue()
    }

    @Test
    fun falhaAoGravarNoDestinoInformaOErro() {
        val target = Uri.parse("content://br.com.diecastcollector.teste/saida")
        Shadows.shadowOf(application.contentResolver).registerOutputStream(
            target,
            object : OutputStream() {
                override fun write(b: Int) {
                    throw IOException("Disco cheio")
                }
            },
        )
        viewModel.generate(target, ReportFormat.CSV)
        val state = awaitResult()

        assertThat(state.created).isNull()
        assertThat(state.failure).isNotNull()
    }

    private fun awaitResult(): ReportsViewModel.State {
        val deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            val state = viewModel.state.value
            if (!state.busy && (state.created != null || state.failure != null)) return state
            Thread.sleep(20)
        }
        error("Tempo esgotado aguardando o resultado do relatório")
    }
}
