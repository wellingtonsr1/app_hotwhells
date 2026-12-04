# Implementation Plan: Navegação inteligente do Manual Completo

**Branch**: `013-manual-navegacao-inteligente` | **Date**: 2026-12-03 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/013-manual-navegacao-inteligente/spec.md` (com as cinco
clarificações de 2026-12-03 e as decisões D-01–D-08)

**Artefatos desta fase**: [research.md](./research.md) · [data-model.md](./data-model.md) ·
[contracts/toc-package.md](./contracts/toc-package.md) ·
[contracts/manual-navigation-ui.md](./contracts/manual-navigation-ui.md) ·
[contracts/reading-position.md](./contracts/reading-position.md) · [quickstart.md](./quickstart.md)

---

## Summary

Acrescentar ao Manual Completo já embarcado uma navegação estrutural: sumário hierárquico
(grupo → capítulo → seção) acessível de qualquer ponto, salto direto para capítulo ou seção,
controles fixos de anterior/próximo/início, identificação de posição e progresso, e retomada da
última posição (capítulo + seção) após o processo ser encerrado. A ajuda contextual existente é
preservada integralmente e passa a conviver com a nova navegação; o retorno à tela de origem usa o
argumento `from` que já existe na rota.

Abordagem em uma frase: **o sumário é derivado do pacote gerado, a leitura troca de capítulo sem
empilhar rotas, e a posição vive na preferência local que a ajuda já possui** — sem segunda
estrutura de conteúdo, sem banco novo e sem dependência nova.

---

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM target 17; AGP 8.9.2; Compose BOM 2025.01.00; Material 3.

**Primary Dependencies**: nenhuma nova. `androidx.navigation:navigation-compose` 2.8.5 (rotas e
pilha), `androidx.datastore:datastore-preferences` 1.1.1 (posição), Material 3
(`ModalNavigationDrawer`, `BottomAppBar`, `LinearProgressIndicator`), Hilt e `org.json` já usados
pela ajuda. `material-icons-extended` já está no módulo.

**Storage**: pacote de ajuda gerado em `app/build/generated/manual/assets/manual/`; nenhuma tabela
Room, nenhuma migração. Uma chave nova (`manual_last_position`) no DataStore `manual_history` já
existente, fora do backup (FR-2025, FR-2038).

**Testing**: `:tools:manualgen:test` (manifest com seções, determinismo); `:app:testDebugUnitTest`
(parse do manifest, progresso, anterior/próximo, índice de seção, validação da posição,
DataStore); `:app:connectedDebugAndroidTest` (sumário, saltos, controles, retorno à origem,
retomada, compacta vs média/expandida, fonte 200%, tema escuro, TalkBack/D-pad);
`:app:verifyManualHelp`; `:app:lintDebug`.

**Target Platform**: Android 8.0+ (API 26), celular/tablet/dobrável, retrato e paisagem, offline.

**Project Type**: aplicativo Android nativo multi-módulo (`app`, `core:*`, `benchmark`) + módulo de
build JVM `:tools:manualgen` (fora do APK).

**Performance Goals**: abrir o sumário ≤ 300 ms e trocar capítulo/seção ≤ 300 ms (NFR-2001), sem
abrir um arquivo por capítulo (NFR-2002). Metas a medir e registrar (V.8, V.9), não garantias.

**Constraints**: conteúdo do manual inalterado (hash da fonte idêntico); 0 dependências novas; 0
alterações em `screens`/`covers`/`relation`; 0 mudanças em telas de negócio, abas, rotas
existentes além do argumento aditivo `sectionId`; manifest ≤ 400 KB; pacote ≤ 12 MB; nenhuma
permissão nova; `applicationId` e nome intactos. A lista-detalhe da central em média/expandida
permanece; FR-2032/Q5 vale para `HelpTopicScreen`.

**Scale/Scope**: 35 tópicos não históricos, 363 seções, 30 destinos cobertos pela ajuda
contextual, 2 telas de ajuda alteradas (`HelpHubScreen`, `HelpTopicScreen`), 1 painel novo
reutilizável, 1 rota estendida, 1 preferência nova.

**NEEDS CLARIFICATION**: nenhum. As cinco perguntas abertas foram resolvidas em `/speckit-clarify`
(2026-12-03) e incorporadas à spec; os pontos restantes são decisões de engenharia registradas em
`research.md`.

---

## Constitution Check

*GATE: verificado antes da fase 0 e reavaliado depois do desenho (fase 1).*

| Princípio | Como o plano atende | Situação |
|---|---|---|
| **Art. I** (integridade dos dados) | Nenhum esquema, migração, DAO, backup, importação ou relatório é tocado; a posição é preferência local fora do banco (FR-2025, FR-2038) | PASSA |
| **II.1–II.3** (modularidade) | A feature fica em `feature/help` e no gerador; dependências existentes (`app → core:*`) não mudam; nada de `core` depende da ajuda | PASSA |
| **II.5** (não duplicar) | Uma árvore de sumário (`helpTocItems`) usada pela central e pelo painel; uma regra de posição no store existente; nenhum segundo mapa tela → capítulo | PASSA |
| **IV.1** (pt-BR) | Rótulos novos em `strings.xml`; conteúdo continua vindo do manual; nenhum texto editorial no código | PASSA |
| **IV.6 / IV.7** (acessibilidade; estado) | Alvos 48 dp, semântica de expandido/selecionado, progresso acessível; estado do painel em `rememberSaveable`; posição sobrevive a recriação | PASSA |
| **V.1, V.2, V.10** (prova, pirâmide, janelas) | Regras puras em JVM; navegação, persistência de processo e adaptação em instrumentados; compacta + média/expandida | PASSA |
| **V.4** (nada afrouxado) | Nenhum teste existente é removido/ignorado; assinaturas de teste são atualizadas com as mesmas asserções | PASSA |
| **VI.10** (offline) | Sumário e posição são locais; nenhum fluxo novo toca rede | PASSA |
| **VII.2, VII.5, VII.6, VII.9** (janelas, sem sobreposição, componentes, identidade) | Comportamento declarado por classe na spec e no contrato; `ModalNavigationDrawer`/`Row`; tokens atuais; faixa e barra dentro do `Scaffold` | PASSA |
| **R.4 / R.5 / R.13** (decisões e dependências) | Nenhuma tecnologia nova; nenhum ADR necessário; nenhuma dependência adicionada; impacto no APK é apenas o campo de manifest (~KB) | PASSA |
| **R.14 / R.16** (stack nativa) | Kotlin + Compose + Room (intocado) + ML Kit (intocado) | PASSA |
| **G3** (plano e modelo) | `research.md` resolve os pontos abertos; `data-model.md` sem entidade persistida em banco; contratos definidos; invariantes verificáveis | PASSA |

**Nenhuma violação a justificar.** O argumento aditivo `sectionId` é uma extensão compatível da
rota de capítulo, não uma nova rota de negócio. Não há nova dependência nem decisão tecnológica que
exija ADR (R.4).

---

## Project Structure

### Documentation (this feature)

```text
specs/013-manual-navegacao-inteligente/
├── spec.md
├── plan.md                    # este arquivo
├── research.md                # fase 0 (R-01…R-11)
├── data-model.md              # fase 1
├── quickstart.md              # fase 1 (roteiro de validação e medição)
├── contracts/
│   ├── toc-package.md         # seções no manifest
│   ├── manual-navigation-ui.md# rotas, painel, controles, posição e semântica
│   └── reading-position.md    # posição persistida, validação e limpeza
├── checklists/requirements.md
└── tasks.md                   # fase 2 (/speckit-tasks)
```

### Source Code (repository root)

```text
tools/manualgen/src/main/kotlin/br/com/diecastcollector/manualgen/
├── HelpPackageWriter.kt       # + sections[] em manifest.topics[]
└── Model.kt                   # (sem mudança de conteúdo; Section já existe)

