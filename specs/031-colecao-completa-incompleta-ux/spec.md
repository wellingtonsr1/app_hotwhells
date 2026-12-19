# Especificação Técnica: Tela "Coleção completa versus incompleta" (UX/UI)

**Feature Branch**: `031-colecao-completa-incompleta-ux` (o número sugerido `028` já estava reservado por `028-miniaturas-mais-caras-ux`)
**Data**: 2026-12-19
**Status**: Especificado — aguarda aprovação antes da implementação
**Input**: Refatoração UX/UI da tela «Coleção completa versus incompleta» (RF06 da feature `025-relatorios-avancados`), tendo como referência principal **«Composição da coleção»** (`027-colecao-composicao-ux`) e, como referência complementar, **«Gastos por período»** (`026`), além das refatorações `028`, `029` e `030`.

> **Entrega desta etapa:** somente esta especificação, a matriz de preservação e as decisões de escopo. Nenhum código, teste, banco ou documentação de usuário foi alterado. A implementação começa só depois da aprovação.

---

## 1. Visão Geral e Objetivo

Refatorar a apresentação da tela de completude (card **Coleção completa versus incompleta** na lista de relatórios; `CompletionScreen.kt` / `CompletionViewModel.kt`) para seguir a estrutura visual e os padrões de UX/UI já usados nos relatórios avançados: cabeçalho compacto com título curto (sem subtítulo), funil com badge e ajuda; filtro em `ModalBottomSheet`; resumo em cartões compactos; ordenação em chips; listagem em cartões expansíveis com percentual, barra proporcional e situação textual; nota de origem e exportação em barra fixa no rodapé.

A mudança é de **apresentação e experiência de uso**. Nenhuma funcionalidade, filtro, indicador, cálculo, classificação, ordenação, agrupamento, navegação ou capacidade de exportação da feature 025 será removida, simplificada ou trocada.

**Ponto crítico — completude da coleção, modelos e exemplares:** a implementação atual da 025 (FR-6130–FR-6142, RC-11, PD-06) classifica **coleções ativas**, reutilizando a regra única de `CollectionProgressCalculator` (a mesma do Painel e da tela Coleções). A unidade de cálculo é o **exemplar esperado/adquirido**:

- **Esperados (`known`)** = soma das quantidades esperadas dos itens colecionáveis da coleção.
- **Adquiridos (`owned`)** = soma das quantidades adquiridas dos itens colecionáveis da coleção.
- **Itens (`itemCount`)** = quantidade de itens da coleção.
- **Percentual** = `(owned × 100) ÷ known`, inteiro, arredondado para baixo, limitado a 0–100; **nulo** quando `known ≤ 0`.
- **Faltantes (`missingUnits`)** = `known − owned`, nunca negativo.
- **Duplicatas não compensam modelos diferentes**: o status usa as mesmas unidades esperadas/adquiridas da regra única; exemplar duplicado não ocupa o lugar de outro modelo esperado, porque a aquisição é contada por item esperado.

**Classificação atual (preservada sem mudança):**

1. **Dados insuficientes** (`DADOS_INSUFICIENTES`): existe item colecionável com alvo arquivado/ausente (FR-6133) **ou** item colecionável com esperado = 0 quando outro item tem esperado positivo.
2. **Sem definição** (`SEM_DEFINICAO`): `known ≤ 0` (nenhum item esperado definido).
3. **Completa** (`COMPLETA`): `owned ≥ known` (com `known > 0`).
4. **Incompleta** (`INCOMPLETA`): caso contrário.

Coleção vazia, série sem coleção e itens inconsistentes nunca são apresentados como completos. O nome completo do relatório permanece «Coleção completa versus incompleta» (lista de relatórios, ajuda e exportação), enquanto o cabeçalho da tela usa o título curto «Completude» em uma linha; a interface deve deixar clara a diferença entre **completude**, **quantidade de modelos** e **quantidade de exemplares** (Constituição IV.3), sem chamar exemplar de modelo.

---

## Clarifications

### Session 2026-12-19

