# Specification Analysis Report — 015-diagnostico-local

**Date**: 2026-12-05 | **Scope**: `spec.md`, `plan.md`, `tasks.md`, contratos, `data-model.md`,
`research.md` e `.specify/memory/constitution.md` | **Modo**: somente leitura (nenhum artefato
foi alterado por esta análise)

---

## Findings

| ID | Category | Severity | Location(s) | Summary | Recommendation |
|---|---|---|---|---|---|
| C1 | Coverage / Constitution V.10 | **HIGH** | `plan.md` §Testing; `tasks.md` T034/T062; `spec.md` NFR-3009 | A verificação do novo cartão em classes de janela está prevista como teste Robolectric/Compose de unidade (T034) e inspeção manual (T062). V.10 exige teste instrumentado **ou** evidência de execução registrada com o tamanho usado; T062 é genérico e não nomeia 360/600/840 dp nem fonte 200% em instrumentado. | Transformar T034 em/ adicionar teste instrumentado de Ajustes (compacta + média/expandida, 200%) **ou** detalhar T062 com os tamanhos, comando e evidência registrada. |
| C2 | Coverage | **HIGH** | `tasks.md` T057; `quickstart.md` §6; `plan.md` §Testing | `DiagnosticsApiLevelTest.kt` é referenciado em T057, no plano e no quickstart, mas **nenhuma tarefa cria o arquivo**. T057 manda “rodar” um teste inexistente. | Adicionar tarefa [P] [US4] para criar `app/src/androidTest/java/br/com/diecastcollector/diagnostic/DiagnosticsApiLevelTest.kt` antes de T057 (exportação, recuperação de sessão e ausência de `ApplicationExitInfo` em API 26/36). |
| C3 | Inconsistency | **HIGH** | `plan.md` §Testing; `tasks.md` T033/T039; `spec.md` §Testes | `DiagnosticsViewModelTest` é exigido/testado, mas a implementação real coloca summary/exportação em `SettingsViewModel` (T039). Não existe `DiagnosticsViewModel` no plano nem nas tarefas. | Renomear o teste para `SettingsDiagnosticsViewModelTest` (e a linha da spec) **ou** criar `DiagnosticsViewModel` separado e ajustar T039. Preferível renomear: menos classe e segue o padrão de Ajustes. |
| C4 | Coverage / Governance | **HIGH** | `tasks.md` T059/T060; `spec.md` FR-3056; `AGENTS`/`ManualStampTest` | A documentação é atualizada, mas não há tarefa para **regenerar o pacote de ajuda** e rodar `:app:verifyManualHelp`/`ManualStampTest`. Em mudanças anteriores, o carimbo do manual quebrou a suíte até regenerar. | Adicionar tarefa: `./gradlew :app:generateManualHelp :app:verifyManualHelp` e atualizar o sha/commit do manual, com `ManualStampTest` verde. |
| C5 | Scope / Conflict | **HIGH** | `spec.md` §Conflito de identificadores; `docs/auditoria-geral-2026-12-04.md` AF-14; prompt da etapa | O prompt chama AF-14 de “correlação”; a auditoria o define como erro de exclusão total após dados apagados. A spec escolheu a auditoria e **não** corrige a exclusão. A decisão está documentada, mas não foi confirmada pelo solicitante. | Confirmar explicitamente que AF-14 (exclusão) permanece na Etapa 3. Se a intenção era corrigi-lo aqui, emendar o escopo antes de T002. |
| C6 | Duplication | **MEDIUM** | `tasks.md` T014 e T053 | T014 já cobre 100.000 eventos, teto de 2 MB, retenção, falha de escrita e linha truncada; T053 repete os mesmos cenários e ainda diz “se necessário, ajustar T015”, que já está concluída na Foundation. | Fundir T053 em T014 ou reescrever T053 para medir **volume/memória** e validar o teto no dispositivo, sem repetir os testes de unidade. |
| C7 | Inconsistency | **MEDIUM** | `plan.md` §Testing; `tasks.md` T023 | O plano lista `SessionRecoveryTest` em `:core:data:testDebugUnitTest`, mas a tarefa o cria em `app/src/test/java/.../diagnostic/`. | Corrigir o plano para `:app:testDebugUnitTest` ou mover o teste para `core:data`. Manter um só local. |
| C8 | Inconsistency | **MEDIUM** | `spec.md` NFR-3003/SC-3006; `contracts/diagnostics-storage.md` §Regras de falha/Invariantes | A spec diz que o diretório fica ≤ 2 MB “em qualquer cenário”; o contrato abre exceção para a linha síncrona de crash, que pode ultrapassar o teto até a próxima abertura. | Alinhar: “≤ 2 MB, exceto no máximo uma linha de crash até a próxima abertura” na spec, ou fazer `appendSync` respeitar o teto (com risco de perder o registro). Preferível documentar a exceção. |
| C9 | Inconsistency | **MEDIUM** | `quickstart.md` §2 vs `tasks.md` T036 | O quickstart tenta rodar `DiagnosticsPrivacyDeviceTest` com `:app:testDebugUnitTest`, mas é um teste **instrumentado** (`app/src/androidTest`). | Trocar o comando para `:app:connectedDebugAndroidTest -P...class=...DiagnosticsPrivacyDeviceTest` e remover “se aplicável”. |
| C10 | Underspecification | **MEDIUM** | `spec.md` FR-3042; `contracts/diagnostics-export.md` §Resultado e erros | “Sem gravação parcial no destino” não define o que fazer se o SAF já criou um documento de 0 byte antes da falha de escrita. Sem isso, o teste de T035/T037 não tem critério verificável. | Definir: em falha, tentar `DocumentsContract.deleteDocument`; se não for possível, informar que o arquivo pode ter ficado vazio e orientar apagar. Registrar no contrato. |
| C11 | Coverage | **MEDIUM** | `spec.md` NFR-3007; `tasks.md` T043/T065 | A ausência de rede/permissão é verificada indiretamente (exportação offline e diff de manifesto), mas não há teste/inspeção explícita de que nenhuma chamada de rede ou SDK externo entrou. | Adicionar verificação em T065: busca por `INTERNET`, `HttpURLConnection`/`OkHttp`/SDK de crash e confirmação de que o único artefato novo é local. |
| C12 | Ambiguity | **MEDIUM** | `spec.md` FR-3001; `data-model.md` §2.1; `contracts/diagnostics-log.md` | `message` aparece no schema, mas a API só a obtém de `cause`; para eventos sem exceção não há origem definida. Pode gerar implementações divergentes. | Declarar que `message` é **somente** a mensagem sanitizada de `cause` e é omitido em eventos sem exceção; ou remover o campo do schema. |
| C13 | Duplication / Terminology | **LOW** | `data-model.md` §2.1/§4; `contracts/diagnostics-log.md` | `origin` (topo) e `DiagnosticField.module` representam a mesma noção de módulo/componente; a spec fala em “origem” e “módulo”. | Escolher um: manter `origin` no topo e remover `module` dos campos, ou documentar que `module` é o componente dentro do módulo. |
| C14 | Ambiguity | **LOW** | `research.md` R-05; `tasks.md` T028/T029 | “`ProcessLifecycleOwner` ou `ActivityLifecycleCallbacks`” fica em aberto; `lifecycle-process` pode não estar no grafo. | Fixar `ActivityLifecycleCallbacks` (sem dependência nova) ou confirmar a dependência existente antes de T029. |
| C15 | Coverage | **LOW** | `spec.md` §Testes; `tasks.md` T020 | A remoção do `AppLogger`/SLF4J é verificada por busca, mas não há teste/checagem automatizada no `check`. | Adicionar asserção simples em teste de build/inspeção ou registrar o `grep` como evidência no relatório de segurança. |
| C16 | Task ordering | **LOW** | `tasks.md` T022–T026 | T022 (teste) referencia `CrashHandler`/`CrashReportWriter` que só existem em T025/T026; isso é esperado em TDD, mas o texto não diz “falha de compilação esperada”. | Anotar que o teste deve ser escrito contra a interface do contrato e que a falha inicial é de compilação/comportamento. |

