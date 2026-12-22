# Auditoria de Saúde — Diecast Collector

**Data:** 22/12/2026  
**Escopo:** repositório inteiro (`:app`, `:core:domain`, `:core:data`, `:core:ui`, `:benchmark`, `:tools:manualgen`)  
**Modo:** somente leitura. Nenhum código de produção, banco, migração ou dependência foi alterado.  
**Base normativa:** `AGENTS.md`, `.specify/memory/constitution.md`, 34 specs em `specs/` e documentação em `docs/`.

> Este relatório registra evidências reais. Onde não houve execução ou medição, o item é marcado como **Não avaliado**, com o motivo.

---

## 1. Resumo executivo

- **Nota geral de saúde: 7,9/10** (média de 18 dimensões avaliadas; 2 dimensões ficaram **Não avaliado** por falta de medição de desempenho/memória).
- **Problemas:** P0 = **0**, P1 = **0**, P2 = **7**, P3 = **6**, P4 = **2**.
- **Pontos fortes:** arquitetura modular limpa, banco Room v5 com 4 migrações e validação de integridade, backup manual robusto (manifesto, SHA-256, atomicidade), app offline por construção (sem `INTERNET`), 1.082 testes JVM verdes, lint sem erros, documentação extensa e manual gerado/verificado no build.
- **Principais fragilidades:** ausência de paginação em listas e relatórios; índice de busca mantenido/verificado a cada abertura; leitura de imagem sem limite de bytes; notificação de operações sem pedido de `POST_NOTIFICATIONS`; restrição de backup automático que o lint aponta como não atendida em alguns aparelhos; divergência de MIME/nome na exportação de diagnóstico; lacuna de testes do backup agendado; um teste de acessibilidade instável.
- **Funcionalidades que exigem atenção:** backup automático agendado (novo, sem teste dedicado do worker), relatórios com coleções grandes, exportação de diagnóstico e fluxo de notificações.
- **Cinco melhorias prioritárias:** (1) paginar listas/relatórios; (2) testar e ajustar o worker de backup agendado (constraints e notificações); (3) limitar leitura de imagem e custo do índice de busca na abertura; (4) unificar exportação de diagnóstico; (5) estabilizar o teste de acessibilidade e atualizar documentação/testes.
- **Recomendação:** avançar para correções priorizadas em specs pequenas (Etapas 1–3), sem novas funcionalidades antes de tratar P2.

### Contagem por severidade

| Severidade | Quantidade | IDs |
|---|---:|---|
| P0 — Crítico | 0 | — |
| P1 — Alto | 0 | — |
| P2 — Médio | 7 | A-01 a A-07 |
| P3 — Baixo | 6 | A-08 a A-13 |
| P4 — Oportunidade | 2 | A-14, A-15 |

---

## 2. Inventário do aplicativo

- **Plataforma:** Android nativo, Kotlin 2.1, Jetpack Compose, Material 3, Room, Hilt, WorkManager, DataStore. `minSdk 26`, `targetSdk 36`.
- **Módulos:** `:app` (UI, navegação, 45 ViewModels, 48 arquivos `*Screen.kt`), `:core:domain` (domínio puro), `:core:data` (Room, arquivos, import/export, ML Kit), `:core:ui` (design system), `:benchmark`, `:tools:manualgen`.
- **Código-fonte principal:** 383 arquivos Kotlin, 74.739 linhas; 29 entidades `@Entity`, 12 arquivos de DAO, 15 arquivos em `usecase`, 1.596 strings e 64 plurais em `values/strings.xml`.
- **Telas e fluxos:** Painel; Catálogo (lista, busca, incompletos, modelo, variante, exemplares); Desejos; Financeiro; Ajustes (aparência, backup e restauração, relatórios, importação, dados, diagnóstico, raridades, ajuda, privacidade, sobre); Localizações; Coleções; Séries; Duplicados e negociação; Etiquetas (seleção, leitura, pré-visualização); Ajuda; editor de fotografia; reconhecimento por código de barras.
- **Relatórios:** composição da coleção, miniaturas mais caras, gastos por período, duplicatas disponíveis, modelos mais valorizados, coleção completa/incompleta.
- **Backup:** manual (SAF), automático agendado (WorkManager, pasta persistida, retenção de cópias), importação CSV/XLSX e diagnóstico local.
- **Especificações:** 34 pastas (`001`–`034`). `034-refatoracao-backup-ux` contém apenas `spec.md`.

