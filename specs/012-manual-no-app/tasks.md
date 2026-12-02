# Tasks: Manual do Usuário integrado ao aplicativo

**Input**: [`spec.md`](./spec.md) (FR-1001–FR-1040, NFR-1001–NFR-1008, SC-1001–SC-1014, D-01–D-08, 5 clarificações de 2026-12-02), [`plan.md`](./plan.md), [`research.md`](./research.md) (R-01…R-14), [`data-model.md`](./data-model.md), [`contracts/`](./contracts/) e Constituição v1.3.0

**Pré-requisitos**: plano de 2026-12-02 com Constitution Check verde; nenhuma clarificação pendente. O build exige **JDK 17**; nesta máquina só havia JRE 8 (sem `javac`), então o baseline rodou com Temurin 17.0.21.1 instalado no projeto em `.tools/jdk17` (ignorado pelo git) e exposto por `JAVA_HOME`.

**Testes**: obrigatórios (V.1, V.2, V.4). Cada tarefa declara **Aceite** (critério verificável), **Teste** (como provar) e **Janela** (classe de janela; «não se aplica» quando não há interface). A **Evidência** é preenchida só com a saída real dos comandos, na execução — neste documento ela aparece como «a registrar».

**Numeração**: a partir de **T1001**, para não colidir com as specs 001–011 (maior id existente: T921). **T1049–T1052** foram acrescentadas depois do `/speckit-analyze` de 2026-12-02 (achados U1, G2, G1 e U2) sem renumerar as existentes: T1049 fica na fase de US3; T1050, T1051 e T1052 na fase de polish.

## Formato: `[ID] [P?] [Story] Descrição — arquivo`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência pendente)
- **[Story]**: US1–US5, conforme `spec.md`
- **Janela**: C = compacta < 600 dp, M = média 600–839 dp, E = expandida ≥ 840 dp, F = fonte 200%, P = paisagem/altura reduzida
- Nenhuma tarefa altera esquema Room, migração, rota existente, `bottomTabs`, `applicationId`, `versionName`/`versionCode` ou permissão (FR-1035, FR-1036, FR-1007)

**Scripts do Spec Kit**: `.specify/scripts/powershell/setup-tasks.ps1 -Json` executado em 2026-12-02 → `FEATURE_DIR = specs/012-manual-no-app`, `AVAILABLE_DOCS = [research.md, data-model.md, contracts/, quickstart.md]`, template `.specify/templates/tasks-template.md`. `.specify/extensions.yml` não existe: sem hooks `before_tasks`/`after_tasks`.

---

## Phase 1: Setup (base compartilhada)

**Propósito**: baseline medido, módulo de geração criado, assets gerados ligados ao build e vocabulário pt-BR — sem nenhum comportamento novo visível ao usuário.

- [x] T1001 Confirmar o baseline antes de tocar em código: `git status --short`, `git log --oneline -1`, `./gradlew :app:assembleDebug`, `:app:testDebugUnitTest`, `:core:domain:test`, e registrar também `ls docs/manual/capturas | wc -l` (esperado **69**) e `wc -l docs/manual/MANUAL_USUARIO_COMPLETO.md` (esperado **3388**). **Aceite**: build e suítes passam **antes** de qualquer alteração; falha pré-existente é registrada com nome do teste e motivo, nunca mascarada. **Teste**: saídas registradas em `build-logs/t1001-baseline.log` e citadas aqui. **Janela**: build apenas. **Evidência** (2026-12-02, `HEAD=10a6931`): `build-logs/t1001-baseline.log` — `BUILD SUCCESSFUL in 3m 29s`, exit 0; `:app:testDebugUnitTest` 155 testes, 0 falhas; `:core:domain:test` 82 testes (UP-TO-DATE nesta execução), 0 falhas; `:app:assembleDebug` gerou `app-debug.apk` com 89.984.030 bytes; fonte com 3.388 linhas e 69 capturas, como o esperado.

- [x] T1002 [P] Criar o módulo JVM de geração: `tools/manualgen/build.gradle.kts` com `kotlin("jvm")`, `application`, `junit` de teste e nenhuma dependência de Android; `tools/manualgen/src/main/kotlin/br/com/diecastcollector/manualgen/Main.kt` com `fun main(args)` lendo `--source`, `--output`, `--app-version` e falhando com mensagem em pt-BR quando faltar argumento; `settings.gradle.kts` com `include(":tools:manualgen")`. **Aceite**: módulo compila sem Android; nenhuma dependência nova em `gradle/libs.versions.toml` (só plugin `kotlin-jvm`, já declarado); o módulo não entra no APK nem no grafo de runtime do `:app`. **Teste**: `./gradlew :tools:manualgen:test :tools:manualgen:build`. **Janela**: não se aplica. **Evidência** (2026-12-02): `./gradlew :tools:manualgen:test` → `BUILD SUCCESSFUL in 7s`, exit 0, 3 testes em `ArgsTest` (os três argumentos são lidos; argumento desconhecido e valor ausente falham). A primeira execução reprovou porque o CLI chamava `exitProcess` e derrubava a JVM de teste: corrigido para `ManualgenException`, capturada em `main`. `compileKotlin`/`jar` com `jvmToolchain(17)`; nenhuma linha nova em `gradle/libs.versions.toml`; o `:app` alcança o módulo só pela configuração `manualgenRuntime`, sem entrar no APK.

- [x] T1003 [P] Acrescentar em `app/src/main/res/values/strings.xml` o bloco de ajuda, em pt-BR: `help_entry_title` («Ajuda e Manual»), `help_entry_subtitle` («Manual completo, busca e ajuda por tela — funciona offline»), `help_title`, `help_search_hint`, `help_search_empty_title`, `help_search_empty_hint`, `help_clear_search`, `help_back_to_index`, `help_faq_title`, `help_troubleshooting_title`, `help_history_title`, `help_history_clear`, `help_history_clear_confirm`, `help_field_action` («Ajuda sobre %1$s»), `help_context_action` («Ajuda desta tela»), `help_close`, `help_version_line` («Manual %1$s · %2$s · app %3$s»), `help_package_error`, `help_result_count`. **Aceite**: nenhuma chave duplicada nem sinônimo de texto existente (II.5); nenhuma chave removida/renomeada; nenhum texto de manual copiado para `strings.xml` (FR-1011) — aqui só rótulos de interface (FR-1037). **Teste**: `./gradlew :app:lintDebug` sem `HardcodedText`; XML validado. **Janela**: C, F. **Evidência** (2026-12-02): 19 chaves acrescentadas (`help_entry_title`…`help_result_count`), sem `name` duplicado (`grep -o 'name="…"' | sort | uniq -d` vazio); `:app:lintDebug` → `BUILD SUCCESSFUL in 3m 35s`, exit 0, **0 erros**; as chaves aparecem apenas como `UnusedResources` (esperado até as fases 3–6 as consumirem).

