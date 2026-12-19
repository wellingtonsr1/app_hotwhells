# Especificação Técnica: Tela "Duplicatas disponíveis" (UX Aprimorada)

**Feature Branch**: `029-duplicatas-disponiveis-ux`
**Data**: 2026-12-18
**Status**: Especificado — clarificado em 2026-12-18; aguarda aprovação antes da implementação
**Input**: Refatoração UX/UI da tela «Duplicatas disponíveis» (RF04), tendo como referência principal a tela **«Composição da coleção»** (feature `027-colecao-composicao-ux`) e, como referências complementares, **«Gastos por período»** (`026`) e **«Miniaturas mais caras»** (`028`).

---

## 1. Visão Geral e Objetivo

Refatorar a tela **Duplicatas disponíveis** (`DuplicatesScreen.kt` / `DuplicatesViewModel.kt`) para seguir a estrutura visual e os padrões de UX/UI de **Composição da coleção** (027): cabeçalho compacto com funil + badge e ajuda, filtros em `ModalBottomSheet`, resumo em `MetricCard`, cartões compactos, Top 5 visual com «Ver todos (N)»/«Recolher», base do relatório e exportação em barra fixa no rodapé.

A mudança é de apresentação e experiência de uso. **Nenhuma funcionalidade, filtro, informação, cálculo, ordenação, navegação ou capacidade da feature 025 será removida, simplificada ou descontinuada.** Regras de identificação de duplicatas, dados persistidos, estados de negociação e exportação existente são preservados.

> **Entrega desta etapa:** somente esta especificação. Nenhum código será alterado antes da aprovação.

---

## Clarifications

### Session 2026-12-18

- Q: Quais indicadores e resumos de disponibilidade a tela deve mostrar? → A: Proposta aceita: 3 cartões (Variantes duplicadas, Exemplares adicionais e Exemplares disponíveis) e, abaixo, «Disponibilidade dos exemplares» com Troca, Venda, Ambos, Não disponível e Sem oferta.
- Q: O indicador «Exemplares disponíveis» deve contar todos os exemplares do grupo ou apenas os adicionais? → A: Todos os exemplares do grupo, incluindo o exemplar principal, preservando a regra de disponibilidade da 025.
- Q: A lista de grupos deve adotar o Top 5 visual com «Ver todos (N)»/«Recolher»? → A: Sim. No máximo 5 grupos visíveis; exportação, indicadores e distribuição continuam usando todos os grupos.
- Q: Como apresentar os exemplares dentro de cada cartão de grupo? → A: Sempre visíveis, como hoje: todas as linhas do grupo aparecem no cartão e abrem a ficha ao toque.
- Q: Quantos filtros a tela deve ter no painel de filtros? → A: Só os 6 atuais (fabricante, série, escala, variante, localização e condição). Sem filtros novos de disponibilidade ou quantidade.

---

## 2. Requisitos Funcionais (RF)

### RF-01: Cabeçalho e Ações Principais
- Manter seta de voltar, título «Duplicatas disponíveis» (1 linha com redução automática do corpo; até 2 linhas com fonte ≥ 1.3, sem «…») e botão de ajuda (`?`) com a ajuda contextual atual (`HelpTopBarAction`).
- Adicionar ícone de filtro (funil) no cabeçalho, com badge numérico 0..6 indicando dimensões de filtro ativas.
- O topo deve ocupar o mínimo de altura, alinhado e com padding consistente com Composição da coleção.

### RF-02: Filtros em Bottom Sheet
- Mover os filtros existentes para um `ModalBottomSheet` aberto pelo funil, com seções recolhíveis e opções derivadas dos dados atuais:
  1. Fabricante
  2. Série (inclui «Sem série»)
  3. Escala
  4. Variante
  5. Localização
  6. Condição
