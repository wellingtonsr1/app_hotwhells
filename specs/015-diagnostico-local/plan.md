# Implementation Plan: Diagnóstico local estruturado, correlacionado e exportável

**Branch**: `main` (feature `015-diagnostico-local`) | **Date**: 2026-12-05 |
**Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/015-diagnostico-local/spec.md`, com as duas
clarificações de 2026-12-05 (AF-14 da auditoria não é correlação; diagnóstico em arquivos, não
no Room) e as decisões D-01–D-25.

**Artefatos desta fase**: [research.md](./research.md) · [data-model.md](./data-model.md) ·
[contracts/diagnostics-log.md](./contracts/diagnostics-log.md) ·
[contracts/diagnostics-storage.md](./contracts/diagnostics-storage.md) ·
[contracts/diagnostics-export.md](./contracts/diagnostics-export.md) ·
[contracts/crash-handler.md](./contracts/crash-handler.md) · [quickstart.md](./quickstart.md)

---

## Summary

Substituir o `AppLogger` morto e o `slf4j-api` sem binding por um diagnóstico local real:
eventos JSON Lines com nível, timestamp UTC, categoria, origem, código estável, `eventId`,
`correlationId` e `occurrenceId`; handler global instalado em `DiecastApp` que registra a falha
fatal e **delega ao handler padrão**, sem tentar manter o app vivo; correlação por operação
propagada em corrotinas; armazenamento em `filesDir/diagnostics` com 512 KB por arquivo, teto de
2 MB, retenção de 14 dias e leitura tolerante a linha truncada; exportação por SAF em `.jsonl`,
com metadados e sem banco, fotos, preço, nota ou credencial. Nenhuma dependência nova, nenhuma
permissão nova, nenhuma migração, nenhuma rota nova.

Abordagem em uma frase: **um catálogo fechado de eventos e uma allowlist de campos impedem que
dado sensível chegue à API; a escrita normal é assíncrona e limitada, a escrita de crash é
síncrona e única; a correlação viaja no `CoroutineContext`; e o arquivo privado, rotativo e
fora do backup é exportado por ação explícita do usuário pelo seletor de documentos**.

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM target 17; AGP 8.9.2; Kotlin Coroutines 1.9.0.

**Primary Dependencies**: **nenhuma nova**. Serialização com `org.json` (API do Android já
disponível em `:core:data`), IDs com `java.util.UUID`, tempo com `java.time` (API 26+), I/O com
`java.io` e corrotinas já presentes, exportação com `androidx.activity.result.contract.ActivityResultContracts.CreateDocument`
e `ContentResolver` já usados no app. `org.slf4j:slf4j-api:2.0.7` é **removido** de
`core/data/build.gradle.kts` e `gradle/libs.versions.toml` não muda.

**Storage**: arquivos JSONL em `filesDir/diagnostics/` (diretório privado do app), fora do Room.
Rotação 512 KB × 4 arquivos, teto 2 MB, retenção 14 dias. Nenhuma tabela, coluna, migração ou
mudança no esquema v4. `backup_rules.xml` e `data_extraction_rules.xml` passam a excluir
`diagnostics`; o pacote de backup manual continua com banco, fotos, JSON e CSV, sem mudança de
formato.

**Testing**:
- `:core:data:testDebugUnitTest` — `DiagnosticsLoggerTest`, `DiagnosticsSanitizerTest`,
  `DiagnosticsCorrelationTest`, `DiagnosticsStorageTest`, `DiagnosticsExportTest`,
  `DiagnosticsCodecTest` (RT-01, RT-02, RT-04, RT-05, RT-06).
- `:app:testDebugUnitTest` — `CrashHandlerTest` (com delegado falso),
  `SettingsDiagnosticsViewModelTest`, `SessionRecoveryTest`, teste de regressão de Ajustes e
  remoção do SLF4J (RT-03 em unidade).
- `:app:connectedDebugAndroidTest` — `DiagnosticsCrashDeviceTest` (RT-03 instrumentado),
  `DiagnosticsExportDeviceTest` (RT-05 com SAF real), `DiagnosticsPrivacyDeviceTest` (RT-04 em
  execução real), `SettingsDiagnosticsWindowTest` (V.10: 360/700/1000 dp e fonte 200%),
  `DiagnosticsApiLevelTest` (API 26 e 36), `MultiWindowTest`/responsividade de Ajustes (regressão).
- `:app:lintDebug` — sem aviso novo e sem supressão adicionada.

**Target Platform**: Android 8.0+ (API 26, `minSdk` 26), `compileSdk`/`targetSdk` 36; smartphone,
tablet e dobrável; retrato e paisagem; offline por construção (sem permissão de INTERNET).

**Project Type**: aplicativo Android nativo multi-módulo (`app`, `core:domain`, `core:data`,
`core:ui`, `benchmark`).

**Performance Goals**: custo por evento fora da thread principal e medido (NFR-3001); acréscimo
de abertura ≤ **50 ms** (NFR-3002); diretório ≤ **2 MB** após 100.000 eventos (NFR-3003/SC-3006);
exportação de 2 MB ≤ **3 s** (NFR-3010/SC-3011). Metas a medir e registrar; não são garantias
até a medição (V.8/V.9).

**Constraints**: 0 dependências novas (1 removida), 0 permissões novas, 0 chamadas de rede,
0 mudanças de esquema/migração/`applicationId`/identidade visual, 0 rotas novas, 0 alteração no
formato do pacote de backup, 0 dados da coleção no log, comportamento fatal do Android preservado,
nenhum teste removido/ignorado/afrouxado (V.4), nenhuma supressão de lint (III.11).

**Scale/Scope**: 1 pacote novo em `:core:data` (`diagnostics`, ~8 arquivos), 1 remoção
(`AppLogger` + dependência), 1 integração em `DiecastApp`, 1 cartão + 1 ação em Ajustes,
2 XMLs de backup alterados, ~8 classes de teste unitário, 4 instrumentados, 4 documentos
atualizados. Catálogo inicial: ~20 códigos de evento e ~20 campos permitidos (ver
`data-model.md`).

**NEEDS CLARIFICATION**: nenhum. As duas dúvidas de escopo foram respondidas em §Clarifications
da spec; os pontos de engenharia restantes são decisões R-01–R-15 de `research.md`.

---

## Constitution Check

*GATE: verificado antes da fase 0 e reavaliado depois do desenho (fase 1).*

| Artigo / princípio | Exigência | Como o plano atende | Situação |
|---|---|---|---|
| **I.6 / I.9 / I.10** | Nada é perdido em silêncio; desconhecido é explícito; migração não destrutiva | O log é dado técnico separado; nenhuma migração; banco e fotos intocados; falha de log não afeta negócio | PASSA |
| **II.1–II.6** | Fronteiras de módulo, regra em um ponto, sem abstração desnecessária | Log/catálogo/política/armazenamento em `:core:data`; inicialização e UI em `:app`; sem dependência circular; uma API de logger | PASSA |
| **III.7 / III.8 / III.10 / III.11** | Controle de dados, nenhum segredo em erro, dependências verificadas, nenhum controle desabilitado | Allowlist na origem; sanitização; `slf4j-api` removida (R.5); nenhum teste ou lint afrouxado | PASSA |
| **IV.1 / IV.4 / IV.6 / IV.7** | pt-BR, feedback explícito, acessibilidade, estado preservado | Mensagens em pt-BR; sucesso/falha de exportação; cartão acessível; exportação não duplica na recriação | PASSA |
| **V.1 / V.2 / V.4** | Prova por teste, pirâmide, sem afrouxar | RT-01–RT-06 unitários + instrumentados + regressão; testes escritos antes | PASSA |
| **V.6 / V.7** | Erro tipado e log estruturado sem dado sensível | Códigos estáveis, `DiagnosticEvent`, nível/timestamp/correlação, política de campos | PASSA (é o objeto da feature) |
| **V.8 / V.9** | Medição registrada, metas provisórias | Metas 50 ms/3 s/2 MB marcadas como provisórias; evidência em `docs/validacao.md` | PASSA com pendência de medição |
| **V.10** | Classes de janela e regressão | Teste do cartão em compacta/média/expandida e fonte 200% | PASSA |
| **VI.1 / VI.7 / VI.10** | Autossuficiência, exportação íntegra, offline | 100% local, sem rede/SDK; exportação por arquivo; funciona offline | PASSA |
| **VII.2 / VII.5 / VII.14** | Sem corte/sobreposição, conteúdo acessível, regressão | `FormColumn` existente; alvo 48 dp; semântica; teste de regressão de Ajustes | PASSA |
| **R.4 / R.5 / R.13 / R.14 / R.16** | Decisão tecnológica, dependência registrada, tamanho/startup, stack fixada | Zero dependência nova; uma removida; sem JNI/stack nativa; impacto medido | PASSA |
| **G1–G5** | Governança e decisões registradas | Decisões D-01–D-25 e R-01–R-15; qualquer mudança de escopo exige emenda | PASSA |

**Reavaliação pós-desenho (fase 1)**: o desenho não introduziu tabela, migração, permissão,
dependência, rota ou chamada de rede. O único ponto que toca arquivos existentes é a exclusão de
`diagnostics` nos dois XMLs de backup — mudança de **conteúdo do backup**, não de formato, e
exigida por V.7 (log não deve ir para a nuvem). Permanece **PASSA**. Não há violação a
justificar em Complexity Tracking.

---

## Project Structure

### Documentation (this feature)

```text
specs/015-diagnostico-local/
├── plan.md                        # Este arquivo
├── spec.md                        # Especificação aprovada para revisão
├── research.md                    # Fase 0: decisões R-01–R-15
├── data-model.md                  # Fase 1: entidades, schema JSONL, catálogo, política de campos
├── quickstart.md                  # Fase 1: roteiro de validação
├── contracts/
│   ├── diagnostics-log.md         # API do logger, níveis, categorias, eventos, campos
│   ├── diagnostics-storage.md     # Arquivos, rotação, retenção, leitura e falhas
│   ├── diagnostics-export.md      # Formato .jsonl, SAF, política e erros
│   └── crash-handler.md           # Instalação, delegação, escrita síncrona e limitações
├── checklists/
│   └── requirements.md            # Checklist de qualidade da spec
└── tasks.md                       # Fase 2 (/speckit-tasks)
```

### Source Code (repository root)

```text
core/data/src/main/kotlin/br/com/diecastcollector/data/
├── diagnostics/
│   ├── DiagnosticLevel.kt          # DEBUG, INFO, WARN, ERROR, FATAL
│   ├── DiagnosticCategory.kt       # APP, DATA, IMPORT, BACKUP, RECOGNITION, UI, SECURITY, DIAGNOSTICS
│   ├── DiagnosticEvent.kt          # catálogo fechado de códigos estáveis
│   ├── DiagnosticField.kt          # allowlist tipada + limites de tamanho
│   ├── DiagnosticEntry.kt          # modelo imutável do evento
│   ├── DiagnosticSanitizer.kt      # redação de valor/segredo, truncamento, stack
│   ├── DiagnosticCodec.kt          # JSONL encode/decode + validação na leitura
│   ├── DiagnosticsLogger.kt        # API pública + fila limitada + escrita normal
│   ├── DiagnosticsStore.kt         # arquivos, rotação, retenção, summary, exportação
│   ├── DiagnosticsCorrelation.kt   # CorrelationId, escopo em CoroutineContext, ocorrência
│   ├── CrashReportWriter.kt        # escrita síncrona única do FATAL + delegação
│   └── DiagnosticsRepository.kt    # interface/impl para a UI (summary + exportTo)
└── logging/AppLogger.kt            # REMOVIDO