- [x] T1004 [P] Ligar o pacote gerado ao build em `app/build.gradle.kts` — **só a ligação das tasks e do asset srcDir**: `android.sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/manual/assets"))`; configuração `manualgenRuntime` (não consumível, resolvível) com `manualgenRuntime(project(":tools:manualgen"))`; task `generateManualHelp` (tipo `JavaExec`, classe principal de `:tools:manualgen`, `--source`/`--output`/`--app-version`, `inputs.file` da fonte, `inputs.dir` das capturas, `outputs.dir` do pacote); task `verifyManualHelp` que **não depende de `generateManualHelp` nem regenera**: lê `manifest.json` de um provider fixo do `build/`, compara `manual.sha256` com o SHA-256 atual da fonte e `stamp.commit` com `git rev-parse --short HEAD`, e falha com mensagem em pt-BR nomeando qual dos dois divergiu (ADR-007 §5). **Aceite**: as duas tasks existem e aparecem no grupo `manual`; `verifyManualHelp` não tem `dependsOn` da geração; o asset srcDir está registrado e `assembleDebug` continua verde com o diretório vazio; nada é escrito em `app/src`; nenhum asset de manual commitado. **Fora do escopo desta tarefa**: gerar o pacote, a verificação verde e a dependência de `mergeDebugAssets`/`mergeReleaseAssets`/`check` — vão para T1014, porque dependem do parser/escritor (T1009–T1013). **Teste**: `./gradlew :app:tasks --group manual` e `./gradlew :app:assembleDebug`. **Janela**: não se aplica. **Evidência** (2026-12-02, `build-logs/t1002-t1004-r2.log`): `./gradlew :app:tasks --group manual` lista `generateManualHelp` e `verifyManualHelp` (`BUILD SUCCESSFUL in 2s`); `:app:assembleDebug` verde com o asset vazio (20s, exit 0); `:app:verifyManualHelp` falha **só** por «Pacote de ajuda ausente…», sem erro de configuration cache (o SHA-256 passou para dentro do `doLast`); `:app:generateManualHelp` sai 1 com «gerador incompleto… T1009–T1014» — stub esperado, não falha da ligação.

**Checkpoint**: módulo, tasks e strings prontos; app continua idêntico ao baseline.

---

## Phase 2: Foundational (bloqueia todas as histórias)

**Propósito**: a fonte corrigida e marcada, o gerador completo com o pacote verificado, os modelos/repositório de leitura e as duas rotas. Nada disso é visível isoladamente, mas tudo é consumido por US1–US5.

**⚠️ CRÍTICO**: nenhuma história começa antes do checkpoint desta fase.

- [ ] T1005 Corrigir a fonte em `docs/manual/MANUAL_USUARIO_COMPLETO.md`: escrever o **capítulo 36 — Tela do modelo** (DG-01: cabeçalho do modelo, faixa de variantes, ações do nível modelo, estados vazio/incompleto, como acessar por `catalog/model/{id}/detail`, figuras existentes que se aplicam) e corrigir o **capítulo 6** (DG-02: o toque no cartão abre a tela do modelo destacando a variante de origem, não o cadastro de unidade). **Aceite**: nenhuma tela, botão ou comportamento descrito que não exista no app (FR-1018); nenhuma funcionalidade de negócio alterada no código; texto em pt-BR com a terminologia do manual. **Teste**: revisão contra `AppNavHost.kt` e `ModelDetailScreen.kt`; nada a compilar. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1006 Corrigir a fonte no mesmo arquivo: marcar o **capítulo 7 (Busca)** como histórico (DG-03), substituir os três carimbos divergentes por **um** carimbo de versão/commit em `MANUAL_USUARIO_COMPLETO.md`, `INDICE_FUNCIONALIDADES.md` e `MATRIZ_COBERTURA.md` (DG-04) e conferir que «Problemas comuns»/«Mensagens e situações especiais» cobrem a FAQ (DG-05, sem texto novo). **Aceite**: o capítulo 7 continua no documento e deixa de ser índice de tela; os três arquivos citam o mesmo commit; nenhuma seção de FAQ escrita à mão. **Teste**: `grep -n` dos carimbos nos três arquivos. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1007 Acrescentar o bloco `<!-- help … -->` a **todos** os capítulos em `docs/manual/MANUAL_USUARIO_COMPLETO.md`, conforme `contracts/source-markup.md`: 30 capítulos com `tela:` (mapa R-13, incluindo o 36 novo), 5 com `assunto: true` (1, 2, 3, 4, 35) e o 7 com `assunto: true` + `historico: true`. **Aceite**: todo capítulo não histórico tem exatamente uma relação; nenhum destino repetido; `assunto` nunca convive com `tela`/`cobre`; o bloco é invisível no Markdown renderizado e no PDF. **Teste**: `./gradlew :app:generateManualHelp` (validador de metadados). **Janela**: não se aplica. **Evidência parcial** (2026-12-02): blocos inseridos nos **34 capítulos existentes** — 29 com `tela:` (mapa R-13), 5 com `assunto: true` (1, 2, 3, 4, 35) e o 7 com `assunto: true` + `historico: true`; a fonte passou de 3.388 para 3.564 linhas e a validação real acusou **0 problemas**. Falta o **capítulo 36**, que só existe depois de T1005 — por isso esta tarefa continua aberta.

- [ ] T1008 Acrescentar `elementos:` nos capítulos 8, 9, 11, 12 e 13 (R-14), com identificadores `kebab-case` cujo valor é o rótulo exato da primeira coluna de «Elementos da tela» daquele capítulo. **Aceite**: todo identificador resolve para uma linha existente; nenhum identificador duplicado no documento; nenhuma linha da tabela alterada. **Teste**: `./gradlew :app:generateManualHelp` + inspeção de `elements[]` em `app/build/generated/manual/assets/manual/topics/09-*.json`. **Janela**: não se aplica. **Evidência**: a registrar.

- [x] T1009 Implementar leitura e parsing em `tools/manualgen/src/main/kotlin/.../SourceReader.kt`, `MarkdownParser.kt` e `InlineMarkdown.kt`: capítulos `# N. Título`, seções `### Título`, parágrafos, listas, passos, tabelas, `<figure>`/`<figcaption>`, e inline `**negrito**`, `*ênfase*`, `` `código` ``, links internos. **Aceite**: os 35 capítulos e 117 referências de figura são reconhecidos, com `src`, `alt` e `figcaption` preservados no bloco; seção desconhecida vira seção genérica com o título original (FR-1014); seção vazia é erro com capítulo e linha; nenhuma dependência de Markdown. **Teste**: `./gradlew :tools:manualgen:test --tests '*MarkdownParserTest*'` com fixtures dos capítulos reais e um capítulo sintético. **Janela**: não se aplica. **Evidência** (2026-12-02, `build-logs/t1009-tests.log`): `HelpMetadata.kt` + `MarkdownParser.kt` leem os 35 capítulos reais e a geração produziu **34 tópicos e 67 figuras distintas, 0 ausentes**, com `src`/`alt`/`figcaption` preservados; `ParserValidatorTest` (12 testes) cobre seção desconhecida mantendo o título, figura, tabela, bloco `help` e campo desconhecido com a linha. Os testes ficaram em `ParserValidatorTest`/`ExtractorsWriterTest` (nome do plano era `MarkdownParserTest`).

