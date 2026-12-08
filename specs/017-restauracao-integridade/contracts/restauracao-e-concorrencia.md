# Contrato: restauração, concorrência e exclusão

**Feature**: `017-restauracao-integridade` | **Date**: 2026-12-07

Contratos internos que a implementação deve cumprir. Assinaturas em Kotlin são indicativas de
comportamento; nomes podem seguir a convenção do arquivo existente.

---

## C1 — Escrita versionada de exemplar (FR-010, FR-011, FR-012)

```kotlin
// core:domain — ItemRepositories.kt
suspend fun move(id: String, toLocationId: String?, note: String? = null,
                 expectedRowVersion: Long): DomainResult<Unit>

suspend fun archive(id: String, expectedRowVersion: Long): DomainResult<Unit>
```

Regras:

1. `expectedRowVersion` é **obrigatório** (sem default) nas escritas de localização, estado e
   arquivamento; a leitura que originou a ação fornece o valor.
2. O DAO executa `WHERE id = :id AND row_version = :expectedVersion` e
   `SET row_version = row_version + 1`, retornando linhas afetadas.
3. `0` linhas ⇒ `DomainError.StaleWrite`; nenhuma outra coluna é gravada e nenhum evento de
   movimentação/auditoria é inserido.
4. `1` linha ⇒ efeito existente preservado (movimentação + auditoria; arquivamento + auditoria).
5. Lote (excluir/arquivar localização): cada exemplar é lido **dentro** da transação e escrito com
   sua versão; qualquer `StaleWrite` desfaz o lote inteiro.
6. Venda/troca (fechamento de negociação) usa a versão do exemplar lido; `StaleWrite` desfaz o
   fechamento da negociação junto.
7. UI: `StaleWrite` nunca aparece como sucesso. Exibe conflito com “Recarregar” e “Repetir”; repetir
   sem recarregar continua recusado.

## C2 — Integridade de fotos (FR-007, FR-008)

```kotlin
// core:domain
data class PhotoIntegrity(
    val photos: Int, val missing: Int, val orphans: Int,
    val checkedAt: Instant,
) { val isComplete: Boolean get() = missing == 0 }

interface PhotoIntegrityRepository { suspend fun audit(): PhotoIntegrity }
```

Regras:

1. `photos` = linhas de `photo`; `missing` = linhas sem arquivo; `orphans` = arquivos sem linha.
2. A auditoria é somente leitura e roda fora da thread principal.
3. `missing > 0`: Ajustes/Painel exibem aviso “restauração incompleta” com contagem e caminho para o
   backup manual; cada foto ausente mantém o vínculo e recebe marcador próprio, distinto de “sem foto”.
4. Após restauração do pacote manual, nova auditoria deve resultar `isComplete == true` e os
   marcadores desaparecem.
5. Nenhum arquivo órfão é apagado por esta feature.

## C3 — Exclusão total (FR-013, FR-014)

```kotlin
// core:domain
sealed interface DeleteAllOutcome {
    data object Complete : DeleteAllOutcome
    data class PhotosPending(val remaining: Int) : DeleteAllOutcome
}

interface DataControlRepository {
    suspend fun deleteAll(): DomainResult<DeleteAllOutcome>
    suspend fun deleteRemainingPhotos(): DomainResult<Unit>
}
```

Regras:

1. Banco primeiro, fotos depois (ordem atual preservada).
2. Falha do banco ⇒ `failure(Storage)`; a tela **não** pode afirmar que algo foi apagado.
3. Banco ok + falha das fotos ⇒ `success(PhotosPending(n))`; a tela informa dados apagados e fotos
   restantes, com ação de nova tentativa.
4. `deleteRemainingPhotos` só toca imagens; é idempotente e não apaga banco nem preferências.
5. Banco ok + fotos ok ⇒ `Complete`; mensagem final “tudo apagado”.
6. Contagem `remaining` vem da pasta de imagens após a falha (0 é tratado como `Complete`).

## C4 — Textos de backup e privacidade (FR-001, FR-002, FR-003, FR-005, FR-017)

A string canônica (reutilizada, não duplicada) deve conter, no mínimo:

1. O app não envia dados para servidores próprios.
2. O backup automático do sistema pode copiar o catálogo e os dados financeiros.
3. O backup automático **não** inclui as fotos.
4. As fotos só são preservadas pelo backup manual completo.
5. Desativar o backup automático é feito nas configurações do sistema; o app não controla essa opção.

Proibições: “nada sai do aparelho”, “nada do acervo sai do aparelho”, “backup completo” sem
qualificador, qualquer promessa de que o sistema copiou os dados (cota/configuração podem impedir).

Superfícies obrigatórias: Ajustes (`settings_offline_note`), Política (`privacy_body`), tela de
backup (`backup_auto_note`/introdução) e ajuda/manual (roteiro de restauração).

## C5 — Roteiro de restauração (FR-006, FR-009)

Deve explicar, em passos:

1. O que volta ao restaurar apenas o backup do sistema: banco, preferências, finanças e desejos;
   fotos aparecem como ausentes.
2. Como recuperar as fotos: “Backup e restauração” → “Restaurar backup” → escolher o pacote →
   confirmar substituição (ou mesclar).
3. Como gerar um pacote novo e guardá-lo fora do aparelho.
4. Que uma restauração inválida é recusada e mantém os dados atuais; cópia `.pre-restore-*` é a
   recuperação.

## C6 — Invariantes de teste (FR-015, SC-006, SC-007)

1. Nenhum teste existente é removido, marcado como `@Ignore` ou tem asserção afrouxada; assinaturas
   alteradas são atualizadas mantendo a intenção.
2. Restauração (sem fotos, com fotos, pacote manual) executada em API 26 e API 36, com resultado
   registrado.
3. Conflito exercitado nas três operações: localização × estado, localização × arquivamento,
   estado × arquivamento.
4. Exclusão total exercitada nos três desfechos: falha antes do banco, fotos pendentes, conclusão.
