package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Resolução da leitura de etiqueta (T034, FR-4006, FR-4007, T13, T14).
 *
 * O texto é validado antes de qualquer consulta. Cada motivo de recusa tem tipo próprio,
 * porque a tela mostra uma mensagem diferente para cada um (§9.5).
 */
public class LabelResolverTest {

    private val exemplarId = "6f1c2c3a-8b7d-4a1e-9f20-3d5b7c9e1a44"
    private val locationId = "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"
    private val archivedId = "1c2d3e4f-5a6b-4c7d-8e9f-0a1b2c3d4e5f"

    private class FakeLookup(
        val exemplares: Map<String, String> = emptyMap(),
        val locales: Map<String, LabelLocationState> = emptyMap(),
    ) : LabelLookup {
        var consultas: Int = 0

        override suspend fun exemplarByCode(code: String): String? {
            consultas++
            return exemplares[code]
        }

        override suspend fun exemplarExists(id: String): Boolean {
            consultas++
            return exemplares.containsValue(id)
        }

        override suspend fun locationById(id: String): LabelLocationState? {
            consultas++
            return locales[id]
        }

        override suspend fun locationByCode(code: String): LabelLocationState? {
            consultas++
            return locales.values.firstOrNull { LabelCode.encode(it.id) == code }
        }
    }

    private val lookup = FakeLookup(
        exemplares = mapOf("HW-000123" to exemplarId),
        locales = mapOf(
            locationId to LabelLocationState(locationId, archived = false),
            archivedId to LabelLocationState(archivedId, archived = true),
        ),
    )
    private val resolver = LabelResolver(lookup)

    @Test
    public fun `qr de exemplar existente abre o exemplar`() = runTest {
        val resultado = resolver.resolve("DCC1:EX:$exemplarId")

        assertThat(resultado).isEqualTo(LabelResolution.Exemplar(exemplarId))
    }

    @Test
    public fun `qr de localizacao existente abre a localizacao`() = runTest {
        val codigo = LabelPayloadCodec.format(LabelType.LOCATION, locationId)

        assertThat(resolver.resolve(codigo)).isEqualTo(LabelResolution.Location(locationId))
    }

    @Test
    public fun `localizacao arquivada devolve a situacao`() = runTest {
        val codigo = LabelPayloadCodec.format(LabelType.LOCATION, archivedId)

        assertThat(resolver.resolve(codigo)).isEqualTo(LabelResolution.LocationArchived(archivedId))
    }

    @Test
    public fun `codigo digitado do exemplar abre o mesmo exemplar`() = runTest {
        assertThat(resolver.resolve("hw-000123")).isEqualTo(LabelResolution.Exemplar(exemplarId))
    }

    @Test
    public fun `codigo digitado da localizacao abre a localizacao`() = runTest {
        val codigo = LabelCode.encode(locationId)

        assertThat(resolver.resolve(codigo.lowercase())).isEqualTo(LabelResolution.Location(locationId))
    }

    @Test
    public fun `texto de outro aplicativo e etiqueta desconhecida sem consulta`() = runTest {
        val resultado = resolver.resolve("https://exemplo.com/qr")

        assertThat(resultado).isEqualTo(LabelResolution.UnknownLabel)
        assertThat(lookup.consultas).isEqualTo(0)
    }

    @Test
    public fun `versao mais nova e recusada sem consulta`() = runTest {
        val resultado = resolver.resolve("DCC9:EX:$exemplarId")

        assertThat(resultado).isEqualTo(LabelResolution.UnsupportedVersion)
        assertThat(lookup.consultas).isEqualTo(0)
    }

    @Test
    public fun `payload malformado e recusado sem consulta`() = runTest {
        assertThat(resolver.resolve("DCC1:XX:$exemplarId")).isEqualTo(LabelResolution.MalformedPayload)
        assertThat(resolver.resolve("DCC1:EX:1234")).isEqualTo(LabelResolution.MalformedPayload)
        assertThat(lookup.consultas).isEqualTo(0)
    }

    @Test
    public fun `codigo curto e invalido`() = runTest {
        assertThat(resolver.resolve("HW-1")).isEqualTo(LabelResolution.InvalidCode)
    }

    @Test
    public fun `registro removido depois da impressao nao e encontrado`() = runTest {
        val removido = "99999999-9999-4999-8999-999999999999"

        assertThat(resolver.resolve("DCC1:EX:$removido")).isEqualTo(LabelResolution.NotFound)
        assertThat(resolver.resolve("DCC1:LC:$removido")).isEqualTo(LabelResolution.NotFound)
        assertThat(resolver.resolve("HW-999999")).isEqualTo(LabelResolution.NotFound)
    }

    @Test
    public fun `texto vazio nao e etiqueta`() = runTest {
        assertThat(resolver.resolve("   ")).isEqualTo(LabelResolution.UnknownLabel)
    }

    @Test
    public fun `leitura nao escreve nada no acervo`() = runTest {
        val antes = lookup.exemplares.toMap()

        resolver.resolve("DCC1:EX:$exemplarId")
        resolver.resolve(LabelCode.encode(locationId))

        assertThat(lookup.exemplares).isEqualTo(antes)
    }
}
