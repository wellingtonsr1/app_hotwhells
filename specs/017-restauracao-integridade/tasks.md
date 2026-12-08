# Tasks: Integridade da restauração e promessa de backup

**Feature**: `017-restauracao-integridade` | **Date**: 2026-12-07
**Spec**: [spec.md](./spec.md) · **Plan**: [plan.md](./plan.md) ·
**Contratos**: [contracts/restauracao-e-concorrencia.md](./contracts/restauracao-e-concorrencia.md)

Legenda: `[P]` pode rodar em paralelo com outras `[P]` da mesma fase; `(FR-xxx)` rastreia o
requisito. Cada tarefa termina com o módulo compilando.

---

## Fase 1 — Contratos e dados (core:domain, core:data)

- [x] **T1701** `[P]` (FR-007, FR-010, FR-013, FR-014) — **core:domain**: adicionar
  `expectedRowVersion` a `move`/`archive`; criar `PhotoIntegrity` + `PhotoIntegrityRepository`;
  criar `DeleteAllOutcome` e `DataControlRepository.deleteRemainingPhotos()`.
- [x] **T1702** `[P]` (FR-010) — **core:data / ItemDao**: `setLocation`/`setStatus` recebem
  `expectedVersion`, incrementam `row_version` e retornam `Int`; sem outros campos alterados.
- [x] **T1703** (FR-010, FR-012) — **ExemplarRepositoryImpl**: `move`/`archive` usam a versão lida e
  lançam `StaleWrite` em `0` linhas, sem gravar movimentação/auditoria.
- [x] **T1704** (FR-010, FR-012) — **SupportRepositories**: lote de exclusão/arquivamento de
  localização lê as entidades na transação e aplica versão a cada exemplar; primeiro `StaleWrite`
  desfaz o lote.
- [x] **T1705** (FR-010, FR-012) — **DuplicateRepositories**: fechamento de venda/troca usa a versão
  do exemplar; `StaleWrite` desfaz o fechamento da negociação.
- [x] **T1706** (FR-007, FR-008, FR-018) — **core:data**: novo `PhotoIntegrityRepositoryImpl`
  (consulta única de `photo.relative_path`, `ImageStore.exists` em IO, contagem de órfãos); nada é
  apagado.
- [x] **T1707** (FR-013, FR-014) — **DataControlRepositoryImpl**: separar banco e fotos; retornar
  `Complete`/`PhotosPending(n)`/`failure`; implementar `deleteRemainingPhotos()` idempotente.

**Checkpoint F1**: `./gradlew :core:domain:test :core:data:testDebugUnitTest` (testes ainda não
cobrem o novo comportamento; compilação deve passar).

## Fase 2 — Textos e aviso de backup

- [x] **T1708** `[P]` (FR-001, FR-002, FR-003, FR-017, SC-001) — **strings.xml**: criar a frase canônica de
  promessa; reescrever `settings_offline_note`, `privacy_body`, `backup_auto_note`/introdução do
  backup e a ajuda para reutilizá-la; remover toda promessa absoluta.
- [x] **T1709** (FR-004, FR-005) — **SettingsScreen/SettingsViewModel**: aviso persistente quando
  “nunca”/vencido, com data do último backup, ação “Criar backup” e texto sobre a opção do sistema;
  intervalo 0 continua suprimindo o aviso.
- [x] **T1710** (FR-004) — **DashboardViewModel/DashboardScreen**: mesmo aviso no Painel, reutilizando
  o lembrete existente (sem segunda preferência).
- [x] **T1711** (FR-006, FR-009) — **ajuda + docs/manual**: roteiro de restauração (C5) com o que
  volta do backup do sistema e como recuperar fotos pelo pacote manual.
- [x] **T1712** (FR-007, FR-008) — **ItemThumbnail/PhotoGrid/ExemplarDetail**: marcador “foto ausente”
  distinto de “sem foto” e aviso de restauração incompleta com contagem e caminho para o backup.

## Fase 3 — Conflito de escrita