- Preservar seleção única por dimensão, com toque para desmarcar, aplicação imediata ao resultado e «Mostrar mais»/«Mostrar menos» (textos atuais do componente) quando houver muitas opções.
- Manter «Limpar filtros» sempre visível e legível no estado desativado; adicionar «Concluir» para fechar o sheet.
- Preservar seleções ao expandir/recolher seções e ao fechar/reabrir o sheet. O estado de abertura do sheet e as seções expandidas são só de apresentação (não persistidos).
- Manter as mesmas chaves do `SavedStateHandle`; filtros continuam sobrevivendo à recriação.
- Não criar filtros sem suporte na implementação atual (disponibilidade, quantidade, período, valor não se aplicam ao RF04).
- Todos os indicadores, a distribuição, a lista e a exportação respeitam os filtros aplicados.

### RF-03: Resumo e Indicadores
- Secção «Resumo» com três `MetricCard` compactos, valor em destaque:
  - **Variantes duplicadas** = quantidade de grupos (`groups.size`), ou seja, variantes com mais de um exemplar na população filtrada.
  - **Exemplares adicionais** = soma, por grupo, de `total − 1` (cada grupo tem 1 exemplar principal e os restantes são adicionais). Exemplo: variante com 3 exemplares → 1 variante duplicada, 3 exemplares no grupo, 2 exemplares adicionais.
  - **Exemplares disponíveis** = soma, por grupo, de exemplares com oferta disponível (`TRADE`, `SALE` ou `BOTH`), incluindo o exemplar principal quando ele tem oferta (regra da 025).
- Preservar a informação existente «N grupos · M com exemplar disponível» (grupos com pelo menos um exemplar disponível) e «N exemplares em grupos duplicados», sem confundir exemplares adicionais com disponíveis.
- Distribuição: com fonte < 130 %, três cartões em linha, de altura igual, rótulo em até 2 linhas; com fonte ≥ 130 %, uma coluna. Mesmo padrão de Composição da coleção.
- Nenhum valor fictício. Todos os números derivam do relatório atual; os cálculos de agrupamento, disponibilidade e ordenação não mudam.

### RF-04: Distribuição por Modalidade
- Exibir, abaixo do Resumo, a secção **«Disponibilidade dos exemplares»** com as contagens de todos os exemplares dos grupos duplicados filtrados:
  - **Troca** = oferta `TRADE`.
  - **Venda** = oferta `SALE`.
  - **Ambos** = oferta `BOTH`.
  - **Não disponível** (conceito `UNAVAILABLE`) = oferta `UNAVAILABLE`.
  - **Sem oferta** = ausência de oferta.
- Cada linha mostra rótulo, quantidade e uma barra de proporção em relação ao total de exemplares em grupos duplicados (soma das cinco linhas = total). Reutilizar o componente de linha de progresso dos relatórios.
- Nenhuma linha altera o estado de negociação nem remove exemplares das contagens.
- Em estado vazio (sem duplicatas ou filtro sem resultado) a secção não é exibida, evitando zero falso (FR-6088 da 025).

### RF-05: Resultados e Cartões
- Cada grupo de duplicatas continua apresentado em cartão compacto com:
  - Fotografia principal do grupo (`primaryPhotoPath`) via `ItemThumbnail`, com marca de conteúdo acessível atual e placeholder existente quando não houver foto.
  - Fabricante e modelo; série (ou «Sem série»); «Variante: …».
  - «N exemplares · M disponíveis».
  - Aviso «Nenhum exemplar disponível» quando o grupo tem 0 disponíveis, e «N com negociação ativa» quando houver negociação ativa.
- Cada exemplar do grupo continua listado no cartão, na mesma ordem atual (código interno), com:
  - Código interno e condição.
  - Disponibilidade («Troca», «Venda», «Ambos», «Não disponível», «Sem oferta»).
  - «Preço pedido na oferta», quando existir (nunca confundido com aquisição/avaliação).
  - Negociação ativa, quando existir, separada da disponibilidade.
  - Marca «Saída» quando o exemplar não está `OWNED`.
- Tocar num exemplar continua abrindo a ficha individual (`onOpenExemplar`). Nenhum campo ou ação é removido.
- Manter a lista na ordem calculada hoje (total ↓, disponível ↓, fabricante/modelo/variante; exemplares por código).