- [x] T1010 Implementar `HelpMetadata.kt` e `Validator.kt`: parse do bloco `help`, checagem das invariantes de `contracts/manual-package.md` §1 (todo destino em exatamente um `screens`/`covers`, nenhum duplicado, assunto sem telas, histórico fora do índice) e de NFR-1006 (âncoras e links internos). A lista de destinos vem de `--routes`, gerada do código (ver T1016), nunca de lista paralela no gerador. **Aceite**: cada violação falha a geração com capítulo/linha e mensagem em pt-BR; relação ausente não é tolerada como assunto (FR-1016 b); figura sem `alt` ou com `alt` em branco falha nomeando capítulo, linha e `src` (FR-1019, achado U3). **Teste**: `:tools:manualgen:test --tests '*ValidatorTest*'` com um fixture por caso (a–e) de FR-1016 e um fixture de figura sem `alt`. **Janela**: não se aplica. **Evidência** (2026-12-02): regras 1–7 implementadas; a fonte real passou com 0 problemas e os casos negativos são provados em `ParserValidatorTest` (sem bloco `help`, `assunto` com `tela`, rota repetida, rota fora do host quando `--routes` é passado, rótulo de elemento inexistente, seção vazia, figura sem `alt`, link interno que não resolve). Dois defeitos reais apareceram e foram corrigidos: figuras do **intro** não eram verificadas (só as de seção) e o erro de `alt` vazio só passou a ser pego depois disso. Sem `--routes`, as regras que dependem do host não são avaliadas — nunca aprovadas por omissão.

- [x] T1011 Implementar `ElementExtractor.kt` (linha da tabela → `ElementHelp` com `id`, `label`, `text`, `rule`, `example`, `blockId`) e `FaqExtractor.kt` («Problemas comuns» e «Mensagens e situações especiais» → `FaqItem` com `kind`, `question`, `answer`, `blockId`, `groupId`). **Aceite**: `text` sempre derivado da linha (FR-1030); `rule`/`example` nulos quando a fonte não os traz — nunca inventados; grupo do item é o grupo do capítulo de origem (Clarifications 2026-12-02); nenhum item de capítulo histórico. **Teste**: `:tools:manualgen:test --tests '*ElementExtractorTest' --tests '*FaqExtractorTest'`. **Janela**: não se aplica. **Evidência** (2026-12-02): `ExtractorsWriterTest` prova que o texto do elemento vem da linha da tabela, que `rule`/`example` ficam nulos quando a fonte não os traz e que a FAQ deriva das tabelas de «Problemas comuns» e «Mensagens…» com o `blockId` de origem e o grupo do capítulo. Na fonte real: **184 itens de FAQ** (problema + mensagem). `elementos:` ainda não existe em nenhum capítulo — isso é T1008, então `hasQuickHelp` sai `false` em todos. 

- [x] T1012 Implementar `SearchIndexer.kt`: normalização (minúsculas, sem diacríticos, tokens 2–40, hífen/pontuação separam) e postagens `[topicId, blockId, inTitle]` sobre títulos, corpo, títulos de seção, itens de problemas comuns e FAQ. **Aceite**: capítulo histórico ausente do índice (FR-1013); `frete`/`FRETE`/`fréte` colapsam no mesmo termo; nenhum termo com 1 caractere ou com pontuação. **Teste**: `:tools:manualgen:test --tests '*SearchIndexerTest*'`. **Janela**: não se aplica. **Evidência** (2026-12-02): `search.json` com **1.464 termos** e 420 KB (compacto; com indentação passava de 800 KB e a geração reprovava o limite do contrato §4 — corrigido escrevendo o índice sem espaços). `ExtractorsWriterTest` prova `FRETE`=`fréte`, `inTitle` em título de seção e nenhum termo com menos de 2 caracteres; o capítulo 7 não entra (histórico).

- [x] T1013 Implementar `HelpPackageWriter.kt`: manifest, um JSON por tópico, cópia das figuras referenciadas (nome preservado) e `search.json`, com chaves ordenadas, UTF-8 sem BOM e carimbo vindo do commit (não do relógio). **Aceite**: duas execuções com a mesma entrada produzem bytes idênticos; limites de tamanho do contrato §4 respeitados; figura órfã não é copiada; `excluded.historical` = 1. **Teste**: `:tools:manualgen:test --tests '*HelpPackageWriterTest*'` comparando dois diretórios. **Janela**: não se aplica. **Evidência** (2026-12-02): pacote com **8.394 KB** (8,6 MB — abaixo dos 12 MB), manifest 36 KB e `search.json` 420 KB; **67 figuras** copiadas com o nome original, sem re-codificação, e `figures[]` com `sha256`, bytes, largura/altura e `usedBy`. `ExtractorsWriterTest` gera o mesmo pacote duas vezes em diretórios distintos e compara **todos os bytes**: idênticos.

- [x] T1014 Fechar o CLI em `Main.kt` e a integração de `generateManualHelp`, produzindo `app/build/generated/manual/assets/manual/`. **Aceite**: `./gradlew :app:generateManualHelp` sai **0** e produz o pacote; `./gradlew :app:verifyManualHelp` sai **0** sem regenerar; `mergeDebugAssets`/`mergeReleaseAssets`/`check` dependem de `generateManualHelp` e `verifyManualHelp`; `assembleDebug` gera o pacote antes do merge (o pacote entra em `assets/manual/`); mensagem de erro aponta arquivo e linha; nenhuma escrita fora de `build/`. **Teste**: `./gradlew :app:generateManualHelp`, `ls app/build/generated/manual/assets/manual`, `./gradlew :app:verifyManualHelp`, `:app:assembleDebug` e inspeção do `manifest.json` (**34 tópicos: 29 `tela` + 5 `assunto`**, capítulo 7 em `excluded.historicalChapters`; o capítulo 36 entra com T1005 e a cobertura dos 30 destinos com `--routes` em T1016). **Janela**: não se aplica. **Evidência** (2026-12-02, `build-logs/t1014-final.log`): `BUILD SUCCESSFUL in 3s`; `generateManualHelp` → «34 tópicos, 67 figuras (0 ausentes), 1464 termos, 8394 KB»; `verifyManualHelp` → «Pacote de ajuda confere com a fonte (5152e461…) e o commit 10a6931»; `assembleDebug` verde e o APK contém **103 entradas `assets/manual/`** (95.202.824 bytes, +5,2 MB sobre o baseline). **Prova de FR-1012** (`build-logs/t1014-fr1012-mudado.log` / `-restaurado.log`): com uma linha acrescentada na fonte, `verifyManualHelp` sai **1**; restaurada a fonte, sai **0** sem regenerar. `:app:check --dry-run` lista `generateManualHelp` e `verifyManualHelp`; `verifyManualHelp` tem `mustRunAfter(generateManualHelp)` (ordem sem dependência de regeneração).

