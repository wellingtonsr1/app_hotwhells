# Implementation Plan: Etiquetas e identificação física da coleção

**Branch**: `023-etiquetas-identificacao` | **Date**: 2026-12-14 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/023-etiquetas-identificacao/spec.md` (esclarecida em 2026-12-14; P-01–P-05, P-07 e P-09 aprovadas na alternativa A, P-06 e P-08 aceites pela recomendação)

## Summary

Gerar, pré-visualizar, exportar em PDF A4 e ler etiquetas de exemplar e de localização sem criar segundo sistema de identificação e sem tabela nova:

1. **Sem schema**: exemplar usa `internal_code` e `exemplar.id`; localização usa `location.id` (QR) e o código dele derivado em Base32 Crockford. Nenhuma migração (P-01-A, P-02-A).
2. **QR gerado no aparelho** com `com.google.zxing:core` 3.5.3, atrás de `QrEncoder`; impacto medido em R.13 de **+16.384 bytes** no APK release (ADR-023).
3. **Uma composição de página** em milímetros no domínio, consumida pela prévia (Compose) e pelo PDF (`PdfDocument`), o que garante que a prévia é o arquivo (D-07).
4. **PDF A4 via SAF**, no padrão do relatório de inventário, com geração em segundo plano para 1.000 etiquetas.
5. **Leitura própria** que reusa a captura e o ML Kit, com resolução determinística e erros tipados; nada de `RecognitionProposal`.
6. **Histórico** na trilha existente (`history_entry`, `source = "label"`), sem log paralelo.
7. **Entradas no fluxo atual**: detalhe do exemplar, lista de exemplares, conteúdo da localização, árvore de localizações e Catálogo filtrado.

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM 17

**Primary Dependencies**: Room 2.6.1, Hilt 2.53.1, Compose BOM 2025.01.00 + Material 3, `androidx.documentfile` (SAF), `android.graphics.pdf.PdfDocument`, `com.google.mlkit:barcode-scanning` 17.3.0 (decodificação); **nova**: `com.google.zxing:core` 3.5.3, declarada **só em `:core:data`** e usada só por `ZxingQrEncoder` (ADR-023); a `:app` desenha a `QrMatrix` e não depende da biblioteca

**Storage**: nenhuma tabela e nenhuma coluna nova; Room schema continua **5**. Única escrita nova: linhas em `history_entry`.

**Testing**: JUnit + Robolectric (`:core:data`), testes JVM de domínio (`:core:domain`) para código, payload, layout e resolução, Compose UI Test instrumentado (`:app`) para telas, PDF, tema e classes de janela.

**Target Platform**: Android API 26+, `compileSdk`/`targetSdk` 36, offline, sem permissão nova (câmera já declarada).

**Project Type**: aplicativo Android multi-módulo (`:app`, `:core:domain`, `:core:data`, `:core:ui`).

**Performance Goals**: prévia de 100 etiquetas ≤ 2 s; PDF de 1.000 etiquetas ≤ 20 s em segundo plano (NFR-4002); geração de QR individual em ordem de milissegundos; busca por código digitado < 300 ms (R.7).

**Constraints**: sem rede, sem conta, sem deep link (P-06), sem impressora térmica nem PNG (P-04/P-05), sem tabela de modelos (P-01-A), sem segundo cadastro de caixa (P-08), sem alterar `BarcodeScanScreen`, `internal_code`, `applicationId` ou identidade visual.

**Scale/Scope**: ~8 arquivos de produção em `:core:domain`, ~5 em `:core:data`, ~9 em `:app`; 2 telas novas (seleção/configuração e prévia) + 1 tela de leitura; 5 pontos de entrada existentes; 26 cenários de teste (T01–T26).

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio | Verificação | Status |
|---|---|---|
| I.1–I.2 — Modelo/Variante/Exemplar não se fundem | A etiqueta referencia `exemplar.id`/`location.id`; nenhuma entidade nova, nenhuma fusão | Passa |
| I.4 — identificador estável | O QR carrega o UUID existente; o código do exemplar é o `internal_code` já único | Passa |
| I.8 — histórico append-only | Reusa `history_entry`; nenhum log novo | Passa |
| I.10–I.11 — migração e valores | Nenhuma migração, nenhum valor monetário na etiqueta | Passa |
| II.1–II.4 — módulos e fronteiras | Layout, códigos e resolução no domínio; PDF, SAF e zxing em `:core:data`; UI só desenha | Passa |
| II.5 — reutilização antes de duplicar | Reusa `internal_code`, árvore de `location`, `MlKitBarcodeProvider`, `history_entry`, padrão SAF do relatório e busca do Catálogo | Passa |
| III.5/III.7–III.8 — superfície e privacidade | Sem deep link, sem permissão nova, sem telemetria, QR sem dado pessoal | Passa |
| IV.4/IV.6 — feedback e acessibilidade | Erros tipados com mensagem pt-BR; alvos ≥ 48 dp; rótulos semânticos em QR e prévia | Passa |
| V.1–V.10 — testes e evidência | 26 cenários mapeados; registro em `docs/validacao.md` | Passa |
| VI.10 — offline | Codificação, PDF e leitura 100 % locais; app continua sem internet | Passa |
| VI.11 — identidade local | Tudo por UUID do banco local | Passa |
| VII.2–VII.14 — classes de janela | Tabela de responsividade da spec por tela/etapa; teste em 360 dp e tablet, retrato e paisagem | Passa |
| R.4–R.5 — decisão e dependência registradas | ADR-023 com alternativas, licença, tamanho medido e substituição | Passa |
| R.9 — permissões mínimas | Câmera já existente, pedida em contexto; recusa mantém digitação | Passa |
| R.12 — ciclo de vida | PDF em segundo plano, com progresso, sem bloquear a thread principal | Passa |
| R.13 — tamanho e startup | Medido: +16.384 bytes (+0,077 %) no APK release; startup medido na tarefa de validação | Passa |

Nenhuma violação; `Complexity Tracking` não se aplica.

## Project Structure

### Documentation (this feature)

```text
specs/023-etiquetas-identificacao/
├── plan.md                       # este arquivo
├── research.md                   # fase 0 (D1–D10)
├── data-model.md                 # fase 1
├── quickstart.md                 # fase 1
├── contracts/
│   ├── label-format.md           # payload, código, erros, legibilidade
│   ├── label-page.md             # composição de página, validações, exportação
│   └── label-resolution.md       # leitura e resolução tipada
├── checklists/requirements.md
├── spec.md
└── tasks.md                      # /speckit-tasks (não criado aqui)
docs/adr-023-codificador-qr.md    # ADR da dependência (R.4/R.5/R.13)
```

### Source Code (repository root)

```text
core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── label/LabelModels.kt              # NOVO: payload, código, resolução, modelo, configuração
├── label/LabelCode.kt                # NOVO: Base32 Crockford (codificar/normalizar)
├── label/LabelPayloadCodec.kt        # NOVO: formatar/parsear DCC1 (erros tipados)
├── label/LabelLayoutEngine.kt        # NOVO: mm → LabelPage (paginação, truncamento, validação)
├── label/LabelTemplates.kt           # NOVO: 3 modelos predefinidos
├── label/QrEncoder.kt                # NOVO: interface de codificação de matriz
├── label/LabelResolver.kt            # NOVO: texto → LabelResolution
├── usecase/LabelUseCases.kt          # NOVO: selecionar, resolver, gerar lote, registrar histórico
└── repository/LabelRepository.kt     # NOVO: leitura de itens e escrita do histórico

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── label/ZxingQrEncoder.kt           # NOVO: QRCodeWriter → BitMatrix (único uso do zxing)
├── label/PdfLabelWriter.kt           # NOVO: LabelPage → PdfDocument (A4, 300 dpi)
├── label/LabelPdfExporter.kt         # NOVO: gravação do PDF por SAF, nome e progresso
├── label/LabelRepositoryImpl.kt      # NOVO: consultas por código/ID + history_entry
├── di/LabelModule.kt                 # NOVO: bindings Hilt
└── db/...                            # sem alteração (nenhuma tabela nova)

