# Tasks: Etiquetas e identificação física da coleção

**Input**: Design documents from `/specs/023-etiquetas-identificacao/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/ (3), quickstart.md, `docs/adr-023-codificador-qr.md`

**Tests**: obrigatórios — a spec 023 define T01–T26 (seção 12) e SC-4001–SC-4010; os testes de cenário entram nas fases correspondentes.

**Organização**: as fases seguem a **ordem dos 8 incrementos do plano** (`plan.md` §"Ordem de implementação"). Cada tarefa leva o rótulo `[USn]` quando pertence a uma história de usuário; tarefas de base e de fecho não levam rótulo.

## Formato: `[ID] [P?] [Story] Descrição`

- **[P]**: pode correr em paralelo (ficheiro diferente, sem dependência pendente)
- **[Story]**: história da spec (US1–US6)
- Caminhos exatos no repositório

## Caminhos usados

```text
core/domain/src/main/kotlin/br/com/diecastcollector/domain/label/…      + usecase/, repository/
core/domain/src/test/kotlin/br/com/diecastcollector/domain/label/…
core/data/src/main/kotlin/br/com/diecastcollector/data/label/…          + di/
core/data/src/test/kotlin/br/com/diecastcollector/data/label/…
app/src/main/java/br/com/diecastcollector/feature/labels/…
app/src/androidTest/java/br/com/diecastcollector/feature/labels/…
app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt
app/src/main/res/values/strings.xml
gradle/libs.versions.toml · core/data/build.gradle.kts
```

---

## Fase 1 — Incremento 1: dependência, ADR e inventário (T001–T004)

**Objetivo**: `com.google.zxing:core` disponível no build, registado em R.5 e medido em R.13.
**Verificação independente**: `:app:assembleRelease` compila; APK medido; `docs/dependencias.md` lista a dependência.

- [X] T001 Adicionar `zxing = "3.5.3"` e `zxing-core = { module = "com.google.zxing:core", version.ref = "zxing" }` em `gradle/libs.versions.toml` (sem versão solta em módulo)
- [X] T002 Adicionar `implementation(libs.zxing.core)` **apenas** em `core/data/build.gradle.kts`, onde vive `ZxingQrEncoder`; não declarar em `app/build.gradle.kts`, porque a app desenha a `QrMatrix` e não usa a biblioteca (ADR-023, plan.md §Structure) — NFR-4011
- [X] T003 [P] Registar a dependência em `docs/dependencias.md` §1 (finalidade "codificação de QR das etiquetas", versão 3.5.3, Apache-2.0, gratuito, plano de substituição do ADR-023) — R.5
- [X] T004 Medir o APK de release com a dependência integrada (`./gradlew :app:assembleRelease`) e registar bytes antes/depois em `docs/validacao.md`; confirmar que o desvio fica ≤ +1 % (medido no ADR: +16.384 bytes, +0,077 %) — R.13, NFR-4011

---

## Fase 2 — Incremento 2: núcleo de identificação (T005–T012)

**Objetivo**: payload `DCC1`, código Base32 Crockford e codificador de QR prontos e testados.
**Verificação independente**: testes JVM de formato e de ida-e-volta do QR passam sem Android.

- [X] T005 [P] Teste de contrato do payload em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/label/LabelPayloadCodecTest.kt`: aceita `DCC1:EX:<uuid>` e `DCC1:LC:<uuid>`; recusa `DCC9:` (`UnsupportedVersion`), tipo inválido, UUID inválido, separador extra (`MalformedPayload`), texto sem `DCC1` (`UnknownLabel`) — `contracts/label-format.md` §1, §3; T13
- [X] T006 [P] Teste do código de localização em `…/label/LabelCodeTest.kt`: mesmo UUID → mesmo código em duas execuções; formato `L-XXXX-XXXX`; alfabeto sem `I/L/O/U`; normalização de `O→0`, `I/L→1`, minúsculas e hífenes; 8 caracteres obrigatórios; teste de unicidade com 1.000 UUIDs com aviso de colisão — FR-4003, RN-11, T06
- [X] T007 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/label/LabelModels.kt`: `LabelPayload`, `LabelResolution` (`ExemplarFound`, `LocationFound`, `LocationArchived`, `ExemplarRetired`, `UnknownLabel`, `UnsupportedVersion`, `MalformedPayload`, `NotFound`, `InvalidCode`), `LabelField`, `LabelTemplate`, `LabelSheetConfig` (limites de `data-model.md` §2.4), `LabelPage`, `PlacedLabel`, `QrBlock`, `TextBlock`
- [X] T008 [P] Criar `…/label/LabelCode.kt`: Crockford codificar/normalizar/validar (primeiros 8 caracteres dos 16 bytes do UUID, Big-Endian) — FR-4003
- [X] T009 [P] Criar `…/label/QrEncoder.kt`: interface `fun encode(payload: String, sizePx: Int): QrMatrix` (matriz booleana, sem tipo de biblioteca no domínio) — NFR-4011
- [X] T010 Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/label/ZxingQrEncoder.kt`: `QRCodeWriter` com `BarcodeFormat.QR_CODE`, nível **M**, versão automática e `MARGIN` de 4 módulos (depende de T009)
- [X] T011 Criar `…/label/LabelPayloadCodec.kt`: formatar e parsear `DCC1:<EX|LC>:<uuid>` com os erros tipados de T005 (depende de T007)
- [X] T012 [P] Teste de ida-e-volta do QR em `core/data/src/test/kotlin/br/com/diecastcollector/data/label/QrRoundTripTest.kt`: `ZxingQrEncoder` gera matriz, decodificador zxing (escopo de teste) devolve exatamente o payload; nenhum `R$`, vírgula decimal, nome de localização ou texto livre no conteúdo — T08, SC-4004, SC-4007

