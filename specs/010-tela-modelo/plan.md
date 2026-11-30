# Implementation Plan: Tela de modelo

**Branch**: `010-tela-modelo` | **Date**: 2026-11-30 | **Spec**: [`spec.md`](./spec.md)

**Input**: especificação `010-tela-modelo` (Draft, FR-801–FR-833, NFR-801–NFR-804, SC-801–SC-807) e Constituição v1.3.0.

> **Natureza desta fase**: planejamento. Nenhum arquivo de produção foi alterado. As tarefas detalhadas estão em `tasks.md`; este documento fixa abordagem, arquivos, contratos, ordem e critérios de verificação.

> **Scripts do Spec Kit**: `.specify/scripts/powershell/setup-plan.ps1` não pôde ser executado (`pwsh` não está instalado neste ambiente). Os dados que ele produziria foram derivados do estado real: `FEATURE_SPEC = specs/010-tela-modelo/spec.md`, `IMPL_PLAN = specs/010-tela-modelo/plan.md`, `FEATURE_DIR = specs/010-tela-modelo`, branch lógica `010-tela-modelo` (o repositório está em `main`, e a feature segue o padrão documental das specs 001–009 — sem branch Git própria). `.specify/extensions.yml` não existe, então não há hooks pré ou pós-plano.

## Summary

A spec pede um nível de navegação que hoje não existe: a **tela do modelo**. O modelo tem dados e formulário, as variantes têm edição e exemplares, mas nada representa o modelo como destino. A implementação é de **leitura e navegação**, sem esquema, migração, dependência, formulário ou regra de negócio nova.

Quatro frentes, todas verificadas no código:

1. **Dados**: uma projeção de variantes **filtrada por modelo** com foto principal e contagem de exemplares possuídos, no mesmo SQL do catálogo (`ItemDao.observeSummaries`), e leitura reativa do modelo por id (`CarModelDao.observeById`). O cabeçalho precisa de fabricante e veículo real: duas leituras pontuais (`findById`), não do catálogo inteiro.
2. **Navegação**: destino `catalog/model/{modelId}/detail` (o sufixo `/detail` é obrigatório — `catalog/model/{modelId}` já é o formulário de modelo), com `variantId` opcional para identificar a variante de origem. O cartão do acervo passa a abrir a tela do modelo; a lista de exemplares ganha «Ver modelo» sem perder «Editar modelo».
3. **Tela**: `ModelDetailScreen` + `ModelDetailViewModel` em `app/feature/catalog`, com cabeçalho de leitura e lista adaptativa de variantes; cada linha oferece «Editar variante», «Adicionar exemplar» e toque para abrir os exemplares. Nenhum formulário é reimplementado.
4. **Verificação**: teste de consulta em `core:data` (uma consulta por modelo, foto e contagem corretas, arquivadas fora), testes JVM do ViewModel e testes instrumentados de tela, responsividade e acessibilidade.

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM 17

**Primary Dependencies atuais**: Compose BOM `2025.01.00`, Navigation Compose, Hilt 2.53.1, Room 2.6.1, Coil; `AdaptiveGrid`, `FormColumn`, `FlowChipGroup`, `ItemThumbnail` e `LocalWindowSizeClass` já existentes no projeto

**Nova dependência**: **nenhuma** (R.4, R.5)

**Storage**: Room **v4**, **nenhuma migração**. Apenas consultas de leitura em `variant`, `car_model`, `manufacturer`, `real_vehicle`, `exemplar` e `photo`. Nenhuma coluna, índice ou tabela nova

**Testing**: JUnit4 + Robolectric em `:core:data` (`Room.inMemoryDatabaseBuilder`), JVM puro com fakes para o ViewModel (`app/src/test`), Compose UI Test em `app/src/androidTest` com `WindowSizeFrame`/`WindowSizeRule`/`DeviceWindow` para classes de janela, Lint `:app:lintDebug`

**Target Platform**: Android `minSdk 26`, `targetSdk 36`; celular (a partir de 360 dp), tablet e dobrável; retrato e paisagem

**Project Type**: aplicativo Android multi-módulo (`app`, `core:domain`, `core:data`, `core:ui`, `benchmark`)

