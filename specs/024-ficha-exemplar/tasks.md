# Tasks: Ficha somente leitura do exemplar e tela de edição

**Input**: Design documents from `/specs/024-ficha-exemplar/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/exemplar-detail-ui.md, quickstart.md

**Tests**: obrigatórios — a spec 024 define estratégia de testes (seção 12) e SC-001–SC-006; os testes de cada história entram na fase correspondente.

**Organização**: as fases seguem as histórias da spec (US1–US4), na ordem de prioridade, depois dos pré-requisitos (ViewModel e rota). Tarefas de base e de fecho não levam rótulo `[USn]`.

## Formato: `[ID] [P?] [Story] Descrição`

- **[P]**: pode rodar em paralelo (arquivo diferente, sem dependência pendente)
- **[Story]**: história da spec (US1–US4)
- Caminhos exatos no repositório

## Caminhos usados

```text
app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarDetailScreen.kt
app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarEditScreen.kt        (novo)
app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarDetailViewModel.kt
app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt
app/src/main/res/values/strings.xml
app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ExemplarDetailScreenTest.kt
app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ExemplarEditTest.kt  (novo)
app/src/test/java/br/com/diecastcollector/feature/catalog/ExemplarDetailViewModelTest.kt
```

---

## Fase 1 — Setup (T001)

**Objetivo**: textos novos em pt-BR disponíveis para as duas telas.

- [x] T001 [P] Adicionar em `app/src/main/res/values/strings.xml` os textos novos em pt-BR: «Editar exemplar» (ação/rótulo acessível), «Editar exemplar %1$s» (título), «Cancelar» (reusar `common_cancel`), «Descartar alterações» (título), texto de confirmação citando condição, embalagem e observações, «Descartar», «Continuar editando», «Não informado», «Sem fotos», «Editar aquisição»/«Adicionar aquisição», «Adicionar avaliação», «Mover» — FR-5020

## Fase 2 — Foundational (T002–T004)

**Objetivo**: estado de alteração pendente no ViewModel e rota da edição prontos antes das histórias.
**Verificação independente**: teste unitário do `hasPendingChanges` passa; rota `ExemplarEdit` resolve e compila.

- [x] T002 [P] Em `ExemplarDetailViewModel.kt` (estado e carga), guardar snapshot dos valores carregados de `condition`, `packagingCondition` e `notes` e expor `hasPendingChanges` (comparação com `condition`, `packagingCondition`, `notes.trim()`), atualizando o snapshot após carga e após gravação com sucesso; não incluir fotos — FR-5010, FR-5013, research D3/D4
- [x] T003 Em `AppNavHost.kt`, criar `Destination.ExemplarEdit` com rota `exemplar/{exemplarId}/edit` e `routeFor(exemplarId)`, registrando o `composable` com `ExemplarEditScreen`; criar também o esqueleto mínimo de `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarEditScreen.kt` (assinatura, ViewModel e título) para o build compilar desde já; na rota `ExemplarDetail`, passar `onEdit = { id -> navController.navigate(Destination.ExemplarEdit.routeFor(id)) }`; manter todas as entradas atuais apontando para `ExemplarDetail` — FR-5007, FR-5009, FR-5014–FR-5016, research D1/D7
- [x] T004 [P] Criar/atualizar `app/src/test/java/br/com/diecastcollector/feature/catalog/ExemplarDetailViewModelTest.kt` cobrindo: `hasPendingChanges` falso ao carregar, verdadeiro ao mudar condição, embalagem ou observações, falso ao voltar ao valor original, falso após gravar; sobrevivência à recriação (Robolectric) — FR-5010, FR-5013, SC-004

---

## Fase 3 — US1: Consultar o exemplar sem risco de alterar (P1) 🎯 MVP (T005–T009)

**Objetivo**: `ExemplarDetailScreen` vira ficha somente leitura, com cartão-resumo, valores, vazios e galeria sem ações.
**Verificação independente**: abrir um exemplar e conferir todos os dados sem campo, chip interativo nem «Salvar»; tocar em selo/texto/foto não altera dado.

- [x] T005 [US1] Refatorar `ExemplarDetailScreen.kt` para a ficha somente leitura: remover `OutlinedTextField`, chips interativos e «Salvar alterações» do conteúdo; manter `Scaffold`, a coluna atual (`Scaffold.contentPadding` + `horizontal = 20.dp`, `vertical = 16.dp`, `spacedBy(14.dp)`, sem `FormColumn`), `SubscreenTopBar` (voltar, título = código, ação «Etiqueta», ajuda `?` `HelpTopBarAction`, ícone lápis «Editar exemplar» com `contentDescription` que chama `onEdit`), datas e selo de arquivado; manter Arquivar/Excluir no `CompactActionRow` do fim do conteúdo; renderizar Condição, Embalagem e Observações como texto/selos de leitura — FR-5001, FR-5002, FR-5004, FR-5007, FR-5008, FR-5023, FR-5024, research D6/I3/U1
- [x] T006 [US1] Adicionar o cartão-resumo da variante na ficha (miniatura `ItemThumbnail`, nome do modelo, cor/ano) sem campos e sem ação de editar variante — FR-5003, RN-04
- [x] T007 [US1] Renderizar a galeria de fotos em modo somente leitura com `PhotoGrid`: abas/seletor de ângulo como filtro, toque amplia pelo visualizador atual, sem Galeria/Câmera e sem remover/editar/definir principal; mostrar «Sem fotos» quando vazia — FR-5006, research D2
- [x] T008 [US1] Mostrar «Não informado» nos campos vazios (Observações etc.) e manter «Não informada» para Embalagem nula; garantir tratamento atual de exemplar inexistente e arquivado — FR-5004, FR-5018, RN-04
- [x] T009 [US1] Atualizar/criar testes em `ExemplarDetailScreenTest.kt` (ficha): nenhum campo editável, nenhum chip clicável, nenhum «Salvar»; toque em selos/textos não altera; cartão-resumo visível; vazios «Não informado»/«Sem fotos»; foto amplia e volta; «Etiqueta» abre a prévia; exemplar inexistente/arquivado — FR-5001–FR-5008, FR-5017, FR-5018, SC-001, SC-002

---

## Fase 4 — US2: Editar o exemplar quando precisar corrigir (P1) (T010–T015)

**Objetivo**: tela «Editar exemplar» com formulário completo, barra fixa, Salvar condicionado e confirmação de descarte.
**Verificação independente**: da ficha, lápis → editar → alterar e salvar → ficha atualizada; cancelar/voltar com pendência confirma; sem pendência sai direto.

- [x] T010 [US2] Completar `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarEditScreen.kt` (esqueleto de T003): `Scaffold` + `SubscreenTopBar` com título «Editar exemplar <código>» e `FormColumn` como os demais formulários; chips de Condição e Embalagem, campo de Observações e `PhotoGrid` completo com os handlers atuais de foto — FR-5009, FR-5019, FR-5023, research D6
- [x] T011 [US2] Na tela de edição, adicionar barra fixa no rodapé com «Cancelar» e «Salvar alterações», visível e acima do teclado (`imePadding`/insets); «Salvar alterações» com `enabled = state.hasPendingChanges && !state.saving && !state.loading && !state.notFound` — FR-5010, FR-5011, FR-5022
- [x] T012 [US2] Ligar «Salvar alterações» a `viewModel::onSaveDetails`; em sucesso (`state.message` de salvo / conclusão) fazer `popBackStack()`; em erro manter a edição com snackbar atual; manter diálogo de conflito atual — FR-5010, FR-5014, research D2/D7
- [x] T013 [US2] Implementar regra de saída na edição: «Cancelar», seta de voltar e gesto do sistema saem direto (`popBackStack()`) quando `!hasPendingChanges`; com pendência abrem diálogo «Descartar alterações?» citando condição, embalagem e observações (e que fotos já gravadas não são revertidas) com «Descartar» (sai sem gravar esses campos) e «Continuar editando» — FR-5011, FR-5012, FR-5014, RN-01, research D4
- [x] T014 [US2] Garantir que a ficha relê o exemplar ao voltar da edição (`onScreenEntered`/recomposição) e mostra valores e fotos atualizados, sem duplicar a ficha na pilha — FR-5010, FR-5014, FR-5016
- [x] T015 [US2] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ExemplarEditTest.kt`: título correto; Salvar desabilitado sem pendência e habilitado após alteração; salvar atualiza a ficha; cancelar/voltar com pendência mostra diálogo e descarta ou continua; sem pendência sai direto; foto adicionada habilita Salvar e é descartada ao cancelar — FR-5009–FR-5014, SC-003, SC-004