---

## Fase 3 — Incremento 3: layout e modelos predefinidos (T013–T018)

**Objetivo**: `LabelSheetConfig` + itens → `List<LabelPage>` em milímetros, com paginação, truncamento e validações.
**Verificação independente**: testes JVM provam dimensões, número de páginas, truncamento e recusas, sem Compose nem PDF.

- [X] T013 [P] Teste do motor de layout em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/label/LabelLayoutEngineTest.kt`: 30 etiquetas de 50×30 mm → 2 páginas de 24; nenhuma etiqueta dividida; ordem esquerda→direita, topo→base; margens e espaçamento respeitados; recusa de etiqueta maior que a área útil e de margens sem espaço — FR-4023, FR-4032, SC-4006
- [X] T014 [P] Criar `…/label/LabelTemplates.kt`: 3 modelos de `data-model.md` §2.3 (Miniatura 50×30/24, Caixa 70×40/12, Estante 90×50/6) com campos ligados — FR-4019, FR-4020
- [X] T015 Criar `…/label/LabelLayoutEngine.kt`: configuração + itens → páginas; conversão mm/pt; reserva de zona quieta; guias de recorte quando não é folha adesiva; cálculo de `perPage` (depende de T007, T014)
- [X] T016 [P] Teste de modelos e composição de folha em `…/label/LabelTemplatesTest.kt`: quantidade por página de cada modelo, campos esperados, QR + código + nome + caminho/quantidade — T03, T04, T05, T20
- [X] T017 [P] Teste de legibilidade mínima em `…/label/LabelLayoutValidationTest.kt`: QR < 20 mm recusado com explicação; módulo ≥ 0,33 mm a 300 dpi; QR oculto exige código e vice-versa — RN-03, RN-04, FR-4012, T19
- [X] T018 [P] Teste de truncamento em `…/label/LabelTruncationTest.kt`: nome longo cortado com reticências e **código intacto**; `truncations` preenchido para a prévia sinalizar — FR-4024, FR-4031

---

## Fase 4 — Incremento 4: PDF e exportação por SAF (T019–T024)

**Objetivo**: PDF A4 vetorial gerado no aparelho, exportado por SAF, com progresso e 1.000 etiquetas sem bloquear a interface.
**Verificação independente**: testes de `:core:data` medem o PDF em pontos e o tempo de 1.000 etiquetas.

- [X] T019 [P] Teste de PDF em `core/data/src/test/kotlin/br/com/diecastcollector/data/label/PdfLabelWriterTest.kt`: página A4 (595,28 × 841,89 pt); etiqueta 50×30 mm medida nos pontos com tolerância ±0,5 mm; texto vetorial; QR desenhado por módulo; nada cortado na quebra — FR-4032, FR-4034, NFR-4004, T17, T18
- [X] T020 [P] Teste de desempenho em `…/label/PdfLabelPerformanceTest.kt`: 1.000 etiquetas em ≤ 20 s e memória estável (sem bitmap por página) — NFR-4002, NFR-4003, FR-4018, SC-4005
- [X] T021 Criar `…/label/PdfLabelWriter.kt` a partir de `List<LabelPage>`, sem bitmap intermediário (depende de T015) — PDF 1.4 escrito em Kotlin puro, como `PdfReportWriter`, porque `PdfDocument` não roda no Robolectric e NFR-4002 exige teste JVM (desvio registado em `docs/validacao.md`)
- [X] T022 Criar `…/label/LabelPdfExporter.kt`: gravação por SAF (`createDocument`), nome `etiquetas-diecast-AAAA-MM-DD-HHmmss.pdf`, callback de progresso, sem ficheiro temporário residual e sem gravação quando o seletor é cancelado — FR-4033, FR-4035, FR-4037
- [X] T023 Oferecer impressão pelo diálogo do sistema a partir do mesmo PDF em `app/src/main/java/br/com/diecastcollector/feature/labels/LabelPrint.kt`, sem impedir a exportação quando não há serviço de impressão — FR-4036, T21
- [X] T024 [P] Teste de falha e cancelamento de exportação em `…/label/LabelExportResultTest.kt`: sucesso, cancelamento e falha com causa distinta; seleção preservada; dados do acervo inalterados — FR-4035, NFR-4010

---

## Fase 5 — Incremento 5: seleção, configuração e prévia (T025–T033)

**Objetivo**: telas de seleção e de prévia com a mesma composição do PDF, nas três classes de janela.
**Verificação independente**: com exemplares e localizações cadastrados, gerar prévia de 30 etiquetas e exportar o PDF, sem usar a leitura.

- [X] T025 [P] [US4] Criar `app/src/main/java/br/com/diecastcollector/feature/labels/LabelPreviewCanvas.kt`: desenha `LabelPage` em Compose (dp por escala), sem calcular layout, com rótulos semânticos em QR, código e contagem — FR-4027, FR-4028, FR-4031, D-07
- [X] T026 [P] [US3] Criar `…/labels/LabelSessionStore.kt` (`@Singleton` em memória, `config` + `reset()`, sem disco) e `…/labels/LabelsViewModel.kt`: seleção como `EX:<id>`/`LC:<id>` com cópias 1–50 em `SavedStateHandle`; configuração lida e escrita no `LabelSessionStore` para sobreviver a sair da tela e voltar (cenário 4 da US4); contagem total, deteção de repetição e validação — FR-4013–FR-4017, FR-4021–FR-4023, FR-4026, D9
- [X] T027 [US3] Criar `…/labels/LabelSelectionScreen.kt`: lista com caixa de marcação, quantidade selecionada e de etiquetas, remoção de item, ação fixa no rodapé; compacta em coluna, expandida em lista-detalhe — FR-4013, FR-4014, FR-4017, NFR-4007
- [X] T028 [US4] Criar `…/labels/LabelPreviewScreen.kt`: prévia paginada, contagem de etiquetas/páginas/cópias, aviso de truncamento e de QR no mínimo, volta para ajustar sem perder configuração, exportação pelo `LabelPdfExporter` — FR-4027–FR-4030, FR-4032
- [X] T029 Registar as rotas `labels` e `labelPreview` em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`, com argumentos tipados e sem deep link (P-06)
- [X] T030 [P] Acrescentar rótulos e mensagens em `app/src/main/res/values/strings.xml`, incluindo a tabela de erros de `spec.md` §9.5 e o aviso de que a prévia simula papel claro — NFR-4006, NFR-4008
- [X] T031 [P] [US3] Teste Compose de seleção em `app/src/androidTest/java/br/com/diecastcollector/feature/labels/LabelSelectionTest.kt`: 30 itens → 30 etiquetas; repetição avisada; cópias somadas; remover item sem sair; seleção vazia desabilita a prévia — T02, T07, T15
- [X] T032 [P] [US4] Teste Compose de prévia em `…/labels/LabelPreviewTest.kt`: proporção correta, troca de página, volta sem perder configuração, contagem igual à do PDF exportado — T16, SC-4006
- [X] T033 [US4] Teste de tema em `…/labels/LabelPreviewThemeTest.kt`: prévia clara nos dois temas, interface ao redor seguindo o tema, aviso visível — NFR-4006, T24

