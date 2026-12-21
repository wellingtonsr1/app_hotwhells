# Pesquisa e Decisões — Spec 033: Diagnóstico local e integridade dos dados

**Data**: 2026-12-20 | **Spec**: [spec.md](spec.md) | **Plano**: [plan.md](plan.md)

Sem `NEEDS CLARIFICATION` técnico. As decisões de escopo foram resolvidas em 2026-12-20 (Q1–Q5 da spec) e não são reabertas aqui.

## D-01 — Tela própria e cartão em Configurações

- **Decisão**: nova rota `settings/diagnostics` e tela `DiagnosticsScreen` com título "Diagnóstico e suporte", aberta pelo cartão de Configurações. O cartão mantém resumo e botão "Exportar diagnóstico" (como hoje) e ganha ação de abrir a tela.
- **Justificativa**: Q1 aprovou tela própria; a spec exige seis seções e evitar tela longa, o que não cabe no corpo de Configurações. Preservar o cartão evita regressão dos testes e do fluxo atual de exportação (`SettingsDiagnosticsViewModelTest`, `SettingsDiagnosticsSafTest`).
- **Alternativas**: manter tudo em Configurações (rejeitada em Q1); remover a exportação do cartão (rejeitada: reduz funcionalidade existente).

## D-02 — Verificação de integridade no repositório de dados

- **Decisão**: interface `DatabaseIntegrityRepository` em `core:domain/repository`; implementação `DatabaseIntegrityRepositoryImpl` em `core/data/storage` usando `AppDatabase`, `PhotoIntegrityRepository` e `Clock`. Executa, fora da thread principal e com `Mutex`: (1) `PRAGMA integrity_check` na conexão do Room; (2) `PRAGMA foreign_key_check`; (3) comparação da versão do esquema com `AppDatabase.VERSION` (5); (4) presença das tabelas obrigatórias; (5) auditoria de fotos existente (ausentes e órfãs). Classificação em função pura em `core:domain/model/DatabaseIntegrity.kt`.
- **Justificativa**: segue o padrão de `PhotoIntegrityRepositoryImpl`; isola SQL no módulo de dados (Constituição II.4); permite testar a classificação sem banco e o repositório com banco isolado. A conexão do Room é aberta para escrita; o `PRAGMA integrity_check` em banco somente leitura falha com FTS4 (já documentado em `FileBackupService.validate`), então não se abre segunda conexão. As consultas são apenas `PRAGMA`/`SELECT`; nenhuma escrita.
- **Alternativas**: inspecionar pela UI (rejeitada: quebra II.4/II.6); abrir cópia do banco em arquivo temporário (rejeitada: custo alto e espaço; `validate` já abre o banco do pacote que é cópia temporária).

## D-03 — Lista única de tabelas do esquema

- **Decisão**: extrair `TABLES` de `FileBackupService` para `core/data/db/DatabaseSchema.kt`; `FileBackupService` e o repositório de integridade usam a mesma lista. `search_index` entra na verificação de estrutura e fica fora das exportações abertas, como hoje. `EXPECTED_VERSION = AppDatabase.VERSION`.
- **Justificativa**: evita duas listas divergentes quando o esquema mudar (Constituição II.5).
- **Alternativas**: duplicar a lista (rejeitada); derivar tabelas de `sqlite_master` contra si mesmo (não detecta estrutura ausente nem versão incompatível).

## D-04 — Armazenamento dos resultados

- **Decisão**: apenas eventos de diagnóstico (JSONL) via `DiagnosticsLogger`, com novos códigos de evento e campos da allowlist (ver contrato). Nenhuma tabela, coluna ou migração. O schema JSONL permanece versão 1 (mudança aditiva).
- **Justificativa**: Q2 aprovou reutilizar o mecanismo de eventos; RF-009 e RF-016 pedem reutilização para evitar armazenamento redundante.
- **Alternativas**: nova tabela Room (rejeitada em Q2: exigiria migração v5→v6 e testes próprios); arquivo separado (rejeitado: duplicaria fonte e exportação).

## D-05 — Validação do backup antes de concluir

