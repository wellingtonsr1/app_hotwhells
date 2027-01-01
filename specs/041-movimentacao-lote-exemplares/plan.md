# Implementation Plan: Movimentação em Lote de Exemplares entre Localizações

**Branch**: `main` (feature em `specs/041-movimentacao-lote-exemplares/`) | **Date**: 2026-12-31 | **Spec**: [`spec.md`](spec.md)

**Input**: Feature specification from `specs/041-movimentacao-lote-exemplares/spec.md`

**Status**: plano, contratos e design elaborados; **decisões D-041-01…D-041-14 aprovadas em 2026-12-31**; implementação **não iniciada** (aguarda autorização expressa — G6)

## Summary

Adicionar movimentação em lote de exemplares OWNED a partir do detalhamento da localização (e pelo menu do cartão), reutilizando a listagem, a pesquisa e o padrão de seleção existentes, com escolha de destino (inclusive **Sem localização**), observação opcional, confirmação, transação única (`ExemplarRepository.moveMany`), um `movement` + trilha de auditoria por exemplar, e atualização reativa de listagens/contadores/Catálogo/históricos. O fluxo individual (ficha e Catálogo) permanece intacto. **Sem alteração de schema (v9), migração, backup ou dependência nova.**

## Technical Context

**Language/Version**: Kotlin (JVM 17); Android `minSdk 26` / `targetSdk 36` (fixa pela Constituição R.14/R.16)

**Primary Dependencies**: Jetpack Compose/Material 3, Room (SQLite), Hilt; JUnit/Compose UI Test/instrumentados já existentes — **nenhuma dependência nova**

**Storage**: Room — `AppDatabase.VERSION = 9` (37 entidades); `TransactionRunner.inTransaction` (Room `withTransaction`); `row_version` para concorrência; `movement` imutável; `history_entry` para auditoria; **sem migração**

**Testing**: unidade JVM (`core/domain`, `core/data`, `app`), Room em banco isolado, Compose UI Test/instrumentado, regressão existente, medição de desempenho em AVD API 36

**Target Platform**: Android 8+ (`minSdk 26`); offline-first; classes de janela compacta/média/expandida; retrato/paisagem

**Project Type**: aplicativo Android (mobile) em multi-módulos (`app`, `core/domain`, `core/data`)

**Performance Goals**: metas provisórias (NFR-801; medir e registrar): busca sobre 1.000 ≤ 300 ms; abertura do modo de seleção ≤ 1 s; lote de 100 ≤ 2 s; lote de 1.000 ≤ 10 s (AVD API 36), sem ANR/bloqueio da thread principal

**Constraints**: offline; sem permissões novas; sem dependência nova; sem schema/migração (v9); sem rota nova; sem ponto novo no Catálogo; movimentação individual inalterada (impeditiva); dados sensíveis fora de logs

**Scale/Scope**: acervo até 10.000 exemplares; operação de 1 a 1.000+ exemplares; 2 telas existentes alteradas (`LocationContents`, `Locations`) + ficha (extração neutra) + navegação/strings/ajuda

**Stack decisions**: sem decisões abertas de stack. Todas as decisões foram aprovadas em 2026-12-31: D-041-01, 04, 06 e 10 na clarificação; D-041-02, 03, 05, 07, 08, 09, 11, 12, 13 e 14 em bloco (opção A).

## Constitution Check

