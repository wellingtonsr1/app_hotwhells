package br.com.diecastcollector.domain.model

import java.time.Instant

/**
 * Resultado da auditoria de fotos (spec 017, FR-007/FR-018).
 *
 * Distingue três coisas que a tela não pode confundir:
 * - `photos`: referências gravadas no banco;
 * - `missing`: referências cujo arquivo não existe mais — foto ausente recuperável pelo
 *   backup manual, nunca "sem foto";
 * - `orphans`: arquivos em `images/` sem referência no banco — informados, nunca apagados
 *   automaticamente (I.6).
 *
 * A auditoria é somente leitura: `checkedAt` registra quando foi feita.
 */
public data class PhotoIntegrity(
    val photos: Int = 0,
    val missing: Int = 0,
    val orphans: Int = 0,
    val checkedAt: Instant? = null,
) {
    /** Todas as referências têm arquivo; órfãos não afetam a completude. */
    public val isComplete: Boolean get() = missing == 0
}