- [ ] T1015 Provar o `verifyManualHelp` implementado em T1004 (comparação de `manual.sha256` e `stamp.commit` do pacote empacotado com a fonte atual e o `HEAD`, **sem regenerar**) e o teste `ManualStampTest` em `app/src/test/java/br/com/diecastcollector/feature/help/ManualStampTest.kt`, que abre o asset empacotado e confere `stamp.commit`, `manual.sha256`, `app.versionName` e `app.versionCode`. **Aceite**: com o pacote gerado, editar uma linha do manual e rodar `verifyManualHelp` **falha** nomeando qual dos dois divergiu (hash ou commit); regenerar faz a verificação passar (FR-1012, SC-1012); o teste falha se o carimbo não corresponder ao build. **Teste**: `./gradlew :app:verifyManualHelp` (falha esperada após editar a fonte, antes de regenerar) e `:app:testDebugUnitTest --tests '*ManualStampTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1016 Criar `app/src/test/java/br/com/diecastcollector/feature/help/ManualCoverageTest.kt` (Robolectric): coletar os padrões de rota de `Destination::class.sealedSubclasses` **mais** os `composable(...)` do `AppNavHost` (garantindo que a lista não é só a declarada), normalizar (sem query, argumentos como `{nome}`) e comparar com o manifest. **Aceite**: falha nomeando rota nova sem capítulo, rota duplicada, capítulo de assunto com tela e capítulo sem relação (FR-1015, FR-1016 a/b/d/e, SC-1004). **Teste**: `./gradlew :app:testDebugUnitTest --tests '*ManualCoverageTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1017 Criar `app/src/main/java/br/com/diecastcollector/feature/help/HelpModels.kt` (manifest, grupo, tópico, seção, bloco, `ElementHelp`, `FaqItem`, `HistoryEntry`) e `AssetManualContentRepository.kt` lendo com `org.json`; interface `ManualContentRepository` em arquivo próprio. **Aceite**: nenhuma dependência nova; `schema != 1` gera erro tipado com código de correlação (V.6); tópico decodificado sob demanda; manifest decodificado uma vez e memorizado. **Teste**: `:app:testDebugUnitTest --tests '*AssetManualContentRepositoryTest*'` (Robolectric, lendo o pacote gerado). **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1018 Criar `ManualSearchIndex.kt` (carregamento lazy com `Mutex`, `Map<String, List<Posting>>` ordenado, consulta por prefixo) e testá-lo em JVM com o `search.json` gerado. **Aceite**: primeiro caractere já devolve resultados; nenhuma leitura de arquivo por tecla depois do primeiro carregamento; nenhum resultado de capítulo histórico. **Teste**: `:app:testDebugUnitTest --tests '*ManualSearchIndexTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1019 Acrescentar as rotas `Destination.Help` (`help`) e `Destination.HelpTopic` (`help/topic/{topicId}?blockId=&query=&from=`) em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`, o `LocalHelpContext` no shell (padrão de rota de `currentBackStackEntry`), e os bindings em `app/src/main/java/br/com/diecastcollector/di/HelpModule.kt` + o `DataStore` `manual_history` em `di/PreferencesModule.kt`. **Aceite**: `bottomTabs` continua com cinco itens; nenhuma rota existente alterada; telas dentro da central recebem `routePattern = null`; um único dono do arquivo de preferências (padrão de 006). **Teste**: `./gradlew :app:compileDebugKotlin`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1020 Criar `ManualHistoryStore.kt` sobre o `DataStore` `manual_history`: `history()`, `recordRead(topicId, title)` (remove duplicata, insere no início, corta em 5) e `clearHistory()`, tolerante a JSON corrompido e a `topicId` inexistente. **Aceite**: no máximo 5 entradas, mais recente primeiro (NFR-1008); sobrevive a instância nova do store; nada entra no backup nem no banco (D-06, FR-1035). **Teste**: `:app:testDebugUnitTest --tests '*ManualHistoryStoreTest*'` com `DataStore` em diretório temporário. **Janela**: não se aplica. **Evidência**: a registrar.

**Checkpoint** (estado real em 2026-12-02): fonte marcada nos 34 capítulos (correções DG-01/02 e capítulo 36 ainda em T1005; `elementos:` em T1008) e pacote gerado/verificado com 34 tópicos; a cobertura 30/30 depende de T1016 (`ManualCoverageTest` + `--routes`). Leitura, busca e histórico podem começar.

---

## Phase 3: US1 (P1) — Consultar o manual dentro do app, sem internet 🎯 MVP

**Goal**: Ajustes → «Ajuda e Manual» abre a central no índice por grupos; o usuário lê qualquer capítulo com figuras, volta, e segue na leitura sequencial — tudo em modo avião.

**Independent Test**: em modo avião, abrir Ajustes → Ajuda e Manual, navegar até «29. Backup e restauração», ler texto/tabelas/figuras, voltar ao índice e avançar pela leitura sequencial.

- [ ] T1021 [US1] Implementar `app/src/main/java/br/com/diecastcollector/feature/help/HelpHubScreen.kt`: grupos do índice na ordem do manifest, tópicos numerados, atalho para «Manual completo» (leitura sequencial a partir do primeiro tópico), rodapé com `help_version_line` (versão declarada + carimbo commit/data + versão do app) e estados de carregando/erro. **Aceite**: nenhuma entrada vazia (SC-1003); capítulo 7 ausente; três toques de Ajustes ao texto de um capítulo (SC-1002); nenhum texto literal. **Teste**: `./gradlew :app:compileDebugKotlin`. **Janela**: C, M, E, F, P. **Evidência**: a registrar.

- [ ] T1022 [US1] Implementar `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`: seções na ordem do manual, blocos (`paragraph`, `list`, `steps`, `table`, `figure`, `callout`), figuras via Coil com legenda, `alt` e fallback neutro quando o arquivo falta, links internos que navegam para o tópico/âncora, ação «voltar ao índice» sempre disponível e **ação de pesquisa** na barra superior que abre `help?focus=search&from=<tópico atual>`, mantendo o capítulo na pilha (FR-1006). **Aceite**: a pesquisa é alcançável a partir do capítulo em um toque, sem sair da central (FR-1006); seção ausente não deixa título vazio (FR-1014); figura ausente não quebra o layout (FR-1019); nenhuma requisição de rede na abertura nem na rolagem (medido em T1044, achado A2); a rolagem não salta ao carregar figura. **Teste**: `:app:compileDebugKotlin`. **Janela**: C, M, E, F, P. **Evidência**: a registrar.

- [ ] T1023 [US1] Adicionar em `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt` o item «Ajuda e Manual» (título + subtítulo, mesmo formato dos itens existentes, ícone `HelpOutline`, alvo ≥ 48 dp) e ligar `onHelp` no `AppNavHost`. **Aceite**: nenhuma aba nova; nenhuma ação existente de Ajustes alterada; item alcançável por teclado/D-pad; rótulo semântico. **Teste**: `:app:compileDebugKotlin`. **Janela**: C, M, E, F. **Evidência**: a registrar.

- [ ] T1024 [US1] Implementar `app/src/main/java/br/com/diecastcollector/feature/help/HelpViewModel.kt` com estado da central e do tópico (carregando, conteúdo, erro tipado), sem estado de histórico (T1039) e preservação de tópico/rolagem em recriação de janela. **Aceite**: erro de pacote aparece como mensagem pt-BR com código no log, sem fechar o app (V.6); nenhuma chamada de rede; estado não é persistido entre sessões; o `ViewModel` da central/tópico **não** lê `ManualHistoryStore` nem mantém lista de histórico — essa superfície é exclusiva de T1039 (D1 da análise). **Teste**: `:app:testDebugUnitTest --tests '*HelpViewModelTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1025 [P] [US1] Escrever `app/src/androidTest/java/br/com/diecastcollector/help/HelpHubTest.kt`: abrir por Ajustes, conferir grupos e ausência do capítulo 7, abrir «29», voltar preservando a posição, avançar pela leitura sequencial, conferir rodapé com as três versões. **Aceite**: cada asserção falharia se o comportamento não existisse; nenhum `Thread.sleep`; sem dependência de rede. **Teste**: `./gradlew :app:connectedDebugAndroidTest --tests '*HelpHubTest*'`. **Janela**: C, M. **Evidência**: a registrar.