**Performance Goals**: abrir o modelo com até 50 variantes em < 1 s (NFR-801, meta provisória R.7); **uma** consulta reativa para a lista, com foto e contagem incluídas — 0 consultas por linha (SC-803)

**Constraints**: offline (VI.10); pt-BR com textos em `strings.xml` (IV.1, FR-832); sem esquema, migração, backup, `applicationId` ou dependência (FR-828); suíte existente verde sem afrouxar testes (FR-833, V.4); classes de janela compacta/média/expandida (VII.2, VII.14); toque mínimo 48 dp e TalkBack (IV.6, VII.10)

**Scale/Scope**: 33 FRs, 4 NFRs, 7 SCs; **13 arquivos de produção** (2 em `core:domain`, 5 em `core:data` e 6 em `app` — dos quais **2 novos**: `ModelDetailScreen.kt` e `ModelDetailViewModel.kt`); `ExemplarListViewModel.kt` aparece na estrutura apenas como referência, sem alteração (D-08). **10 arquivos de teste** novos ou estendidos. `core:domain` muda em **três assinaturas de leitura** (`VariantRepository.observeSummariesByModel`, `CarModelRepository.observeById`, `RealVehicleRepository.findById`) e **um campo de projeção** (`VariantSummary.modelId`). Nenhuma regra de escrita muda

## Constitution Check

*GATE: passa antes da Fase 0 e é revalidado após o desenho.*

| Princípio | Como o plano atende | Situação |
|---|---|---|
| I.1–I.2 (modelo → variante → exemplar) | A tela apenas **lê** as três entidades na hierarquia correta; nenhuma fusão | PASSA |
| I.4 (identificador estável, nome corrigível) | Edição continua em `ModelForm`/`VariantEdit` sobre ids estáveis; a tela não grava | PASSA |
| I.9 (desconhecido é `NULL`/«não informado») | Campo ausente vira «não informado» na apresentação, nunca `""`/`0`/sentinela | PASSA |
| II.2 (regra no domínio) | ViewModel só combina leituras; nenhuma regra de negócio na tela | PASSA |
| II.4 (SQL parametrizado) | `@Query` com binding de `modelId`; nenhuma concatenação de entrada | PASSA |
| II.5 (sem duplicação) | Reuso de `ItemThumbnail`, `AdaptiveGrid`, `FormColumn`, rotas e telas existentes; a projeção de lista é compartilhada entre catálogo e modelo | PASSA |
| II.6 (testável sem UI) | ViewModel testado em JVM com fakes; consulta testada em Robolectric | PASSA |
| IV.3 (exemplares ≠ modelos) | Contagem de exemplares e total de variantes rotulados separadamente | PASSA |
| IV.4/IV.6 (feedback, acessibilidade) | Snackbar após edição do modelo; alvos ≥ 48 dp; semântica nas miniaturas e botões | PASSA |
| V.1/V.2/V.4/V.10 (verificação) | Testes de dados, JVM e instrumentados por classe de janela; nenhum teste removido | PASSA |
| VI.10 (offline) | Nenhuma chamada externa; tudo local | PASSA |
| VII.2/VII.3/VII.14 (classes de janela) | `AdaptiveGrid` e `Adaptive`, derivados do contêiner (sem `DisplayMetrics`); verificação em 360/700/1.000 dp | PASSA |
| R.7/R.12 (volume, thread) | Lista sob demanda no `LazyVerticalGrid`; consulta reativa única; sem trabalho na thread principal | PASSA |
| R.4/R.5 (decisão e dependência) | Nenhuma dependência; decisões de rota, projeção e destino do cartão registradas aqui e na spec | PASSA |

Sem violações a justificar em *Complexity Tracking*.

## Project Structure

### Documentação (esta feature)

```text
specs/010-tela-modelo/
├── spec.md              # requisitos (4 histórias, FR-801…FR-833)
├── plan.md              # este documento
├── checklists/
│   └── requirements.md  # validação de qualidade da spec (já existente)
└── tasks.md             # Fase 2 (/speckit-tasks)
```

