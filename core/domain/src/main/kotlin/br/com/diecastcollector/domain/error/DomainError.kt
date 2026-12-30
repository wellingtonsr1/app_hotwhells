package br.com.diecastcollector.domain.error

/**
 * Erro de domínio, independente de plataforma.
 *
 * É uma `Exception` de propósito: as operações devolvem `Result<T>`, e `Result.failure`
 * exige `Throwable`. Cada caso carrega o que a interface precisa para explicar o problema
 * em português; o `code` é o que vai para a trilha de auditoria e para os testes.
 */
public sealed class DomainError(
    public val code: String,
    message: String,
) : Exception(message) {

    /**
     * Entrada inválida, com o motivo específico (nome vazio, valor negativo...).
     *
     * `tag` identifica o bloqueio nos fluxos de anúncio (P-004/FR-619/FR-620) sem depender
     * do texto de `reason`. `detail` carrega o código do exemplar ofensor quando houver (P-007).
     */
    public data class Validation(
        public val reason: String,
        public val tag: ValidationTag? = null,
        public val detail: String? = null,
    ) : DomainError("validation", reason)

    public data object NotFound : DomainError("not_found", "Registro não encontrado.")

    /** Registro duplicado (código interno repetido, variante com mesmo fingerprint). */
    public data object Duplicate : DomainError("duplicate", "Já existe um registro igual.")

    /** Escrita concorrente: `row_version` mudou entre leitura e gravação (Art. I.12). */
    public data object StaleWrite : DomainError("stale_write", "Registro alterado em outra tela.")

    /** Operação bloqueada por vínculo existente, como localização com exemplares (FR-093). */
    public data class Blocked(public val reason: String) : DomainError("blocked", reason)

    /** Falha de arquivo: sem espaço, permissão negada, foto corrompida (FR-153). */
    public data class Storage(public val reason: String) : DomainError("storage", reason)

    /** Implementação do provedor de reconhecimento indisponível. */
    public data object RecognitionUnavailable :
        DomainError("recognition_unavailable", "Reconhecimento indisponível.")
}

/** Resultado de uma operação de domínio, já com o erro tipado. */
public typealias DomainResult<T> = Result<T>

/** Códigos tipados de validação usados na interface para classificar bloqueios de anúncio. */
public enum class ValidationTag {
    AD_SHARE_BLOCKED_CLOSED,
    AD_SHARE_BLOCKED_WITHDRAWN,
    AD_SHARE_BLOCKED_MISSING,
    AD_SHARE_BLOCKED_NOT_OWNED,
    AD_REACTIVATE_BLOCKED_MISSING,
    AD_REACTIVATE_BLOCKED_NOT_OWNED,
    AD_CLOSE_DESCRIPTION_REQUIRED,
    AD_CLOSE_DESCRIPTION_TOO_LONG,
    AD_CLOSE_ALREADY_CLOSED,
    AD_CLOSE_BATCH_EMPTY,
}
