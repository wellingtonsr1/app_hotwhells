# Especificação: Diagnóstico local e integridade dos dados

**Feature Branch**: `033-diagnostico-integridade-dados`
**Data**: 2026-12-20
**Status**: Concluído — implementação verificada (build, testes e APKs) em 2026-12-20
**Input**: Ampliar diagnóstico no app, verificar integridade do banco sob demanda, validar backup antes de concluir e registrar relatório de restauração.

> **Entrega:** especificação, checklist de qualidade, clarificações registradas e implementação concluída e verificada. Banco permanece na versão 5 (sem migração); nenhuma dependência nova.

---

## Clarifications

### Session 2026-12-20

- Q: Onde a área de diagnóstico deve ficar? → A: Tela própria "Diagnóstico e suporte", aberta pelo cartão de Configurações; o cartão mantém resumo e atalho de exportação.
- Q: Onde guardar o resumo da verificação de integridade, o resultado do backup e o relatório da restauração? → A: Apenas como eventos no diagnóstico existente (JSONL), sem tabela nova e sem migração.
- Q: Quando o resultado da verificação de integridade deve ser "Atenção" em vez de "Falha"? → A: Falha para erro estrutural, chave estrangeira violada, estrutura obrigatória ausente ou versão incompatível; Atenção para banco íntegro com fotos ausentes ou órfãs.
- Q: Quais opções o filtro de período do diagnóstico deve oferecer? → A: Presets Tudo, Hoje, Últimos 7 dias e Últimos 30 dias, mais período personalizado com data inicial e final.
- Q: Qual profundidade usar para verificar as fotografias incluídas no backup? → A: Conferir presença, tamanho, hash e leitura dos arquivos listados no manifesto e o vínculo com `photo.path`, sem decodificar cada imagem.

---

## 1. Objetivo e escopo

Permitir que o usuário consulte os eventos técnicos, verifique a integridade do banco e confira a validação de backups e a restauração diretamente no aplicativo, sem depender de exportar arquivos.

O escopo é: diagnóstico visível, verificação de integridade sob demanda, validação do conteúdo de backups, relatório de restauração, preservação das funcionalidades atuais e atualização da documentação.

**Fora do escopo:** reparo automático do banco, exclusão automática de registros, sincronização em nuvem, envio automático de diagnósticos, telemetria externa, recuperação automática de dados corrompidos, mudança nas regras de negócio, refatorações fora do escopo, novas dependências.

---

## 2. Análise do que já existe (código atual)

