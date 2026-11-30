# Implementation Plan: Fotografias na tela Duplicados

**Branch**: `009-fotos-duplicados` | **Date**: 2026-11-30 | **Spec**: `specs/009-fotos-duplicados/spec.md`

**Input**: Feature specification from `specs/009-fotos-duplicados/spec.md`

## Summary

Exibir, em cada grupo da tela Duplicados, a mesma foto principal que o Catálogo já mostra. A foto é adicionada à projeção `DuplicateGroup` e é escolhida pela mesma subconsulta de prioridade de `VariantDao.observeSummaries()`, dentro da consulta única que já monta os grupos. A apresentação reutiliza `ItemThumbnail` sem alteração. Nenhum esquema, dependência ou regra de duplicados muda.

## Technical Context

**Language/Version**: Kotlin 2.1.0, Android `minSdk` 26 / `compileSdk` 36

**Primary Dependencies**: Jetpack Compose (Material 3), Hilt, Room, Coil (`AsyncImage`), Coroutines/Flow

**Storage**: Room; caminho relativo da foto em `photo.path`, arquivo em `filesDir`

**Testing**: JUnit + Robolectric em `:core:data`; testes instrumentados de Compose já existentes para a tela

**Target Platform**: Android (celular, tablet e janelas adaptativas)

**Project Type**: aplicativo móvel multi-módulo (`app`, `core:domain`, `core:data`, `core:ui`)

**Performance Goals**: uma única consulta reativa para a lista; nenhuma consulta por linha; rolagem fluida

**Constraints**: sem mudança de esquema/migração/dependência; offline; sem regra de negócio em Composable

**Scale/Scope**: um cartão por variante duplicada; miniatura de 64 dp; 1–3 colunas por classe de janela

## Constitution Check

*GATE: Must pass before and after design.*

| Artigo | Verificação | Resultado |
|---|---|---|
| I.2 | Contagem de exemplares permanece derivada (`exemplars.size`), nunca armazenada | PASS |
| I.6 / I.9 | Foto ausente é `NULL`, não caminho inventado; nada é sobrescrito | PASS |
| II.2 | Foto é projeção de leitura no domínio; nenhuma regra no Composable | PASS |
| IV.4 / IV.6 | Marcador sem imagem e descrição semântica; contraste pelo tema | PASS |
| V.1 / V.4 | Novo teste de consulta + testes existentes preservados | PASS |
| VII.2 / VII.14 | Composição declarada para compacta/média/expandida; teste de responsividade existente | PASS |
| R.1 / R.2 | Continua relacional; imagem fora do banco (apenas caminho) | PASS |
| NFR-503 | Sem N+1: foto vem na consulta de duplicados | PASS |

Nenhuma violação; nenhuma justificativa de complexidade necessária.

## Análise de reutilização do padrão do Catálogo

O Catálogo monta o cartão assim:

1. `CatalogViewModel` observa `VariantDao.observeSummaries()`, que devolve `VariantSummaryRow.primaryPhotoPath` pela subconsulta:

   ```sql
   (SELECT p.path
    FROM photo p
    JOIN exemplar e ON e.id = p.exemplar_id
    WHERE e.variant_id = v.id
    ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at
    LIMIT 1)
   ```

2. `VariantCard` envolve `ItemThumbnail(photoPath = variant.primaryPhotoPath, ...)` e o texto em um `Row`.

A tela Duplicados passa a fazer exatamente o mesmo:

1. `DuplicateDao.observeDuplicates()` recebe **a mesma subconsulta** (alias `pe` para não colidir com o `e` externo), devolvendo `DuplicateExemplarRow.primaryPhotoPath`.
2. `DuplicateRepositoryImpl` usa `first.primaryPhotoPath` para montar `DuplicateGroup.primaryPhotoPath`.
3. `DuplicateGroupCard` monta um `Row` com `ItemThumbnail` à esquerda e `Column(weight(1f))` à direita, com título e contagem.

Assim, a origem, a prioridade, o cache (`AsyncImage`), o recorte, o canto, o tamanho e o marcador sem foto são os mesmos do Catálogo. Não há mecanismo paralelo.

## Project Structure

### Documentation (this feature)

```text
specs/009-fotos-duplicados/
├── spec.md
├── plan.md
├── tasks.md
├── analysis.md
└── checklists/requirements.md
```

### Source Code (repository root)

```text
core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/DuplicateModels.kt
core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/DuplicateDao.kt
core/data/src/main/kotlin/br/com/diecastcollector/data/repository/DuplicateRepositories.kt
app/src/main/java/br/com/diecastcollector/feature/duplicates/DuplicatesScreen.kt
app/src/main/java/br/com/diecastcollector/ui/components/ItemThumbnail.kt   # reutilizado, sem alteração
core/data/src/test/kotlin/br/com/diecastcollector/data/repository/DuplicateQueryTest.kt
```

**Structure Decision**: mantém a arquitetura existente de módulos. A mudança toca a projeção de domínio, a consulta Room, o mapeador do repositório e o Composable da tela — o caminho normal de uma projeção de leitura.

## Decisões

| ID | Decisão | Justificativa |
|---|---|---|
| D-01 | Reutilizar a subconsulta de foto do Catálogo, e não criar uma consulta separada de fotos | Garante a mesma imagem nas duas telas e evita divergência de prioridade |
| D-02 | Adicionar `primaryPhotoPath` a `DuplicateGroup` como projeção de leitura | Segue o padrão de `VariantSummary`; nada é persistido |
| D-03 | Reutilizar `ItemThumbnail` sem alteração | Mesmo carregamento, cache, placeholder, descrição e ampliação do Catálogo |
| D-04 | Layout `Row` com miniatura e `Column(weight(1f))` | Mesma composição do cartão do Catálogo; texto quebra em telas estreitas |
| D-05 | Sem mudança de esquema, migração, dependência ou regra de negócio | A foto já existe na tabela `photo`; a feature é só apresentação |
| D-06 | Teste de consulta cobre foto principal e ausência de foto | Verifica a regra de prioridade sem depender de emulador |

## Complexity Tracking

Nenhuma violação da constituição. A mudança é uma projeção de leitura em quatro arquivos e um teste.