### RF-06: Top 5 Visual e Expansão
- Mostrar inicialmente no máximo **5 grupos**, com botão «Ver todos (N)» / «Recolher» quando houver mais de 5. Alvo de toque ≥ 48 dp.
- Limitação exclusivamente visual: indicadores, distribuição, contagens e exportação sempre usam todos os grupos.
- Alterar ou limpar filtro recolhe a lista para o Top 5. O estado expandido é só de apresentação e não é persistido.
- Grupos com 0 disponíveis e grupos com exemplares de saída continuam aparecendo conforme as regras atuais.

### RF-07: Base do Relatório
- Manter as duas notas de origem no fim do conteúdo, antes da barra de exportação:
  - «Base: N exemplares considerados · M saídas · Filtros: …».
  - «Disponível = oferta para troca ou venda. Negociação ativa é exibida à parte e não muda a disponibilidade.»
- Não criar data de referência, filtros ou critérios que não existam na 025.
- O resumo de filtros continua listando cada dimensão ativa com o rótulo original.

### RF-08: Exportação
- Mover a exportação para **barra fixa no rodapé**, abaixo da lista e fora da área de rolagem, com `Surface` tonal e o botão «Exportar relatório» (`ReportExportBottomBar`), desabilitado em carregamento, erro ou resultado filtrado vazio.
- Preservar o fluxo existente: escolha de formato **PDF, CSV e XLSX** em `ModalBottomSheet`, confirmação e feedback visual só após o arquivo ser gerado e disponibilizado.
- Exportar **todos os grupos e exemplares**, independentemente do Top 5, respeitando filtros, ordem e campos atuais:
  - Linhas de resumo: origem (considerados, saídas, filtros), «N grupos · M com exemplar disponível» e nota de disponibilidade.
  - Tabela com as mesmas 9 colunas atuais: fabricante, modelo, série, variante, código, condição, disponibilidade, negociação e preço pedido.
- O conteúdo da lista deve poder rolar até o último cartão e a nota de origem sem ficar encoberto pela barra fixa.

### RF-09: Detalhamento, Fotografias e Negociação
- Preservar a abertura da ficha do exemplar ao tocar na linha; a ficha continua sendo consulta, não formulário de edição nesta tela.
- Preservar a fotografia do grupo e o placeholder; nenhum arquivo de imagem é alterado ou excluído.
- Não adicionar ações de oferta/negociação na tela de relatório. O fluxo «Catálogo → Duplicados → Negociar», as confirmações e proteções existentes e a atualização automática dos resultados após alterações ficam inalterados.
- Nenhum exemplar é excluído ou alterado por causa desta refatoração.

### RF-10: Estados, Responsividade e Acessibilidade
- Manter carregamento, erro com «Tentar novamente», base vazia, filtro sem resultado com «Limpar filtros», aviso de grupo sem disponível e marca de saída.
- Manter Material Design 3, temas claro e escuro, tokens de cor/tipografia, espaçamentos e dimensões existentes (sem valores arbitrários).
- Smartphones e tablets, retrato e paisagem, fonte escalável até 200 %: sem corte, sobreposição ou conteúdo encoberto; áreas de toque ≥ 48 dp.
- Hierarquia semântica, descrições acessíveis de ícones/botões/fotos e contraste adequado; seleção de chips pela cor de seleção do tema.
- Manter a listagem de tags de teste atuais e acrescentar as necessárias para funil, badge, sheet, «Concluir», «Ver todos», «Recolher» e barra de exportação.

### RF-11: Preservação da Feature 025 e Escopo
- Não alterar `DuplicatesReportCalculator` (identificação por `variant_id`, grupos só com > 1 exemplar, filtragem por dimensão, disponibilidade e ordenação) nem `DuplicatesFilter`, exceto adicionar o derivado de leitura `activeDimensionCount` (0..6) para o badge.
- Não alterar banco de dados, dependências, navegação, tema global ou outras telas.
- A tela continua no mesmo destino (`settings/reports/duplicates`) e mantém `DuplicatesContent` testável com estado.

---

## 3. Critérios de Aceite

