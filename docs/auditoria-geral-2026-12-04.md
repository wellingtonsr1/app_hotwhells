# Auditoria Técnica — Diecast Collector

**Data:** 04/12/2026
**Escopo:** repositório inteiro (app Android nativo, 4 módulos + `:benchmark` + `:tools:manualgen`)
**Modo:** análise estática, **nenhuma alteração de código, configuração, banco ou migração foi aplicada**
**Base normativa:** Constituição v1.3.0 ([`.specify/memory/constitution.md`](../.specify/memory/constitution.md)) e as 13 specs em [`specs/`](../specs)

> Este documento é o resultado de uma auditoria em modo somente leitura. Qualquer implementação depende de spec própria e aprovação posterior.

> **Estado atual (2026-12-10, spec 020):** o texto das seções 1 a 17 descreve o repositório de
> 04/12/2026 e fica como registro histórico. O fechamento dos sete achados do resumo executivo,
> com a spec e a evidência de cada um, está na [§0](#0-fechamento-dos-achados--2026-12-10).
> Esta é a decisão aprovada em 2026-12-10: texto original preservado, fechamento datado
> ([spec 020 §Proposta de mudança de decisão](../specs/020-sincronizar-documentacao/spec.md#proposta-de-mudança-de-decisão--2026-12-10-fr-021)).

---

## 0. Fechamento dos achados — 2026-12-10

Cada linha do resumo executivo, com a spec que a tratou e a evidência que existe hoje.

| # | Achado de 04/12 | Situação | Spec | Evidência |
|---|---|---|---|---|
| 1 | Nenhum diagnóstico em produção | fechado | 015 | log estruturado, handler global e exportação; 68/68 tarefas; `docs/validacao.md` §16–§19 |
| 2 | Importação XLSX insegura (AF-01) | fechado | 014 | XXE desabilitado, limite de ZIP, unescape único; 39/39 tarefas; `XlsxReaderTest` |
| 3 | OCR de embalagem sem fluxo de UI (AF-03) | fechado por decisão | 019 | decisão de escopo registrada na spec 019 (sem fluxo de UI, código morto removido) |
| 4 | Backup automático sem as fotos (AF-04) | fechado | 017 | 21/21 tarefas; `BackupIntegrityTest`, `RestorationIntegrityTest`, `BackupPromiseTextTest` |
| 5 | «Nada sai do aparelho» × `allowBackup` (AF-05) | fechado | 017 | texto do Ajustes alinhado ao comportamento, coberto por `BackupPromiseTextTest` |
| 6 | Busca não acha `F-150`/`GT-R` (AF-06) | fechado | 019 | tokenização tolerante; `SearchText`, `CatalogSearchFlowTest` |
| 7 | Evidências NFR e documentação desatualizada (AF-15) | parcial | 020 | documentação sincronizada nesta auditoria; **SC-011** (usuários) e **T138** continuam abertas |

O sétimo item não fecha por completo: SC-011 exige uso real de usuários e a T138 exige os 14
cenários manuais. Os dois continuam registrados como pendência.

### 0.1 Remedição de 10/12/2026

| Verificação | Resultado |
|---|---|
| Suíte JVM | 699 testes, 6 falhas de ambiente de teste (Robolectric/SQLite no Windows); detalhe em `docs/validacao.md` §0.2 |
| `:app:lintDebug` | 0 erros, 30 avisos |
| `:app:assembleDebug` / `:app:assembleRelease` | 53.302.927 B / 21.080.851 B |
| SC-012, fonte 200% | **reprova**: 9 falhas instrumentadas e 4 cortes visuais (`docs/validacao.md` §0.4) |

O achado AF-07 (`fontScale` preso em 1×) está corrigido: com `font_scale 2.0` os rótulos da
barra inferior e das abas crescem, como mostra a captura de tela do Catálogo em
`build/responsive/fonte200/device-catalogo.png`. Os itens AF-08 e AF-10 a AF-17 não foram
reauditados nesta rodada.

---

## 1. Resumo executivo

O Diecast Collector está em um patamar muito acima da média para um app offline-first: modelagem modelo→variante→exemplar correta e imposta pelo banco, FKs `RESTRICT`, soft delete, migrações versionadas e testadas, busca FTS4 com tokenizer `unicode61 remove_diacritics=1`, backup com manifesto + SHA-256 + `integrity_check` + `foreign_key_check`, escrita atômica de fotos com remoção de EXIF, concorrência otimista e **zero erros de lint**. Nenhum segredo de assinatura está versionado (verificado: `keystore.properties`, `*.jks` e `local.properties` estão no `.gitignore` e fora do índice do Git).

Os problemas encontrados **não são de funcionamento básico**, e sim de **confiabilidade operacional e endurecimento**:

1. **Não existe diagnóstico algum em produção** — o logger é código morto e o SLF4J não tem binding (Art. V.7 não atendido).
2. **Importação XLSX com configuração insegura** — XXE não desabilitado e ZIP sem limite (risco de segurança/DoS).
3. **OCR de embalagem implementado, mas inacessível pela interface** — funcionalidade paga em tamanho de APK e não entregue.
4. **Backup automático do Android copia o banco e as preferências, mas não as fotos** — restauração parcial.
5. **A tela Ajustes afirma que "nada do acervo sai do aparelho", enquanto `allowBackup="true"` permite que o banco vá para o Google Drive.**
6. **Busca não encontra termos com hífen/dois-pontos** (`F-150`, `GT-R`, `1:64`) por divergência entre a tokenização do índice e a da consulta.
7. **Evidências de metas não funcionais pendentes** (SC-003/SC-011, NFR-1003) e **documentação desatualizada** (README e avaliação anterior).

Veredito: **produto sólido, porém ainda não "profissionalmente operável"** — faltam diagnóstico, endurecimento de entrada e fechamento de evidências. Nenhuma reescrita é necessária; todas as correções propostas são cirúrgicas.

---

## 2. Diagnóstico geral

| Dimensão | Situação | Evidência |
|---|---|---|
| Modelagem de domínio | **Forte** | [`CatalogModels.kt`](../core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/CatalogModels.kt), FKs `RESTRICT`, índice único parcial de `fingerprint` |
| Persistência | **Forte** | Room v4, 3 migrações, JSONs 1–4, [`MigrationTest`](../core/data/src/test/kotlin/br/com/diecastcollector/data/db/MigrationTest.kt) |
| Busca | **Boa, com 1 falha** | FTS4 + gatilhos auto-mantidos; `toFtsMatch()` quebra termos compostos |
| Backup/restauração | **Forte no pacote manual; parcial no automático** | [`FileBackupService`](../core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt), [`data_extraction_rules.xml`](../app/src/main/res/xml/data_extraction_rules.xml) |
| Segurança de arquivos | **Boa** | `FileImageStore` (JPEG sem EXIF, `.tmp`+rename, SHA-256) |
| Segurança de entrada | **Falha** | [`XlsxReader`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt) (XXE/zip bomb) |
| Privacidade | **Boa em intenção; comunicação contraditória** | sem INTERNET; `allowBackup=true` |
| UI/UX | **Consistente; 3 atritos** | boas-vindas, busca inline, rótulos de aba |
| Responsividade | **Forte** | [`WindowSizeClassLocal.kt`](../app/src/main/java/br/com/diecastcollector/ui/components/WindowSizeClassLocal.kt); rail ≥600 dp; testes instrumentados |
| Acessibilidade | **Boa, com 1 regressão** | 48 dp, semântica; `TabLabel` trava `fontScale` em 1× |
| Desempenho | **Sem medição; 3 riscos** | sem Paging, `collectAsState` 41×, reindex na abertura |
| Testes | **Amplos, com lacunas e status divergente** | 529 métodos unitários, 360 instrumentados |
| Documentação | **Desatualizada** | README 118/32 testes e 6 avisos; real: 529/360 e 27 avisos |

**Números verificados nesta auditoria:** 124 arquivos Kotlin em `app/src/main`, 86 arquivos de teste unitário, 98 classes instrumentadas, 28 `@Dao`, 24 tabelas no `@Database`, 781 strings, 854 usos de `stringResource`, 0 erros de lint e 27 avisos ([`lint-results-debug.txt`](../app/build/reports/lint-results-debug.txt), 03/12), 15.773 linhas de baseline profile. Nenhuma permissão `INTERNET`.

---

## 3. Inventário de telas e módulos

### 3.1 Módulos

| Módulo | Papel | Observação |
|---|---|---|
| `:app` | UI, navegação, features, DI | 36 `hiltViewModel()` |
| `:core:domain` | Kotlin puro | modelos, casos de uso, erros tipados |
| `:core:data` | Room, arquivos, import/export, ML Kit | 24 entidades, 28 DAOs |
| `:core:ui` | design system | tema, métricas, seleção, formatação |
| `:benchmark` | macrobenchmark | abertura, catálogo, ajuda |
| `:tools:manualgen` | gerador do manual | tarefa de build, fora do runtime |

### 3.2 Telas (32 destinos + 4 superfícies)

**Abas de primeiro nível (5):** Painel, Catálogo, Desejos, Financeiro, Ajustes.

**Catálogo:** lista, busca inline, cadastro em 2 passos (`catalog/create` → `catalog/variant/{modelId}`), incompletos, detalhe do modelo (`.../detail?variantId=`), formulário de modelo, edição de variante, exemplares da variante, detalhe do exemplar, cadastro rápido de exemplar.

**Organização:** coleções, detalhe, formulário, séries.

**Duplicados/negociação:** lista, negociação por exemplar.

**Desejos:** lista e formulário.

**Localizações:** árvore e conteúdo.

**Ajustes:** aparência, ajuda, backup, relatórios, importação, controle de dados, sobre, privacidade.

**Ajuda:** central e capítulo (com índice lateral em duas colunas).

**Fora do NavHost:** boas-vindas, editor de fotografia, folha de revisão de reconhecimento, diálogo de foto.

### 3.3 Navegação e integração

- Rotas centralizadas em `Destination`/`RouteArgs` ([`AppNavHost.kt`](../app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt)) — ponto único de verdade; nenhuma tela monta rota por string solta.
- Resultado de edição trafega por `SavedStateHandle` da entrada anterior, documentado em D-08/D-09; não há estado global improvisado.
- Ajuda contextual por `CompositionLocal` (`LocalHelpTarget`, `LocalHelpNavigation`), sem Hilt dentro das telas.

---

## 4. Navegabilidade

**Pontos fortes**

- Cinco abas cobrem o modelo mental do colecionador; troca de aba usa `popUpTo(start) + saveState/restoreState`, sem empilhar.
- Botão Voltar do Android restaura o contexto anterior na maior parte dos fluxos; `previousBackStackEntry.savedStateHandle` devolve confirmação de edição.
- Ajuda contextual não empilha (`launchSingleTop`) e o índice desaparece em telas profundas.
- Nenhum fluxo circular identificado; nenhuma tela inacessível.

**Problemas e riscos**

- **AF-09 (MÉDIA):** a busca inline do Catálogo não tem `BackHandler`; `BackHandler` só existe em [`HelpTopicScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt#L154). Com o campo aberto, o Voltar do sistema sai da aba em vez de fechar a busca e restaurar a lista — perda de contexto (D-06).
- **Ações críticas enterradas:** backup, relatórios, importação, localizações e exclusão total estão a **2 toques** dentro de Ajustes; o Painel não tem atalho para backup. Para um app cuja promessa é não perder a coleção, isso é uma oportunidade de arquitetura de informação (não violação — spec 012 D-01 decidiu não criar sexta aba).
- **Consistência de "Financeiro" vs "Relatórios":** Finanças é aba de primeiro nível, mas Relatórios (que também é análise financeira) fica em Ajustes. Decisão defensável, porém assimétrica.
- Sem `NavigationSuiteScaffold` — a implementação custom (barra/trilho) é testada (`AppShellResponsiveTest`, `NavigationBarTest`) e cumpre o comportamento; é oportunidade de padronização (Art. VII.6/R.17), não defeito.

---

## 5. UX e UI

**Pontos fortes**

- Vocabulário correto em pt-BR (exemplar, variante, série, lacrado/solto), como exige IV.1/IV.3.
- Feedback de erro tipado (`DomainError` → [`ErrorMessages.kt`](../app/src/main/java/br/com/diecastcollector/ui/ErrorMessages.kt)), com mensagens acionáveis; 854 usos de `stringResource` e **nenhum `Text("…")` literal** nas telas.
- Estados de vazio, carregando, erro e ausência de foto tratados (`Dashboard`, `ItemThumbnail`, `EmptyBody`).
- Prevenção de erro: confirmação antes de excluir; `DeleteOrArchiveSheet` bloqueia exclusão com vínculos e oferece arquivamento (FR-028/FR-091).

**Problemas confirmados**

- **AF-08 (MÉDIA):** [`MainActivity`](../app/src/main/java/br/com/diecastcollector/MainActivity.kt) usa `rememberSaveable` para a boas-vindas; isso sobrevive a ir para segundo plano, **mas não a morte do processo**. Todo cold start exige um toque em "Começar" antes do Painel. Para consultas rápidas em feira/loja, é atrito. Não há "não mostrar novamente" persistido.
- **AF-14 (BAIXA):** a exclusão total apaga o banco (`clearAllTables`) e depois as fotos; se a remoção das fotos falhar, o usuário recebe mensagem de erro **depois** de o acervo já ter sido apagado. O comentário no código reconhece o trade-off, mas falta distinguir "dados apagados, fotos pendentes" de "falha total".
- **AF-05 (MÉDIA):** o texto `settings_offline_note` ("Nada do acervo sai do aparelho") é absoluto e conflita com o backup automático do Android (ver §7).
- Exceções genéricas em [`PhotoCapture.kt`](../app/src/main/java/br/com/diecastcollector/feature/catalog/PhotoCapture.kt#L145) e [`BarcodeScanScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/recognition/BarcodeScanScreen.kt#L112) **não são silenciosas** (marcam `readFailed`), mas descartam a causa — sem log (AF-02), não há como diagnosticar o motivo real (V.6/V.7).

**UI**

- Hierarquia tipográfica coerente (`headlineSmall` de tela, `titleMedium` de cartão, `bodySmall` de apoio), recuos 16/12 dp padronizados.
- Componentes reutilizados (`FormColumn`, `AdaptiveGrid`, `FlowChipGroup`, `DialogList`, `MetricCard`, `HelpTopBarAction`).
- Tema claro/escuro com fundo de janela por `values`/`values-night`, splash sem atraso artificial e ícone de splash intencionalmente vazio para não duplicar a marca.
- `DiecastTheme` cobre Compose; `ApplicationNightMode` espelha a escolha antes da criação do processo (FR-410).

---

## 6. Responsividade

**Pontos fortes**

- `LocalWindowSizeClass` é derivado de `BoxWithConstraints` do contêiner, não de `DisplayMetrics`/`LocalConfiguration` global — cumpre VII.3 e funciona em split-screen/freeform.
- Barra inferior na classe compacta e trilho a partir de 600 dp; telas de detalhe sem navegação principal.
- Grades adaptativas com piso de 168 dp; formulários limitados a 720 dp (`FormColumn`); `FlowRow`/chips com rolagem semântica.
- `DialogInsets` lê insets da **própria janela do diálogo** por três fontes independentes (safeDrawing, `getRootWindowInsets`, `currentWindowMetrics`) — não instala listener na Activity, não usa `getIdentifier` (correção da auditoria anterior).
- `FormColumn` aplica `WindowInsets.ime`, então o teclado não cobre campos.
- Testes instrumentados por classe de janela existem para Painel, Catálogo, Modelo, Duplicados, Coleções, Finanças, Localizações, Ajustes, Ajuda, diálogos e componentes.

**Limitações**

- Não há verificação de **dobrável em modo tenda** nem de **duas janelas simultâneas** no mesmo aparelho; há `MultiWindowTest`, mas a dobra real não foi exercitada neste ambiente.
- `settings.gradle.kts` inclui `material3:window-size-class`; a API `material3.adaptive` (`ListDetailPaneScaffold`) não é usada — listas-detalhe são resolvidas por navegação, não por painel duplo, exceto Ajuda.
- Nenhuma evidência de layout quebrado foi encontrada estaticamente; **não houve inspeção visual** (ver §19).

---

## 7. Segurança e privacidade

### 7.1 Controles verificados (positivos)

- `android.permission.INTERNET` e `ACCESS_NETWORK_STATE` são **removidas explicitamente** com `tools:node="remove"` — o app é offline por construção (VI.10).
- Câmera declarada e solicitada **em contexto**; recusa tratada (`onPermissionDenied`, `cameraDenied`), com galeria/código digitado como caminho alternativo (R.9).
- Fotos em `filesDir/images` (privado), JPEG recomprimido (remove EXIF/GPS), escrita atômica `.tmp`+rename, checksum SHA-256 (R.2/R.3).
- `FileProvider` **não exportado**, com apenas `cache-path` para a câmera.
- Nenhum deep link, nenhum componente exportado além da `MainActivity` de launcher.
- SQL sempre parametrizado (`SimpleSQLiteQuery` com `?`, `appendIn`), inclusive na busca; nomes de tabela vêm de listas constantes — sem injeção.
- Trilha de auditoria append-only real (`AuditLogWriter`) usada em exemplar, foto, variante, localização, coleção, financeiro, duplicados e backup.
- `clearAllTables()` apaga tudo em uma transação, sem sobra de órfãos.
- Assinatura: chaves fora do versionamento (verificado no Git).
- `allowBackup`/`fullBackupContent`/`dataExtractionRules` declarados — não é omissão.

### 7.2 Problemas confirmados

- **AF-01 (ALTA · Segurança/Estabilidade) — `XlsxReader` sem endurecimento de XML e sem limite de ZIP.**
  Evidência: [`XlsxReader.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt#L44-L52) lê **cada entrada inteira** (`zip.readBytes()`) sem limite de tamanho nem de quantidade; `newDocument()` (linhas 126-129) instancia `DocumentBuilderFactory` apenas com `isNamespaceAware = false`, **sem** `disallow-doctype-decl`, `external-general-entities=false` e `setExpandEntityReferences(false)`; `unescapeXml()` (166-172) roda sobre `textContent` já decodificado (duplo unescape: `&amp;lt;` vira `<`). Impacto: arquivo XLSX crafted pode causar OOM/ANR (zip bomb) e, se o parser do aparelho resolver entidades externas, inserir conteúdo de arquivos locais nos campos importados. **A exploração de XXE depende do parser do Android e precisa de teste em aparelho real** — a configuração insegura é fato; a exploração é risco a validar.
  Recomendação: desabilitar DTD/entidades, limitar bytes descompactados totais e por entrada, rejeitar entradas acima do limite, remover `unescapeXml` e adicionar testes com XLSX malformado e com "bomba" pequena.
- **AF-05 (MÉDIA · Privacidade/Comunicação) — contradição entre a promessa e o backup do sistema.**
  Evidência: [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml) tem `android:allowBackup="true"`; [`data_extraction_rules.xml`](../app/src/main/res/xml/data_extraction_rules.xml) e [`backup_rules.xml`](../app/src/main/res/xml/backup_rules.xml) **incluem** `database`, `sharedpref` e `file` (excluindo só `images`); [`strings.xml`](../app/src/main/res/values/strings.xml) → `settings_offline_note`: "Nada do acervo sai do aparelho." O banco contém preços pagos, avaliações, localizações, observações e desejos. A política de privacidade é mais precisa ("a menos que o backup do sistema Android esteja ativo"), mas a tela Ajustes é absoluta. Impacto: expectativa incorreta de privacidade e risco de conformidade LGPD (transferência para o Google sem ação explícita no app).
  Recomendação: corrigir o texto para "o app não envia nada; o backup do sistema Android pode copiar o banco, nunca as fotos" e oferecer orientação/atalho para desativar o backup do sistema; avaliar `allowBackup=false` ou regra explícita de consentimento.
- **AF-04 (ALTA · Dados) — backup automático restaura banco sem fotos.**
  Evidência: mesmos XMLs; `backup_auto_note` reconhece: "O backup automático do Android copia o banco, mas não as fotos." O pacote manual preserva (`FileBackupService` lê `path` **e** `original_path` **e** `wishlist_item.photo_path`). Impacto: após troca/restauração do aparelho pelo Google, o acervo reaparece com marcadores "sem foto"; o usuário pode interpretar como perda. Não é corrupção (o app trata arquivo ausente), mas é **restauração incompleta** — R.6 exige restauração que preserve relacionamentos e integridade, e o caminho automático não foi testado para isso.
  Recomendação: declarar explicitamente no onboarding que o backup do sistema não é backup completo e exibir aviso persistente quando o último backup manual estiver vencido; criar checklist de restauração.

### 7.3 Itens que exigem teste em execução

- XXE/zip bomb (AF-01) em aparelho real e em API 26 e 36.
- Comportamento do backup/restauração do Google com fotos ausentes.
- `configChanges="uiMode"` em troca de tema com formulário preenchido (deve preservar por ViewModel; validar).
- Predictive back (targetSdk 36) e `windowSoftInputMode="adjustResize"` com edge-to-edge.

---

## 8. Desempenho

**Pontos fortes**

- Consultas agregadas no Painel (13) e no Financeiro (6) com índices; sem N+1 na importação (snapshots `allActive()`).
- Busca com debounce ([`CatalogViewModel.kt`](../app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogViewModel.kt#L82), `SEARCH_DEBOUNCE_MS`) e `flatMapLatest` cancelando consulta anterior.
- Fotos processadas em `Dispatchers.Default`, leitura de URI em `Dispatchers.IO`; preview e export usam o mesmo pipeline.
- Baseline profile de 15.773 linhas e módulo de macrobenchmark.

**Riscos confirmados**

- **AF-10 (MÉDIA) — ausência de paginação.** `VariantDao.observeSummaries`, `SearchDao.observeResults` e `ExemplarDao.observeOwned` carregam **todos** os registros em memória; `NegotiationViewModel` observa o catálogo inteiro de variantes para resolver o título de uma e todos os exemplares possuídos para o seletor de troca. Contra a meta R.7 (10.000 exemplares / 50.000 fotos), é o maior risco de memória e rolagem. O `LazyColumn`/`LazyVerticalGrid` reduz a composição, mas não o tamanho da lista em memória.
- **AF-11 (BAIXA) — `collectAsState()` em 41 pontos e `collectAsStateWithLifecycle` em 2.** Fluxos do Room continuam coletando com o app em segundo plano, reexecutando consultas e recomposições. Impacto limitado, mas mensurável no Painel (combina 13 consultas).
- **AF-12 (BAIXA) — `SearchIndexSync.install` na abertura do banco.** Executa 14 `CREATE TRIGGER IF NOT EXISTS` e 2 `COUNT(*)` em **toda** abertura; se as contagens divergirem, reconstrói o índice inteiro de forma síncrona no caminho de abertura. Em 10.000 variantes, pode adicionar latência de primeiro acesso; não medido.
- **AF-16 (BAIXA) — leitura integral da imagem sem limite.** [`ImageUriReader.kt`](../app/src/main/java/br/com/diecastcollector/feature/media/ImageUriReader.kt#L29-L34) lê o arquivo inteiro em memória (fora da main thread) antes do downsample no `PhotoProcessor`; imagem enorme (ou maliciosa) pode gerar pico de memória/OOM. Recomenda-se limitar bytes de leitura.
- **AF-01** também é desempenho: ZIP sem limite = OOM.

**Sem medição (V.8/V.9)**

- Metas provisórias de R.7 (abertura < 1 s, busca < 300 ms) não têm medição reproduzível registrada; `003 T029/T030` estão **bloqueadas** por hardware físico. `012 T1050` (memória de figuras) está **não medida**. `001 T138` (SC-011, SC-012) está **parcial**.

---

## 9. Estabilidade e confiabilidade

**Pontos fortes**

- Erros tipados (`DomainError`) e resultado (`DomainResult`) em toda a camada de dados; mensagens pt-BR.
- Importação CSV em transação única ([`CsvImportService.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/CsvImportService.kt#L80)), sem gravação parcial.
- Restauração `REPLACE` com validação integral antes de tocar nos dados, cópia do estado anterior e rollback em falha (`FileBackupService.replace`).
- `MERGE` agora roda **na conexão do Room** com `withTransaction`, mantendo o `InvalidationTracker` — correção da auditoria anterior (evidência no comentário de `FileBackupService.kt`).
- `TransferWorker` remove o arquivo temporário `backup-restore-*` ao concluir e ao cancelar ([`TransferWorker.kt`](../app/src/main/java/br/com/diecastcollector/feature/transfer/TransferWorker.kt#L91-L119)) — correção da auditoria anterior.
- `clearAllTables` transacional; FTS e índice parcial reinstalados na próxima abertura.

**Lacunas**

- **AF-02 (ALTA) — ausência de diagnóstico.** Nenhum log, nenhum handler global de exceção. Um crash ou ANR não deixa rastro; a recuperação depende do usuário relatar.
- **AF-14:** erro de exclusão total após dados já apagados.
- `AppLogger` declara "integrado ao handler global de erros" e "exportável no diagnóstico", mas **não existe handler** (`grep UncaughtExceptionHandler` = 0) e o logger não é chamado em lugar algum (`grep AppLogger` = apenas o próprio arquivo). O `slf4j-api` entra sem binding (sem `slf4j-android`, sem Logback), então mesmo se chamado cairia em NOP.
- `AppLogger.log` gera um `UUID` **por linha**, então "correlação" não correlaciona nada; `timestampUtc()` nunca é usado.
- Não há testes instrumentados de falha de energia durante backup/restauração; há testes de integridade (`BackupIntegrityTest`, `BackupServiceTest`) e de performance de restauração.

---

## 10. Integridade dos dados

**Pontos fortes**

- Modelo em três níveis com FKs `RESTRICT` em exemplar/variante e cascata apenas em `duplicate_offer` (disponibilidade, não histórico).
- `row_version` + `updateWithVersion`/`setVariant` com detecção de `StaleWrite` (I.12) para editar e separar variante.
- Soft delete (`archived_at`) em fabricante/marca/modelo/série/coleção/variante; exclusão física só sem vínculos.
- Índice único **parcial** `variant(fingerprint) WHERE archived_at IS NULL`, criado no callback; migrações removem/recriam o índice para a validação do Room não falhar.
- Migrações 1→2, 2→3, 3→4 não destrutivas, com JSON exportado por versão e teste de ida.
- Dinheiro em centavos (`Long`), não `Double`; auditoria append-only com valor anterior.
- Backup valida `PRAGMA integrity_check` **e** `foreign_key_check` antes de aplicar; exporta JSON/CSV legíveis independentes do app.

**Lacunas e riscos**

- **AF-13 (BAIXA) — concorrência incompleta.** `ItemDao` protege `updateWithVersion` e `setVariant` com `row_version`, mas `setLocation`, `setStatus` e as atualizações de `archive` **não** usam versão ([`ItemDao.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/ItemDao.kt#L241-L266)). Em uso single-user o risco é baixo; ainda assim, uma movimentação concorrente com edição pode sobrescrever silenciosamente um campo — inconsistente com I.12.
- **AF-04** (backup automático sem fotos) é a maior ameaça prática à integridade percebida.
- `RestoreMode.MERGE` mapeia chaves naturais e ignora exemplares com `codigo_interno` já existente, registrando em histórico — comportamento correto e conservador.
- `duplicate_offer` em cascata: aceitável (não é histórico), mas deve continuar documentado.
- Não há limite de tamanho de `notes`/textos; um CSV grande pode inflar o banco (sem medição).

---

## 11. Acessibilidade

**Pontos fortes**

- Alvos de toque ≥48 dp em cartões, opções e abas; `selectableGroup`/`Role.RadioButton` na aparência; `contentDescription` nos ícones principais; descrição própria para "sem foto".
- Contraste: paleta e testes `ContrastAssert`, `RenderedContrastTest`, `ResponsiveAccessibilityTest`, 14 testes de ajuda acessível.
- Fonte ampliada em formulários: `AdaptiveFieldPair`, `FlowChipGroup`, empilhamento de botões (`PhotoCapture`) e grade do Painel caindo para 2 colunas quando `fontScale ≥ 1.3`.
- Diálogos com insets; Ajuda com dois painéis e foco.

**Problemas confirmados**

- **AF-07 (MÉDIA) — rótulos das abas não escalam.** `AppNavHost.kt` (`TabLabel`) força `fontScale = 1f` (`coerceAtMost(1f)`), mantendo o texto no tamanho de desenho mesmo com fonte do sistema em 200%. O `contentDescription` preserva o nome completo, mas o **texto visível** falha WCAG 1.4.4 e IV.6/VII.10. O próprio comentário reconhece o trade-off (evitar "Paine/l"). Solução recomendada: encurtar rótulos, permitir duas linhas, ou usar modo ícone+somente com descrição quando a fonte passar de 150%.
- `TabLabel` também usa `softWrap = false` + `ellipsis`, o que **corta a palavra** se o espaço for menor — efeito colateral do clamp.
- **AF-07** afeta as cinco abas e o trilho; em tablet com fonte grande o trilho mostra rótulos igualmente fixos.

**A validar**

- TalkBack real (não executado), ordem de foco em formulários longos, anúncio de mudança de estado em importação/backup, contraste medido em tema escuro no aparelho.

---

## 12. Arquitetura e código

**Pontos fortes**

- Fronteiras corretas: domínio puro, dados isolado, UI sem Hilt, features por pacote; dependências unidirecionais (`:app` → `:core:*`, `:core:data` → `:core:domain`).
- Um único ponto de verdade para rotas (`Destination`/`RouteArgs`), strings (`strings.xml`), erros (`DomainError`), moeda (`Formatters`) e tema (`core/ui`).
- Código comentado no **porquê** (decisões e trade-offs), não no "o quê" — excelente manutenibilidade.
- `exportSchema = true`, `addMigrations` explícito, `addCallback` obrigatório; DI de `Clock` para testes determinísticos.
- Build com `minify`/`shrinkResources`, ABI filtrada só no release, baseline profile, `lint.abortOnError = true` e `warningsAsErrors = false`.
- Manual embarcado com verificação de SHA/commit no `check` (ADR-007) — governança de documentação acima da média.

**Problemas e oportunidades**

- **AF-02 (ALTA):** `AppLogger` + `org.slf4j:slf4j-api:2.0.7` são código morto; a dependência está **hardcoded** em [`core/data/build.gradle.kts`](../core/data/build.gradle.kts#L59) (fora do version catalog), contrariando R.5 (finalidade/licença/custo/plano de substituição registrados).
- **AF-03 (ALTA · Funcionalidade):** `MlKitTextProvider` e `PackagingTextParser` estão implementados e ligados no Hilt com `@TextRecognition` ([`DatabaseModule.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/di/DatabaseModule.kt#L254-L255)), mas **nenhum** consumidor os injeta; só `@BarcodeRecognition` é usado (`RecognitionViewModel.kt:35`). O app carrega a biblioteca de OCR sem oferecer o recurso — peso de APK e funcionalidade prometida em US11/FR-102 não entregue.
- **AF-16:** leitura integral de imagem.
- `proguard-rules.pro` tem `-dontwarn org.jetbrains.annotations.**` sem dependência correspondente (inofensivo).
- `BuildConfig.BUILD_TIME` gerado com `Instant.now()` no build — bom para "Sobre"; não invalida cache.
- Sem `values-en` (apenas `values/` em pt-BR): **não é problema**, é a decisão IV.1 de idioma único.

---

## 13. Testes e qualidade

**Situação atual**

- 86 arquivos de teste unitário em `app`/`core` (529 métodos `@Test`), 98 classes instrumentadas em `app/src/androidTest` (360 métodos) e 2 em `core/data/src/androidTest`.
- Domínio: modelo/variante/exemplar, duplicidade por variante, merge/split, validação, foto, financeiro.
- Dados: repositórios, migração (`MigrationTest` com ida), importação (contrato, bordas, persistência, escala), backup/restauração, busca/perf.
- UI: fluxos críticos, responsividade por classe de janela, acessibilidade, ajuda, aparência, reconhecimento.
- Lint: **0 erros, 27 avisos** (03/12).

**Lacunas**

- **AF-15 (MÉDIA · Governança):** metas não verificadas — `001 T138` (SC-011 sem medição; SC-012 corrigido em código), `003 T029/T030` (desempenho só em emulador/software GPU; aparelho físico pendente), `007 T501/T530` (massas A–D não conferidas; `am force-stop`, duas janelas/freeform, TalkBack e capturas não executados; baseline de 27/11 registrou **4 falhas pré-existentes** em `DataControlRepositoryTest` ×3 e `RestorePerformanceTest` ×1, não reexecutadas nesta auditoria), `012 T1050` (memória **não medida**). Isso conflita com V.8/V.9 ("metas provisórias, não garantias") e com a definição de concluído.
- **AF-01/AF-03** não têm testes de segurança/OCR de embalagem na UI.
- **AF-15:** README (18/11) afirma **118 testes unitários / 32 instrumentados / 6 avisos**, mas o repositório atual tem **529/360** e **27 avisos**; [`docs/avaliacao-app.md`](./avaliacao-app.md) (30/11) lista 12 achados, dos quais **vários já foram corrigidos** (importação completa, merge no Room, limpeza de cache, `bitmap.recycle`, `DialogInsets`), e ainda descreve `PhotoCapture` como leitura na main thread — hoje `readImageBytes` está em `Dispatchers.IO`. Documentação desatualizada prejudica onboarding e suporte.
- Não foram executados build/testes nesta auditoria (ver §19); portanto, "0 falhas hoje" **não é afirmado**.

---

## 14. Lista completa de problemas

| ID | Categoria | Criticidade | Local | Problema | Evidência | Impacto |
|---|---|---|---|---|---|---|
| AF-01 | Segurança/Estabilidade | **ALTA** | [`XlsxReader.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt#L44-L52) | XXE não desabilitado, ZIP sem limite, duplo unescape | `DocumentBuilderFactory` só com `isNamespaceAware=false`; `zip.readBytes()` | OOM/ANR; possível leitura de arquivo local para o import |
| AF-02 | Confiabilidade/Qualidade | **ALTA** | [`AppLogger.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/logging/AppLogger.kt), [`core/data/build.gradle.kts`](../core/data/build.gradle.kts#L59) | Logger morto, SLF4J sem binding, sem handler global | 0 usos; 0 `UncaughtExceptionHandler`; UUID por linha | Nenhum diagnóstico de crash/ANR/import |
| AF-03 | Funcionalidade | **ALTA** | [`MlKitTextProvider.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/MlKitTextProvider.kt), [`DatabaseModule.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/di/DatabaseModule.kt#L254-L255) | OCR de embalagem sem fluxo de UI | Só `@BarcodeRecognition` injetado | Recurso prometido (US11) não entregue; APK maior |
| AF-04 | Dados | **ALTA** | [`data_extraction_rules.xml`](../app/src/main/res/xml/data_extraction_rules.xml), [`backup_rules.xml`](../app/src/main/res/xml/backup_rules.xml) | Backup automático copia banco/preferências, não fotos | `exclude file path="images"`; `backup_auto_note` | Restauração parcial; fotos ausentes após trocar aparelho |
| AF-05 | Privacidade/Comunicação | **MÉDIA** | [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml), `strings.xml` (`settings_offline_note`) | "Nada sai do aparelho" × backup do Google com banco | `allowBackup=true` + include database | Expectativa incorreta; risco LGPD de transparência |
| AF-06 | Funcionalidade/Busca | **MÉDIA** | [`SearchRepositoryImpl.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/repository/SearchRepositoryImpl.kt#L204-L212) | `F-150` → `f150*`; índice tem `f`,`150` | `filter { isLetterOrDigit }` | Busca não encontra termos com hífen/dois-pontos |
| AF-07 | Acessibilidade | **MÉDIA** | [`AppNavHost.kt`](../app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt) (`TabLabel`) | `fontScale` preso em 1×; `softWrap=false` | `coerceAtMost(1f)` | Texto visível não escala (WCAG 1.4.4) |
| AF-08 | UX | **MÉDIA** | [`MainActivity.kt`](../app/src/main/java/br/com/diecastcollector/MainActivity.kt) | Boas-vindas em todo cold start | `rememberSaveable` | Um toque extra antes do Painel |
| AF-09 | Navegação | **MÉDIA** | [`CatalogScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt) / `AppNavHost.kt` | Voltar não fecha busca inline | `BackHandler` só em `HelpTopicScreen` | Perda do contexto de busca |
| AF-10 | Desempenho | **MÉDIA** | `VariantDao`, `SearchDao`, `ExemplarDao`, `NegotiationViewModel` | Listas sem paginação | Sem Paging 3; observa catálogo inteiro | Memória/rolagem em 10k itens |
| AF-11 | Desempenho | **BAIXA** | várias telas | `collectAsState()` 41× vs lifecycle 2× | contagem por grep | Coleta em segundo plano |
| AF-12 | Desempenho | **BAIXA** | `AppDatabase.CALLBACK` → `SearchIndexSync.install` | DDL + 2 contagens em toda abertura; rebuild potencial | 14 triggers + counts | Latência de primeira abertura |
| AF-13 | Dados/Concorrência | **BAIXA** | [`ItemDao.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/ItemDao.kt#L241-L266) | `setLocation`/`setStatus`/arquivar sem `row_version` | sem `expectedVersion` | Sobrescrita silenciosa em corrida |
| AF-14 | UX/Estabilidade | **BAIXA** | [`DataControlRepositoryImpl.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/repository/DataControlRepositoryImpl.kt) | Erro após dados já apagados | `clearAllTables` então `deleteAll` | Mensagem enganosa; retry |
| AF-15 | Governança/Documentação | **MÉDIA** | [`README.md`](../README.md#L110), [`docs/avaliacao-app.md`](./avaliacao-app.md), `specs/*/tasks.md` | Números e status desatualizados; metas sem evidência | 118/32/6 vs 529/360/27; T138/T029/T030/T501/T1050 | Confiança e rastreabilidade |
| AF-16 | Desempenho | **BAIXA** | [`ImageUriReader.kt`](../app/src/main/java/br/com/diecastcollector/feature/media/ImageUriReader.kt#L29-L34) | Leitura integral sem limite | `readBytes()` | Pico de memória/OOM |
| AF-17 | Arquitetura | **BAIXA** | [`AppNavHost.kt`](../app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt) | Barra/trilho custom em vez de `NavigationSuiteScaffold` | implementação própria | Oportunidade de padronização |

> **Limitações/oportunidades, não problemas:** `values-en` ausente (decisão de idioma único), ausência de `material3.adaptive` (listas-detalhe via navegação), `proguard` com `-dontwarn` inócuo.

---

## 15. Matriz de criticidade e prioridade

### 15.1 Correções críticas e urgentes

| Ordem | ID | Por quê agora | Esforço | Dependências |
|---|---|---|---|---|
| 1 | AF-01 | Segurança de entrada + DoS | **P** | Teste em API 26 e 36 |
| 2 | AF-02 | Sem diagnóstico, qualquer falha fica invisível | **P** | Nenhuma (remover/aproveitar) |
| 3 | AF-04/AF-05 | Dados e privacidade na restauração | **P/M** | Texto + XMLs + teste de restauração |

### 15.2 Segurança e confiabilidade

AF-02 (se não entrou acima), AF-14, AF-13.

### 15.3 Navegação e UX

AF-09, AF-08, atalho de backup no Painel (oportunidade).

### 15.4 Desempenho

AF-10, AF-11, AF-12, AF-16.

### 15.5 Responsividade e acessibilidade

AF-07.

### 15.6 Arquitetura

AF-03 (remoção ou entrega do OCR), AF-17.

### 15.7 Evoluções funcionais

Nenhuma nova funcionalidade é recomendada sem justificativa de valor; as oportunidades estão em §16.

### 15.8 Melhorias incrementais

AF-15 (documentação), `-dontwarn`.

**Independência:** AF-01, AF-02, AF-06, AF-07, AF-08, AF-09, AF-11, AF-16 e AF-15 podem ser feitos em paralelo (arquivos diferentes). AF-04/AF-05 dependem de decisão de produto sobre `allowBackup`. AF-10 depende de decisão de arquitetura (Paging). AF-13 é independente.

---

## 16. Recomendações de melhoria

### 16.1 Cirúrgicas (baixo risco)

1. **AF-01:** endurecer `newDocument` (DTD proibido, entidades externas desabilitadas, `setExpandEntityReferences(false)`), limitar ZIP (total e por entrada), remover `unescapeXml`. Testes: XLSX com DTD, com entidade, com entrada gigante, com `&amp;lt;`.
2. **AF-02:** decidir entre **remover** (`AppLogger` + `slf4j-api`) ou **ativar**: usar `android.util.Log` com tag/nível, correlação por operação (um id por fluxo, não por linha), instalar `Thread.setDefaultUncaughtExceptionHandler` em `DiecastApp` gravando em `filesDir/diagnostics`, e expor "exportar diagnóstico" em Ajustes (sem dados sensíveis). Remover a dependência hardcoded; se mantiver, mover para o catálogo e registrar em `docs/dependencias.md` (R.5).
3. **AF-06:** tokenizar a consulta pelos mesmos separadores do `unicode61` (quebrar em não alfanuméricos) e emitir `token*` para cada; testes com `F-150`, `GT-R`, `1:64`, `R34`, `Skyline`.
4. **AF-07:** substituir o clamp por rótulos mais curtos ou duas linhas; manter `contentDescription`; teste com `fontScale=2.0` em 360 dp e no trilho.
5. **AF-09:** `BackHandler(enabled = searchOpen) { closeSearch() }` no Catálogo; teste instrumentado de Voltar com busca aberta.
6. **AF-14:** separar os dois resultados (banco apagado/fotos pendentes) e oferecer "tentar novamente as fotos"; não apresentar falha total.
7. **AF-13:** adicionar `expectedVersion` a `setLocation`/`setStatus`/`archive` ou documentar por que não se aplicam.
8. **AF-16:** limitar bytes de leitura de imagem antes de decodificar.

### 16.2 Estruturais

- **AF-03:** decidir entre (a) integrar OCR de embalagem a um fluxo real (sugestão → revisão → aceite) ou (b) remover `MlKitTextProvider`/`PackagingTextParser` e a dependência `mlkit-text`, reduzindo APK. Não manter código pago e inalcançável.
- **AF-04/AF-05:** política explícita de backup: texto preciso, aviso de backup vencido no Painel, checklist de restauração e, se necessário, `allowBackup=false` com backup manual como único caminho (decisão de produto + emenda se mudar princípio).
- **AF-10:** Paging 3 ou carregamento incremental nas três listas; consulta dedicada por `variantId` no `NegotiationViewModel`.
- **AF-08:** persistir "já viu a apresentação" em DataStore; mostrar apenas na primeira abertura ou quando o usuário pedir.

### 16.3 Acessibilidade e qualidade

- AF-07 e auditoria TalkBack em aparelho.
- AF-12: marcador de versão do índice (`PRAGMA user_version` ou `app_setting`) para evitar DDL/contagens em toda abertura.
- AF-15: regenerar README e `docs/avaliacao-app.md` a partir de medições reais; registrar data/comando.

### 16.4 Itens que **não** devem ser feitos

- Não reescrever a arquitetura em módulos; as fronteiras atuais são saudáveis.
- Não trocar Room/FTS/Compose/ML Kit sem ADR e emenda (R.14/R.16).
- Não "consertar" o clamp das abas removendo o `contentDescription` (pioraria a acessibilidade).
- Não desabilitar lint/testes para "destravar" o build (III.11).

---

## 17. Plano de evolução por etapas

### Etapa 0 — Baseline verificável (bloqueante para as demais) ---> OK

- **Objetivo:** registrar build/lint/testes atuais. **Problemas:** AF-15 (status divergente). **Módulos:** todos. **Benefícios:** toda correção passa a ter "antes/depois". **Dependências:** JDK 17 + SDK 36. **Riscos:** falhas pré-existentes (T501). **Esforço:** P. **Testes:** `assembleDebug`, `lint`, `:core:*:test`, `:app:testDebugUnitTest`; guardar log. **Conclusão:** relatório com hashes, data, contagens e falhas nomeadas.

### Etapa 1 — Endurecer importação (AF-01) ---> OK

- **Objetivo:** fechar XXE/zip bomb/unescape. **Problemas:** AF-01. **Módulos:** `:core:data`. **Benefícios:** importação segura e previsível. **Dependências:** Etapa 0. **Riscos:** rejeitar XLSX legítimo (ajustar limites com teste). **Esforço:** P. **Testes:** unidade com DTD/entidade/bomba/`&amp;lt;` + instrumentado de importação real. **Conclusão:** todos os testes verdes; nenhum recurso válido rejeitado.

### Etapa 2 — Diagnóstico local (AF-02) ---> OK

- **Objetivo:** log estruturado + handler global + exportação. **Problemas:** AF-02, AF-14 (correlação). **Módulos:** `:core:data`, `:app`. **Benefícios:** suporte e causa-raiz. **Dependências:** Etapa 0. **Riscos:** vazar dado sensível (V.7) — auditar campos. **Esforço:** P/M. **Testes:** unidade do logger, teste de crash simulado em instrumentado, verificação de que preço/nota não entram no log. **Conclusão:** crash gera entrada com nível/timestamp/correlação e exportação funciona.

### Etapa 3 — Integridade da restauração (AF-04/AF-05/AF-13) ---> OK (spec 017)

- **Objetivo:** alinhar promessa, backup automático e concorrência. **Problemas:** AF-04, AF-05, AF-13, AF-14. **Módulos:** `:app`, `:core:data`. **Benefícios:** confiança do colecionador. **Dependências:** decisão de produto (G2/G5). **Riscos:** mudar `allowBackup` afeta atualização; exigir emenda. **Esforço:** M. **Testes:** restauração com fotos ausentes/presentes; teste de corrida com `row_version`. **Conclusão:** texto e comportamento consistentes; restauração testada.

### Etapa 4 — Busca e OCR (AF-06/AF-03) ---> OK (spec 019)

- **Objetivo:** busca tolerante e fim do código morto. **Problemas:** AF-06, AF-03. **Módulos:** `:core:data`, `:app`. **Benefícios:** encontrar `F-150`/`GT-R`; APK menor ou recurso entregue. **Dependências:** decisão sobre OCR. **Riscos:** regressão na busca (testar acentos e prefixos). **Esforço:** P (busca) / M (OCR). **Testes:** unidade da tokenização; instrumentado de busca e de revisão. **Conclusão:** casos de teste verdes; nenhum código morto.

### Etapa 5 — Atritos de UX (AF-08/AF-09)

- **Objetivo:** abrir direto no Painel após o primeiro uso; Voltar fecha a busca. **Problemas:** AF-08, AF-09. **Módulos:** `:app`. **Benefícios:** velocidade em campo. **Dependências:** Etapa 0. **Riscos:** remover a apresentação sem opção de rever (adicionar em Ajustes). **Esforço:** P. **Testes:** instrumentado de cold start e de Voltar. **Conclusão:** segundo cold start vai ao Painel; busca fecha sem sair.

### Etapa 6 — Desempenho (AF-10/AF-11/AF-12/AF-16)

- **Objetivo:** provar as metas de R.7. **Problemas:** AF-10–AF-12, AF-16. **Módulos:** `:core:data`, `:app`, `:benchmark`. **Benefícios:** escala para 10k/50k. **Dependências:** Etapa 0; aparelho físico para SC-003. **Riscos:** Paging muda contratos de lista (testar navegação). **Esforço:** G. **Testes:** macrobenchmark antes/depois; `collectAsStateWithLifecycle`; medição de abertura e busca. **Conclusão:** números medidos e registrados (V.8), sem regressão de comportamento.

### Etapa 7 — Acessibilidade (AF-07)

- **Objetivo:** texto escalável em 100–200%. **Problemas:** AF-07. **Módulos:** `:app`, `:core:ui`. **Benefícios:** conformidade IV.6/VII.10. **Dependências:** nenhuma. **Riscos:** rótulos mais longos quebrarem a barra. **Esforço:** P. **Testes:** instrumentado 360 dp e trilho com `fontScale=2`; TalkBack manual. **Conclusão:** rótulo legível e alvo ≥48 dp em todos os tamanhos.

### Etapa 8 — Governança e documentação (AF-15)

- **Objetivo:** README/avaliação/tasks coerentes com a realidade. **Problemas:** AF-15, T138/T029/T030/T501/T1050. **Módulos:** `specs/`, `docs/`, `README.md`. **Benefícios:** onboarding e rastreabilidade. **Dependências:** Etapas 0–7. **Riscos:** declarar concluído sem evidência (proibido). **Esforço:** P. **Testes:** nenhum; verificação documental. **Conclusão:** números com data e comando; pendências declaradas.

### Etapa 9 — Evolução (oportunidades)

- Atalho de backup no Painel; `NavigationSuiteScaffold` (avaliar ADR); OCR contínuo CameraX (se aprovado); notificação local de backup (`POST_NOTIFICATIONS` já declarada); revisão da arquitetura de informação (Financeiro × Relatórios).

---

## 18. Integração com o Spec Kit

**Nenhuma alteração silenciosa de requisito ou decisão aprovada.** Encaminhamento proposto:

| Achado | Encaminhamento | Motivo |
|---|---|---|
| AF-01 | **Nova spec** `014-endurecer-importacao` | Segurança e limites novos; exige FR/NFR, testes e evidência |
| AF-02 | **Nova spec** `015-diagnostico-local` | Requisito transversal (V.7) hoje não implementado; envolve UI de exportação |
| AF-03 | **Decisão de escopo** (G1) + spec `016-ocr-embalagem` **ou** remoção | Entrega ou remoção; não pode ficar meio-termo |
| AF-04/AF-05 | **Emenda à Constituição** (R.6/III.7) + spec `017-backup-sistema` | Muda garantia de restauração e comunicação de privacidade; exige aprovação |
| AF-06 | **Correção localizada** + testes na spec 011 (já aprovada) | Bug de implementação contra FR-115 já existente |
| AF-07 | **Correção localizada** + teste; **sem** emenda (já exigido por IV.6/VII.10) | Conformidade, não novo requisito |
| AF-08/AF-09 | **Correção localizada** + testes; specs 010/011 | Ajuste de fluxo sem novo escopo |
| AF-10–AF-12, AF-16 | **Nova spec** `018-desempenho-listas` + evidências | Muda arquitetura de leitura; exige plano e medição |
| AF-13 | **Correção localizada** (ou nota em ADR) | Inconsistência com I.12 |
| AF-14 | **Correção localizada** | Clareza de resultado |
| AF-15 | **Atualização de documentação** + evidências em `docs/validacao.md` | Fechar T138/T029/T030/T501/T1050 ou declarar não verificado |
| AF-17 | **ADR** (avaliar `NavigationSuiteScaffold`) | Decisão de arquitetura, não obrigação |

**Conflitos a verificar no G5:** AF-05 pode conflitar com a decisão de "offline por construção" e com R.6 (backup do sistema é opcional); AF-10 pode conflitar com contratos de lista das specs 003/011; AF-07 conflita com a justificativa registrada em `TabLabel` — a decisão deve ser revista, não ignorada.

---

## 19. Limitações e pontos não verificados

1. **Não executei build, lint nem testes** nesta auditoria (modo somente leitura). Os números de lint (0/27) vêm do relatório gerado em 03/12; os de teste vêm de contagem estática de `@Test`, não de execução atual.
2. **Não executei emulador/aparelho.** Não verifiquei: XXE real, zip bomb, backup/restauração do Google, falha de energia, `am force-stop`, TalkBack, predictive back, duas janelas, dobra real, contraste medido, cold start medido.
3. **Não houve inspeção visual** de telas; conclusões de UI vêm do código e dos testes existentes, não de captura de tela.
4. **Não fiz perfilamento** (`Profiler`/`dumpsys meminfo`): AF-10/AF-12/AF-16 são riscos arquiteturais, **não** regressões medidas.
5. **As 4 falhas pré-existentes registradas em T501 (27/11)** não foram reexecutadas; o status atual é **desconhecido**.
6. **A exploração de XXE depende do parser do aparelho**; a configuração insegura é confirmada, a exploração é hipótese a testar.
7. **Números de linha** podem variar com edições futuras; as referências são deste checkout.
8. **Segredos:** não inspecionei valores de `keystore.properties` nem do `.jks`; apenas confirmei que não estão versionados.
9. **Escopo:** não avaliei Play Store, política de dados publicada, acessibilidade de teclado externo em todos os fluxos, nem localização além de pt-BR (por decisão de produto).

---

## Conclusão

O Diecast Collector **cumpre o núcleo do contrato** — modelo/variante/exemplar, integridade referencial, offline real, backup completo manual, busca com acentos e responsividade derivada do contêiner — com qualidade acima da média. O que separa o app de "profissional e operável" não é arquitetura: são **cinco correções cirúrgicas** (AF-01, AF-02, AF-04/05, AF-06, AF-07) e **uma decisão de escopo** (AF-03), acompanhadas do fechamento das evidências de desempenho (AF-15). Todas podem ser feitas sem reescrita, sem migração destrutiva e sem remover funcionalidade.

**Nenhuma alteração de implementação foi realizada.** As etapas acima dependem de aprovação e de specs próprias, conforme o processo do projeto.
