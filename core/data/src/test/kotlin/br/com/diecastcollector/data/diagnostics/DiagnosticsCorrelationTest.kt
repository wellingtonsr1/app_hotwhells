package br.com.diecastcollector.data.diagnostics

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Test

class DiagnosticsCorrelationTest {

    @Before
    fun setUp() {
        DiagnosticsCorrelation.resetForTest()
    }

    @Test
    fun escopoForneceIdEEhLimpoAoFechar() {
        val scope = DiagnosticsCorrelation.start()
        val id = scope.id
        assertThat(DiagnosticsCorrelation.current()).isEqualTo(id)
        scope.close()
        assertThat(DiagnosticsCorrelation.current()).isNull()
    }

    @Test
    fun propagacaoAtravessaWithContext() = runBlocking {
        DiagnosticsCorrelation.start().use { scope ->
            withContext(scope.context()) {
                assertThat(DiagnosticsCorrelation.current(coroutineContext)).isEqualTo(scope.id)
            }
        }
    }

    @Test
    fun propagacaoAtravessaFlow() = runBlocking {
        DiagnosticsCorrelation.start().use { scope ->
            val seen = withContext(scope.context()) {
                flowOf(1, 2, 3)
                    .map { DiagnosticsCorrelation.current(coroutineContext) }
                    .toList()
            }
            assertThat(seen).containsExactly(scope.id, scope.id, scope.id)
            Unit
        }
    }

    @Test
    fun operacoesConcorrentesNaoSeMisturam() = runBlocking {
        val results = (1..10).map {
            async {
                DiagnosticsCorrelation.start().use { scope ->
                    withContext(scope.context()) {
                        DiagnosticsCorrelation.current(coroutineContext)
                    }
                }
            }
        }.awaitAll()

        assertThat(results.map { it?.value }).containsNoDuplicates()
        assertThat(results).hasSize(10)
    }

    @Test
    fun idsDiferentesPorEscopo() {
        val first = DiagnosticsCorrelation.start()
        val second = DiagnosticsCorrelation.start()
        assertThat(first.id).isNotEqualTo(second.id)
        first.close()
        second.close()
    }
}
