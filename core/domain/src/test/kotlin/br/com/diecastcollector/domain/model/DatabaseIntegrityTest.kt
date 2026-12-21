package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Classificação pura da verificação de integridade (Spec 033, FR-007, Q3). */
class DatabaseIntegrityTest {

    @Test
    fun `verificacao obrigatoria nao concluida nunca marca integro`() {
        listOf(
            classify(completed = false),
            classify(completed = false, structuralOk = false),
            classify(completed = false, foreignKeyViolations = 4, schemaVersionMatch = false),
            classify(completed = false, missingPhotos = 9, orphanPhotos = 2),
        ).forEach { state ->
            assertThat(state).isEqualTo(IntegrityState.NOT_COMPLETED)
        }
    }

    @Test
    fun `erro estrutural reprova a verificacao`() {
        assertThat(classify(structuralOk = false)).isEqualTo(IntegrityState.FAILED)
    }

    @Test
    fun `chave estrangeira violada reprova a verificacao`() {
        assertThat(classify(foreignKeyViolations = 1)).isEqualTo(IntegrityState.FAILED)
    }

    @Test
    fun `versao do esquema diferente reprova a verificacao`() {
        assertThat(classify(schemaVersionMatch = false)).isEqualTo(IntegrityState.FAILED)
    }

    @Test
    fun `estrutura obrigatoria ausente reprova a verificacao`() {
        assertThat(classify(requiredStructuresPresent = false)).isEqualTo(IntegrityState.FAILED)
    }

    @Test
    fun `banco integro com fotos ausentes ou orfas gera atencao`() {
        assertThat(classify(missingPhotos = 2)).isEqualTo(IntegrityState.ATTENTION)
        assertThat(classify(orphanPhotos = 3)).isEqualTo(IntegrityState.ATTENTION)
        assertThat(classify(missingPhotos = 1, orphanPhotos = 1)).isEqualTo(IntegrityState.ATTENTION)
    }

    @Test
    fun `falha obrigatoria prevalece sobre fotos ausentes`() {
        assertThat(classify(foreignKeyViolations = 1, missingPhotos = 5))
            .isEqualTo(IntegrityState.FAILED)
        assertThat(classify(structuralOk = false, orphanPhotos = 5))
            .isEqualTo(IntegrityState.FAILED)
    }

    @Test
    fun `tudo aprovado e sem fotos pendentes fica integro`() {
        assertThat(classify()).isEqualTo(IntegrityState.INTACT)
    }

    @Test
    fun `resultado carrega contagem de problemas e itens verificados`() {
        val integrity = DatabaseIntegrity(
            state = IntegrityState.FAILED,
            schemaVersion = 5,
            expectedSchemaVersion = 5,
            issueCount = 2,
            violationCount = 1,
            missingPhotos = 1,
            orphanPhotos = 0,
            items = listOf(
                IntegrityCheckItem(IntegrityCheckKind.FOREIGN_KEYS, passed = false, detail = "1"),
                IntegrityCheckItem(IntegrityCheckKind.PHOTOS, passed = false, detail = "ausentes=1"),
            ),
            issues = listOf(
                IntegrityIssue(IntegrityCheckKind.FOREIGN_KEYS, "violacoes=1"),
                IntegrityIssue(IntegrityCheckKind.PHOTOS, "fotos ausentes=1"),
            ),
        )

        assertThat(integrity.issueCount).isEqualTo(2)
        assertThat(integrity.items).hasSize(2)
        assertThat(integrity.items.first { it.kind == IntegrityCheckKind.FOREIGN_KEYS }.passed).isFalse()
        assertThat(integrity.issues.map { it.message }).containsExactly(
            "violacoes=1",
            "fotos ausentes=1",
        )
    }

    @Test
    fun `valor padrao do resultado nao afirma integridade`() {
        val empty = DatabaseIntegrity(state = IntegrityState.INTACT)

        assertThat(empty.issueCount).isEqualTo(0)
        assertThat(empty.items).isEmpty()
        assertThat(empty.issues).isEmpty()
    }

    private fun classify(
        completed: Boolean = true,
        structuralOk: Boolean = true,
        foreignKeyViolations: Int = 0,
        schemaVersionMatch: Boolean = true,
        requiredStructuresPresent: Boolean = true,
        missingPhotos: Int = 0,
        orphanPhotos: Int = 0,
    ): IntegrityState = IntegrityRules.classify(
        completed = completed,
        structuralOk = structuralOk,
        foreignKeyViolations = foreignKeyViolations,
        schemaVersionMatch = schemaVersionMatch,
        requiredStructuresPresent = requiredStructuresPresent,
        missingPhotos = missingPhotos,
        orphanPhotos = orphanPhotos,
    )
}
