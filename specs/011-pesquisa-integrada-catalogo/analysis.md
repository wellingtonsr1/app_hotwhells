# Análise de consistência — Pesquisa integrada ao Catálogo

**Portão**: G5 (constituição v1.3.0 — G4, V.1, V.4, V.10, II.5, VII.14)
**Feature**: `011-pesquisa-integrada-catalogo`
**Data da análise**: 2026-12-01 · **Revisão desta gravação**: 2026-12-01 (pós-remediação)
**Artefatos analisados**: [`spec.md`](./spec.md), [`plan.md`](./plan.md), [`tasks.md`](./tasks.md), [`checklists/requirements.md`](./checklists/requirements.md) e `.specify/memory/constitution.md`
**Escopo**: leitura e escrita apenas em documentação. Nenhum arquivo de produção foi alterado por esta análise.

> **Método**: inventário de FR/NFR/SC da spec, mapeamento requisito → tarefa em `tasks.md`, extração das regras MUST da constituição e passes de detecção (duplicação, ambiguidade, subespecificação, alinhamento constitucional, lacunas de cobertura, inconsistência). As verificações de formato foram feitas por comando: `24` tarefas (`T901`–`T924`), todas no padrão `- [ ] [ID] [P?] [Story] descrição — arquivo`, todas com **Aceite**, **Teste**, **Janela** e **Evidência**; `0` ids duplicados; fases 1, 2 e 7 sem `[USn]`. Scripts do Spec Kit não executam neste ambiente (`pwsh` ausente) e `.specify/extensions.yml` não existe, então nenhum hook foi despachado.

---

## 1. Achados e estado atual