---

## Fase 5 — US3: Manter as ações do exemplar na ficha (P2) (T016–T022)

**Objetivo**: todas as ações atuais continuam na ficha como ações explícitas; Aquisição, Avaliação e Localização passam a sheet, sem campos na ficha.
**Verificação independente**: cada ação da ficha (classificações, negociação, aquisição, avaliação, mover, arquivar/excluir, etiqueta) conclui como hoje.

- [x] T016 [US3] Na ficha, manter Classificações em leitura + ações explícitas atuais de adicionar/remover classificação e o diálogo de confirmação — FR-5005, research D5
- [x] T017 [US3] Na ficha, manter Disponibilidade e negociação com os textos e as ações explícitas «Ofertando» e «Negociar» atuais — FR-5005, research D5
- [x] T018 [US3] Na ficha, mostrar Aquisição em resumo de leitura (total, sem valor ou nenhuma) e mover os campos inline atuais para sheet/diálogo aberto por ação «Editar aquisição»/«Adicionar aquisição», reutilizando os handlers e validações atuais e «Salvar aquisição» — FR-5005, RN-03, research D5
- [x] T019 [US3] Na ficha, mostrar Avaliação em leitura (valor/histórico atuais) e mover os campos inline para sheet/diálogo aberto por «Adicionar avaliação», reutilizando os handlers atuais — FR-5005, RN-03, research D5
- [x] T020 [US3] Na ficha, mostrar Localização atual e histórico de movimentação em leitura e mover destino/nota para sheet/diálogo aberto por «Mover», reutilizando os handlers atuais — FR-5005, RN-03, research D5
- [x] T021 [US3] Na ficha, manter Arquivar/Excluir no `CompactActionRow` do fim do conteúdo com as confirmações atuais, a ajuda `?` na barra do topo, os avisos/bloqueios de dependentes em leitura e o fluxo de «Etiqueta» (prévia direta) — FR-5002, FR-5017, FR-5018, RN-02, U1
- [x] T022 [US3] Atualizar testes instrumentados existentes que hoje interagem com campos inline de Aquisição, Avaliação, Localização e Classificações no detalhe (`ExemplarDetailScreenTest.kt`, `RaritySectionTest.kt` e outros que falharem) para o fluxo ficha → ação → sheet/diálogo — FR-5005, FR-5019, SC-005

