# Research: Integridade da restauração e promessa de backup

**Feature**: `017-restauracao-integridade` | **Date**: 2026-12-07

Fase 0 do `/speckit-plan`. Cada decisão registra o que **já existe** no repositório (verificado em
2026-12-07), a escolha e a alternativa descartada.

---

### R-01 — Backup automático permanece ativo e sem fotos

**Estado atual**: `app/src/main/AndroidManifest.xml` usa `allowBackup="true"`,
`fullBackupContent="@xml/backup_rules"` e `dataExtractionRules="@xml/data_extraction_rules"`. Ambos
os XMLs incluem `database`, `sharedpref` e `file`, e **excluem** `file/images` e `file/diagnostics`.

**Decisão**: não alterar manifesto nem regras. A mudança é só de texto e de aviso. Atende FR-003 e
a decisão G2/G5 (backup ativo, sem imagens). Desativar `allowBackup` exigiria emenda à R.6 e
reduziria a cobertura de restauração — alternativa descartada e registrada na spec.

### R-02 — Promessa única, reutilizada

**Problema**: `settings_offline_note` (“Nada do acervo sai do aparelho”) é absoluta; `privacy_body`
diz apenas “a menos que o backup do sistema Android esteja ativo”; `backup_auto_note` é correta mas
isolada.

**Decisão**: criar **uma** string canônica (ex.: `backup_promise_shared`) com as cláusulas
obrigatórias do contrato, e reutilizá-la em Ajustes, política de privacidade, tela de backup e ajuda.
Cada tela pode acrescentar contexto, nunca contradizer a cláusula. Atende FR-001/FR-002/FR-017.

**Alternativa descartada**: manter textos separados “só ajustando o tom” — foi exatamente o que
produziu a divergência atual.

### R-03 — Aviso visível de backup, sem segunda preferência

**Estado atual**: `BackupReminder` (`isOverdue`, `daysSinceLast`) e `BackupReminderStore`
(`last_backup_at`, intervalo em dias, opções incluindo “desligado”) já existem. Ajustes já mostra a
linha de lembrete e um diálogo de intervalo.

**Decisão**: promover o lembrete a **aviso persistente** (cartão) em Ajustes e Painel quando
`lastBackupAt == null` ou `isOverdue`, com a data do último backup e ação “Criar backup” que abre a
tela de backup. Reutilizar o intervalo configurado (inclusive 0 = desligado, que suprime o aviso).
Atende FR-004; FR-005 é texto sobre a opção do sistema.

### R-04 — “Foto ausente” ≠ “sem foto”

**Estado atual**: `ItemThumbnail` cai no ícone de carrinho tanto quando não há linha em `photo`
quanto quando o arquivo sumiu (`onError` → `loadFailed`). `PhotoGrid` não tem estado de erro — o
visualizador fica vazio.

**Decisão**: distinguir por **existência da linha**: linha em `photo` + arquivo ausente = “foto
ausente (recuperável pelo backup manual)”; sem linha = “sem foto”. A UI recebe a informação de
integridade já calculada (R-05), não faz IO por item. Atende FR-007/FR-008.

### R-05 — Auditoria de fotos em uma passada

**Estado atual**: `ImageStore.exists(relativePath)` e `absolutePath` existem; `PhotoDao` tem
contagem por exemplar; não há auditoria de arquivos.

**Decisão**: novo `PhotoIntegrityRepository` em `core:domain`, implementado em `core:data`:
1. lê todos os `relative_path` da tabela `photo` (consulta única);
2. conta ausentes por `ImageStore.exists`, em `Dispatchers.IO`;
3. lista arquivos em `filesDir/images` e conta órfãos (arquivo sem linha).
Retorna `PhotoIntegrity(total, missing, orphans, checkedAt)`. Nada é apagado. Atende FR-007 e o
caso de borda de fotos órfãs.

**Alternativa descartada**: checar `File.exists` dentro de cada composable — IO repetido por frame e
diagnóstico inconsistente entre telas.

### R-06 — Versão obrigatória em mover, arquivar e mudar estado

**Estado atual**: `ItemDao.updateWithVersion` e `setVariant` já usam
`WHERE id = :id AND row_version = :expectedVersion` e `row_version = row_version + 1`.
`setLocation` e `setStatus` **não** usam versão. `ExemplarRepositoryImpl.move` e `archive` leem a
entidade mas descartam a versão.

