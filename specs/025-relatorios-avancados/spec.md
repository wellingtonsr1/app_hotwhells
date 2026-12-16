# Feature Specification: Relatórios avançados da coleção

**Feature Branch**: `025-relatorios-avancados`

**Created**: 2026-12-16

**Status**: Draft — aguardando aprovação (G1) e das decisões pendentes (§16)

**Input**: User description: "Elaborar uma SPEC completa para implementar um módulo de Relatórios Avançados no Diecast Collector, com seis relatórios (coleção por fabricante, série e escala; miniaturas mais caras; gastos por período; duplicatas disponíveis; modelos mais valorizados; coleção completa versus incompleta), usando os dados reais cadastrados, com cálculos rastreáveis, sem apresentar estimativas como valores confirmados, seguindo a identidade visual, o padding, a responsividade, o funcionamento offline e a arquitetura já adotados. Nesta etapa, elaborar a SPEC e a documentação necessária; não implementar código."

**Constituição aplicável**: `.specify/memory/constitution.md` v1.3.0 — Art. I (integridade dos dados e I.1 modelo/variante/exemplar), Art. II (modularidade e reutilização), Art. III (segurança e privacidade), Art. IV (pt-BR, usabilidade e acessibilidade), Art. V (testes e verificabilidade), Art. VI.10 (offline), Art. VII (classes de janela), R.4/R.5 (decisões e dependências), R.8 (SQLite/migrações), R.13 (tamanho e startup), R.17 (classes de janela).

> **Âmbito desta SPEC**: documentação e especificação apenas. Nenhum código foi escrito. A implementação depende de `/speckit-plan`, `/speckit-tasks` e da aprovação das decisões pendentes (§16).

## Clarifications

### Session 2026-12-16

- Q: Qual é o período padrão de RF03 ao abrir e a base padrão de RF02? → A: RF03 «Últimos 30 dias»; RF02 «Valor estimado» (PD-09).
- Q: Os filtros ficam por relatório ou são compartilhados entre relatórios? → A: Estado próprio por relatório; não compartilhar filtros entre relatórios na v1 (PD-07).
- Q: Quais exemplares entram nos relatórios: só o acervo ativo (OWNED) ou também vendidos, trocados e arquivados? → A: Todos os status (OWNED, SOLD, TRADED, ARCHIVED), com as saídas identificadas separadamente (PD-01).
- Q: Em RF02 e RF05, cada linha é um exemplar ou um agregado por variante/modelo? → A: Linha = exemplar, com modelo e variante como identificação (PD-02).
- Q: Os gráficos devem ser nativos (Compose) ou de biblioteca externa? → A: Nativos, sem dependência nova (PD-04).
- Q: Como devem ser os arquivos exportados: PDF com indicadores e tabelas, XLSX com abas, CSV com a tabela principal — ou estender os escritores para gráficos no PDF? → A: Reutilizar a estrutura atual (PD-05).
- Q: Para a evolução da completude em RF06, mostrar só o estado atual com nota de indisponibilidade, ou criar histórico de progresso? → A: Só o estado atual, com nota «Evolução histórica não disponível» (PD-06).
- Q: Oferecer filtro «Categoria» e filtro «Situação do exemplar»? → A: Não. «Categoria» não está disponível (não há campo no modelo); «Situação do exemplar» não é filtrável na v1; os relatórios incluem todos os status (PD-03, pela recomendação).
- Q: A comparação de RF03 usa janela anterior automática ou dois períodos escolhidos? → A: Janela imediatamente anterior de mesma duração, automática (PD-08, pela recomendação).

---

## Documentos e código consultados (2026-12-16)

| Fonte | O que foi verificado |
|---|---|
| `.specify/memory/constitution.md` (v1.3.0) | Artigos I–VII, restrições R.4/R.5/R.8/R.13/R.17; Anexo A, item A7 (BRL na v1, campo de moeda preparado) |
| `specs/001-diecast-collector/spec.md` (documento-base) | Escopo original dos 12 módulos; relatórios previstos na v1 |
| `specs/005-interface-responsiva/spec.md` | Classes de janela (compacta/média/expandida), FormColumn, AdaptiveGrid, regras de padding e fonte 200% |
| `specs/021-classificacao-raridades/spec.md` | Raridade não é valor (D-05); relatório de inventário inclui recorte de raridades |
| `specs/022-padronizar-elementos-interativos/spec.md` | Catálogo de botões, ações destrutivas, estados e feedback |
| `specs/024-ficha-exemplar/spec.md` | Ficha somente leitura do exemplar e rota `ExemplarDetail` (destino do drill-down) |
| `docs/manual/MANUAL_USUARIO_COMPLETO.md`, cap. 30 | Tela atual de Relatórios (`settings/reports`): só exporta o inventário em PDF/CSV/XLSX |
| `core/domain/.../model/*.kt` | `Exemplar`, `Variant`, `CarModel`, `Manufacturer`, `Series`, `ColorItem`, `Acquisition`, `Valuation`, `WishlistItem`, `Collection`, `CollectionItem`, `CollectionProgress`, `CollectionItemStatus`, `DuplicateGroup`, `DuplicateOffer`, `FinanceSummary`, `PeriodSpending`, `SpendingSlice`, `Location`, `Rarity*`, `MoneyCents`, `IsoDate` |
| `core/data/.../db/entity/*.kt` e `dao/*.kt` | Schema Room v5; consultas de Painel, Financeiro, Duplicados, Coleções, Inventário, Relatórios e Raridades |
| `core/data/.../importexport/ReportWriters.kt`, `PdfReportWriter.kt`, `ReportsRepository.kt` | Exportação existente: PDF 1.4 próprio, CSV UTF-8 com BOM, XLSX OOXML mínimo, escrita via SAF |
| `app/.../feature/reports/ReportsScreen.kt`, `ReportsViewModel.kt` | Fluxo atual de exportação do inventário; `FormColumn` com `contentPadding(16, 12)` e `spacedBy(12)` |
| `app/.../feature/finance/FinanceScreen.kt`, `feature/dashboard/DashboardScreen.kt`, `feature/organization/*`, `feature/duplicates/*` | Padrões visuais, cálculos atuais, estados vazios e componentes (`MetricCard`, `AdaptiveFieldPair`, `CompactActionRow`, `SubscreenTopBar`, `HelpTopBarAction`, `FlowChipGroup`) |
| `app/.../navigation/AppNavHost.kt` | Rotas existentes; `Destination.Reports` = `settings/reports`; cinco abas fixas na navegação principal |
| `gradle/libs.versions.toml`, `app/build.gradle.kts`, `gradle/wrapper/gradle-wrapper.properties`, `.tools/jdk-17/release`, `~/.android/avd/hw_test_26.avd/config.ini` | Versões reais do ambiente (§19); ausência de biblioteca de gráficos, PDF ou planilha de terceiros |
| `core/**/test/**` e `app/src/androidTest/**` | Testes existentes de finanças, duplicados, coleções, relatórios, responsividade e tema que precisam continuar passando |

Não existe arquivo com o nome «Documento Mestre» no repositório; o documento-base usado foi `specs/001-diecast-collector/spec.md`, complementado pela Constituição, pelos documentos de `docs/` e pelo manual.

---

## 1. Contexto e problema (verificado no código)

1. **Relatórios hoje = só exportação do inventário.** A rota `settings/reports` abre `ReportsScreen`, que oferece PDF, CSV ou XLSX para o inventário completo. Não existe nenhuma tela de análise, gráfico, ranking, filtro ou período.
2. **Dados existentes suficientes para boa parte dos relatórios.** O modelo já guarda exemplar (`status`, `condition`, `location_id`), variante (série, cor, ano), modelo (`manufacturer_id`, `scale`), fabricante, série, aquisição (`price_cents`, `shipping_cents`, `discount_cents`, `date`), avaliações (histórico em `valuation`), ofertas de disponibilidade (`duplicate_offer`) e negociações ativas (`negotiation`), coleções com itens previstos (`collection_item.expected`, `non_collectible`) e fotos (`photo`).
3. **Cálculos já existem e não podem ser duplicados.** `Acquisition.totalCost()` (preço + frete − desconto, nulo sem preço), `FinanceSummary`, `FinanceDao` (gastos por fabricante/série/coleção/mês, só `OWNED`), `DashboardDao` (contagens e variantes repetidas), `CollectionProgressCalculator` (unidades esperadas/possuídas, percentual inteiro, `isComplete`, `hasKnownItems`), `DuplicateRepository` (duplicatas por `variant_id`, só `OWNED`) e a ordenação de avaliação atual (`date DESC, created_at DESC`).
4. **O que não existe.** Não há campo de categoria para despesas, não há despesas que não sejam aquisições de exemplares, não há tipo separado de «valor de mercado», não há lista prevista para séries (só coleções personalizadas), não há histórico da completude ao longo do tempo, não há biblioteca de gráficos nem de PDF/XLSX de terceiros (os escritores são próprios) e a moeda suportada é BRL.
5. **Padrão visual e de espaçamento já consolidado.** Telas empilhadas usam `SubscreenTopBar` + `FormColumn`; a tela Relatórios atual usa `FormColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = spacedBy(12.dp))`; os cartões usam 16 dp internos; ações usam `AppActionButton`/`CompactActionRow` (spec 022); métricas usam `MetricCard`; filtros usam `FlowChipGroup`; janelas médias/expandidas usam largura máxima de formulário e `AdaptiveGrid`/`AdaptiveFieldPair`.
6. **Risco principal.** Criar números paralelos aos das telas de origem (Financeiro, Painel, Duplicados, Coleções) ou preencher lacunas com zero, estimativa ou lista de séries presumida.

## 2. Escopo

### 2.1 No escopo

- Hub de Relatórios na rota existente `settings/reports` (Ajustes → Relatórios), mantendo a exportação do inventário atual e acrescentando os seis relatórios analíticos:
  - **RF01** — Coleção por fabricante, série e escala;
  - **RF02** — Miniaturas mais caras;
  - **RF03** — Gastos por período;
  - **RF04** — Duplicatas disponíveis;
  - **RF05** — Modelos mais valorizados;
  - **RF06** — Coleção completa versus incompleta.
- Uma tela própria por relatório, com título, ajuda `?`, filtros aplicáveis, indicadores, visualização e listas detalhadas; acesso ao detalhe dos registros que compõem cada número (drill-down).
- Filtros combináveis e limpeza de filtros, respeitando os dados disponíveis em cada relatório.
- Gráficos/indicadores com alternativa textual sempre visível e acessível.
- Exportação de cada relatório em PDF, CSV e XLSX, respeitando filtros, reutilizando o fluxo SAF e os escritores existentes.
- Atualização dos resultados quando os dados cadastrais mudam e retorno à tela de origem.
- Requisitos de tema, fonte, classes de janela, acessibilidade, offline, desempenho e testes.

### 2.2 Fora do escopo (nesta versão)

- Alterar schema, migrar banco, criar tabelas/colunas ou mudar regras de negócio dos módulos existentes.
- Novos relatórios além dos seis (desejos, raridades, localizações etc. podem evoluir depois).
- Filtro por «categoria» e despesas que não sejam aquisição de exemplar: não há campo/registro no modelo.
- Tipo de valor «preço de mercado» separado das avaliações do colecionador.
- Lista automática de modelos esperados por série e cálculo de completude de série sem coleção definida pelo usuário.
- Histórico/snapshot da evolução da completude ao longo do tempo.
- Preços externos, cotações, conversão de moeda e qualquer chamada de rede.
- Nova aba na navegação principal; nova biblioteca de gráficos, PDF, XLSX ou planilha.
- Redesenhar a identidade visual, os componentes ou o padding atuais.
- Exportar inventário reimportável diferente do existente (o inventário atual permanece como está).

## 3. Base de dados existente, origem e lacunas

### 3.1 Dados existentes que serão utilizados

| Origem | Campos usados | Usado em |
|---|---|---|
| `exemplar` | `id`, `variant_id`, `internal_code`, `condition`, `packaging_condition`, `location_id`, `status`, `notes`, `created_at`, `updated_at` | RF01–RF05; filtros; contagens |
| `variant` | `id`, `model_id`, `series_id`, `primary_color_id`, `release_year`, `manufacturer_code`, `edition` | RF01–RF05; rótulos e filtros |
| `car_model` | `id`, `manufacturer_id`, `name`, `scale` | RF01–RF05; agrupamento e filtros |
| `manufacturer` | `id`, `name` | RF01–RF05 |
| `series` | `id`, `name`, `manufacturer_id`, `parent_id` | RF01, RF02, RF03, RF04, RF05 |
| `color` | `id`, `name` | rótulo de variante |
| `photo` | `exemplar_id`, `path`, `is_primary`, `sort_order`, `captured_at` | RF02, RF04, RF05 (mesma prioridade do Catálogo: `is_primary`, `sort_order`, `captured_at`) |
| `acquisition` | `exemplar_id`, `date`, `price_cents`, `shipping_cents`, `discount_cents`, `currency` | RF02 (valor pago), RF03, RF05 |
| `valuation` | `exemplar_id`, `value_cents`, `date`, `source`, `notes`, `created_at` | RF02 (valor estimado), RF05 |
| `duplicate_offer` | `exemplar_id`, `availability`, `condition`, `asking_price_cents` | RF04 |
| `negotiation` | `exemplar_id`, `type`, `status`, `closed_at`, `amount_cents` | RF04 (negociação ativa) |
| `collection` | `id`, `name`, `parent_id`, `archived_at` | RF06 |
| `collection_item` | `collection_id`, `variant_id`/`model_id`, `expected`, `non_collectible` | RF06 |
| `location` | `id`, `name`, `parent_id`, `archived_at` | filtro Localização (inclui sublocalizações) |
| `wishlist_item` | `status`, `max_price_cents`, `found_price_cents` | Consultada; **não** é base de completude nem destes seis relatórios |
| `rarity_classification` / `rarity_*` | classificação de raridade | Não usada nos seis relatórios; raridade não é valor (spec 021, D-05) |

