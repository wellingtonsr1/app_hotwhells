# PROBLEMAS — SPEC 041 — Movimentação em Lote de Exemplares entre Localizações

Severidades padronizadas: `Crítica`, `Alta`, `Média`, `Baixa`.
Escala de prioridade: `P0`, `P1`, `P2`, `P3`. (Critérios em `docs/testes/procedimentos/aftc/README.md`.)

Estados da correção: `ABERTO`, `EM_CORRECAO`, `CORRIGIDO`, `DESCARTADO`.
Estados da revalidação: `NAO_REVALIDADO`, `EM_REVALIDACAO`, `REVALIDADO_OK`, `REVALIDADO_FALHA`.

## Estado

0 problemas abertos. Revalidação em 2027-01-01: `P-001` e `P-002` corrigidos e revalidados com `EV-014` (`CORRIGIDO` / `REVALIDADO_OK`). Nenhum problema `Crítica` ou `Alta`.

## Resumo

| ID | Severidade | Prioridade | Estado | Resumo |
|---|---|---|---|---|
| P-001 | Média | P2 | CORRIGIDO / REVALIDADO_OK | Menu do cartão oferece «Mover exemplares» em localização vazia |
| P-002 | Baixa | P3 | CORRIGIDO / REVALIDADO_OK | KDoc de `ExemplarDependents` acima de `ExemplarMoveRequest` |

## Problemas

### P-001 — Menu do cartão oferece «Mover exemplares» em localização vazia

- **Identificador:** P-001
- **Título:** Menu do cartão oferece «Mover exemplares» em localização vazia
- **Descrição:** O menu de três pontos do cartão da árvore (`LocationsScreen`, `LocationCard`, `DropdownMenu`) exibe o item «Mover exemplares» sempre, sem conferir `row.exemplarCount`. Ao tocar nele, a rota abre `LocationContents` com `mover=true`; o `LocationContentsViewModel.startSelection()` não verifica se há itens e entra no modo de seleção com a lista vazia (mostra o estado vazio, barra inferior «Mover 0 exemplares» desabilitada e botões de seleção). A `spec.md` (BR-824; FR-802/FR-803; cenário `T041-074`) diz que a ação «Mover exemplares» só aparece quando há exemplares no escopo e que, sem exemplares, a tela mantém o estado vazio existente e não oferece a ação. Observado por leitura estática de `LocationsScreen.kt` (linhas ~452–462) e `LocationContentsViewModel.kt` (`startSelection`); comportamento em tela a confirmar na Etapa 2.
- **Severidade:** Média
- **Prioridade:** P2
- **Data de abertura:** 2026-12-31
- **Data de correção:** 2027-01-01
- **Data de revalidação:** 2027-01-01
- **Funcionalidade afetada:** SPEC 041 — Movimentação em lote de exemplares
- **Requisito relacionado:** FR-803; BR-824; FR-802; CA-832
- **Teste relacionado:** `T041-074`, `T041-083`
- **Passos para reprodução:** 1. Criar localização vazia (sem exemplares, incluindo sublocalizações). 2. Na árvore (`Locations`), abrir o menu de três pontos do cartão dessa localização. 3. Tocar em «Mover exemplares».
- **Resultado esperado:** A ação não é oferecida quando não há exemplares no escopo (BR-824), ou o modo não abre com a lista vazia; a `spec.md` pede, ao mesmo tempo, que o menu do cartão inclua «Mover exemplares» (FR-803) — ver observação.
- **Resultado obtido:** Confirmado em execução (EV-002): `LocationsTest#acoesFrequentesFicamVisiveisEMenuTemMoverExemplaresEExcluir` usa cartão com `exemplarCount = 0` e confirma «Mover exemplares» no menu. Por leitura do código, `LocationContentsViewModel.startSelection()` não confere itens e abre o modo de seleção com a lista vazia (mostra o estado vazio e «Mover 0 exemplares» desabilitado). Na tela de conteúdo (sem o menu), a ação não aparece: `LocationContentsBatchSelectionTest#localizacaoVaziaNaoMostraMoverExemplares` OK.
- **Evidências:** `EV-002` (`evidencias/EV-002-instrumentados-funcionais.log`, `LocationsTest` 8/8 e `LocationContentsBatchSelectionTest` 25/25); leitura estática de `LocationsScreen.kt` e `LocationContentsViewModel.kt`.
- **Possível impacto:** Baixo em dados (nenhum dado é alterado; o usuário sai pelo Cancelar); inconsistência de UX/requisito em localização vazia. Observação: o item no menu atende FR-803; a divergência fica entre abrir o modo com zero exemplares e o estado vazio previsto em BR-824.
- **Correção aplicada (2027-01-01, autorizada):** `LocationsScreen.kt` oculta o item «Mover exemplares» do menu do cartão quando `row.exemplarCount == 0` (o menu mantém «Excluir»); `LocationContentsViewModel.kt` consome a flag `mover=true` apenas quando o primeiro conjunto de exemplares da localização não está vazio (em localização vazia o modo de seleção não abre); teste `LocationsTest#acoesFrequentesFicamVisiveisEMenuTemMoverExemplaresEExcluir` atualizado para localização com 2 exemplares e novo `menuDeLocalizacaoVaziaNaoOfereceMoverExemplares`; novo teste de VM `abrir com mover em localizacao vazia nao inicia selecao`.
- **Revalidação (2027-01-01):** `EV-014` — `LocationsTest` 9/9 OK (inclui o novo teste de menu vazio), `LocationBatchMoveViewModelTest` 15/15, `LocationsViewModelTest` 4/4, `LocationsMessageTextTest` 4/4; 0 falhas. `T041-074` e `T041-083` atualizados na matriz.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

