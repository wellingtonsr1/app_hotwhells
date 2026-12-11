# Implementation Plan: Identificação e classificação de raridades

**Branch**: `021-classificacao-raridades` | **Date**: 2026-12-10 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/021-classificacao-raridades/spec.md` (esclarecida em 2026-12-10)

## Summary

Adicionar classificação de raridades sem tocar no modelo Modelo/Variante/Exemplar: um catálogo local de tipos, associação N:N com a variante (Error Car opcionalmente no exemplar), situação e fontes independentes, histórico na trilha existente, indicador e filtro no Catálogo, recorte no relatório de inventário e suporte a importação/exportação/backup.

Abordagem técnica:

1. **Schema v5 aditivo**: cinco tabelas novas (`rarity_type`, `rarity_type_manufacturer`, `rarity_classification`, `rarity_source`, `rarity_classification_photo`). Nenhuma coluna existente muda; nenhuma variante é reescrita.
2. **Unicidade por alvo** com dois índices únicos parciais criados no `CALLBACK` (mesmo padrão do `index_variant_fingerprint_active`): um para classificações de variante, outro para as vinculadas a exemplar.
3. **Seed idempotente** dos tipos predefinidos no `CALLBACK.onOpen`, com IDs estáveis, em vez de dados de migração. Tipos desativados pelo usuário não são reativados.
4. **Domínio novo em `:core:domain`** (`RarityRepository`, modelos e casos de uso) com as regras de situação/fonte/consolidação testáveis sem Android.
5. **Catálogo**: projeção leve de "selos" por variante (consulta separada, sem inflar `observeSummaries`) e filtro em memória sobre o pipeline atual; a pesquisa por tipo reaproveita o conjunto de resultados existente, sem reconstruir o FTS4.
6. **Relatório**: contagens com `COUNT(DISTINCT variant_id)` por tipo e por dimensão; XLSX/PDF ganham seções de raridade e o CSV de inventário ganha colunas por exemplar.
7. **Backup/importação**: novas tabelas entram em `TABLES`/`MERGE_ORDER`; CSV ganha três colunas opcionais, com situação aplicada ao conjunto importado e idempotência por tipo + alvo.

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM 17

**Primary Dependencies**: Room 2.6.1 (SQLite), Hilt 2.53.1, Jetpack Compose (BOM 2025.01.00) + Material 3; sem dependência nova

**Storage**: Room local, schema atual v4 → **v5**; `core/data/schemas/` exportado; fotos continuam em arquivo privado por exemplar

**Testing**: JUnit + Robolectric (`:core:data`), testes JVM de domínio (`:core:domain`), Compose UI Test instrumentado (`:app`), `room-testing` para migração/DAO

**Target Platform**: Android API 26+, `compileSdk`/`targetSdk` 36, offline-first

**Project Type**: aplicativo Android multi-módulo (`:app`, `:core:domain`, `:core:data`, `:core:ui`)

**Performance Goals**: filtro de raridade no Catálogo em < 1 s com 10.000 exemplares (R.7/SC-3023); selos carregados junto da lista sem consulta por item

**Constraints**: sem rede, sem permissão nova, sem dependência nova, sem alterar `fingerprint`, `applicationId` ou identidade visual; cadastro convencional não ganha campo obrigatório; classificação não escreve valores financeiros

**Scale/Scope**: 5 tabelas novas, 1 migração, ~10 arquivos de produção em `:core:data`, ~8 em `:core:domain`, ~10 em `:app`; 5 telas tocadas (Catálogo, ficha de variante, ficha de exemplar, detalhe do modelo, Ajustes) + 1 tela nova de gestão de tipos; 24 cenários de teste

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio | Verificação | Status |
|---|---|---|
| I.1–I.2 — Modelo/Variante/Exemplar não se fundem | A classificação referencia variante e, opcionalmente, exemplar; nenhuma entidade é fundida ou copiada | Passa |
| I.3 — duplicidade por variante | Classificação não entra no `fingerprint` nem no agrupamento de duplicados (RN-05) | Passa |
| I.4 — identificador estável | Todas as tabelas novas usam UUID (ou ID estável de seed) como PK | Passa |
| I.8 — histórico append-only | Reutiliza `history_entry`; nenhuma tabela de histórico nova | Passa |
| II.5 — reutilização antes de duplicar | Reaproveita fotos do exemplar, histórico, pipeline de busca do Catálogo, relatório e backup existentes | Passa |
| III — privacidade | Dados 100% locais; nenhuma URL é baixada | Passa |
| IV.4/IV.6 — feedback e acessibilidade | Estados de erro/sucesso definidos; selos e filtros com rótulo acessível | Passa |
| V.1–V.10 — testes e evidência | 24 cenários, testes de migração/roundtrip e registro em `docs/validacao.md` | Passa |
| VI.2–VI.3 — fabricante-agnóstico | Famílias e tipos não pressupõem Hot Wheels; aplicabilidade por fabricante é opcional | Passa |
| VI.10 — offline | Nenhuma chamada de rede; seed e referências são locais | Passa |
| VII.2–VII.14 — classes de janela | Filtro em bottom sheet, chips que quebram linha, teste em 360 dp/tablet e fonte 200% | Passa |
| R.7 — meta de desempenho | Filtro em memória e selos em consulta única; medição no teste de performance do Catálogo | Passa |
| R.8 — schema exportado | Migração 4→5 + JSON exportado, seguindo o padrão das migrações 1→4 | Passa |

Nenhuma violação; `Complexity Tracking` não se aplica.

## Project Structure

### Documentation (this feature)

```text
specs/021-classificacao-raridades/
├── plan.md                         # este arquivo
├── research.md                     # Phase 0
├── data-model.md                   # Phase 1
├── quickstart.md                   # Phase 1
├── contracts/
│   ├── rarity-classification.md    # regras de domínio, estados e contrato de UI
│   └── rarity-import-export.md     # formato CSV e roundtrip/backup
├── checklists/requirements.md
├── spec.md
└── tasks.md                        # /speckit-tasks
```

### Source Code (repository root)

```text
core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── model/RarityModels.kt                       # NOVO: tipo, classificação, fonte, filtros
├── repository/RarityRepository.kt              # NOVO: contratos de leitura/escrita
├── usecase/RarityUseCases.kt                   # NOVO: salvar/remover/consolidar classificação
├── usecase/RarityRules.kt                      # NOVO: fonte elegível, situação mais forte, dedupe
├── usecase/MergeVariantsUseCase.kt             # passa a consolidar classificações
└── usecase/SplitVariantUseCase.kt              # preserva classificações do exemplar movido

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── db/entity/RarityTypeEntity.kt               # NOVO
├── db/entity/RarityClassificationEntity.kt     # NOVO
├── db/entity/RaritySourceEntity.kt             # NOVO
├── db/entity/RarityClassificationPhotoEntity.kt# NOVO
├── db/entity/RarityTypeManufacturerEntity.kt   # NOVO
├── db/dao/RarityDao.kt                         # NOVO
├── db/AppDatabase.kt                           # v5, migração 4→5, índices parciais, seed
├── db/RaritySeed.kt                            # NOVO: tipos predefinidos idempotentes
├── repository/RarityRepositoryImpl.kt          # NOVO
├── repository/SupportRepositories.kt           # merge de variantes consolida classificações
├── repository/ExemplarRepositoryImpl.kt        # exclusão encerra Error Cars com histórico
├── repository/ReportsRepository.kt             # seções de raridade
├── db/dao/ItemDao.kt                           # consultas de relatório e selos (projeção)
├── importexport/CsvImportService.kt            # colunas opcionais de classificação
├── importexport/CsvImportPipeline.kt           # KNOWN_COLUMNS e validação do CSV
├── importexport/ReportWriters.kt               # múltiplas tabelas já suportadas
├── storage/FileBackupService.kt                # TABLES/MERGE_ORDER/PRIMARY_KEYS
└── di/DatabaseModule.kt                        # binding do novo repositório