**Total de achados**: 16 (0 CRITICAL, 5 HIGH, 7 MEDIUM, 4 LOW).

---

## Constitution Alignment

| Princípio | Situação | Evidência |
|---|---|---|
| I.6/I.9/I.10 | PASSA | Log separado do banco; nenhuma migração; falha de log não altera negócio |
| II.1–II.6 | PASSA | `core:data` para mecanismo, `app` para handler/UI; sem módulo novo |
| III.7/III.8/III.10/III.11 | PASSA | Allowlist na origem, sanitização, dependência removida, nenhum teste/lint afrouxado |
| IV.1/IV.4/IV.6/IV.7 | PASSA | pt-BR, feedback, 48 dp, estado preservado (C1 pede prova de janela) |
| V.1/V.2/V.4 | PASSA | RT-01–RT-06 e testes existentes preservados |
| V.6/V.7 | PASSA | É o objeto da feature; política na origem |
| V.8/V.9 | PASSA com pendência | Metas 50 ms/3 s/2 MB provisórias; T056 mede e registra |
| V.10 | PASSA (após C1) | `SettingsDiagnosticsWindowTest` instrumentado cobre 360/700/1000 dp e fonte 200%; T062 complementa com TalkBack/contraste |
| VI.1/VI.7/VI.10 | PASSA | Local, offline, exportação por arquivo |
| VII.2/VII.5/VII.14 | PASSA | `FormColumn`, teste de regressão (C1) |
| R.4/R.5/R.13/R.14/R.16 | PASSA | Zero dependência nova; uma removida; sem JNI |

