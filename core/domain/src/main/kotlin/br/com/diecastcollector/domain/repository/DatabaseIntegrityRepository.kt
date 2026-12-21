package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.model.DatabaseIntegrity

public interface DatabaseIntegrityRepository {
    public suspend fun check(): DatabaseIntegrity
}