**Regra de população (decidida em PD-01, 2026-12-16)**: os relatórios incluem exemplares de **todos os status** (`OWNED`, `SOLD`, `TRADED`, `ARCHIVED`); vendidos, trocados e arquivados são identificados separadamente na nota de origem e nas linhas. Consequência: RF03 e demais totais podem diferir do Financeiro, do Painel e de Duplicados (que só contam `OWNED`); a diferença é explicada na nota de origem e no manual.

### 3.2 Dados ausentes ou insuficientes (não serão inventados)

| Lacuna | Situação real | Consequência na SPEC |
|---|---|---|
| Categoria de despesa/gasto | Nenhuma entidade ou campo de categoria em `acquisition` | RF03 não oferece «gastos por categoria»; filtro «Categoria» não existe (PD-03) |
| Despesas fora de aquisição de exemplar | Só existe `acquisition` (1:1 com exemplar) | RF03 cobre compras de exemplares; não há «outras despesas»; vendas/trocas são saída de acervo e não entram como gasto |
| «Valor de mercado informado» | `valuation` guarda avaliação com `source` livre, mas o produto a rotula como estimativa do colecionador, não preço de mercado | RF02/RF05 distinguem **valor pago** e **valor estimado (avaliação cadastrada)**; não existe terceiro tipo «mercado»; o texto de `source` é exibido como informado, sem virar classificação de mercado |
| Lista de modelos esperados por série | `series` é taxonomia do catálogo; não tem itens previstos. Só `collection`/`collection_item` tem `expected` | RF06 só afirma completude para coleções com itens previstos; série sem coleção fica «sem definição de itens esperados» |
| Histórico da completude | Nenhum snapshot/histórico de progresso; só aquisições e datas | RF06 mostra o estado atual e declara que a evolução histórica não está disponível (PD-06) |
| Histórico de valorização antes da aquisição | `valuation` guarda histórico de avaliações do exemplar; não guarda valor na data da aquisição nem valores de mercado passados | RF05 calcula valorização entre custo de aquisição e avaliação mais recente; o histórico de avaliações pode mostrar «desde a avaliação anterior», rotulado à parte |
| Moeda estrangeira | Campo `currency` existe (padrão BRL), mas a interface e a formatação só suportam BRL (Anexo A, A7) | Todos os relatórios tratam valores como BRL; não há conversão nem exibição de outra moeda |
| Lista externa de referência | Sem catálogo remoto/externo | Nenhum relatório completa dados com fonte externa; tudo vem do banco local |
| Filtro «Situação do exemplar» | Todos os status entram (PD-01), mas os módulos atuais só analisam `OWNED` | Todos os status entram na base; filtro de situação fica fora na v1 (PD-03) |

## 4. Decisões de projeto

- **D-01 — Um módulo, seis relatórios, sem nova aba.** Acesso em Ajustes → Relatórios (`settings/reports`), como hoje. O hub lista os seis relatórios analíticos e mantém a exportação do inventário existente. Nenhuma aba nova na barra/trilho principal (spec 005: cinco destinos fixos).
- **D-02 — Tela própria por relatório.** Cada relatório tem rota própria abaixo de `settings/reports`, com `SubscreenTopBar` (voltar, título, ajuda `?`), corpo rolável e filtros aplicáveis. O estado volta ao hub pelo voltar do sistema e da seta.
- **D-03 — Somente leitura.** Nenhum relatório grava, altera, arquiva ou exclui dado; não cria trilha de auditoria. Toda alteração continua nas telas de origem.
- **D-04 — População dos relatórios (PD-01).** Todos os status (`OWNED`, `SOLD`, `TRADED`, `ARCHIVED`), com as saídas identificadas separadamente. Nenhuma regra existente dos outros módulos é mudada.
- **D-05 — Reutilizar a regra antes de recalcular.** Custos usam `Acquisition.totalCost()` e a mesma regra do `FinanceDao` (preço + frete − desconto; sem preço não há valor). Duplicatas usam variante + exemplares da população (todos os status; regra do `DuplicateRepository` adaptada à população). Completude usa `CollectionProgressCalculator` e os itens da coleção. Avaliação «atual» segue a ordem `date DESC, created_at DESC` do `ValuationDao`.
- **D-06 — Nada de valor inventado.** Valor ausente é «sem valor informado»/«sem dados», nunca R$ 0,00. Estimativa é sempre rotulada como estimativa do colecionador com a data da avaliação. Valor pago nunca é chamado de valor de mercado.
- **D-07 — Rastreabilidade por drill-down.** Toda contagem, ranking, grupo ou percentual pode ser aberto até os registros que o compõem; linhas de exemplar abrem a ficha existente (`ExemplarDetail`). Cada relatório informa a base (quantos exemplares entraram e quantos ficaram de fora e por quê).
- **D-08 — Filtros por relatório.** Cada relatório mostra só os filtros que se aplicam aos seus dados e mantém o próprio estado; filtros não são transferidos automaticamente de um relatório para outro. «Limpar filtros» restaura o estado inicial do relatório.
- **D-09 — Gráficos nativos.** Barras, linhas e indicadores desenhados com os recursos atuais do Compose/Material 3, sem biblioteca nova; toda visualização tem os mesmos dados em forma textual (lista/tabela) na própria tela.
- **D-10 — Exportação reutilizada.** Os mesmos formatos, nome de arquivo, fluxo SAF e escritores do inventário atual (PDF próprio, CSV UTF-8 com BOM, XLSX OOXML mínimo). Sem biblioteca nova e sem permissão de armazenamento.
- **D-11 — Sem política de retenção/lixeira nova.** Relatórios leem o banco local, offline, e não geram cópia persistente própria; os arquivos exportados ficam no destino escolhido pelo usuário.
- **D-12 — Valorização não é preço alto.** A classificação de «valorizado» depende de custo de aquisição e avaliação atual comparáveis; sem os dois (ou com custo zero para percentual) o exemplar não entra no ranking e é contado como sem dados/incalculável.

### 4.1 Separação entre requisito, limitação, recomendação e pendência

- **Requisitos confirmados**: os seis relatórios do §2.1, os dados reais, cálculos rastreáveis, offline, padrão visual/padding existente, responsividade, acessibilidade, exportação reutilizada, testes e integridade.
- **Limitações atuais (verificadas)**: sem categoria de despesa, sem despesas além de aquisição, sem tipo de valor de mercado, sem lista prevista de série, sem histórico de completude, BRL apenas, sem biblioteca de gráficos.
- **Recomendações da SPEC**: D-01 a D-12 e as recomendações de cada PD-xx no §16.
- **Decisões pendentes de aprovação**: PD-01 a PD-08 no §16; nenhuma delas bloqueia o entendimento da SPEC, mas todas devem ser aprovadas antes de `/speckit-plan` (ou ajustar o texto conforme a escolha).

## 5. Histórias de usuário e cenários *(mandatory)*

### User Story 1 — Entender a composição da coleção (RF01) (Priority: P1)

O colecionador abre Relatórios e vê como o acervo se distribui entre fabricantes, séries e escalas, quantos modelos diferentes e quantos exemplares existem em cada grupo, e pode descer até os exemplares que compõem um grupo.

**Why this priority**: é a visão mais básica do acervo e valida a base de contagem (modelo ≠ variante ≠ exemplar).

**Independent Test**: com dados controlados (2 fabricantes, 2 séries, 2 escalas, exemplares repetidos), conferir cada agrupamento, contagens e percentuais; abrir um grupo e ver os exemplares que o compõem.

**Acceptance Scenarios**:

1. **Given** exemplares possuídos de fabricantes, séries e escalas diferentes, **When** o usuário abre «Coleção por fabricante, série e escala», **Then** vê os seis agrupamentos pedidos (fabricante; série; escala; fabricante e série; fabricante e escala; série e escala) com modelos distintos, exemplares e percentual.
2. **Given** um grupo com 2 exemplares da mesma variante e 1 de outra, **When** o usuário consulta o grupo, **Then** aparecem 2 exemplares e 1 modelo distinto (ou o modelo correspondente), sem confundir as contagens.
3. **Given** uma variante sem série, **When** o usuário escolhe agrupamento por série, **Then** ela aparece em «Sem série».
4. **Given** um grupo na composição, **When** o usuário toca nele, **Then** vê a lista de exemplares que compõem aquele grupo e pode abrir a ficha de um exemplar; ao voltar, o relatório mantém o estado.
5. **Given** acervo vazio, **When** o relatório abre, **Then** mostra estado vazio explicativo e não 0% de participação.

### User Story 2 — Saber quais miniaturas têm maior valor registrado (RF02) (Priority: P1)

O colecionador consulta as miniaturas mais caras por valor estimado ou por valor pago, com data de referência e diferença quando os dois valores existem, e distingue claramente o que é custo pago e o que é estimativa.

**Why this priority**: é o pedido direto de «mais caras» e o ponto de maior risco de confundir valor pago com valor de mercado.

**Independent Test**: com exemplares que têm só aquisição, só avaliação e ambos, conferir ranking, ordenação crescente/decrescente, colunas e mensagens de ausência.

**Acceptance Scenarios**:

1. **Given** exemplares com valores diferentes, **When** o usuário escolhe «Valor estimado» (ou «Valor pago»), **Then** o ranking ordena pelo valor escolhido, começando pelo maior; a ordem pode ser invertida.
2. **Given** um exemplar sem avaliação cadastrada, **When** o usuário consulta «Valor estimado», **Then** ele não aparece com R$ 0,00; o relatório informa quantos exemplares ficaram de fora por não terem avaliação.
3. **Given** um exemplar com aquisição e avaliação, **When** ele aparece no ranking, **Then** mostra valor pago, valor estimado, datas de referência e diferença; a estimativa aparece com o aviso «Estimativa do colecionador — não é preço de mercado».
4. **Given** um exemplar só com aquisição, **When** o usuário consulta «Valor pago», **Then** o valor pago aparece como o valor registrado e a diferença não é exibida; nenhum valor é inventado.
5. **Given** um ranking, **When** o usuário toca em uma linha, **Then** abre a ficha do exemplar correspondente.

### User Story 3 — Entender os gastos por período (RF03) (Priority: P2)

O colecionador escolhe um período (7/30/90 dias, últimos 12 meses, ano atual, ano anterior ou personalizado) e vê total gasto, quantidade de compras, gastos por mês, por fabricante e por série, comparados com o período anterior.

**Why this priority**: reutiliza dados financeiros existentes e responde «quanto gastei e com o quê», sem duplicar despesas.

**Independent Test**: com aquisições em datas e valores controlados, conferir cada preset, o período personalizado, a soma dos grupos igual ao total e a comparação entre períodos.

**Acceptance Scenarios**:

1. **Given** aquisições com preço, frete, desconto e datas variadas, **When** o usuário seleciona um período, **Then** o total é a soma de preço + frete − desconto das aquisições do período, cada uma contada uma vez.
2. **Given** uma aquisição sem preço informado no período, **When** o relatório é exibido, **Then** ela não soma R$ 0,00 ao total e aparece na contagem de «sem valor informado».
3. **Given** o período «Últimos 30 dias», **When** o usuário compara, **Then** vê o total do período imediatamente anterior de mesma duração e a variação; se o anterior for zero, vê «sem base de comparação» em vez de divisão por zero.
4. **Given** o período personalizado com data inicial maior que a final, **When** o usuário aplica, **Then** vê a mensagem de período inválido e os dados anteriores permanecem.
5. **Given** o agrupamento por fabricante ou série, **When** o usuário toca em um grupo, **Then** vê as aquisições que o compõem.

### User Story 4 — Encontrar duplicatas e o que está disponível (RF04) (Priority: P2)

O colecionador vê as variantes com mais de um exemplar possuído, quantos estão disponíveis para troca ou venda e a situação de cada exemplar.

**Why this priority**: mesmo conceito já usado em Duplicados e no Painel; serve para decisão de troca/venda sem misturar variantes diferentes.

**Independent Test**: com 2 exemplares da variante A (um com oferta de venda, outro sem oferta), 1 exemplar da variante B do mesmo modelo e ofertas variadas, conferir grupos, contagens e situações.

**Acceptance Scenarios**:

1. **Given** uma variante com 2 exemplares possuídos, **When** o relatório abre, **Then** ela aparece com total 2 e a quantidade de exemplares disponíveis (oferta troca/venda/ambos); o exemplar sem oferta aparece como não disponível.
2. **Given** duas variantes diferentes do mesmo modelo com 1 exemplar cada, **When** o usuário consulta o relatório, **Then** nenhuma delas aparece como duplicata.
3. **Given** um exemplar do grupo em negociação ativa, **When** ele é exibido, **Then** a negociação ativa aparece separada da disponibilidade.
4. **Given** uma linha de exemplar, **When** o usuário toca, **Then** abre a ficha do exemplar.

### User Story 5 — Ver o que se valorizou e o que caiu (RF05) (Priority: P2)

O colecionador compara o custo de aquisição com a avaliação atual de cada exemplar e vê diferença absoluta e percentual, inclusive variações negativas, e entende quando não há dados suficientes.

