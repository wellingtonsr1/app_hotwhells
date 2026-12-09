# Tasks: Busca tolerante e remoção do OCR

**Input**: `specs/019-busca-tolerante-e-ocr/` · **Data**: 2026-12-08
**Plano**: [plan.md](./plan.md) · **Spec**: [spec.md](./spec.md) ·
**Contrato**: [contracts/search-query.md](./contracts/search-query.md) ·
**Dados**: [data-model.md](./data-model.md)

Legenda: `[P]` pode rodar em paralelo; `[USn]` rastreia a história. Cada tarefa termina com
o módulo compilando. Testes são obrigatórios nesta feature (spec §Testes e NFR-1903).

---

## Phase 1: Setup

**Purpose**: registrar a linha de base antes de mudar busca ou dependências.

- [X] T001 Registrar a linha de base: rodar `:core:data:testDebugUnitTest --tests '*SearchRepositoryTest*'` e `--tests '*RecognitionProviderTest*'`, medir a busca com `--tests '*SearchPerformanceTest*'` e gerar `:app:assembleRelease` e anotar o tamanho atual de `app/build/outputs/apk/release/app-release.apk` (build de referência: 40.239.998 bytes em 2026-12-08). **Evidência**: comandos, resultado e tamanho em `docs/validacao.md`; nenhuma alteração de código.

**Checkpoint**: linha de base registrada; suíte de busca e de reconhecimento verde antes da mudança.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: garantir que a correção não toca dados nem esquema e que a regressão é observável.

- [X] T002 Conferir com `git diff` que não há mudança pendente em schema/migração e rodar `:core:data:testDebugUnitTest --tests '*SearchIndexTest*'` (`core/data/src/test/kotlin/br/com/diecastcollector/data/db/SearchIndexTest.kt`) para confirmar o índice FTS atual. **Aceite**: nenhuma tabela/coluna/migração alterada e índice instalado pelo callback nos testes. **Evidência**: saída do comando e confirmação do diff.

**Checkpoint**: base íntegra; nenhuma mudança de dados necessária.

---

## Phase 3: User Story 1 — Busca tolerante (Priority: P1) 🎯 MVP

**Goal**: `F-150`, `GT-R` e `1:64` encontram os itens; acentos, caixa e prefixos continuam
iguais; só separadores volta à listagem normal.

**Independent Test**: com itens que contenham esses nomes, pesquisar cada termo e conferir o
resultado; repetir com acentos/caixa/prefixo; pesquisar `---` e conferir a listagem normal;
pesquisar `F150` e confirmar a limitação declarada.

### Tests for User Story 1 (escrever antes da implementação)

- [X] T003 [P] [US1] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/search/SearchQueryTest.kt` cobrindo a tabela de `contracts/search-query.md`: `F-150→f* 150*`, `GT-R→gt* r*`, `1:64→1* 64*`, separadores repetidos/espaços, `---` e vazio → `null`, e `F150` mantendo um único prefixo. **Aceite**: o teste falha antes da implementação e cobre bordas sem depender de banco. **Teste**: `:core:data:testDebugUnitTest --tests '*SearchQueryTest*'`.
- [X] T004 [US1] Acrescentar a `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/SearchRepositoryTest.kt` casos com itens `F-150`, `GT-R` e `1:64`: cada termo encontra o item; item que contém só `F` ou só `150` não aparece para `F-150`; acentos e prefixos existentes seguem verdes; termo só com separadores devolve a lista normal; `F150` não encontra o item `F-150` (SC-1908). **Aceite**: os novos casos falham antes da correção, sem afrouxar nenhum caso atual.

### Implementation for User Story 1

- [X] T005 [US1] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/search/SearchQuery.kt` com a preparação do termo: separar por caracteres não alfanuméricos, descartar vazios, emitir `token*` justapostos e devolver `null` quando não houver token (R-01, FR-1901–FR-1906).
- [X] T006 [US1] Passar `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/SearchRepositoryImpl.kt` a usar a nova preparação em `observeResults` e `variantIds`, removendo a função privada antiga; manter placeholders e todo o resto da consulta intactos (FR-1907, FR-1908).
- [X] T007 [P] [US1] Acrescentar a `app/src/androidTest/java/br/com/diecastcollector/CatalogSearchFlowTest.kt` o caso de busca por `F-150` encontrando o item no Catálogo (`hifenNoNomeEReconhecidoNaBusca`) e o caso de termo só com separadores voltando à listagem normal (`termoSemLetrasNemNumerosVoltaAListagemNormal`), sem remover asserções existentes. **Aceite**: verde no emulador API 36.
- [X] T008 [US1] Rodar `:core:data:testDebugUnitTest --tests '*SearchPerformanceTest*'` e registrar o tempo para 10.000 exemplares. **Aceite**: meta de 300 ms mantida; número real anotado, sem presumir.

**Checkpoint**: US1 funcional e testável isoladamente; nenhuma mudança de UI além do comportamento de busca.

---

## Phase 4: User Story 2 — Remoção do OCR (Priority: P2)

**Goal**: remover o OCR de embalagem inalcançável, mantendo o código de barras e a leitura
de registros históricos.