- Q: O Resumo deve incluir os indicadores derivados propostos (total de exemplares e «Completude geral»), ou manter apenas os 4 contadores atuais? → A: Adotar os derivados (mantém os 4 contadores e acrescenta total de exemplares esperados/adquiridos e «Completude geral»).
- Q: A «Completude geral» deve considerar quais coleções, se adotada? → A: Só coleções com situação «Completa» ou «Incompleta» (com percentual calculável); exclui «Sem definição» e «Dados insuficientes», com a base informada na legenda.
- Q: Onde deve ficar o botão «Abrir coleção» no cartão? → A: Sempre visível no rodapé do cartão, tanto no recolhido quanto no expandido.
- Q: Como apresentar a lista «Sem definição de itens esperados»? → A: Seção recolhível, fechada por padrão, sem percentual nem barra.

- Q: O subtítulo «Completa versus incompleta» é necessário? → A: Não; o subtítulo repetia o título e foi removido após revisão visual (2026-12-19).
- Q: Como evitar que o título quebre em duas linhas? → A: Título curto «Completude» no cabeçalho (`report_completion_header_title`), em 1 linha com `fitTitle`; o nome completo «Coleção completa versus incompleta» (`report_completion_title`) fica na lista de relatórios, na ajuda, no manual e na exportação (2026-12-19).

Decisões de escopo tomadas a partir da implementação atual (sujeitas à aprovação):

- **Agrupamento (Fabricante / Série / Escala):** o RF06 **não possui** controle de agrupamento; cada grupo é uma **coleção ativa** cadastrada. Nenhum agrupamento novo será criado nesta refatoração; a seção «Agrupar por» da tela de referência não é adotada.
- **Filtros:** existe apenas o filtro **Situação** (`COMPLETA`, `INCOMPLETA`, `SEM_DEFINICAO`, `DADOS_INSUFICIENTES` + «Todos»). Fabricante, série, escala e faixa de completude **não existem** na 025 e não serão criados sem aprovação. O filtro Situação fica no `ModalBottomSheet`; não será duplicado como abas na listagem (evita redundância).
- **Indicadores:** preservados os 4 contadores atuais (completas, incompletas, sem definição, dados insuficientes) e o total de coleções analisadas. Aprovado acrescentar, como **derivação de exibição** (sem tocar nas regras): total de exemplares esperados, total de exemplares adquiridos e **«Completude geral»**. Os totais de exemplares somam **todas** as coleções ativas; a «Completude geral» usa **somente coleções com situação «Completa» ou «Incompleta»** (exclui «Sem definição» e «Dados insuficientes»), inteiro para baixo, com barra e legenda da base (exemplares adquiridos de exemplares esperados). **Não** é média simples de percentuais. Sem coleções «Completa»/«Incompleta», mostra «—» e nenhuma barra. Os contadores continuam calculados sobre **todas** as coleções ativas, mesmo com filtro aplicado (FR-6138).
- **Ordenação:** preservados os dois critérios existentes (alfabética, padrão; maior percentual, com percentual nulo por último e desempate por nome). «Maior faltantes», «maior cadastrados», «maior exemplares» não existem e não serão criados.
- **Limite de itens / Top N:** a tela atual **não limita** a listagem e exporta todos os resultados. Nenhum Top N será introduzido; a listagem completa permanece e a exportação não é limitada ao que está visível.
- **«Proporcional / Legível»:** não será adotado. Não há gráfico de distribuição; a barra é uma escala percentual linear simples identificada por legenda e descrição acessível.
- **Estado de apresentação:** cartões expandidos/recolhidos, sheet de filtros e sheet de exportação são só de apresentação e não são gravados no `SavedStateHandle`. Persistem na tela enquanto ela fica na pilha de navegação (ao abrir uma coleção e voltar, preserva-se a posição de rolagem). Filtro e ordenação continuam persistidos nas chaves atuais.
- **Séries sem definição de itens esperados:** a lista atual (fabricante + série) é preservada como **seção recolhível, fechada por padrão**; não ganha cálculo de percentual nem barra.
- **«Abrir coleção»:** o botão fica sempre visível no rodapé do cartão, no recolhido e no expandido.
- **Documento Mestre:** a análise não localizou um «Documento Mestre» no repositório; as fontes de verdade foram a Constituição, a spec 025, o código atual, os testes e o manual do usuário.

---

## 2. Matriz de Preservação (implementação atual como fonte de verdade)