Não há `research.md`, `contracts/` nem `data-model.md` separados: todas as dúvidas técnicas foram resolvidas em inspeção de código e estão registradas nas seções **Decisões técnicas** e **Contrato de dados e navegação** abaixo, no mesmo formato enxuto adotado pela spec 009. Não existe interface externa (API, CLI, formato de arquivo) a contratar — o contrato desta feature é de navegação e de apresentação.

### Código (estrutura existente)

```text
core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── model/VariantSummary.kt            # + modelId (origem da navegação do cartão)
└── repository/CatalogRepositories.kt  # + observeSummariesByModel, + observeById (CarModel),
                                       # + findById (RealVehicle); nenhuma assinatura existente muda

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── db/dao/ItemDao.kt                  # VariantSummaryRow + model_id; consulta por modelo
├── db/dao/CatalogDao.kt               # CarModelDao.observeById, RealVehicleDao.findById
└── repository/
    ├── SupportRepositories.kt         # VariantRepositoryImpl: mapeamento compartilhado e lista por modelo
    ├── CatalogRepositoryImpl.kt       # CarModelRepositoryImpl.observeById
    └── RealVehicleRepositoryImpl.kt   # findById
app/src/main/java/br/com/diecastcollector/
├── navigation/AppNavHost.kt           # + Destination.ModelDetail, + ModelForm de volta com confirmação
├── feature/catalog/
│   ├── CatalogScreen.kt               # cartão entrega modelo + variante ao destino
│   ├── ExemplarListScreen.kt          # + «Ver modelo» ao lado de «Editar modelo»
│   ├── ExemplarListViewModel.kt       # (sem mudança de estado; a tela já tem modelId)
│   ├── ModelDetailScreen.kt           # NOVO: cabeçalho, lista, estados vazio/ausente/arquivado
│   └── ModelDetailViewModel.kt        # NOVO: modelo + fabricante + veículo real + variantes
app/src/main/res/values/strings.xml    # textos novos e reuso de model_form_* / incomplete_*

core/data/src/test/kotlin/br/com/diecastcollector/data/
├── repository/VariantRepositoryTest.kt   # estendido: lista por modelo, foto, contagem, arquivadas
└── repository/CarModelRepositoryTest.kt  # estendido: observeById reativo e modelo arquivado
app/src/test/java/br/com/diecastcollector/feature/catalog/
└── ModelDetailViewModelTest.kt           # NOVO: cabeçalho, ausências, vazio, não encontrado
app/src/androidTest/java/br/com/diecastcollector/feature/catalog/
├── ModelDetailScreenTest.kt              # NOVO: conteúdo, ações distintas, marcador, destaque
├── ModelDetailEditFlowTest.kt            # NOVO: editar modelo pela tela, confirmação e volta
├── ModelDetailActionsTest.kt             # NOVO: ações por linha e contagem após adicionar
├── ModelDetailResponsiveTest.kt          # NOVO: 360/700/1.000 dp, fonte 200%, temas, rotação
├── ModelDetailAccessibilityTest.kt       # NOVO: semântica, alvos ≥ 48 dp, ordem de foco
├── CatalogScreenTest.kt                  # ajustado: toque entrega modelo + variante
└── ExemplarNegotiationResponsiveTest.kt  # ajustado: «Ver modelo» presente, «Editar modelo» mantido
```

**Structure Decision**: mantém a arquitetura atual (II.1–II.4, VII.13). A tela nova fica no módulo de feature já existente (`feature/catalog`), porque compartilha ViewModel, rotas e componentes com o catálogo e não introduz domínio próprio. Nenhum módulo novo.

## Decisões técnicas

### D-01 — Rota `catalog/model/{modelId}/detail`

`catalog/model/{modelId}` já é `Destination.ModelForm`; duas rotas com o mesmo padrão fariam o `NavHost` resolver uma pela outra — exatamente o motivo documentado em `VariantEdit` (`/edit`). A rota de leitura recebe sufixo próprio e um argumento opcional para a variante de origem:

```kotlin
public data object ModelDetail :
    Destination("catalog/model/{${RouteArgs.MODEL_ID}}/detail?${RouteArgs.VARIANT_ID}={${RouteArgs.VARIANT_ID}}") {
    public fun routeFor(modelId: String, highlightVariantId: String? = null): String =
        if (highlightVariantId.isNullOrBlank()) "catalog/model/$modelId/detail"
        else "catalog/model/$modelId/detail?${RouteArgs.VARIANT_ID}=$highlightVariantId"
}
```

- **Por quê `variantId` na rota, e não em memória**: FR-812 e FR-827 exigem que a variante de origem continue identificada após rotação/recriação. A rota é recriada pelo `SavedStateHandle`; um `remember` não sobreviveria.
- **Alternativa rejeitada**: abrir a tela pelo `modelId` guardado no `VariantSummary` sem rota própria para a variante. Perderia o destaque em qualquer recriação de janela.
- **Alternativa rejeitada**: consultar a variante para descobrir o modelo dentro da tela. Criaria uma abertura sem contexto e uma consulta extra para uma informação que o chamador já tem.

### D-02 — Projeção de variantes por modelo no SQL

`ItemDao.observeByModel` devolve entidades sem foto e sem contagem; a projeção completa só existe para o catálogo inteiro. A tela precisa da mesma projeção **filtrada por `model_id`**, em uma única consulta reativa (SC-803):

- `VariantSummaryRow` ganha `@ColumnInfo(name = "model_id") modelId: String` — a coluna já é necessária para o cartão do acervo saber qual modelo abrir.
- Nova consulta `observeSummariesByModel(modelId)` com o **mesmo** corpo de `observeSummaries` (junções, subconsulta de foto com `ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at LIMIT 1`, contagem `status = 'OWNED'`) e `AND v.model_id = :modelId`.
- As duas consultas compartilham o texto do `SELECT … FROM … JOIN …` por constantes `private const val` no arquivo do DAO; a ordem e a subconsulta de foto existem uma vez só. **Verificação obrigatória na primeira compilação**: se o KSP/Room rejeitar a concatenação de constantes na anotação `@Query`, as duas anotações passam a repetir o SQL literalmente, com comentário cruzado — a decisão e o motivo ficam registrados na tarefa.
- `VariantRepositoryImpl` extrai um `VariantSummaryRow.toSummary()` privado, usado pelas duas listas; `VariantRepository` ganha `observeSummariesByModel(modelId)`.

**Alternativa rejeitada**: filtrar `observeSummaries()` em memória por modelo. Carregaria o catálogo inteiro (contraria FR-830) e observaria toda alteração do acervo.

**Alternativa rejeitada**: montar a lista combinando `observeByModel` + `observePrimaryPathsByVariant` + contagem por variante. Seria 1 + 1 + N consultas e quebraria SC-803.

### D-03 — `VariantSummary.modelId` no fim, com default nulo

O campo entra **depois** de `primaryPhotoPath` com `val modelId: String? = null`. Motivo: `VariantSummary` é construída posicionalmente em 7 arquivos (previews e testes de aparência) e a projeção é sempre preenchida pelo repositório; um default evita alterar chamadas que não têm relação com esta feature. O cartão do catálogo só navega quando `modelId != null` — estado impossível pela consulta, mas tratado sem inventar destino.

### D-04 — Cabeçalho reativo com uma leitura por registro

- `CarModelDao.observeById(id): Flow<CarModelEntity?>` (sem filtro de arquivamento: o modelo arquivado precisa ser exibido em modo somente leitura, FR do edge case) e `CarModelRepository.observeById`.
- Fabricante e veículo real não têm fluxo por id. `ManufacturerRepository.findById` e o novo `RealVehicleRepository.findById` são chamados **depois de cada emissão** do modelo, com `flatMapLatest`, para que uma edição de nome/escala/veículo atualize o cabeçalho sem recarga manual (FR-820).
- **Alternativa rejeitada**: `observeActive()` de modelos ou `observeAll()` de veículos. Carregaria listas inteiras para exibir um registro (FR-830).

### D-05 — ViewModel de apresentação, sem caso de uso