- [x] **T1713** (FR-011) — **ExemplarDetailViewModel**: passar `rowVersion` em mover/arquivar; mapear
  `StaleWrite` para estado de conflito (sem sucesso falso).
- [x] **T1714** (FR-011) — **ExemplarDetailScreen**: diálogo de conflito com “Recarregar” e
  “Repetir”; repetir após recarga conclui.

## Fase 4 — Exclusão total

- [x] **T1715** (FR-013, FR-014) — **DataControlViewModel**: estados `complete` e
  `photosPending(remaining)`, ação de nova tentativa; falha do banco continua falha total.
- [x] **T1716** (FR-013, FR-014) — **DataControlScreen**: mensagem fiel ao resultado e botão
  “Tentar remover fotos restantes”; mensagem final “tudo apagado”.

## Fase 5 — Testes e verificação

- [x] **T1717** (FR-007, FR-010, FR-012, FR-013, FR-014, FR-018, SC-004, SC-005) — **core:data,
  unidade**: versão antiga recusada em mover/arquivar; lote atômico; auditoria com 0/N ausentes e órfão
  contado sem ser apagado; três desfechos da exclusão e nova tentativa idempotente. Atualizar fakes
  e chamadores existentes.
- [x] **T1718** (FR-011, FR-013, SC-005) — **app unidade**: conflito expõe recarregar/repetir; resultado
  parcial expõe nova tentativa; textos canônicos usados nas superfícies.
- [x] **T1719** (FR-007, FR-008, FR-009, FR-015, SC-002, SC-003, SC-007) — **androidTest**: estado
  restaurado sem fotos (ids, vínculos, contagens, finanças, marcadores), com fotos e após pacote
  manual; marcador próprio na **miniatura da lista**, no detalhe e na galeria; **restauração
  inválida/interrompida** (pacote corrompido ou de esquema mais novo) recusada sem substituir os
  dados atuais e com caminho de recuperação; rodar em **API 26 e API 36** e registrar os dois
  resultados.
- [x] **T1720** (FR-003, FR-015, FR-016, SC-006) — **verificação final**: suíte completa,
  `assembleDebug`, `lintDebug`; confirmar 0 migração, 0 mudança de `applicationId`/assinatura e 0
  teste removido/ignorado/afrouxado; inspecionar `AndroidManifest.xml`, `backup_rules.xml` e
  `data_extraction_rules.xml`, registrando que `allowBackup` segue ativo e `images`/`diagnostics`
  seguem excluídos; registrar em `docs/validacao.md`.
- [x] **T1721** (Constituição V.10) — **verificação de janelas**: classes compacta e uma maior
  (média ou expandida) em Ajustes, Painel, detalhe do exemplar e galeria, pelo menos em retrato;
  reexecutar os fluxos de aviso, conflito e exclusão parcial e registrar tamanho/classe usados.
  Executada em 2026-12-08 em 411×914 dp (Compact) e 700×900 dp (Medium), API 36, por
  `RestorationWindowTest`; capturas e resultados em `docs/validacao.md`.

---

## Dependências e ordem

| Bloco | Depende de |
|---|---|
| T1702 → T1703/T1704/T1705 | T1701 (contrato de domínio) |
| T1706, T1707 | T1701 |
| T1712 | T1701 + T1706 |
| T1713/T1714 | T1701 + T1703 (nova assinatura) |
| T1715/T1716 | T1701 + T1707 |
| T1717 | T1702–T1707 |
| T1718 | T1713–T1716 |
| T1719 | T1706, T1707, T1712 |
| T1721 | T1709, T1710, T1712, T1714, T1716 |
| T1720 | todas, incluindo T1721 |

Textos (T1708–T1711) são independentes das demais fases e podem começar em paralelo.

## MVP sugerido

T1701–T1703, T1706–T1708, T1712, T1713–T1717: entrega a promessa coerente, a restauração
interpretável e a escrita sem sobrescrita. Lote (T1704/T1705), aviso no Painel (T1710), exclusão
parcial (T1715/T1716), instrumentados (T1719) e as verificações finais (T1720/T1721) completam a
spec.
