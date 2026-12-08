# Implementation Plan: Integridade da restauração e promessa de backup

**Branch**: `main` (feature `017-restauracao-integridade`) | **Date**: 2026-12-07
**Spec**: [spec.md](./spec.md)

**Input**: `specs/017-restauracao-integridade/spec.md` e as três clarificações de 2026-12-07
(backup automático permanece ativo; concorrência por verificação; restauração do sistema
reproduzida por estado semeado).

**Artefatos desta fase**: [research.md](./research.md) · [data-model.md](./data-model.md) ·
[contracts/restauracao-e-concorrencia.md](./contracts/restauracao-e-concorrencia.md) ·
[quickstart.md](./quickstart.md)

---

## Summary

Alinhar três coisas que hoje se contradizem: **o que a tela promete**, **o que o backup do
Android realmente copia** e **o que o app faz quando os dados voltam sem fotos**. Em paralelo,
fechar a lacuna de integridade em escrita concorrente (AF-13) e tornar honesto o resultado da
exclusão total (AF-14).

Abordagem em uma frase: **reutilizar o que já existe** — as regras de backup já excluem `images`,
o lembrete de backup já calcula “nunca/vencido”, a validação do pacote manual já confere manifesto,
hash e contagens, e o `row_version` já é usado em `updateDetails`/`reassignVariant` — e **estender
esses mecanismos** para: texto único e compartilhado; aviso visível de backup; auditoria de fotos
ausentes; escrita versionada em mover/arquivar/estado; e três resultados distintos na exclusão
total.

Nenhuma migração de esquema, alteração de `applicationId`, assinatura, formato do pacote manual ou
`allowBackup`. As mudanças são de texto, comportamento de escrita já previsto em I.12, e testes.

## Technical Context

**Language/Version**: Kotlin 2.1.0 / JVM 17; Android Gradle Plugin 8.9.2; Gradle 8.11.1; JDK 17
(exigido na configuração do projeto — ver `specs/016-baseline-verificavel/research.md` R-01).

**Primary Dependencies**: **nenhuma nova**. Room + Hilt + Compose + Coil já presentes. Auditoria de
fotos usa `ImageStore.exists` e `File.listFiles` já existentes; nenhuma biblioteca de imagem ou
hash nova.

**Storage**: banco Room existente (`exemplar.row_version` já existe, default 0), preferências
(`last_backup_at`, intervalo do lembrete), fotos em `filesDir/images`. **Zero** mudança de esquema;
a auditoria de fotos é somente leitura. A exclusão total reutiliza `clearAllTables` e
`ImageStore.deleteAll`.

**Testing**: unidade em `core/data` (Robolectric + Room em memória, como
`ExemplarRepositoryTest`/`DataControlRepositoryTest`), unidade em `app` (ViewModel), instrumentado
em `app/src/androidTest/.../feature/...` para restauração e fluxos de conflito. Suítes existentes
executadas sem remoção/afrouxamento.

**Target Platform**: Android API 26–36; `minSdk` vigente. Os cenários de restauração rodam em
**API 26 e API 36** (SC-007), em emuladores/dispositivos disponíveis.

**Project Type**: aplicativo Android multi-módulo (`app`, `core:domain`, `core:data`, `core:ui`).

**Constraints**: 0 migração; 0 mudança de `applicationId`/assinatura; 0 mudança do formato do
pacote manual; `allowBackup` continua `true` e as regras continuam excluindo `images` e
`diagnostics`; aviso de backup usa o intervalo já configurável (sem segunda preferência de
frequência); nenhum teste removido, ignorado ou afrouxado.

**Scale/Scope**: 2 módulos de produção (`app`, `core:data`) + `core:domain` (contratos); ~6 arquivos
de produção em `core/data`, ~8 em `app`, 1–2 arquivos de strings; 4 artefatos desta pasta; ~21
tarefas. Textos afetados: Ajustes, política de privacidade, tela de backup, ajuda/manual.

**Pontos em aberto**: nenhum de produto. As dúvidas de escopo foram fechadas na spec; decisões de
execução em `research.md` R-01–R-12. A única dependência externa é a disponibilidade de emuladores
API 26 e API 36 para SC-007 (registrada em riscos).

---

