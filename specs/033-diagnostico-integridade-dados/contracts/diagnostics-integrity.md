# Contrato — Diagnóstico e verificação de integridade (Spec 033)

**Data**: 2026-12-20 | **Spec**: [spec.md](../spec.md) | **Plano**: [plan.md](../plan.md) | **Modelo**: [data-model.md](../data-model.md)

Comportamento obrigatório de diagnóstico visível e verificação de integridade. Nomes de tags/funções são sugestão de implementação.

## 1. Eventos e privacidade

- Novos eventos/campos: ver `data-model.md` §1. Formato JSONL v1, mesmo diretório e mesma rotação/retenção (4 arquivos, 512 KiB, 2 MiB, 14 dias).
- Todo evento novo passa por `DiagnosticsLogger`/`DiagnosticSanitizer`; campo rejeitado continua gerando `DIAGNOSTICS_FIELD_REJECTED`.
- Proibido em evento e em tela: nome de modelo/exemplar, valores de aquisição/avaliação, observações, fotos, caminho/URI, conteúdo de registro.
- Exportação (`DiagnosticsStore.exportTo`) permanece com o mesmo formato e inclui os eventos novos; listagem e exportação leem a mesma fonte.
- O último resultado de integridade/backup/restauração é derivado dos eventos válidos; sem evento correspondente, a seção mostra estado vazio.
- Backup e restauração não criam códigos novos de evento: reutilizam `BACKUP_STARTED`/`BACKUP_FAILED`, `RESTORE_STARTED`/`RESTORE_FAILED` e `OPERATION_FINISHED`/`OPERATION_FAILED`, acrescidos dos campos novos (`VALIDATION_CHECKS`, `ENTITY_COUNTS_BEFORE/AFTER`, `MODE`, `PRESERVED`, etc.). Apenas a integridade cria `INTEGRITY_CHECK_STARTED`/`FINISHED`/`FAILED`.

## 2. Repositório de diagnóstico (`DiagnosticsRepository`, aditivo)

| Operação | Contrato |
|---|---|
| `summary()` | Mantido; passa a preencher `newestTimestamp`, `errorCount` (`ERROR`+`FATAL`), `warningCount` (`WARN`). |
| `exportTo(output)` | Mantido sem mudança de formato privacidade. |
| `page(filter, offset, limit): DiagnosticsPage` | Eventos válidos ordenados por data decrescente (empate: ordem de leitura inversa), filtro por nível/período/categoria, `items: List<DiagnosticEventSummary>`, `totalFound`, `hasMore`. Executa em `Dispatchers.IO`. |
| `detail(eventId): DiagnosticEventDetail?` | Campos da allowlist sanitizados; nunca expõe dados fora do evento; `null` se não existir mais (ex.: expirou). |
| `latestIntegrity(): IntegrityLastRun?` | Último `INTEGRITY_CHECK_FINISHED`/`INTEGRITY_CHECK_FAILED` com `operation=integrity_check`; se houver `INTEGRITY_CHECK_STARTED` mais recente que o último fim, retorna estado `NOT_COMPLETED` com `interrupted = true`. |
| `latestBackup(): LastBackupState?` | Último evento de conclusão com `operation=backup` (`OPERATION_FINISHED` ou `BACKUP_FAILED`). |
| `latestRestore(): LastRestoreState?` | Último evento de conclusão com `operation=restore`; `RESTORE_STARTED` mais recente sem conclusão → `interrupted`. |

Período do filtro: `ALL`, `TODAY`, `LAST_7_DAYS`, `LAST_30_DAYS`, `CUSTOM(from, to)` (datas locais inclusivas). Nível: `ALL` (todos), `INFO` (`DEBUG`+`INFO`), `WARN`, `ERROR` (`ERROR`+`FATAL`). Categoria: `null` (todas) ou uma das 8 categorias existentes. Evento com timestamp ilegível é ignorado (já descartado por `decode`).

## 3. Verificação de integridade (`DatabaseIntegrityRepository.check()`)

- Executa em `Dispatchers.IO`, protegida por `Mutex` (um check por vez); lançar exceção ou cancelar devolve/propaga estado `NOT_COMPLETED` e registra `INTEGRITY_CHECK_FAILED` no chamador, sem crash.
- Verificações: `PRAGMA integrity_check` (resultado deve ser `ok`), `PRAGMA foreign_key_check` (contagem = 0), versão do esquema == `AppDatabase.VERSION` (5), todas as tabelas de `DatabaseSchema.TABLES` presentes, fotos ausentes/órfãs via `PhotoIntegrityRepository.audit()`.
- **Somente leitura**: nenhum `INSERT`/`UPDATE`/`DELETE`/`CREATE`/`DROP`/migração; nenhuma cópia do banco real.
- Classificação (Q3): `FAILED` = qualquer item obrigatório reprovado; `ATTENTION` = obrigatórios aprovados com fotos ausentes/órfãs > 0; `INTACT` = tudo aprovado e sem fotos ausentes/órfãs; `NOT_COMPLETED` = verificação obrigatória não concluída (o banco nunca é apresentado como íntegro).
- Ao fim de cada execução (sucesso, falha de consistência ou não concluída): registrar evento resumido (estado, contagem de problemas, violações, versão, fotos ausentes/órfãs, duração) via diagnóstico; duração em ms; `checkedAt` no evento é o timestamp.
- `AppNavHost`/tela: acionamento manual pelo botão "Verificar integridade do banco"; nunca automático ao abrir a tela ou o app; botão desabilitado/indicador enquanto executa; anúncio do resultado por região viva.