---

## 3. Escopo efetivamente analisado

Lido/inspecionado: `AGENTS.md`, `README.md`, Constituição (títulos e artigos-chave), specs 025–034 (metadados e estados), `docs/validacao.md` (§0), `docs/auditoria-geral-2026-12-04.md`, `docs/revisao-seguranca.md`, `docs/manual/LIMITACOES_DOCUMENTACAO.md`, `docs/manual/MANUAL_USUARIO_COMPLETO.md` (capítulo 29), `AndroidManifest.xml`, XMLs de backup, Gradle e catálogo de versões, `MainActivity`, `DiecastApp`, `AppNavHost` (destinos), `BackupScreen`, `ScheduledBackupWorker/Scheduler/Store`, `TransferWorker`, `BackupViewModel`, `DiagnosticsScreen/ViewModel`, `SettingsScreen/ViewModel`, `ReportDao`, `SearchIndexSync`, `AppDatabase` (callback/migrações), `ReportRepositoryImpl`, `ImageUriReader`, `ExemplarDetailScreen` (fotos), `HelpToc`, `FinanceScreen` (trecho), `ResponsiveAccessibilityTest`.

Não lido linha a linha: todos os 383 arquivos-fonte e todo o conteúdo das 34 specs.

---

## 4. Metodologia

1. Estado do Git: branch `025-relatorios-avancados`, árvore de trabalho limpa no início e no fim.
2. Inspeção estática dirigida por buscas (`grep`) e leitura de trechos.
3. Verificações executadas:
   - `./gradlew --offline :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug --continue`
   - `./gradlew --offline :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.ResponsiveAccessibilityTest,br.com.diecastcollector.ui.ActionContrastTest,br.com.diecastcollector.appearance.RenderedContrastTest`
   - Instalação e navegação manual no emulador `hw_test` (API 36, 1080×2400, 420 dpi, tema claro): abertura, Painel vazio, Ajustes, Backup e restauração. Emulador encerrado ao final.
4. Logs das execuções: `build-logs/audit-2026-12-22.log`, `build-logs/audit-a11y-tests.log`, `build-logs/emulator-audit.log`.

---

## 5. Notas por dimensão