core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/
├── DiagnosticsLoggerTest.kt
├── DiagnosticsSanitizerTest.kt
├── DiagnosticsCodecTest.kt
├── DiagnosticsCorrelationTest.kt
├── DiagnosticsStorageTest.kt
└── DiagnosticsExportTest.kt

app/src/main/java/br/com/diecastcollector/
├── DiecastApp.kt                   # instala handler, APP_START, retenção, recuperação
├── diagnostic/CrashHandler.kt      # ponte Android do CrashReportWriter
├── di/DiagnosticsModule.kt         # bind do repositório e do logger (se necessário)
├── feature/settings/SettingsScreen.kt      # cartão "Diagnóstico" + CreateDocument
├── feature/settings/SettingsViewModel.kt   # summary e estado da exportação
└── feature/… (ViewModels de importação, backup, restauração, exclusão, cadastro) # correlação

app/src/main/res/xml/
├── backup_rules.xml                # <exclude domain="file" path="diagnostics" />
└── data_extraction_rules.xml       # idem em cloud-backup e device-transfer

app/src/test/java/br/com/diecastcollector/
├── diagnostic/CrashHandlerTest.kt
├── diagnostic/SessionRecoveryTest.kt
├── diagnostic/BackupExclusionTest.kt
└── feature/settings/SettingsDiagnosticsViewModelTest.kt