| Princípio | Conformidade | Como |
|---|---|---|
| Art. I — Integridade dos dados (I.1–I.13) | OK | Distinção modelo/variante/exemplar intocada; transação única; FK ativas; `movement`/`history_entry`; preservação de dados; sem migração destrutiva; concorrência por `row_version`; testes de integridade. |
| Art. II — Modularidade | OK | Regra no repositório/domínio; UI sem regra; helper compartilhado entre individual e lote; sem duplicação; consulta/lista única; extensão aditiva. |
| Art. III — Segurança/privacidade | OK | Offline; sem permissões novas; sem dados sensíveis em logs; erros tipados sem exceção técnica. |
| Art. IV — Usabilidade/idioma/acessibilidade | OK | pt-BR; feedback explícito; confirmação de operação; alvos ≥ 48 dp; TalkBack/contraste/fonte; estado de seleção sem depender de cor. |
| Art. V — Qualidade/testes | OK | Unidade + integração Room real + instrumentados + regressão; sem resultado fictício; metas de desempenho medidas; estados/regras testáveis sem UI. |
| Art. VI — Extensão/independência | OK | Offline; sem serviço externo; IDs UUID locais; backup preservado. |
| Art. VII — Responsividade | OK | Declaração por classe de janela na spec e no contrato de UI; componentes adaptáveis/reutilizados; barras/insets; testes por classe de janela. |
| R.4/R.5 — Dependências | OK | Nenhuma dependência nova; decisão arquitetural é aditiva e registrada nesta SPEC; sem emenda à Constituição. |
| R.7 — Volume/desempenho | OK | 10.000 exemplares de acervo; metas provisórias declaradas e a medir. |
| R.8 — Banco/transações/FK/migrações | OK | v9; transação; FK; nenhuma migração. |
| R.12 — Ciclo de vida | OK | Operação no `viewModelScope` + Room suspenso (fora da main); sobrevive a rotação; estado em `SavedStateHandle`. |

Sem violações. Nenhuma exceção (G.5) necessária.

**Re-check pós-Fase 1 (design)**: após `research.md`, `data-model.md`, `contracts/` e `quickstart.md`, nenhuma violação permanece. As clarificações de 2026-12-31 (D-041-01, D-041-04, D-041-06, D-041-10 e toque na linha em FR-811) e a aprovação em bloco das demais decisões (2026-12-31, opção A) não alteram o alinhamento. Nada em Complexity Tracking.

## Project Structure

### Documentação desta feature

```text
specs/041-movimentacao-lote-exemplares/
├── spec.md                  # requisitos, regras, critérios, cenários, riscos
├── research.md              # base analisada, decisões D-041-01…14 (todas aprovadas em 2026-12-31)
├── data-model.md            # modelo reutilizado, extensão de leitura, transação, invariantes
├── plan.md                  # este arquivo
├── quickstart.md            # roteiro de validação futura
├── analysis.md              # consistência (G5)
├── PROGRESSO.md             # registro incremental/retomada desta elaboração
├── contracts/
│   ├── ui-contract.md       # fluxo, telas/estado, textos, acessibilidade, classes de janela
│   └── data-contract.md     # moveMany, leitura estendida, erros, transação, testes
├── checklists/
│   └── requirements.md      # checklist de qualidade da especificação
└── tasks.md                 # fases e tarefas (gerado em 2026-12-31)
```

### Código-fonte (previsão — nada alterado nesta tarefa)

```text
core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── model/LocationModels.kt               # InventoryItem + locationId/rowVersion (defaults)
└── repository/ItemRepositories.kt        # ExemplarMoveRequest; ExemplarRepository.moveMany

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── db/dao/InventoryDao.kt                # LocationDao.observeContents + location_id/row_version; InventoryRow
├── mapper/LocationMappers.kt             # mapeia locationId/rowVersion
└── repository/ExemplarRepositoryImpl.kt  # helper applyMove (move + moveMany); moveMany transacional

app/src/main/kotlin/br/com/diecastcollector/
├── feature/locations/LocationContentsViewModel.kt   # estado do modo de seleção, filtro, validação, execução, mensagens
├── feature/locations/LocationContentsScreen.kt      # modo seleção, checkbox/linha, barras, sheet destino, confirmação, descarte
├── feature/locations/LocationsScreen.kt             # menu do cartão: Mover exemplares
├── feature/locations/LocationsViewModel.kt          # (se necessário: navegação/mensagem do menu)
├── feature/catalog/ExemplarDetailScreen.kt          # extração neutra do campo de destino (D-041-07)
├── ui/components/LocationTargetField.kt (ou feature/locations)  # seletor reutilizável com caminho hierárquico
├── navigation/AppNavHost.kt                         # argumento opcional `mover` em locations/{locationId}
└── res/values/strings.xml                           # chaves/plurais location_batch_*

app/src/main/java/br/com/diecastcollector/feature/help/ (e manual em specs/002-manual-usuario/)
└── atualização textual dos tópicos existentes na implementação (sem rota nova)

Testes previstos:
- core/data/src/test/.../ExemplarRepositoryTest.kt        # moveMany (adicionar casos)
- core/data/src/test/.../LocationRepositoryTest.kt        # observeContents/leitura estendida (adicionar caso)
- app/src/test/.../feature/locations/LocationBatchMoveViewModelTest.kt   # estado/seleção/filtro/validação/mensagens
- app/src/test/.../feature/locations/LocationBatchMoveRulesTest.kt       # funções puras (agrupamento, plural, mesma origem)
- app/src/androidTest/.../feature/locations/LocationContentsBatchSelectionTest.kt  # UI/acessibilidade/janelas
- regressão existente: Localizações, Etiquetas, Ficha/ExemplarDetail, Backup, Relatórios, HelpContextualCoverageTest
```