| Dimensão | Nota | Justificativa e evidência |
|---|---:|---|
| Arquitetura | **9/10** | Fronteiras claras entre `:core:domain`, `:core:data`, `:core:ui` e `:app`; rotas centralizadas em `AppNavHost`; injeção Hilt; `AppDatabase` com migrações explícitas. |
| Qualidade do código | **8/10** | Código comentado no “porquê”; sem `TODO/FIXME`; porém há strings hardcoded (A-09), código morto (A-12), avisos de lint (A-10) e arquivos grandes (A-15). |
| Desempenho | **Não avaliado** | Sem macrobenchmark nem medição de abertura/rolagem nesta execução. Há riscos estáticos confirmados (A-01, A-02, A-03). |
| Memória e recursos | **Não avaliado** | Sem profiling de RAM. Risco confirmado de leitura integral de imagem (A-03). |
| Estabilidade | **8/10** | Erros tipados, transações, Workers com limpeza; 1.082 testes JVM passam; sem evidência de crash/ANR; backup agendado sem teste do worker (A-07). |
| Usabilidade | **8/10** | Telas verificadas (Painel, Ajustes, Backup) claras, estados vazios presentes, confirmações em ações destrutivas; atrito de boas-vindas em todo cold start (A-14); strings hardcoded (A-09). |
| Interface visual | **8/10** | Verificação visual apenas em 3 telas no tema claro; identidade Material 3 consistente; não verificado em tema escuro/tablet nesta execução. |
| Responsividade | **7/10** | Existem testes por classe de janela e documentação de 68 testes verdes em 10/12 (100% e 200%); nesta execução 6/7 testes de acessibilidade passaram, 1 falhou por instabilidade (A-08); não testado em tablet/rotação. |
| Acessibilidade | **7/10** | `ResponsiveAccessibilityTest` 6/7; glossário com 64 plurais; rótulos de ícones e contraste testados; `stateDescription` hardcoded (A-09); TalkBack real não executado. |
| Banco de dados | **9/10** | Room v5, 29 entidades, 4 migrações `1→5`, 5 schemas JSON exportados, 43 FKs e 53 índices; `integrity_check` e `foreign_key_check` no backup. |
| Integridade dos dados | **8/10** | Soft delete, `row_version` em atualizações críticas, transações em importação/merge, auditoria append-only; verificação real do acervo não executada (sem dados reais). |
| Backup e restauração | **8/10** | Backup manual com manifesto, SHA-256, escrita atômica, rollback e limpeza de temporários; backup agendado com retenção e tratamento de falha; worker sem teste dedicado (A-07) e constraints arriscadas (A-05). |
| Diagnóstico | **8/10** | Eventos locais com paginação e limite de 2 MB (4 arquivos de 512 KB), handler de crash e exportação; MIME/nome divergentes (A-06). |
| Privacidade | **8/10** | Sem `INTERNET`/`ACCESS_NETWORK_STATE` (removidas no manifesto); app offline; backup do sistema exclui `images` e `diagnostics`; textos de privacidade alinhados ao comportamento; auditoria de segurança especializada não faz parte desta execução. |
| Funcionalidades | **8/10** | Inventário confirma implementação de catálogo, financeiro, relatórios, backup, etiquetas, ajuda; fluxos citados em testes; não foram percorridos todos os 48 arquivos de tela no aparelho. |
| Relatórios | **8/10** | 6 relatórios com ViewModels, testes unitários e de UI; exportação CSV/PDF/XLSX em IO; sem paginação (A-01). |
| Testes | **8/10** | 1.082 testes JVM, 0 falhas/ignorados; 716 `@Test` instrumentados em 157 arquivos; 1 teste instável (A-08); lacuna do worker agendado (A-07). Cobertura não medida. |
| Compatibilidade Android | **7/10** | `minSdk 26`/`targetSdk 36`, SAF, `FileProvider` não exportado, `configChanges="uiMode"`; `POST_NOTIFICATIONS` não solicitada (A-04); API 26 e aparelho físico não testados. |
| Documentação | **7/10** | Manual embarcado verificado no `check`; 34 specs; porém README com contagens antigas, `docs/continua.md` de 18/11, spec 034 sem plano/tarefas e sem registro em `docs/validacao.md` (A-13). |
| Manutenibilidade | **8/10** | Componentes compartilhados, formatação e erros centralizados; arquivos de tela muito grandes (13 arquivos > 900 linhas) e tela placeholder morta (A-12, A-15). |

**Confiança da avaliação:** média. Baseada em análise estática, testes JVM completos, lint e inspeção visual parcial; sem macrobenchmark, profiling, TalkBack, aparelho físico ou execução completa dos testes instrumentados.

---

## 6. Problemas identificados

### A-01 — Listas e relatórios sem paginação

- **Categoria:** Desempenho. **Severidade:** P2. **Status:** Confirmado (estático), não medido em volume.
- **Evidências:** 59 consultas `Flow<List<...>>` nos DAOs; `ReportDao.observePopulation()` retorna todos os exemplares (`core/data/.../db/dao/ReportDao.kt:80-136`); `ItemDao.observeSummaries`/`observeOwned` sem `LIMIT` (`ItemDao.kt:96,180`); `SearchDao.observeResults` sem paginação (`SearchDao.kt:87`).
- **Análise:** o comportamento escala com o tamanho da coleção (meta documentada de 10.000 exemplares). A `LazyColumn` reduz a composição, mas toda a lista permanece em memória e é reconsultada a cada mudança. Risco de lentidão, picos de memória e recomposição.
- **Recomendação:** paginação incremental (`Paging 3` ou `LIMIT/OFFSET`/chave) nas listas e nos relatórios; medir com massa de 10.000 exemplares; testes de performance em `core:data`.
- **Benefício/Complexidade:** alto ganho de escala; complexidade média; dependências: nenhuma nova biblioteca se usar paginação manual.
- **Testes após correção:** consultas paginadas, ordem estável, atualização reativa, massa grande.