| Recurso | Situação atual | Uso nesta Spec |
|---|---|---|
| Armazenamento de diagnóstico | `DiagnosticsStore`: arquivos JSONL privados com rotação, teto e retenção; nunca lê nem grava no banco Room | Mesma fonte para listagem, resumo e exportação (RF-004) |
| Modelo de evento | `DiagnosticEntry`: `eventId`, `timestamp`, `level`, `category`, `origin`, `event`, `correlationId`, `occurrenceId`, `fields` sanitizados, `exceptionType`, `message`, `stack` | Campos de RF-001/RF-002 |
| Níveis | `DiagnosticLevel`: `DEBUG`, `INFO`, `WARN`, `ERROR`, `FATAL` | Filtros de RF-003 (adaptar: ver A2) |
| Categorias | `APP`, `DATA`, `IMPORT`, `BACKUP`, `RECOGNITION`, `UI`, `SECURITY`, `DIAGNOSTICS` | Filtro de categoria |
| Origens | `APP`, `CORE_DATA`, `SETTINGS`, `IMPORT`, `BACKUP`, `RECOGNITION`, `CATALOG`, `UI` | Origem exibida no evento e nos detalhes |
| Privacidade | `DiagnosticSanitizer` e campos permitidos (`DiagnosticField`); exportação não inclui acervo | Preservar integralmente (RF-004, RF-022) |
| Tela atual | Seção **Diagnóstico** dentro de Configurações (`SettingsScreen.DiagnosticsSection`), sob o grupo "Ferramentas e suporte"; título atual: "Diagnóstico"; mostra contagem, data mais antiga e botão "Exportar diagnóstico" | Base para a área de diagnóstico (RF-017; ver D1) |
| Exportação | Gera arquivo JSON a partir do mesmo `DiagnosticsStore`, via seletor de arquivos do sistema | Preservar e manter a mesma fonte |
| Sessão e crash | `DiagnosticsSession` registra início/fim, encerramento anormal e motivo de saída; `CrashHandler` grava crash | Eventos existentes listados normalmente |
| Operações correlacionadas | `OperationTracker` e `OperationKind`: importação, backup, restauração, inspeção, exclusão total, salvamento de catálogo, reconhecimento | Reutilizar para registrar verificação de integridade e resultados de backup/restauração (RF-009, RF-012, RF-015, RF-016) |
| Backup | `FileBackupService.create`: ZIP com `data/diecast.db` (+ `-wal`), `images/`, `manifest.json` (formato, versão do esquema, app, data, contagens, `missing_images`, hash SHA-256 por arquivo) e exportação aberta CSV/JSON; snapshot consistente do banco antes de copiar | Base de RF-010 a RF-012 |
| Validação de backup | `validate()` já verifica manifesto, formato, versão do esquema, tamanho e hash de cada arquivo, presença das tabelas e contagens contra o banco incluído. Hoje é usada em `inspect()` e em `restore()`, **não** após `create()` | Aplicar também na conclusão da criação (RF-010) |
| Restauração | Modos `REPLACE` (substitui banco e fotos, com cópia de segurança e rollback) e `MERGE` (mantém os dois lados, remapeia chaves, não sobrescreve; registra resultado em `history_entry`). Confirmação de restauração/mesclagem já existe | Preservar proteções e usar como base do relatório (RF-013 a RF-016) |
| Resultado de restauração | Tela mostra `BackupSummary` (data, versão, contagem por entidade, fotos); não há contagem "antes", nem relatório persistido para consulta posterior | RF-013, RF-014, RF-016 |
| Banco de dados | Room, versão de esquema 5; 29 tabelas (catálogo, coleção, localização, financeiro, desejos, negociações, histórico, fotos, raridades, importação/reconhecimento); `PRAGMA integrity_check` / `foreign_key_check` não são usados hoje | Verificação somente leitura (RF-006 a RF-008); sem migração |
| Manual e ajuda | `docs/manual/MANUAL_USUARIO_COMPLETO.md`, ajuda contextual por tela (`HelpTopBarAction`) | Atualizar (RF-024) |
| Testes existentes | Testes de backup, de diagnóstico e `ResponsiveAccessibilityTest` | Ampliar, sem introduzir inconsistências no banco real |

---

## 3. Cenários de usuário

### US1 — Consultar eventos técnicos no app (Prioridade: P1)

Como usuário ou pessoa de suporte, quero ver os eventos técnicos e filtrá-los dentro do app para entender uma falha sem precisar exportar um arquivo.

**Teste independente**: abrir a área de diagnóstico, conferir o resumo, filtrar por nível, período (presets e personalizado) e categoria, abrir um evento e conferir os dados exibidos.

**Cenários de aceitação**:
1. **Dado** que existem eventos, **quando** abro o diagnóstico, **então** vejo o resumo (total, erros, avisos, data mais recente, data mais antiga) e a lista do mais recente para o mais antigo.
2. **Dado** que aplico um filtro de nível, categoria ou período, **então** a lista mostra só os eventos correspondentes e informa a quantidade encontrada.
3. **Dado** que toco em um evento, **então** vejo identificador, data e hora, categoria, origem, mensagem técnica e campos permitidos, sem dados da coleção.
4. **Dado** que não há eventos, **então** vejo um estado vazio amigável.
5. **Quando** exporto o diagnóstico, **então** o arquivo traz os mesmos eventos e respeita as regras de privacidade atuais.

### US2 — Verificar integridade do banco sob demanda (Prioridade: P2)

Como usuário, quero executar uma verificação de integridade do banco e ver o resultado para saber se os dados estão consistentes.

**Teste independente**: tocar em "Verificar integridade do banco" com dados válidos e, em teste isolado, com banco inconsistente.

**Cenários de aceitação**:
1. **Dado** um banco íntegro, **quando** executo a verificação, **então** o resultado é "Íntegro", com data, hora, duração e resultado de cada item.
2. **Dado** um banco com inconsistência, **quando** executo a verificação, **então** o resultado é "Falha" (ou "Atenção" quando for condição a avaliar), com a quantidade e a descrição dos problemas.
3. **Dado** que alguma verificação obrigatória não terminou, **então** o resultado é "Não concluído" e o banco não é apresentado como íntegro.
4. **Quando** a verificação termina, **então** os dados da coleção permanecem exatamente iguais e o resumo fica registrado no diagnóstico.
5. **Quando** reabro a área de diagnóstico, **então** vejo a data, o resultado e a quantidade de inconsistências da última verificação.