app/src/main/java/br/com/diecastcollector/
├── feature/catalog/CatalogViewModel.kt         # selos + filtro por tipo/situação
├── feature/catalog/CatalogScreen.kt            # selo no cartão, ação de filtro, estado vazio
├── feature/catalog/RarityBadge.kt              # NOVO: selo discreto e acessível
├── feature/catalog/RarityFilterSheet.kt        # NOVO
├── feature/catalog/VariantFormScreen.kt        # seção "Classificações" (edição)
├── feature/catalog/VariantFormViewModel.kt     # carrega/salva classificações
├── feature/catalog/ExemplarDetailScreen.kt     # Error Car do exemplar
├── feature/catalog/ModelDetailScreen.kt        # resumo de variantes classificadas
├── feature/settings/SettingsScreen.kt          # entrada "Tipos de raridade"
├── feature/settings/RarityTypesScreen.kt       # NOVO: gestão de tipos
└── feature/reports/ReportsScreen.kt            # texto/estado do relatório (sem tela nova)

core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/
└── (RarityDao.kt)                              # observações, contagens e filtros

core/data/schemas/.../5.json                    # NOVO: schema exportado
app/src/test/.../feature/catalog/...            # testes de ViewModel do filtro
app/src/androidTest/.../feature/catalog/...     # testes Compose de catálogo/ficha
core/data/src/test/.../db/RarityMigrationTest.kt# NOVO
core/data/src/test/.../repository/RarityRepositoryTest.kt  # NOVO
core/data/src/test/.../importexport/RarityImportExportTest.kt # NOVO
core/domain/src/test/.../usecase/RarityRulesTest.kt # NOVO
```

**Structure Decision**: o domínio concentra regras (fonte elegível, dedupe, situação mais forte), os dados concentram SQL/migração/seed/importação/backup e o app apenas apresenta e filtra. Nenhuma regra de raridade fica em Composable. As fotos de evidência são referências a `photo` existente; nenhum arquivo é copiado.

## Phase 0 — Research (resumo; detalhes em [research.md](./research.md))

- **R-01** — Unicidade por alvo via dois índices únicos parciais no `CALLBACK`; sem coluna de chave derivada.
- **R-02** — Seed no `CALLBACK.onOpen` com `INSERT OR IGNORE`, IDs estáveis (`rarity-th` etc.) e descrições/características do `data-model.md` §4.1; não na migração.
- **R-03** — Pesquisa por tipo no Catálogo: união do resultado FTS existente com correspondência em memória dos nomes de tipo; não alterar colunas/triggers do FTS4.
- **R-04** — Selos em consulta separada (`variantId → resumo`), não em `observeSummaries`, evitando multiplicação de linhas por classificação.
- **R-05** — Semântica do filtro: OU entre tipos e entre situações; E entre dimensões; variante aparece uma vez.
- **R-06** — Relatório: `COUNT(DISTINCT variant_id)` por tipo; Error Car contado por exemplar e fora dos totais de variante; CSV por exemplar, XLSX/PDF com seções.
- **R-07** — CSV: colunas `raridades`, `raridade_situacao`, `raridade_fonte`; situação/fonte aplicadas ao conjunto; idempotência por tipo + alvo.
- **R-08** — Backup: incluir as 5 tabelas em `TABLES`/`MERGE_ORDER`; IDs de seed estáveis tornam a mesclagem idempotente; `search_index` continua derivado.
- **R-09** — Histórico: `entity_type = "rarity_classification"`, campos `type`, `status`, `source`, `data`, `deleted`.
- **R-10** — Merge/split: consolidar no repositório, na mesma transação; split move apenas classificações de escopo exemplar.
- **R-11** — Classificação só depois de a variante existir; no cadastro novo, o caminho é salvar e abrir "Classificações" na ficha (evita IDs temporários).
- **R-12** — Error Car entra pela ficha do exemplar, não pelo formulário da variante.
- **R-13** — Selo neutro com contagem + situação no rótulo acessível; sem cor por família no cartão.
- **R-14** — Desempenho: uma consulta de selos + filtro/união em memória, medidos no cenário de 10.000 exemplares.

## Phase 1 — Design (resumo; detalhes em [data-model.md](./data-model.md) e contratos)

- **Modelo de dados**: 5 tabelas, índices, FKs, invariantes e transições de situação (ver [data-model.md](./data-model.md)).
- **Contrato de domínio/UI**: comandos, validações, mensagens e comportamento do filtro (ver [contracts/rarity-classification.md](./contracts/rarity-classification.md)).
- **Contrato de importação/exportação**: colunas, exemplos e regras de arredondamento (ver [contracts/rarity-import-export.md](./contracts/rarity-import-export.md)).
- **Sem mudança** em: `Variant.fingerprint`, `VariantSummary` (os selos são projeção adicional), esquema financeiro, tabela `photo`, manual.

## Dependências e ordem de execução

| Etapa | Depende de | Observação |
|---|---|---|
| P1 — Modelos e regras de domínio + testes | — | Independente; pode começar já |
| P2 — Schema v5, entidades, DAO, seed, migração + testes | P1 (nomes/contratos) | Fecha integridade antes da UI |
| P3 — Repositório e casos de uso (salvar/remover) + histórico | P2 | Base para todas as telas |
| P4 — Seção de classificação na ficha da variante / Error Car no exemplar | P3 | Entrega o MVP (US1/US4) |
| P5 — Selos, filtro e pesquisa no Catálogo | P3 | US3; depende de P2 para projeção |
| P6 — Relatórios | P2/P3 | US5 |
| P7 — Importação, exportação e backup | P2/P3 | US5; inclui roundtrip |
| P8 — Gestão de tipos em Ajustes | P3 | Administração do catálogo |
| P9 — Merge/split, tema, responsividade, performance e evidências | P4–P8 | Fecha T19–T24 |

## Riscos e mitigação

| Risco | Mitigação |
|---|---|
| Migração 4→5 corromper acervo | DDL aditivo, migração testada com Room `MigrationTestHelper`, backup antes, schema exportado |
| Índices parciais não validados pelo Room | Seguir o padrão já usado no fingerprint (criar no `CALLBACK`, remover antes da validação) e testar inclusão/duplicidade |
| Seed reativar tipo desativado | `INSERT OR IGNORE` apenas insere; nunca faz `UPDATE` de `is_active` |
| Selos multiplicarem linhas do Catálogo | Projeção separada + agregação em memória; teste com 10 tipos em uma variante |
| Filtro degradar a lista | Índice em memória por `variantId`, filtro O(n) e teste de performance com 10.000 exemplares |
| Pesquisa por tipo divergir do FTS | União determinística e teste de interseção com termo existente; limitar aos mesmos `CATALOG_SEARCH_LIMIT` |
| Relatório contar duas vezes | `COUNT(DISTINCT variant_id)` por tipo/dimensão e teste com múltiplas classificações |
| Backup mesclar tipos duplicados | IDs estáveis de seed + chave primária; teste de restauração em banco vazio e em banco com tipos |
| Importação confirmar sem fonte válida | Validação no domínio; linha inválida gera erro localizado, não grava classificação confirmada |
| Merge perder classificações | Consolidação transacional com situação mais forte e histórico das duas; T22 |
| Escopo crescer para IA/valor | Fora de escopo registrado; nenhuma tabela/campo financeiro é tocado |

## Critérios de saída do plano

- Modelo de dados e contratos fechados, sem `NEEDS CLARIFICATION`.
- Migração, seed, backup e importação com regras explícitas e testáveis.
- Nenhuma dependência nova e nenhuma alteração de campo financeiro.
- Pronto para `/speckit-tasks`.