1. A tela segue a estrutura visual de Composição da coleção: topo compacto com funil + badge e ajuda, sheet de filtros, resumo em `MetricCard`, cartões compactos, Top 5 visual e barra fixa de exportação.
2. Os 6 filtros atuais continuam funcionando com seleção única, aplicação imediata, «Mostrar mais», «Limpar filtros» e «Concluir»; badge mostra 0..6.
3. Identificação de duplicatas inalterada: só variantes com > 1 exemplar; variantes diferentes do mesmo modelo não se misturam; exemplar principal não é contado como duplicata adicional.
4. Indicadores corretos: variantes duplicadas, exemplares adicionais, exemplares disponíveis, grupos com exemplar disponível e total de exemplares em grupos.
5. Distribuição por modalidade correta e igual ao total de exemplares em grupos; disponibilidade distinta de negociação ativa e de «Sem oferta».
6. Cartões preservam foto, campos, avisos, negociação ativa, preço pedido, marca de saída e abertura da ficha.
7. Top 5 é só visual; «Ver todos (N)»/«Recolher» funciona e a exportação contém todos os grupos e exemplares.
8. Exportação em PDF, CSV e XLSX gera arquivo com resumo, nota e 9 colunas, respeitando filtros, sem sobreposição da barra fixa.
9. Temas claro/escuro, smartphones/tablets, retrato/paisagem e fonte 200 % sem corte, sobreposição ou conteúdo inacessível.
10. Estados de carregamento, erro, vazio e filtro vazio preservados; nenhuma funcionalidade, cálculo, dado ou navegação da 025 é removida.
11. Testes existentes e novos (domínio, UI e exportação) verdes; fluxos de Catálogo, Duplicados e Negociação sem regressão.

---

## 4. Diretriz Complementar — Análise e Proposta

### 4.1. Diagnóstico da tela atual (`DuplicatesScreen.kt`)

| Aspecto | Situação atual | Problema |
| --- | --- | --- |
| Cabeçalho | `SubscreenTopBar` com voltar, título 2 linhas e ajuda | Sem funil/badge; filtros ocupam a lista |
| Filtros | `ReportFilterBar` + 6 grupos recolhíveis inline no início da `LazyColumn` | Ocupam a primeira dobra; não seguem o `ModalBottomSheet` da 027/026 |
| Indicadores | 3 `MetricCard` em 2 colunas (1 isolado); «Grupos», «Com exemplar disponível», «Exemplares em grupos» | Distribuição desequilibrada; não distingue exemplares adicionais de disponíveis |
| Distribuição | Só por exemplar/negociação no cartão; sem resumo por modalidade | Difícil entender a composição das duplicatas de relance |
| Grupos | Todos os grupos exibidos de uma vez; cartão com foto e linhas de exemplares | Lista longa; sem Top 5 visual |
| Ordenação/agrupamento | Fixos por variante (total ↓, disponível ↓, nomes) | Nada a alterar |
| Fotografia | `ItemThumbnail` com foto principal do grupo e placeholder | Preservar |
| Detalhe | Linha de exemplar abre a ficha | Preservar |
| Negociação | Informação de oferta/negociação e negociação ativa; ações fora da tela | Preservar |
| Base | `ReportOriginNote` com origem e nota | Preservar conteúdo |
| Exportação | `ReportExportBottomBar` como item do fim da lista | Rola com o conteúdo; não é barra fixa; não testada nos formatos |
| Estados | `ReportStateMessage` para loading/erro/vazio/filtro vazio | Preservar |

### 4.2. Referência principal — Composição da coleção (027)

- Topo com voltar, título com redução automática, funil com badge e ajuda.
- Filtros em `ModalBottomSheet` recolhível, «Limpar filtros» sempre visível e «Concluir».
- Resumo em 3 `MetricCard` (linha única com fonte normal, coluna com fonte ≥ 130 %), rótulo em até 2 linhas.
- Chips em linha (quando aplicável) com cor de seleção do tema e esconderijo de rolagem (esmaecimento + seta) quando há itens fora da tela.
- Cartões compactos com barra/percentual e hierarquia clara.
- Top 5 visual + «Ver todos (N)»/«Recolher», só apresentação.
- Base do relatório em notas discretas e exportação em barra fixa (`Surface` + `ReportExportBottomBar`) com formato em sheet e feedback só após gerar arquivo.
- Responsividade e acessibilidade: `safeDrawing`, alvos ≥ 48 dp, descrições semânticas, temas claro/escuro.