`ModelDetailViewModel` recebe `SavedStateHandle`, `CarModelRepository`, `VariantRepository`, `ManufacturerRepository` e `RealVehicleRepository`. Estado único:

```kotlin
data class ModelDetailUiState(
    val modelId: String = "",
    val modelName: String = "",
    val manufacturerName: String? = null,
    val scale: String? = null,
    val bodyType: String? = null,
    val material: String? = null,
    val countryOfManufacture: String? = null,
    val notes: String? = null,
    val realVehicle: RealVehicle? = null,
    val variants: List<VariantSummary> = emptyList(),
    val highlightVariantId: String? = null,
    val archived: Boolean = false,
    val notFound: Boolean = false,
    val loading: Boolean = true,
) {
    val variantCount: Int get() = variants.size
    val exemplarCount: Int get() = variants.sumOf { it.exemplarCount }
    val hasDetails: Boolean get() = listOfNotNull(bodyType, material, countryOfManufacture, notes).isNotEmpty()
}
```

Totais derivados da própria lista (FR-810): nenhuma consulta extra e nenhuma contagem armazenada (Art. I.2).

### D-06 — Ações: quatro alvos distintos

| Elemento | Ação | Destino |
|---|---|---|
| «Editar modelo» no cabeçalho | editar o modelo | `Destination.ModelForm.routeFor(modelId)` |
| Corpo do cartão da variante (fora dos botões) | ver unidades | `Destination.ExemplarList.routeFor(variantId)` |
| «Editar variante» na linha | corrigir a variante | `Destination.VariantEdit.routeFor(variantId)` |
| «Adicionar exemplar» na linha | cadastro rápido | `Destination.AddExemplar.routeFor(variantId)` |
| Estado vazio | criar a primeira variante | `Destination.VariantForm.routeFor(modelId)` |

Os botões ficam **fora** da área `clickable` do cartão (mesmo padrão de `ExemplarCard`), com 48 dp mínimos — FR-825 e o cenário 5 da US3.

### D-07 — Cartão do acervo abre o modelo

`CatalogScreen` passa a entregar a variante inteira ao chamador (`onVariantClick: (VariantSummary) -> Unit`), e o `NavHost` navega para `ModelDetail.routeFor(modelId, variantId)`. «Ver exemplares» continua com o mesmo callback e o mesmo destino. É a suposição de maior impacto da spec, registrada lá com a alternativa conservadora; o plano a implementa como especificado.

**Custo aceito**: a assinatura do composable muda e o `CatalogScreenTest` precisa passar a verificar modelo + variante no mesmo toque (asserção mais forte, não mais fraca).

### D-08 — «Ver modelo» na lista de exemplares

`ExemplarListScreen` ganha `onOpenModel: (modelId: String) -> Unit = {}` e um `TextButton` «Ver modelo» ao lado do «Editar modelo» existente, ambos no `Row` do cabeçalho. O botão de edição **não** é removido nem movido (FR-803). O `modelId` já está em `ExemplarListUiState`.

### D-09 — Confirmação ao voltar da edição

O padrão já usado por `Incomplete` e `ExemplarList`: `ModelForm` escreve em `previousBackStackEntry.savedStateHandle[RouteArgs.INCOMPLETE_MESSAGE]` e a tela que abriu lê o fluxo e mostra o snackbar. A tela do modelo passa a fazer o mesmo, reutilizando a string `incomplete_model_updated` («Modelo atualizado» — já existente) e a constante `RouteArgs.INCOMPLETE_MESSAGE`. Nenhuma string nova para essa mensagem.

### D-10 — Layout por classe de janela

Tudo dentro de um único `LazyVerticalGrid` adaptativo (`AdaptiveGrid`, `minItemSize = 320.dp` na compacta e 240.dp da média em diante, decidido pela `LocalWindowSizeClass`: com 320 dp fixos, 600–651 dp continuavam em coluna única e contrariavam FR-822), com o cabeçalho como item de largura total (`item(span = { GridItemSpan(maxLineSpan) })`):