| Funcionalidade atual | Localização no código | Alteração proposta | Preservação |
| --- | --- | --- | --- |
| Classificação em completa, incompleta, sem definição e dados insuficientes pela regra única | `CompletionReportCalculator.toCollection` + `CollectionProgressCalculator` (FR-6130–FR-6133) | Nenhuma mudança de regra; só apresentação | Integral |
| Percentual inteiro para baixo, nulo quando `known ≤ 0` | `CompletionCollection.percent` (FR-6131) | Só apresentação; barra usa o percentual real | Integral |
| Faltantes = `known − owned`, nunca negativo | `CompletionCollection.missingUnits` (FR-6132) | Só apresentação | Integral |
| Listas de modelos faltantes e adquiridos, em ordem alfabética, com unidades e esperado | `CompletionCollection.missing`/`acquired` + `CompletionItemLine` (FR-6131) | Mover para o cartão expandido; mesmo conteúdo | Integral |
| Contadores de resumo sobre todas as coleções ativas, mesmo com filtro | `CompletionReport.totalCount`/`completeCount`/`incompleteCount`/`undefinedCount`/`insufficientCount` (FR-6138) | Reorganizar em grade compacta; mesmos valores + totais derivados | Integral (ampliado por exibição) |
| Filtro único por situação + «Todos», aplicação imediata, «Limpar filtros» | `CompletionUiState.statusFilter`, `CompletionViewModel.selectStatusFilter`/`clearFilters` (FR-6138) | Mover para `ModalBottomSheet`, mesma lógica e opções | Integral |
| Persistência do filtro e da ordenação no `SavedStateHandle` | `CompletionViewModel` (chaves `report_completion_status`/`report_completion_order`) | Manter mesmas chaves e comportamento | Integral |
| Ordenação alfabética (padrão) e por percentual decrescente, com desempate por nome e nulos por último | `CompletionReportCalculator.build` (FR-6138) | Chips em linha, mesma lógica | Integral |
| Séries ativas sem definição de itens esperados | `CompletionReport.seriesWithoutDefinition` (FR-6136) | Seção recolhível, fechada por padrão, sem percentual nem barra | Integral |
| Cartão da coleção: nome, situação, itens/esperados/adquiridos/faltantes, percentual, progresso `owned/known`, listas de faltantes e adquiridos | `CompletionCollectionCard` + `ReportProgressRow` (FR-6131/FR-6132/FR-6134) | Reorganizar em cartão expansível com resumo recolhido, barra coral e detalhe expandido | Integral |
| Ação «Abrir coleção» navegando para a coleção | `onOpenCollection` / botão `CompletionTags.openCollection` (FR-6135) | Manter no rodapé do cartão, sempre visível no recolhido e no expandido | Integral |
| Nota de origem: total de coleções, séries sem definição e filtros; nota de histórico | `OriginSection` + `completionOriginSummary` (FR-6137) | Manter conteúdo e posição na rolagem | Integral |
| Exportação PDF/CSV/XLSX: resumo, tabela de coleções com 7 colunas (grupo, itens, esperados, adquiridos, faltantes, percentual, situação), tabela de séries sem definição com 2 colunas, todos os resultados filtrados | `completionExportSpec` + `ReportExport.kt` (FR-6139) | Mover botão para barra fixa e formatos para sheet; conteúdo, colunas e linhas iguais | Integral |
| Estados: carregando, erro + tentar, coleção vazia, filtro sem resultado + limpar filtros | `CompletionContent` + `ReportStateMessage` (FR-6140/FR-6141) | Manter componentes e ações; textos padronizados | Integral |
| Ajuda contextual | `HelpTopBarAction` + capítulo 38 do manual | Manter botão; detalhar as regras de completude no texto de ajuda e no manual | Preservada e ampliada |

---

## 3. Requisitos Funcionais (RF)

### RF-01: Cabeçalho e Ações Principais
- `SubscreenTopBar` com seta de voltar, título curto «Completude» em 1 linha (com ajuste de corpo para não truncar com «…»), **sem subtítulo**, botão de filtro (funil) com badge e botão de ajuda (`?`). O nome completo «Coleção completa versus incompleta» é mantido na lista de relatórios, na ajuda, no manual e no título do relatório exportado.
- O badge só aparece quando o filtro de situação está ativo e mostra «1»; com filtro nulo, só o funil aparece.
- Não truncar título nem sobrepor ícones; mesmo padding dos demais relatórios.
- Manter `HelpTopBarAction`, sem criar modal novo. A ajuda explica, com as regras acima: o que torna uma coleção completa ou incompleta; que a unidade é o exemplar esperado/adquirido; como modelos e exemplares são contados; que duplicatas não compensam modelos faltantes; como o percentual é calculado (e quando é «—»); o que significa «sem definição» e «dados insuficientes»; como os filtros afetam a lista e não o resumo; e que séries sem definição não têm completude calculada.
- Nenhuma ação sem funcionalidade implementada.