**Violações CRITICAL**: nenhuma. Nenhum MUST constitucional foi contrariado; C1 é uma lacuna de
**prova** de V.10, não uma violação de desenho.

---

## Coverage Summary

| Requirement group | Has task? | Task IDs | Notes |
|---|---|---|---|
| FR-3001–FR-3007 (log estruturado) | Sim | T004–T013, T018 | C12 (message) a esclarecer |
| FR-3008–FR-3015 (handler) | Sim | T022–T031 | C2 corrigido (T035 cria `DiagnosticsApiLevelTest`); C16 é LOW |
| FR-3016–FR-3022 (correlação) | Sim | T016/T017, T044–T052 | Cobertura completa |
| FR-3023–FR-3032 (armazenamento) | Sim | T014/T015, T053 | C6 e C8 corrigidos |
| FR-3033–FR-3042 (exportação) | Sim | T032–T043 | C9 e C10 corrigidos |
| FR-3043–FR-3049 (privacidade) | Sim | T008/T009, T036, T051, T066 | Cobertura completa |
| FR-3050–FR-3058 (arquitetura/docs) | Sim | T018–T020, T054–T060 | C4 e C11 corrigidos |
| NFR-3001–NFR-3012 | Sim | T001, T014, T022, T034, T056, T062–T065 | C1/C11 corrigidos |
| SC-3001–SC-3014 | Sim | T022–T058, T063–T066 | C2/C8 corrigidos |
| RT-01–RT-06 | Sim | T008/T012/T014/T016/T022–T036/T053/T057 | C2 e C9 corrigidos |

**Metrics**

- Total de requisitos funcionais: **58** (FR-3001–FR-3058)
- Requisitos não funcionais: **12** (NFR-3001–NFR-3012)
- Critérios de sucesso: **14** (SC-3001–SC-3014)
- Regras de negócio: **9** (BR-3001–BR-3009)
- Decisões de spec: **25** (D-01–D-25); decisões de pesquisa: **15** (R-01–R-15)
- Tarefas: **68** (3 Setup, 18 Foundation, 10 US1, 12 US2, 9 US3, 6 US4, 10 Polish)
- Cobertura de requisitos com ≥ 1 tarefa: **100%** (por grupo); cobertura explícita de NFR-3007 é indireta (C11)
- Duplicações: **2** (C6, C13)
- Ambiguidades: **3** (C10, C12, C14)
- Inconsistências: **4** (C3, C7, C8, C9)
- Lacunas de cobertura: **4** (C1, C2, C4, C11)
- CRITICAL: **0**; HIGH: **5**; MEDIUM: **7**; LOW: **4**