**Structure Decision**: manter a estrutura multi-módulo existente (`app`, `core/domain`, `core/data`); a funcionalidade estende a tela de conteúdo e o ViewModel de Localizações existentes (modo de seleção embutido) e o repositório/leitura atuais; nenhuma tela, rota, módulo ou tabela nova; a ficha do exemplar só recebe extração neutra do campo de destino.

### Integrações (previsão)

- **Localizações**: `LocationsScreen` (menu), `LocationContents*` (tela/fluxo), árvore/contadores via Flows existentes. `LocationRepositoryImpl` não muda.
- **Exemplares/Ficha**: `ExemplarRepository.moveMany` (novo) e helper; `MoveSheet`/sheet individual preservado.
- **Catálogo**: nenhuma alteração; consultas existentes refletem `location_id` (flows/recarregamento ao abrir).
- **Histórico**: `movement` por exemplar; `MovementRow`/`observeByExemplar` inalterados.
- **Etiquetagem/Relatórios/Backup/Anúncios/Negociações/Financeiro/Comprovantes**: intocados; testes de regressão e cenários de integração.

## Complexity Tracking

Nenhuma violação da Constituição; nada a justificar (sem exceção G.5).

## Phase 0: Outline & Research

`research.md` gerado (situação atual, necessidade, alternativas, vantagens/desvantagens, impactos, riscos, recomendação e status): base analisada, 10 fatos confirmados e decisões **D-041-01…D-041-14**. **Status**: D-041-01…D-041-14 aprovadas em 2026-12-31 (D-041-01, 04, 06 e 10 na clarificação; as demais em bloco, opção A). Nenhum `NEEDS CLARIFICATION` remanescente de stack.

## Phase 1: Design & Contracts

Artefatos gerados: [`data-model.md`](data-model.md), [`contracts/ui-contract.md`](contracts/ui-contract.md), [`contracts/data-contract.md`](contracts/data-contract.md) e [`quickstart.md`](quickstart.md) — modelo reutilizado, extensão de leitura (sem schema), contrato de `moveMany`/erros/transação, fluxo de UI/estado/textos, acessibilidade, classes de janela e roteiro de validação futura. Reavaliação constitucional pós-design: sem violações.

## Detalhamento de integração

### 1. Domínio (`:core:domain`)
- `InventoryItem` com `locationId`/`rowVersion` (defaults).
- `ExemplarMoveRequest` e `ExemplarRepository.moveMany(requests, toLocationId, note): DomainResult<Int>` (assinatura aditiva).
- Funções puras de apoio (testáveis): agrupar seleção por origem (para o resumo), normalizar `note`, decidir ações de seleção conforme filtro, validar mesma origem (pode ficar no VM/impl; preferir helpers testáveis).

### 2. Dados (`:core:data`)
- `observeContents`: duas colunas a mais; `InventoryRow`/mapper.
- `ExemplarRepositoryImpl`: extrair `applyMove` privado (usado por `move` e `moveMany` sem alterar `move`); `moveMany` em uma transação, validações da tabela do contrato, inserção de `movement` e auditoria; `mapError` existente.
- Nenhum método novo em `LocationRepository`; nenhuma alteração em `AppDatabase`, `DatabaseSchema`, backup, relatórios ou financeiro.