**Checkpoint (MVP)**: manual inteiro legível offline a partir de Ajustes; validar SC-1001, SC-1002, SC-1003, SC-1009 (parte de leitura) antes de seguir.

---

## Phase 4: US2 (P2) — Encontrar um assunto pela pesquisa

**Goal**: a pesquisa devolve resultados a partir do primeiro caractere, refina a cada tecla, ignora caixa/acento, abre o capítulo no trecho e trata «nenhum resultado» com mensagem própria.

**Independent Test**: digitar `frete`, `FRETE`, `fréte`; apagar e voltar ao índice; buscar termo inexistente; abrir um resultado e conferir o trecho.

- [ ] T1026 [P] [US2] Escrever `app/src/test/java/br/com/diecastcollector/feature/help/HelpSearchViewModelTest.kt`: `primeiroCaractereJaFiltra`, `cadaCaractereRefina`, `apagarAmplia`, `caixaEAcentoNaoImportam`, `termoParcialEncontra`, `termoSoEspacosVoltaAoIndice`, `termoSemResultadoTemMensagemPropria`, `nuncaRetornaCapituloHistorico`, `debounceLimitaConsultas`, `naoPassaPorEstadoVazioEntreTermos`. **Aceite**: cada teste falharia sem o comportamento; debounce de 150 ms provado com 1 consulta para três teclas; nenhum `@Ignore`. **Teste**: `:app:testDebugUnitTest --tests '*HelpSearchViewModelTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1027 [US2] Implementar a busca em `HelpHubScreen.kt`/`HelpViewModel.kt` e `ManualSearchIndex.kt`: campo sempre visível no topo, resultados com título do tópico, grupo e trecho com o termo destacado (`AnnotatedString`), estado de nenhum resultado com «Limpar» e «Voltar ao índice», contagem anunciada ao TalkBack, e tratamento do argumento `focus=search` (abre com o campo focado, sem perder o capítulo de origem na pilha — FR-1006). **Aceite**: nenhum Enter/botão de pesquisar (FR-1021); termo visível ao não achar (FR-1025); lista não vazia entre termos (FR-1028); busca não toca acervo nem índices do catálogo (FR-1027). **Teste**: `:app:compileDebugKotlin` + `:app:testDebugUnitTest`. **Janela**: C, M, E, F. **Evidência**: a registrar.

- [ ] T1028 [US2] Implementar a abertura no ponto: navegação para `help/topic/{topicId}?blockId=…&query=…`, `LazyListState` posicionando no bloco e destaque das ocorrências no texto do bloco. **Aceite**: 100% dos toques abrem no trecho (SC-1008); bloco inexistente cai no início do capítulo sem erro; destaque não altera o texto exibido. **Teste**: `:app:compileDebugKotlin`. **Janela**: C, M, E. **Evidência**: a registrar.

- [ ] T1029 [P] [US2] Escrever `app/src/androidTest/java/br/com/diecastcollector/help/HelpSearchTest.kt`: digitação incremental, resultados por tecla, abertura no trecho, mensagem de nenhum resultado e TalkBack anunciando a contagem. **Aceite**: nenhuma espera fixa; o teste falha se a busca exigir confirmação. **Teste**: `:app:connectedDebugAndroidTest --tests '*HelpSearchTest*'`. **Janela**: C, M. **Evidência**: a registrar.

**Checkpoint**: US1 e US2 funcionam independentemente; SC-1005 a SC-1008 verificados.

---

## Phase 5: US3 (P2) — Pedir ajuda na tela em que está

**Goal**: o botão de ajuda do topo abre o capítulo da tela atual (ou o capítulo-mãe), e fechar devolve a tela de origem intacta.

**Independent Test**: em Duplicados, acionar a ajuda e conferir o capítulo 21; em `catalog/model/{id}/detail`, conferir o capítulo 36; fechar e conferir filtros/rolagem preservados; conferir que nenhuma tela abre o capítulo histórico.

- [ ] T1030 [P] [US3] Escrever `app/src/test/java/br/com/diecastcollector/feature/help/HelpResolverTest.kt` (JVM puro): `telaVenceCobre`, `semTelaUsaCobreNoInicio`, `semRelacaoDevolveNull`, `capituloDeAssuntoNuncaEDestino`, `queryNaRotaNaoMudaResolucao`, `argumentoDeRotaNaoMudaResolucao`, `rotaDesconhecidaDevolveNull`. **Aceite**: precedência fixa de D-08 provada; nenhuma resolução por semelhança de nome. **Teste**: `:app:testDebugUnitTest --tests '*HelpResolverTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1031 [P] [US3] Criar `app/src/main/java/br/com/diecastcollector/ui/components/HelpTopBarAction.kt`: ícone de ajuda com `help_context_action`, 48 dp, oculto quando `HelpResolver` devolve `null`, navegando para `help/topic/{topicId}?from=<rota atual>`. **Aceite**: componente único reutilizado (II.5, FR-1038); nenhum texto literal; nenhuma ação existente substituída. **Teste**: `:app/compileDebugKotlin`. **Janela**: C, M, E, F. **Evidência**: a registrar.