### 4.3. Referências complementares

- **Gastos por período (026)**: padrão de `ModalBottomSheet`, indicadores, barra fixa de exportação e seções recolhíveis.
- **Miniaturas mais caras (028)**: título curto em 1 linha sem subtítulo, funil + badge, chips com cor de seleção do tema, Top 5 visual e barra fixa testada em fonte 200 %/tablet, sheet testado.

### 4.4. Componentes reutilizados (sem duplicar)

`SubscreenTopBar` (com `fitTitle`/`titleMaxLines`), `HelpTopBarAction`, `ModalBottomSheet`, `FilterChip` (com `LocalSelectionColors` do tema), `ReportFilterBar`/`ReportCollapsibleFilterGroup` (headers/opções/«Mostrar mais»), `MetricCard`, `ReportSectionTitle`, `ReportProgressRow`, `ReportStateMessage`, `ReportOriginNote`, `ItemThumbnail`, `ReportExportBottomBar`, `rememberReportExportController`, `ExportTable`, `ReportExportSpec`, `CompositionOptionsBuilder`, `DuplicatesReportCalculator`, `DuplicatesReport`/`DuplicatesReportGroup`/`DuplicateReportExemplar`, `LocalSelectionColors`.

Candidatos a extração somente se o plano justificar, sem alterar comportamento de outras telas: estrutura de sheet de filtros. Caso contrário, manter a sheet local como nas telas 027/028.

### 4.5. Inventário funcional (feature 025 — RF04)

| Funcionalidade original | Situação atual | Tratamento | Teste |
| --- | --- | --- | --- |
| Identificação de duplicatas (`variant_id`, > 1 exemplar) | `DuplicatesReportCalculator` | Preservar intacto | Obrigatório (domínio + UI) |
| Variantes diferentes do mesmo modelo | Teste de domínio | Preservar | Obrigatório |
| Disponibilidade (`TRADE`/`SALE`/`BOTH`) e não disponível/sem oferta | Modelo + UI | Preservar; agregação só de exibição | Obrigatório |
| Negociação ativa separada da disponibilidade | Modelo + UI | Preservar | Obrigatório |
| Indicadores (grupos, disponíveis, exemplares em grupos) | 3 `MetricCard` | Reorganizar + derivados adicionais/disponíveis | Obrigatório |
| Distribuição por modalidade | Não existia | Adicionar resumo derivado (RF-04) | Obrigatório |
| 6 filtros dimensionais (fabricante, série, escala, variante, localização, condição) | Lista recolhível inline | Mover para `ModalBottomSheet`; mesma lógica | Obrigatório |
| «Limpar filtros» | `ReportFilterBar` | Manter no sheet e no vazio filtrado | Obrigatório |
| Persistência de filtros | `SavedStateHandle` (6 chaves) | Manter chaves e comportamento | Obrigatório |
| Estados (loading, erro + tentar, base vazia, filtro vazio) | `ReportStateMessage` | Manter | Obrigatório |
| Ordenação (total ↓, disponível ↓, nomes; exemplares por código) | Calculador | Preservar | Obrigatório |
| Agrupamento por variante | Calculador | Preservar; sem novos agrupamentos | Obrigatório |
| Lista de grupos | Todos em cartões | Top 5 visual + «Ver todos (N)»/«Recolher» | Obrigatório |
| Cartão de grupo (foto, fabricante/modelo/série/variante, totais, aviso, negociação ativa) | `DuplicatesGroupCard` | Preservar campos, compactar | Obrigatório |
| Linhas de exemplar (código, condição, disponibilidade, preço pedido, negociação ativa, saída) | `DuplicateExemplarRow` | Preservar campos e ação | Obrigatório |
| Abertura da ficha do exemplar | `onOpenExemplar` | Preservar | Obrigatório |
| Fotografia principal + placeholder + descrição | `ItemThumbnail` | Preservar | Obrigatório |
| Negociação (fluxo externo Catálogo → Duplicados → Negociar) | Fora da tela | Não alterar | Regressão |
| Base do relatório e nota | `ReportOriginNote` | Manter conteúdo | Obrigatório |
| Exportação PDF/CSV/XLSX, resumo, 9 colunas, todos os grupos | `ReportExportSpec` + `ReportExportBottomBar` | Manter conteúdo; mover para barra fixa | Obrigatório |
| Ajuda contextual | `HelpTopBarAction` | Preservar | Obrigatório |