### 3. Interface e integração (`:app`)
- `LocationContentsViewModel`: estado do modo (seleção/filtro/destino/observação/execução/mensagens), ações, reconciliação, execução única; `SavedStateHandle`; injeção de `ExemplarRepository` (já há `LocationRepository`).
- `LocationContentsScreen`: modo seleção na mesma grade; `Checkbox`/`toggleable`; ações de seleção; `Scaffold.bottomBar` com contagem + botão principal; sheet de destino (seletor extraído do `MoveSheet` com caminho hierárquico + observação); diálogo de confirmação (origem única/múltipla); diálogo de descarte; snackbar de sucesso/erro.
- `LocationsScreen`: item «Mover exemplares» no menu do cartão → `LocationContents.routeFor(locationId, mover = true)`; `AppNavHost` lê o argumento opcional.
- `ExemplarDetailScreen`: extração neutra do campo de destino (D-041-07) — o comportamento individual não muda (textos, ordem, opções).
- `strings.xml`: novas chaves `location_batch_*` e plurais; reutilização das existentes.

### 4. Integrações, privacidade e documentação
- Nenhuma alteração em anúncios/negociações/comprovantes/financeiro/relatórios/backup/etiquetagem; testes de regressão cobrem.
- Sem permissões novas; logs sem dados sensíveis.
- Ajuda contextual (tópicos existentes de Localizações/Exemplares) e manual do usuário atualizados na implementação (tarefa própria), sem rota nova.

## Fase 2 — Estratégia de testes (para `tasks.md`)

1. **Unidade (JVM)**: estado/seleção/filtro/mesma origem/agrupamento/plural/mensagens (VM com fakes; funções puras); normalização de `note`.
2. **Dados (Room isolado)**: `moveMany` 1/10/90/100/1.000; múltiplas origens; Sem localização; observação; rollback (falha de histórico/constraint); `StaleWrite`; exemplar não OWNED; destino arquivado/inexistente; duplicados; `row_version`; integridade (`foreign_key_check`); preservação de `exemplar.notes`/demais tabelas; regressão de `move`.
3. **UI (instrumentado)**: fluxo completo (botão e menu), pesquisa/seleção preservada, selecionar resultados × todos, sem resultado, destino/Sem localização, observação, confirmação (origem única/múltipla), sucesso/erro, cancelar/descartar, rotação, TalkBack, fonte 200%, tema escuro, compacta/média/expandida e paisagem, barra fixa não cobre o último item.
4. **Regressão**: suítes JVM existentes; instrumentados de Localizações/Etiquetas; fluxo individual da ficha/Catálogo; backup/restauração; relatórios; `HelpContextualCoverageTest`.
5. **Desempenho**: teste/medição com 1.000 itens (busca, seleção, lote), registrar tempos (NFR-801/V.8); sem declarar atendido sem medição.
6. **AFTC futura**: usar `T041-001…T041-093` e a matriz de rastreabilidade; dados fictícios/ambiente isolado.

## Riscos e mitigação no plano

Ver `spec.md` (R-041-01…R-041-11). Principais: regressão na individual (impeditivo; testes de UI/regressão e extração neutra); pesquisa/lista (mesmos componentes/predicado); leitura estendida (defaults + testes); ajuda (sem rota nova); desempenho (medir); concorrência (transação + `row_version`).

## Entregáveis e portões

- **Elaborados**: `spec.md`, `research.md`, `data-model.md`, `contracts/`, `plan.md`, `quickstart.md`, `tasks.md`, `analysis.md`, `checklists/requirements.md`, `PROGRESSO.md`.
- **Confirmado**: decisões D-041-01…D-041-14 aprovadas em 2026-12-31 (G2/G3 atendidos).
- **Pendente**: autorização expressa para implementar (G6). Nenhum código, banco, migração, dependência ou dado real foi alterado.