### P-002 — KDoc de `ExemplarDependents` ficou acima de `ExemplarMoveRequest`

- **Identificador:** P-002
- **Título:** KDoc de `ExemplarDependents` ficou acima de `ExemplarMoveRequest`
- **Descrição:** Em `core/domain/.../repository/ItemRepositories.kt`, o bloco KDoc «Dependentes do exemplar, contados nas tabelas com FK `RESTRICT`…» ficou imediatamente acima de `ExemplarMoveRequest` (a nova classe foi inserida entre o comentário e `ExemplarDependents`). O comentário descreve a classe errada. Observado por leitura estática.
- **Severidade:** Baixa
- **Prioridade:** P3
- **Data de abertura:** 2026-12-31
- **Data de correção:** 2027-01-01
- **Data de revalidação:** 2027-01-01
- **Funcionalidade afetada:** SPEC 041 — Movimentação em lote de exemplares
- **Requisito relacionado:** NFR-807; NFR-813
- **Teste relacionado:** `T041-008` (documentação/revisão estática)
- **Passos para reprodução:** Abrir `core/domain/.../repository/ItemRepositories.kt` entre `ExemplarMoveRequest` e `ExemplarDependents`.
- **Resultado esperado:** Cada tipo com seu KDoc correspondente.
- **Resultado obtido:** O KDoc de `ExemplarDependents` precede `ExemplarMoveRequest`.
- **Evidências:** leitura estática — `ItemRepositories.kt` linhas ~103–116.
- **Possível impacto:** Nenhum em execução; apenas manutenibilidade/documentação.
- **Correção aplicada (2027-01-01, autorizada):** em `ItemRepositories.kt`, o KDoc «Dependentes do exemplar…» foi movido para imediatamente acima de `ExemplarDependents`; `ExemplarMoveRequest` mantém o seu próprio KDoc acima.
- **Revalidação (2027-01-01):** conferência por leitura do arquivo após a edição (`EV-014`); compilação JVM do app passou sem erros.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

## Observações de implementação (fora da AFTC; não são problemas da auditoria)

- Falhas instrumentadas pré-existentes, sem relação com a SPEC 041
  (`SettingsKeyboardFocusDeviceTest#fecharOLembreteDevolveOFocoAoCartao`,
  `HelpSequentialTest#ultimoCapituloNaoTemProximo`): propostas de correção em
  `docs/correcoes-falhas-regressao-2026-12-31.md` (T-REG-01, T-REG-02).
- `ExemplarDetailResponsiveTest#edicaoMantemCamposEBotoesEmTodasAsJanelasTemasEFontes`:
  não executado por queda do emulador; teste não usa o código alterado pela SPEC 041.
- `T063`: morte do processo não simulada; transação única e reconciliação cobertas por teste.

## Modelo de problema

### P-{{NNN}} — {{TITULO}}

- **Identificador:** P-{{NNN}}
- **Título:** {{TITULO}}
- **Descrição:** {{DESCRICAO}}
- **Severidade:** {{Crítica | Alta | Média | Baixa}}
- **Prioridade:** {{P0 | P1 | P2 | P3}}
- **Data de abertura:** {{DATA}}
- **Data de correção:** —
- **Data de revalidação:** —
- **Funcionalidade afetada:** SPEC 041 — Movimentação em lote de exemplares
- **Requisito relacionado:** {{REQUISITO}}
- **Teste relacionado:** {{IDS_MATRIZ}}
- **Passos para reprodução:** {{PASSOS}}
- **Resultado esperado:** {{ESPERADO}}
- **Resultado obtido:** {{OBTIDO}}
- **Evidências:** {{EV_IDS_E_CAMINHOS}}
- **Possível impacto:** {{IMPACTO}}
- **Estado da correção:** `ABERTO`
- **Estado da revalidação:** `NAO_REVALIDADO`