## Constitution Check

*GATE: verificado antes da fase 0 e reavaliado depois do desenho (fase 1).*

| Artigo / princípio | Exigência | Como o plano atende | Situação |
|---|---|---|---|
| **I.6 / I.9** | Nada perdido em silêncio; desconhecido explícito | Exclusão com fotos pendentes passa a ser um resultado nomeado, não “falha total”; foto ausente é marcador explícito | PASSA |
| **I.12** | Integridade sob escrita concorrente | Toda escrita de localização/estado/arquivamento passa a exigir a versão lida; 0 sobrescrita silenciosa | PASSA |
| **I.7** | Arquivar não apaga | Mudança só adiciona checagem de versão ao arquivamento; nada é apagado | PASSA |
| **II.1–II.6** | Fronteiras, regra em um ponto | Texto de promessa em **um** recurso compartilhado; verificação de versão no repositório, não na tela; auditoria de fotos em um serviço | PASSA |
| **III.11** | Nenhum controle desabilitado para passar | Nenhum teste removido/ignorado; falha de escrita apareceu como vermelho e foi corrigida na origem | PASSA |
| **IV.1 / IV.4** | pt-BR, feedback explícito | Conflito e resultado parcial com mensagem e ação; textos em pt-BR | PASSA |
| **V.1 / V.2 / V.4** | Prova por teste, pirâmide, sem afrouxar | Testes de unidade para repositório/VM e instrumentados para restauração; suíte existente atualizada às novas assinaturas, não afrouxada | PASSA |
| **V.10** | Verificação de adaptação às classes de janela (compacta + média/expandida) quando a interface muda | T1721 cobre Ajustes, Painel, detalhe e galeria em compacta e uma classe maior, com instrumentado ou evidência registrada | PASSA |
| **R.4 / R.5 / R.6** | Decisão tecnológica; dependência registrada; backup do sistema | Nenhuma dependência nova; `allowBackup` mantido, sem fotos, decisão G2/G5 registrada | PASSA |
| **G1–G6** | Governança e decisões registradas | Clarificações na spec; alternativas descartadas em `research.md` | PASSA |

**Reavaliação pós-desenho (fase 1)**: o desenho troca assinaturas de repositório (mover/arquivar/
excluir) — mudança interna de contrato já coberta por I.12; não cria tabela, migração, permissão,
dependência ou rota. **PASSA**. Nada a justificar em Complexity Tracking.

---

## Project Structure

### Documentation (this feature)

```text
specs/017-restauracao-integridade/
├── spec.md
├── plan.md                       # este arquivo
├── research.md                   # fase 0: R-01–R-12
├── data-model.md                 # fase 1: entidades
├── quickstart.md                 # fase 1: execução e verificação
├── contracts/
│   └── restauracao-e-concorrencia.md
└── tasks.md                      # fase 2
```

### Source Code (repository root)

```text
core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── repository/ItemRepositories.kt        # move/archive + expectedRowVersion
├── repository/SystemRepositories.kt      # DataControlRepository + DeleteAllOutcome
└── model/*                               # PhotoIntegrity / DeleteAllOutcome

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── db/dao/ItemDao.kt                     # setLocation/setStatus versionados
├── repository/ExemplarRepositoryImpl.kt  # StaleWrite em move/archive
├── repository/SupportRepositories.kt     # lote atômico ao excluir localização
├── repository/DuplicateRepositories.kt   # venda/troca com versão
├── repository/DataControlRepositoryImpl.kt
└── storage/PhotoIntegrityRepositoryImpl.kt   # novo: auditoria de fotos

app/src/main/java/br/com/diecastcollector/feature/
├── settings/{SettingsScreen,SettingsViewModel,PrivacyPolicyScreen,DataControlScreen,DataControlViewModel}.kt
├── catalog/{ExemplarDetailViewModel,ExemplarDetailScreen,PhotoGrid}.kt
├── dashboard/{DashboardScreen,DashboardViewModel}.kt
├── transfer/BackupScreen.kt
└── help/...                              # roteiro de restauração
app/src/main/res/values/strings.xml
docs/manual/MANUAL_USUARIO_COMPLETO.md

app/src/androidTest/java/br/com/diecastcollector/feature/...   # restauração/conflito
core/data/src/test/kotlin/br/com/diecastcollector/data/...     # unidade
```

