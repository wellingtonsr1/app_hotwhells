# Implementation Plan: Manual do Usuário integrado ao aplicativo

**Branch**: `012-manual-no-app` | **Date**: 2026-12-02 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/012-manual-no-app/spec.md` (com as cinco clarificações de 2026-12-02 e as decisões D-01–D-08)

**Artefatos desta fase**: [research.md](./research.md) · [data-model.md](./data-model.md) · [contracts/manual-package.md](./contracts/manual-package.md) · [contracts/source-markup.md](./contracts/source-markup.md) · [contracts/help-ui.md](./contracts/help-ui.md) · [quickstart.md](./quickstart.md) · ADR [`docs/adr-007-ajuda-embarcada.md`](../../docs/adr-007-ajuda-embarcada.md)

---

## Summary

Transformar `docs/manual/MANUAL_USUARIO_COMPLETO.md` na central de ajuda do aplicativo, sem segunda cópia do conteúdo: um módulo JVM de build (`:tools:manualgen`) converte o manual em um pacote JSON embarcado (manifest + um arquivo por tópico + figuras referenciadas + índice de busca), e o app lê esse pacote para oferecer índice por grupos, leitura sequencial, pesquisa incremental, FAQ/solução de problemas, ajuda contextual por rota e ajuda rápida por campo — tudo offline, sem tocar em banco, navegação principal ou texto do manual.

Abordagem técnica em uma frase: **o manual é a fonte; o pacote é saída de build; o app é só leitor** — nada de conteúdo escrito no código (FR-1011) e nada de pacote versionado para envelhecer.

---

## Technical Context

**Language/Version**: Kotlin 2.1.0 (app e módulo de geração), JVM target 17; AGP 8.9.2; Compose BOM 2025.01.00; Material 3.

**Primary Dependencies**: nenhuma nova. Leitura de JSON com `org.json` da plataforma Android; figuras com `coil-compose` (já usado por `ItemThumbnail`); histórico com `androidx.datastore:datastore-preferences` (já provido em `di/PreferencesModule.kt`); navegação com `androidx.navigation:navigation-compose`; DI com Hilt. O módulo `:tools:manualgen` usa apenas Kotlin/JVM e a API `java.nio` (sem Markdown lib, sem imagem).

**Storage**: assets gerados no build (`app/build/generated/manual/assets/manual/`); nenhuma tabela nova no Room, nenhuma migração (FR-1035); uma preferência local `manual_history` em DataStore, fora do backup (D-06).

**Testing**: JVM (`:tools:manualgen:test` para parser/validador; `:app:testDebugUnitTest` com Robolectric para cobertura, resolver, busca, histórico e `ManualStampTest`), instrumentados (`:app:connectedDebugAndroidTest` para leitura, ajuda contextual, folha de campo, janelas/tema/TalkBack), macrobenchmark existente para tempos.

**Target Platform**: Android 8.0+ (API 26, `minSdk 26`), celular/tablet/dobrável, retrato e paisagem, offline.

**Project Type**: aplicativo Android nativo multi-módulo (`app`, `core:domain`, `core:data`, `core:ui`, `benchmark`) + um módulo de build JVM novo (`tools/manualgen`).

**Performance Goals**: abrir central ≤ 300 ms; abrir capítulo ≤ 300 ms; pesquisa por termo ≤ 200 ms; abrir ajuda rápida ≤ 200 ms (NFR-1001, NFR-1007). São metas a medir (V.8, V.9), não garantias declaradas.

**Constraints**: pacote ≤ 12 MB no APK (NFR-1002, meta provisória); 0 requisições de rede (medido em T1044, não presumido); nenhuma permissão nova; `bottomTabs` com cinco itens; nenhuma rota existente alterada; `applicationId`/`versionName` intactos; figuras não re-codificadas no build (R-05).

**Scale/Scope**: 35 capítulos no manual (34 não históricos + 1 histórico excluído), 30 destinos do host de navegação, 69 capturas (117 referências), 2 rotas novas, ~5 telas novas (central, tópico, busca na mesma superfície, folha de campo, item de Ajustes), 30 telas existentes ganhando uma ação opcional de topo.

---

## Constitution Check

*GATE: verificado antes da fase 0 e reavaliado depois do desenho (fase 1).*

| Princípio | Como o plano atende | Situação |
|---|---|---|
| **Art. I** (integridade dos dados) | Nenhum esquema, migração, DAO, backup, importação ou relatório é tocado; o histórico de leitura fica fora do banco e do backup (D-06, FR-1035) | PASSA |
| **II.1–II.3** (modularidade) | Conteúdo de ajuda isolado em `feature/help` + `ManualContentRepository`; geração isolada em `:tools:manualgen`; dependências unidirecionais (`app → data/domain/ui`, nada depende da ajuda) | PASSA |
| **II.5** (não duplicar) | Uma implementação de índice, busca, leitura de capítulo e botão de ajuda; reuso de `FormColumn`, `WindowSizeClassLocal`, `ItemThumbnail`, `ModalBottomSheet` e `Destination`/`RouteArgs` existentes | PASSA |
| **IV.1** (pt-BR) | Todo texto de interface em `strings.xml`; o conteúdo vem do manual em pt-BR; nada de rótulo em inglês na UI (o destino é «Ajuda e Manual», a superfície é «a central»; «hub» não aparece como texto ao usuário) | PASSA |
| **IV.6 / IV.7** (acessibilidade; estado preservado) | Alvos 48 dp, rótulos semânticos, contraste do tema, ordem de foco; ajuda rápida em folha modal sem navegar, logo sem perder formulário | PASSA |
| **V.1, V.2, V.10** (prova, pirâmide, janelas) | Testes JVM do gerador e do resolver; Robolectric da cobertura; instrumentados de leitura/ajuda contextual/ajuda rápida; verificação em compacta + uma classe maior, fonte 200% e tema escuro | PASSA |
| **V.4** (nada afrouxado) | Nenhum teste existente é removido, ignorado ou alterado; suíte completa verde é critério de conclusão | PASSA |
| **VI.10 / NFR-1005** (offline) | Todo o conteúdo é asset local; nenhum fluxo toca rede; teste em modo avião | PASSA |
| **VII.2, VII.5, VII.6, VII.9** (janelas, sem corte, componentes, identidade) | Comportamento declarado por classe em `spec.md` e em `contracts/help-ui.md`; lista-detalhe via componentes adaptativos; sem novos tokens de cor/tipografia | PASSA |
| **R.5 / R.13** (dependências, tamanho) | Zero dependência nova; tamanho medido e registrado (SC-1013); figuras sem re-codificação, com alternativa registrada em R-05 | PASSA |
| **R.14 / R.16** (stack nativa) | Kotlin + Compose + Room (intocado) + ML Kit (intocado); nenhum wrapper web | PASSA |
| **G3** (plano e modelo) | `research.md` resolve os quatro pontos abertos da checklist; `data-model.md` sem entidade persistida nova além da preferência; contratos definidos; decisões tecnológicas registradas em ADR ([`docs/adr-007-ajuda-embarcada.md`](../../docs/adr-007-ajuda-embarcada.md), R.4) | PASSA |

**Nenhuma violação a justificar.** O módulo Gradle novo não é violação de II.1: é ferramenta de build (não entra no APK nem no grafo de runtime do app) e existe para manter o parser testável e o APK limpo.

---

## Project Structure

### Documentation (this feature)

```text
specs/012-manual-no-app/
├── spec.md
├── plan.md                 # este arquivo
├── research.md             # fase 0 (R-01…R-14)
├── data-model.md           # fase 1
├── quickstart.md           # fase 1 (roteiro de validação/medição)
├── contracts/
│   ├── manual-package.md   # formato do pacote de ajuda
│   ├── source-markup.md    # marcação da fonte (comentário `help`)
│   └── help-ui.md          # rotas, componentes e estados da ajuda
├── checklists/requirements.md
└── tasks.md                # fase 2 (/speckit-tasks)
```

### Source Code (repository root)

```text
tools/manualgen/                       # NOVO — módulo JVM de build, fora do APK
├── build.gradle.kts                   # kotlin("jvm") + application; test com junit
└── src/
    ├── main/kotlin/br/com/diecastcollector/manualgen/
    │   ├── Main.kt                    # CLI: --source, --output, --routes, --app-version
    │   ├── SourceReader.kt            # lê manual, capturas, metadados `help`
    │   ├── MarkdownParser.kt          # capítulos, seções, blocos, figuras, tabelas
    │   ├── InlineMarkdown.kt          # negrito/ênfase/código/links internos
    │   ├── HelpMetadata.kt            # tela/cobre/assunto/historico/elementos
    │   ├── ElementExtractor.kt        # linha da tabela → ElementHelp
    │   ├── FaqExtractor.kt            # «Problemas comuns» + «Mensagens…» → itens
    │   ├── SearchIndexer.kt           # normalização + postagens
    │   ├── HelpPackageWriter.kt       # manifest/topics/figures/search (JSON ordenado)
    │   └── Validator.kt               # invariantes FR-1015/FR-1016/NFR-1006
    └── test/kotlin/...                # parser, validador, determinismo, índice