app/src/main/java/br/com/diecastcollector/
├── feature/labels/
│   ├── LabelSelectionScreen.kt        # NOVO: seleção + configuração (classes de janela)
│   ├── LabelPreviewScreen.kt          # NOVO: prévia + exportação
│   ├── LabelPreviewCanvas.kt          # NOVO: renderizador Compose do LabelPage
│   ├── LabelScanScreen.kt             # NOVO: foto/digitação + resultado
│   ├── LabelPrint.kt                  # NOVO: diálogo de impressão do sistema (opcional)
│   ├── LabelSessionStore.kt           # NOVO: configuração da sessão, só em memória (@Singleton)
│   ├── LabelsViewModel.kt             # NOVO: seleção em SavedStateHandle + configuração do store
│   └── LabelScanViewModel.kt          # NOVO: resolução e estado de erro
├── navigation/AppNavHost.kt           # rotas novas: labels, labelPreview, labelScan
├── feature/catalog/…                  # ação "Etiquetar" (detalhe, lista, resultados)
├── feature/locations/…                # ação "Etiquetar localização/ itens"
└── res/values/strings.xml             # rótulos e mensagens pt-BR

core/ui/…                              # sem componente novo obrigatório; reusa components existentes
```

**Structure Decision**: a composição e as regras ficam em `:core:domain` (testáveis na JVM, sem Android); o que toca Android (PDF, SAF, zxing) fica em `:core:data`; as telas em `:app/feature/labels`, seguindo o padrão das features existentes. Nenhum módulo novo.

## Fase 0 — Research (concluída)

Ver [research.md](./research.md): D1 codificador, D2 formato, D3 código derivado, D4 composição única, D5 PDF, D6 leitura, D7 código do exemplar, D8 histórico, D9 estado da tela, D10 teste sem aparelho. Sem `NEEDS CLARIFICATION`.

## Fase 1 — Design (concluída)

- [data-model.md](./data-model.md): elementos lidos sem alteração, `history_entry` como única escrita, entidades derivadas, máquina de estados, contrato de resolução.
- [contracts/label-format.md](./contracts/label-format.md), [contracts/label-page.md](./contracts/label-page.md), [contracts/label-resolution.md](./contracts/label-resolution.md).
- [quickstart.md](./quickstart.md): cenários de validação ponta a ponta.
- [ADR-023](../../docs/adr-023-codificador-qr.md): dependência do codificador, com medição.

## Ordem de implementação (entrada para `/speckit-tasks`)

| # | Incremento | Entrega verificável | Requisitos |
|---|---|---|---|
| 1 | Dependência + ADR + inventário | zxing no catálogo e em `:core:data`; linha em `docs/dependencias.md`; build e APK medidos | NFR-4011, R.4/R.5/R.13 |
| 2 | Núcleo de identificação | `LabelPayloadCodec`, `LabelCode`, testes de formato e estabilidade | FR-4003–FR-4008, T06, T08, T13 |
| 3 | Layout e modelos | `LabelLayoutEngine`, `LabelTemplates`, testes de dimensão, paginação e truncamento | FR-4019–FR-4024, T18, T20 |
| 4 | PDF e SAF | `PdfLabelWriter`, exportação, 1.000 etiquetas em segundo plano | FR-4032–FR-4037, T17, NFR-4002–4004 |
| 5 | Seleção e prévia | telas de seleção/configuração e prévia, com classes de janela | US3, US4, US6, T02, T15, T16, T24–T26 |
| 6 | Leitura | `LabelScanScreen`, `LabelResolver`, rotas e destinos | US1, US2, US5, T09–T14 |
| 7 | Histórico e entradas | `history_entry`, ações nos 5 pontos de entrada, busca por código | FR-4045–FR-4048, T23 |
| 8 | Validação final | T01–T26, `docs/validacao.md`, medições de R.13 e de performance | SC-4001–SC-4010 |

Dependências entre incrementos: 1 → 2 → 3 → 4 → 5 → 6 → 7 → 8, com 6 podendo começar depois de 2 (o resolver só precisa do formato).

## Medições a registrar (R.13, R.12, NFR-4002)

| Medição | Método | Limite |
|---|---|---|
| APK release com zxing | `:app:assembleRelease` + `ls -l` | ≤ +1 % (medido +0,077 %) |
| Startup frio sem etiqueta em uso | macrobenchmark existente | sem regressão acima da variância registrada |
| Prévia de 100 etiquetas | teste instrumentado com cronômetro | ≤ 2 s |
| PDF de 1.000 etiquetas | teste de performance em `:core:data` | ≤ 20 s, memória estável |
| Busca por `internal_code` | teste de performance do Catálogo | < 300 ms |

## Complexity Tracking

Não se aplica: nenhuma violação de princípio, nenhuma tabela nova, nenhum módulo novo.