---

## Unmapped Tasks

Nenhuma tarefa está totalmente sem requisito. As tarefas de Setup (T001–T003), Polish
(T059–T068) e as de evidência (T031, T056–T058) mapeiam para NFR/SC e para os critérios de
conclusão; não são trabalho “solto”.

---

## Scope Check

- **Dentro**: `:core:data` (mecanismo), `:app` (handler, Ajustes, backup XML), documentação.
- **Fora, explícito**: AF-14 (exclusão), visualizador de logs, telemetria, ANR em tempo real,
  nova dependência/permissão/rota/módulo, mudança de esquema/backup/`applicationId`.
- **Único ponto que toca arquivo sensível**: exclusão de `diagnostics` nos dois XMLs de backup —
  mudança de conteúdo do backup, não de formato, exigida por V.7.

---

## Next Actions (após a remediação)

1. **Revisão de produto / T002 (bloqueante)**: aprovar a política de campos de `data-model.md` §4,
   a estratégia de crash de `contracts/crash-handler.md` e confirmar que o AF-14 (exclusão total)
   permanece na Etapa 3. Registrar data/responsável no topo de `data-model.md`.
2. **Opcional, antes do código**: fechar os LOW C13–C16 (duplicação `origin`/`module`, escolha
   `ActivityLifecycleCallbacks`, verificação automatizada da remoção do SLF4J e nota de TDD).
   Nenhum bloqueia a implementação.
3. **Só depois**: `/speckit-implement` (T001→T068), com T002 como gate.

---

## Remediation Applied — 2026-12-05

A pedido do solicitante, os achados **C1–C12** foram corrigidos nos artefatos. A tabela acima é
mantida como registro do estado encontrado; o estado atual é o abaixo.

| ID | Status | Correção aplicada |
|---|---|---|
| C1 | Corrigido | `spec.md` §Testes, `plan.md` §Testing e `tasks.md` T034: a prova de V.10 passou a ser o teste **instrumentado** `SettingsDiagnosticsWindowTest` (360/700/1000 dp, fonte 200%, estado preservado); T062 ficou como inspeção manual complementar de TalkBack/contraste |
| C2 | Corrigido | `tasks.md` T035 agora cria também `app/src/androidTest/java/br/com/diecastcollector/diagnostic/DiagnosticsApiLevelTest.kt`; T057 apenas executa o arquivo existente |
| C3 | Corrigido | Teste renomeado para `SettingsDiagnosticsViewModelTest` em `spec.md`, `plan.md`, `tasks.md` T033 e `quickstart.md`; a dependência de implementação passou a apontar para T039 |
| C4 | Corrigido | `tasks.md` T060 passou a regenerar/verificar o pacote da ajuda (`generateManualHelp`, `verifyManualHelp`, `ManualStampTest`, atualização do carimbo); `spec.md` §Testes registra a obrigação |
| C5 | Corrigido como gate | `spec.md` §Conflito de identificadores declara a decisão submetida à aprovação; `tasks.md` T002 inclui explicitamente confirmar que o AF-14 (exclusão total) permanece na Etapa 3. Nenhuma tarefa toca `DataControlRepositoryImpl` |
| C6 | Corrigido | `tasks.md` T053 deixou de repetir os testes de T014 e passou a medir volume/memória/tempo no dispositivo, corrigindo T015 apenas se o teto/retenção falharem |
| C7 | Corrigido | `plan.md` §Testing moveu `SessionRecoveryTest` para `:app:testDebugUnitTest`, coerente com T023 |
| C8 | Corrigido | `spec.md` NFR-3003 e SC-3006 documentam a única exceção: no máximo uma linha síncrona de crash até a próxima abertura; `contracts/diagnostics-storage.md` já descrevia a mesma exceção |
| C9 | Corrigido | `quickstart.md` §2 passou a executar `DiagnosticsPrivacyDeviceTest` com `:app:connectedDebugAndroidTest`; §6 ganhou o comando instrumentado de `SettingsDiagnosticsWindowTest` |
| C10 | Corrigido | `spec.md` FR-3042 e `contracts/diagnostics-export.md` definem `DocumentsContract.deleteDocument` em falha após criação; se não for possível, mensagem orienta apagar; teste aceita ausência ou vazio, nunca conteúdo parcial |
| C11 | Corrigido | `tasks.md` T065 e `spec.md` §Testes exigem busca por `INTERNET`, `ACCESS_NETWORK_STATE`, `OkHttp`/`HttpURLConnection` e SDK de crash, com zero ocorrência nova |
| C12 | Corrigido | `spec.md` FR-3001, `data-model.md` §2.1/§4.3 e `contracts/diagnostics-log.md` declaram que `message` e `stack` existem somente quando há `cause` e são omitidos em eventos sem exceção |