app/src/main/java/br/com/diecastcollector/
├── feature/help/                      # NOVO
│   ├── HelpHubScreen.kt               # índice por grupos, busca, FAQ, histórico
│   ├── HelpTopicScreen.kt             # capítulo, figuras, tabelas, blocos
│   ├── HelpViewModel.kt               # estado de índice/busca/tópico/histórico
│   ├── HelpResolver.kt                # D-08: tela > cobre > nada (JVM puro)
│   ├── ManualContentRepository.kt     # interface + leitura do pacote
│   ├── AssetManualContentRepository.kt
│   ├── ManualSearchIndex.kt           # índice em memória (R-06)
│   ├── ManualHistoryStore.kt          # DataStore `manual_history` (R-08)
│   └── HelpModels.kt                  # modelos do pacote (manifest/tópico/blocos)
├── ui/components/
│   ├── HelpTopBarAction.kt            # NOVO — ação compartilhada no topo
│   ├── HelpFieldButton.kt             # NOVO — ícone de ajuda do campo
│   └── HelpFieldSheet.kt              # NOVO — folha modal da ajuda rápida
├── navigation/AppNavHost.kt           # 2 rotas novas (`Help`, `HelpTopic`) + LocalHelpContext
├── di/HelpModule.kt                   # NOVO — bindings do repositório e do histórico
├── di/PreferencesModule.kt            # +1 DataStore (`manual_history`)
└── feature/settings/SettingsScreen.kt # +1 item «Ajuda e Manual»