| Classe | Largura | Comportamento |
|---|---|---|
| Compacta | < 600 dp | 1 coluna; cabeçalho e variantes empilhados; rolagem vertical única; ações na linha, quebrando em `FlowRow` quando a fonte amplia |
| Média | 600–839 dp | 2 colunas de variantes; cabeçalho com `widthIn(max = 720.dp)` alinhado ao início |
| Expandida | ≥ 840 dp | 2–3 colunas; mesmo limite de leitura no cabeçalho, sem esticar textos |

- Decisão de colunas vem de `GridCells.Adaptive`/`LocalWindowSizeClass`, nunca de `DisplayMetrics` (VII.3).
- Cabeçalho usa `Text` com `MaterialTheme.typography` e cores do tema (FR-824).
- Miniatura reutiliza `ItemThumbnail` e a descrição semântica `catalog_thumbnail_photo` com modelo · cor · ano (FR-826).

### D-11 — Estados de borda

| Situação | Apresentação |
|---|---|
| Modelo inexistente | título `model_detail_not_found`, texto explicativo e «Voltar»; sem erro técnico |
| Modelo arquivado | cabeçalho com aviso `model_detail_archived`, lista visível, **sem** «Editar modelo», «Editar variante», «Adicionar exemplar» nem criação de variante |
| Nenhuma variante ativa | estado vazio `model_detail_empty_title`/`_hint` + «Criar variante» |
| Campo opcional vazio | «não informado» (`model_detail_not_informed`); seção de detalhes omitida quando todos vazios (FR-809) |
| Foto ausente/corrompida | marcador neutro do `ItemThumbnail` |
| Variante destacada | selo textual `model_detail_highlight` («Aberta do acervo») na linha |

## Contrato de dados e navegação

### Consulta por modelo

```sql
SELECT v.id AS variant_id,
       m.id AS model_id,
       m.name AS model_name,
       mf.name AS manufacturer_name,
       c.name AS color_name,
       v.release_year AS release_year,
       (SELECT COUNT(*) FROM exemplar e
         WHERE e.variant_id = v.id AND e.status = 'OWNED') AS exemplar_count,
       (SELECT p.path FROM photo p
          JOIN exemplar e ON e.id = p.exemplar_id
         WHERE e.variant_id = v.id
         ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at
         LIMIT 1) AS primary_photo_path
FROM variant v
JOIN car_model m ON m.id = v.model_id
JOIN manufacturer mf ON mf.id = m.manufacturer_id
LEFT JOIN color c ON c.id = v.primary_color_id
WHERE v.archived_at IS NULL
  AND m.id = :modelId
ORDER BY v.created_at
```

Garantias: variante arquivada fora (`v.archived_at IS NULL`); contagem só `OWNED`; foto na mesma prioridade do catálogo; nenhuma consulta por linha.

### Mapa de rotas

| Origem | Destino | Argumentos |
|---|---|---|
| Acervo (cartão) | `catalog/model/{modelId}/detail` | `modelId`, `variantId` (destaque) |
| Acervo («Ver exemplares») | `catalog/variant/{variantId}/exemplars` | inalterado |
| Tela do modelo («Editar modelo») | `catalog/model/{modelId}` | inalterado, com retorno por `INCOMPLETE_MESSAGE` |
| Tela do modelo (linha) | `catalog/variant/{variantId}/exemplars` | inalterado |
| Tela do modelo («Editar variante») | `catalog/variant/{variantId}/edit` | inalterado |
| Tela do modelo («Adicionar exemplar») | `exemplar/add/{variantId}` | inalterado |
| Tela do modelo (vazio, «Criar variante») | `catalog/variant/{modelId}` | inalterado |
| Lista de exemplares («Ver modelo») | `catalog/model/{modelId}/detail` | `modelId` |
| Formulário de modelo (salvar) | volta para a tela do modelo | `INCOMPLETE_MESSAGE = "Modelo atualizado"` |

Nenhuma rota existente muda de nome ou de argumento.

## Textos (pt-BR)