- **Decisão**: `FileBackupService.create` passa a:
  1. capturar o snapshot consistente do banco e as contagens esperadas da origem;
  2. gerar o ZIP completo em arquivo temporário no cache (mesmo formato v1);
  3. validar o pacote com a mesma lógica de `inspect`/`validate` (manifesto, formato, esquema, hashes, contagens internas, integridade, chaves estrangeiras) e conferir as contagens contra as esperadas da origem e a integridade das fotos incluídas;
  4. somente se todas as verificações obrigatórias passarem, copiar o temporário para o `OutputStream` do destino e devolver sumário + validação; em qualquer falha, apagar o temporário e lançar `BackupException` sem escrever no destino;
  5. registrar o evento de resultado (sucesso/falha) no diagnóstico pelo chamador (`TransferWorker`).
- **Justificativa**: RF-010/RF-011/RF-012; evita informar sucesso com arquivo incompleto e evita substituir backup válido por arquivo inválido (o destino SAF só é aberto depois da validação). Reutiliza `validate` em vez de criar segunda regra.
- **Alternativas**: escrever direto no destino e validar depois (rejeitada: truncaria/consumiria o destino antes de saber se o backup é válido).

## D-06 — Resultado estruturado da validação

- **Decisão**: em `core:domain/backup/BackupService.kt`, criar `BackupValidationItem` (chave, estado `OK`/`WARN`/`FAIL`, contagem/detalhe técnico) e `BackupValidation` (itens + `validated` + avisos). `validate()` passa a montar `BackupValidation` e a lançar `BackupException` com o motivo atual quando um item obrigatório falha; mantêm-se todos os códigos de `BackupFailure` (`NOT_A_PACKAGE`, `UNSUPPORTED_FORMAT`, `MISSING_FILE`, `SIZE_MISMATCH`, `CHECKSUM_MISMATCH`, `COUNT_MISMATCH`, `INVALID_DATABASE`, `NEWER_SCHEMA`, `FOREIGN_KEY_BROKEN`, `WRITE_FAILED`). `BackupSummary` ganha `validation: BackupValidation? = null` (compatível com os usos atuais). `ValidatedBackup` expõe a validação.
- **Itens verificados**: formato, esquema, estrutura/arquivos obrigatórios, integridade do banco, chaves estrangeiras, contagens, fotografias.
- **Fotos (D3 aprovada)**: para cada foto referenciada em `photo.path` do banco do pacote, verificar se o arquivo listado no manifesto existe, com tamanho e hash conferidos por `validate()`, e se a contagem de ausentes confere com `missing_images`. Foto referenciada ausente na origem (já registrada em `missing_images`) gera `WARN`, não `FAIL` — o usuário com foto já ausente ainda pode gerar backup válido (RF-012 pede avisos). Arquivo listado divergente/faltando ou vínculo com `photo.path` inválido no pacote gera `FAIL` (`MISSING_FILE`/`SIZE_MISMATCH`/`CHECKSUM_MISMATCH`). Não há decodificação visual das imagens.
- **Backup antigo (esquema menor)**: mantém o comportamento atual — tabelas que não existem no pacote não são exigidas; a migração do Room as cria na restauração. Na criação, o pacote tem a versão atual (5) e todas as tabelas de `DatabaseSchema` são obrigatórias.
- **Justificativa**: atende RF-010 a RF-012 sem novo formato e sem duplicação de regras; preserva todos os motivos de recusa já testados em `BackupServiceTest`.
- **Alternativas**: novo formato de manifesto (rejeitado: quebraria compatibilidade v1); decodificar imagens (rejeitada em D3).

## D-07 — Relatório de restauração

