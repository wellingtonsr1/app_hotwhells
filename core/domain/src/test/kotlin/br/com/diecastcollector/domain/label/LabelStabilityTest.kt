package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Test

/**
 * Estabilidade da identidade (T048, FR-4005, T11, T12, SC-4003).
 *
 * Mudar nome, fabricante, série, condição, valor ou localização não altera o payload nem o
 * código. A etiqueta continua a abrir o mesmo registo.
 */
public class LabelStabilityTest {

    private val id = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d"
    private val encoder = QrEncoder { _, _ -> QrMatrix(29, BooleanArray(29 * 29)) }
    private val engine = LabelLayoutEngine(encoder)

    private val original = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = id,
        code = "HW-000123",
        name = "Porsche 911 Carrera",
        manufacturer = "Bburago",
        series = "Race",
        path = "Estante A / Caixa 3",
        itemCount = 3,
        locationTypeName = "CAIXA",
    )

    private val alterado = original.copy(
        name = "Porsche 911 Carrera RS 2.7",
        manufacturer = "Outro Fabricante",
        series = "Outra Série",
        path = "Estante B / Caixa 9",
        itemCount = 99,
        locationTypeName = "SHELF",
    )

    @Test
    public fun `metadados nao alteram payload nem codigo`() {
        assertThat(engine.payloadFor(alterado)).isEqualTo(engine.payloadFor(original))
        assertThat(engine.payloadFor(original)).isEqualTo("DCC1:EX:$id")

        val codigoLocal = LabelCode.encode("0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19")
        assertThat(codigoLocal).isEqualTo(LabelCode.encode("0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"))
        assertThat(codigoLocal).matches("L-[0-9A-HJKMNP-TV-Z]{4}-[0-9A-HJKMNP-TV-Z]{4}")
    }

    @Test
    public fun `etiqueta continua a abrir o mesmo registo depois da mudanca`() = runBlocking {
        val lookup = object : LabelLookup {
            override suspend fun exemplarByCode(code: String): String? =
                if (code == "HW-000123") id else null
            override suspend fun exemplarExists(id: String): Boolean = id == this@LabelStabilityTest.id
            override suspend fun locationById(id: String): LabelLocationState? = null
            override suspend fun locationByCode(code: String): LabelLocationState? = null
        }
        val resolver = LabelResolver(lookup)

        val antes = resolver.resolve(engine.payloadFor(original))
        val depois = resolver.resolve(engine.payloadFor(alterado))

        assertThat(antes).isEqualTo(LabelResolution.Exemplar(id))
        assertThat(depois).isEqualTo(antes)
        assertThat(resolver.resolve(original.code)).isEqualTo(LabelResolution.Exemplar(id))
    }
}