**Why this priority**: atende à valorização real; é o relatório mais sensível a dados ausentes e a preço alto sem comparação.

**Independent Test**: com exemplares valorizados, desvalorizados, estáveis, com custo zero, sem avaliação, sem aquisição e com datas invertidas, conferir ranking, cálculos e estados de exclusão.

**Acceptance Scenarios**:

1. **Given** um exemplar com custo de aquisição R$ 100,00 e avaliação atual R$ 130,00, **When** o relatório abre, **Then** ele aparece com variação absoluta R$ 30,00 e percentual 30,0%, com as duas datas.
2. **Given** um exemplar com avaliação menor que a aquisição, **When** aparece no ranking, **Then** a variação negativa é exibida com sinal e texto (não só cor), e não é escondida.
3. **Given** um exemplar com aquisição igual a zero, **When** aparece, **Then** a variação absoluta é calculada e o percentual aparece como «não calculável (aquisição igual a zero)».
4. **Given** um exemplar sem avaliação ou sem valor de aquisição, **When** o relatório abre, **Then** ele não entra no ranking e é contado em «sem dados suficientes», com o motivo.
5. **Given** uma avaliação com data anterior à aquisição, **When** o relatório abre, **Then** o exemplar não recebe valorização calculada e é listado em «datas inconsistentes».
6. **Given** um exemplar com mais de uma avaliação, **When** o usuário abre o detalhe/linha, **Then** o histórico disponível é mostrado e a comparação principal continua sendo avaliação atual versus aquisição.

### User Story 6 — Saber o que falta nas coleções (RF06) (Priority: P3)

O colecionador acompanha cada coleção personalizada: itens/unidades previstos, adquiridos, faltantes e percentual, com listas de faltantes e adquiridos; entende quando uma coleção não tem itens previstos e nunca vê uma série ou coleção como «completa» sem base.

**Why this priority**: depende de o usuário ter criado coleções com itens previstos; sem isso o relatório precisa dizer que não há base.

**Independent Test**: com uma coleção completa, uma incompleta, uma vazia/sem colecionáveis e uma com item inconsistente, conferir status, percentual e listas; conferir que série sem coleção não é classificada como completa.

**Acceptance Scenarios**:

1. **Given** uma coleção com 3 unidades esperadas e 3 adquiridas, **When** o relatório abre, **Then** ela aparece como «Completa», com 100% e as listas de adquiridos.
2. **Given** uma coleção com 4 unidades esperadas e 1 adquirida (com 1 item `expected=2`), **When** o relatório abre, **Then** ela aparece como «Incompleta», com percentual igual ao da tela Coleções/Painel e a lista de faltantes.
3. **Given** uma coleção sem itens ou só com itens não colecionáveis (ou `expected=0`), **When** o relatório abre, **Then** ela aparece como «Sem definição de itens esperados» e o percentual é «—», nunca 100%.
4. **Given** uma série do catálogo sem coleção personalizada que defina itens previstos, **When** o usuário consulta a parte de séries, **Then** ela é listada como «Sem definição de itens esperados», sem selo de completa/incompleta.
5. **Given** uma coleção com item colecionável de alvo arquivado/ausente ou `expected=0` em meio a itens válidos, **When** o relatório abre, **Then** ela é marcada como «Dados insuficientes» e não é apresentada como completa.
6. **Given** a seção «Evolução da completude», **When** o relatório abre, **Then** o app informa que não há histórico de completude registrado, sem inventar curva ou progresso passado.

### Edge Cases

- Acervo vazio: todos os relatórios mostram estado vazio com texto; nenhum percentual ou gráfico com zero falso.
- Filtros sem resultado: mensagem «Nenhum resultado para os filtros» e ação «Limpar filtros»; exportação desabilitada.
- Exemplar vendido/trocado/arquivado: entra nos relatórios (PD-01), identificado como saída na nota de origem e na linha; continua acessível pela ficha.
- Fabricante ou série arquivados referenciados por exemplar possuído: o nome continua exibido; nada é escondido nem apagado.
- Variante sem série: agrupada como «Sem série» em todos os relatórios.
- Modelo sem escala explícita: usa a escala padrão `1:64` já gravada.
- Aquisição sem preço (mesmo com frete): custo nulo; não soma e não vira zero.
- Avaliação com `value_cents = 0`: é um valor informado válido (R$ 0,00), diferente de ausência de avaliação; na valorização, R$ 0,00 é uma avaliação válida (pode gerar variação negativa de −100%).
- Aquisição com `price_cents = 0`: custo zero válido; diferença absoluta calculável, percentual não calculável.
- Período personalizado com uma ponta em branco: limite aberto daquele lado, como no Financeiro; com as duas em branco, todo o período (o padrão do preset continua sendo 30 dias).
- Virada de data local (meia-noite) durante o uso: a data de referência é fixada ao abrir/atualizar o relatório; mudar de dia exige reabrir/atualizar.
- Repetição de exemplares da mesma variante: RF01 conta modelos distintos e exemplares separadamente; RF02/RF05 listam cada exemplar em sua linha; RF04 agrupa por variante.
- Coleção com item apontando para modelo (não variante): segue a regra atual de posse do modelo (qualquer variante possuída); não recalcular diferente.
- Coleção com `expected > 1`: pesa unidades, não linhas; o percentual e as listas usam unidades.
- Exportação sem dados: botão desabilitado com mensagem; não gera arquivo vazio.
- Giro de tela/redimensionamento: filtros e seleção de agrupamento/base são preservados; nada é recalculado com valores diferentes.
- Fonte do sistema em 200% e janela compacta: textos quebram, valores não são cortados; listas e gráficos continuam utilizáveis.

## 6. Requisitos funcionais

### 6.1 Módulo, navegação e estado (FR-6001–FR-6012)

- **FR-6001**: O módulo DEVE ser acessado por Ajustes → Relatórios (`settings/reports`), mantendo a rota e os cinco destinos da navegação principal; NÃO DEVE criar aba nova.
- **FR-6002**: A tela hub DEVE conter duas áreas: «Relatórios analíticos» com os seis relatórios (título, descrição curta de uma linha e ícone) e «Inventário» com a exportação atual em PDF/CSV/XLSX, preservada sem regressão.
- **FR-6003**: Cada relatório DEVE abrir em tela própria abaixo de `settings/reports`, com `SubscreenTopBar` (voltar, título, ajuda `?`). Voltar retorna ao hub.
- **FR-6004**: Nenhuma tela de relatório DEVE alterar, criar ou excluir dados; todos os controles são de consulta, filtro, navegação ou exportação.
- **FR-6005**: Os relatórios DEVEM observar os dados locais e refletir alterações cadastrais ao voltar/atualizar; sem cópia estática para evitar números defasados.
- **FR-6006**: Cada relatório DEVE ter estados explícitos: carregando (indicador + texto), vazio (acervo sem dados), vazio por filtro (com «Limpar filtros»), erro (causa acionável + tentar novamente) e pronto. Nenhum estado deve mostrar dado inventado.
- **FR-6007**: Cada relatório DEVE informar a origem/base dos números em texto visível: quantidade de exemplares considerados, filtros ativos (ou «nenhum filtro»), período analisado quando aplicável, data da avaliação mais recente quando houver e exclusões/limitações relevantes (ex.: sem valor, sem avaliação, sem itens previstos).
- **FR-6008**: Toda contagem, grupo, mês, ranking ou percentual DEVE ter drill-down para os registros que o compõem; linhas de exemplar DEVEM abrir a ficha existente (`ExemplarDetail`) e o retorno preservar o estado do relatório.
- **FR-6009**: Todos os textos (rótulos, estados, unidades, acessibilidade, exportação) DEVEM vir de recursos pt-BR e usar a terminologia do app («exemplar», «variante», «série», «modelo»), diferenciando modelos distintos de exemplares (Constituição IV.3).
- **FR-6010**: A ajuda `?` DEVE usar o componente atual (`HelpTopBarAction`); o manual no app DEVE ganhar capítulo/registro de tela para o hub e para os seis relatórios na implementação.
- **FR-6011**: O estado de filtros e seleção de agrupamento/base DEVE sobreviver a rotação, redimensionamento e recriação da tela.
- **FR-6012**: O relatório NÃO DEVE depender de conectividade; nenhuma tela deve exibir spinner de rede nem tentar buscar dados externos.

### 6.2 RF01 — Coleção por fabricante, série e escala (FR-6020–FR-6028)

- **FR-6020**: O relatório DEVE oferecer os seis agrupamentos: fabricante; série; escala; fabricante e série; fabricante e escala; série e escala.
- **FR-6021**: Cada linha de grupo DEVE mostrar, no mínimo, quantidade de modelos distintos, quantidade de exemplares e participação percentual; o rótulo deve distinguir explicitamente «Modelos» de «Exemplares» (IV.3).
- **FR-6022**: «Modelo distinto» DEVE ser contado por `car_model.id` distinto no grupo; «exemplar» por exemplar distinto (todos os status, PD-01). O percentual DEVE ser calculado sobre o total de exemplares considerados (com filtros), com uma casa decimal; total zero mostra «Sem dados», não 0%.
- **FR-6023**: Fabricante DEVE ser o fabricante do modelo (`car_model.manufacturer_id`); série DEVE ser a série da variante (`variant.series_id`); variante sem série entra no grupo «Sem série». Escala DEVE ser `car_model.scale` como cadastrada.
- **FR-6024**: A ordenação padrão DEVE ser por exemplares (maior primeiro), depois modelos (maior primeiro), depois rótulo em ordem alfabética; o rótulo do grupo deve incluir os nomes das dimensões combinadas.
- **FR-6025**: O drill-down de um grupo DEVE listar os exemplares que o compõem (código interno, modelo, variante, condição, localização) com acesso à ficha.
- **FR-6026**: O relatório DEVE aplicar os filtros do §8 (fabricante, série, escala, variante, localização, condição); a base e o percentual se recalculam com os filtros.
- **FR-6027**: O relatório NÃO DEVE tratar variantes diferentes do mesmo modelo como um único modelo; nem somar exemplares de variantes diferentes como se fossem o mesmo item.
- **FR-6028**: O relatório NÃO DEVE exibir valores monetários (nem custo, nem avaliação).

### 6.3 RF02 — Miniaturas mais caras (FR-6040–FR-6050)

- **FR-6040**: O relatório DEVE oferecer duas bases de valor selecionáveis: «Valor estimado» (última avaliação cadastrada) e «Valor pago» (custo total da aquisição); a base ativa DEVE estar sempre visível. Padrão: «Valor estimado» (recomendação; ver PD-02/PD-09).
- **FR-6041**: Cada item DEVE mostrar: foto principal (quando existir; sem foto, o mesmo espaço/placeholder do Catálogo), modelo, fabricante, série (ou «Sem série»), variante (cor/ano), código interno do exemplar, valor da base escolhida, data de referência (data da avaliação para estimado; data da aquisição para pago), valor de aquisição quando existir e diferença quando os dois valores existirem.
- **FR-6042**: A ordenação DEVE ser pela base escolhida; o usuário DEVE poder alternar entre maior→menor (padrão) e menor→maior.
- **FR-6043**: A base «Valor estimado» DEVE usar a avaliação mais recente pela ordem `date DESC, created_at DESC`, com a fonte (`source`) e a data exibidas quando presentes; DEVE exibir a ressalva «Estimativa do colecionador — não é preço de mercado» (texto existente reutilizado).
- **FR-6044**: A base «Valor pago» DEVE usar `Acquisition.totalCost()` (preço + frete − desconto; nulo sem preço). Ela NUNCA deve ser rotulada como valor de mercado ou estimativa.
- **FR-6045**: Exemplares sem valor na base escolhida NÃO DEVEM entrar no ranking nem receber R$ 0,00; DEVEM ser contados no rodapé/nota da base («N exemplares sem avaliação» ou «N exemplares sem valor de aquisição»).
- **FR-6046**: A diferença (estimado − pago) DEVE aparecer somente quando os dois valores existirem; sem um deles, exibir «Sem estimativa»/«Sem valor de aquisição», não zero.
- **FR-6047**: O filtro de período (quando aplicado) usa a data de referência da base escolhida (avaliação para estimado; aquisição para pago); sem filtro, entram todos.
- **FR-6048**: A lista DEVE mostrar rolagem eficiente para coleções grandes (sem limite arbitrário) e permitir abrir a ficha do exemplar por item.
- **FR-6049**: A linha DEVE exibir cada valor com rótulo próprio («Pago», «Estimado», «Diferença»), sem misturar os conceitos nem usar cor como único diferenciador.
- **FR-6050**: Valores DEVEM ser formatados em BRL com a função atual; nenhuma conversão de moeda é feita.

### 6.4 RF03 — Gastos por período (FR-6060–FR-6074)

- **FR-6060**: O relatório DEVE oferecer os períodos: Últimos 7 dias, Últimos 30 dias (padrão), Últimos 90 dias, Últimos 12 meses, Ano atual, Ano anterior e Personalizado; o período ativo DEVE aparecer no título/nota.
- **FR-6061**: As datas-base são `acquisition.date` (ISO `AAAA-MM-DD`, inclusiva nas duas pontas) e a data local do aparelho como «hoje», com as seguintes janelas:
  - Últimos 7 dias: hoje−6 até hoje;
  - Últimos 30 dias: hoje−29 até hoje;
  - Últimos 90 dias: hoje−89 até hoje;
  - Últimos 12 meses: do primeiro dia do mês 11 meses antes do mês atual até hoje (12 meses-calendário, incluindo o atual);
  - Ano atual: 1º de janeiro do ano corrente até hoje;
  - Ano anterior: 1º de janeiro a 31 de dezembro do ano anterior;
  - Personalizado: de/até informados pelo usuário, inclusivos; ponta em branco = sem limite daquele lado; as duas em branco = todo o período.