- **Decisão**: adicionar `RestoreReport` em `core/domain/backup/BackupService.kt` (detalhado em `data-model.md`) e alterar `BackupService.restore()` para devolver `RestoreReport` (que contém `summary`). O cálculo:
  - **Antes**: contagens do banco vivo lidas antes de restaurar (classes de entidade do relatório, ver `data-model.md`).
  - **`REPLACE`**: modo "substituição"; contagens "depois" = contagens do pacote validado; fotos restauradas = `imageCount`; avisos = `missingImages > 0`.
  - **`MERGE`**: modo "inclusão"; "depois" lidas do banco vivo após a transação de mesclagem; inclusões por entidade derivadas de `MergeOutcome` (tally já existente); fotos restauradas = imagens novas copiadas; avisos = exemplares/códigos ignorados e fotos ausentes do pacote.
  - **Falha/cancelamento**: `restore` mantém validação, cópia de segurança, rollback e fechamento do banco; em falha com rollback bem-sucedido a mensagem/relatório registra que os dados anteriores foram preservados; cancelamento durante a cópia executa o rollback e relança `CancellationException`.
- **Justificativa**: RF-013/RF-014/RF-015; o `BackupSummary` atual não tem "antes" nem modo. Retornar relatório evita segunda chamada e mantém uma única operação.
- **Alternativas**: manter retorno `BackupSummary` e ler contagens na tela (rejeitada: no `REPLACE` o banco está fechado; e "antes" precisa ser capturado dentro do serviço); novo método `restoreWithReport` (rejeitada: dois caminhos com regras duplicadas).

## D-08 — Worker, WorkManager e diagnóstico

- **Decisão**: `TransferOutput` ganha primitivos para validação (código do check + estado) e relatório de restauração (modo, versões, contagens antes/depois como texto `chave:valor` separado por espaço, fotos, avisos, resultado). `TransferWorker`:
  - backup: usa `OperationKind.BACKUP` já existente; ao terminar com sucesso, envia no `finish(fields)` os campos de validação (checks, contagens, versão) e o resultado; em falha, `fail(...)` com `errorCode` e campos parciais;
  - restauração: usa `OperationKind.RESTORE`; `finish(fields)`/`fail(fields)`/`cancel(fields)` recebem modo, versões, contagens antes/depois, fotos, avisos, `preserved`;
  - inspeção: mantém `OperationKind.INSPECT`.
- **Justificativa**: sobrevive a fechamento de tela/recriação de processo (padrão T134) e deixa a trilha para a seção "Última restauração" sem nova escrita. Nenhum dado pessoal trafega aqui: só contagens, códigos e versões.
- **Alternativas**: só gravar na tela (rejeitada: bipe de processo perde o resultado e a consulta em Diagnóstico não existiria); gravar tabela de relatórios (rejeitada em Q2).

## D-09 — Códigos e campos novos de diagnóstico

- **Decisão**: eventos aditivos `INTEGRITY_CHECK_STARTED`, `INTEGRITY_CHECK_FINISHED`, `INTEGRITY_CHECK_FAILED` (categoria `DATA`, origem `CORE_DATA`). Restauração e backup usam os códigos existentes (`BACKUP_STARTED`, `OPERATION_FINISHED`, `BACKUP_FAILED`, `RESTORE_STARTED`, `RESTORE_FAILED`) com `operation` no campo `OPERATION` para distinguir inspeção (`restore_inspect`) de restauração (`restore`). Campos novos da allowlist (detalhados no contrato): `RESULT_STATE`, `ISSUE_COUNT`, `VIOLATION_COUNT`, `SCHEMA_VERSION`, `WARNING_COUNT`, `MISSING_COUNT`, `ORPHAN_COUNT`, `VALIDATION_CHECKS`, `ENTITY_COUNTS_BEFORE`, `ENTITY_COUNTS_AFTER`, `MODE`, `PRESERVED`.
- **Sanitização**: todos os valores são gerados por funções do próprio código com chaves fixas e inteiros ≥ 0; `TEXT` usa apenas `[A-Za-z0-9 ...: ]` permitido pelo `DiagnosticSanitizer`; os tamanhos respeitam `maxLength` (contagens `${ENTITY_COUNTS_BEFORE/After}` com 512). Sem nomes de entidade do acervo, valores, notas, caminhos ou conteúdo de registros.
- **Classificação**: conclusão de integridade com estado "Falha" (inconsistências encontradas) é evento `INTEGRITY_CHECK_FINISHED` nível `WARN`; "Não concluído" (falha ao executar) é `INTEGRITY_CHECK_FAILED` nível `ERROR`; "Íntegro"/"Atenção" são `INFO`/`WARN` no `FINISHED`. Backup validado = `INFO`; recusado = `BACKUP_FAILED` `ERROR`. Restauração concluída = `INFO`; cancelada = `WARN`; falha = `ERROR`.
- **Justificativa**: mantém o catálogo fechado (Spec 015) e a allowlist de privacidade; nenhum campo livre.
- **Alternativas**: criar campos numéricos por entidade (explodiria a allowlist); campo de texto livre (proibido pela política de diagnóstico).