### US3 — Backup validado antes de concluir (Prioridade: P3)

Como usuário, quero que o app valide o backup gerado antes de dizer que ele foi concluído, para não guardar um arquivo incompleto como se fosse válido.

**Teste independente**: gerar um backup válido e conferir o resumo; em teste isolado, gerar backup com falha e conferir que o backup anterior é preservado.

**Cenários de aceitação**:
1. **Dado** um backup completo, **quando** a criação termina, **então** o resumo mostra esquema, integridade do banco, chaves estrangeiras, contagem de registros e fotografias, com resultado final "Backup validado".
2. **Dado** um backup com esquema incompatível, contagem divergente, arquivo obrigatório ausente ou falha na gravação, **então** a falha é informada, os dados originais ficam preservados e um backup válido anterior não é substituído.
3. **Dado** uma falha, **então** o evento é registrado no diagnóstico e arquivos temporários são tratados.

### US4 — Relatório da restauração (Prioridade: P4)

Como usuário, quero ver um relatório do que foi restaurado e comparar antes e depois, para conferir o resultado e, depois, consultar a última restauração.

**Teste independente**: restaurar um backup válido, conferir o relatório e a comparação; abrir a última restauração na área de diagnóstico.

**Cenários de aceitação**:
1. **Quando** a restauração termina com sucesso, **então** vejo data e hora, versão do backup, versão do esquema, quantidade restaurada por entidade, quantidade de fotografias, avisos e resultado final.
2. **Dado** o modo substituir, **então** a comparação antes/depois é presentada como substituição; **dado** o modo mesclar, **então** é apresentada como inclusão de registros, sem dizer que houve adição quando houve substituição.
3. **Dado** que a restauração falha ou é interrompida, **então** vejo que foi cancelada ou interrompida, se os dados anteriores foram preservados, e o fato fica registrado no diagnóstico; não aparece sucesso antes do fim real.
4. **Quando** abro a área de diagnóstico, **então** consulto a última restauração sem armazenamento redundante.

---

## 4. Requisitos funcionais

### Diagnóstico visível

- **FR-001**: A área de diagnóstico MUST listar os eventos técnicos no app, do mais recente para o mais antigo, com data e hora, nível de gravidade, categoria, origem e descrição resumida.
- **FR-002**: Tocar em um evento MUST mostrar seus detalhes: identificador, data e hora, categoria, origem, mensagem técnica e informações adicionais permitidas. MUST NOT exibir dados sensíveis da coleção.
- **FR-003**: MUST haver filtros por nível (todos, informações, avisos, erros), período e categoria, adaptados aos níveis e categorias existentes, com a quantidade de eventos encontrados. O filtro de período MUST oferecer Tudo, Hoje, Últimos 7 dias, Últimos 30 dias e período personalizado com data inicial e final.
- **FR-004**: A exportação existente MUST ser preservada, usa a mesma fonte da listagem e mantém as regras atuais de privacidade (sem valores de aquisição, observações pessoais, fotografias, dados identificáveis da coleção ou informações sensíveis desnecessárias).
- **FR-005**: MUST haver um resumo com quantidade total de eventos, quantidade de erros, quantidade de avisos, data do evento mais recente e data do evento mais antigo, além de estado vazio amigável quando não houver eventos.

### Integridade do banco