- **FR-6062**: Total gasto DEVE ser a soma do custo total (preço + frete − desconto) das aquisições do período pertencentes a exemplares do acervo (todos os status, PD-01), com as saídas identificadas à parte; aquisições com preço nulo NÃO entram na soma e DEVEM ser contadas à parte como «sem valor informado». Cada aquisição é contada exatamente uma vez (1:1 com exemplar).
- **FR-6063**: «Quantidade de compras» DEVE contar as aquisições com custo informado no período; as sem valor informado DEVEM aparecer em contagem separada.
- **FR-6064**: Gastos por mês DEVEM ser agrupados por `substr(acquisition.date, 1, 7)` (AAAA-MM), em ordem cronológica crescente; para períodos com as duas pontas definidas, meses do intervalo sem gasto DEVEM aparecer com R$ 0,00 para mostrar a evolução; para períodos abertos, apenas meses com gasto.
- **FR-6065**: Gastos por fabricante DEVEM agrupar pelo fabricante do modelo da variante do exemplar; gastos por série DEVEM agrupar pela série da variante, com «Sem série» para nulos.
- **FR-6066**: «Gastos por categoria» NÃO DEVE ser exibido: não existe categoria no modelo (lacuna registrada no §3.2).
- **FR-6067**: A comparação DEVE usar o período imediatamente anterior de mesma duração (para «Ano atual», o mesmo intervalo do ano anterior; para «Ano anterior», o ano retrasado; para personalizado com início definido, a janela de mesma quantidade de dias imediatamente antes; sem início definido, não há comparação). Mostrar total do período atual, total do período anterior, diferença absoluta (atual − anterior) e, quando o anterior for maior que zero, variação percentual com uma casa; quando o anterior for zero, mostrar «sem base de comparação» e a diferença absoluta.
- **FR-6068**: Os grupos (mês, fabricante, série) DEVEM somar exatamente o total gasto do período, sem incluir duas vezes o mesmo exemplar nem contar vendas/trocas como gasto.
- **FR-6069**: Vendas e trocas concluídas NÃO DEVEM ser somadas como gasto nem como compra; se mencionadas, ficam em nota separada e não alteram os totais de gasto.
- **FR-6070**: O drill-down de mês, fabricante ou série DEVE listar as aquisições que compõem o grupo (código, modelo, fabricante, série, data, preço, frete, desconto, total) com acesso à ficha.
- **FR-6071**: Aquisições sem valor DEVEM ser listadas/contadas em bloco separado («Sem valor informado»), com possibilidade de ver quais são, sem somá-las ao total.
- **FR-6072**: Valores de período inválido (de > até) DEVEM ser rejeitados com a mensagem atual de período invertido, mantendo o último período válido aplicado.
- **FR-6073**: O relatório DEVE suportar os filtros do §8 aplicáveis (fabricante, série, escala, variante, localização, condição, faixa de valor sobre o custo total).
- **FR-6074**: O nome do relatório e a nota de origem DEVEM deixar claro que a base são as aquisições de exemplares possuídos e que não há outros tipos de despesa no app.

### 6.5 RF04 — Duplicatas disponíveis (FR-6080–FR-6088)

- **FR-6080**: O relatório DEVE agrupar exemplares da população (todos os status, PD-01) por `variant_id`, incluindo apenas variantes com mais de um exemplar — a mesma regra de Duplicados e do Painel, com saídas identificadas. Duas variantes diferentes do mesmo modelo NÃO são duplicatas.
- **FR-6081**: Cada grupo DEVE mostrar foto principal, fabricante, modelo, série (ou «Sem série»), variante (cor/ano), quantidade total de exemplares, quantidade de exemplares disponíveis para troca ou venda e a situação de cada exemplar.
- **FR-6082**: «Disponível» DEVE significar oferta existente com disponibilidade `TRADE`, `SALE` ou `BOTH` (`UNAVAILABLE` e ausência de oferta não são disponíveis). A negociação ativa DEVE ser exibida separadamente, sem ser confundida com disponibilidade nem removida da contagem.
- **FR-6083**: A quantidade disponível DEVE ser a contagem de exemplares do grupo com oferta disponível; o grupo DEVEM aparecer mesmo com 0 disponíveis (indicado como «Nenhum exemplar disponível»), com resumo «N grupos · M com exemplar disponível».
- **FR-6084**: Cada exemplar do grupo DEVE ser listado com código interno, condição, disponibilidade (Troca/Venda/Ambos/Não disponível/Sem oferta) e indicação de negociação ativa; tocar no exemplar abre a ficha.
- **FR-6085**: O relatório DEVE suportar os filtros do §8 aplicáveis (fabricante, série, escala, variante, localização, condição); filtros de período, valor e faixa não se aplicam.
- **FR-6086**: O relatório NÃO DEVE usar preço de aquisição nem avaliação como se fossem preço pedido; se exibir `asking_price_cents`, rotular como «Preço pedido na oferta».
- **FR-6087**: A ordenação padrão DEVE ser por quantidade total (maior primeiro), depois disponível (maior primeiro), depois fabricante/modelo/variante em ordem alfabética.
- **FR-6088**: Sem duplicatas no acervo (ou nos filtros), mostrar estado vazio explicativo, sem gráfico ou zero falso.

### 6.6 RF05 — Modelos mais valorizados (FR-6100–FR-6114)

- **FR-6100**: Cada linha do ranking DEVE corresponder a um exemplar da população (todos os status, PD-01) com custo de aquisição e avaliação atual válidos (ver §7); modelo e variante são identificação, e exemplares diferentes do mesmo modelo/variante aparecem em linhas separadas com seu código (ver PD-02 para agregação).
- **FR-6101**: «Valor de aquisição» DEVE ser `Acquisition.totalCost()` (preço + frete − desconto; nulo se preço nulo); «Valor atual» DEVE ser a avaliação mais recente (`date DESC, created_at DESC`), exibida com data e fonte e rotulada como estimativa do colecionador, nunca como preço de mercado.
- **FR-6102**: Variação absoluta DEVE ser `valor atual − valor de aquisição` (em centavos); variação percentual DEVE ser `((valor atual − valor de aquisição) / valor de aquisição) × 100` somente quando o custo de aquisição for maior que zero, arredondada a uma casa decimal (meio para cima), com sinal. Variações negativas DEVEM ser exibidas com sinal e texto (ex.: «−12,3% · desvalorização»), não só por cor.
- **FR-6103**: Custo de aquisição igual a zero é valor informado válido: a variação absoluta é calculada (`valor atual − 0`) e o percentual é exibido como «não calculável (aquisição igual a zero)»; não é ausência de dado nem divisão por zero.
- **FR-6104**: Sem avaliação cadastrada ou sem valor de aquisição (preço nulo), o exemplar NÃO DEVE entrar no ranking; deve ser contado em «Sem dados suficientes», indicando o motivo («sem avaliação» / «sem valor de aquisição»). Nenhum valor deve ser inventado.
- **FR-6105**: Quando a data da avaliação usada for anterior à data da aquisição, o exemplar NÃO DEVE receber valorização calculada; deve ser listado em «Datas inconsistentes» com as duas datas, fora do ranking.
- **FR-6106**: Cada linha DEVE mostrar modelo, variante, código, foto principal (quando houver), valor de aquisição, valor atual estimado, variação absoluta, variação percentual (ou motivo de não cálculo) e o período considerado (data da aquisição → data da avaliação atual), no formato de data já usado no app.
- **FR-6107**: O histórico de avaliações, quando existir mais de uma avaliação, DEVE poder ser consultado no detalhe da linha/ficha; se exibida uma comparação entre as duas últimas avaliações, rotular como «desde a avaliação anterior», distinta da valorização principal (aquisição → atual).
- **FR-6108**: A ordenação padrão DEVE ser por variação percentual decrescente, com opção de ordenar por variação absoluta decrescente; percentuais não calculáveis nunca devem ser ordenados como se fossem 0% ou infinitos.
- **FR-6109**: O topo do relatório DEVE mostrar indicadores: exemplares com base completa, valorizados (> 0), desvalorizados (< 0), estáveis (= 0), sem dados suficientes e datas inconsistentes; os indicadores devem somar o total de exemplares considerados (com filtros).
- **FR-6110**: O filtro de período DEVE aplicar-se à data da avaliação atual usada; sem filtro, entram todas. A faixa de valores, se usada, aplica-se ao valor atual estimado; demais filtros do §8 conforme o §8.
- **FR-6111**: O relatório NÃO DEVE classificar um exemplar como valorizado apenas por ele ter preço de aquisição alto ou por existir avaliação isolada sem aquisição comparável.
- **FR-6112**: A linha DEVE abrir a ficha do exemplar (e o histórico de avaliações existente) ao toque.
- **FR-6113**: O relatório DEVE informar na nota de origem quantos exemplares foram excluídos do ranking e por quê (sem avaliação, sem aquisição, datas inconsistentes).
- **FR-6114**: Valores em BRL, centavos inteiros; nenhuma conversão de moeda.

### 6.7 RF06 — Coleção completa versus incompleta (FR-6130–FR-6142)

- **FR-6130**: O relatório DEVE analisar as coleções ativas (não arquivadas) definidas pelo usuário, reutilizando exatamente a regra do `CollectionProgressCalculator` e dos itens da coleção (itens colecionáveis, `expected`, `non_collectible`).
- **FR-6131**: Para cada coleção, DEVEM ser apresentados: itens previstos (linhas), unidades esperadas (soma de `expected` dos colecionáveis), unidades adquiridas (regra atual, com teto no esperado), unidades faltantes, percentual de conclusão e status. Rótulos DEVEM distinguir «itens» de «unidades» e de «modelos», sem chamar exemplar de modelo (IV.3).
- **FR-6132**: O percentual DEVE ser o mesmo do Painel e da tela Coleções (`CollectionProgress.percent`: inteiro de 0 a 100 por truncamento); quando não houver itens conhecidos (`known = 0`), exibir «—» e não 0% nem 100%.
- **FR-6133**: Os status DEVEM ser:
  - **Completa**: `known > 0` e `owned >= known`;
  - **Incompleta**: `known > 0` e `owned < known`;
  - **Sem definição de itens esperados**: nenhum item na coleção ou `known = 0` (todos não colecionáveis ou `expected = 0`);
  - **Dados insuficientes**: há itens colecionáveis com unidade esperada, mas algum item colecionável tem `expected = 0`, ou aponta para alvo arquivado/ausente que impede a verificação; nesse caso a coleção NÃO pode ser apresentada como completa.
- **FR-6134**: Para cada coleção DEVEM existir listas de itens faltantes (rótulo, unidades faltantes) e de itens já adquiridos (rótulo, unidades adquiridas/esperadas), com o mesmo rótulo usado nas telas de Coleções; coleções com `itemCount` grande devem rolar sem perda.
- **FR-6135**: O relatório DEVE permitir abrir a coleção na tela existente (`CollectionDetail`) e abrir a ficha de exemplares relacionados quando aplicável; voltar mantém o estado do relatório.
- **FR-6136**: Séries do catálogo NÃO têm lista de itens previstos. O relatório DEVE listar as séries sem coleção que as defina como «Sem definição de itens esperados», sem atribuir percentual ou selo de completa/incompleta. NÃO DEVE inferir itens previstos do catálogo, da lista de desejos ou de raridades.
- **FR-6137**: A seção «Evolução da completude» DEVE informar que o app não registra histórico de completude; nenhuma curva, percentual passado ou data de conclusão deve ser inventada (ver PD-06).
- **FR-6138**: O relatório NÃO DEVE aplicar filtros de fabricante/série/escala/localização/condição/período aos itens da coleção (isso mudaria o significado de «completa»); DEVE oferecer filtro local por status (Todas/Completas/Incompletas/Sem definição/Dados insuficientes) e ordenação alfabética ou por percentual. «Limpar filtros» volta a «Todas».
- **FR-6139**: Coleções arquivadas NÃO DEVEM aparecer. Coleção recém-criada sem itens aparece como «Sem definição de itens esperados».
- **FR-6140**: Variantes e edições especiais são itens distintos quando modeladas como itens de coleção distintos; o relatório não deve mesclá-las nem criar itens que não existam em `collection_item`.
- **FR-6141**: O relatório NÃO DEVE usar a lista de desejos como referência de completude: desejo não é item previsto de coleção.
- **FR-6142**: Sem coleções ativas (ou sem resultado para o filtro de status), mostrar estado vazio explicativo.

### 6.8 Filtros e personalização (FR-6160–FR-6168)

- **FR-6160**: Definições dos filtros:
  - **Fabricante**: fabricante do modelo do exemplar;
  - **Série**: série da variante, com opção «Sem série»;
  - **Escala**: `car_model.scale` como cadastrada;
  - **Variante**: variante específica (modelo + cor/ano/código);
  - **Localização**: `exemplar.location_id`, incluindo as sublocalizações (mesma regra de Localização);
  - **Condição**: `exemplar.condition` (`SEALED`, `LOOSE`, `DAMAGED`, `RESTORED`, `INCOMPLETE`);
  - **Faixa de valores**: mínimo e/ou máximo (inclusivos), em reais, aplicados ao valor indicado por relatório (§8.2);
  - **Período**: datas de/até no formato `dd/mm/aaaa` ou vazio, aplicadas à data-base indicada por relatório (§8.2).
