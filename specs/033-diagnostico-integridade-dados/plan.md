# Plano de Implementação: Diagnóstico local e integridade dos dados (Spec 033)

**Spec**: [spec.md](spec.md) | **Pesquisa**: [research.md](research.md) | **Modelo**: [data-model.md](data-model.md) | **Contratos**: [diagnostics-integrity.md](contracts/diagnostics-integrity.md), [backup-restore-reports.md](contracts/backup-restore-reports.md) | **Validação**: [quickstart.md](quickstart.md)

**Branch da feature**: `033-diagnostico-integridade-dados` (implementação no mesmo tronco das Specs 025–032, salvo orientação diferente)
**Arquitetura**: MVVM + Clean Architecture (`core:domain`, `core:data`, `app`)
**Decisões aprovadas**: D1 tela própria; D2 só eventos (JSONL), sem tabela nem migração; D3 fotos conferidas por presença/tamanho/hash/leitura

> **Estado:** somente planejamento. Nenhum código, teste, banco, dependência ou documentação do app foi alterado. A implementação só começa após aprovação do plano.

---

## Sumário

Ampliar o diagnóstico existente em uma tela própria **Diagnóstico e suporte** (eventos, filtros, detalhes, resumo, exportação), acrescentar verificação de integridade do banco sob demanda (somente leitura), validar o backup gerado antes de informar sucesso e mostrar um relatório de restauração com contagens antes/depois. Tudo reutiliza: diagnóstico JSONL (níveis, categorias, origens, sanitização, exportação), backup ZIP v1 com manifesto e `validate()` já existente, auditoria de fotos, `OperationTracker`, WorkManager/SAF e componentes visuais do projeto. **Sem dependências novas, sem mudança de banco, sem refatoração fora do escopo.**

---

## Technical Context

**Language/Version**: Kotlin 2.1.0, Android `minSdk 26`, `compileSdk/targetSdk 36`, JDK 17.
**Primary Dependencies**: Jetpack Compose + Material 3, Hilt, Lifecycle ViewModel Compose, Room (schema v5), WorkManager, `org.json`, navegação Compose (`AppNavHost`), `LocalWindowSizeClass`. **Nenhuma dependência nova.**
**Storage**: diagnóstico em arquivos JSONL (`DiagnosticsStore`: 4 arquivos, 512 KiB/arquivo, 2 MiB total, 14 dias); backup ZIP v1 (manifesto + banco + fotos + exportação aberta); banco Room v5 (29 tabelas). Sem migração; nenhum dado do acervo é escrito pelas verificações.
**Testing**: JUnit + Robolectric (`core:data`, `app`) com bancos isolados; testes de UI Compose em `androidTest` (incluindo `ResponsiveAccessibilityTest` e telas de Configurações/Backup); validação manual no emulador em tema claro/escuro, 360 dp, tablet e fonte ampliada.
**Target Platform**: Android — smartphones ≥ 360 dp, tablets e dobráveis; retrato e paisagem.
**Project Type**: Aplicativo móvel (Kotlin/Compose).
**Performance Goals**: verificação de integridade e validação de backup fora da thread principal, com indicador de progresso e bloqueio de acionamento duplo; nenhuma verificação automática na abertura do app ou da tela; listagem de eventos com paginação incremental sobre a fonte limitada a 2 MiB; leitura de eventos fora da thread principal.
**Constraints**: somente leitura na verificação (não excluir, corrigir, reconstruir, migrar nem restaurar); preservar exportação, privacidade (allowlist + sanitização), backup v1 e garantias atuais de restauração (validação prévia, confirmação explícita, cópia de segurança, rollback, fechar/reabrir banco); pt-BR; Material 3; alvos ≥ 48 dp; contraste AA; sem cores fixas novas; sem dependências novas; sem alterar a Constituição.
**Scale/Scope**: 1 tela nova + 1 rota; alterações em Configurações (cartão/atalho), Backup e restauração, `TransferWorker`/`TransferOutput`, 1 repositório novo, extensões aditivas em `FileBackupService`, `DiagnosticEvent`, `DiagnosticField`, `DiagnosticsRepository`, strings, testes e documentação.