- **FR-006**: A ação "Verificar integridade do banco" MUST ser executada sob demanda e verificar: integridade estrutural do banco, consistência das chaves estrangeiras, compatibilidade da versão do esquema e existência das estruturas obrigatórias, respeitando a persistência existente. MUST consultar também a auditoria de fotos já existente para contar fotos ausentes e órfãs.
- **FR-007**: O resultado MUST ser consolidado em "Íntegro", "Atenção", "Falha" ou "Não concluído", com data e hora, duração, resultado de cada verificação, quantidade de inconsistências e descrição dos problemas. Critério: "Falha" = erro estrutural, chave estrangeira violada, estrutura obrigatória ausente ou versão do esquema incompatível; "Atenção" = banco estruturalmente íntegro com fotos ausentes ou órfãs; "Íntegro" = nenhuma inconsistência; "Não concluído" = verificação obrigatória não terminou. O banco MUST NOT ser apresentado como íntegro quando qualquer verificação obrigatória não tiver sido concluída.
- **FR-008**: Quando houver inconsistências, MUST ser possível consultar detalhes técnicos para suporte, sem valores pessoais ou financeiros. A verificação MUST ser somente de leitura e MUST NOT executar exclusão, correção, alteração de relacionamentos, reconstrução, migração corretiva ou restauração de backup.
- **FR-009**: O resultado resumido da última verificação MUST ser registrado no diagnóstico existente e a tela MUST mostrar data, resultado e quantidade de inconsistências, incluindo esse resultado na exportação. MUST NOT ser criada tabela nova nem migração para esse armazenamento.

### Validação de backups

- **FR-010**: Ao criar um backup, o conteúdo MUST ser validado antes de informar conclusão com sucesso: versão do formato, versão do esquema, estrutura obrigatória, quantidade de registros por entidade, integridade do banco incluído, consistência dos relacionamentos, presença dos arquivos obrigatórios e integridade das fotografias incluídas, quando aplicável. Para fotos, conferir presença, tamanho, hash e leitura dos arquivos listados no manifesto e o vínculo com `photo.path`, sem decodificar cada imagem.
- **FR-011**: As contagens do backup MUST ser comparadas com as quantidades esperadas na origem, para as entidades do esquema atual (modelos, exemplares, fabricantes, marcas, séries, categorias, localizações, lista de desejos, registros financeiros, fotografias e vínculos, entre outras). A comparação MUST usar um estado consistente dos dados.
- **FR-012**: Após a criação, MUST ser apresentado um resumo por verificação e o resultado final. O backup só pode ser apresentado como concluído e validado após a aprovação das verificações obrigatórias. Em falha: informar o problema, preservar os dados originais, não substituir backup válido por arquivo incompleto, tratar temporários e registrar o evento no diagnóstico.

### Relatório de restauração

- **FR-013**: As proteções atuais da restauração MUST ser preservadas. Após restauração bem-sucedida, MUST ser apresentado relatório com data e hora, versão do backup, versão do esquema, quantidade restaurada por entidade, quantidade de fotografias, avisos e resultado final.
- **FR-014**: Quando tecnicamente viável, o relatório MUST comparar estado anterior e estado restaurado por entidade, distinguindo substituição de dados e inclusão de registros conforme o comportamento real. MUST NOT afirmar inclusão quando a operação substituiu a base.
- **FR-015**: Em falha na restauração, MUST preservar as proteções atuais, informar se a operação foi cancelada ou interrompida e se os dados anteriores foram preservados, registrar o resultado no diagnóstico e não apresentar sucesso antes da conclusão efetiva.
- **FR-016**: O resultado da última restauração MUST poder ser consultado na área de diagnóstico, reutilizando o mecanismo de eventos para evitar armazenamento redundante. O resumo do último backup e o relatório da última restauração MUST usar o mesmo mecanismo de eventos, sem tabela nova nem migração.

### Tela, comportamento e qualidade