### 4.6. Matriz de preservação (síntese)

| Funcionalidade original | Situação atual | Tratamento na refatoração | Teste |
| --- | --- | --- | --- |
| Identificação das duplicatas | Implementada | Preservar | Obrigatório |
| Indicadores | Implementados | Reorganizar + derivados | Obrigatório |
| Filtros | Implementados (6) | Reorganizar em sheet | Obrigatório |
| Agrupamentos | Fixo por variante | Preservar | Obrigatório |
| Ordenação | Fixa | Preservar | Obrigatório |
| Fotografias | Implementadas | Preservar | Obrigatório |
| Detalhamento | Ficha do exemplar | Preservar | Obrigatório |
| Negociação | Externa à tela | Preservar | Obrigatório (regressão) |
| Exportação | No fim da lista | Reorganizar em barra fixa | Obrigatório |

### 4.7. Estrutura proposta da nova tela

1. **Topo**: voltar · «Duplicatas disponíveis» (1 linha; 2 com fonte ≥ 1.3) · funil + badge (0..6) · ajuda.
2. **Conteúdo rolável**:
   - **Resumo** (3 `MetricCard`): Variantes duplicadas · Exemplares adicionais · Exemplares disponíveis.
   - Linha de apoio: «N grupos · M com exemplar disponível».
   - **Disponibilidade dos exemplares**: «N exemplares em grupos duplicados» + 5 linhas (Troca, Venda, Ambos, Não disponível, Sem oferta).
   - **Duplicatas** (lista): cartões de grupo (até 5, ou todos se expandido), cada um com os exemplares internos; botão «Ver todos (N)»/«Recolher».
   - **Base do relatório**: duas notas atuais.
   - Se filtro vazio: estado vazio com «Limpar filtros» (sem indicadores/distribuição/zero falso).
3. **Rodapé fixo**: barra de exportação (desabilitada em loading/erro/vazio filtrado).
4. **Sheet de filtros** (sobreposto): 6 seções recolhíveis, «Limpar filtros» e «Concluir».

### 4.8. Filtros — especificação

| Dimensão | Valores | Comportamento |
| --- | --- | --- |
| Fabricante | Opções atuais (`CompositionOptionsBuilder`) | Seleção única; tocar de novo desmarca |
| Série | Opções atuais + «Sem série» | Idem |
| Escala | Opções atuais | Idem |
| Variante | Opções atuais | Idem |
| Localização | Opções atuais (inclui escopo hierárquico atual) | Idem |
| Condição | Opções atuais com rótulos atuais | Idem |

- Aplicação imediata ao relatório; «Limpar filtros» zera as 6 dimensões; badge = número de dimensões não nulas; seleções persistem no `SavedStateHandle`.
- Filtros de disponibilidade, quantidade, período, valor e faixa **não existem** na 025 e não serão criados.

### 4.9. Indicadores e cálculos — especificação

Todos derivados do `DuplicatesReport` já filtrado, sem alterar o calculador:

| Indicador | Fórmula | Observação |
| --- | --- | --- |
| Variantes duplicadas | `report.groups.size` | Variante com > 1 exemplar |
| Exemplares adicionais | `Σ (grupo.total − 1)` | Exclui 1 exemplar principal por grupo |
| Exemplares disponíveis | `Σ grupo.available` | Ofertas `TRADE`/`SALE`/`BOTH` |
| Grupos com exemplar disponível | `report.availableGroupCount` | Resumo de texto existente |
| Exemplares em grupos duplicados | `report.duplicateExemplars` | Σ `grupo.total` |
| Troca | nº de exemplares com `offerStatus == TRADE` | Só exibição |
| Venda | nº de exemplares com `offerStatus == SALE` | Só exibição |
| Ambos | nº de exemplares com `offerStatus == BOTH` | Só exibição |
| Não disponível (conceito `UNAVAILABLE`) | nº de exemplares com `offerStatus == UNAVAILABLE` | Distinto de «Sem oferta» |
| Sem oferta | nº de exemplares com `offerStatus == NONE` | Inclui ausência de oferta |