### RF-02: Filtros em Bottom Sheet
- Mover o filtro de situação para um `ModalBottomSheet`, aberto pelo funil, com título, seção «Situação da coleção» e chips de seleção única: «Todos», «Completa», «Incompleta», «Sem definição», «Dados insuficientes».
- Preservar aplicação imediata, «Limpar filtros» sempre visível (contraste adequado quando desativado) e botão «Concluir» para fechar.
- Sheet com rolagem quando necessário e respeito aos insets do Android.
- Estado filtrado vazio mantém a ação «Limpar filtros» na tela.

### RF-03: Seção Resumo
- Título «Resumo» seguindo o padrão da 027.
- Grade de cartões `MetricCard` compactos, até 3 por linha em largura normal, adaptando as colunas à classe de janela e ao `fontScale` (compacto com fonte ≥ 1,3 usa 1 coluna; médio/expandido com fonte ≥ 1,3 usa 2 colunas). Sem cartões altos nem quebra inadequada de palavra.
- Primeiro cartão: **«Coleções analisadas»** (`totalCount`). Em seguida: **«Completas»**, **«Incompletas»**, **«Sem definição»** e **«Dados insuficientes»**.
- Bloco **«Completude geral»** abaixo da grade: percentual derivado (soma de `owned` ÷ soma de `known`, inteiro para baixo) **somente das coleções com situação «Completa» ou «Incompleta»** (exclui «Sem definição» e «Dados insuficientes»), com barra coral e legenda que identifica a base (**exemplares adquiridos de exemplares esperados, coleções completas e incompletas**). Sem nenhuma coleção «Completa»/«Incompleta» com `known > 0`, mostra «—» e não desenha barra. Nunca é média simples de percentuais.
- Os 4 contadores e os totais de exemplares (esperados e adquiridos, em `known`/`owned`) consideram **todas** as coleções ativas, mesmo com filtro aplicado.

### RF-04: Agrupamento
- Não existe agrupamento no RF06; a seção «Agrupar por» **não** é adotada. Nenhum agrupamento novo é criado.

### RF-05: Ordenação
- Rótulo «Ordenar por» e chips em linha com rolagem horizontal e indicação de opções adicionais quando necessário (`HorizontalScrollHintBox`).
- Critérios preservados: «Alfabética» (padrão) e «Maior percentual». A seleção é claramente destacada e persistida em `SavedStateHandle`.

### RF-06: Cartões Expansíveis das Coleções
- Cada coleção vira um cartão expansível (padrão da 027/029/030). Tocar no cabeçalho expande/recolhe; o alvo de toque é ≥ 48 dp; o cartão tem `testTag` próprio.
- **Recolhido:** nome da coleção; situação textual («Completa», «Incompleta», «Sem definição», «Dados insuficientes»); percentual («80%» ou «—»); linha «X de Y exemplares» quando `known > 0`; barra proporcional; «N exemplares faltantes» quando há faltante; ícone de expandir/recolher com descrição acessível. Sem cor como único indicador de estado (situação e percentual sempre em texto).
- **Expandido:** itens, esperados, adquiridos, faltantes e percentual em texto; listas «Modelos presentes» (`acquired`) e «Modelos faltantes» (`missing`) com o mesmo conteúdo e rótulos atuais (`label`, unidades adquiridas/esperadas); nome sempre com fallback «Sem dados» quando vazio. Se a lista de faltantes estiver vazia mas `missingUnits > 0`, mostra apenas a quantidade; nunca inventa modelos faltantes.
- O cartão mantém o botão «Abrir coleção» **sempre visível no rodapé**, tanto no recolhido quanto no expandido (navega para a coleção), com o respectivo `testTag`.
- Estado expandido/recolhido é só de apresentação; os cartões nascem recolhidos.