| ID | Categoria | Severidade | Local original | Achado | Estado |
|----|-----------|------------|----------------|--------|--------|
| I1 | Inconsistência | HIGH | spec.md D-02; plan.md D-02; tasks T910/T911/T913 | «Busca avançada» existia no plano e nas tarefas sem requisito correspondente na spec | **RESOLVIDO** — FR-938 e SC-917 criados; US2 cenário 6; D-02 reescrita; matriz de rastreabilidade atualizada; `plan.md` e `tasks.md` citam FR-938 |
| I2 | Inconsistência | HIGH | tasks Fase 6 (T917–T919) | Três tarefas com `[P]` editando o mesmo `CatalogSearchScreenTest.kt`, contra a própria regra do documento | **RESOLVIDO** — `[P]` removido de T918 e T919; Fase 6 declarada em série; seção de paralelismo e exemplo ajustados |
| I3 | Inconsistência | MEDIUM | tasks §Dependências (Fases 5 e 6) | O grafo não citava T909, que cria o arquivo estendido por T916–T920 | **RESOLVIDO** — Fase 5 e Fase 6 apontam T909 |
| I4 | Lacuna de cobertura | MEDIUM | FR-917 | Sem prova de semântica para leitor de tela da mensagem de nenhum resultado e dos cartões | **RESOLVIDO** — T913: `mensagemDeNenhumResultadoTemSemantica`, `resultadosMantemDescricaoSemantica` |
| I5 | Lacuna de cobertura | MEDIUM | FR-913 | «Item arquivado continua fora da listagem» sem teste | **RESOLVIDO** — T905: `itemForaDaListaNaoEReintroduzido` (fake devolve id de variante ausente de `observeSummaries`) |
| I6 | Lacuna de cobertura | MEDIUM | NFR-902, SC-915 | Nenhuma prova de digitação sem perda de caracteres; T923 mede consulta, não digitação | **RESOLVIDO** — T909: `digitacaoRapidaNaoPerdeCaracteres` (20 caracteres, termo completo); SC-915 coberto ainda por `listaNaoPiscaAoTrocarTermo` (T916) |
| I7 | Lacuna de cobertura | MEDIUM | spec §Edge Cases | Toque duplo na lupa, termo só com espaços, caracteres especiais/termo longo e processo encerrado sem tarefa de prova | **RESOLVIDO** — T909 (`toqueDuploNaLupaNaoDuplicaCampoNemHistorico`) e T905 (`termoSoComEspacosTratadoComoVazio`, `termoSemTokenNaoQuebra`, `termoMuitoLongoNaoQuebra`, `processoEncerradoVoltaAoEstadoNormal`) |
| I8 | Inconsistência | LOW | tasks T915; plan.md árvore | `CatalogSearchFlowTest.kt` proposto em `feature/catalog`, divergindo dos demais testes de fluxo | **RESOLVIDO** — movido para `br.com.diecastcollector` (pacote raiz) em T915, na árvore e nos comandos |
| I9 | Inconsistência | LOW | tasks T922 | Classes citadas sem nome completo, em pacotes diferentes | **RESOLVIDO** — T922 lista os FQCNs dos nove testes |
| D2 | Duplicação | LOW | plan §Testes planejados × tasks T909 | `primeiroCaractereJaFiltra`, `digitarRefinaEApagarAmplia` e `semEnterAtualiza` só provavam renderização, com nome de comportamento de estado (já provado em T905) | **RESOLVIDO** — renomeados para `listaFiltradaEApresentada`, `refinoEAmpliacaoSaoRenderizados`, `semBotaoDeConfirmacao` |
| C1 | Governança | MEDIUM | constitution G5 | `analysis.md` exigido pelo portão não estava persistido | **RESOLVIDO** — este documento |
| A1 | Ambiguidade | MEDIUM | FR-937, NFR-902, NFR-906, SC-915/916 | «fluida», «travamento perceptível», «quando possível» (rolagem) sem critério numérico; V.9 pede quantificação | **RESOLVIDO** — critérios numéricos na spec: 0 estados intermediários; rolagem preservada em 100% dos refinos com o primeiro item visível mantido (ao sumir, topo sem animação); 0 caracteres perdidos em 20 digitados; 0 perdas de foco; bloqueio da thread principal ≤ 100 ms |
| A2 | Ambiguidade | LOW | spec FR-936 × plan D-04 | «intervalo curto o bastante» era qualitativo; a spec não remetia à medição | **RESOLVIDO** — FR-936 fixa debounce ≤ 150 ms como valor inicial, sem consulta por caractere na janela e com ajuste obrigatório pela medição de NFR-901/SC-909 |
| D1 | Duplicação | LOW | FR-907/FR-935, FR-908/FR-929, FR-901/FR-902/FR-933 | Requisitos quase idênticos em seções distintas | **RESOLVIDO** — FR-929, FR-933 e FR-935 passaram a remeter a FR-908/FR-932, FR-901/FR-902 e FR-907, mantendo o dever normativo e removendo a repetição |

**Resumo**: 14 achados — 2 HIGH, 7 MEDIUM (6 substantivos e 1 de governança) e 5 LOW —, todos **resolvidos** nos artefatos; nenhuma pendência aberta ou parcial.

---

## 2. Detalhamento das remediações aplicadas

