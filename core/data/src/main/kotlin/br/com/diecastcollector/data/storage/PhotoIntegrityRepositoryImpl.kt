package br.com.diecastcollector.data.storage

import br.com.diecastcollector.data.db.dao.PhotoDao
import br.com.diecastcollector.domain.model.PhotoIntegrity
import br.com.diecastcollector.domain.repository.PhotoIntegrityRepository
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Auditoria de integridade das fotos (spec 017, FR-007/FR-018).
 *
 * Uma passada só: lê todos os caminhos da tabela `photo`, lista uma vez os arquivos de
 * `images/` e compara. Não usa `exists` por foto (evita IO repetido) e não apaga órfãos —
 * eles são apenas contados, porque um arquivo sem registro ainda pode ser recuperável.
 */
@Singleton
public class PhotoIntegrityRepositoryImpl @Inject constructor(
    private val photoDao: PhotoDao,
    private val imageStore: ImageStore,
    private val clock: Clock,
) : PhotoIntegrityRepository {

    override suspend fun audit(): PhotoIntegrity = withContext(Dispatchers.IO) {
        val photos = photoDao.countAll()
        // Mesma definição usada pelo backup: foto exibida, original preservado e foto de desejo.
        val referenced = photoDao.allReferencedPaths().toSet()
        val present = imageStore.allRelativePaths().toSet()
        PhotoIntegrity(
            photos = photos,
            missing = referenced.count { it !in present },
            orphans = present.count { it !in referenced },
            checkedAt = Instant.now(clock),
        )
    }
}