**Achados LOW remanescentes (fora do pedido C1–C12)**: C13 (duplicação `origin`/`module`),
C14 (`ActivityLifecycleCallbacks` vs `ProcessLifecycleOwner`), C15 (verificação automatizada da
remoção do SLF4J) e C16 (nota de TDD em T022–T026). Não bloqueiam a implementação e podem ser
resolvidos na revisão final.

**Reavaliação**: com C1–C12 corrigidos, não restam achados HIGH/MEDIUM abertos. Os gates de
produto continuam sendo T002 (política de campos, estratégia de crash e confirmação do AF-14).
Nenhuma edição de código de produção foi feita.

---

## Final Status — 2026-12-07

**Situação**: **spec concluída**. As 68 tarefas de `tasks.md` estão marcadas como concluídas
(incluindo T062, fechada com o anúncio falado do TalkBack capturado) e as pendências 16.3.1–16.3.6
de `docs/validacao.md` estão encerradas.

### Achados LOW remanescentes

| ID | Status final | Evidência |
|---|---|---|
| C13 (duplicação `origin`/`module`) | **Resolvido** | O modelo usa apenas `DiagnosticOrigin` no topo (`DiagnosticEntry.origin`, `DiagnosticCodec`); não existe campo `module` |
| C14 (`ActivityLifecycleCallbacks` vs `ProcessLifecycleOwner`) | **Resolvido** | `DiecastApp.kt:40` registra `LifecycleStopReporter : ActivityLifecycleCallbacks`; nenhuma dependência `lifecycle-process` foi adicionada |
| C15 (verificação automatizada da remoção do SLF4J) | **Coberto por evidência, não por teste** | Busca por `AppLogger`/`slf4j`/`LoggerFactory` sem ocorrências, registrada em `docs/validacao.md` §14.4 e §15.7; `docs/dependencias.md` registra a remoção. A verificação segue sendo inspeção, como previsto |
| C16 (nota de TDD em T022–T026) | **Sem efeito** | Os testes foram escritos antes da implementação; a falha inicial foi de compilação/comportamento, como o próprio achado previa |

### Prova de fechamento

- Suíte JVM: **583 testes, 0 falhas**; instrumentada API 36: **385 testes, 0 falhas, 0 ignorados**
  em 22m38s (`build-logs/t015-1636-connected-api36.log`).
- Lint: **0 erros, 28 avisos**, o mesmo conjunto anterior, sem supressão.
- Acessibilidade: `SettingsDiagnosticsWindowTest` com 11 testes (360/700/1000 dp, fonte 200%,
  live region) e anúncio do TalkBack transcrito em `build-logs/t015-t062-talkback.log`.
- Privacidade/backup/preservação: `docs/validacao.md` §15, T058 e T065 sem achados abertos.
- Critérios de conclusão 1–10: atendidos; ressalvas de escopo mantidas — o seletor visual do SAF
  não é automatizado e `DiagnosticsExportDeviceTest` segue restrito a API 29+.

### Conclusão

Nenhum achado CRITICAL, HIGH ou MEDIUM permanece aberto. Os LOW estão resolvidos, cobertos por
evidência ou sem efeito. A feature pode ser considerada **implementada, verificada e encerrada**
nesta data.