---

## Fase 6 — Incremento 6: leitura de etiqueta e destinos (T034–T041)

**Objetivo**: ler QR ou digitar código e abrir o registo certo, com erros tipados; nada de regressão no código de barras.
**Verificação independente**: com etiquetas impressas de exemplar e de caixa, a leitura abre os dois destinos; entradas inválidas mostram a mensagem certa.

- [X] T034 [P] [US5] Teste do resolvedor em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/label/LabelResolverTest.kt`: `UnknownLabel`, `UnsupportedVersion`, `MalformedPayload`, `NotFound`, `InvalidCode`, `Archived`; validação antes de consultar; código digitado `HW-000123` e `L-7K3M-9QX2` — FR-4006, FR-4007, T13, T14
- [X] T035 [US1] Criar `…/label/LabelResolver.kt`: normalizar → validar versão/tipo/UUID → consultar → `LabelResolution`; caminho hierárquico sempre atual — RN-10, D-06
- [X] T036 [P] [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/labels/LabelScanViewModel.kt`: estado de leitura, resultado, mensagem por erro, sem escrita no banco
- [X] T037 [US1] Criar `…/labels/LabelScanScreen.kt` (sem foto estática: a captura pelo `capturePhoto` fica em T040): foto estática pelo mesmo `capturePhoto` do código de barras, campo de digitação sempre disponível, resultado e mensagens; compacta com campo abaixo, expandida com painel duplo — FR-4038, FR-4041, FR-4043, FR-4044, NFR-4007
- [X] T038 [US1] Registar a rota `labelScan` e o destino de exemplar em `AppNavHost.kt` (usa `EXEMPLAR_ID` existente) — FR-4039
- [X] T039 [US2] Ligar o destino de localização ao conteúdo existente em `app/src/main/java/br/com/diecastcollector/feature/locations/LocationContentsScreen.kt` e `.../LocationContentsViewModel.kt` (`LOCATION_ID`, itens + sublocalizações) e mostrar situação quando arquivada — FR-4040, RN-08, T12 ao conteúdo existente em `app/src/main/java/br/com/diecastcollector/feature/locations/LocationContentsScreen.kt` e `.../LocationContentsViewModel.kt` (`LOCATION_ID`, itens + sublocalizações) e mostrar situação quando arquivada — FR-4040, RN-08, T12
- [X] T040 [US1] Teste instrumentado de leitura em `app/src/androidTest/java/br/com/diecastcollector/feature/labels/LabelScanTest.kt`: QR gerado pelo app é lido pelo ML Kit (a partir de imagem, porque a câmara do emulador não foca um QR real) e abre o exemplar; código digitado abre o mesmo exemplar — T09, T10, SC-4002
- [X] T041 [P] [US5] Teste instrumentado de etiqueta inválida em `…/labels/LabelScanInvalidTest.kt`: QR de outro app, `DCC9:`, UUID inexistente, código curto; app não trava e mantém o campo editável — T13, T14