- [ ] T1032 [US3] Acrescentar `HelpTopBarAction()` em `actions` das barras superiores das 30 telas cobertas — `DashboardScreen`, `CatalogScreen`, `CreateEntryScreen`, `VariantFormScreen`, `IncompleteEntriesScreen`, `ModelFormScreen`, `ModelDetailScreen`, `VariantEditScreen`, `AddExemplarScreen`, `ExemplarListScreen`, `ExemplarDetailScreen`, `CollectionsScreen`, `CollectionDetailScreen`, `CollectionFormScreen`, `SeriesScreen`, `BarcodeScanScreen`, `DuplicatesScreen`, `NegotiationScreen`, `WishlistScreen`, `WishlistFormScreen`, `FinanceScreen`, `LocationsScreen`, `LocationContentsScreen`, `SettingsScreen`, `BackupScreen`, `ReportsScreen`, `ImportScreen`, `DataControlScreen`, `AboutScreen`, `PrivacyPolicyScreen` em `app/src/main/java/br/com/diecastcollector/feature/**` (os nomes de arquivo devem ser conferidos no repositório antes de cada edição; onde a tela não tiver barra superior, acrescentar **somente** a ação no cabeçalho já existente da `FormColumn`, sem criar `Scaffold` novo nem mover conteúdo). **Aceite**: em cada tela a única diferença é a nova ação (título, navegação, ações existentes e conteúdo intactos — FR-1003/FR-1007); tela sem barra superior recebe a ação no local equivalente já existente (ex.: `Scaffold` com `topBar` criada para o título) sem reorganizar o restante; a lista de 30 telas fecha com `ManualCoverageTest`. **Teste**: `:app:compileDebugKotlin` + `ManualCoverageTest`. **Janela**: C, M, E, F, P. **Evidência**: a registrar.

- [ ] T1033 [US3] Implementar o retorno preservando estado: `from` na rota, `popBackStack` no fechar e nenhuma entrada duplicada no histórico de navegação (toque duplo). **Aceite**: fechar devolve a tela com rolagem/filtros/texto digitados iguais (SC-1009); nenhum ciclo de voltar; nenhum empilhamento duplicado. **Teste**: `:app/compileDebugKotlin`. **Janela**: C, M, E, P. **Evidência**: a registrar.

- [ ] T1034 [P] [US3] Escrever `app/src/androidTest/java/br/com/diecastcollector/help/HelpContextualTest.kt`: Duplicados → capítulo 21; tela do modelo → capítulo 36; capítulo-mãe abre no início (fixture com `cobre`); fechar preserva estado; nenhum botão leva ao capítulo 7. **Aceite**: cobre SC-1009 e FR-1016a em execução real; SC-1009 nas 30 telas é fechado por T1049. **Teste**: `:app:connectedDebugAndroidTest --tests '*HelpContextualTest*'`. **Janela**: C, M. **Evidência**: a registrar.

- [ ] T1049 [US3] Escrever `app/src/test/java/br/com/diecastcollector/feature/help/HelpContextualCoverageTest.kt` parametrizado pelos **30 padrões de rota** (mesma lista de `ManualCoverageTest`): para cada destino, resolver via `HelpResolver` e afirmar que o `topicId` devolvido é o mesmo que o manifest declara para aquela rota, que capítulos de assunto nunca são devolvidos e que `cobre` abre no início. **Aceite**: uma rota com capítulo errado falha nomeando a rota e os dois tópicos; cobre SC-1009 sem depender de teste manual tela a tela (achado U1 da análise). **Teste**: `:app:testDebugUnitTest --tests '*HelpContextualCoverageTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

**Checkpoint**: US1–US3 independentes; SC-1009 completo.

---

## Phase 6: US4 (P3) — Entender um campo, uma dúvida comum e o histórico

**Goal**: ajuda rápida ao lado do campo sem sair do formulário; FAQ e solução de problemas agrupadas pelo grupo do índice; histórico dos últimos 5 tópicos com limpeza.

**Independent Test**: no formulário de variante, preencher «Série», abrir a ajuda de «Ano», conferir explicação vinda do manual e valores preservados; abrir dois capítulos e conferir o histórico; limpar.

- [ ] T1035 [P] [US4] Criar `app/src/main/java/br/com/diecastcollector/feature/help/HelpElementIds.kt` com os identificadores usados pelos formulários e o teste `ElementIdsContractTest` que confere que todo identificador existe em `elements[]` do pacote e que todo identificador do pacote é usado por algum formulário. **Aceite**: divergência entre fonte e código falha o teste com o nome do identificador (FR-1029); nenhum texto de ajuda no código. **Teste**: `:app:testDebugUnitTest --tests '*ElementIdsContractTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1036 [P] [US4] Criar `app/src/main/java/br/com/diecastcollector/ui/components/HelpFieldButton.kt` e `HelpFieldSheet.kt`: ícone 48 dp com `help_field_action`, `ModalBottomSheet` com texto, regra e exemplo do `ElementHelp`, fechamento devolvendo foco ao campo. **Aceite**: nenhum dado digitado é perdido (FR-1031, NFR-1007); com a folha aberta, girar a tela ou recriar a atividade mantém a **mesma** folha e o mesmo `ElementHelp`, e o fechamento devolve o foco ao campo (achado A1); rótulo semântico identifica o campo (FR-1032); conteúdo idêntico ao da fonte (FR-1030). **Teste**: `:app/compileDebugKotlin`. **Janela**: C, M, E, F, P. **Evidência**: a registrar.

- [ ] T1037 [US4] Integrar `HelpFieldButton` nos formulários: `CreateEntryScreen` (capítulo 8), `VariantFormScreen` (9), `ModelFormScreen` (11), `VariantEditScreen` (12), `AddExemplarScreen` (13), ao lado do rótulo do campo correspondente. **Aceite**: campo sem identificador na fonte não recebe botão; layout não quebra com fonte 200% (rótulo + ícone em `FlowRow`); nenhuma validação ou campo alterado. **Teste**: `:app/compileDebugKotlin` + `ElementIdsContractTest`. **Janela**: C, M, E, F, P. **Evidência**: a registrar.