- **FR-6161**: Filtros de dimensões diferentes combinam-se por E (interseção); dentro de uma dimensão, a seleção é única na v1 (com exceção de faixa de valores, que tem mínimo e máximo). Seleção múltipla por dimensão fica fora da v1.
- **FR-6162**: Deve existir uma ação visível «Limpar filtros» sempre que houver filtro ativo (e na área de filtros em geral), que restaura os valores padrão do relatório; filtros inválidos não são aplicados.
- **FR-6163**: Cada relatório mantém o próprio estado de filtros enquanto aberto e ao voltar do drill-down; filtros NÃO são transportados automaticamente entre relatórios diferentes (D-08; alternativa em PD-07). Sair do módulo e entrar de novo inicia no padrão.
- **FR-6164**: Filtros DEVEM ser aplicados antes das agregações: totais, contagens, percentuais e listas refletem a base filtrada; a nota de origem informa a base filtrada.
- **FR-6165**: Quando os filtros zerarem a base, mostrar «Nenhum resultado para os filtros» e «Limpar filtros»; indicadores/gráficos não exibem zeros enganosos.
- **FR-6166**: Valores inválidos (data invertida, valor mínimo maior que o máximo, número inválido) DEVEM ser rejeitados com mensagem clara e manter o último estado válido aplicado.
- **FR-6167**: O filtro «Categoria» NÃO está disponível (não existe campo no modelo); o filtro «Situação do exemplar» NÃO é filtrável na v1 (PD-03). Os relatórios incluem todos os status (PD-01), sem controle de filtro por situação. Essas ausências devem constar da documentação da funcionalidade.
- **FR-6168**: O estado dos filtros (e da aba/base/agrupamento escolhido) DEVE sobreviver à recriação/rotação da tela e ser preservado no retorno do detalhe.

### 6.9 Visualizações e gráficos (FR-6180–FR-6187)

- **FR-6180**: Cada relatório DEVE usar a visualização adequada ao dado:
  - RF01: barras horizontais + tabela/lista textual por agrupamento;
  - RF02: ranking/lista ordenada (sem gráfico obrigatório);
  - RF03: indicadores + barras por mês (evolução) + barras horizontais por fabricante/série + comparação entre períodos;
  - RF04: cartões/lista agrupada;
  - RF05: indicadores + ranking com sinal (sem gráfico obrigatório);
  - RF06: indicadores + barra de progresso por coleção + listas.
- **FR-6181**: Todo gráfico DEVE ter título, unidade (ex.: «R$», «exemplares», «%»), rótulos legíveis e legenda quando houver mais de uma série; a informação nunca depende só da cor.
- **FR-6182**: Toda visualização DEVE ter alternativa textual/tabular com os mesmos valores na própria tela (a lista de barras/valores serve de alternativa); leitores de tela devem receber descrição semântica do conjunto e o valor de cada item.
- **FR-6183**: Com ausência de dados, o gráfico é substituído por texto de vazio («Sem dados»); não desenhar barra zero ou fatia fictícia.
- **FR-6184**: Gráficos DEVEM usar os tokens/cores do `DiecastTheme` (claro/escuro), sem nova identidade visual; barras e valores devem caber na largura em 360 dp e com fonte 200%, sem rotação forçada nem rolagem horizontal de gráfico.
- **FR-6185**: Não usar fatias/rosca/pizza na v1: grupos podem ser muitos e a leitura em barra horizontal com rótulo+valor é mais acessível e consistente com as telas atuais (recomendação D-09; alternativa em PD-04).
- **FR-6186**: Não limitar arbitrariamente o número de grupos/itens exibidos; listas extensas usam rolagem eficiente, e o gráfico pode ter layout com barras que caibam no espaço (sem comprimir texto ilegível).
- **FR-6187**: Gráficos NÃO DEVEM ser apenas decoração: cada um deve responder a uma pergunta do relatório e ter valores conferíveis na lista.

### 6.10 Interface, padding e estados (FR-6200–FR-6208)

- **FR-6200**: As telas DEVEM reutilizar Material 3/`DiecastTheme`, cores, tipografia, cartões, ícones e os componentes atuais (`SubscreenTopBar`, `HelpTopBarAction`, `FormColumn`, `MetricCard`, `FlowChipGroup`, `AppActionButton`, `CompactActionRow`, `AdaptiveFieldPair`, `AdaptiveGrid`), sem criar estilo visual novo.
- **FR-6201**: Padding e espaçamento obrigatórios:
  - telas empilhadas (hub e relatórios): `SubscreenTopBar` + `FormColumn` com `contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)` e `verticalArrangement = spacedBy(12.dp)`, exatamente como `ReportsScreen` hoje;
  - cartões: `padding(16.dp)` interno, como `CreatedCard`/cartões atuais;
  - grupos de métricas: linhas com `Arrangement.spacedBy(12.dp)`, como `FinanceScreen`/Painel; `MetricCard` mantém seu padding interno atual;
  - filtros: `FlowChipGroup`, com o espaçamento interno do componente; ações: `CompactActionRow`/`AppActionButton` (espaçamento do padrão 022);
  - insets/barra do sistema: os mesmos já usados pela tela atual (Scaffold/`windowInsetsPadding(safeDrawing)`), sem margem duplicada;
  - nenhum valor arbitrário de padding ou margem fora dos tokens/constantes já usados; exceção só com justificativa de UX documentada na implementação.
- **FR-6202**: O hub DEVE seguir o mesmo cabeçalho/lista da tela atual: título «Relatórios», texto explicativo curto, lista de relatórios em cartões/linhas clicáveis; a exportação do inventário fica em seção própria com o fluxo atual (formato + botão + cartão de resultado/erro).
- **FR-6203**: Cada tela de relatório DEVE seguir a ordem: barra do topo (voltar/título/ajuda) → filtros e «Limpar filtros» → indicadores → visualização/ranking → listas/detalhes → nota de origem → seção de exportação. A seção de exportação reutiliza o padrão da tela atual (seletor de formato + «Exportar relatório» + estados).
- **FR-6204**: A tela DEVE ter estado de carregamento (texto + indicador), erro acionável (com tentar novamente) e vazio; mensagens de sucesso/erro de exportação seguem o padrão atual (cartão e botão Fechar).
- **FR-6205**: O retorno do drill-down/ficha DEVE preservar filtros, aba e posição de rolagem (ou restaurar o estado do relatório); a pilha não deve duplicar telas.
- **FR-6206**: O hub e cada relatório DEVEM oferecer ajuda `?` (`HelpTopBarAction`), e o manual no app deverá documentar as telas e os critérios de cálculo na implementação.
- **FR-6207**: Nenhum elemento somente leitura da tela de relatório pode parecer campo editável ou botão; controles interativos seguem o padrão 022 (ação principal, secundária, chips, feedback).
- **FR-6208**: A tela de relatório NÃO DEVE exibir termos ambíguos como «total de carros»; usar «exemplares», «modelos», «variantes», «itens», «unidades».

### 6.11 Responsividade (FR-6220–FR-6226)

- **FR-6220**: Declaração por classe de janela (Material 3/Constituição VII):
  - **Compacta (< 600 dp)**: uma coluna; hub em lista; filtros em `FlowChipGroup` que quebra linhas; métricas em duas colunas quando couberem ou empilhadas se o texto não couber; gráficos em largura total; listas em cartões; rolagem vertical; sem rolagem horizontal nem corte de valores.
  - **Média (600–839 dp)**: `FormColumn` centralizada com largura máxima existente; hub pode usar `AdaptiveGrid` (cartões por tamanho mínimo) em vez de lista de largura total; métricas e gráficos em duas colunas quando o conteúdo couber; controles/filtros alinhados à largura da coluna; nada esticado.
  - **Expandida (≥ 840 dp)**: mesmos princípios, com `AdaptiveGrid` aproveitando mais colunas no hub e, no relatório, conteúdo limitado pela largura de leitura do `FormColumn`, com gráfico e lista/ranking lado a lado quando fizer sentido, mantendo a mesma lógica e os mesmos dados; sem interface separada de tablet.
- **FR-6221**: Em paisagem compacta (altura reduzida), o conteúdo DEVE rolar e os filtros/exportação continuarem alcançáveis; nenhum controle fica embaixo da barra do sistema ou da dobra.
- **FR-6222**: A orientação NÃO DEVE ser bloqueada; redimensionar/dobrar recomputa o layout preservando filtros, base, agrupamento e abas; nenhum dado muda com o tamanho.
- **FR-6223**: Textos longos (fabricante/série/variante) DEVEM quebrar ou truncar sem empurrar valores para fora da largura (como em `SpendingRow` atual); números monetários longos não podem ser cortados.
- **FR-6224**: Alvos de toque ≥ 48 dp nos chips, linhas clicáveis, ícones e botões; linhas de lista clicáveis devem ter área de toque suficiente.
- **FR-6225**: A adaptação segue a arquitetura atual (classes de janela do projeto, `FormColumn`, `AdaptiveGrid`, `AdaptiveFieldPair`); não criar layout independente para tablet.
- **FR-6226**: O comportamento em cada classe deve ser coberto por testes instrumentados (compacta e ao menos uma classe maior), inclusive fonte 200% e tema escuro.

### 6.12 Acessibilidade (FR-6240–FR-6245)

- **FR-6240**: Todos os controles e ícones DEVEM ter rótulo/descrição de acessibilidade; botões usam texto visível; lápis/ícones usam `contentDescription` em pt-BR.
- **FR-6241**: Gráficos DEVEM expor descrição textual do conjunto e valores acessíveis (semântica/`contentDescription` e lista textual equivalente); leitor de tela deve conseguir chegar a cada valor.
- **FR-6242**: Informação NÃO DEVE depender só de cor; variações negativas e status têm sinal/ícone/texto; contraste usa os tokens do tema claro/escuro.
- **FR-6243**: A interface DEVE suportar fonte ampliada do sistema (até 200%), sem corte de texto essencial nem sobreposição.
- **FR-6244**: Alvos de toque ≥ 48 dp, foco/ordem de leitura coerente com a hierarquia visual (cabeçalho → filtros → indicadores → dados → origem → exportação).
- **FR-6245**: Testes de acessibilidade DEVEM cobrir rótulos, alvos e alternativa textual dos gráficos (mesmo padrão de `ResponsiveAccessibilityTest`/testes atuais).

### 6.13 Offline, privacidade e segurança (FR-6260–FR-6265)

- **FR-6260**: Os relatórios DEVEM funcionar 100% offline (Constituição VI.10): todas as consultas, cálculos, filtros, gráficos, exportação e navegação são locais; nenhuma chamada de rede é necessária ou permitida para exibir dados.
- **FR-6261**: Nenhuma permissão nova (internet, armazenamento etc.) DEVE ser adicionada; exportação usa SAF como hoje.
- **FR-6262**: Dados de relatórios NÃO DEVEM ser enviados a serviços externos nem para telemetria; logs/diagnósticos não registram valores financeiros nem conteúdo dos relatórios (manter sanitização atual).
- **FR-6263**: Relatórios são somente leitura (FR-6004); não geram alterações no banco nem trilha de auditoria. Exportações são gravadas apenas no destino escolhido pelo usuário via SAF.
- **FR-6264**: Valores monetários usam `Long` em centavos e regras de arredondamento exatas; percentuais são calculados com precisão decimal e arredondados só na apresentação; nenhum valor flutuante para dinheiro.
- **FR-6265**: A exportação CSV/XLSX DEVE neutralizar valores de texto que possam ser interpretados como fórmula por planilhas (ex.: iniciados por `=`, `+`, `-`, `@`), conforme boa prática de segurança, sem alterar os dados exibidos no app.

### 6.14 Exportação de relatórios (FR-6280–FR-6288)

- **FR-6280**: Cada relatório DEVE permitir exportar em PDF, CSV e XLSX, reutilizando `ReportFormat`, `ReportWriters`, `PdfReportWriter` e o fluxo SAF/`ReportsViewModel` existentes; não criar formato ou escritor duplicado.
- **FR-6281**: A exportação DEVE respeitar exatamente os filtros, agrupamento/base, ordenação e período aplicados na tela no momento do toque.
- **FR-6282**: Todo arquivo exportado DEVE conter: título do relatório, data/hora de geração, período analisado (ou «todo o período»), filtros ativos (ou «nenhum»), indicadores/resumo, tabelas com as linhas exibidas e identificação de unidades («R$», «%», «exemplares») e da moeda (BRL).
- **FR-6283**: O arquivo DEVE reproduzir as ressalvas do relatório: valor estimado é estimativa do colecionador, não preço de mercado; base analisada e exclusões (sem valor, sem avaliação, sem dados, sem definição de itens esperados); datas inconsistentes quando houver.
- **FR-6284**: Estrutura dos formatos (recomendação, ver PD-05): PDF com seções/tabelas e indicadores (sem gráficos desenhados na v1); XLSX com uma aba de resumo/filtros e uma aba por tabela de dados; CSV com a tabela principal de dados (detalhe), em UTF-8 com BOM. Para relatórios com mais de uma tabela, XLSX/PDF trazem todas; o CSV traz a tabela principal.
- **FR-6285**: Nome do arquivo DEVE usar `ReportWriters.fileName` com slug próprio do relatório e data/hora local; ex.: `colecao-mais-caras-AAAAMMDD-HHMMSS.pdf`.
- **FR-6286**: Nenhum dado ausente pode ser exportado como zero: usar «não informado»/«sem dados» conforme o caso; diferenças sem base ficam com o texto de motivo.
- **FR-6287**: A geração DEVE ocorrer fora da thread principal com indicador de progresso, mensagem de sucesso (arquivo e quantidade de linhas/tabelas) e erro acionável com o padrão atual; não bloquear a interface.
- **FR-6288**: Com base vazia (sem acervo ou sem resultado para os filtros), a ação de exportar DEVE ficar desabilitada com explicação; não gerar arquivo vazio. Exportação não grava em local fixo nem sobrescreve sem a escolha do usuário.