### RF-07: Situação e Barras de Completude
- **Barras:** mesmo padrão visual da 027 — trilho neutro, preenchimento coral (`#FF6B6B` pelo token do tema), cantos arredondados, espessura consistente, espaçamento padronizado.
- A barra usa o percentual real calculável (`percent`); coleção com `percent == null` **não** usa barra (mostra «—» e situação textual). Nunca representa desconhecido como 0% ou 100%.
- Cada barra tem descrição acessível no padrão «Nome, situação, percentual de completude, X de Y exemplares». A legenda da barra identifica a unidade (exemplares).
- Situação: textos «Completa», «Incompleta», «Sem definição» e «Dados insuficientes». Sem novos badges; respeitar os tokens de cor; não usar cor como único meio de identificação.

### RF-08: Séries sem Definição
- A seção «Sem definição de itens esperados» vira uma **seção recolhível, fechada por padrão**, com a lista fabricante + série (mesma ordenação e conteúdo). Tocar no cabeçalho expande/recolhe; o alvo de toque é ≥ 48 dp e o estado é só de apresentação. Sem percentual e sem barra.

### RF-09: Nota de Origem
- Manter a nota de origem (coleções analisadas, séries sem definição, filtros aplicados) e a nota de histórico, na mesma posição na rolagem.

### RF-10: Exportação do Relatório
- Barra fixa no rodapé com botão coral «Exportar relatório» (padrão 027/030); abre sheet com os formatos atuais (PDF, CSV, XLSX) e respeita insets.
- Conteúdo exportado preservado: título, linhas de resumo, tabela de coleções com as mesmas 7 colunas e tabela de séries sem definição com as mesmas 2 colunas. Exporta todos os resultados correspondentes aos filtros aplicados, não só os cartões expandidos nem só os visíveis.
- Botão desativado quando não há o que exportar (filtro sem resultados ou erro), como hoje.
- A barra fixa não encobre o último cartão: a listagem tem padding inferior correspondente e rola até o fim.

### RF-11: Estados da Interface
- Carregando: componente existente.
- Erro: mensagem atual e ação «Tentar novamente» quando aplicável.
- Coleção vazia (fonte sem coleções e sem séries): mensagem informativa atual.
- Filtro sem resultado: «Nenhum resultado encontrado» com ação «Limpar filtros».
- Sem definição / dados insuficientes permanecem situações de cada coleção (texto + ajuda), sem percentual fictício.

### RF-12: Responsividade, Tema, Acessibilidade, Persistência e Desempenho
- Um único `LazyColumn`; em tablet/paisagem, uma coluna com largura útil máxima de 720 dp centralizada, sem esticar cartões; em compacto, ocupar a largura com padding padrão.
- Mesmo tema do app (claro e escuro), sem cores hardcoded; usar os tokens existentes (coral `#FF6B6B`).
- TalkBack: descrições de barras, cartões expandidos/recolhidos, agrupamento (não se aplica) e filtro ativo; alvos ≥ 48 dp; suporte a fontes ampliadas.
- Persistência: `statusFilter` e `order` nas mesmas chaves do `SavedStateHandle`. Rolar/expandir/recolher não recalcula o relatório; apenas o expandir muda o estado visual.
- Reutilizar componentes compartilhados; não modificar `ReportComponents`, `ReportExport`, banco, tema global nem outras telas.

### RF-13: Preservação da Feature 025 e Escopo
- Nenhuma alteração em `CompletionReport.kt` nem em `CollectionProgressCalculator`: classificação, percentual, faltantes, ordenação, contagens de resumo, séries sem definição e colunas exportadas permanecem idênticos.
- Nenhuma funcionalidade removida; nenhum filtro, agrupamento, indicador ou ordenação novos sem aprovação além dos derivados de exibição descritos em RF-03.
- Não alterar banco, repositório, consultas, dependências, arquitetura nem outros relatórios.

---

## 4. Critérios de Aceite

1. Cabeçalho com voltar, título curto «Completude» em 1 linha, funil com badge e ajuda; título não truncado.
2. Filtro de situação em `ModalBottomSheet`, com «Limpar filtros» e «Concluir»; mesmo resultado por situação de antes.
3. Resumo em cartões compactos com os contadores atuais + totais derivados; «Completude geral» calculada por soma de exemplares das coleções completas e incompletas (não média) e «—» sem base.
4. Ordenação em chips com os dois critérios atuais, persistida.
5. Cartões expansíveis recolhidos por padrão, com nome, situação textual, percentual, X de Y exemplares e barra real; expandidos com as listas atuais.
6. Coleção sem percentual não mostra barra nem 0%/100% fictícios.
7. «Abrir coleção» continua funcionando, sempre visível no rodapé do cartão.
8. Séries sem definição (seção recolhível fechada por padrão) e nota de origem preservadas.
9. Exportação fixa no rodapé, com PDF/CSV/XLSX, mesmo conteúdo e todos os resultados filtrados; não encobre o último cartão.
10. Estados de carregamento, erro, coleção vazia e filtro vazio preservados.
11. Testes de regras (domínio) verdes sem mudança; testes de UI preservados e ampliados; regressão com os mesmos dados e filtros produz resultados idênticos.
12. Manual do usuário (capítulo 38) e `docs/validacao.md` atualizados após a implementação.