**Independent Test**: `rg` não encontra `MlKitTextProvider`, `PackagingTextParser` nem
`@TextRecognition`; o app compila sem `mlkit-text`; `RecognitionProviderTest` e o fluxo de
código de barras seguem verdes; o APK de release foi medido.

### Implementation for User Story 2

- [X] T009 [P] [US2] Confirmar o inventário com `rg -n "MlKitTextProvider|PackagingTextParser|TextRecognition|mlkit.text"` em `app` e `core`, listando arquivos e referências antes de remover (R-04).
- [X] T010 [US2] Remover `core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/MlKitTextProvider.kt` e `PackagingTextParser.kt`; remover o binding `@TextRecognition` de `DatabaseModule.kt` e a anotação `TextRecognition` de `RecognitionQualifiers.kt` (FR-1909–FR-1912).
- [X] T011 [P] [US2] Remover `implementation(libs.mlkit.text)` de `core/data/build.gradle.kts` e as entradas `mlkit-text`/`mlkitText` de `gradle/libs.versions.toml`, mantendo `mlkit-barcode` (FR-1909).
- [X] T012 [US2] Ajustar `core/data/src/test/kotlin/br/com/diecastcollector/data/recognition/RecognitionProviderTest.kt`: remover apenas os casos exclusivos de OCR e manter integralmente os de código de barras e o parser conservador que continuar existindo; nenhum teste de comportamento mantido pode ser afrouxado (NFR-1903).
- [X] T013 [P] [US2] Atualizar `docs/dependencias.md`: nota de remoção do `com.google.mlkit:text-recognition` em 2026-12-08 e registro do `mlkit-barcode` que permanece, com finalidade, versão, licença e plano de substituição (R.5).
- [X] T014 [US2] Manter `RecognitionSource.OCR`, o rótulo `recognition_source_ocr` e o ramo da folha de revisão, documentando no código que existem para ler `recognition_result` histórico (`valueOf`), e garantir que nenhuma tela oferece OCR: varrer os recursos visíveis e as telas de reconhecimento e confirmar que nenhuma opção/texto de foto ou embalagem abre OCR, sem remover o rótulo histórico (FR-1911–FR-1913, R-04).
- [X] T015 [US2] Rodar `:app:compileDebugKotlin`, `:core:data:testDebugUnitTest --tests '*RecognitionProviderTest*'`, o teste instrumentado do fluxo de código de barras e `:app:assembleRelease`; medir o novo APK. **Aceite**: build e testes verdes; tamanho medido e comparado com T001.

**Checkpoint**: US2 concluída e independente da busca; código de barras intacto; sem código órfão.

---

## Phase 5: Polish & Cross-Cutting Concerns

- [X] T016 Rodar a suíte afetada: `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest`, `:app:testDebugUnitTest --tests '*Manual*'`, `:app:connectedDebugAndroidTest` filtrado para `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/CatalogSearchScreenTest.kt`, `NavigationBarTest` e `HelpSearchTest`, e `:app:lintDebug`. **Aceite**: 0 falhas; nenhum teste de comportamento mantido removido/ignorado; busca do manual verde (FR-1908).
- [X] T017 Registrar em `docs/validacao.md`: casos `F-150`/`GT-R`/`1:64`, limitação `F150`, termo só com separadores, tempos de busca, tamanho do APK antes/depois e comandos usados (V.10).
- [X] T018 Verificação final em `specs/019-busca-tolerante-e-ocr/tasks.md`: `rg` sem referências vivas a OCR removido, ausência de texto/tela prometendo OCR, `git diff` sem schema/migração/permissão/`applicationId` e checklist de requisitos atualizado.

---

## Dependencies & Execution Order

| Bloco | Depende de |
|---|---|
| T001 | — |
| T002 | T001 |
| T003, T004 | T002 |
| T005 | T003 |
| T006 | T005 |
| T007 | T006 |
| T008 | T006 |
| T009 | T001 |
| T010 | T009 |
| T011 | T009 |
| T012 | T010 |
| T013 | T009 |
| T014 | T010 |
| T015 | T011, T012, T014 |
| T016 | T008, T015 |
| T017, T018 | T016 |

Histórias são independentes: US1 mexe em busca; US2 mexe em reconhecimento e dependência.

## Parallel Execution Examples

```text
# Setup e inventário
T001 (baseline)          |  T009 (inventário do OCR)

# Dentro da US1
T003 (teste unidade)     |  T007 (teste instrumentado)

# Dentro da US2
T011 (dependência)       |  T013 (documentação)  |  T012 (testes de reconhecimento)
```

## Implementation Strategy

**MVP**: T001–T008 (US1). Entrega a busca tolerante com testes de unidade, banco real,
instrumentado e performance; valor imediato para `F-150`/`GT-R`/`1:64`.

**Incremento**: T009–T015 (US2) remove o OCR e a dependência, mantém o código de barras e
fecha AF-03 com medição de APK.

**Fechamento**: T016–T018 consolidam evidências, regressão e verificação de que nenhum
código ou promessa de OCR permanece e nenhum dado foi alterado.