### A-02 — Índice de busca verificado/reconstruído na abertura do banco

- **Categoria:** Desempenho/Inicialização. **Severidade:** P2. **Status:** Confirmado (estático).
- **Evidências:** `AppDatabase.kt:374-385` (`CALLBACK.onOpen` chama `SearchIndexSync.install`); `SearchIndexSync.kt:16-35` executa 14 triggers `IF NOT EXISTS`, dois `COUNT(*)` e, se divergente, `DELETE FROM search_index` + `INSERT ... SELECT` completo de forma síncrona.
- **Análise:** em colecções grandes o custo ocorre em toda abertura do banco; uma divergência provoca reconstrução completa no caminho de abertura. Não medido.
- **Recomendação:** marcar a instalação com versão em `app_setting`/migração; só reconstruir quando detectada divergência; medir abertura com 10.000 variantes.
- **Complexidade:** baixa/média. **Risco de regressão:** busca textual e gatilhos.
- **Testes:** abertura com índice já instalado, índice corrompido, massa grande.

### A-03 — Leitura de imagem sem limite de bytes

- **Categoria:** Memória/Estabilidade. **Severidade:** P2. **Status:** Confirmado (estático).
- **Evidências:** `ImageUriReader.kt:29-36` usa `it.readBytes()` e devolve o `ByteArray` inteiro antes do downsample.
- **Análise:** imagem muito grande ou maliciosa pode gerar pico de memória/OOM; a leitura está em `Dispatchers.IO`, mas o tamanho não é limitado.
- **Recomendação:** limitar bytes por stream (ex.: 20–30 MB), abortar com erro tipado, validar e testar arquivo acima do limite.
- **Complexidade:** baixa.

### A-04 — Permissão de notificações declarada, mas nunca solicitada

- **Categoria:** Compatibilidade/UX. **Severidade:** P2. **Status:** Confirmado (estático).
- **Evidências:** `AndroidManifest.xml:14` declara `POST_NOTIFICATIONS`; busca no código-fonte por `POST_NOTIFICATIONS`/`requestPermission` retorna 0 ocorrências; `TransferWorker.kt` e `ScheduledBackupWorker.kt` chamam `showProgress()` e criam notificação de primeiro plano.
- **Análise:** em Android 13+ (API 33+) a notificação de progresso do backup/restauração/importação pode não aparecer sem a permissão. A operação continua via serviço em primeiro plano, mas o usuário perde o feedback. Não verificado em aparelho físico.
- **Recomendação:** solicitar a permissão em contexto (ao ativar backup automático ou iniciar transferência), explicar o motivo e lidar com recusa; testar em API 33+.
- **Complexidade:** baixa.

### A-05 — Constraints do backup automático podem nunca ser atendidas

- **Categoria:** Confiabilidade/Backup. **Severidade:** P2. **Status:** Confirmado (lint e código).
- **Evidências:** `ScheduledBackupScheduler.kt:27-37` usa `setRequiresCharging(true)` e `setRequiresDeviceIdle(true)`; `app/build/reports/lint-results-debug.txt` emite `IdleBatteryChargingConstraints` (“Some devices are never considered charging and idle at the same time”).
- **Análise:** em parte dos aparelhos o backup agendado pode não executar, contrariando a expectativa do usuário. O texto da tela informa “aparelho ocioso e conectado à tomada”, portanto a restrição é intencional, mas arriscada.
- **Recomendação:** escolher uma das restrições (ex.: apenas carregando + espaço livre), ou manter idle sem charging; validar no aparelho; atualizar texto se mudar.
- **Complexidade:** baixa. **Testes:** agendamento, execução simulada, falha de permissão de pasta.

### A-06 — Exportação de diagnóstico com MIME e nome divergentes

