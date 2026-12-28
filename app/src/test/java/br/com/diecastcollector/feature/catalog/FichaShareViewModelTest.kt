package br.com.diecastcollector.feature.catalog

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.R
import br.com.diecastcollector.data.ficha.FichaRenderer
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarFicha
import br.com.diecastcollector.domain.model.FichaContent
import br.com.diecastcollector.domain.model.FichaField
import br.com.diecastcollector.domain.model.FichaFormat
import br.com.diecastcollector.domain.model.FichaPhoto
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.repository.FichaRepository
import br.com.diecastcollector.navigation.RouteArgs
import br.com.diecastcollector.ui.UiMessage
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.CountDownLatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Estado e geração da ficha do exemplar (spec 037, T012/T022).
 *
 * O repositório e o renderer são dublês; o cache é o real do Robolectric para provar a
 * limpeza de `cacheDir/fichas`. O renderer falso devolve o conteúdo confirmado em texto,
 * então a ausência de valores desligados é conferida no próprio recorte e nos bytes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class FichaShareViewModelTest {

    private companion object {
        const val EXEMPLAR_ID = "11111111-1111-1111-1111-111111111111"
    }

    private val dispatcher = UnconfinedTestDispatcher()
    private val context: Context = RuntimeEnvironment.getApplication()
    private val clock: Clock = Clock.fixed(Instant.parse("2026-12-20T14:30:00Z"), ZoneOffset.UTC)
    private val repository = FakeFichaRepository()
    private val renderer = FakeFichaRenderer()
    private val fichasDir: File get() = File(context.cacheDir, "fichas")

    @Before
    public fun setUp() {
        Dispatchers.setMain(dispatcher)
        fichasDir.deleteRecursively()
    }

    @After
    public fun tearDown() {
        fichasDir.deleteRecursively()
        Dispatchers.resetMain()
    }

    private fun viewModel(): FichaShareViewModel = FichaShareViewModel(
        savedStateHandle = SavedStateHandle(mapOf(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)),
        repository = repository,
        context = context,
        renderer = renderer,
        clock = clock,
    )

    private fun fullFicha(): ExemplarFicha = ExemplarFicha(
        exemplarId = EXEMPLAR_ID,
        internalCode = "HW-0001",
        condition = Condition.LOOSE,
        manufacturerName = "Hot Wheels",
        modelName = "Twin Mill",
        variantName = "Azul",
        releaseYear = 2020,
        seriesName = "Mainline",
        seriesNumber = "12",
        collectionNumber = "3",
        locationPath = "Estante › Prateleira 2",
        notes = "Caixa original com desgaste",
        acquisitionDate = IsoDate(LocalDate.of(2026, 5, 10)),
        purchaseTotal = MoneyCents(12345),
        estimatedValue = MoneyCents(20000),
        estimatedDate = IsoDate(LocalDate.of(2026, 11, 1)),
        estimatedSource = "Colecionador",
        photos = listOf(FichaPhoto("p1", PhotoAngle.FRONT, "photos/p1.jpg", isPrimary = true)),
        negotiationOpen = true,
    )

    private fun waitFor(timeoutMs: Long = 3000, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate()) {
            if (System.currentTimeMillis() > deadline) error("Estado esperado não ocorreu a tempo.")
            Thread.sleep(5)
        }
    }

    @Test
    public fun `abrir carrega a ficha e marca a folha aberta`(): Unit = runTest {
        repository.ficha = fullFicha()
        val model = viewModel()

        model.open()

        waitFor { !model.state.value.loading && model.state.value.ficha != null }
        assertThat(model.state.value.open).isTrue()
        assertThat(model.state.value.ficha?.internalCode).isEqualTo("HW-0001")
        assertThat(model.state.value.options).isEqualTo(br.com.diecastcollector.domain.model.FichaOptions())
        assertThat(model.state.value.availableFields).containsExactlyElementsIn(FichaField.entries)
    }

    @Test
    public fun `gerar no padrao PDF emite arquivo pdf e conteudo sem opcionais`(): Unit = runTest {
        repository.ficha = fullFicha()
        val model = viewModel()
        model.open()
        waitFor { model.state.value.ficha != null }

        model.generate()
        waitFor { model.state.value.shareEvent != null }
        val event = model.state.value.shareEvent!!
        assertThat(event.file.displayName).isEqualTo("ficha-HW-0001.pdf")
        assertThat(event.file.mimeType).isEqualTo("application/pdf")
        assertThat(event.file.file.isFile).isTrue()
        val content = renderer.content!!
        assertThat(content.locationPath).isNull()
        assertThat(content.notes).isNull()
        assertThat(content.acquisitionDate).isNull()
        assertThat(content.purchaseTotal).isNull()
        assertThat(content.estimatedValue).isNull()
        val bytes = event.file.file.readText()
        assertThat(bytes).doesNotContain("Estante")
        assertThat(bytes).doesNotContain("Caixa original")
        assertThat(bytes).doesNotContain("123,45")
        assertThat(bytes).doesNotContain("200,00")
    }

    @Test
    public fun `escolher imagem emite png com mime image png`(): Unit = runTest {
        repository.ficha = fullFicha()
        val model = viewModel()
        model.open()
        waitFor { model.state.value.ficha != null }

        model.selectFormat(FichaFormat.IMAGE)
        model.generate()

        waitFor { model.state.value.shareEvent != null }
        val event = model.state.value.shareEvent!!
        assertThat(event.file.displayName).isEqualTo("ficha-HW-0001.png")
        assertThat(event.file.mimeType).isEqualTo("image/png")
        assertThat(renderer.format).isEqualTo(FichaFormat.IMAGE)
    }

    @Test
    public fun `fechar descarta a folha limpa o cache e nao emite evento`(): Unit = runTest {
        repository.ficha = fullFicha()
        val model = viewModel()
        model.open()
        waitFor { model.state.value.ficha != null }
        model.generate()
        waitFor { model.state.value.shareEvent != null }
        model.onShareHandled()
        assertThat(fichasDir.listFiles()?.isNotEmpty()).isTrue()

        model.onDismiss()

        assertThat(model.state.value.open).isFalse()
        assertThat(model.state.value.shareEvent).isNull()
        assertThat(fichasDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    public fun `dois toques em gerar nao emitem dois eventos`(): Unit = runTest {
        repository.ficha = fullFicha()
        val model = viewModel()
        model.open()
        waitFor { model.state.value.ficha != null }

        val gate = CountDownLatch(1)
        renderer.gate = gate
        model.generate()
        model.generate()
        model.generate()
        gate.countDown()

        waitFor { model.state.value.shareEvent != null }
        waitFor { !model.state.value.generating }
        assertThat(renderer.calls).isEqualTo(1)
    }

    @Test
    public fun `falha de leitura mostra erro e nao abre com dados`(): Unit = runTest {
        repository.ficha = null
        val model = viewModel()

        model.open()

        waitFor { model.state.value.error != null }
        assertThat(model.state.value.open).isTrue()
        assertThat(model.state.value.ficha).isNull()
        assertThat(model.state.value.error).isEqualTo(UiMessage(R.string.ficha_error_load))
        assertThat(model.state.value.errorKind).isEqualTo(FichaShareErrorKind.LOAD)
    }

    @Test
    public fun `falha de geracao mostra erro nao emite evento e permite tentar de novo`(): Unit = runTest {
        repository.ficha = fullFicha()
        renderer.failNext = true
        val model = viewModel()
        model.open()
        waitFor { model.state.value.ficha != null }

        model.generate()

        waitFor { model.state.value.error != null }
        assertThat(model.state.value.error?.resId).isEqualTo(R.string.ficha_error_generate)
        assertThat(model.state.value.shareEvent).isNull()
        assertThat(model.state.value.generating).isFalse()
        assertThat(model.state.value.errorKind).isEqualTo(FichaShareErrorKind.GENERATE)

        model.retry()

        waitFor { model.state.value.shareEvent != null }
        assertThat(model.state.value.error).isNull()
        assertThat(model.state.value.shareEvent?.file?.file?.isFile).isTrue()
    }

    @Test
    public fun `campos disponiveis so aparecem quando ha dado`(): Unit = runTest {
        repository.ficha = ExemplarFicha(
            exemplarId = EXEMPLAR_ID,
            internalCode = "HW-0002",
            condition = Condition.SEALED,
            manufacturerName = "Hot Wheels",
            modelName = "Bone Shaker",
            notes = "   ",
        )
        val model = viewModel()
        model.open()
        waitFor { model.state.value.ficha != null }

        assertThat(model.state.value.availableFields).isEmpty()

        model.toggleField(FichaField.NOTES)
        assertThat(model.state.value.options.enabledFields).isEmpty()
    }

    @Test
    public fun `toggle ignorado para indisponivel e fechar reabre no padrao seguro`(): Unit = runTest {
        repository.ficha = fullFicha()
        val model = viewModel()
        model.open()
        waitFor { model.state.value.ficha != null }

        model.toggleField(FichaField.NOTES)
        model.selectFormat(FichaFormat.IMAGE)
        assertThat(model.state.value.options.enabledFields).containsExactly(FichaField.NOTES)
        assertThat(model.state.value.options.format).isEqualTo(FichaFormat.IMAGE)

        model.close()
        model.open()

        waitFor { model.state.value.ficha != null }
        assertThat(model.state.value.options.format).isEqualTo(FichaFormat.PDF)
        assertThat(model.state.value.options.enabledFields).isEmpty()
    }

    @Test
    public fun `gerar com opcionais ligados inclui valores e estimativa com data e fonte`(): Unit = runTest {
        repository.ficha = fullFicha()
        val model = viewModel()
        model.open()
        waitFor { model.state.value.ficha != null }

        model.toggleField(FichaField.PURCHASE_PRICE)
        model.toggleField(FichaField.ESTIMATED_VALUE)
        model.generate()

        waitFor { model.state.value.shareEvent != null }
        val content = renderer.content!!
        assertThat(content.purchaseTotal).isEqualTo(MoneyCents(12345))
        assertThat(content.estimatedValue).isEqualTo(MoneyCents(20000))
        assertThat(content.estimatedDate).isEqualTo(IsoDate(LocalDate.of(2026, 11, 1)))
        assertThat(content.estimatedSource).isEqualTo("Colecionador")
        assertThat(content.locationPath).isNull()
        val bytes = renderer.lastBytes?.toString(Charsets.ISO_8859_1).orEmpty()
        assertThat(bytes).contains("12345")
        assertThat(bytes).contains("20000")
        assertThat(bytes).contains("2026-11-01")
        assertThat(bytes).contains("Colecionador")
        assertThat(bytes).doesNotContain("Estante")
    }
}

private class FakeFichaRepository : FichaRepository {
    var ficha: ExemplarFicha? = null
    override suspend fun load(exemplarId: String): ExemplarFicha? = ficha
}

private class FakeFichaRenderer : FichaRenderer {
    var content: FichaContent? = null
    var format: FichaFormat? = null
    var lastBytes: ByteArray? = null
    var calls: Int = 0
    var failNext: Boolean = false

    /** Trava a renderização até o teste liberar, para manter a geração em andamento. */
    var gate: CountDownLatch? = null

    override fun render(
        content: FichaContent,
        format: FichaFormat,
        photoLoader: (String) -> ByteArray?,
    ): ByteArray {
        gate?.await()
        calls++
        if (failNext) {
            failNext = false
            throw IllegalStateException("falha simulada")
        }
        this.content = content
        this.format = format
        val text = buildString {
            append("CODE=").append(content.internalCode).append('\n')
            content.locationPath?.let { append("LOC=").append(it).append('\n') }
            content.notes?.let { append("NOTES=").append(it).append('\n') }
            content.acquisitionDate?.let { append("ACQ=").append(it.toIsoString()).append('\n') }
            content.purchaseTotal?.let { append("BUY=").append(it.cents).append('\n') }
            content.estimatedValue?.let { append("EST=").append(it.cents).append('\n') }
            content.estimatedDate?.let { append("ESTDATE=").append(it.toIsoString()).append('\n') }
            content.estimatedSource?.let { append("ESTSRC=").append(it).append('\n') }
        }
        val bytes = text.toByteArray(Charsets.ISO_8859_1)
        lastBytes = bytes
        return bytes
    }
}