app/src/main/res/values/strings.xml    # rótulos/rótulos semânticos/mensagens em pt-BR

app/build.gradle.kts                   # assets srcDir gerado + tasks generate/verifyManualHelp
settings.gradle.kts                    # include(":tools:manualgen")
gradle/libs.versions.toml              # nenhuma dependência nova (só plugin kotlin-jvm, já declarado)

docs/manual/MANUAL_USUARIO_COMPLETO.md # marcação `help` + capítulo 36 (DG-01) + correções DG-02/DG-03
docs/manual/INDICE_FUNCIONALIDADES.md  # carimbo único (DG-04), capítulo 36
docs/manual/MATRIZ_COBERTURA.md        # carimbo único (DG-04)
```

**Structure Decision**: mantém a arquitetura atual do app (feature por domínio, `core:*` como base, Hilt, Compose). A ajuda é uma feature nova de leitura (`feature/help`) que consome uma abstração (`ManualContentRepository`) — nada em `core:*` muda. A geração fica num módulo de build separado (`tools/manualgen`), que não é dependência do app: o acoplamento é o **arquivo gerado**, exatamente como o build já trata `BuildConfig`.

---

## Formato do pacote de ajuda — decisão

Detalhe completo em [`contracts/manual-package.md`](./contracts/manual-package.md). Em resumo, o que ficou decidido:

1. **Quatro partes, JSON + arquivos**: `manifest.json` (índice, grupos, carimbo, versões, relações tela/cobre/assunto, inventário de figuras), `topics/<nn>-<slug>.json` (um por capítulo, com blocos tipados e `id` estável), `figures/<nome original>` (só as referenciadas por capítulos não históricos) e `search.json` (índice invertido já normalizado).
2. **Gerado no build, nunca versionado**: `:app:generateManualHelp` escreve em `app/build/generated/manual/assets/manual` e o módulo `:app` registra o diretório como asset; `:app:verifyManualHelp` **não regenera** — lê o pacote empacotado e compara `manual.sha256` e `stamp.commit` com o hash da fonte e o `HEAD` atuais (ADR-007 §5). Por isso a geração é pré-requisito do merge de assets **e** a verificação é uma checagem independente: se regenerasse antes de comparar, passaria sempre.
3. **Determinismo com carimbo**: `stamp = {commit, date, dirty, manualSha256}` e `manualVersion` vêm da fonte e do git; sem relógio de parede, a saída é reprodutível e a comparação byte a byte faz sentido.
4. **Leitura com `org.json`** (plataforma): nenhuma dependência nova; um tópico é decodificado ao abrir o capítulo, o manifest uma vez ao abrir a central.
5. **Busca resolvida na geração**: termos normalizados e pós-listagens por bloco; prefixo por varredura de chaves ordenadas; destaque em `AnnotatedString` sobre o texto do bloco.
6. **Ajuda rápida por identificador**: `elements[]` traz `id`, rótulo, texto da linha da tabela e, quando existir, regra/exemplo; o formulário referencia só o `id`.
7. **Figuras copiadas sem re-codificação**, com o nome original, e o impacto no APK medido; se passar de 12 MB, a spec é revista (SC-1013).
8. **Limites de tamanho explícitos**: manifest ≤ 400 KB, tópico ≤ 120 KB, índice ≤ 800 KB, pacote ≤ 12 MB.

---

## Fases de implementação

### Fase A — Fonte pronta para gerar (pré-requisito de conteúdo)

1. Corrigir DG-01 (escrever o capítulo 36 da tela do modelo), DG-02 (capítulo 6: cartão abre o modelo), DG-03 (marcar capítulo 7 como histórico), DG-04 (carimbo único em manual/índice/matriz) e DG-05 (FAQ derivada, sem texto novo).
2. Acrescentar o bloco `help` a todos os capítulos (R-13/R-14): 30 `tela`, 5 `assunto` (1, 2, 3, 4, 35), 1 `historico` (7), `elementos:` nos capítulos 8, 9, 11, 12 e 13.
3. Conferir que cada figura citada tem `alt` e legenda (FR-1019) e que nenhum capítulo ficou sem `help`.

### Fase B — Gerador e verificação

4. `:tools:manualgen` com CLI, parser, extratores, escritor e validador; testes JVM cobrindo tabela de elementos, figuras, blocos, determinismo (mesma entrada → mesmos bytes) e cada invariante de cobertura.
5. Integração no `:app`: `generateManualHelp`, `verifyManualHelp` (comparação contra a fonte atual, sem regenerar), asset srcDir, e `ManualStampTest`.
6. `ManualCoverageTest` (Robolectric): lista de rotas vinda de `Destination::class.sealedSubclasses` comparada ao manifest — a garantia de FR-1015/FR-1016 vive no código, não numa lista paralela.

### Fase C — Leitura e navegação

7. Modelos + `AssetManualContentRepository` + `ManualSearchIndex` (lazy, `Mutex`) com testes JVM.
8. Rotas `help` e `help/topic/{topicId}` em `Destination`; `LocalHelpContext` no shell; `HelpTopBarAction` em todas as telas cobertas; `SettingsScreen` com «Ajuda e Manual».
9. `HelpHubScreen` (índice, histórico, atalhos), `HelpTopicScreen` (seções, tabelas adaptativas, figuras) e busca integrada com debounce 150 ms e sem estado vazio intermediário.
10. FAQ e solução de problemas agrupadas pelo grupo do índice, com salto para o bloco de origem.

### Fase D — Ajuda rápida e histórico

11. `HelpHistoryStore` + integração na central (5 entradas, limpeza com confirmação).
12. `HelpFieldButton`/`HelpFieldSheet` nos formulários de modelo, variante e exemplar, com foco de retorno e sem perda de dados; teste JVM de que todo `elementId` do código existe no pacote.

### Fase E — Adaptação, medição e regressão

13. Lista-detalhe em média/expandida; paisagem, dobra, fonte 200%, tema escuro; TalkBack/D-pad.
14. Medir e registrar (plan.md §Verificação): abertura, capítulo, pesquisa, ajuda rápida e ∆APK.
15. Suíte completa + `git diff` de garantia (navegação, permissões, `applicationId`, esquema).

---

## Verificação

| Verificação | Comando | Critério |
|---|---|---|
| Gerador | `./gradlew :tools:manualgen:test` | parser + invariantes verdes |
| Pacote atualizado | `./gradlew :app:verifyManualHelp` | `manual.sha256` e `stamp.commit` do pacote empacotado iguais ao hash da fonte e ao `HEAD`; falha se divergirem |
| Cobertura | `./gradlew :app:testDebugUnitTest --tests '*ManualCoverageTest*'` | 30/30 destinos, 0 duplicados, 0 assunto com tela |
| Unidade do app | `./gradlew :app:testDebugUnitTest` | resolver, busca, histórico, carimbo verdes |
| Instrumentados | `./gradlew :app:connectedDebugAndroidTest` | leitura, ajuda contextual, folha de campo, janelas |
| Regressão | `./gradlew :core:domain:test` + suíte do app | tudo verde, nada removido/ignorado |
| Tamanho | `assembleRelease` antes/depois | ∆ ≤ 12 MB registrado (NFR-1002, SC-1013) |
| Tempos | macrobenchmark/medição manual registrada | ≤ 300/300/200/200 ms (SC-1014) |
| Rede | modo avião + Network Inspector na abertura, rolagem, busca, figura e ajuda rápida | 0 requisições feitas pelo app; qualquer requisição registrada reprova (FR-1033, NFR-1005) |
| Fluidez | `Macrobenchmark` `FrameTimingMetric` na rolagem do capítulo com mais figuras | p50/p90/p95 de `frameOverrunMs` e frames perdidos registrados; «sem jank» só com número ao lado (achado A2) |

Resultados de medição serão registrados nesta seção quando existirem; até lá, as metas continuam **provisórias** (V.9).

### Medições de 2026-12-02 (AVD `hotwheels_test`, API 36)

| Medida | Número | Como |
|---|---|---|
| Pacote da ajuda dentro do release | **8,24 MB** sem compressão, **7,55 MB** comprimidos em 104 arquivos | `unzip -v app-release.apk` |
| APK de release | **40.148.054 bytes** | `stat -c%s` |
| Abertura fria do processo (debug) | 2.590 / 2.238 / 2.547 ms — mediana **2.547 ms** | `adb shell am start -W` após `force-stop`, 3 execuções |
| Permissões de rede | **nenhuma** (`INTERNET` e `ACCESS_NETWORK_STATE` removidos com `tools:node="remove"`) | `aapt2 dump permissions` do release |

Macrobenchmark (`:benchmark:connectedBenchmarkBenchmarkAndroidTest`, classe `HelpBenchmark`, build `benchmark` x86_64, `CompilationMode.Partial`, 2026-12-03, 01:03, AVD `sdk_gphone64_x86_64` API 36, 2 núcleos, software GL):

| Medida (SC-1014) | Meta | n | Mediana | p90 | Máx. |
|---|---|---|---|---|---|
| Abertura da central | ≤ 300 ms | 3 | **827 ms** | 827 ms | 832 ms |
| Abertura de capítulo (3. Primeiros passos) | ≤ 300 ms | 3 | **266 ms** | 266 ms | 374 ms |
| Pesquisa «frete» (inclui debounce de 150 ms) | ≤ 200 ms | 3 | **352 ms** | 352 ms | 392 ms |
| Ajuda rápida do campo Fabricante | ≤ 200 ms | 2 | **1.228 ms** | 1.228 ms | 1.349 ms |

Fluidez da rolagem do capítulo 3 (`FrameTimingMetric`, 5 iterações, 8 swipes por iteração, 807 frames):
`frameOverrunMs` **p50 21,9 ms · p90 56,0 ms · p95 68,5 ms · p99 86,5 ms**; 94,7% dos frames com
overrun > 0 e 63,3% acima de 16,7 ms. Números de emulador com renderização por software — **não
atendem às metas de SC-1014** e mostram jank real nesse ambiente; um aparelho físico é necessário
para decidir se a meta vale ou se a spec precisa ser revista. A decodificação JSON saiu da main
thread nesta rodada (`AssetManualContentRepository`, `Dispatchers.Default`), com ganho pequeno mas
consistente nos tempos de central e ajuda rápida.

**Não medido** (não declarado como verificado): memória de bitmaps durante a rolagem (NFR-1003) e
requisições de rede em sessão de Network Inspector — a segunda é estruturalmente impossível (sem
permissão de INTERNET no APK). A abertura fria do processo não substitui as metas por tela.

---

## Riscos e mitigação

| Risco | Mitigação |
|---|---|
| Parser engolir uma seção e o capítulo sair incompleto | validador exige todas as seções presentes na fonte; teste com os 35 capítulos reais; `verifyManualHelp` pega divergência |
| Tabela larga ilegível em 360 dp com fonte 200% | tabela > 3 colunas vira pares rótulo/valor em compacta; teste instrumentado com a tabela de elementos |
| Botão de ajuda em tela sem destino (nunca deve acontecer) | `HelpTopBarAction` não desenha nada sem destino; cobertura falha o build antes |
| Registrar leitura a cada abertura inflando escrita | escrita só ao abrir o tópico (não por rolagem), com deduplicação e corte em 5 |
| Pacote grande demais | limites por arquivo no contrato, figuras só referenciadas, medição de APK antes de concluir |
| Mudança de fonte esquecida | geração é pré-requisito do build; `verifyManualHelp` compara o pacote empacotado com a fonte e o `HEAD` e falha em divergência; carimbo visível no rodapé |
| `cobre` sem nenhuma tela real hoje: o caminho «capítulo-mãe» do resolver só é exercitado por fixture | **Limitação registrada (achado I5)**: nenhum capítulo usa `cobre` enquanto todo destino tiver `tela` (R-13), então `atStart` é provado por fixture em T1030/T1034 e por `HelpContextualCoverageTest` (T1049) — que passa a cobrir a primeira rota `cobre` real automaticamente, sem tarefa nova; o validador (T1010) reprova `cobre` com rota inexistente ou já usada como `tela`. Até existir tal tela, o comportamento em produção desse ramo não é verificável e não será declarado como verificado |

## Definition of Done (FR-1020, achado G6)

Uma entrega só é considerada pronta quando:

1. os testes da feature e a regressão do projeto estão verdes, sem teste removido, ignorado ou afrouxado;
2. **toda alteração de funcionalidade que mude o que o usuário vê ou faz atualiza o manual na mesma entrega e regenera o pacote** — a fonte é `docs/manual/MANUAL_USUARIO_COMPLETO.md`, a regeneração é `:app:generateManualHelp` e `:app:verifyManualHelp` reprova o build se o pacote empacotado não corresponder à fonte e ao `HEAD` (FR-1020, G6);
3. as medições de `§Verificação` que a entrega afeta foram refeitas e registradas em `docs/validacao.md`; o que não foi medido não é declarado como verificado;
4. a documentação de apoio (`INDICE_FUNCIONALIDADES.md`, `MATRIZ_COBERTURA.md`) usa o mesmo carimbo de geração da central.

## Complexity Tracking

Nenhuma violação constitucional identificada; tabela de justificativas não se aplica. Decisões com alternativa relevante estão registradas em `research.md` (R-01 a R-14) e no formato do pacote (contrato §1–§4).