- **FR-017**: A área de diagnóstico MUST ser uma tela própria com o título "Diagnóstico e suporte", aberta a partir do cartão de Configurações. O cartão em Configurações MUST manter o resumo e o atalho de exportação existentes. A tela MUST ser organizada em seções: resumo, integridade do banco, eventos recentes, última operação de backup, última restauração e exportação de diagnóstico. MUST evitar tela excessivamente longa, usando navegação para detalhes, expansão de seções ou componentes equivalentes já adotados.
- **FR-018**: A interface MUST seguir o padrão visual existente: Material Design 3, tema claro e escuro, cores, tipografia, botões, ícones, cabeçalho e espaçamentos. Cores de sucesso, atenção e erro MUST ser usadas só para estados reais.
- **FR-019**: MUST funcionar em smartphones, tablets e diferentes resoluções, inclusive com fonte ampliada, sem sobreposição, texto importante truncado, botão encoberto, rolagem horizontal desnecessária ou espaçamento inconsistente. MUST identificar títulos como cabeçalhos acessíveis, fornecer descrição acessível para ícones, não depender só de cor, garantir área de toque adequada, permitir navegação por leitor de tela e anunciar a conclusão das verificações.
- **FR-020**: O manual do usuário MUST ser atualizado (consultar eventos, usar filtros, verificar integridade, interpretar resultados, validar backup, consultar relatório de restauração e exportar diagnóstico) e o botão de ajuda MUST abrir a seção correspondente.
- **FR-021**: Verificações MUST rodar fora da thread principal, com interface responsiva, indicador de processamento, bloqueio de acionamento simultâneo da mesma operação, sem verificação automática pesada na inicialização nem completa a cada abertura da tela, com liberação de recursos ao final e tratamento de interrupções. A listagem de eventos MUST usar carregamento eficiente para o volume existente.
- **FR-022**: As políticas atuais de privacidade MUST ser preservadas: não registrar nem exibir valores financeiros, observações pessoais, fotografias, conteúdo completo de registros da coleção ou dados desnecessários para suporte. Relatórios mostram informações técnicas e contagens.
- **FR-023**: Erros previstos (banco indisponível, falha na verificação, inconsistência de chave estrangeira, esquema incompatível, backup incompleto, divergência de contagens, fotografia ausente, falta de espaço, falha de leitura ou gravação, restauração interrompida, falha na exportação) MUST gerar mensagens claras em português do Brasil, sem encerrar o app inesperadamente.
- **FR-024**: A documentação técnica, de diagnóstico, de backup e restauração, de testes e o histórico de alterações MUST ser atualizados junto com o manual e a ajuda contextual.

---

## 5. Casos de borda e tratamento de erros

- Sem eventos: resumo zerado e estado vazio amigável; exportação informa que não há registros.
- Evento antigo removido pela retenção do diagnóstico: deixa de aparecer na lista e no resumo; o relatório da última operação mostra o estado vazio quando o evento correspondente não existe mais (A3).
- Banco indisponível ou fechado durante a verificação: resultado "Não concluído", com motivo, sem crash.
- Verificação interrompida pelo sistema: resultado "Não concluído"; nunca "Íntegro".
- Inconsistência de chave estrangeira ou estrutura obrigatória ausente: "Falha" com lista de problemas técnicos sem conteúdo pessoal.
- Banco estruturalmente íntegro, mas com fotos ausentes ou órfãs: "Atenção", com a contagem de cada caso e atalho para o que já existir (ex.: restauração de backup).
- Esquema incompatível no backup: backup recusado com mensagem clara; backup anterior preservado.
- Falta de espaço ou falha de gravação: operação falha de forma explícita; temporários removidos; diagnóstico registra o evento.
- Restauração cancelada antes de confirmar: nada é alterado.
- Restauração interrompida: proteções atuais de rollback continuam valendo; relatório indica interrupção e preservação dos dados anteriores.
- Fonte ampliada ou tablet: seções e botões continuam utilizáveis sem corte nem sobreposição.

---

## 6. Entidades e dados

Nenhuma tabela ou migração está prevista; o banco permanece na versão 5. Os dados novos reutilizam o diagnóstico (arquivos JSONL) e os eventos já existentes:

- **Evento de diagnóstico**: registro técnico já existente (data/hora, nível, categoria, origem, evento, campos permitidos, mensagem). Recebe novos tipos de evento apenas para verificação de integridade (`INTEGRITY_CHECK_STARTED`/`FINISHED`/`FAILED`); para backup e restauração, reutiliza os eventos existentes (`BACKUP_STARTED`/`BACKUP_FAILED`, `RESTORE_STARTED`/`RESTORE_FAILED`, `OPERATION_FINISHED`/`OPERATION_FAILED`) acrescidos dos campos novos de resultado, validação e relatório. Sem conteúdo do acervo.
- **Resumo do diagnóstico**: derivado dos eventos (total, erros, avisos, datas).
- **Resultado da verificação de integridade**: estado consolidado, itens verificados, inconsistências e data/hora.
- **Resumo de backup**: já existente (data, versão do esquema, contagem por entidade, fotos, ausentes); acrescido do resultado da validação por item.
- **Relatório de restauração**: data/hora, modo (substituir ou mesclar), versão do backup e do esquema, contagens antes e depois por entidade, fotos restauradas, avisos e resultado final.