app/src/androidTest/java/br/com/diecastcollector/diagnostic/
├── DiagnosticsCrashDeviceTest.kt
├── DiagnosticsExportDeviceTest.kt
├── DiagnosticsPrivacyDeviceTest.kt
└── DiagnosticsApiLevelTest.kt

app/src/androidTest/java/br/com/diecastcollector/feature/settings/
└── SettingsDiagnosticsWindowTest.kt
```

**Estrutura**: projeto existente; nenhum módulo novo, nenhuma mudança de `settings.gradle.kts`.

---

## Phase 0 — Research (resumo; detalhe em `research.md`)

| ID | Decisão | Alternativas rejeitadas |
|---|---|---|
| R-01 | JSONL em `filesDir/diagnostics/`, sem Room | Tabela Room (arrisca o banco da coleção, exige migração); `cacheDir` (pode ser limpo) |
| R-02 | `org.json` da plataforma para serializar | Gson/Moshi/kotlinx-serialization (dependência nova sem necessidade); montar JSON à mão (escape frágil) |
| R-03 | Fila `Channel(256)` + consumidor único em `Dispatchers.IO`; `trySend` | Escrita síncrona em toda chamada (bloqueia UI); `GlobalScope` sem supervisão |
| R-04 | Handler com delegado anterior, gravação síncrona única | Manter app vivo (viola RF-02); fila assíncrona (perde o registro na morte) |
| R-05 | `APP_START`/`APP_STOP` + `ApplicationExitInfo` (API 30+) | Capturar ANR em tempo real (não há API pública); serviço externo (viola offline) |
| R-06 | `CorrelationId` + `CoroutineContext.Element` + `ThreadLocal` de apoio para o crash | `ThreadLocal` sozinho (perde em corrotina); id global único (mistura operações) |
| R-07 | Catálogo fechado + allowlist + sanitização na origem | Mapa livre com limpeza na exportação (sempre esquece um caminho) |
| R-08 | 512 KB × 4, teto 2 MB, retenção 14 dias | Arquivo único (cresce); teto por número de eventos (tamanho imprevisível) |
| R-09 | SAF `CreateDocument` direto, sem temporário | `ACTION_SEND` + `FileProvider` (novo path, temporário residual) |
| R-10 | Cartão em Ajustes, sem rota | Tela nova de logs (escopo e superfície maiores) |
| R-11 | Repositório em `:core:data`; ponte/UI em `:app` | Logger em `:core:ui` (camada errada); regra na UI |
| R-12 | Remover `AppLogger` e `slf4j-api` | Manter código morto (R.5, S-02) |
| R-13 | Teste de crash com delegado falso; processo real manual | Matar o processo de instrumentação (inviabiliza a suíte) |
| R-14 | Excluir `diagnostics` dos dois XMLs de backup | Deixar o log ir para a nuvem (V.7/AF-05) |
| R-15 | Metas provisórias medidas no `hw_test` (API 36) e API 26 | Declarar desempenho sem medição (V.8) |

## Phase 1 — Design & Contracts (resumo)

1. **Modelo**: `DiagnosticEntry`, `DiagnosticLevel`, `DiagnosticCategory`, `DiagnosticEvent`,
   `DiagnosticField`, `CorrelationId`, `DiagnosticsSummary`; schema JSONL v1; inventário de
   campos com permitidos, mascarados e proibidos (`data-model.md`).
2. **Contratos**: API do logger e política (`diagnostics-log.md`), arquivos/rotação/retenção
   (`diagnostics-storage.md`), exportação SAF/JSONL (`diagnostics-export.md`), handler
   (`crash-handler.md`).
3. **Fluxo**: `DiecastApp.onCreate` → instala handler → `APP_START` → retenção/recuperação;
   operações criam `CorrelationId`; falhas geram `occurrenceId`; Ajustes lê summary e exporta.
4. **Erros**: nenhuma exceção do diagnóstico chega à UI; exportação tem estados `idle`,
   `exporting`, `success(eventCount, bytes)`, `failure(reason)` com mensagem pt-BR.

---

## Implementation Phases

### Phase A — Fundação (bloqueante)

Catálogo, campos, sanitizador, codec JSONL, logger com fila e store com rotação/retenção.
Sem isso, nenhuma integração começa. Inclui a remoção do `AppLogger`/SLF4J e os unitários RT-01,
RT-04 (sanitização) e RT-06 (armazenamento).

### Phase B — Correlação e handler

`CorrelationId`/escopo, `CrashReportWriter`, ponte Android, instalação em `DiecastApp`,
`APP_START`/`APP_STOP`/`APP_UNCLEAN_EXIT`/`APP_EXIT_REASON`, exclusão do backup. Unitários RT-02
e RT-03 (delegado falso).

### Phase C — Integração das operações

Correlacionar importação, backup, restauração, exclusão, cadastro/edição e reconhecimento;
registrar códigos e contagens, nunca conteúdo. Nenhuma mudança de regra de negócio.

### Phase D — Exportação e UI

Repositório de summary/export, cartão em Ajustes, SAF, feedback, acessibilidade e estado
preservado. Unitários e instrumentados RT-05.

### Phase E — Evidências e fechamento

API 26/36, volume de 100.000 eventos, medição de abertura/exportação, hashes do banco,
documentação (manual, inventário, dependências, `docs/validacao.md`), suíte completa e lint.

---

## Complexity Tracking

Nenhuma violação constitucional a justificar. A feature **reduz** complexidade ao remover um
logger morto e uma dependência sem binding. Não há tabela nova, migração, módulo novo, permissão,
rota, serviço externo ou biblioteca.

---

## Riscos e mitigação (resumo)

Os riscos completos estão em `spec.md` §Riscos e possíveis regressões. Os três que exigem
atenção na revisão antes da implementação:

1. **Política de campos** — se a allowlist for ampla demais, preço/nota podem entrar por um campo
   “texto livre”. Mitigação: não existe campo de texto livre; o inventário é revisado e aprovado
   antes do código (RF-3047).
2. **Captura de crash** — se o handler não delegar, o app fica em estado indefinido. Mitigação:
   delegado anterior, teste com delegado falso e proibição explícita de diálogo/UI.
3. **Persistência na falha fatal** — I/O pode falhar no momento da morte. Mitigação: escrita
   síncrona limitada + `APP_UNCLEAN_EXIT`/`ApplicationExitInfo` na abertura seguinte; limitação
   documentada no manual e no relatório de segurança.

## Critérios de saída do plano

- Technical Context sem `NEEDS CLARIFICATION`.
- Constitution Check PASSA antes e depois do desenho.
- `research.md` com R-01–R-15 e alternativas.
- `data-model.md` com schema JSONL, catálogo e inventário de campos.
- Quatro contratos e `quickstart.md` escritos.
- Nenhum código de implementação criado nesta fase.