**Structure Decision**: sem módulo novo. A auditoria de fotos fica em `core:data` (precisa de
`Context`/`ImageStore`), o contrato em `core:domain`, a apresentação em `app`. A promessa de backup
vira **um** recurso de string reutilizado por Ajustes, política, backup e ajuda — evita a divergência
que a auditoria apontou (FR-002).

---

## Phase 0: Research — decisões de execução

Resumo; detalhes e alternativas em [research.md](./research.md).

| ID | Decisão |
|---|---|
| R-01 | Manter `allowBackup=true` e as regras atuais (já excluem `images`/`diagnostics`); só o texto muda |
| R-02 | Uma string canônica de promessa, reutilizada em Ajustes, política, backup e ajuda |
| R-03 | Aviso visível quando nunca/vencido, reutilizando `BackupReminderStore` e o intervalo existente; sem segunda preferência |
| R-04 | “Foto ausente” = linha em `photo` sem arquivo; “sem foto” = sem linha. Distintos na UI |
| R-05 | Auditoria de fotos em uma passada única em `Dispatchers.IO`; órfãs contadas, não apagadas |
| R-06 | Versão obrigatória em `move`/`archive`/`setStatus`; DAO incrementa `row_version` e retorna linhas |
| R-07 | `0` linhas → `DomainError.StaleWrite`; UI mostra conflito com recarregar/repetir |
| R-08 | Lote (excluir/arquivar localização) lê as entidades e aplica versão a cada uma dentro da mesma transação |
| R-09 | `deleteAll` retorna resultado nomeado: `Complete` ou `PhotosPending(restantes)`; falha antes do banco continua `Result.failure` |
| R-10 | Nova tentativa de fotos é idempotente porque `ImageStore.deleteAll` tolera ausência |
| R-11 | Restauração do sistema é reproduzida por estado semeado; pacote manual já valida antes de substituir e mantém cópia `.pre-restore-*` |
| R-12 | Sem teste frágil de redação: consistência textual é verificada por asserção sobre a string canônica e inspeção |

**Output**: [research.md](./research.md) sem pontos em aberto.

## Phase 1: Design & Contracts

1. **Entidades** → [data-model.md](./data-model.md): promessa de backup, estado do lembrete,
   integridade de fotos, conflito de versão, resultado da exclusão total.
2. **Contratos** → [contracts/restauracao-e-concorrencia.md](./contracts/restauracao-e-concorrencia.md):
   assinaturas de repositório, regras do DAO, resultado de exclusão, cláusulas obrigatórias dos textos,
   invariantes de restauração.
3. **Quickstart** → [quickstart.md](./quickstart.md): comandos de teste por módulo, roteiro de
   restauração semeada, como forçar conflito e como conferir a exclusão parcial.

**Output**: pronto para `/speckit-tasks`.

---

## Complexity Tracking

Nenhuma violação constitucional. Sem 4º projeto, padrão novo, abstração nova, dependência, migração,
permissão ou rota. A seção fica vazia por decisão, não por omissão.

## Riscos e mitigação

| Risco | Mitigação |
|---|---|
| Trocar assinatura de `move`/`archive`/`deleteAll` quebra fakes e testes existentes | Atualizar chamadores e fakes no mesmo commit; compilar `core:data`, `core:domain` e `app` antes de rodar suítes |
| Lote de localização republicar versão antiga por exemplar | Ler cada entidade dentro da transação e abortar tudo no primeiro `StaleWrite` |
| Auditoria de fotos lenta em acervo grande | Uma passada em IO, sem `exists` por item de lista na composição; resultado cacheado no estado |
| Órfãs tratadas como corrupção e apagadas sem aviso | Contagem apenas informativa; nenhuma exclusão automática nesta etapa |
| Exclusão parcial repetida apaga dados que voltaram | Nova tentativa remove **somente** imagens, nunca o banco |
| SC-007 sem emulador API 26 | Registrar como pendência de verificação, nunca como aprovado; executar quando o alvo existir |
| Texto muda em um lugar e não nos outros | Fonte única em `strings.xml` e asserção da string canônica nos testes de UI existentes |