A verificação de integridade reutiliza a auditoria de fotos existente apenas para leitura (contagem de ausentes e órfãs). As tabelas do esquema atual incluem: `manufacturer`, `brand`, `real_vehicle`, `color`, `car_model`, `series`, `variant`, `variant_secondary_color`, `exemplar`, `photo`, `location`, `movement`, `acquisition`, `valuation`, `collection`, `collection_item`, `wishlist_item`, `negotiation`, `negotiation_event`, `recognition_result`, `history_entry`, `app_setting`, `search_index`, `duplicate_offer`, `rarity_type`, `rarity_type_manufacturer`, `rarity_classification`, `rarity_source`, `rarity_classification_photo`.

---

## 7. Critérios de sucesso

- **SC-001**: O usuário consulta, filtra e abre os detalhes de um evento sem exportar arquivo, com a lista ordenada do mais recente para o mais antigo.
- **SC-002**: A verificação de integridade é executada sob demanda e devolve um dos quatro estados com data, duração e descrição, sem alterar nenhum dado da coleção.
- **SC-003**: O resultado da última verificação e as datas dos últimos eventos aparecem na área de diagnóstico e na exportação.
- **SC-004**: Nenhum backup é apresentado como concluído quando alguma verificação obrigatória falhar; o backup válido anterior permanece intacto.
- **SC-005**: Uma restauração bem-sucedida exibe o relatório com contagens e comparação antes/depois coerentes com o modo (substituir ou mesclar); uma falha nunca é apresentada como sucesso.
- **SC-006**: A exportação continua gerando um arquivo com os mesmos eventos da listagem e sem dados sensíveis da coleção.
- **SC-007**: Os testes unitários e instrumentados aplicáveis passam, incluindo os novos testes de diagnóstico, integridade, backup, restauração e interface, sem regressão.
- **SC-008**: As telas são validadas no emulador em tema claro e escuro, smartphone e tablet, fonte ampliada e leitor de tela, sem sobreposição nem corte de conteúdo.
- **SC-009**: Ações repetidas rapidamente ou simultâneas não executam a mesma verificação duas vezes ao mesmo tempo e a interface continua responsiva com indicador de processamento.

---

## 8. Impactos técnicos e proposta

> Nenhum item abaixo foi implementado. Itens que dependem de aprovação estão em D1–D3.

1. **Diagnóstico (arquivos JSONL)**: ampliar `DiagnosticEvent` com `INTEGRITY_CHECK_STARTED`/`FINISHED`/`FAILED` e `DiagnosticField` com os campos de resultado/validação/relatório; para backup e restauração, reutilizar os eventos existentes (`BACKUP_STARTED`/`BACKUP_FAILED`, `RESTORE_STARTED`/`RESTORE_FAILED`, `OPERATION_FINISHED`/`OPERATION_FAILED`) com os campos novos; a listagem usa `DiagnosticsStore.readValidEntries()`; a exportação continua no mesmo `DiagnosticsStore.exportTo()`. Sem alteração de esquema do banco (D2 aprovada). Impacto: aumentam os tipos de evento reconhecidos pelo decodificador; a compatibilidade com os eventos existentes é preservada.
2. **Verificação de integridade**: novo componente de leitura no módulo de dados (a definir no plano), executando a verificação estrutural, de chaves estrangeiras, de versão do esquema e de estruturas obrigatórias fora da thread principal, com proteção contra execução simultânea. Impacto: somente leitura; nenhuma migração, correção ou exclusão.
3. **Backup**: após gerar o pacote, reaplicar a validação existente (`validate`/`inspect`) sobre o arquivo produzido e comparar as contagens com o estado de origem antes de retornar sucesso; em falha, descartar o arquivo incompleto e preservar o anterior. Fotos são conferidas por presença, tamanho, hash e leitura, sem decodificação (D3 aprovada). Impacto: a criação passa a ter custo maior (revalidação), executada fora da thread principal; formato do backup v1 permanece compatível.
4. **Restauração**: ampliar o resultado de `restore` (substituir/mesclar) para carregar contagens antes/depois, modo, avisos e resultado; persistir o resumo como evento de diagnóstico, consultável na área de diagnóstico; exibir relatório na tela de backup/restauração. Impacto: nenhuma alteração nas garantias de rollback e confirmação já existentes.
5. **Interface**: criar a tela própria **Diagnóstico e suporte** (D1 aprovada), aberta pelo cartão de Configurações, com seções e navegação, reutilizando componentes visuais e de acessibilidade atuais; integrar relatório de restauração e resumo de backup. Impacto: Configurações mantém o cartão com resumo e atalho de exportação; Backup/restauração ganha ponto de entrada para o relatório, sem perder ações existentes.
6. **Dependências e arquitetura**: nenhuma dependência nova e nenhuma mudança de arquitetura prevista.
7. **Banco**: nenhuma migração prevista; a versão do esquema permanece 5.
8. **Testes e documentação**: ampliar testes unitários e instrumentados (incluindo `ResponsiveAccessibilityTest` e bancos de teste isolados, nunca o banco real), atualizar manual, ajuda contextual, documentação técnica/de diagnóstico/backup/restauração e histórico de alterações.

