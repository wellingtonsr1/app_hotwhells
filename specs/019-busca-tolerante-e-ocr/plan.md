# Implementation Plan: Busca tolerante e remoção do OCR

**Branch**: `019-busca-tolerante-e-ocr` | **Date**: 2026-12-08 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/019-busca-tolerante-e-ocr/spec.md`

## Summary

Duas entregas independentes:

1. **Busca tolerante (AF-06):** corrigir a preparação do termo digitado para que cada
   sequência alfanumérica vire um prefixo de busca, como o índice já faz. `F-150` passa a
   consultar `f* 150*` em vez de `f150*`; acentos, caixa e prefixos continuam iguais.
   Nenhuma mudança de índice, esquema, tela ou contrato de resultados.
2. **Remoção do OCR (AF-03):** remover `MlKitTextProvider`, `PackagingTextParser`, a ligação
   `@TextRecognition`, o qualificador e a dependência `mlkit-text`, mantendo o código de
   barras. `RecognitionSource.OCR` permanece apenas para ler registros históricos do banco
   (`source` é string e o mapper usa `valueOf`), o que evita migração destrutiva.

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM 17

**Primary Dependencies**: Room/SQLite FTS4, Hilt, Compose/Material 3, ML Kit barcode
(permanece); ML Kit text-recognition (remover)

**Storage**: Room local; nenhuma mudança de esquema ou migração

**Testing**: JUnit + Robolectric (`:core:data`), Compose UI Test instrumentado (`:app`),
testes de unidade JVM para a tokenização

**Target Platform**: Android (API 26+), offline

**Project Type**: aplicativo Android multi-módulo (`:app`, `:core:data`, `:core:domain`)

**Performance Goals**: busca em até 300 ms para 10.000 exemplares (meta provisória R.7,
medida pelo teste de performance existente)

**Constraints**: sem rede, sem permissão nova, sem dependência nova, sem alterar
`applicationId`/nome, sem remover testes de comportamento mantido

**Scale/Scope**: 2 arquivos de produção removidos, 1 função de consulta ajustada, 1
dependência e 1 binding removidos; nenhuma tela nova

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio | Verificação | Status |
|---|---|---|
| II.5 — reutilização antes de duplicar | A correção fica na preparação do termo já usada por `SearchRepositoryImpl`; nenhuma busca paralela. O OCR não é substituído por segunda arquitetura. | Passa |
| IV.4 — feedback de sucesso/falha | A busca mantém os estados atuais (lista, nenhum resultado); a remoção não cria fluxo silencioso. | Passa |
| V.4 — testes não afrouxados | Testes de busca e código de barras permanecem; testes exclusivos do OCR removido saem com o recurso e dão lugar à verificação de ausência. Nenhum teste de comportamento mantido é alterado. | Passa com ressalva registrada |
| V.10 — evidência real | Medição de busca e tamanho do APK antes/depois, comandos e saídas em `docs/validacao.md`. | Passa |
| VI.10 — offline | Nenhuma chamada de rede; a remoção diminui o pacote. | Passa |
| VII.2/VII.5 — classes de janela | A busca não muda layout; a remoção não expõe tela. Teste instrumentado de busca continua cobrindo C/M/E. | Passa |
| R.5 — dependências registradas | `docs/dependencias.md` ganha a nota de remoção do `mlkit-text` e o registro do `mlkit-barcode` que permanece. | Passa |
| R.7 — meta provisória | 300 ms/10k permanece como meta medida, não presumida. | Passa |

Nenhuma violação justificável; sem necessidade de `Complexity Tracking`.

## Project Structure

### Documentation (this feature)

```text
specs/019-busca-tolerante-e-ocr/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/search-query.md
└── tasks.md              # /speckit-tasks
```

### Source Code (repository root)

```text
core/data/src/main/kotlin/br/com/diecastcollector/data/
├── repository/SearchRepositoryImpl.kt        # usa a preparação do termo
├── search/SearchQuery.kt                     # NOVO: tokenização testável
├── recognition/MlKitTextProvider.kt          # REMOVER
├── recognition/PackagingTextParser.kt        # REMOVER
└── di/
    ├── DatabaseModule.kt                     # remove binding @TextRecognition
    └── RecognitionQualifiers.kt              # remove anotação TextRecognition

