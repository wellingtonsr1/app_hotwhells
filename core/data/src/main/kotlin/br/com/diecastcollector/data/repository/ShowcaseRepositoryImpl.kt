package br.com.diecastcollector.data.repository

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.dao.ShowcaseRow
import br.com.diecastcollector.domain.model.ShowcaseItem
import br.com.diecastcollector.domain.model.ShowcaseScope
import br.com.diecastcollector.domain.repository.ShowcaseRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Leitura da vitrine (spec 036).
 *
 * Sem escrita: a única operação é observar a consulta do escopo pedido. Linhas sem caminho
 * de foto são descartadas por segurança, embora o SQL já as exclua.
 */
@Singleton
public class ShowcaseRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
) : ShowcaseRepository {

    override fun observe(scope: ShowcaseScope): Flow<List<ShowcaseItem>> {
        val dao = database.showcaseDao()
        val rows = when (scope) {
            ShowcaseScope.All -> dao.observeAll()
            is ShowcaseScope.Collection -> dao.observeCollection(scope.collectionId)
        }
        return rows.map { list -> list.mapNotNull { it.toItem() } }
    }

    private fun ShowcaseRow.toItem(): ShowcaseItem? {
        if (photoPath.isBlank()) return null
        return ShowcaseItem(
            exemplarId = exemplarId,
            manufacturerName = manufacturerName,
            modelName = modelName,
            variantLabel = variantLabel,
            photoPath = photoPath,
        )
    }
}