- **Categoria:** Diagnóstico/Consistência. **Severidade:** P2. **Status:** Confirmado (estático).
- **Evidências:** `DiagnosticsScreen.kt:113` usa `CreateDocument("application/zip")` e `DiagnosticsScreen.kt:123` lança `diagnostics.jsonl`; o conteúdo é JSONL (`DiagnosticsStore.kt:81-107`, `FILE_SUFFIX=".jsonl"`). `SettingsScreen.kt:110` usa `CreateDocument("application/json")` e `SettingsScreen.kt:133` lança `diagnostico-diecast-<data>.json` para o mesmo conteúdo JSONL. `SettingsViewModel` e `DiagnosticsViewModel` têm dois fluxos de exportação distintos (anteriormente documentados como duplicação intencional).
- **Análise:** um arquivo `.jsonl` anunciado como ZIP pode ser rejeitado ou aberto como compactado pelo seletor/destinatário; o `.json` também não representa JSONL estrito. Afeta suporte e compartilhamento.
- **Recomendação:** unificar em um único exportador com extensão `.jsonl` e MIME coerente (`application/x-ndjson` ou `text/plain`), ou renomear o formato; adicionar teste de nome/MIME.
- **Complexidade:** baixa. **Risco:** quebrar quem já espera o nome atual; alinhar documentação.

### A-07 — Backup automático agendado sem teste dedicado do worker

- **Categoria:** Testes/Confiabilidade. **Severidade:** P2. **Status:** Confirmado (estático).
- **Evidências:** busca em `app/src/test` e `app/src/androidTest` por `ScheduledBackupWorker`, `ScheduledBackupScheduler` ou `scheduled-backup` retorna 0 arquivos; existe apenas `ScheduledBackupFilesTest.kt` (regra de nomes/retenção). O fluxo inclui `ScheduledBackupWorker.kt` (criação de documento SAF, poda de cópias, permissão, falha/cancelamento), `ScheduledBackupScheduler.kt` e `ScheduledBackupStore.kt`.
- **Análise:** o recurso mais crítico novo (proteção dos dados) não tem teste de execução, falha de permissão, cancelamento, remoção de cópias antigas nem preservação de arquivos manuais.
- **Recomendação:** testes unitários com `WorkManagerTestInitHelper`/Robolectric e instrumentados do worker; cenários de pasta sem permissão, falha de escrita, retenção, arquivo manual preservado, cancelamento.
- **Complexidade:** média. **Dependências:** A-05 (definir constraints antes de fixar testes).

### A-08 — Teste de acessibilidade instável

- **Categoria:** Testes. **Severidade:** P3. **Status:** Confirmado em execução.
- **Evidências:** `ResponsiveAccessibilityTest > ordemDasAbasSegueALeituraNoTrilho` falhou com `AssertionError: Aba "Catálogo" começou em 112.0, depois de 124.0` em `app/build/outputs/androidTest-results/connected/debug/TEST-hw_test(AVD) - 16-_app-.xml`; `docs/validacao.md` §0.4 já registra que o mesmo teste falhou isoladamente e passou na repetição.
- **Análise:** dependência de ordem de layout/timing; não é defeito comprovado do app, mas reduz a confiança na suíte.
- **Recomendação:** sincronizar layout (aguardar frames/semântica) ou verificar ordem relativa sem coordenadas absolutas; repetir em execuções paralelas.
- **Complexidade:** baixa.

### A-09 — Strings visíveis hardcoded

- **Categoria:** Qualidade/Acessibilidade. **Severidade:** P3. **Status:** Confirmado (estático).
- **Evidências:** `FinanceScreen.kt:354` (`"OK"`) e `FinanceScreen.kt:359` (`"Cancelar"`); `HelpToc.kt:145` (`stateDescription = if (expanded) "Expandido" else "Recolhido"`).
- **Análise:** foge da centralização em `strings.xml` (1.596 strings) e do padrão IV.1/VII.10; dificulta tradução e consistência.
- **Recomendação:** mover para recursos de string e usar `stringResource`.
- **Complexidade:** baixa.

### A-10 — Avisos de lint remanescentes