- Proporção das linhas de disponibilidade = contagem / `duplicateExemplars` (0 quando não houver exemplares; secção oculta no vazio).
- «Saídas» continuam vindo de `report.exitedCount` na base; exemplares com status diferente de `OWNED` continuam nos grupos e marcados como «Saída».

### 4.10. Apresentação dos resultados, agrupamentos, ordenação e detalhamento

- Cartões compactos com foto e hierarquia: título (fabricante · modelo), série/variante, contagens, avisos, linhas de exemplar.
- Agrupamento fixo por `variant_id`; não criar modos «Agrupar por».
- Ordenação fixa preservada; não criar chips de ordenação.
- Nenhum drill-down de grupo: a interação é abrir a ficha do exemplar (como hoje).
- Fotografias: foto principal do grupo, sem distorção, placeholder existente; conteúdo acessível atual.

### 4.11. Negociação e detalhamento

- Tabela de estados inalterada: Troca, Venda, Ambos, Não disponível; «Sem oferta» continua exibido quando não há oferta.
- A tela de relatório não altera disponibilidade nem negociações; não exclui exemplares.
- Fluxo «Catálogo → Duplicados → Negociar» preservado (fora do escopo). Alterações refletem no relatório pela observação da população.
- Abertura da ficha do exemplar preservada; filtros preservados ao voltar.

### 4.12. Exportação — especificação

- `ReportExportSpec` preservado: título, slug `duplicatas-disponiveis`, 3 linhas de resumo atuais, tabela `ExportTable` com as 9 colunas atuais e uma linha por exemplar de todos os grupos.
- Formato escolhido em sheet a partir da barra fixa; PDF, CSV e XLSX.
- Feedback de sucesso/erro só depois que o arquivo é gerado/disponibilizado; exportação desabilitada sem dados.
- Exportação ignora o Top 5 e respeita os filtros ativos (o relatório exportado é o estado filtrado atual).

### 4.13. Arquivos e componentes afetados (previstos)

| Arquivo | Alteração prevista |
| --- | --- |
| `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt` | Refatoração visual completa (topo, sheet, resumo, distribuição, Top 5, cartões, barra fixa, tags) |
| `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesViewModel.kt` | Estado de apresentação (sheet, expandido) e contagem de filtros ativos; chaves do `SavedStateHandle` inalteradas; cálculos derivados se necessário |
| `app/src/main/res/values/strings.xml` | Strings novas (funil, badge, sheet, concluir, ver todos/recolher, distribuição, etc.) sem remover as atuais |
| `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/DuplicatesReport.kt` | Somente propriedades derivadas de leitura, se o plano optar por centralizar os cálculos de exibição; agrupamento/ordenação intactos |
| `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/DuplicatesReportTest.kt` (existente, preservado) e novo `DuplicatesReportMetricsTest.kt` | Testes dos cálculos derivados e preservação das regras |
| `app/src/androidTest/java/br/com/diecastcollector/feature/reports/DuplicatesReportUiTest.kt` | Testes de UI adaptados e novos (sheet, badge, Top 5, distribuição, cartões, exportação fixa, vazio) |
| `app/src/androidTest/java/br/com/diecastcollector/feature/reports/ReportBenchmarkTest.kt` | Ajuste de assinatura/chamada de `DuplicatesContent` se necessário |
| `docs/validacao.md` | Registo de testes, capturas e pendências após a implementação |

**Não alterar**: `DuplicatesReportCalculator` (regras), navegação, banco de dados, tema global, dependências, outras telas de relatórios, tela de Duplicados (Catálogo) e ficha do exemplar.

### 4.14. Estratégia de testes