- [ ] T1038 [US4] Implementar na central «Perguntas frequentes» e «Solução de problemas» a partir de `faq[]`, **agrupadas pelo grupo do índice** do capítulo de origem, cada item abrindo o capítulo no bloco de origem. **Aceite**: nenhum item sem grupo; nenhum texto novo; mesma lista para as duas visões, com o modo declarado (D-05, FR-1009). **Teste**: `:app/testDebugUnitTest --tests '*HelpFaqTest*'`. **Janela**: C, M, E, F. **Evidência**: a registrar.

- [ ] T1039 [US4] Implementar «Continuar de onde parei» na central lendo `ManualHistoryStore`, com ordem do mais recente, abertura direta do tópico e limpeza com diálogo de confirmação — **única** superfície de histórico da central, sem estado de histórico em T1024. **Aceite**: no máximo 5 (FR-1008); limpar confirma e esvazia; entradas obsoletas somem sem erro; nenhum outro arquivo lê `ManualHistoryStore` na interface (D1 da análise). **Teste**: `:app/testDebugUnitTest`. **Janela**: C, M, E, F. **Evidência**: a registrar.

- [ ] T1040 [P] [US4] Escrever `app/src/androidTest/java/br/com/diecastcollector/help/HelpQuickHelpTest.kt`: digitar em «Série», abrir ajuda de «Ano», conferir texto do manual, fechar e verificar valores + foco; FAQ abre o bloco de origem; histórico com dois tópicos na ordem; limpeza confirmada. **Aceite**: nenhuma perda de dados em nenhuma abertura/fechamento. **Teste**: `:app:connectedDebugAndroidTest --tests '*HelpQuickHelpTest*'`. **Janela**: C, M, F. **Evidência**: a registrar.

**Checkpoint**: US1–US4 independentes; SC-1009 e FR-1029–FR-1032 verificados.

---

## Phase 7: US5 (P4) — Ler bem em qualquer tela, tema e tamanho de fonte

**Goal**: a central e a ajuda rápida funcionam em compacta/média/expandida, retrato/paisagem, tema claro/escuro e fonte 200%, sem corte nem sobreposição.

**Independent Test**: abrir índice, capítulo, pesquisa e ajuda de campo em 360 dp, 700 dp e 900 dp, nos dois temas e com fonte 200%.

- [ ] T1041 [US5] Implementar a lista-detalhe em `HelpHubScreen.kt`/`HelpTopicScreen.kt` usando `WindowSizeClassLocal`: empilhada em C, duas colunas em M/E com largura de leitura ≤ 720 dp (`FormColumn`), e tabelas com mais de 3 colunas renderizadas como pares rótulo/valor em C. **Aceite**: nenhuma rolagem horizontal não intencional (VII.5); figuras na coluna de texto; ações sempre visíveis (VII.7). **Teste**: `:app/compileDebugKotlin`. **Janela**: C, M, E, F, P. **Evidência**: a registrar.

- [ ] T1042 [P] [US5] Escrever `app/src/androidTest/java/br/com/diecastcollector/help/HelpAdaptiveTest.kt` parametrizado por largura (360/700/900), paisagem e dobra, com tema claro/escuro e `fontScale` 1.0/2.0: sem corte, sem sobreposição, sem rolagem horizontal, tabelas legíveis. **Aceite**: cobre V.10 (compacta + uma maior) e SC-1010; falha se qualquer elemento obrigatório sair da área visível. **Teste**: `:app:connectedDebugAndroidTest --tests '*HelpAdaptiveTest*'`. **Janela**: C, M, E, F, P. **Evidência**: a registrar.

- [ ] T1043 [P] [US5] Verificar acessibilidade em `HelpAccessibilityTest.kt`: TalkBack anunciando títulos/parágrafos em ordem, figuras com descrição, alvos ≥ 48 dp, contagem de resultados anunciada, D-pad percorrendo índice e folha de campo. **Aceite**: nenhum `contentDescription` ausente; ordem de foco igual à visual (VII.10). **Teste**: `:app:connectedDebugAndroidTest --tests '*HelpAccessibilityTest*'`. **Janela**: C, M, F. **Evidência**: a registrar.

**Checkpoint**: SC-1010 completo; todas as histórias entregues.

---

## Phase 8: Polish e verificação transversal

**Purpose**: medir, provar ausência de regressão e fechar a documentação — nada de funcionalidade nova.

- [ ] T1044 Medir e registrar: abertura da central, abertura de capítulo, pesquisa e ajuda rápida (meta ≤ 300/300/200/200 ms), ∆ de tamanho do APK entre `assembleRelease` com e sem o pacote (meta ≤ 12 MB), **fluidez** da rolagem do capítulo com mais figuras (`Macrobenchmark` `FrameTimingMetric`: p50/p90/p95 de `frameOverrunMs`, contagem de frames perdidos) e **rede** (modo avião + Network Inspector durante abertura, rolagem, busca, figura e ajuda rápida). **Aceite**: números reais com comando, aparelho/emulador e data em `plan.md` §Verificação; se o APK passar de 12 MB, a spec é revista antes de concluir (SC-1013, NFR-1002); «sem jank» e «0 requisições de rede» só podem ser escritos com o número medido ao lado — sem medição, valem como não verificados (achado A2, V.8, V.9); qualquer requisição de rede registrada reprova a tarefa. **Teste**: macrobenchmark existente + `stat -c%s` do APK + captura do Network Inspector. **Janela**: build + emulador. **Evidência**: a registrar.

- [ ] T1045 Rodar a regressão completa: `:app:testDebugUnitTest`, `:app:connectedDebugAndroidTest`, `:core:domain:test`, `:core:data:testDebugUnitTest` e `:app:lintDebug`, comparando contagens com T1001. **Aceite**: nenhum teste removido, ignorado ou afrouxado (V.4, FR-1039); falhas pré-existentes reconhecidas só se idênticas ao baseline. **Teste**: os comandos acima, saídas em `build-logs/t1045-regressao.log`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1046 Conferir o `git diff` de garantia: nenhuma alteração em esquema Room, migração, `AndroidManifest.xml`, permissões, `applicationId`, `versionName`/`versionCode`, `bottomTabs` nem rota existente. **Aceite**: `git diff --stat` limitado a `docs/manual`, `specs/012-*`, `tools/manualgen`, `app/src/main/java/.../feature/help`, `ui/components/Help*`, `navigation/AppNavHost.kt`, `di/`, `feature/settings/SettingsScreen.kt`, `res/values/strings.xml`, `app/build.gradle.kts`, `settings.gradle.kts` (SC-1011). **Teste**: `git diff --stat` e `git status --short`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1047 [P] Atualizar a documentação de apoio: carimbo único em `docs/manual/INDICE_FUNCIONALIDADES.md` e `docs/manual/MATRIZ_COBERTURA.md` com o capítulo 36 e as rotas reais, e registrar em `docs/validacao.md` a execução do `quickstart.md`. **Aceite**: nenhuma divergência de carimbo entre os três arquivos (DG-04); roteiro do quickstart executado com resultados reais. **Teste**: `grep -n` dos carimbos; seção nova em `docs/validacao.md`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1048 [P] Revisar `:app:lintDebug` depois de tudo: sem `HardcodedText`, sem `UnusedResources` das chaves de ajuda, sem advertência nova em relação ao baseline. **Aceite**: mesmas categorias do baseline ou menos; nenhum `suppress`/`@Suppress` novo para calar aviso. **Teste**: `:app:lintDebug` e inspeção de `app/build/reports/lint-results-debug.txt`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1050 Verificar NFR-1003 (memória de figuras proporcional ao visível): abrir um capítulo com várias figuras, rolar até o fim e medir a memória de bitmap antes/depois, registrando a evidência (Android Studio Profiler ou `dumpsys meminfo`) e conferindo que as figuras fora da tela não permanecem carregadas além do cache do Coil. **Aceite**: número medido e registrado, não estimado (V.8); se a memória crescer de forma proporcional ao total de figuras do capítulo, a tarefa falha e o carregamento é ajustado (achado G2 da análise). **Teste**: medição registrada em `plan.md` §Verificação. **Janela**: C, F. **Evidência**: a registrar.

