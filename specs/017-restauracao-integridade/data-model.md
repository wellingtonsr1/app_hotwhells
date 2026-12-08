# Data Model: Integridade da restauração e promessa de backup

**Feature**: `017-restauracao-integridade` | **Date**: 2026-12-07

Nenhuma entidade é persistida em nova tabela ou coluna. Os modelos abaixo são de domínio/execução
e usam os dados já existentes (`photo.relative_path`, `exemplar.row_version`, preferências
`last_backup_at`/intervalo).

---

## 1. Promessa de backup

Descrição pública única, exibida em Ajustes, política de privacidade, tela de backup e ajuda.

| Campo conceitual | Regra |
|---|---|
| Não envia | O app não envia dados a servidores próprios (sem conta, login, telemetria) |
| Backup do sistema | Pode copiar banco e preferências, inclusive finanças, desejos e localizações |
| Fotos | **Não** entram no backup do sistema |
| Exclusividade | Só o pacote manual preserva fotos |
| Controle | Ativar/desativar o backup automático é uma opção do sistema, não do app |

**Invariante**: a string canônica é a mesma nas quatro superfícies; textos de contexto não podem
negar nenhuma cláusula (FR-001/FR-002/FR-017).

## 2. Estado do lembrete de backup

Já existe em `app/.../settings/BackupReminder.kt`.

| Campo | Tipo | Origem |
|---|---|---|
| `lastBackupAt` | `Instant?` | preferência `last_backup_at` |
| `intervalDays` | `Int` (0 = desligado) | preferência do lembrete |
| `isOverdue(now)` | derivado | `null` ou além do intervalo |
| `daysSinceLast(now)` | derivado | dias desde o último backup |

**Invariante**: “nunca” e “vencido” produzem aviso visível com data e ação para o backup manual;
intervalo 0 suprime o aviso (FR-004).

## 3. Integridade de fotos

Novo modelo de leitura, produzido por auditoria.

| Campo | Tipo | Descrição |
|---|---|---|
| `photos` | `Int` | linhas em `photo` |
| `missing` | `Int` | linhas cujo arquivo não existe em `filesDir/images` |
| `orphans` | `Int` | arquivos em `filesDir/images` sem linha em `photo` |
| `checkedAt` | `Instant` | momento da auditoria |
| `isComplete` | derivado | `missing == 0` |

**Estados**:
- `Complete` — todas as referências têm arquivo;
- `PhotosMissing(n)` — `n` referências sem arquivo; cada uma é **foto ausente**;
- `OrphansPresent(n)` — arquivos sem referência; informativo, **não** apagados.

**Invariante**: auditoria é somente leitura; `missing` nunca é apresentado como “sem foto”
(FR-007/FR-008).

## 4. Conflito de versão (escrita concorrente)

Usa `exemplar.row_version` existente.

| Campo | Tipo | Descrição |
|---|---|---|
| `expectedRowVersion` | `Long` | versão lida pela tela |
| `row_version` no banco | `Long` | incrementa a cada escrita aceita |
| resultado | `Int` | linhas afetadas: `1` aceita, `0` recusada |

**Transições**:
1. leitura ⇒ `Exemplar.rowVersion = v`;
2. escrita com `expectedRowVersion = v`;
3. `1` linha ⇒ `rowVersion = v + 1`;
4. `0` linhas ⇒ `DomainError.StaleWrite`; nada gravado; UI oferece recarregar/repetir.

**Invariante**: operação que altera N exemplares (lote de localização) aplica a checagem a todos e
é atômica; um `StaleWrite` desfaz o lote (FR-010/FR-012).

## 5. Resultado da exclusão total

Novo tipo de domínio retornado por `DataControlRepository.deleteAll()`.

| Variante | Quando | Conteúdo | Efeito |
|---|---|---|---|
| `Result.failure(DomainError.Storage)` | falha antes/durante `clearAllTables` | mensagem | nada é apresentado como apagado |
| `DeleteAllOutcome.PhotosPending(remaining)` | banco apagado; fotos falharam | `remaining: Int` | aviso + ação de nova tentativa |
| `DeleteAllOutcome.Complete` | banco e fotos apagados | — | “tudo apagado” |

**Nova tentativa**: `deleteRemainingPhotos()` remove só imagens; já removidas não causam erro;
resultado final `Complete` quando a pasta fica vazia (FR-013/FR-014).

## 6. Restauração

Não persistido; resultado em memória/sumário já existente.

| Campo | Tipo | Descrição |
|---|---|---|
| `origin` | `SYSTEM_BACKUP \| MANUAL_PACKAGE` | de onde vieram os dados |
| `integrityVerified` | `Boolean` | pacote validado (manifesto, hash, contagens, banco) |
| `counts` | `Map<String, Int>` | contagens preservadas por tabela |
| `missingPhotos` | `Int` | referências sem arquivo após a restauração |

**Invariante**: pacote inválido não substitui os dados válidos; estado restaurado sem fotos é
apresentado como incompleto e recuperável (FR-008/FR-009).