## D-10 — Tela, filtros e paginação

- **Decisão**: `DiagnosticsScreen` com `LazyColumn` e seis seções expansíveis (resumo, integridade, eventos, última operação de backup, última restauração, exportação). Estado no `DiagnosticsViewModel` (`StateFlow<DiagnosticsScreenState>`), com filtros de nível (Todos/Informações/Avisos/Erros), período (Tudo/Hoje/Últimos 7 dias/Últimos 30 dias/personalizado) e categoria (categorias existentes no log), contagem de encontrados, lista ordenada do mais recente ao mais antigo e paginação em blocos de 100 ("Mostrar mais"). Detalhes do evento e da verificação em `ModalBottomSheet` com rolagem. Filtros em `rememberSaveable` na tela; dados derivados no ViewModel.
- **Nível → filtro**: `Informações` = `DEBUG` + `INFO`; `Avisos` = `WARN`; `Erros` = `ERROR` + `FATAL` (premissa A2 da spec).
- **Resumo**: total, erros (`ERROR`+`FATAL`), avisos (`WARN`), evento mais recente e mais antigo (novo campo em `DiagnosticsSummary`; o cartão de Configurações ignora o novo campo).
- **Desempenho**: leitura dos arquivos JSONL em `Dispatchers.IO` (fonte limitada a 2 MiB por projeto); filtragem/ordenação em memória no repositório; paginação evita compor todos os itens na lista. Sem observação contínua nem verificação automática.
- **Justificativa**: Q4 e RF-001 a RF-005; padrão das telas de relatório (seções, folhas, chips com `HorizontalScrollHintBox`, `FormColumn`, `SubscreenTopBar`).
- **Alternativas**: lista única sem seções (rejeitada: tela longa); paginação por arquivo/offset no disco (rejeitada: arquivos linhas JSON podem ter linhas inválidas e cortar pelo meio; o volume já é limitado).

## D-11 — Ajuda contextual e manual

- **Decisão**: incluir no manual um capítulo de **Diagnóstico e suporte** com `<!-- help tela: settings/diagnostics -->` e seções com títulos/âncoras estáveis; atualizar o capítulo 29 (validação de backup e relatório de restauração), o índice e a matriz de cobertura. A tela usa `HelpTopBarAction` (resolve o capítulo pela rota) e botões de ajuda por seção via `LocalHelpNavigation`/`Destination.HelpTopic.routeFor(topicId, sectionId = ...)` quando a âncora existir no manifest.
- **Justificativa**: RF-020; o manual é a fonte do pacote de ajuda (`generateManualHelp`) e `verifyManualHelp`/`manualRoutes` falham se a rota nova ficar sem tópico.
- **Alternativas**: abrir só o capítulo inteiro (rejeitada: RF-020 pede abrir na seção correspondente quando houver âncora); texto de ajuda local fora do manual (rejeitado: duplicaria fonte).

## D-12 — Componentes e identidade visual

- **Decisão**: reutilizar `SubscreenTopBar`, `FormColumn` (largura de leitura, rolagem, insets), `AppActionButton`, `HelpTopBarAction`, `HorizontalScrollHintBox`, `MetricCard`/`Surface` e tokens do Material 3; nenhum componente novo em `core/ui`. Cores de estado sempre acompanhadas de rótulo textual; sem cores fixas novas.
- **Justificativa**: Constituição IV.5/IV.6/VII e padrão das Specs 025–032; evita regressão visual em outras telas.
- **Alternativas**: criar componentes compartilhados novos (risco de regressão fora do escopo); tela própria de Material3 sem o padrão (quebraria identidade visual).