tools/manualgen/src/test/kotlin/br/com/diecastcollector/manualgen/
└── ManifestSectionsTest.kt    # NOVO — manifest == tópico, ordem, ids, tamanho

app/src/main/java/br/com/diecastcollector/feature/help/
├── HelpModels.kt              # + HelpSectionSummary; sections no resumo
├── AssetManualContentRepository.kt   # parse opcional de sections
├── HelpToc.kt                 # NOVO — helpTocItems, HelpTocPanel, expansão
├── HelpChapterItems.kt        # NOVO — lista tipada, sectionItemIndex, seção atual
├── HelpProgress.kt            # NOVO — percentual e validação de retomada (JVM puro)
├── HelpViewModel.kt           # Ready com anterior/próximo/from/manifest/posição
├── HelpTopicScreen.kt         # faixa, barra inferior, gaveta/painel, controles
├── HelpHubScreen.kt           # índice com seções + «Continuar leitura»
├── HelpCenterScreen.kt        # seleção de seção e painel; sem duplicar árvore
├── HelpHistoryViewModel.kt    # lastPosition/recordPosition
└── ManualHistoryStore.kt      # manual_last_position + clear duplo

app/src/main/java/br/com/diecastcollector/navigation/
└── AppNavHost.kt              # sectionId na rota; popUpTo; início; from preservado