- **Categoria:** Qualidade. **Severidade:** P3. **Status:** Confirmado no `lintDebug`.
- **Evidências:** `app/build/reports/lint-results-debug.txt`: 0 erros, 9 avisos. Além de A-05 (`IdleBatteryChargingConstraints`): `ModifierParameter` em `BackupScreen.kt:167` e 7 recursos não usados (`backup_report_date`, `backup_scheduled_folder`, `backup_scheduled_choose_folder`, `backup_scheduled_change_folder`, `backup_scheduled_enable`, `backup_scheduled_keep`, `backup_details_check_detail`).
- **Análise:** o projeto mantém `abortOnError=true` com avisos permitidos; ainda assim, o resíduo veio da refatoração recente de backup e reduz a higiene.
- **Recomendação:** mover `modifier` para primeiro parâmetro opcional; remover ou usar as strings; reexecutar `lintDebug`.
- **Complexidade:** baixa.

### A-11 — Coleta de estado sem ciclo de vida

- **Categoria:** Desempenho. **Severidade:** P3. **Status:** Confirmado (estático).
- **Evidências:** 61 usos de `collectAsState()` contra 3 de `collectAsStateWithLifecycle` no código principal.
- **Análise:** fluxos do Room continuam coletando com o app em segundo plano, mantendo consultas/recomposições desnecessárias. Impacto não medido.
- **Recomendação:** migrar telas para `collectAsStateWithLifecycle` (dependência `lifecycle-runtime-compose` se necessário) ou adicionar política de coleta; medir antes/depois.
- **Complexidade:** média (muitas ocorrências).

### A-12 — Código morto: tela de relatório placeholder e import não usado

- **Categoria:** Manutenção. **Severidade:** P3. **Status:** Confirmado (estático).
- **Evidências:** `ReportPlaceholderScreen.kt:12` só é referenciado por um import em `AppNavHost.kt:96`, sem chamada; as seis rotas de relatório apontam para telas reais (`AppNavHost.kt:1034-1081`).
- **Análise:** resíduo da fundação; confunde leitura e manutenção.
- **Recomendação:** remover o arquivo e o import.
- **Complexidade:** baixa.

### A-13 — Documentação e rastreabilidade defasadas

- **Categoria:** Documentação. **Severidade:** P3. **Status:** Confirmado (estático).
- **Evidências:** `README.md:110-111` ainda afirma “118 testes unitários / 32 instrumentados / 6 avisos”; estado atual medido: 1.082 testes JVM, 157 arquivos instrumentados e 9 avisos. `docs/continua.md` é de 18/11 e diz que backup/relatórios ainda não têm tela. `specs/034-refatoracao-backup-ux/` tem apenas `spec.md` (sem `plan.md`, `tasks.md`, `quickstart.md`, `contracts/`, `checklists/`). `docs/validacao.md` não registra a spec 034 nem a execução desta auditoria (log em `build-logs/audit-2026-12-22.log`).
- **Análise:** a documentação de governança é extensa, mas o estado recente não está rastreado; isso dificulta onboarding e suporte.
- **Recomendação:** atualizar README/`continua.md`, completar artefatos da spec 034 e registrar a validação de 22/12.
- **Complexidade:** baixa.

### A-14 — Boas-vindas em todo cold start

- **Categoria:** UX. **Severidade:** P4. **Status:** Confirmado (código).
- **Evidências:** `MainActivity.kt` usa `rememberSaveable` para `welcomeOpen`; o comentário confirma que “um processo novo começa nela de novo”.
- **Análise:** para consultas rápidas em feira/loja, é um toque extra em cada abertura; é decisão de design, não defeito.
- **Recomendação (futura):** opção persistida “não mostrar novamente”, mantendo a arte na primeira abertura.
- **Complexidade:** baixa.

### A-15 — Arquivos de tela muito grandes

- **Categoria:** Manutenibilidade. **Severidade:** P4. **Status:** Confirmado (métricas).
- **Evidências:** `BackupScreen.kt` 1.850 linhas; `SpendingScreen.kt` 1.739; `ValuationScreen.kt` 1.449; `PriceRankingScreen.kt` 1.406; `DiagnosticsScreen.kt` 1.386; `AppNavHost.kt` 1.212; `FinanceScreen.kt` 1.147; `PhotoEditorScreen.kt` 1.124; `ExemplarDetailViewModel.kt` 1.106; 13 arquivos acima de 900 linhas.
- **Análise:** aumenta custo de revisão e risco de regressão; não impede o funcionamento.
- **Recomendação (futura):** extrair subcomposables/diálogos por responsabilidade em arquivos próprios, sem mudar comportamento.
- **Complexidade:** média/alta.

