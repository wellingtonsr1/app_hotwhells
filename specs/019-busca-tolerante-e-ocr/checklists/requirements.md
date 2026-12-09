# Specification Quality Checklist: Busca tolerante e decisão do OCR

**Purpose**: Validar completude e qualidade da especificação antes do plano
**Created**: 2026-12-08
**Feature**: [spec.md](../spec.md)

## Content Quality

- [x] No implementation details (languages, frameworks, APIs)
- [x] Focused on user value and business needs
- [x] Written for non-technical stakeholders
- [x] All mandatory sections completed

## Requirement Completeness

- [x] No [NEEDS CLARIFICATION] markers remain
- [x] Requirements are testable and unambiguous
- [x] Success criteria are measurable
- [x] Success criteria are technology-agnostic (no implementation details)
- [x] All acceptance scenarios are defined
- [x] Edge cases are identified
- [x] Scope is clearly bounded
- [x] Dependencies and assumptions identified

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria
- [x] User scenarios cover primary flows
- [x] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification

## Notes

- **FR-1909**: decidido em 2026-12-08 **remover** o OCR de embalagem (provedor, parser e
  dependência), mantendo o código de barras. A decisão está em D-02 e nas US2/FR-1909–1913.
- Todos os itens do checklist passam; a spec está pronta para `/speckit-clarify` (opcional)
  ou `/speckit-plan`.
- A referência a nomes de recursos internos do índice foi mantida apenas no contexto do
  problema; os requisitos falam em comportamento observável.

## Implementation status (2026-12-09)

Atualizado depois do fechamento da spec. Só entra como **Atendido** o que tem evidência
registrada; onde a prova vem de uma rodada anterior da task list, a coluna diz isso.

Legenda: *rodada 2026-12-09* = `build-logs/t1108-search.log` (unidade, 23 testes, 0 falhas)
e `build-logs/t1110-perf-numbers.txt` (aparelho, 10.000 exemplares, 5/5 verdes);
*(TNNN)* = rodada anterior registrada na task list correspondente; não reexecutada em
2026-12-09.