**Domínio (JVM)**
- Variante com 1 exemplar não aparece; com 2 aparece com total 2; com vários (3+) confirmar adicionais = total − 1.
- Variantes diferentes do mesmo modelo nunca se juntam.
- Disponibilidade: Troca, Venda, Ambos, Não disponível, Sem oferta; disponíveis = Σ; negociação ativa não altera disponibilidade.
- Grupos com 0 disponíveis aparecem; ordenação e filtros atuais preservados.
- Agregações derivadas (adicionais, disponíveis, distribuição por modalidade, grupos com disponível) e soma das modalidades = total em grupos.

**UI (instrumentado)**
- Cabeçalho: título, ajuda, funil e badge 0..6; badge atualiza ao filtrar/limpar.
- Sheet: abre/fecha, seções, «Mostrar mais», seleção única aplica imediatamente, «Limpar filtros» e «Concluir», seleções preservadas ao reabrir.
- Resumo e distribuição corretos com dados variados; ocultos no vazio/filtro vazio.
- Cartões: foto/placeholder e descrição, todos os campos, aviso sem disponível, negociação ativa, preço pedido, marca de saída.
- Top 5: com > 5 grupos só 5 visíveis; «Ver todos (N)»/«Recolher»; trocar filtro recolhe; exportação/indicadores usam todos.
- Tocar exemplar chama abertura da ficha.
- Barra de exportação fixa visível, botão ≥ 48 dp, fonte 200 %, tablet/paisagem, rolagem até o último cartão e nota de base sem sobreposição.
- Estados: loading, erro + tentar, base vazia, filtro vazio + limpar.
- Temas claro e escuro: seleção de chips usa cor de seleção do tema (sem cor fixa).

**Exportação**
- PDF, CSV e XLSX gerados; conteúdo inclui todos os grupos/exemplares (além do Top 5), filtros aplicados, resumo, nota e as 9 colunas; feedback só após gerar arquivo.
- Exportação desabilitada em loading/erro/filtro vazio.

**Regressão**
- Catálogo, Duplicados, Negociação, cadastro/edição de exemplares, ficha individual e demais relatórios avançados (testes existentes e benchmarks dos relatórios).

### 4.15. Riscos e pendências

- **Indicadores derivados e distribuição**: são cálculos novos de exibição (sem alterar regras). Se a aprovação optar por não incluí-los, manter apenas os 3 indicadores atuais. Requer testes dedicados.
- **Top 5**: pode esconder grupos inicialmente; «Ver todos (N)» e exportação completa mitigam. Estado expandido não persiste.
- **Barra fixa**: reduz altura útil da lista; padding/insets e teste com fonte 200 %/tablet garantem acesso ao último item.
- **Filtros novos**: disponibilidade/quantidade não serão criados; registados como ideia futura.
- **Sheet de filtros**: possível duplicação com 027/028; avaliar extração no plano, sem alterar o comportamento das outras telas.
- **Cobertura de exportação**: o sheet de formato/confirmação era lacuna na 028; nesta feature deve ser coberto por teste.
- **Aprovação**: implementação bloqueada até revisão desta spec e aprovação das decisões acima.

---

## Assumptions

- A base visual e estrutural é a tela «Composição da coleção» (027); «Gastos por período» (026) e «Miniaturas mais caras» (028) servem para consistência de padrões já aprovados.
- O título «Duplicatas disponíveis» cabe em 1 linha e não recebe subtítulo; com fonte ≥ 1.3 pode ocupar 2 linhas.
- A tela mantém o mesmo destino, o mesmo ViewModel e o mesmo contrato de `DuplicatesContent`; não há novas rotas nem destinos.
- A feature 025 permanece intacta nas regras de identificação, disponibilidade, ordenação, agrupamento, filtros e exportação.
- Cálculos de indicadores e distribuição são agregações somente de exibição sobre o relatório já filtrado, sem alterar dados persistidos nem o banco.
- O Top 5 é somente visual; exportação e números sempre consideram todos os grupos filtrados.
- Os filtros permanecem os 6 existentes; filtros de disponibilidade/quantidade não fazem parte da 025 e não são implementados nesta refatoração.
- A negociação continua fora desta tela, pelo fluxo existente de Duplicados/ficha; a tela apenas reflete o estado observado.
- Nenhuma alteração de dependências, banco, tema global, navegação ou outras telas sem aprovação e justificativa.
