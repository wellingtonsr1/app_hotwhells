package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.error.DomainResult
import kotlinx.coroutines.flow.Flow

/**
 * O que existe no aparelho, contado na hora — é o que a confirmação da exclusão mostra
 * antes de apagar (FR-157). Nenhum número é armazenado: sai direto das tabelas.
 */
public data class UserDataCounts(
    val exemplars: Int = 0,
    val models: Int = 0,
    val photos: Int = 0,
    val collections: Int = 0,
    val wishlistItems: Int = 0,
    val locations: Int = 0,
) {
    /** Sem acervo nem registros: não há o que exportar nem o que excluir. */
    val isEmpty: Boolean
        get() = exemplars == 0 &&
            models == 0 &&
            photos == 0 &&
            collections == 0 &&
            wishlistItems == 0 &&
            locations == 0
}

/**
 * Resultado da exclusão total (spec 017, FR-013/FR-014).
 *
 * Três desfechos distintos, para a tela nunca chamar de "falha total" um estado em que o
 * banco já foi apagado: falha antes do banco continua sendo `Result.failure`.
 */
public sealed interface DeleteAllOutcome {
    /** Banco e fotos apagados. */
    public data object Complete : DeleteAllOutcome

    /** Banco apagado, mas restaram arquivos de foto no aparelho. */
    public data class PhotosPending(val remaining: Int) : DeleteAllOutcome
}

/**
 * Controle dos dados do usuário (T146, FR-142, FR-157, Art. III.7).
 *
 * A exclusão apaga **todos** os registros da coleção e as fotos em disco do aparelho.
 * Ela não é uma operação de domínio reversível: a interface exige dupla confirmação e
 * oferece exportação antes (FR-163). O que ficar fora do app — pacotes exportados pelo
 * próprio usuário — não é tocado.
 */
public interface DataControlRepository {

    /** Contagem viva, para a tela mostrar exatamente o que será apagado. */
    public fun observeCounts(): Flow<UserDataCounts>

    /**
     * Remove todos os registros e as fotos. Nunca apaga em silêncio um arquivo de fora do
     * acervo: só as tabelas do banco local e o diretório `images/` do app.
     *
     * Devolve [DeleteAllOutcome.PhotosPending] quando o banco já foi apagado e a remoção
     * das fotos falhou: o acervo está vazio, mas ainda há arquivos. Falha antes ou durante
     * a limpeza do banco continua sendo `Result.failure`.
     */
    public suspend fun deleteAll(): DomainResult<DeleteAllOutcome>

    /**
     * Nova tentativa **apenas** das fotos, sem tocar no banco. Idempotente: pasta ausente
     * ou arquivos já removidos não são erro.
     */
    public suspend fun deleteRemainingPhotos(): DomainResult<Unit>
}