### 6.15 Desempenho (FR-6300–FR-6306)

- **FR-6300**: As consultas de relatório DEVEM evitar N+1: agregar no banco quando possível e carregar detalhes (drill-down) sob demanda; usar os índices existentes do schema v5 (sem migração nesta feature).
- **FR-6301**: Cálculos e leitura do banco DEVEM rodar fora da thread principal; a interface não deve congelar ao abrir, filtrar ou exportar.
- **FR-6302**: Recomputar somente quando os dados ou filtros mudarem; evitar consultas repetidas a cada recomposição ou rolagem.
- **FR-6303**: Listas longas DEVEM usar listas lazy/paginação quando o volume justificar, sem limite arbitrário que esconda dados; exportação deve processar grandes volumes em lote/memória controlada.
- **FR-6304**: Metas mensuráveis no emulador de referência (§19) com a base de 500 variantes/exemplares do `tools/benchmark_seed.py`: abertura/renderização completa de qualquer relatório ≤ 2 s; aplicação de filtro ≤ 1 s; exportação ≤ 5 s; sem ANR. Medições não são garantia de aparelho físico (mesma ressalva da spec 003).
- **FR-6305**: Se os testes de desempenho provarem necessidade de índice novo, a migração DEVE ser versionada, determinística e não destrutiva (Constituição I.10/R.8), aprovada antes; sem isso, otimizar consultas e agregações na aplicação.
- **FR-6306**: Atualização cadastral (novo exemplar, edição de aquisição/avaliação, criação de duplicata/coleção) DEVE refletir no relatório ao voltar/atualizar; nenhum número deve ficar defasado.

### 6.16 Requisitos não funcionais (FR-6320–FR-6330)

- **FR-6320**: Os relatórios DEVEM funcionar offline e sem permissão nova (FR-6260, FR-6261).
- **FR-6321**: NÃO DEVEM ser adicionadas dependências externas; qualquer exceção depende de aprovação (PD-04) e ADR (R.4/R.5/R.13).
- **FR-6322**: A interface NÃO DEVE bloquear: leitura, cálculo e exportação rodam fora da thread principal (FR-6301).
- **FR-6323**: A nova funcionalidade DEVE preservar o tamanho e o tempo de inicialização do app; sem biblioteca nova, o delta esperado é ≈ 0 (R.13).
- **FR-6324**: Todo texto exibido e exportado DEVE estar em pt-BR (FR-6009, Constituição IV.1).
- **FR-6325**: A consistência visual com as telas atuais DEVE ser mantida em tema claro/escuro, tipografia, cartões, botões e padding (FR-6200, FR-6201).
- **FR-6326**: A funcionalidade DEVE ser acessível (FR-6240–FR-6245) e responsiva nas classes de janela (FR-6220–FR-6226).
- **FR-6327**: O desempenho DEVE atender às metas de FR-6304/SC-010, verificado no emulador de referência.
- **FR-6328**: Os números DEVEM ser consistentes com as telas de origem e rastreáveis (RC-14, RC-15, SC-005).
- **FR-6329**: A implementação DEVE reutilizar domínio, repositórios, DAOs e componentes existentes sem duplicar regra de negócio (Constituição II.5; D-05).
- **FR-6330**: A funcionalidade NÃO DEVE alterar schema, migrações, regras de negócio ou permissões dos módulos existentes; se um índice for comprovadamente necessário, aplicar FR-6305 e aprovação prévia.

## 7. Regras de negócio e de cálculo

### 7.1 Regras de negócio

- **RN-01 — Somente leitura**: relatórios não criam, alteram nem excluem registros; toda alteração é feita nas telas de origem.
- **RN-02 — População**: totais, contagens, rankings e percentuais consideram todos os status; vendidos, trocados e arquivados entram e são identificados como saídas (PD-01).
- **RN-03 — Modelo, variante e exemplar não se misturam**: contagens e rótulos distinguem os três conceitos; variantes diferentes do mesmo modelo nunca são a mesma variante nem duplicata.
- **RN-04 — Valor pago não é valor de mercado**: aquisição é custo pago; avaliação é estimativa do colecionador; não existe preço de mercado separado no modelo. O app nunca rotula um como outro.
- **RN-05 — Sem valor inventado**: dado ausente fica ausente, com texto próprio; não vira zero, sentinela ou estimativa.
- **RN-06 — Valorização exige base completa**: só há valorização com custo de aquisição e avaliação atual; custo zero permite absoluta, mas não percentual; data de avaliação anterior à aquisição não gera valorização.
- **RN-07 — Duplicata é repetição da mesma variante**: grupo só existe com mais de um exemplar da mesma `variant_id` na população (todos os status, PD-01); oferta disponível e negociação ativa são informações distintas.
- **RN-08 — Completude exige referência**: só há «completa»/«incompleta» para coleção personalizada com itens previstos; série sem coleção, coleção vazia/sem colecionáveis e itens inconsistentes não recebem selo de completa; desejo não é item previsto; raridade não define completude.
- **RN-09 — Raridade não é valor**: classificações de raridade não alteram preço, valorização, gasto ou completude destes relatórios (spec 021, D-05).
- **RN-10 — Vendas e trocas não são gasto**: saídas de acervo não entram como compra nem como despesa nos relatórios financeiros.
- **RN-11 — Filtros não mudam regra**: filtram a base de dados, mas nunca alteram fórmulas, população ou significado dos indicadores; filtros não aplicáveis não são oferecidos.
- **RN-12 — Moeda única**: valores em BRL, centavos inteiros; sem conversão (Anexo A, A7).
- **RN-13 — Sem alteração de outros módulos**: nenhuma regra dos módulos existentes muda para acomodar os relatórios; divergência de conceito é tratada na SPEC, não no código de origem.

### 7.2 Regras de cálculo e integridade dos dados

- **RC-01 — População**: todos os exemplares, independentemente de `status`; saídas (`SOLD`, `TRADED`, `ARCHIVED`) são identificadas separadamente (PD-01).
- **RC-02 — Modelo × variante × exemplar**: contagem de modelos distintos por `car_model.id`; variantes por `variant.id`; exemplares por `exemplar.id`. Nunca contar exemplares como modelos nem variantes diferentes como a mesma variante (Constituição I.1/I.3).
- **RC-03 — Participação (RF01)**: `percentual = (exemplares do grupo ÷ total de exemplares considerados) × 100`, arredondado a 1 casa (meio para cima); total zero → «Sem dados».
- **RC-04 — Custo de aquisição**: `total = price_cents + shipping_cents − discount_cents`; se `price_cents` for nulo, o custo é ausente (não é zero); frete/desconto nulos valem zero na soma quando há preço. Regra idêntica a `Acquisition.totalCost()` e ao `FinanceDao`.
- **RC-05 — Valor atual estimado**: última avaliação pela ordem `date DESC, created_at DESC` (mesma do `ValuationDao`), com a data e a fonte; é estimativa do colecionador, nunca preço de mercado.
- **RC-06 — Valorização (RF05)**: `variação absoluta = valuation.value_cents − acquisition.totalCost()`; `variação percentual = (variação absoluta ÷ custo de aquisição) × 100` somente se `custo > 0`; 1 casa decimal (meio para cima), com sinal. Custo zero: absoluta calculada, percentual «não calculável». Custo/avaliação ausentes: fora do ranking, contados por motivo. Data da avaliação anterior à aquisição: fora do ranking, «Datas inconsistentes». Variação negativa é permitida e exibida.
- **RC-07 — Períodos (RF03)**: as janelas de FR-6061, inclusivas, com data local do aparelho; `acquisition.date` é texto ISO, comparação cronológica direta. Período personalizado invertido é inválido.
- **RC-08 — Agregação financeira (RF03)**: total = soma dos custos das aquisições do período; cada aquisição é contada uma vez por ser 1:1 com o exemplar; grupos por mês/fabricante/série devem somar o total; aquisições sem valor ficam fora da soma e aparecem contadas à parte; vendas/trocas não são gasto.
- **RC-09 — Comparação (RF03)**: janela anterior de mesma duração; `diferença = total atual − total anterior`; `percentual = (diferença ÷ total anterior) × 100` somente se anterior > 0; anterior = 0 → «sem base de comparação»; sem início definido no personalizado → sem comparação.
- **RC-10 — Duplicatas (RF04)**: agrupar exemplares da população (todos os status, PD-01) por `variant_id`, somente grupos com contagem > 1; disponível = oferta com `TRADE`/`SALE`/`BOTH`; negociação ativa é informação separada; variantes diferentes nunca se misturam.
- **RC-11 — Completude (RF06)**: única implementação é o `CollectionProgressCalculator` (unidades de itens colecionáveis, `expected` > 0, `nonCollectible` fora; percentual inteiro 0–100; `known = 0` não é completa). O relatório não recalcula por outra fórmula; status de dados insuficientes é uma classificação de apresentação baseada nos itens (FR-6133).
- **RC-12 — Arredondamento e moeda**: dinheiro em centavos inteiros e formatação `formatMoneyPtBr` (BRL); percentuais com uma casa decimal (exceto RF06, que usa o inteiro existente para não divergir de Painel/Coleções); não usar `Double` para dinheiro.
- **RC-13 — Ausência**: `null` = ausente = texto «não informado»/«sem dados»/«sem avaliação»/«sem valor»; nunca 0, sentinela ou valor inventado (Constituição I.9).
- **RC-14 — Consistência com telas de origem**: qualquer número de relatório que represente o mesmo conceito do Painel/Financeiro/Duplicados/Coleções/Inventário DEVE ser igual ao da tela de origem com os mesmos dados e filtros; testes comparam os dois caminhos.
- **RC-15 — Rastreabilidade**: todo agregado é decomposto nos registros que o formam (drill-down), e a nota de origem diz base, filtros, período e exclusões; exportação reproduz as mesmas informações.

## 8. Filtros e personalização — matriz de aplicação

### 8.1 Filtros por relatório

| Filtro | RF01 Composição | RF02 Mais caras | RF03 Gastos | RF04 Duplicatas | RF05 Valorização | RF06 Completude |
|---|---|---|---|---|---|---|
| Fabricante | Sim | Sim | Sim | Sim | Sim | Não (muda o conceito de completa) |
| Série (inclui «Sem série») | Sim | Sim | Sim | Sim | Sim | Não |
| Escala | Sim | Sim | Sim | Sim | Sim | Não |
| Variante | Sim | Sim | Sim | Sim | Sim | Não |
| Localização (inclui sublocalizações) | Sim | Sim | Sim | Sim | Sim | Não |
| Condição do exemplar | Sim | Sim | Sim | Sim | Sim | Não |
| Período | Não (foto atual) | Sim (data da base escolhida) | Sim (data da aquisição) | Não (foto atual) | Sim (data da avaliação atual) | Não |
| Faixa de valores (R$) | Não | Sim (valor da base) | Sim (custo total) | Não | Sim (valor atual estimado) | Não |
| Categoria | Não disponível (sem campo) | Não disponível (sem campo) | Não disponível (sem campo) | Não disponível (sem campo) | Não disponível (sem campo) | Não disponível (sem campo) |
| Situação do exemplar | Não filtrável (inclui todos os status) | Não filtrável (inclui todos os status) | Não filtrável (inclui todos os status) | Não filtrável (inclui todos os status) | Não filtrável (inclui todos os status) | Não filtrável (inclui todos os status) |
| Status da coleção (local) | — | — | — | — | — | Sim (Todas/Completas/Incompletas/Sem definição/Dados insuficientes) |

### 8.2 Regras gerais de filtro

- Aplicar filtros antes de contar, somar ou ordenar; base filtrada aparece na nota de origem.
- «Limpar filtros» restaura os padrões do relatório (RF03: Últimos 30 dias; RF02: Valor estimado; RF06: Todas).
- Cada relatório guarda seu próprio estado; não transferir filtros automaticamente (PD-07).
- Filtros não aplicáveis a um relatório não são exibidos nele (não ficam escondidos aplicados de outro relatório).

## 9. Visualizações e gráficos — decisão por relatório

| Relatório | Indicadores | Gráfico/visual | Detalhe/alternativa textual |
|---|---|---|---|
| RF01 | total de modelos, total de exemplares, nº de grupos | barras horizontais por agrupamento escolhido (exemplares e %) | linhas com rótulo, modelos, exemplares, %; drill-down por grupo |
| RF02 | base ativa, nº no ranking, nº sem valor | ranking ordenado com foto | lista com pago, estimado, datas e diferença |
| RF03 | total gasto, compras, sem valor, comparação | barras verticais/linhas por mês; barras horizontais por fabricante/série | listas mensais e por grupo com valores; drill-down por aquisição |
| RF04 | nº de grupos, nº com disponível | lista/cartões agrupados | exemplares, oferta, negociação ativa |
| RF05 | base completa, valorizados, desvalorizados, estáveis, sem dados, datas inconsistentes | ranking com sinal | linha com valores, %, período e histórico |
| RF06 | completas, incompletas, sem definição, dados insuficientes | barras de progresso por coleção | listas de adquiridos/faltantes, status e motivo |