---

## Constitution Check

| Princípio | Situação | Observação |
|---|---|---|
| I — Integridade dos dados (não negociável) | PASS | Verificação e auditoria são somente leitura. Backup só é dado como concluído após validação; em falha o backup válido anterior é preservado. Restauração mantém rollback e confirmação. |
| I.5 — Integridade referencial | PASS | `PRAGMA foreign_key_check` sob demanda e no backup/restauração; nenhum relacionamento é alterado. |
| I.6 / I.7 — Sem perda silenciosa | PASS | Nenhuma exclusão/correção automática; órfãos e fotos ausentes só são informados. |
| I.10 — Migrações não destrutivas | PASS | Nenhuma migração; versão do banco permanece 5. |
| II — Modularidade | PASS | Modelos/contratos em `core:domain`; leitura de banco e backup em `core:data`; UI em `app/feature`; sem dependência circular. |
| II.4 — Acesso a dados isolado | PASS | Acesso ao banco só em repositório/serviço de dados; SQL com textos fixos do próprio código; sem concatenação de entrada do usuário. |
| II.5 — Sem duplicação de regra | PASS | Lista de tabelas do esquema extraída para um único ponto, reutilizada pelo backup e pela verificação. |
| II.6 — Testável sem UI | PASS | Classificação do resultado de integridade e formatação de contagens em funções puras; repositórios testados com banco isolado. |
| III — Segurança/privacidade | PASS | Eventos usam apenas campos da allowlist e passam pelo sanitizador; tela não lê dados do acervo; nenhum valor, nota, foto ou registro é exibido/logado. |
| IV.1 — pt-BR | PASS | Textos em `strings.xml`; PT-BR em mensagens e documentos. |
| IV.4 — Feedback | PASS | Resultado, progresso e falhas com mensagens claras; anúncio por leitor de tela ao concluir. |
| IV.5 / IV.6 — Toque e acessibilidade | PASS | Seções com cabeçalho acessível, ícones descritos, estado nunca só por cor, alvos ≥ 48 dp, navegação por leitor de tela. |
| IV.7 — Perda de entrada | PASS | Filtros e seções são estado de apresentação salvo quando útil; nenhuma entrada do usuário é descartada. |
| V.1/V.4 — Testes verdes | PASS | Testes de unidade e UI ampliados; testes de backup/restauração existentes atualizados sem enfraquecer asserções. |
| V.10 / VII — Responsividade | PASS | Componentes e largura de leitura atuais; adaptação a classe de janela e fonte ampliada; sem corte/sobreposição. |
| Offline | PASS | Tudo local; sem rede, telemetria ou nuvem. |
| Restrições da Spec | PASS | Sem remoção de funcionalidade, sem regra de negócio nova, sem nova dependência, sem identidade visual nova. |

**Portão**: OK (sem violações). Reavaliado após o desenho: continua OK.

---

## Decisões técnicas (detalhe em research.md)