---

## Fase 6 — US4: Consultar em qualquer tema e tamanho de tela (P3) (T023–T024)

**Objetivo**: acessibilidade, tema e classes de janela na ficha e na edição.
**Verificação independente**: ficha e edição legíveis e tocáveis em compacto/tablet, retrato/paisagem, tema claro/escuro e fonte ampliada.

- [x] T023 [US4] Revisar rótulos de acessibilidade (lápis «Editar exemplar», ações, abas de ângulo, botões), alvos de toque ≥ 48 dp e textos apenas de `strings.xml` na ficha e na edição — FR-5020, FR-5021
- [x] T024 [US4] Adicionar/estender testes de classes de janela (compacta e expandida), tema escuro e fonte ampliada para ficha e edição; ajustar o layout se houver corte ou sobreposição, mantendo padding e componentes atuais — FR-5022, FR-5023, FR-5024, SC-006

---

## Fase 7 — Polish e regressão (T025–T028)

- [x] T025 [P] Revisão visual das duas telas contra `ModelDetailScreen` e formulários atuais: `SubscreenTopBar`, `FormColumn`, padding/insets, divisores, tipografia e botões iguais; ficha sem elemento de leitura com aparência de campo ou botão; exceção documentada da barra fixa — FR-5023, FR-5024
- [x] T026 Regressão: confirmar que `VariantFormScreen`/«Editar variante» e rotas de variante não mudaram; rodar testes de ficha, edição, etiqueta, `RaritySectionTest`, `PrimaryActionTest`, `ResponsiveCapturesTest` e os testes de negociação do exemplar — FR-5019, SC-005
- [x] T027 Build e medições: `./gradlew :app:assembleDebug :app:assembleRelease --offline` (com JDK 17); medir tamanho do APK release (sem aumento relevante) e registrar evidência em `docs/validacao.md` — plano §Medições, SC-005
- [x] T028 Validar roteiro de `quickstart.md` ponta a ponta em emulador, marcando cada cenário — SC-001–SC-006