**Decisão**: acrescentar `expectedVersion` a `setLocation`/`setStatus`, incrementar `row_version` e
retornar `Int` (linhas afetadas). `move`/`archive` e todas as transições de estado passam a
`expectedRowVersion` no contrato de domínio. `0` linhas ⇒ `DomainError.StaleWrite` (já existe em
`DomainError.kt`, já mapeado em `ui/ErrorMessages.kt`). Atende FR-010.

**Compatibilidade**: `updateDetails` e `reassignVariant` já seguem esse padrão; não há novo conceito.

### R-07 — Conflito é recuperável, não silencioso

**Estado atual**: `ExemplarDetailViewModel` trata `updateDetails` com recarga, mas `move`/`archive`
não têm estado de conflito. `ErrorMessages` traduz `StaleWrite`, mas não há ação de repetir.

**Decisão**: estado `Conflict(action)` no ViewModel; diálogo “O registro mudou em outra tela” com
“Recarregar” (relê e atualiza a versão) e “Repetir” (nova tentativa após recarga). Nenhum caminho
mostra sucesso quando a escrita foi recusada. Atende FR-011.

### R-08 — Lote atômico ao excluir/arquivar localização

**Estado atual**: `SupportRepositories` (exclusão/arquivamento de localização) percorre
`exemplarIds` e chama `setLocation`/`setStatus` **sem versão**, dentro de uma transação.

**Decisão**: dentro da mesma transação, carregar cada `ExemplarEntity`, usar `rowVersion` e abortar o
lote inteiro no primeiro `0` linhas (exceção desfaz tudo). Atende FR-012: ou todos mudam, ou nenhum.

### R-09 — Resultado nomeado da exclusão total

**Estado atual**: `DataControlRepository.deleteAll(): DomainResult<Unit>` executa
`database.clearAllTables()` e `imageStore.deleteAll()` no **mesmo** `try`; falha nas fotos vira
“falha total”.

**Decisão**: separar as etapas:
- falha do banco ⇒ `Result.failure(DomainError.Storage(...))` (nada apagado);
- banco ok + fotos ok ⇒ `Result.success(DeleteAllOutcome.Complete)`;
- banco ok + fotos falham ⇒ `Result.success(DeleteAllOutcome.PhotosPending(restantes))`;
- `deleteRemainingPhotos()` remove **somente** imagens, com `ImageStore.deleteAll` tolerante a
  arquivos já ausentes (idempotente).
Atende FR-013/FR-014. Sem tabela nova; nenhuma coluna muda.

### R-10 — Pacote manual já valida e mantém cópia

**Estado atual**: `FileBackupService.replace` extrai e **revalida** o pacote, verifica
`format_version`, `schema_version`, tamanho e SHA-256 de cada arquivo, contagens e banco; copia o
estado atual para `diecast.db.pre-restore-<stamp>` e `images.pre-restore-<stamp>` e faz rollback em
qualquer exceção.

**Decisão**: manter. A etapa só **prova** por teste o que já existe (FR-009) e acrescenta o cenário
de restauração do sistema semeada (R-11). Não alterar formato, criptografia ou conteúdo.

### R-11 — Restauração do sistema reproduzida por estado semeado

**Estado atual**: não há teste que abra o app com banco íntegro e sem imagens.

**Decisão**: teste instrumentado que (a) popula banco + fotos, (b) apaga `filesDir/images`,
(c) reabre o estado e verifica ids, vínculos, contagens, finanças e marcadores; (d) repete com fotos
presentes; (e) restaura o pacote manual e verifica o retorno das imagens. Roteiro manual da
restauração real do Google fica na ajuda/manual (FR-006).

### R-12 — Verificação textual sem teste frágil

**Decisão**: a consistência é garantida por fonte única (R-02). Os testes existentes de UI que já
verificam textos passam a asseverar a **string canônica**, não a redação completa; nenhum teste novo
de redação livre. Atende FR-002 sem criar fragilidade a mudanças de estilo.

---

## Pontos em aberto

Nenhum. Dependência externa: emuladores API 26 e API 36 para SC-007 (registrada como risco no plano).