## 4. Tela própria "Diagnóstico e suporte" (`settings/diagnostics`)

```text
SubscreenTopBar(título "Diagnóstico e suporte", voltar, HelpTopBarAction)
FormColumn rolável (largura de leitura, insets, 16 dp laterais)
├── 1. Resumo do diagnóstico (expansível; aberto por padrão)
│      Total, Erros, Avisos, evento mais recente, evento mais antigo; vazio amigável
├── 2. Integridade do banco
│      Botão "Verificar integridade do banco" (≥ 48 dp) + indicador "Verificando…"
│      Último resultado: estado, data/hora, duração, quantidade de inconsistências
│      "Ver detalhes" → folha com itens, quantidade e descrição técnica
│      Ajuda da seção → manual (âncora de integridade)
├── 3. Eventos recentes
│      Filtros: nível (Todos/Informações/Avisos/Erros), período (Tudo/Hoje/Últimos 7 dias/
│      Últimos 30 dias/Personalizado), categoria; contagem "N eventos"
│      Lista paginada (100 por vez) mais recente → mais antiga; toque abre detalhes
│      Estado vazio amigável (sem eventos / nenhum para os filtros)
├── 4. Última operação de backup
│      Data, resultado (validado/inválido/falha), verificações e avisos; "Ver detalhes";
│      estado vazio quando não há evento
├── 5. Última restauração
│      Data, modo, resultado, versão do backup/esquema, contagens antes/depois,
│      fotos, avisos, preservação em falha; "Ver detalhes"; estado vazio
└── 6. Exportação de diagnóstico
       Botão "Exportar diagnóstico" (mesmo fluxo SAF e mesmas mensagens atuais)
```

- **Cartão em Configurações**: título "Diagnóstico e suporte"; mantém resumo e "Exportar diagnóstico"; ganha ação "Abrir" que navega para `settings/diagnostics`; alvo ≥ 48 dp; não perde nenhuma ação atual.
- **Eventos**: cada linha mostra data/hora, nível (rótulo textual), categoria, origem e descrição resumida (rótulo do código do evento). Detalhes: identificador, data/hora, nível, categoria, origem, mensagem técnica, tipo de exceção (se houver), campos permitidos com rótulo e valor. Não mostra stack (apenas na exportação).
- **Filtros**: aplicados ao confirmar período personalizado (diálogo com `De`/`Até` como nos relatórios); "Limpar" volta para Tudo; troca de filtro recomeça a paginação; quantidade encontrada é a do conjunto filtrado (não só a página visível).
- **Integridade**: ao tocar e concluir, resultado e último resultado são atualizados; botão não dispara duas vezes; se a tela fechar durante a execução, o evento/persistência resolve o estado na próxima abertura (não há verificação em segundo plano).
- **Tema/visual**: Material 3, claro/escuro, tokens; nenhuma cor fixa nova; estado indicado por texto + ícone (não só cor).
- **Acessibilidade**: títulos de seção com semântica de heading; botão "Verificar" com rótulo; região viva anuncia "Verificação concluída: …" com o estado; ícones decorativos sem descrição ou com descrição quando acionáveis; alvos ≥ 48 dp; folhas rolaveis e alcançáveis em fonte 200%.
- **Responsividade**: sem sobreposição, corte de texto importante, botão encoberto ou rolagem horizontal; tabela antes/depois e lista de eventos se adaptam em 360 dp/fonte ampliada (linhas em coluna quando apertado).
- **Ajuda**: `HelpTopBarAction` abre o capítulo de diagnóstico; botões de ajuda das seções abrem `HelpTopic` com `sectionId` correspondente quando a âncora existir.

## 5. Erros e mensagens (pt-BR em `strings.xml`)

| Situação | Mensagem/comportamento |
|---|---|
| Banco indisponível/erro ao verificar | "Não foi possível concluir a verificação. O banco pode estar indisponível. Tente novamente." + estado Não concluído |
| Verificação interrompida | Estado "Não concluído" na próxima abertura |
| Falha na exportação | Mensagens atuais preservadas (destino inválido, falha de gravação, arquivo vazio possível) |
| Evento não encontrado no detalhe | "Este evento não está mais disponível." e fecha a folha |
| Sem eventos | "Nenhum registro técnico" / "Nenhum evento para os filtros escolhidos." |
| Sem último backup/restauração/verificação | Texto vazio específico por seção, sem erro |

## 6. Tags de teste (proposta)

`diagnostics-card-open`, `diagnostics-section-summary`, `diagnostics-section-integrity`, `diagnostics-run-integrity`, `diagnostics-integrity-last`, `diagnostics-integrity-detail`, `diagnostics-section-events`, `diagnostics-filter-level-*`, `diagnostics-filter-period-*`, `diagnostics-filter-category`, `diagnostics-event-count`, `diagnostics-event-<eventId>`, `diagnostics-event-detail`, `diagnostics-load-more`, `diagnostics-section-last-backup`, `diagnostics-section-last-restore`, `diagnostics-export`, `diagnostics-empty-events`.

**Testes existentes preservados**: `SettingsDiagnosticsViewModelTest`, `SettingsDiagnosticsSafTest`, `DiagnosticsPrivacyDeviceTest`, `DiagnosticsExportDeviceTest`, `SettingsDiagnosticsWindowTest`, `DiagnosticsCrashDeviceTest`, `DiagnosticsApiLevelTest` — atualizados só para o que mudar de rótulo/rota, sem enfraquecer asserções.