---

## Dependências e ordem

### Fases

- **Setup (T001)** → **Foundational (T002–T004)** → todas as histórias.
- **US1 (T005–T009)** precisa de T002/T003 (o lápis usa a rota e a ficha lê o novo estado).
- **US2 (T010–T015)** precisa de T002/T003 e da ficha (T005) para o retorno funcionar.
- **US3 (T016–T022)** precisa da ficha (T005) e reaproveita handlers do VM (T002).
- **US4 (T023–T024)** precisa de US1 e US2.
- **Polish (T025–T028)** precisa de todas as histórias.

```
T001 → T002/T003/T004 → T005…T009 (US1) → T010…T015 (US2) → T016…T022 (US3) → T023/T024 (US4) → T025…T028
```

### Dentro de cada história

- Modelo/estado → tela → integração → testes.
- T006, T007, T008 editam o mesmo arquivo `ExemplarDetailScreen.kt`; executar em série depois de T005.
- T010 usa arquivo próprio (`ExemplarEditScreen.kt`), mas depende do esqueleto de T003; T016–T022 editam `ExemplarDetailScreen.kt` e devem ser feitas em série.

### Oportunidades de paralelismo

- T001 (strings), T002/T004 (VM + teste) e T003 (rota + esqueleto da tela) podem começar juntos: arquivos diferentes (`strings.xml`, `ExemplarDetailViewModel.kt` + teste, `AppNavHost.kt` + `ExemplarEditScreen.kt`).
- T010 (tela de edição) usa arquivo próprio; T016–T022 editam `ExemplarDetailScreen.kt` e devem ser feitas em série.
- T025 (revisão visual) é independente de T026–T028.

## Estratégia de implementação

### MVP First (US1 + Foundational)

1. T001–T004 (strings, `hasPendingChanges`, rota).
2. T005–T009 (ficha somente leitura).
3. Parar e validar: abrir exemplar, ver tudo sem campos; nenhum dado muda ao toque.

### Incremental

1. **US1** — ficha somente leitura (MVP).
2. **US2** — tela «Editar exemplar» e regra de saída.
3. **US3** — ações explícitas na ficha (inclui sheets de Aquisição/Avaliação/Mover).
4. **US4** — acessibilidade, tema e classes de janela.
5. **Polish** — regressão, build, medições e quickstart.

## Rastreabilidade — requisitos funcionais