---

## 5. Análise Complementar

### 5.1. Implementação atual (RF06)
- Domínio: `CompletionReport.kt` (enums, `CompletionCollection`, `CompletionReport`, `CompletionReportCalculator`).
- Tela: `CompletionScreen.kt` (topo, filtro recolhível, indicadores em 2 colunas, ordenação, cartões com todos os detalhes inline, séries sem definição, origem, exportação no fim da rolagem) e `CompletionViewModel.kt` (`SavedStateHandle` com filtro e ordem).
- Testes: `CompletionReportTest.kt` (domínio), `CompletionReportUiTest.kt` (instrumentado).

### 5.2. Referências visuais e componentes reutilizáveis
- 027 (Composição da coleção): `SubscreenTopBar` + subtítulo, `MetricCard`, chips com `br.com.diecastcollector.ui.components.FilterChip`, cartões expansíveis, barra coral + legenda, largura máxima 720 dp, barra fixa de exportação.
- 026/030: `ModalBottomSheet` de filtros, badge no funil, `HelpTopBarAction`, `report_valuations_*` como padrão de estado de apresentação.
- `HorizontalScrollHintBox` para indicar rolagem nos chips de ordenação.

### 5.3. Arquivos previstos (após aprovação)
- `app/src/main/java/br/com/diecastcollector/feature/reports/CompletionScreen.kt` (reescrita visual).
- `app/src/main/java/br/com/diecastcollector/feature/reports/CompletionViewModel.kt` (estado de apresentação: sheet de filtros, expandidos).
- `app/src/main/res/values/strings.xml` (textos novos).
- `app/src/androidTest/java/br/com/diecastcollector/feature/reports/CompletionReportUiTest.kt` (ampliado).
- `app/src/test/java/br/com/diecastcollector/feature/reports/` (novo teste de helpers puros da barra, se criados).
- `docs/manual/MANUAL_USUARIO_COMPLETO.md` (capítulo 38) e `docs/validacao.md`.
- Sem alteração em `CompletionReport.kt` nem no repositório.

### 5.4. Estratégia de testes
- Domínio: `CompletionReportTest` sem alteração (prova de preservação).
- UI instrumentada: cabeçalho/badge, sheet de filtros, resumo e completude geral, ordenação, cartões recolhidos/expandidos, barra e acessibilidade, séries sem definição, origem, exportação (PDF/CSV/XLSX com todos os resultados), estados, rolagem até o fim sem sobreposição, tema claro/escuro, compacto/tablet e fonte ampliada.
- Unitário: fração da barra e descrição acessível.
- Regressão: suíte de relatórios (`Completion`, `Composition`, `Spending`, `PriceRanking`, `Duplicates`, `Valuation`) verde.

### 5.5. Riscos e pendências
- **Risco de leitura:** «Completude geral» e totais derivados são novos na tela; a legenda deve deixar claro que a base da completude são as coleções completas e incompletas e que os contadores do resumo não mudam com filtro.
- **Risco de estado:** expandir 1 cartão não deve recalcular o relatório (derivar da lista já carregada).
- **Decisões aprovadas:** indicadores derivados (RF-03), base da «Completude geral», «Abrir coleção» sempre visível e seção de séries recolhível. Não adotar agrupamento, faixa de completude e Top N.

---

## Assumptions

- Os dados disponíveis permitem totais derivados de exemplares e «Completude geral» por soma; nenhum campo novo é persistido.
- A referência 027 representa o padrão visual; funcionalidades inexistentes no RF06 não são criadas.
- O estado visual (cartões expandidos, sheets e rolagem) é preservado enquanto a tela permanece na pilha de navegação.
- Sem alteração de schema, regras, exportação ou outros relatórios.