app/src/main/res/values/strings.xml
                                # sumário, voltar, início, anterior/próximo,
                                # continuar leitura, posição, expansão

app/src/test/java/br/com/diecastcollector/feature/help/
├── HelpNavigationTest.kt      # NOVO — progresso, bordas, índice, retomada
├── ManualHistoryStoreTest.kt  # + posição/limpeza/corrupção
├── AssetManualContentRepositoryTest.kt  # + sections
├── HelpViewModelTest.kt       # + Ready/validação
└── (testes existentes mantidos; assinaturas atualizadas)

app/src/androidTest/java/br/com/diecastcollector/help/
├── HelpTocTest.kt             # NOVO — árvore, expansão, destaque, salto
├── HelpSequentialTest.kt      # NOVO — anterior/próximo/início/bordas
├── HelpContextualReturnTest.kt# NOVO/estendido — origem após sumário/próximo
├── HelpLastPositionTest.kt    # NOVO — retomada após recriação
├── HelpResponsiveTocTest.kt   # NOVO — compacta vs média/expandida, fonte/tema
└── (HelpAdaptiveTest, HelpContextualTest, HelpAccessibilityTest mantidos)
```

**Structure Decision**: mantém a arquitetura atual. A ajuda continua isolada em `feature/help` e
consome `ManualContentRepository`; o gerador continua sendo uma ferramenta de build. A única
extensão de contrato é o campo `sections` no manifest e o argumento `sectionId` na rota de
capítulo. Nenhuma classe vai para `core:*`, nenhuma tela de negócio é tocada.

---

## Decisões técnicas centrais

| ID | Decisão | Onde |
|---|---|---|
| **R-01** | Seções publicadas em `manifest.topics[].sections`, sem `toc.json` e sem abrir 35 tópicos | `contracts/toc-package.md` |
| **R-02** | Anterior/próximo/sumário substituem o capítulo na pilha; `from` é carregado adiante | `contracts/manual-navigation-ui.md` §1–2 |
| **R-03** | Gaveta modal no leitor em compacta; painel lateral sob demanda no leitor em média/expandida. A central mantém a lista-detalhe existente | `contracts/manual-navigation-ui.md` §3–4 |
| **R-04** | Lista tipada de itens do capítulo para rolar e identificar a seção | `data-model.md` §1.3 |
| **R-05** | Posição em `manual_history` (`manual_last_position`), validada contra o manifest | `contracts/reading-position.md` |
| **R-06** | Progresso = posição do capítulo / total; primeiro = 3%, último = 100% | `data-model.md` §1.4 |
| **R-07** | Início/Anterior/Próximo na barra inferior; sumário e busca no topo | `contracts/manual-navigation-ui.md` §3.2 |
| **R-08** | `from` consumido; «Início» volta à central existente ou navega para ela | `contracts/manual-navigation-ui.md` §5 |
| **R-09** | Mesma árvore de sumário na central e no painel (`helpTocItems`) | `contracts/manual-navigation-ui.md` §4.2 |
| **R-10** | Testes de regra em JVM; pilha/adaptação em instrumentados | `quickstart.md` §4 |
| **R-11** | Nenhuma dependência nova; nenhum ADR de tecnologia | `research.md` |

---

## Fases de implementação

### Fase A — Pacote e modelos de leitura

1. `HelpPackageWriter`: emitir `sections` (`id`, `title`, `anchor`) em `manifest.topics[]`, na ordem
   do tópico; medir o manifest e manter ≤ 400 KB.
2. `HelpModels`: `HelpSectionSummary` e `HelpTopicSummary.sections`; `HelpJson.manifest` lê o campo
   como opcional (ausência = vazio).
3. `AssetManualContentRepository`: nenhum carregamento novo; o manifest continua único.
4. Testes do gerador (igualdade com o JSON do tópico, ordem, ids únicos, determinismo) e do parser
   (com/sem `sections`).

### Fase B — Regras puras de navegação e posição

5. `HelpProgress.kt`: percentual, posição 1-based, `previous/next`, validação de retomada.
6. `HelpChapterItems.kt`: lista tipada do capítulo, `sectionItemIndex`, `sectionAt`.
7. `ManualHistoryStore`: `ReadingPosition`, `lastPosition`, `recordPosition`, `clearHistory`
   apagando lista + posição; tolerância a JSON inválido.
8. `HelpHistoryViewModel`: `lastPosition` e `recordPosition`.
9. Testes JVM: 1/35 = 3%, 35/35 = 100%, total 0; bordas de anterior/próximo; índice de seção;
   posição válida/inválida; DataStore.

### Fase C — Sumário reutilizável

10. `helpTocItems` (extensão de `LazyListScope`) com grupo/capítulo/seção, expansão, destaque e
    `semantics`; `HelpTocPanel` para a gaveta/painel.
11. `HelpHubScreen`: passa a usar a árvore; adiciona «Continuar leitura»; mantém pesquisa, FAQ,
    histórico e versão; `onOpenTopic(HelpDestination)`.
12. Estados de expansão em `rememberSaveable`; capítulo atual expandido; grupos expandidos por
    padrão; seções recolhidas fora do capítulo atual.
13. Testes de UI: expandir/recolher, destaque, seleção de capítulo/seção, rolagem preservada.

### Fase D — Leitor e navegação

14. `HelpTopicUiState.Ready`: `previousTopicId`, `nextTopicId`, `manifest`, `fromRoute`,
    `chapterPosition`, `totalChapters`, `sectionId`; `loadTopicState` calcula as bordas.
15. `HelpTopicScreen`: faixa de posição, `LinearProgressIndicator`, barra inferior, gaveta/painel,
    ação de sumário, rótulo «Voltar»; remove o link duplicado de próximo no fim.
16. `HelpTopicViewModel`: lê `sectionId` e `from`; rolagem com precedência bloco > seção > início;
    grava a posição ao abrir e quando a seção visível muda (debounce).
17. `AppNavHost`: `sectionId` na rota; `popUpTo` do capítulo; `from` em todas as trocas; «Início»
    com `popBackStack(help)` e fallback; callbacks `HelpDestination`.
18. Testes instrumentados de navegação, bordas, toque duplo e retorno à origem.

### Fase E — Central e ajuda contextual

19. `HelpCenterScreen`: índice com seções, `selectedSectionId`, seleção no painel; `showTocAction =
    false` no painel (a árvore já está à esquerda); anterior/próximo no painel; gravação da posição
    compartilhada com o leitor, para que a lista-detalhe também alimente «Continuar leitura».
20. `HelpHubScreen`: «Continuar leitura» valida a posição contra o manifest e vira o primeiro
    item da seção «Continuar de onde parei»; abre capítulo + seção; a lista de 5 continua abaixo,
    sem repetir o mesmo tópico.
21. Ajuda contextual: nenhuma mudança em `HelpResolver`/`HelpTopBarAction`; `from` passa a ser
    preservado nas trocas; teste de cobertura e retorno.
22. Ajustes de strings e semântica (voltar, sumário, início, anterior/próximo, retomada,
    expandido/recolhido, posição).

### Fase F — Adaptação, medição e regressão

23. Verificar compacta, média e expandida; retrato/paisagem; dobra; fonte 200%; tema escuro;
    TalkBack/D-pad; nenhuma sobreposição, corte ou rolagem horizontal.
24. Medir abertura do sumário, troca de capítulo e salto de seção; registrar em `quickstart.md`.
25. Rodar a suíte completa, `verifyManualHelp`, `lintDebug` e o `git diff` de garantia (sem
    esquema, permissão, `applicationId`, nome ou telas de negócio).

---

## Verificação

| Verificação | Comando | Critério |
|---|---|---|
| Pacote/sumário | `./gradlew :tools:manualgen:test` | `sections` iguais ao tópico, ordem, ids únicos, determinismo, manifest ≤ 400 KB |
| Pacote sincronizado | `./gradlew :app:verifyManualHelp` | hash da fonte e carimbo iguais; falha se divergirem |
| Regras puras | `./gradlew :app:testDebugUnitTest --tests '*HelpNavigationTest*' --tests '*ManualHistoryStoreTest*'` | progresso, bordas, índice, posição, limpeza |
| Unidade do app | `./gradlew :app:testDebugUnitTest` | manifest, modelos, ViewModels, ajuda existente verdes |
| Navegação | `./gradlew :app:connectedDebugAndroidTest --tests '*HelpTocTest*' --tests '*HelpSequentialTest*' --tests '*HelpContextualReturnTest*'` | sumário, saltos, controles, retorno à origem |
| Retomada | `./gradlew :app:connectedDebugAndroidTest --tests '*HelpLastPositionTest*'` | posição após recriação; inválida cai em destino seguro |
| Adaptação | `./gradlew :app:connectedDebugAndroidTest --tests '*HelpResponsiveTocTest*'` | compacta/média/expandida, fonte 200%, tema escuro, sem sobreposição |
| Acessibilidade | `./gradlew :app:connectedDebugAndroidTest --tests '*HelpAccessibilityTest*'` | 48 dp, rótulos, estado expandido/selecionado, progresso |
| Regressão | `./gradlew :app:connectedDebugAndroidTest` + `:core:domain:test` + `:core:data:testDebugUnitTest` | tudo verde, nada removido/afrouxado |
| Lint | `./gradlew :app:lintDebug` | 0 erros; avisos novos justificados |
| Conteúdo | `sha256sum docs/manual/MANUAL_USUARIO_COMPLETO.md` antes/depois | hash idêntico (SC-2009) |
| Tempos | macrobenchmark/medição manual registrada | abertura do sumário e troca ≤ 300 ms |
| Diff de garantia | `git diff --stat` + inspeção de `AppNavHost`, `app/build.gradle.kts`, `AndroidManifest.xml` | sem esquema, permissão, `applicationId`, nome ou abas |

Resultados de medição serão registrados em `quickstart.md` quando existirem; as metas continuam
**provisórias** (V.9).

---

## Riscos e mitigação

| Risco | Impacto | Mitigação |
|---|---|---|
| Manifest com seções divergentes do JSON do tópico | Sumário abre seção errada | Geração compara e falha; teste `ManifestSectionsTest` (NFR-2004) |
| `popUpTo` da rota de capítulo não remover a entrada esperada | Pilha cresce e «voltar» perde a origem | Teste instrumentado dos dois ramos de «Início» e após 10 trocas de capítulo |
| Gaveta/painel cobrindo conteúdo em fonte 200% | Texto ou controle inacessível | Layout por classe, `Scaffold` com padding, teste de janela/fonte |
| Gravação da posição a cada quadro | Rolagem travada | Debounce 300–400 ms + gravação só na mudança de seção (NFR-2003) |
| Posição antiga após regeração do manual | Retomada em seção inexistente | Validação contra `manifest.topics[].sections`; fallback seguro (FR-2028) |
| Refatoração do índice quebrar busca/FAQ/histórico | Regressão na central | `helpTocItems` só extrai a árvore; atalhos continuam como itens da mesma lista; suíte 012 |
| Atualização de assinaturas de `HelpTopicContent` | Testes existentes não compilam | Atualizar helpers de teste com as mesmas asserções; nenhum teste ignorado |
| Texto do manual alterado por engano | Perda de conteúdo | Hash da fonte comparado antes/depois; nenhuma edição em `docs/manual` |

---

## Complexity Tracking

Nenhuma violação constitucional. Não há 4º módulo, nova tecnologia, nova tabela ou nova
dependência; a complexidade adicional é a árvore de sumário reutilizável e a lista tipada de itens
do capítulo, ambas justificadas por FR-2002/FR-2003/FR-2013 e registradas em `research.md`.