---

## 7. Problemas críticos

Nenhum P0 ou P1 confirmado nesta execução. Os riscos mais relevantes são P2 (A-01 a A-07). A ausência de P1 não significa ausência de risco operacional: o backup automático é recente e não tem teste de worker (A-07) nem validação em aparelho físico.

---

## 8. Melhorias de UX/UI

- Unificar nomes/MIME da exportação de diagnóstico (A-06).
- Remover strings hardcoded (A-09).
- Avaliar opção “não mostrar novamente” nas boas-vindas (A-14).
- O aviso de backup pendente domina o topo do Painel vazio; funciona e é intencional, mas merece revisão quando houver mais conteúdo no Painel (observação visual, sem defeito).
- Diálogo de restauração concluída não é dispensável (`onDismissRequest = {}`) e exige “Reabrir o app”; é coerente com a decisão de reinício obrigatório, não é defeito.

---

## 9. Melhorias de desempenho

- Paginação (A-01).
- Reduzir custo de abertura do índice de busca (A-02).
- Limitar bytes de imagem (A-03).
- Migrar coleta para ciclo de vida (A-11).
- Medir com macrobenchmark/massa de 10.000 exemplares antes e depois (não executado).

---

## 10. Lacunas de testes

- Worker de backup automático, scheduler e store (A-07).
- Testes de exportação de diagnóstico com verificação de MIME/nome.
- Testes de imagem acima do limite de bytes.
- Teste de notificação em API 33+ (permissão negada/concedida).
- Teste instável de ordem de abas (A-08).
- Cobertura de código não medida.
- Suíte instrumentada completa (716 testes) não executada nesta auditoria.

---

## 11. Divergências de documentação

- README com números de testes/avisos de 18/11 (A-13).
- `docs/continua.md` desatualizado (18/11).
- `specs/034` sem plano/tarefas/checklists.
- `docs/validacao.md` sem registro da spec 034/execução de 22/12.
- `docs/manual/MANUAL_USUARIO_COMPLETO.md` capítulo 29 foi atualizado para a nova organização da tela de Backup (conferido).

---

## 12. Plano de ação priorizado

### Etapa 1 — Correções críticas
Nenhum item P0/P1 confirmado. **Critério:** nenhum.

### Etapa 2 — Correções de alta prioridade (P2)
Ordem: A-05 → A-07 → A-04 → A-06 → A-01 → A-02 → A-03.
- A-05/A-07: ajustar constraints do backup automático e criar testes do worker/scheduler.
- A-04: pedir `POST_NOTIFICATIONS` em contexto e tratar recusa.
- A-06: unificar exportação de diagnóstico.
- A-01/A-02/A-03: paginação, índice de busca e limite de imagem.
- **Complexidade:** média. **Dependências:** A-07 depende de A-05. **Risco:** backup/restauração e busca. **Critério de aceite:** testes novos verdes; lint sem novos avisos; backup agendado executando em cenário controlado; exportação abre com tipo correto.

### Etapa 3 — Desempenho e estabilidade
A-11 (`collectAsStateWithLifecycle`), A-08 (estabilizar teste).
- **Complexidade:** média. **Critério:** nenhuma regressão de comportamento; suíte instrumentada estável em repetição.

### Etapa 4 — UX/UI e acessibilidade
A-09 (strings), A-14 (boas-vindas opcional).
- **Complexidade:** baixa. **Critério:** `strings.xml` cobre todo texto visível; teste de acessibilidade confirma `stateDescription` localizado.

### Etapa 5 — Qualidade técnica
A-10 (lint), A-12 (código morto), A-13 (documentação), cobertura de testes.
- **Complexidade:** baixa/média. **Critério:** lint com 0 avisos; README/validacao/spec 034 sincronizados.

