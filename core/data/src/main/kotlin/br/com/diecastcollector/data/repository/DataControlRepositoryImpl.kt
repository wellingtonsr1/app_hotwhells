package br.com.diecastcollector.data.repository

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.storage.ImageStore
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.repository.DataControlRepository
import br.com.diecastcollector.domain.repository.DeleteAllOutcome
import br.com.diecastcollector.domain.repository.UserDataCounts
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Exclusão total dos dados (T146, FR-157, Art. III.7; spec 017, FR-013/FR-014).
 *
 * `clearAllTables` é do Room e roda numa transação só: as FKs em `RESTRICT` não impedem a
 * limpeza completa (as chaves são adiadas até o fim), e as tabelas de histórico saem junto
 * — não sobra registro órfão nem contador divergente. O índice FTS é limpo como tabela; os
 * gatilhos e o índice parcial continuam instalados para a próxima escrita.
 *
 * A ordem importa: primeiro o banco (fonte da verdade), depois as fotos. As duas etapas têm
 * desfechos próprios: falha do banco é falha total (nada foi apagado); falha só das fotos
 * devolve [DeleteAllOutcome.PhotosPending], para a tela não chamar de falha um acervo que
 * já foi apagado nem induzir a repetir a exclusão inteira.
 */
@Singleton
public class DataControlRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val imageStore: ImageStore,
    private val receiptFileStore: ReceiptFileStore? = null,
) : DataControlRepository {

    override fun observeCounts(): Flow<UserDataCounts> =
        database.dataControlDao().observeCounts().map { row ->
            UserDataCounts(
                exemplars = row.exemplars,
                models = row.models,
                photos = row.photos,
                collections = row.collections,
                wishlistItems = row.wishlistItems,
                locations = row.locations,
            )
        }

    override suspend fun deleteAll(): DomainResult<DeleteAllOutcome> = withContext(Dispatchers.IO) {
        try {
            database.clearAllTables()
        } catch (error: Throwable) {
            return@withContext Result.failure(
                DomainError.Storage(error.message ?: "Falha ao excluir os dados do acervo."),
            )
        }
        removeImages()
    }

    override suspend fun deleteRemainingPhotos(): DomainResult<Unit> = withContext(Dispatchers.IO) {
        try {
            // Idempotente: pasta ausente ou arquivos já removidos não são erro.
            imageStore.deleteAll()
            Result.success(Unit)
        } catch (error: Throwable) {
            Result.failure(
                DomainError.Storage(error.message ?: "Falha ao remover as fotos restantes."),
            )
        }
    }

    private suspend fun removeImages(): DomainResult<DeleteAllOutcome> = try {
        imageStore.deleteAll()
        // SPEC 040: comprovantes privados (`filesDir/receipts/` e `cacheDir/receipts/`).
        receiptFileStore?.deleteAll()
        Result.success(DeleteAllOutcome.Complete)
    } catch (error: Throwable) {
        // A contagem decide entre "tudo apagado" e "restaram fotos": a pasta pode ter sido
        // removida parcialmente antes da falha.
        val remaining = runCatching { imageStore.allRelativePaths().size }.getOrDefault(0)
        if (remaining == 0) {
            Result.success(DeleteAllOutcome.Complete)
        } else {
            Result.success(DeleteAllOutcome.PhotosPending(remaining))
        }
    }
}