| ID | Decisão |
|---|---|
| D-01 | Tela própria `settings/diagnostics` ("Diagnóstico e suporte"); cartão em Configurações vira atalho, mantendo resumo e exportação. |
| D-02 | Novo `DatabaseIntegrityRepository` (interface em `core:domain`, impl em `core:data`) somente leitura; `PRAGMA integrity_check` e `foreign_key_check` na conexão do Room (aberta para escrita, sem escrever — mesmo motivo do FTS4 já documentado em `validate()`); classificação em função pura. |
| D-03 | Lista de tabelas esperadas extraída de `FileBackupService` para `DatabaseSchema` (sem duplicação). |
| D-04 | Resultados de integridade, backup e restauração registrados apenas como eventos de diagnóstico (JSONL) via `DiagnosticsLogger`, com campos novos da allowlist; sem tabela nem migração. |
| D-05 | `create()` grava em arquivo temporário no cache, valida com a mesma lógica de `inspect`/`validate`, confere contagens da origem e só então copia para o destino SAF; em falha apaga o temporário e não toca no destino. |
| D-06 | Validação estruturada (`BackupValidation` com itens) reutilizada por criação, inspeção e restauração; formato v1 inalterado. |
| D-07 | `restore()` devolve `RestoreReport` (resumo + contagens antes/depois + modo + avisos + resultado); `REPLACE` usa contagens validadas do pacote como "depois"; `MERGE` lê "depois" do banco atual na mesma transação e conta inclusões. |
| D-08 | Relatório da restauração e resultado do backup viajam pelo WorkManager em primitivos (`TransferOutput`) e ficam registrados no diagnóstico para consulta posterior. |
| D-09 | Eventos novos apenas para integridade: `INTEGRITY_CHECK_STARTED/FINISHED/FAILED`; backup e restauração reutilizam eventos existentes (`BACKUP_STARTED`/`BACKUP_FAILED`, `RESTORE_STARTED`/`RESTORE_FAILED`, `OPERATION_FINISHED`/`OPERATION_FAILED`) com campos novos (estado, contagens, violações, versões, checks, modo, preservado); códigos de entidade em texto estruturado validado pela allowlist. |
| D-10 | Tela usa `LazyColumn` com seções expansíveis e folhas de detalhe; listagem pagina em blocos (100) a partir da mesma `DiagnosticsStore`; filtros de nível, período (presets + personalizado) e categoria. |
| D-11 | Ajuda contextual: capítulo novo no manual com `tela: settings/diagnostics` e seções com âncoras; botões de ajuda por seção abrem `HelpTopic` com `sectionId`; `HelpTopBarAction` resolve a rota. |
| D-12 | Sem novas dependências e sem novos componentes globais em `core/ui`; reutilizar `SubscreenTopBar`, `FormColumn`, `AppActionButton`, `HelpTopBarAction`, `HorizontalScrollHintBox`, `MetricCard`/`Surface` do tema. |

---

## Project Structure

### Documentação da feature

```text
specs/033-diagnostico-integridade-dados/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── contracts/
│   ├── diagnostics-integrity.md
│   └── backup-restore-reports.md
├── quickstart.md
├── checklists/requirements.md
└── tasks.md                    # criado por /speckit-tasks
```

### Código (caminhos reais)