- [ ] T1051 Registrar a estratégia de manutenção de FR-1020: acrescentar a regra «toda alteração de funcionalidade que mude o que o usuário vê ou faz atualiza o manual na mesma entrega e regenera o pacote» ao documento de processo do projeto (ex.: `docs/validacao.md`, junto das demais obrigações de entrega) e à Definition of Done de `plan.md`. **Aceite**: a regra existe em texto versionado, citando FR-1020 e G6, e a regeneração já é garantida pelo build (T1004); nenhuma alteração de código. **Teste**: inspeção do texto; `./gradlew :app:generateManualHelp` continua reproduzível. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T1052 Auditar FR-1018 capítulo a capítulo e registrar a prova: para cada um dos 34 capítulos não históricos, extrair de `docs/manual/MANUAL_USUARIO_COMPLETO.md` as afirmações de interface (linhas de «Como acessar», «Onde fica» e «Elementos da tela»), conferir cada tela, rota e botão citado contra `AppNavHost.kt` (`Destination` + `composable`) e a tela correspondente em `feature/**`, e gravar a tabela `capítulo → afirmação → arquivo/rota conferida → divergência` em `build-logs/t1052-fr1018.md`. **Aceite**: 34/34 capítulos com tabela preenchida (nenhum «conferido» sem arquivo citado); rota citada que não exista em `Destination` falha nomeando capítulo e linha; nenhuma afirmação fica sem verificação registrada — FR-1018 deixa de depender de leitura não registrada (achado U2). **Teste**: tabela em `build-logs/t1052-fr1018.md` + `grep` das rotas citadas contra `navigation/AppNavHost.kt`. **Janela**: não se aplica. **Evidência**: a registrar.


---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (1)**: sem dependência; pode começar imediatamente.
- **Foundational (2)**: depende de T1002 e T1004 (módulo e ligação de assets); **bloqueia** US1–US5. T1005–T1008 são conteúdo e podem andar em paralelo com T1009–T1013 (código do gerador), convergindo em T1014, que também liga `mergeDebugAssets`/`mergeReleaseAssets`/`check` à geração e à verificação.
- **US1 (3)**: depende de T1014–T1020. Sem dependência das demais histórias.
- **US2 (4)**: depende de US1 (a busca vive na central) — única integração entre histórias.
- **US3 (5)**: depende de T1019 (rotas + `LocalHelpContext`) e T1022 (tela de tópico); o teste das 30 telas (T1049) fecha com `ManualCoverageTest` de T1016.
- **US4 (6)**: depende de T1022 e T1020; `ElementIdsContractTest` depende de T1008.
- **US5 (7)**: depende de T1021, T1022 e T1036.
- **Polish (8)**: depende de todas as histórias desejadas. T1050 (memória de figuras) depende de T1022; T1051 (estratégia de manutenção) não depende de código e pode rodar em qualquer momento após T1004; T1052 (auditoria de FR-1018) depende de T1005 e T1006 (fonte corrigida) e das telas existentes, sem depender de código novo.

### User Story Dependencies

- **US1 (P1)**: fundação → MVP.
- **US2 (P2)**: precisa de US1 para a superfície de busca.
- **US3 (P2)**: independente de US1/US2 no resolver, mas usa a tela de tópico de US1.
- **US4 (P3)**: independente de US2; usa tópico e histórico.
- **US5 (P4)**: transversal — valida o que as anteriores entregaram.

### Parallel Opportunities

- T1002, T1003 e T1004 (arquivos diferentes).
- T1009, T1010, T1011, T1012, T1013 (arquivos diferentes no gerador) depois de T1002.
- T1026, T1030, T1035, T1036 (testes/componentes em arquivos distintos).
- T1025, T1029, T1034, T1040, T1042, T1043 (testes instrumentados distintos) e T1049 (teste JVM parametrizado, arquivo próprio).

---

## Parallel Example: Fundamentos

```bash
Task: "T1009 MarkdownParser + InlineMarkdown + SourceReader em tools/manualgen/src/main/kotlin"
Task: "T1010 HelpMetadata + Validator em tools/manualgen/src/main/kotlin"
Task: "T1011 ElementExtractor + FaqExtractor em tools/manualgen/src/main/kotlin"
Task: "T1012 SearchIndexer em tools/manualgen/src/main/kotlin"
Task: "T1013 HelpPackageWriter em tools/manualgen/src/main/kotlin"
```

## Implementation Strategy

### MVP First (US1)

1. Setup (T1001–T1004).
2. Foundational (T1005–T1020) — nada pode começar antes.
3. US1 (T1021–T1025).
4. **PARAR e validar**: modo avião, índice, capítulo, figuras, leitura sequencial, rodapé de versões.
5. Só então seguir para pesquisa, ajuda contextual, ajuda rápida/FAQ/histórico e adaptação.

### Incremental Delivery

Cada história fecha com seu teste e é verificável sozinha; nenhuma altera esquema, navegação principal ou texto do manual fora dos arquivos declarados. US2 e US3 são as duas de mesma prioridade — US2 primeiro por ser o caminho mais usado, US3 depois.

## Notes

- [P] exige arquivo diferente e nenhuma dependência pendente.
- Toda tarefa de interface verifica **C + uma classe maior** (V.10) e não altera rótulos existentes (VII.9).
- Nenhuma evidência pode ser escrita antes da execução real do comando correspondente.
- Evidência em branco é ausência de prova, não aprovação: a fase só fecha com o comando executado e sua saída registrada.