- **FR-938 (spec)**: a lupa deixa de ser o ponto de entrada da Busca (FR-901/FR-902), então o campo MUST oferecer «Busca avançada», que abre a tela Busca existente com filtros, ordenação e modos intactos, com rótulo semântico e alvo ≥ 48 dp (FR-910, FR-922, Art. IV.6). Acompanham **SC-917** (100% dos acionamentos abrem a Busca, 0 regressões), US2 cenário 6, a *Assumptions* do campo e a linha da matriz de rastreabilidade (Art. II.5, IV.6, VII.10 → teste instrumentado + `SearchScreenTest`).
- **D-02 da spec** passou a declarar **três** ações (limpar, encerrar, «Busca avançada»), eliminando a contradição com o plano.
- **T910/T913** exigem rastreabilidade a FR-938; **T913** cobre US2 cenários 1–3 e 6.
- **Fase 6** em série: `T917 → T918 → T919 → T920`, todas no mesmo arquivo de teste; apenas T917 mantém `[P]` (é quem cria o arquivo naquele momento). Total de `[P]` no documento: 4.
- **Grafo**: `T916` depende de T909 e T907; `T917` de T909/T908; `T920` de T909 e T910.
- **Cobertura nova**: 9 testes distribuídos em T905 (5), T909 (2), T913 (2), todos com critério de aceite verificável — nenhum teste foi enfraquecido, removido ou marcado `@Ignore` (Art. V.4).
- **Nomes e pacotes**: os três testes de UI que só provam renderização foram renomeados para o que de fato provam; `CatalogSearchFlowTest.kt` mora no pacote raiz, junto de `CatalogFlowTest.kt`, `CatalogFlowExpandedTest.kt`, `CadastroToquesTest.kt` e `DemoRecordingTest.kt`; T922 passou a listar os FQCNs.
- **A1 (quantificação)**: FR-937, NFR-902 e NFR-906 passaram a declarar critérios verificáveis — 0 estados intermediários, rolagem preservada em 100% dos refinos com o primeiro item visível mantido (ao desaparecer, topo sem animação), 0 caracteres perdidos em 20 digitados, 0 perdas de foco e bloqueio da thread principal ≤ 100 ms; SC-915 e SC-916 foram reescritos com os mesmos números, e a linha de risco de piscadas/rolagem acompanhou.
- **A2 (debounce)**: FR-936 fixa **≤ 150 ms** como valor inicial (o mesmo do plano), proíbe consulta por caractere dentro da janela, exige cancelamento da consulta anterior e obriga redução/remoção quando a medição de NFR-901/SC-909 ficar acima da meta.
- **D1 (consolidação)**: FR-929, FR-933 e FR-935 passaram a remeter a FR-908/FR-932, FR-901/FR-902 e FR-907 em vez de repetir o dever — nenhum requisito foi removido, e os identificadores continuam rastreáveis.

---

## 3. Cobertura requisito → tarefa

| Requisito | Tarefa(s) | Situação |
|---|---|---|
| FR-901, FR-902, FR-933 | T906, T909, T911 | Coberto |
| FR-903 | T906 | Coberto |
| FR-904 | T906, T907, T908; provas em T905/T909 | Coberto |
| FR-905 | T903, T915 | Coberto |
| FR-906, NFR-904 | T915 | Coberto |
| FR-907, FR-908, FR-909, FR-935 | T903, T905 | Coberto |
| FR-910 | T910, T913 | Coberto |
| FR-911 | T908, T909, T913 | Coberto |
| FR-912 | T907, T909 | Coberto |
| FR-913 | T905 (`itemForaDaListaNaoEReintroduzido`) | Coberto |
| FR-914 | T909, T915 | Coberto |
| FR-915 | T906 | Coberto |
| FR-916 | T906, T910, T920 | Coberto |
| FR-917 | T907, T913 (semântica) | Coberto |
| FR-918, FR-919 | T917 | Coberto |
| FR-920 | T918 | Coberto |
| FR-921 | T919 | Coberto |
| FR-922 | T910, T911, T913, T914 | Coberto |
| FR-923, FR-924 | T903, T924 | Coberto |
| FR-925 | T912, T922 | Coberto |
| FR-926 | T902, T906 (lint) | Coberto |
| FR-927 | T901, T921 | Coberto |
| FR-928–FR-932, FR-934 | T905 | Coberto |
| FR-936 | T903, T905 | Coberto |
| FR-937 | T906, T916 | Coberto |
| FR-938 | T910, T911, T913 | Coberto |
| NFR-901 | T923 | Coberto |
| NFR-902 | T909 (`digitacaoRapidaNaoPerdeCaracteres`), T916 | Coberto |
| NFR-903 | T901, T924 | Coberto |
| NFR-905, NFR-906 | T905, T916 | Coberto |
| SC-901–SC-908, SC-911–SC-916 | fases US1–US4 | Coberto |
| SC-909 | T923 | Coberto |
| SC-910 | T924 | Coberto |
| SC-917 | T910, T913 | Coberto |

### Testes sem requisito direto (justificados)