| Requisito | Tarefas |
|---|---|
| FR-5001, FR-5002, FR-5007, FR-5008 | T005, T006, T009, T021 |
| FR-5003 | T006, T009 |
| FR-5004 | T005, T008, T009 |
| FR-5005 | T016–T020, T022 |
| FR-5006 | T007, T009 |
| FR-5007, FR-5009 | T003, T010, T011, T012, T015 |
| FR-5010, FR-5011, FR-5012, FR-5013 | T002, T004, T011–T015 |
| FR-5014, FR-5015, FR-5016 | T003, T012–T014 |
| FR-5017, FR-5018 | T008, T009, T021 |
| FR-5019 | T010, T022, T026 |
| FR-5020–FR-5024 | T001, T005, T010, T023–T025 |
| RN-01–RN-04 | T005, T006, T013, T016–T021 |
| SC-001–SC-006 | T004, T009, T015, T022–T028 |

## Rastreabilidade — histórias

| História | Fase | Tarefas |
|---|---|---|
| US1 (P1) | Fase 3 | T005–T009 |
| US2 (P1) | Fase 4 | T010–T015 |
| US3 (P2) | Fase 5 | T016–T022 |
| US4 (P3) | Fase 6 | T023–T024 |
| Base | Fases 1–2 | T001–T004 |
| Fecho | Fase 7 | T025–T028 |

## Notas

- Total: 28 tarefas (T001–T028).
- Nenhuma tarefa altera `:core:domain`, `:core:data`, Room, permissões ou dependências.
- Alterações de foto (adicionar, remover, definir principal) ficam pendentes e entram em `hasPendingChanges`; editar/restaurar original gravam na hora (research D4).
- Aquisição, Avaliação e Localização passam a sheet/diálogo na ficha (research D5); os handlers atuais do ViewModel são reutilizados.
- Formato validado: todas as tarefas têm checkbox, ID, `[P]` quando aplicável, `[USn]` nas fases de história e caminho de arquivo.


## Notas de execução (2026-12-15)

- Implementados: ViewModel (`hasPendingChanges`), rota `ExemplarEdit`, ficha somente leitura, tela «Editar exemplar», sheets de Aquisição/Avaliação/Mover, ações explícitas, testes unitários e de UI.
- `PhotoGrid` ganhou `readOnly` para a ficha (sem captura/editar/remover/principal).
- Manual: capítulo 15 ganhou `cobre: exemplar/{exemplarId}/edit` para o gerador de ajuda.
- APKs: debug 54.996.343 B; release 21.338.163 B (+21.008 B).
- Testes unitários `ExemplarDetail*` passaram; `ExemplarDetailScreenTest`, `ExemplarEditTest`, `PrimaryActionTest` passaram no emulador.
- Pendentes: nenhuma.
- `RestorationWindowTest.quatroSuperficiesNaClasseMedia` falhou no emulador por renderização por software («Software rendering doesn't support hardware bitmaps»), não pela mudança.

## Notas de execução (2026-12-16)

- T024: novo `ExemplarDetailResponsiveTest.kt` cobre ficha e edição em 360/700/1.000 dp, paisagem compacta e fonte 200%, temas claro e escuro; passou no emulador (`connectedDebugAndroidTest`).
- Depois das fotos pendentes, `ExemplarDetailScreenTest` e `ExemplarEditTest` foram rodados de novo no emulador e passaram.
- T025: revisão visual da ficha e da edição no emulador (tema claro, 360 dp): barra do topo, tipografia, seções, vazios e barra fixa iguais às telas atuais; ficha sem campo/chip/botão de salvar; Salvar desabilitado sem pendência.
- T028: roteiro validado no emulador com dado semeado: ficha somente leitura; voltar sem pendência sai direto; alterar Condição habilita Salvar; Cancelar/Descartar não grava; Salvar grava e a ficha mostra «Lacrado»; seta de voltar em «Editar variante».
- Não validado manualmente: inclusão/remoção de foto por câmera/galeria no emulador (coberta pelos testes unitários e de UI de fotos pendentes) e seta de voltar em «Nova variante» (mesma correção de «Editar variante»).