---

## Fase 7 — Incremento 7: histórico e pontos de entrada (T042–T047)

**Objetivo**: registar a geração em `history_entry` e abrir a geração a partir de onde o usuário já trabalha.
**Verificação independente**: gerar um lote grava as linhas certas; cada um dos 5 pontos de entrada abre a tela com a seleção preenchida.

- [X] T042 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/LabelRepository.kt` e `core/data/src/main/kotlin/br/com/diecastcollector/data/label/LabelRepositoryImpl.kt` + `core/data/src/main/kotlin/br/com/diecastcollector/data/di/LabelModule.kt`: um `history_entry` por elemento (`field = "label_printed"`, `new_value` = quantidade, `source = "label"`), em transação única do lote; nada de valor ou observação — FR-4045, FR-4046, D8
- [X] T043 Teste de histórico e integridade em `core/data/src/test/kotlin/br/com/diecastcollector/data/label/LabelHistoryTest.kt`: lote de 3 grava 3 linhas com quantidade correta; contagem e soma das tabelas do acervo iguais antes e depois; nenhuma linha em caso de falha — T23, NFR-4010, SC-4009
- [X] T044 [US6] Ação "Etiqueta" em `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarDetailScreen.kt` e "Etiquetar" em `.../ExemplarListScreen.kt`, com seleção pré-preenchida — FR-4047
- [X] T045 [US6] Ação "Etiquetar esta localização" em `app/src/main/java/br/com/diecastcollector/feature/locations/LocationContentsScreen.kt` e "Etiquetar itens" na árvore de `.../LocationsScreen.kt` — FR-4047
- [X] T046 [US6] Ação "Etiquetar resultados" em `app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt`, com filtro ativo, selecionando exatamente o que está na tela — FR-4047
- [X] T047 Busca por código digitado (`internal_code` e `L-…`) a partir do campo de leitura, reusando a busca integrada do Catálogo (spec 011) em `app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt`, com teste de `NotFound` em `app/src/androidTest/java/br/com/diecastcollector/feature/labels/LabelCodeSearchTest.kt` — FR-4048, FR-4005

> **Evidência (2026-12-14, incremento 7)**: `LabelPresetTest` 7 verdes (`:core:domain:test`); `LabelHistoryTest` 4 verdes (`:core:data:testDebugUnitTest`); `LabelCodeSearchTest` 4 verdes no emulador `hw_test` (`connectedDebugAndroidTest`). `:app:compileDebugKotlin` passou. Na T046 a ação ficou na linha de atalhos do Catálogo, não no cabeçalho: no cabeçalho o título «Catálogo» quebrava em duas linhas. Em 2026-12-15 passou para o menu de três pontos do topo, junto com «Ler etiqueta», e a barra de atalhos quebra em linhas sem rolagem horizontal (`CatalogShortcutsTest`, 4 verdes no emulador `hw_test`). Registo em `docs/validacao.md`.

---

## Fase 8 — Incremento 8: validação final e evidência (T048–T056)

**Objetivo**: fechar T01–T26, SC-4001–SC-4010 e as medições de R.13/R.12.
**Verificação independente**: `quickstart.md` executado de ponta a ponta num aparelho, com evidência em `docs/validacao.md`.

- [X] T048 [P] Testes de estabilidade em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/label/LabelStabilityTest.kt`: mudar nome, fabricante, série, condição, valor e `location_id` não altera payload nem código; etiqueta continua a abrir o mesmo registo — FR-4005, T11, T12, SC-4003
- [X] T049 [P] Teste de seleção com subárvore em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/label/LabelSubtreeSelectionTest.kt`: localização com sublocalizações pergunta e mostra a contagem de cada opção — FR-4013
- [X] T050 Teste de regressão da leitura de código de barras em `app/src/androidTest/java/br/com/diecastcollector/feature/recognition/BarcodeScanScreenTest.kt` e do fluxo de cadastro por código: comportamento idêntico, sem alteração de `core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/MlKitBarcodeProvider.kt` — FR-4050, SC-4010
- [X] T051 [P] Testes de classes de janela em `app/src/androidTest/java/br/com/diecastcollector/feature/labels/LabelWindowSizeTest.kt`: 360 dp, 600–839 dp, ≥ 840 dp, retrato e paisagem; nada cortado; ordem de foco igual à visual — T25, NFR-4007, VII.14
- [X] T052 [P] Testes de acessibilidade em `…/labels/LabelAccessibilityTest.kt`: rótulos de QR, código e contagem; alvos ≥ 48 dp; fonte a 200 % sem perder legibilidade — T26, NFR-4005
- [X] T053 Teste offline em `…/labels/LabelOfflineTest.kt`: gerar, pré-visualizar, exportar e ler com o aparelho sem rede e sem nova permissão — T22, FR-4042, NFR-4001
- [X] T054 Registar em `docs/validacao.md`: T01–T26, SC-4001–SC-4010, medidas de PDF e de legibilidade, com data, aparelho e capturas de claro/escuro
- [X] T055 Medir o arranque frio com o zxing presente (macrobenchmark existente) e registar em `docs/validacao.md`, completando a avaliação de R.13 do ADR-023
- [X] T056 Executar `quickstart.md` de ponta a ponta e anotar desvios; corrigir só o que for defeito, sem alargar o escopo

---

## Fase 9 — Cobertura complementar da análise (T057–T062)

**Objetivo**: fechar as lacunas encontradas em `/speckit-analyze` sem mudar requisitos aprovados. Cada tarefa indica a fase onde corre.

- [X] T057 [P] Definir e testar os limites de caracteres por campo em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/label/LabelTemplates.kt` e em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/label/LabelFieldLimitsTest.kt`: tabela de `data-model.md` §2.5 (Nome 28, Fabricante 22, Série 20, Caminho 30, Contagem 12, Tipo 14; código nunca truncado); o texto cortado cabe no campo em todos os modelos — FR-4024, FR-4031 (fase 3)
- [X] T058 [US4] Medir a prévia de 100 etiquetas em `app/src/androidTest/java/br/com/diecastcollector/feature/labels/LabelPreviewPerformanceTest.kt`: do toque em "Prévia" ao primeiro quadro completo em ≤ 2 s; layout pago uma vez por página; registrar o tempo em `docs/validacao.md` — NFR-4002 (fase 5)
- [X] T059 [P] Teste de privacidade do texto impresso em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/label/LabelPrivacyTest.kt`: em cada modelo, todos os `TextBlock` e o payload decodificado não contêm valor, preço, observação, nome de pessoa, loja, telefone, endereço, e-mail nem caminho de arquivo; só campos do registo entram — NFR-4009, RN-09, SC-4007 (fase 3)
- [X] T060 [P] Testes dos casos-limite em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/label/LabelEdgeCasesTest.kt`: exemplar sem localização gera etiqueta com a linha de localização **ausente** (não vazia, não com traço); localização raiz sem pai mostra o caminho igual ao próprio nome, sem separador — `data-model.md` §4, spec §edge cases (fase 3)
- [X] T061 Teste do diálogo de impressão em `app/src/androidTest/java/br/com/diecastcollector/feature/labels/LabelPrintTest.kt`: com serviço de impressão, o mesmo PDF abre o diálogo do sistema; sem serviço ou sem permissão, a exportação por SAF continua disponível e nada falha — FR-4036, FR-4037, T21 (fase 4)
- [X] T062 [US4] Teste de persistência da sessão em `app/src/androidTest/java/br/com/diecastcollector/feature/labels/LabelSessionTest.kt`: ajustar tamanho, voltar para o detalhe, abrir a tela de novo pelo mesmo ponto de entrada e confirmar o ajuste; girar o aparelho e confirmar seleção e ajuste; confirmar que nenhum ficheiro nem preferência foi gravado (P-01-A, FR-4025) — FR-4026, cenário 4 da US4 (fase 5)

---

## Dependências e ordem

```text
Inc 1 (T001–T004)
   └─► Inc 2 (T005–T012)
          └─► Inc 3 (T013–T018)
                 ├─► Inc 4 (T019–T024)
                 │      └─► Inc 5 (T025–T033)
                 │             └─► Inc 6 (T034–T041)
                 │                    └─► Inc 7 (T042–T047)
                 └────────────────────────┴─► Inc 8 (T048–T056)