core/data/build.gradle.kts                    # remove libs.mlkit.text
gradle/libs.versions.toml                     # remove mlkit-text e mlkitText
docs/dependencias.md                          # nota de remoção + registro do barcode

core/data/src/test/kotlin/br/com/diecastcollector/data/
├── search/SearchQueryTest.kt                 # NOVO: unidade da tokenização
├── repository/SearchRepositoryTest.kt        # casos F-150, GT-R, 1:64
└── recognition/RecognitionProviderTest.kt    # mantém código de barras; remove OCR

app/src/androidTest/java/br/com/diecastcollector/
└── feature/catalog/CatalogSearchScreenTest.kt  # busca ponta a ponta (se necessário)
```

**Structure Decision**: a correção é de domínio de dados (`:core:data`) e não toca a UI. A
remoção do OCR é confinada a `:core:data` + catálogo de versões + documentação, com os testes
instrumentados existentes de busca servindo de regressão.

## Phase 0 — Research (resumo; detalhes em [research.md](./research.md))

- **R-01** — Tokenizar a consulta por caracteres não alfanuméricos, emitindo `token*` para
  cada sequência e justapondo os termos (conjunção implícita do FTS4).
- **R-02** — Não suportar a forma concatenada (`F150`) nesta etapa; registrar como limitação.
- **R-03** — Extrair a preparação do termo para uma função interna testável, reutilizada pelo
  repositório; testes de unidade cobrem a tabela de exemplos e a suíte Robolectric cobre o
  banco real.
- **R-04** — Inventário de remoção do OCR, incluindo o que **não** sai: `RecognitionSource.OCR`
  e o rótulo de revisão permanecem para leitura de registros históricos (`valueOf`).
- **R-05** — Medir o tamanho do APK de release antes/depois e registrar a diferença.

## Phase 1 — Design (resumo; detalhes em [data-model.md](./data-model.md) e
[contracts/search-query.md](./contracts/search-query.md))

- **Consulta**: contrato de exemplos `entrada → termo preparado → resultado esperado`.
- **Sem modelo novo**: nenhuma entidade, atributo ou migração; o índice e o `recognition_result`
  permanecem como estão.
- **Compatibilidade**: registros antigos com `source = "OCR"` continuam legíveis.

## Dependências e ordem de execução

| Etapa | Depende de | Observação |
|---|---|---|
| Tokenização + testes de unidade | — | P; pode começar já |
| Casos Robolectric/instrumentados de busca | Tokenização | Mesma entrega |
| Remoção do OCR e dependência | — | Independente da busca; mesma entrega |
| Medição de APK e evidências | Remoção | Fecha AF-03 |
| Registro em `docs/dependencias.md` e `docs/validacao.md` | Busca + remoção | Fecha R.5/V.10 |

## Riscos e mitigação

| Risco | Mitigação |
|---|---|
| Regressão em acentos/prefixos | Suíte existente verde + tabela comparativa antes/depois |
| Falso-positivo por exigir só uma parte do termo | Manter conjunção (espaço) e testar `F-150` contra item só com `F` ou só `150` |
| Termos só com separadores | Retorno nulo → listagem normal; teste dedicado |
| Remoção quebrar código de barras | Teste do fluxo de código de barras e revisão antes/depois |
| Remoção de `OCR` do enum quebrar histórico | Manter o valor do enum; documentar como compatibilidade |
| APK não reduzir o esperado | Medir e registrar o valor real, sem prometer número |

## Critérios de saída do plano

- Contrato da consulta fechado e testável sem conhecer a implementação.
- Inventário de remoção do OCR completo, com o que permanece e por quê.
- Nenhum `NEEDS CLARIFICATION` no plano.
- Pronto para `/speckit-tasks`.