| Requisito | Situação | Evidência |
|---|---|---|
| FR-1901 — termo com hífen/dois-pontos/barra encontra o item | Atendido | `buildSearchMatch` em `core/data/.../search/SearchQuery.kt`; `SearchQueryTest.separadoresViramTermosIndependentesComPrefixo` (`F* 150*`, `GT* R*`, `1* 64*`); `CatalogSearchFlowTest.hifenNoNomeEReconhecidoNaBusca` (T016) |
| FR-1902 — cada sequência alfanumérica é um termo próprio, com prefixo | Atendido | `SearchQueryTest` (6 testes, rodada 2026-12-09); `SearchRepositoryTest` 12 testes |
| FR-1903 — acento e caixa preservados | Atendido | `SearchQueryTest.caixaEAcentoNaoSaoAlteradosNaPreparacao`; `SearchPerformanceTest.buscaSemAcentoEncontraRegistroAcentuado` |
| FR-1904 — termos parciais e várias palavras em qualquer ordem | Atendido | `SearchQueryTest.separadoresRepetidosEEspacosSaoIgnorados` (`Skyline* R34*`); `SearchRepositoryTest` |
| FR-1905 — separadores repetidos/espaços ignorados | Atendido | `SearchQueryTest` (`F--150` → `F* 150*`, `  GT-R  ` → `GT* R*`) |
| FR-1906 — termo só com separadores volta à listagem normal | Atendido | `SearchQueryTest.termoSemSequenciaAlfanumericaDevolveNulo` (`---`, `::`, espaços, vazio → `null`); `CatalogSearchFlowTest.termoSemLetrasNemNumerosVoltaAListagemNormal` (T016) |
| FR-1907 — sem alterar índice, esquema, dados, ordem ou filtros | Atendido | `git diff` do 019 sem schema/migração; `SearchIndexTest` verde (T002); a mudança está só em `SearchQuery.kt` e nas duas chamadas de `SearchRepositoryImpl` |
| FR-1908 — mesmo comportamento para Catálogo, sugestões e manual | Atendido (T016) | Mesma função usada em `observeResults`/`variantIds`; `HelpSearchTest` e suíte `Manual*` verdes na rodada T016 |
| FR-1909 — provedor, parser, injeção e dependência removidos | Atendido | `core/data/.../recognition/` só com `MlKitBarcodeProvider.kt` e `BitmapSampling.kt`; `mlkit-text` fora de `build.gradle.kts` e `libs.versions.toml`; nota em `docs/dependencias.md` |
| FR-1910 — código de barras intacto | Atendido (T015/T016) | `RecognitionProviderTest` e fluxo de código de barras verdes nas rodadas registradas |
| FR-1911 — nenhuma tela promete OCR; rótulo só histórico | Atendido | Busca textual sem textos de OCR em `strings.xml`/telas; `RecognitionReviewSheet.kt:305-312` mantém o rótulo só para ler `recognition_result` antigo |
| FR-1912 — sem código de OCR órfão | Atendido | `rg` de `MlKitTextProvider`, `PackagingTextParser`, `@TextRecognition` e `mlkit-text` só acha documentos históricos (`docs/avaliacao-app.md`, `docs/auditoria-geral-2026-12-04.md`, specs antigas) |
| FR-1913 — sem mudança de banco, migração, `applicationId` ou nome | Atendido | Diff do 019 sem `schema`, `db/migration` ou `AndroidManifest.xml` |
| NFR-1901 — busca até 300 ms com 10.000 exemplares | Atendido | 39 ms busca FTS, 77 ms filtros combinados (rodada 2026-12-09); 359 ms listagem e 206 ms ordenação, dentro dos limites de 1 s |
| NFR-1902 — offline, sem permissão nova, sem telemetria | Atendido | `SearchQuery` é função pura sobre o termo; consulta FTS local; nenhuma permissão ou dependência nova no diff |
| NFR-1903 — nenhum teste mantido removido ou afrouxado | Atendido | `RecognitionProviderTest` perdeu só os casos de OCR (T012); contagens atuais 6 + 12 + 5 em `:core:data` e 5 no aparelho, todas verdes |
| NFR-1904 — busca sem bloquear a thread nem perder caracteres | Atendido (T016) | `CatalogViewModel` mantém o `debounce` no termo e o repositório devolve `Flow`; teste de tela do Catálogo verde na rodada T016 |
| SC-1901/SC-1902 — `F-150`/`GT-R`/`1:64` e casos antigos | Atendido | `SearchQueryTest` + `SearchRepositoryTest` (13 referências aos três nomes); rodada 2026-12-09 |
| SC-1903 — sem falso-positivo | Atendido | `SearchRepositoryTest`: item com só `F` ou só `150` não aparece para `F-150` |
| SC-1904 — meta de 300 ms medida | Atendido | Tabela em `docs/validacao.md`, seção «Spec 019» |
| SC-1905/SC-1906 — sem OCR órfão nem promessa na interface | Atendido | Itens FR-1909 a FR-1912 acima |
| SC-1907 — suíte mantida verde | Atendido (T016) | Rodada registrada em `tasks.md`; unidade reexecutada em 2026-12-09 |
| SC-1908 — `F150`/`GTR` continuam sem correspondência | Atendido | `SearchQueryTest.termoSemSeparadorContinuaUmUnicoPrefixo` e caso equivalente em `SearchRepositoryTest` |

**Riscos e pendências**: (1) o tamanho de APK foi comparado com um build `unsigned` de
`0a5488b`, porque a árvore temporária não tinha `keystore.properties` — a assinatura ocupa
poucos KB e não muda a conclusão; (2) a forma concatenada (`F150`, `GTR`) segue fora do
escopo, como a própria spec declara; (3) os números de busca são de emulador, não de
aparelho físico.