Toda visualização segue FR-6180–FR-6187 (título, unidade, legenda quando houver, alternativa textual, vazio sem gráfico falso, sem cor como único sinal, tema claro/escuro).

## 10. Fluxos de navegação

1. Ajustes → Relatórios (hub).
2. Hub → «Coleção por fabricante, série e escala» → agrupamento → grupo → lista de exemplares → Ficha do exemplar (`ExemplarDetail`) → voltar (preserva estado).
3. Hub → «Miniaturas mais caras» → base/ordem/filtros → linha → Ficha do exemplar.
4. Hub → «Gastos por período» → período/filtros → mês/fabricante/série → aquisições do grupo → Ficha do exemplar.
5. Hub → «Duplicatas disponíveis» → grupo → exemplar → Ficha do exemplar (ou tela de Duplicados existente, se aplicável, sem alterá-la).
6. Hub → «Modelos mais valorizados» → ordenação/filtros → linha → Ficha do exemplar e histórico de avaliações existente.
7. Hub → «Coleção completa versus incompleta» → coleção → detalhe da coleção existente (`CollectionDetail`) ou listas do relatório → exemplares relacionados → Ficha.
8. Qualquer relatório → «Exportar relatório» → escolher formato → seletor SAF → arquivo gerado → cartão de resultado/erro → voltar ao relatório com o mesmo estado.
9. Hub → «Inventário» → fluxo atual preservado (sem regressão).

## 11. Privacidade e segurança

- Nenhuma coleta, envio ou permissão nova; tudo local (Constituição III/VI.10).
- Exportação é ação explícita do usuário, grava apenas no Uri escolhido via SAF; não cria cópia oculta.
- Dados financeiros e de coleção não entram em logs/diagnósticos/telemetria; mensagens de erro não expõem valores de outros registros.
- CSV/XLSX neutralizam fórmulas de planilha (FR-6265).
- Relatórios não fazem escrita; integridade referencial e regras de domínio dos módulos existentes permanecem intactas.

## 12. Estratégia de testes

**Princípio**: dados controlados e resultados numéricos conferidos; nenhum relatório é aprovado só porque a tela abriu. Testes de domínio/bancos em JUnit/Robolectric (como `FinanceRepositoryTest`, `ReportsRepositoryTest`, `CollectionProgressTest`); testes de UI em Compose instrumentado (como `ResponsiveAccessibilityTest`, `ExemplarDetailResponsiveTest`, `RarityThemeTest`); benchmark/seed de grandes volumes reaproveitando `tools/benchmark_seed.py` e `hw_test_26`.

| # | Teste obrigatório (prompt) | Camada | Cenário/resultado esperado |
|---|---|---|---|
| 1 | Coleção agrupada por fabricante | Domínio + dados | 2 fabricantes com contagens e percentuais exatos |
| 2 | Coleção agrupada por série | Domínio + dados | série e «Sem série» separadas |
| 3 | Coleção agrupada por escala | Domínio + dados | escalas diferentes agrupadas pelo valor cadastrado |
| 4 | Contagem correta de modelos | Domínio + dados | mesma variante com 2 exemplares = 1 modelo; variantes diferentes = 2 modelos |
| 5 | Contagem correta de exemplares | Domínio + dados | 2 exemplares da mesma variante contam 2; todos os status (PD-01) |
| 6 | Ranking das miniaturas mais caras | Domínio + dados | ordem desc/asc e base estimado/pago conferidas |
| 7 | Tratamento de valores ausentes | Domínio + dados | sem avaliação/sem preço fora do ranking, contados; nunca R$ 0,00 |
| 8 | Gastos por diferentes períodos | Domínio + dados | cada preset e personalizado, bordas inclusivas e data-base |
| 9 | Correção dos agrupamentos financeiros | Domínio + dados | grupos somam o total; sem duplicar aquisição; sem contar venda |
| 10 | Identificação correta de duplicatas | Dados | grupo só com >1 exemplar por variante; oferta disponível |
| 11 | Diferenciação de variantes | Dados/domínio | mesmo modelo com variantes diferentes não é duplicata nem soma indevida |
| 12 | Cálculo de valorização | Domínio | absoluta e percentual conferidos; datas e fonte |
| 13 | Tratamento de variação negativa | Domínio + UI | sinal/texto de desvalorização; ordenação correta |
| 14 | Tratamento de aquisição igual a zero | Domínio + UI | absoluta calculada; percentual «não calculável» |
| 15 | Coleções completas e incompletas | Domínio + dados | percentual e status iguais ao Painel/Coleções |
| 16 | Coleções sem definição de itens esperados | Domínio + UI | vazia/só não colecionáveis/`expected=0` → status e «—» |
| 17 | Aplicação combinada de filtros | Domínio/VM | E entre dimensões e recálculo de totais |
| 18 | Limpeza dos filtros | VM + UI | restaura padrões e totais originais |
| 19 | Atualização após alterações cadastrais | Dados/VM | inserir/editar aquisição, avaliação, exemplar, coleção atualiza o fluxo do relatório |
| 20 | Consistência com telas de origem | Integração | mesmos dados → mesmos números de Financeiro, Painel, Duplicados, Coleções e Inventário |
| 21 | Funcionamento offline | Instrumentado/estático | abrir/filtrar/exportar sem rede; nenhuma chamada de rede/permissão nova |
| 22 | Exportação dos relatórios | Dados/Unit | PDF/CSV/XLSX com título, data, período, filtros, unidades, valores e ressalvas; respeita filtros |
| 23 | Tema claro e escuro | Compose UI | cores do `DiecastTheme` nos dois modos; contraste e legibilidade |
| 24 | Responsividade em smartphones | Compose UI (360 dp, paisagem, fonte 200%) | sem corte/sobreposição; filtros e exportação alcançáveis |
| 25 | Responsividade em tablets | Compose UI (700/1.000 dp) | aproveita colunas, sem esticar; padding/FormColumn preservados |
| 26 | Acessibilidade | Compose UI | rótulos, alvos ≥ 48 dp, alternativa textual de gráficos, leitura coerente |
| 27 | Desempenho com grandes coleções | Benchmark/Robolectric | 500 exemplares/variantes (e cenário maior se viável): abertura/filtro/exportação dentro das metas, sem N+1/ANR |

Complementos: casos de borda do §5, datas inconsistentes, período invertido, filtros sem resultado, item de coleção apontando para modelo, exportação vazia desabilitada, neutralização de fórmulas no CSV/XLSX.

## 13. Critérios de sucesso (SC)

- **SC-001**: Em bases de teste controladas, 100% dos números exibidos nos seis relatórios (contagens, modelos, exemplares, totais em centavos, percentuais e variações) conferem exatamente com o gabarito; nenhuma divergência tolerada.
- **SC-002**: 0 valores inventados: todo valor ausente aparece com texto de ausência; nenhum exemplar sem avaliação ou sem aquisição vira R$ 0,00 no ranking; aquisição zero tem percentual «não calculável».
- **SC-003**: 100% dos agregados (grupos, meses, rankings, percentuais) têm drill-down para os registros que os compõem, e as linhas de exemplar levam à ficha.
- **SC-004**: Filtros combinados e «Limpar filtros» produzem exatamente os mesmos números que o cálculo direto sobre a base filtrada, em 100% dos cenários de teste.
- **SC-005**: Com os mesmos dados, os números dos relatórios são idênticos aos das telas de origem para os exemplares `OWNED` (Financeiro, Painel, Duplicados, Coleções, Inventário): 0 divergências. A diferença causada por incluir saídas (PD-01) é explicada na nota de origem.
- **SC-006**: PDF, CSV e XLSX de cada relatório contêm título, data/hora, período, filtros, indicadores, tabelas, unidades/moeda e ressalvas, e respeitam os filtros aplicados.
- **SC-007**: Todos os seis relatórios funcionam offline, sem permissão nova e sem chamada de rede, incluindo filtros e exportação.
- **SC-008**: Os seis relatórios passam em verificação de tema claro/escuro, fonte 200%, janela compacta, paisagem compacta e pelo menos uma janela maior (média/expandida), sem corte, sobreposição ou controle inalcançável.
- **SC-009**: Verificações de acessibilidade passam: rótulos, alvos ≥ 48 dp, descrição e alternativa textual dos gráficos, informação não dependente só de cor.
- **SC-010**: Com a base de 500 variantes/exemplares no emulador de referência, cada relatório abre/renderiza em ≤ 2 s, aplica filtro em ≤ 1 s e exporta em ≤ 5 s, sem ANR.
- **SC-011**: Nenhuma coleção ou série é mostrada como completa sem itens previstos verificáveis; a evolução histórica da completude não é exibida como dado quando não existe.
- **SC-012**: Nenhuma regressão nos testes atuais de Relatórios/Inventário, Financeiro, Painel, Duplicados, Coleções, Ficha do exemplar, Responsividade e Tema.

## 14. Dependências

- **Spec 001** (documento-base): modelo de dados e escopo de relatórios/exportação.
- **Spec 003**: miniaturas, cache e benchmark de 500 variantes (`tools/benchmark_seed.py`, `hw_test_26`).
- **Spec 005**: classes de janela, `FormColumn`, `AdaptiveGrid`, `AdaptiveFieldPair`, padding e regras de responsividade.
- **Spec 006**: preferência de aparência/tema.
- **Spec 021**: classificação de raridades; raridade não é valor; o recorte de raridades do inventário atual não muda.
- **Spec 022**: padrão de elementos interativos, ações, estados e feedback.
- **Spec 023**: etiquetas (sem alteração; relevante só como não regressão).
- **Spec 024**: ficha do exemplar (`ExemplarDetail`) é o destino do drill-down; sem alteração nela.
- **Módulos existentes**: `core:domain` (modelos e calculadora de progresso), `core:data` (Room v5, DAOs, repositórios, escritores de relatório), `:app` (navegação, telas, strings, help/manual).
- **Ambiente aprovado**: ver §19. Nenhuma atualização de JDK/Gradle/Kotlin/AGP ou dependência nova é proposta por esta SPEC; qualquer inclusão (ex.: biblioteca de gráficos) exige aprovação (PD-04), ADR (R.4/R.5) e avaliação de tamanho/startup (R.13).

## 15. Riscos e mitigações

| Risco | Probabilidade/impacto | Mitigação |
|---|---|---|
| R-01 Divergir das telas de origem por recalcular regra em outro lugar | Média/Alto | Reutilizar `Acquisition.totalCost`, `FinanceDao`, `CollectionProgressCalculator`, `DuplicateRepository`/`DuplicateDao`, ordem de `ValuationDao`; testes de consistência (SC-005) |
| R-02 Confundir valor pago com valor de mercado/estimado | Média/Alto | Rótulos explícitos por linha/base; ressalva de estimativa; testes e manual; proibição de chamar aquisição de mercado |
| R-03 Mostrar coleção completa sem base | Média/Alto | Status «Sem definição»/«Dados insuficientes»; reuso da calculadora; testes 15–16; nunca inferir série/desejo |
| R-04 Inventar evolução/comparação sem dados | Média/Alto | Nota de indisponibilidade da evolução; comparação só com janela anterior válida; testes de zero/ausência |
| R-05 Desempenho ruim/N+1 em coleções grandes | Média/Alto | Agregação no banco, carga sob demanda, listas lazy, benchmark 500; sem migração salvo prova |
| R-06 Escopo crescer com dados inexistentes (categoria, outras despesas, mercado) | Média/Médio | §2.2 e §3.2; filtro/coluna não exibidos; PD documentadas |
| R-07 Exportação quebrar formato/layout ou inchar arquivo | Baixa/Médio | Reusar escritores/testes atuais; CSV UTF-8/BOM; XLSX abas; PDF seções; testar base grande |
| R-08 Regressão em Relatórios/Inventário, Financeiro, Duplicados, Coleções, Ficha | Média/Alto | Manter rotas/componentes existentes; suíte de regressão; não alterar regras dos módulos |
| R-09 Filtros transportados sem o usuário perceber | Baixa/Médio | Estado por relatório, filtros só aplicáveis, nota de base e «Limpar filtros»; PD-07 |
| R-10 Layout apertado em 360 dp/fonte 200% | Média/Médio | Componentes atuais, quebra/ellipsis, testes por classe de janela e fonte; sem gráficos comprimidos |
| R-11 Dados com moeda diferente de BRL | Baixa/Baixo | Assume BRL (A7); escopo não converte; documentar limitação |
| R-12 Necessidade de índice/migração | Baixa/Médio | Sem migração na v1; se necessária, migração versionada e aprovada (I.10/R.8) |

## 16. Decisões que necessitam de aprovação

Cada decisão apresenta problema, alternativas, prós/contras, impacto técnico e recomendação. Enquanto não aprovadas, a SPEC adota a recomendação como padrão indicado, marcada nos requisitos.