---

## 9. Decisões e aprovação

- **D1 — Local e título da área de diagnóstico. RESOLVIDA:** tela própria "Diagnóstico e suporte", com cabeçalho padrão, aberta a partir do cartão em Configurações, que mantém o resumo e a ação de exportação.
- **D2 — Onde guardar os resultados. RESOLVIDA:** registrar o resumo da verificação de integridade, o resultado de backup e o relatório de restauração apenas como eventos de diagnóstico (JSONL), sem nova tabela nem migração.
- **D3 — Profundidade da verificação de fotografias no backup. RESOLVIDA:** conferir presença, tamanho, hash e leitura dos arquivos listados no manifesto e o vínculo com `photo.path`, sem decodificar cada imagem.
- **D4 — Códigos de evento de backup e restauração. RESOLVIDA:** backup e restauração reutilizam os eventos existentes acrescidos dos campos novos; apenas a verificação de integridade cria códigos novos (`INTEGRITY_CHECK_STARTED`/`FINISHED`/`FAILED`).

### Premissas

- **A1**: O diagnóstico continua sendo a única fonte de eventos; a exportação mantém o formato e as regras de privacidade atuais.
- **A7**: O acesso à área de diagnóstico passa a ser pela tela própria "Diagnóstico e suporte", e o cartão em Configurações vira atalho, mantendo resumo e exportação.
- **A8**: O banco permanece na versão 5; verificações e relatórios ficam apenas nos arquivos de diagnóstico, sujeitos à retenção e ao teto já existentes.
- **A2**: Os filtros de nível "Todos / Informações / Avisos / Erros" cobrem os níveis existentes, agrupando `DEBUG` com informações e `FATAL` com erros; a documentação informa essa correspondência. O filtro de categoria usa as categorias efetivamente existentes.
- **A3**: Pela retenção atual, o histórico de eventos é limitado; a área de diagnóstico mostra o que existir, e a ausência do último evento mostra o estado vazio sem erro.
- **A4**: O backup mantém o formato v1 e a compatibilidade com backups anteriores já suportada.
- **A5**: Nenhuma alteração nas regras de negócio da coleção, na identidade visual, na Constituição ou nos requisitos aprovados.
- **A6**: As strings de interface permanecem em português do Brasil e os identificadores de código em inglês.

---

## 10. Testes obrigatórios

1. **Diagnóstico**: listagem, ordenação por data, filtros, detalhes, estado vazio, exportação e ausência de dados sensíveis.
2. **Integridade**: banco íntegro; banco com inconsistências em ambiente isolado; chaves estrangeiras inconsistentes; falha durante a verificação; cancelamento ou interrupção; preservação dos dados após a verificação.
3. **Backup**: backup válido; incompleto; divergência de contagens; esquema incompatível; arquivo obrigatório ausente; falha na gravação; falta de espaço; preservação do backup anterior.
4. **Restauração**: restauração válida; backup antigo compatível; backup inválido; relatório; comparação de contagens; falha durante a operação; preservação dos dados anteriores.
5. **Interface**: smartphone, tablet, tema claro, tema escuro, acessibilidade, fonte ampliada, consistência de paddings, navegação e ausência de sobreposição, incluindo o `ResponsiveAccessibilityTest` quando aplicável.
6. **Validação de ambiente**: compilar, rodar testes e validar visualmente no emulador em tema claro e escuro antes de considerar a implementação concluída.