```text
core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── backup/BackupService.kt                  # BackupValidation, BackupValidationItem, RestoreReport, create/restore
├── model/DatabaseIntegrity.kt               # resultado, itens, estado e classificação pura
└── repository/DatabaseIntegrityRepository.kt

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── db/DatabaseSchema.kt                     # lista única de tabelas esperadas (compartilhada)
├── diagnostics/
│   ├── DiagnosticEvent.kt                   # novos códigos de evento (aditivo)
│   ├── DiagnosticField.kt                   # novos campos da allowlist (aditivo)
│   ├── DiagnosticsModels.kt                 # resumo com erros/avisos/mais recente; página/exibição
│   ├── DiagnosticsRepository.kt             # listar/filtrar/detalhar/últimos resultados
│   └── DiagnosticsLogger.kt                 # mapeamento de categoria dos novos eventos
├── storage/
│   ├── DatabaseIntegrityRepositoryImpl.kt   # PRAGMA + estruturas + versão + fotos
│   ├── FileBackupService.kt                 # validação estruturada, validação na criação, relatório de restauração
│   └── PhotoIntegrityRepositoryImpl.kt      # reutilizado sem alteração
└── di/DatabaseModule.kt                     # binding do novo repositório

app/src/main/java/br/com/diecastcollector/
├── diagnostic/DiagnosticsOperations.kt      # OperationKind.INTEGRITY (se aplicável)
├── feature/settings/
│   ├── DiagnosticsScreen.kt                 # tela própria + folhas de detalhe
│   ├── DiagnosticsViewModel.kt              # estado, filtros, paginação, verificação, exportação
│   ├── DiagnosticsUiState.kt                # ampliado (resumo/exportação atuais preservados)
│   ├── SettingsScreen.kt                    # cartão/atalho "Diagnóstico e suporte"
│   └── SettingsViewModel.kt                 # mantém resumo e exportação do cartão
├── feature/transfer/
│   ├── BackupScreen.kt                      # resumo de validação + relatório de restauração
│   ├── BackupViewModel.kt                   # novos estados (validação, relatório antes/depois)
│   ├── TransferOutput.kt                    # primitivos de validação/relatório
│   └── TransferWorker.kt                    # registro dos resultados no diagnóstico
├── navigation/AppNavHost.kt                 # Destination.Diagnostics + ajuda por seção
└── res/values/strings.xml                   # textos pt-BR novos (sem remover os atuais)

app/src/test/java/br/com/diecastcollector/
├── diagnostic/DiagnosticsOperationCorrelationTest.kt   # ampliado
├── feature/settings/DiagnosticsViewModelTest.kt        # criado/ampliado
└── feature/transfer/TransferOutputTest.kt              # ampliado

core/data/src/test/kotlin/br/com/diecastcollector/data/
├── storage/BackupServiceTest.kt             # ampliado (validação, contagens, fotos, relatório)
├── storage/DatabaseIntegrityTest.kt         # novo (bancos isolados)
└── diagnostics/                             # testes existentes ampliados (eventos/filtros/detalhe)

app/src/androidTest/java/br/com/diecastcollector/
├── feature/settings/DiagnosticsScreenTest.kt           # novo (UI/filtros/detalhe/vazio/responsivo)
├── feature/transfer/BackupScreenTest.kt                # ampliado (validação e relatório)
├── ResponsiveAccessibilityTest.kt                      # ampliado para a nova tela
└── diagnostic/                                         # testes de privacidade/exportação existentes ampliados

docs/manual/
├── MANUAL_USUARIO_COMPLETO.md               # capítulo de diagnóstico (tela: settings/diagnostics) e capítulo 29
├── INDICE_FUNCIONALIDADES.md                # nova rota/tela
├── MATRIZ_COBERTURA.md                      # cobertura das seções
└── LIMITACOES_DOCUMENTACAO.md               # se aplicável
docs/alterar.txt ou histórico do manual      # registro da mudança
```

**Structure Decision**: manter a organização atual por camadas; a verificação de integridade é um repositório de domínio/dados (como `PhotoIntegrityRepository`); a UI fica em `app/feature/settings` junto das demais telas de Configurações; nenhum módulo novo.

---

## Estratégia de implementação (ordem sugerida para `/speckit-tasks`)