| Chave | Texto | Situação |
|---|---|---|
| `model_detail_manufacturer` | Fabricante | nova |
| `model_detail_not_informed` | não informado | nova |
| `model_detail_variant_count` | *plurals*: %1$d variante / %1$d variantes | nova |
| `model_detail_exemplar_count` | *plurals*: %1$d exemplar / %1$d exemplares | nova |
| `model_detail_edit_variant` | Editar variante | nova |
| `model_detail_empty_title` | Nenhuma variante ainda | nova |
| `model_detail_empty_hint` | Crie a primeira variante para começar a registrar exemplares deste modelo. | nova |
| `model_detail_create_variant` | Criar variante | nova |
| `model_detail_not_found` | Modelo não encontrado | nova |
| `model_detail_not_found_hint` | Ele pode ter sido removido. Volte ao acervo para escolher outro. | nova |
| `model_detail_archived` | Modelo arquivado — somente leitura. | nova |
| `model_detail_highlight` | Aberta do acervo | nova |
| `model_detail_view_model` | Ver modelo | nova |
| `model_detail_back` | Voltar | nova |
| `catalog_thumbnail_photo`, `catalog_thumbnail_no_photo`, `catalog_exemplar_none`, `catalog_exemplar_count`, `catalog_open_exemplars` | — | reutilizadas |
| `model_form_name/_scale/_body/_material/_country/_notes/_real_vehicle` | rótulos do cabeçalho | reutilizadas |
| `incomplete_edit_model` | Editar modelo | reutilizada |
| `incomplete_model_updated` | Modelo atualizado | reutilizada |

Nenhum texto literal em Composable (FR-832).

## Testes planejados

### Dados (`:core:data`, Robolectric)

| Teste | Cobre |
|---|---|
| `VariantRepositoryTest.observaVariantesDoModeloComFotoEContagem` | Só as variantes do modelo pedido; foto principal na prioridade do catálogo; contagem `OWNED` |
| `VariantRepositoryTest.modeloSemVarianteDevolveListaVazia` | Estado vazio real |
| `VariantRepositoryTest.varianteArquivadaNaoEntraNaListaDoModelo` | FR-818 |
| `VariantRepositoryTest.contagemIgnoraExemplarVendido` | Contagem igual à do catálogo |
| `CarModelRepositoryTest.observaModeloPorIdAposEdicao` | `observeById` reemite com o nome novo; modelo arquivado continua legível |

### ViewModel (`app/src/test`, JVM com fakes)

| Teste | Cobre |
|---|---|
| `ModelDetailViewModelTest.cabecalhoComFabricanteEscalaEVeiculoReal` | FR-807/FR-808 |
| `ModelDetailViewModelTest.semVeiculoRealNaoInventaValor` | FR-808/FR-819 |
| `ModelDetailViewModelTest.totaisSomamVariantesEExemplares` | FR-810 |
| `ModelDetailViewModelTest.modeloAusenteViraEstadoNaoEncontrado` | FR-805 |
| `ModelDetailViewModelTest.modeloArquivadoFicaSomenteLeitura` | FR-816 (variante de borda) |
| `ModelDetailViewModelTest.destaqueVemDoArgumentoDaRota` | FR-812 |

### Interface (`:app`, instrumentado)

| Teste | Cobre |
|---|---|
| `ModelDetailScreenTest` | Nome/escala/fabricante/veículo real; «não informado»; lista com foto e contagem; marcador sem foto; destaque; estado vazio; não encontrado; arquivado sem ações |
| `ModelDetailScreenTest.acoesDaVarianteSaoAlvosDistintos` | «Editar variante», «Adicionar exemplar» e toque no cartão disparam callbacks diferentes (FR-825) |
| `ModelDetailResponsiveTest` | 360/700/1.000 dp, fonte 200%, tema claro/escuro, rotação preservando modelo e variante |
| `CatalogScreenTest` (ajustado) | Toque no cartão entrega `modelId` + `variantId`; «Ver exemplares» continua no mesmo destino |
| `ExemplarNegotiationResponsiveTest` (ajustado) | «Ver modelo» e «Editar modelo» coexistem e são acionáveis |

### Comandos

```bash
./gradlew :core:data:testDebugUnitTest --tests '*VariantRepositoryTest*'
./gradlew :core:data:testDebugUnitTest --tests '*CarModelRepositoryTest*'
./gradlew :app:testDebugUnitTest --tests '*ModelDetailViewModelTest*'
./gradlew :app:compileDebugKotlin
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ModelDetailScreenTest
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ModelDetailResponsiveTest
./gradlew :app:lintDebug
```