```

A fase 9 é complementar: T057, T059 e T060 correm com a fase 3; T061 com a fase 4; T058 e T062 com a fase 5. Não mudam a ordem dos incrementos nem criam dependência nova.

- A fase 6 pode começar depois de T011 (payload pronto), em paralelo com as fases 3–5; a fase 7 só depois de 5 e 6.
- Dentro de cada fase: teste → modelo → serviço → tela → integração.
- `[P]` = ficheiros diferentes e sem tarefa pendente comum.

## Oportunidades de paralelismo

```bash
# Fase 2 — testes de formato e de código em paralelo
Task: "LabelPayloadCodecTest.kt" (T005)
Task: "LabelCodeTest.kt" (T006)

# Fase 5 — duas telas e as strings em paralelo
Task: "LabelPreviewCanvas.kt" (T025)
Task: "LabelsViewModel.kt" (T026)
Task: "strings.xml" (T030)

# Fase 8 — evidência independente
Task: "LabelStabilityTest.kt" (T048)
Task: "LabelWindowSizeTest.kt" (T051)
Task: "LabelAccessibilityTest.kt" (T052)
```

## Rastreabilidade — requisitos funcionais

| Requisito | Tarefas |
|---|---|
| FR-4001 | T007, T011, T027 |
| FR-4002 | T014, T027, T045 |
| FR-4003 | T006, T008, T026 |
| FR-4004 | T006, T042 |
| FR-4005 | T047, T048 |
| FR-4006 | T005, T035 |
| FR-4007 | T005, T035, T037 |
| FR-4008 | T005, T011, T012 |
| FR-4009 | T009, T010 |
| FR-4010 | T012, T040 |
| FR-4011 | T010, T017 |
| FR-4012 | T017, T026 |
| FR-4013 | T026, T049 |
| FR-4014 | T026, T027 |
| FR-4015 | T026, T031 |
| FR-4016 | T026, T031 |
| FR-4017 | T027 |
| FR-4018 | T020, T026 |
| FR-4019 | T014, T016 |
| FR-4020 | T014, T015 |
| FR-4021 | T015, T026 |
| FR-4022 | T015, T026 |
| FR-4023 | T013, T026 |
| FR-4024 | T018, T057 |
| FR-4025 | adiado (P-01-A): nenhuma tarefa, por decisão |
| FR-4026 | T026, T062 |
| FR-4027 | T025, T028 |
| FR-4028 | T025, T032 |
| FR-4029 | T027, T028 |
| FR-4030 | T028, T032 |
| FR-4031 | T025, T032 |
| FR-4032 | T019, T021, T028 |
| FR-4033 | T022 |
| FR-4034 | T015, T021 |
| FR-4035 | T022, T024 |
| FR-4036 | T023 |
| FR-4037 | T022 |
| FR-4038 | T037 |
| FR-4039 | T038 |
| FR-4040 | T039 |
| FR-4041 | T037 |
| FR-4042 | T053 |
| FR-4043 | T037, T038 |
| FR-4044 | T037 |
| FR-4045 | T042, T043 |
| FR-4046 | T042, T043 |
| FR-4047 | T044, T045, T046 |
| FR-4048 | T047 |
| FR-4049 | não se aplica: nenhum armazenamento novo (P-01-A, P-02-A); verificado em T043 |
| FR-4050 | T050 |

## Rastreabilidade — cenários de teste

| Cenário | Tarefas |
|---|---|
| T01 | T027, T040 |
| T02 | T031 |
| T03 | T016, T039 |
| T04 | T016, T039 |
| T05 | T016, T039 |
| T06 | T006, T048 |
| T07 | T031 |
| T08 | T012 |
| T09 | T040 |
| T10 | T040 |
| T11 | T048 |
| T12 | T039, T048 |
| T13 | T005, T034, T041 |
| T14 | T034, T041 |
| T15 | T031 |
| T16 | T032 |
| T17 | T019, T021 |
| T18 | T019 |
| T19 | T017 |
| T20 | T016 |
| T21 | T023, T061 |
| T22 | T053 |
| T23 | T043 |
| T24 | T033 |
| cenário 4 da US4 (ajuste após sair e voltar) | T062 |
| T25 | T051 |
| T26 | T052 |

Todos os 26 cenários têm tarefa. FR-4025 e FR-4049 ficam sem tarefa por decisão aprovada, não por omissão.

## Dependências das histórias

- **US1 (P1)** — etiquetar e achar uma miniatura: fases 2–6, MVP.
- **US2 (P1)** — identificar estante, prateleira e caixa: fase 6 (T039) sobre a base da fase 5.
- **US3 (P2)** — lote: fase 5 (T026–T031).
- **US4 (P2)** — modelo e tamanho: fases 3 e 5 (T014, T025, T028, T032, T033).
- **US5 (P2)** — etiqueta desconhecida: fase 6 (T034, T041).
- **US6 (P3)** — entradas: fase 7 (T044–T046); não bloqueia as demais.

## Estratégia de implementação

1. **MVP** = incrementos 1–2 + US1: etiqueta de miniatura gerada, exportada e lida (T001–T012, T019–T022, T025–T028, T034–T040). Validar com `quickstart.md` §2 antes de seguir.
2. **Entrega incremental**: US2 (fase 6 completa) → US3/US4 (fase 5 completa) → US5 → US6.
3. **Fecho**: fase 8, com evidência em `docs/validacao.md` e medições de R.13/R.12.

## Notas

- Nenhuma tarefa cria tabela, coluna, migração, permissão ou deep link.
- A fase 9 só fecha lacunas de teste e de limite de exibição; nenhum requisito aprovado foi alterado.
- Nenhuma tarefa altera `BarcodeScanScreen`, `MlKitBarcodeProvider`, `internal_code` ou `applicationId`.
- As fases 1 e 8 contêm as únicas tarefas de documentação e medição; as demais são código e teste.
- Commit por incremento, depois de os respetivos testes passarem.