1. **Domínio e classificação (sem UI/banco)**: modelos de integridade e validação; função pura de classificação (Íntegro/Atenção/Falha/Não concluído) com regras de Q3 e **FR-007**; testes de unidade da matriz de decisão.
2. **Esquema compartilhado + verificação de integridade**: `DatabaseSchema` reutilizado pelo backup; `DatabaseIntegrityRepositoryImpl` (integridade, chave estrangeira, versão 5, estruturas obrigatórias, auditoria de fotos) com exclusão mútua; DI; testes Robolectric com bancos temporários íntegros e inconsistentes (nunca o banco real).
3. **Diagnóstico: eventos, campos, filtros e últimos resultados**: eventos/campos aditivos; categoria no logger; `DiagnosticsRepository` com resumo ampliado (total, erros, avisos, mais recente/mais antigo), listagem paginada/ordenada com filtros, detalhe por id e leitura do último resultado de integridade/backup/restauração; exportação inalterada e da mesma fonte; testes de ordenação, filtros, privacidade e estado vazio.
4. **Registro da verificação**: registrar resultado resumido no diagnóstico ao concluir/iniciar/falhar (FR-009), garantindo que interrupção apareça como "Não concluído" na próxima abertura.
5. **Validação do backup na criação**: fluxo temporário → validação estruturada (formato, esquema, estrutura, banco, chaves, contagens da origem, fotos) → cópia para o destino; falha apaga temporário, preserva o anterior e registra evento; `BackupSummary` leva o resultado da validação; testes de backup válido, contagem divergente, esquema incompatível, arquivo ausente, foto corrompida/ausente e falha de escrita/espaço.
6. **Relatório de restauração**: contagens antes/depois por entidade, modo, fotos, avisos e resultado; registros de sucesso, cancelamento e falha; `TransferOutput` e `BackupViewModel` com o relatório; testes de `REPLACE` e `MERGE`, backup antigo compatível e falha preservando dados.
7. **Tela Diagnóstico e suporte + cartão em Configurações**: rota, tela com seis seções expansíveis, resumo, filtros (nível/período/categoria com contagem), lista com paginação, folha de detalhe, ação de verificar integridade com progresso/bloqueio e resultado por item, última verificação, última operação de backup, última restauração, exportação; cartão em Configurações com atalho; strings pt-BR; testes de ViewModel e de UI.
8. **Tela de Backup e restauração**: exibir validação por item e resultado final após criar; exibir relatório e comparação antes/depois após restaurar (rótulos distintos para substituir e mesclar); mensagens de cancelamento/interrupção e preservação; testes de UI.
9. **Ajuda e documentação**: capítulo de diagnóstico no manual com seções/âncoras, `tela: settings/diagnostics`; atualizar capítulo 29 (validação/relatório), índice, matriz e histórico; botões de ajuda por seção; validar com `verifyManualHelp`/`manualRoutes`.
10. **Qualidade e validação final**: testes de acessibilidade/responsividade, emulator em tema claro/escuro, 360 dp/tablet/fonte ampliada, regressão de diagnóstico/backup/restauração e build final.

---

## Riscos e mitigação

| Risco | Mitigação |
|---|---|
| Retenção de 14 dias/2 MiB remover o evento do último resultado | A tela mostra estado vazio amigável quando não há evento; a retenção atual é preservada (sem nova tabela, decisão D2). |
| `integrity_check` em FTS4 falhar em conexão somente leitura | Executar na conexão do Room (aberta para escrita), **sem nenhuma escrita**; mesmo padrão já usado em `validate()`. |
| Verificação pesada travar a interface ou rodar junto com escrita | Executar em `Dispatchers.IO` com exclusão mútua, indicador de progresso e bloqueio do botão; sem execução automática. |
| Evento rejeitado pelo sanitizador (contagens/checks novos) | Campos construídos por código com chaves fixas e inteiros não negativos; validar cada formato em teste do sanitizador; restringir tamanho ao campo. |
| Backup grande exigir espaço em cache | Temporário no cache apagado em `finally`; falha de espaço vira `WRITE_FAILED` com mensagem clara; nenhum dado do usuário é alterado. |
| Falha na cópia final para o destino SAF | Destino só é aberto depois da validação; falha é informada e registrada; limite do SAF (não há troca atômica de arquivo) fica documentado; backup anterior não é substituído quando a validação falha (RF-012). |
| Restauração `REPLACE` fecha o Room e impede ler "depois" | Contagens "depois" vêm do pacote validado; "antes" é lido antes de fechar o banco. |
| Cancelamento/interrupção no meio da restauração | Rollback atual continua valendo; cancelamento explícito registra `status=cancelled` e preservação; se o processo morrer, o último evento é "iniciada" e a tela informa que não foi possível confirmar a preservação. |
| Testes existentes de backup quebrados pela mudança de retorno de `restore()` | Atualizar chamadas e asserções para o relatório preservando todas as verificações atuais; não enfraquecer garantias. |
| Cobertura do manual falhar para rota nova | Documentar o capítulo com `tela: settings/diagnostics` e rodar as tarefas de verificação do manual antes de concluir. |

---

## Complexity Tracking

Sem violações à Constituição. Nenhuma complexidade adicional decorre deste plano: um repositório novo, uma tela nova e extensões aditivas em estruturas existentes.