O build usa o toolchain local do projeto (`JAVA_HOME` em `.tools/jdk-17`, `ANDROID_HOME=.tools/android-sdk`, emulador `hw_test` API 36). Se o emulador não estiver disponível, os testes instrumentados ficam declarados como **não executados**, nunca como aprovados.

## Ordem de implementação

1. **Fundação de dados** (D-02, D-03, D-04): `VariantSummary.modelId`, coluna `model_id` e consulta por modelo no DAO, `observeById` de modelo, `findById` de veículo real, assinaturas de domínio e mapeamentos; testes de consulta verdes.
2. **Rota** (D-01): `Destination.ModelDetail` e entrada no `NavHost` com a tela ainda mínima, para validar que não colide com `ModelForm`.
3. **Tela e ViewModel** (D-05, D-06, D-10, D-11): cabeçalho, lista, estados de borda e ações; testes JVM do ViewModel.
4. **Entradas** (D-07, D-08, D-09): cartão do acervo, «Ver modelo» na lista de exemplares e confirmação de retorno da edição.
5. **Textos e acessibilidade** (FR-824–FR-832): strings, semântica das miniaturas, alvos de 48 dp.
6. **Verificação final**: testes de tela por classe de janela, suíte completa, Lint e evidência de `git diff` sem esquema/migração/dependência.

Passos 2–4 são sequenciais; os testes de cada passo entram junto com o código que cobrem.

## Riscos e mitigação

| Risco | Impacto | Mitigação |
|---|---|---|
| Duas rotas `catalog/model/...` confundidas pelo `NavHost` | «Editar modelo» abriria a tela de leitura (ou o inverso) | Sufixo `/detail` explícito (já usado em `VariantEdit`) + teste de navegação do cartão e do botão de edição |
| `VariantSummary.modelId` nulo em construção manual | Cartão não navegaria em preview/teste | Projeção sempre preenche; guarda defensiva no `NavHost`; teste de consulta exige `modelId` igual ao do modelo |
| KSP rejeitar SQL compartilhado por constante | Compilação quebrada | Tarefa prevê a verificação na primeira compilação e o fallback registrado (SQL literal repetido com comentário cruzado) |
| Cabeçalho desatualizado após editar o modelo | Usuário vê dado antigo | `observeById` reativo + teste de reemissão após `update` |
| Lista com 50 variantes bloquear a abertura | NFR-801 não cumprido | `LazyVerticalGrid` + consulta única indexada por `model_id`; teste de consulta e verificação de ausência de N+1 |
| Cabeçalho esticar em tela expandida | VII.7 | `widthIn(max = 720.dp)` no item de largura total + teste em 1.000 dp |
| Textos novos duplicarem rótulos existentes | II.5/IV.1 | Reuso explícito de `model_form_*`, `incomplete_*`, `catalog_*`; novas chaves só para o que não existe |
| Mudança de destino do cartão surpreender o usuário | Fluxo de adicionar exemplar mais longo | «Adicionar exemplar» a um toque na linha da variante; decisão registrada na spec e no plano |

## Rollback

Tudo é reversível por arquivo, sem migração: a rota e a tela são aditivas (removê-las devolve o comportamento anterior), o toque do cartão volta a apontar para `AddExemplar` com uma linha no `NavHost`, e o campo `modelId` da projeção é leitura pura. Nenhum dado gravado muda de formato, então versões antigas leem o banco sem conversão.

## ADRs

Nenhum ADR novo: não há tecnologia, dependência, esquema ou contrato externo novo. As decisões com alternativa relevante (rota, projeção, destino do cartão) estão registradas nas seções acima e na spec.

## Complexity Tracking

Sem violações constitucionais; nada a justificar.

## Fase 2 (próximo passo)

`tasks.md` gerado em seguida, com tarefas por arquivo, critério de aceite, teste associado e classe de janela, numeradas a partir de **T801** para não colidir com as specs 001–009 (maior id existente: T712).