| Tarefa | Justificativa |
|---|---|
| T901 | Baseline medido antes de qualquer alteração (Art. V.1, V.4) |
| T904 | Dublês de teste, testabilidade sem UI/banco (Art. II.6) |
| T921 | Lint e suítes de unidade — verificação (Art. V.1, V.10) |
| T922 | Regressão instrumentada completa (Art. V.4, V.10, FR-927) |

---

## 4. Alinhamento constitucional

| Princípio | Verificação no plano/tarefas | Situação |
|---|---|---|
| I.1–I.4, I.9 (integridade e identificadores) | Nenhuma entidade nova; filtro por `variantId` existente; nenhum valor inventado (T903) | PASSA |
| II.2, II.5 (regra no domínio, sem duplicação) | Filtro no ViewModel sobre leitura existente; reuso de `variantIds`, `AdaptiveGrid`, `VariantCard`, `OutlinedTextField`, `FilterList` | PASSA |
| II.6 (testável sem UI) | `CatalogSearchViewModelTest` em JVM com fakes (T904, T905) | PASSA |
| IV.6, VII.10 (acessibilidade, 48 dp, fonte) | T906, T910, T913 (semântica), T918 (fonte 200%/tema), T920 (alvos e foco) | PASSA |
| IV.7 (estado sob interrupção) | ViewModel sobrevive a recriação; processo encerrado volta ao normal (T903, T905) | PASSA |
| V.1, V.4 (verificação, sem afrouxar teste) | Todas as tarefas têm Aceite/Teste; T901/T921 registram falhas ambientais sem mascarar | PASSA |
| V.8, V.9 (medição e metas provisórias) | T923 mede 10.000 exemplares; metas quantificadas (FR-936, FR-937, NFR-902/906, SC-915/916); meta declarada não verificada se não houver medição | PASSA |
| V.10, VII.14 (classes de janela e regressão) | T917–T919, T922 | PASSA |
| VI.10, R.7, R.12 (offline, volume, thread) | FTS local, consulta fora da thread principal, limite de 20.000 documentado | PASSA |
| R.4, R.5 (decisões e dependências) | Nenhuma dependência nova; `material-icons-extended` já presente (`app/build.gradle.kts:159`) | PASSA |
| G4, G5 (portão e rastreabilidade) | Este documento + matriz acima | PASSA |

Nenhuma violação **CRITICAL**; nada a registrar em *Complexity Tracking* ou como exceção (G.5).

---

## 5. Métricas

- Requisitos: **61** (38 FR + 6 NFR + 17 SC) — 59 na análise original, mais FR-938 e SC-917 criados na remediação
- Tarefas: **24** (`T901`–`T924`)
- Testes planejados: **19** em JVM (`CatalogSearchViewModelTest`, incluindo `consultaRefeitaQuandoAcervoMuda`) e **28** instrumentados novos — `CatalogSearchScreenTest` 23 (T909 12, T913 5, T916 2, T917–T920 4), `CatalogSearchFlowTest` 4 e `CatalogSearchPerformanceTest` 1 —, mais a regressão existente
- Cobertura (requisito com ≥1 tarefa): **61/61 (100%)**
- Cobertura com prova explícita: **61/61 (100%)** — FR-913, FR-917 e NFR-902 passaram de parciais a cobertos
- Achados: **14** (2 HIGH, 7 MEDIUM, 5 LOW) · Resolvidos: **14** · Parcial: **0** · Abertos: **0**
- CRITICAL: **0**

---

## 6. Conclusão do portão G5

**APROVADO**, sem violação constitucional e **sem pendências abertas**. Os dois achados HIGH, as lacunas MEDIUM de cobertura e as três pendências editoriais (A1, A2, D1) foram corrigidos nos artefatos, não registrados como dívida (G.4). Com A1 e A2 quantificados, os critérios de fluidez, rolagem e debounce passam a ser reprováveis por medição, como V.9 exige, e a consolidação de D1 removeu a repetição sem retirar nenhum dever normativo.

**Próximo passo autorizado**: `/speckit-implement`, começando pela Fase 1 (`T901`–`T902`) e pelo checkpoint da Fase 2 (`T903`–`T904`), com evidência real em cada tarefa e sem pendência editorial a resolver antes.