### PD-01 — População dos relatórios: só `OWNED` ou todos os status?
- **Problema**: Financeiro/Painel/Duplicados/Coleções analisam só `OWNED`; aquisições de exemplares vendidos, trocados ou arquivados ficam fora dos totais, o que pode divergir do dinheiro efetivamente gasto no passado.
- **Alternativas**: (A) somente `OWNED`, igual às telas atuais; (B) incluir todas as aquisições em RF03 (e opcionalmente outros relatórios), identificando saídas separadamente.
- **Prós/contras**: (A) consistência total com o app, menos regra nova; (B) reflete desembolso histórico, mas muda o significado de «gastos do acervo» e cria diferença em relação ao Financeiro atual, além de exigir decisão sobre vendidos/arquivados em RF01/RF02/RF05.
- **Impacto técnico**: (A) nenhum; (B) regras e consultas específicas, testes de consistência e possivelmente mudar textos do Financeiro (fora do escopo).
- **Recomendação**: **(A) somente `OWNED` na v1**, mantendo consistência com o Financeiro e demais módulos; registrar a limitação na nota de origem e no manual.
- **Decisão aprovada (2026-12-16)**: **(B) todos os status** (`OWNED`, `SOLD`, `TRADED`, `ARCHIVED`), com as saídas identificadas separadamente; a nota de origem explica a diferença em relação ao Financeiro.

### PD-02 — Unidade de RF02/RF05: exemplar ou agregado por variante/modelo?
- **Problema**: custo de aquisição e avaliação são do exemplar; o título fala em «miniaturas»/«modelos».
- **Alternativas**: (A) linha = exemplar possuído (com código); (B) agrupar por variante/modelo somando aquisições e avaliações dos exemplares.
- **Prós/contras**: (A) rastreável, sem ambiguidade, alinhado ao modelo de dados e à ficha; (B) visão mais curta, mas soma avaliações de exemplares diferentes, esconde quais unidades completam cada valor e complica dados ausentes/duplicatas.
- **Impacto técnico**: (A) nenhum; (B) nova regra de agregação e testes adicionais.
- **Recomendação**: **(A) linha = exemplar**, com modelo/variante exibidos como identificação; oferecer agregação futura se houver pedido.
- **Decisão aprovada (2026-12-16)**: **(A) linha = exemplar** em RF02 e RF05.

### PD-03 — Filtro «Categoria» e filtro «Situação do exemplar»
- **Problema**: o prompt lista «Categoria» e «Situação do exemplar» como filtros possíveis, mas não existe campo de categoria; e os relatórios incluem todos os status (PD-01), sem filtro de situação na v1.
- **Alternativas**: (A) não oferecer «Categoria» e não oferecer filtro de «Situação» na v1 (todos os status entram, PD-01), documentando; (B) criar categoria (novo campo/migração) e/ou permitir filtrar `SOLD`/`TRADED`/`ARCHIVED` em relatórios específicos; (C) mapear «categoria» para coleção ou família de raridade (semântica diferente).
- **Prós/contras**: (A) sem mudança de dados/regras, escopo controlado; (B) atende literalmente, mas exige decisão de produto e migração, além de redefinir totais; (C) pode induzir a erro (coleção não é categoria; raridade não é valor).
- **Impacto técnico**: (A) nenhum; (B) migração de schema v5→v6 e regras em módulos existentes; (C) apenas apresentação, mas conceito ambíguo.
- **Recomendação**: **(A)** na v1; registrar as lacunas em documentação; reavaliar em spec futura.
- **Decisão aprovada (2026-12-16, pela recomendação)**: **(A)** — «Categoria» não está disponível (não há campo no modelo); «Situação do exemplar» não é filtrável na v1; todos os status entram na base (PD-01).

### PD-04 — Tecnologia dos gráficos
- **Problema**: o projeto não tem biblioteca de gráficos; adicionar uma impacta tamanho/startup e exige ADR/dependência.
- **Alternativas**: (A) gráficos nativos com Compose/Canvas + listas textuais; (B) adicionar biblioteca de gráficos externa (ex.: Vico/MpAndroidChart ou equivalente).
- **Prós/contras**: (A) zero dependência, controle total de acessibilidade/tema/responsividade, alinhado às telas atuais; (B) mais tipos prontos, porém licença/versão/tamanho/startup, risco de estilo divergente e testes mais difíceis.
- **Impacto técnico**: (A) componentes próprios simples e testáveis; (B) ADR R.4/R.5, dependência registrada e delta de APK.
- **Recomendação**: **(A) nativo, sem dependência nova**; gráficos por barras/linhas com alternativa textual.
- **Decisão aprovada (2026-12-16)**: **(A) nativo, sem dependência nova** (PD-04).

### PD-05 — Estrutura da exportação e gráficos no PDF
- **Problema**: os escritores atuais recebem uma tabela por CSV e várias seções/abas para PDF/XLSX; desenhar gráficos no PDF próprio exigiria evolução do escritor.
- **Alternativas**: (A) PDF com indicadores + tabelas (sem gráficos), XLSX com aba de resumo/filtros + abas de dados, CSV com a tabela principal; (B) estender os escritores para múltiplas tabelas no CSV e desenhar gráficos no PDF; (C) gerar um PDF por visão.
- **Prós/contras**: (A) reutiliza a infraestrutura atual, simples e testável, conteúdo auditável em tabelas; (B) mais fiel à tela, porém mais código no escritor PDF/CSV, mais superfície de testes e arquivos maiores; (C) multiplica arquivos e confunde o usuário.
- **Impacto técnico**: (A) reutilização direta e pequenos ajustes de tabelas; (B) evolução de `PdfReportWriter`/`ReportWriters`; (C) fluxo SAF múltiplo.
- **Recomendação**: **(A)** na v1; gráficos ficam na tela e os números vão completos nas tabelas.
- **Decisão aprovada (2026-12-16)**: **(A)** — PDF com indicadores e tabelas (sem gráficos), XLSX com aba de resumo + abas de dados, CSV com a tabela principal (PD-05).

### PD-06 — Evolução histórica da completude
- **Problema**: não existe histórico/snapshot de completude; derivar do passado com dados atuais seria inventar informação.
- **Alternativas**: (A) mostrar só o estado atual e a nota «Evolução histórica não disponível»; (B) criar registro de snapshots/histórico de progresso (nova tabela e migração) e preencher a partir daí; (C) tentar estimar por datas de aquisição dos itens possuídos.
- **Prós/contras**: (A) correto e sem custo; (B) atende ao pedido de evolução, mas muda o modelo/schema, exige migração e regras de gravação; (C) ignora quando o item foi incluído na coleção e datas de itens faltantes, portanto seria enganoso.
- **Impacto técnico**: (A) nenhum; (B) schema v5→v6, novo DAO/repositório, escritas em criação/edição/compra; (C) nenhum, mas dados não confiáveis.
- **Recomendação**: **(A) na v1**; (B) fica como evolução futura em spec própria; (C) rejeitada.
- **Decisão aprovada (2026-12-16)**: **(A)** — só o estado atual com nota de indisponibilidade (PD-06).

### PD-07 — Filtros compartilhados entre relatórios
- **Problema**: o prompt pede avaliar preservar filtros na navegação entre relatórios sem comportamentos inesperados.
- **Alternativas**: (A) cada relatório tem seus próprios filtros; ao trocar de relatório, começa no padrão; (B) filtros comuns (fabricante/série/escala/período etc.) são carregados entre relatórios, com aviso de filtros ativos.
- **Prós/contras**: (A) previsível, evita aplicar filtro fora de contexto; (B) menos toques para comparações, mas pode esconder dados sem o usuário perceber ou mudar o significado (ex.: período em RF01/RF04/RF06 não se aplica).
- **Impacto técnico**: (A) estado local por relatório/VM; (B) estado compartilhado adicional e indicação de filtros ativos em todas as telas.
- **Recomendação**: **(A)** na v1; reavaliar com uso real.
- **Decisão aprovada (2026-12-16)**: **(A)** — cada relatório tem estado próprio de filtros; ao trocar de relatório, começa no padrão; voltar do drill-down preserva o estado do relatório aberto.

### PD-08 — Comparação de períodos em RF03
- **Problema**: «comparação entre períodos» pode significar período anterior automático ou escolha livre de dois períodos.
- **Alternativas**: (A) comparar automaticamente com o período imediatamente anterior de mesma duração; (B) permitir selecionar dois períodos independentes.
- **Prós/contras**: (A) um toque, regra única e testável; (B) flexível, porém mais controles, mais estado e mais chance de confusão no celular.
- **Impacto técnico**: (A) cálculo de janela anterior no domínio; (B) segunda seleção de datas e novos casos de teste.
- **Recomendação**: **(A)** na v1.
- **Decisão aprovada (2026-12-16, pela recomendação)**: **(A)** — comparação automática com o período imediatamente anterior de mesma duração; sem anterior > 0 mostra «sem base de comparação».

### PD-09 — Período padrão de RF03 e base padrão de RF02 (menor)
- **Problema**: definir o que aparece ao abrir sem filtros.
- **Alternativas**: RF03: «Últimos 30 dias» (A) ou «Ano atual»/«Todo o período» (B); RF02: «Valor estimado» (A) ou «Valor pago» (B).
- **Prós/contras**: períodos padrão históricos podem esconder dados antigos; base estimado mostra o valor atual, base pago mostra o custo real.
- **Impacto técnico**: apenas valores iniciais e testes.
- **Recomendação**: RF03 «Últimos 30 dias», RF02 «Valor estimado», sempre com o período/base em destaque e «Limpar filtros» disponível.
- **Decisão aprovada (2026-12-16)**: RF03 «Últimos 30 dias»; RF02 «Valor estimado».

## 17. Rastreabilidade

| Relatório / área | Requisitos funcionais | Regras de cálculo | Histórias | Critérios |
|---|---|---|---|---|
| Módulo, hub, estados, ajuda | FR-6001–FR-6012 | RC-01, RC-13 | US1–US6 | SC-001, SC-007, SC-012 |
| RF01 Composição | FR-6020–FR-6028 | RC-01–RC-03, RC-12, RC-13 | US1 | SC-001, SC-003, SC-005 |
| RF02 Mais caras | FR-6040–FR-6050 | RC-01, RC-04–RC-06, RC-12, RC-13 | US2 | SC-001, SC-002, SC-003, SC-005 |
| RF03 Gastos | FR-6060–FR-6074 | RC-01, RC-04, RC-07–RC-09, RC-12 | US3 | SC-001, SC-004, SC-005, SC-006 |
| RF04 Duplicatas | FR-6080–FR-6088 | RC-01, RC-10, RC-14 | US4 | SC-001, SC-003, SC-005 |
| RF05 Valorização | FR-6100–FR-6114 | RC-01, RC-04–RC-06, RC-12, RC-14 | US5 | SC-001, SC-002, SC-003, SC-005 |
| RF06 Completude | FR-6130–FR-6142 | RC-01, RC-11, RC-14 | US6 | SC-001, SC-003, SC-005, SC-011 |
| Filtros | FR-6160–FR-6168 | RC-03, RC-07, RC-14 | US1–US6 | SC-004 |
| Gráficos e acessibilidade | FR-6180–FR-6187, FR-6240–FR-6245 | — | US1–US6 | SC-008, SC-009 |
| UX, padding, responsividade | FR-6200–FR-6208, FR-6220–FR-6226 | — | US1–US6 | SC-008 |
| Offline, privacidade, integridade | FR-6260–FR-6265 | RC-01, RC-12–RC-14 | US1–US6 | SC-002, SC-007, SC-011 |
| Exportação | FR-6280–FR-6288 | RC-12, RC-13 | US1–US6 | SC-006 |
| Desempenho | FR-6300–FR-6306 | — | US1–US6 | SC-010 |

## 18. Assumptions

- Todos os valores existentes são BRL (Anexo A, A7); não há conversão de moeda.
- Os relatórios incluem todos os status (`OWNED`, `SOLD`, `TRADED`, `ARCHIVED`), com as saídas identificadas separadamente (PD-01).
- A ficha do exemplar (spec 024) e a tela de detalhe da coleção existentes continuam com as rotas e o comportamento atuais.
- As bibliotecas e os componentes atuais (Compose Material 3, Room v5, PDF/CSV/XLSX próprios) são suficientes; nenhuma dependência nova é necessária para a recomendação.
- O emulador de referência (`hw_test_26`, Android 8.0.0/API 26, x86_64, 1080×1920, 420 dpi, 1,5 GB) é usado para testes e medições comparativas; as metas não representam garantia em aparelho físico.
- O usuário entende que «coleção completa» só existe para coleções personalizadas com itens previstos; séries do catálogo não têm lista esperada.
- Eventos de aquisição/avaliação futuros continuam sendo registrados nas telas atuais; esta feature não cria formulário de dados.

## 19. Ambiente verificado (sem alterações propostas)

| Item | Valor verificado |
|---|---|
| JDK | Temurin 17.0.21.1 (`.tools/jdk-17`) |
| Gradle | 8.11.1 (wrapper) |
| Android Gradle Plugin | 8.9.2 |
| Kotlin / KSP | 2.1.0 / 2.1.0-1.0.29 |
| compileSdk / targetSdk / minSdk | 36 / 36 / 26 |
| Compose BOM | 2025.01.00 (Material 3, window-size-class) |
| Hilt / Room / Navigation / Coil | 2.53.1 / 2.6.1 / 2.8.5 / 2.7.0 |
| Room schema | versão 5 (sem alteração proposta) |
| Emulador | AVD `hw_test_26`, Android 8.0.0 (API 26), x86_64, Nexus 5X, 1080×1920, 420 dpi, 1.536 MB RAM |
| Bibliotecas de gráficos/PDF/XLSX | Nenhuma de terceiros; escritores próprios em `core:data` |
| Python | usado apenas para ferramentas de seed/benchmark (`tools/benchmark_seed.py`); não é dependência do app |

Nenhuma atualização de JDK, Gradle, Kotlin, AGP ou dependência é proposta. Qualquer necessidade futura deve ser justificada com análise de compatibilidade, riscos, licença e tamanho (R.4/R.5/R.13) e aprovada.
