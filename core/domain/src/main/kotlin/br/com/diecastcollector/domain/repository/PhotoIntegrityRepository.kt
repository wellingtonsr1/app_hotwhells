package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.model.PhotoIntegrity

/**
 * Auditoria de integridade das fotos (spec 017, FR-007/FR-018).
 *
 * Compara as referências da tabela `photo` com os arquivos existentes em `filesDir/images`.
 * Não apaga nada: arquivo órfão é apenas contado.
 */
public interface PhotoIntegrityRepository {
    public suspend fun audit(): PhotoIntegrity
}