### Etapa 6 — Evoluções futuras
A-15 (dividir arquivos grandes), revisão de UX do Painel vazio e arquitetura de informação.

---

## 13. Proposta de novas specs

Numeração atual até `034`; não criar automaticamente.

- **035 — Paginação e desempenho de listas e relatórios** (A-01, A-02, A-11). Escopo coeso de consultas e UI; medir com massa de 10.000 exemplares.
- **036 — Backup automático: confiabilidade, permissões e testes** (A-04, A-05, A-07, A-06 se incluir exportação? Não — manter separado). A-06 fica melhor em spec de diagnóstico.
- **037 — Diagnóstico: exportação única e strings consistentes** (A-06, A-09, A-10, A-12).
- **038 — Estabilidade de testes de acessibilidade e sincronização documental** (A-08, A-13).

Evitar uma spec única gigante; cada uma tem escopo verificável e critérios de aceite próprios.

---

## 14. Limitações da auditoria

- Sem aparelho físico; emulador `hw_test` API 36 sem áudio.
- Suíte instrumentada completa não foi executada; apenas 7 testes de `ResponsiveAccessibilityTest` (6 verdes, 1 instável). O seletor com vírgula não executou as outras duas classes previstas.
- Macrobenchmark, profiling de memória, consumo de bateria e análise de rolagem não executados.
- TalkBack com áudio não executado.
- Nenhum banco real do usuário foi aberto ou alterado; testes de banco usaram dados de teste/emulador limpo.
- Verificação visual: apenas Painel vazio, Ajustes e Backup e restauração no tema claro; tema escuro, tablet, rotação e fonte 200% não foram reverificados nesta execução.
- Auditoria de vulnerabilidades/teste de invasão não fazem parte do escopo.
- Build de release não foi reexecutado nesta auditoria; APK debug atual foi gerado pelo Gradle em 22/12 09:07; APKs existentes de 21/12: debug 54 MB (56.506.457 B) e release 21 MB.

---

## 15. Funcionalidades não avaliadas

- Fluxos completos de restauração e backup automático em execução real (WorkManager/SAF).
- Importação CSV/XLSX e relatórios com dados reais.
- Leitor de código de barras, etiquetas, editor de fotografia, ajuda contextual e localizações em uso.
- Migração de banco em instalação antiga real.
- Comportamento em Android 26–30, dobras, duas janelas e orientação horizontal.
- Acessibilidade com TalkBack real e ordem de foco.

---

## 16. Testes executados e resultados

| Comando | Resultado |
|---|---|
| `./gradlew --offline :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug --continue` | **BUILD SUCCESSFUL**; `:core:domain:test` 262 testes, `:core:data:testDebugUnitTest` 459, `:app:testDebugUnitTest` 361; **1.082 testes, 0 falhas, 0 erros, 0 ignorados**; lint **0 erros, 9 avisos** |
| `./gradlew --offline :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.ResponsiveAccessibilityTest,...` | **6/7 verdes**, **1 falha** (`ordemDasAbasSegueALeituraNoTrilho`, A-08) em `hw_test` API 36; as classes `ActionContrastTest` e `RenderedContrastTest` não foram executadas pelo seletor |
| Navegação manual no emulador `hw_test` | abertura (tela de boas-vindas), Painel vazio, Ajustes, Backup e restauração; sem crash observado em tema claro |

Logs: `build-logs/audit-2026-12-22.log`, `build-logs/audit-a11y-tests.log`.

---

## 17. Resultados obtidos (evidências-chave)

- 383 arquivos Kotlin principais, 74.739 linhas; 29 entidades; 12 arquivos de DAO; 45 ViewModels; 48 arquivos `*Screen.kt`.
- 1.596 strings e 64 plurais; 0 erros de lint; 9 avisos.
- 43 FKs e 53 índices declarados nas entidades; 4 migrações explícitas (`1→2` a `4→5`); schemas `1.json`–`5.json`.
- Sem permissão `INTERNET` (removida por `tools:node="remove"`); backup do sistema exclui `images` e `diagnostics`.
- APK debug gerado em 22/12: 56.506.457 B; release de 21/12: 21 MB.
