# Plan de Implementação — Relatórios avançados (025)

**Feature**: Relatórios avançados da coleção
**Branch**: `025-relatorios-avancados`
**Spec**: `specs/025-relatorios-avancados/spec.md`
**Status desta etapa**: Pré-implementação — não há código.

## 1. Objetivo

Gerar as tarefas de implementação que transformam o spec 025 em código Android (Kotlin/Compose), aproveitando a infraestrutura existente (Room v5, DAOs, `Acquisition.totalCost()`, `FinanceDao`, `DuplicateRepository`, `CollectionProgressCalculator`, `ValuationDao`, `ValuationDao` ordenação, escritores PDF/CSV/XLSX, `SubscreenTopBar`, `FormColumn`, `MetricCard`, `FlowChipGroup`, `ReportsViewModel/SAF`) e definindo um plano de execução/testes/rastreabilidade que vá na ordem correta -- sem deixar pendências bloqueantes para o início e sem criar dependências dissimuladas.

Registra também o escopo de código **para escrever depois**: quais camadas ganham Arquivo/Repositório/DAO/View/ViewModel, estas ordens mínimas de execução e esta suíte mínima de testes que em conjunto cobre os critérios de aceitação -- não a implementação em si.

## 2. Como o spec será executado em código

O módulo se torna um conjunto de 6 telas de relatório + 1 hub, acessíveis em `settings/reports` (FR-6001/FR-6002), cada um com `SubscreenTopBar`, filtros próprios atômicos, indicadores, visualização + alternativa textual e exportação reutilizada. Todos derivam da mesma população (todos os status, PD-01) e das mesmas regras dos módulos de origem.

## 3. Dependentes de código e escolhas de execução

### 3.1 Pendências comentadas

- **PD-01 (população)**: decidido em 2026-12-16 — todos os status (`OWNED`, `SOLD`, `TRADED`, `ARCHIVED`), com saídas identificadas separadamente. Impacto: consultas sem filtro fixo de `status = 'OWNED'`; testes de consistência (SC-005) comparam o subconjunto `OWNED` e a nota de origem explica a diferença.
- **PD-02 (exemplar vs agregado)**: decidido em 2026-12-16 — linha = exemplar em RF02/RF05; agregação fica para pedido futuro.
- **PD-03 (Categoria e Situação)**: decidido em 2026-12-16 — «Categoria» não está disponível (não há campo) e «Situação do exemplar» não é filtrável na v1; o plano declara as ausências (FR-6167).
- **PD-07 (filtros)**: decidido em 2026-12-16 — estado próprio por relatório; não compartilhar filtros (FR-6163).
- **PD-09 (padrões)**: decidido em 2026-12-16 — RF03 «Últimos 30 dias»; RF02 «Valor estimado» (FR-6040/FR-6060).

### 3.2 Escopo mínimo de telas

O hub (novo) agrupa os dois lados:
- Relatórios analíticos (6).
- Inventário (relatório atual de exportação, sem regressão).

A implementação mais segura é:
1. Hub de relatórios (rota nova abaixo de `settings/reports`, FR-6002).
2. Uno RF01 ao RF06 em sequência de risco crescente (RF02/RF05 por não inventar valor).
3. Exportação por relatório (reusando a stack atual; FR-6280).
4. Validação de consistência com Painel/Financeiro/Duplicados/Coleções (FR-6328/SC-005).

## 4. Escopo de implementação (por camada)

### 4.1 Arquivos/camadas envolvidas

| Camada | O que ganha | Observação |
|---|---|---|
| `core:domain` | Raramente acrescenta regras: partem-se das classes/valores já em vigor; os cálculos e ordenações são reutilizados. | A justificação para novo código em domínio existe somente se um cálculo de relatório não couber em `Acquisition.totalCost()`, `FinanceDao`/`DashboardDao` existentes, `CollectionProgressCalculator`, `DuplicateRepository`, `ValuationDao` ordenação. A recomendação é não criar; para cada novo cálculo, refletir `RC-01`..`RC-15`. |
| `core:data` | Query/DAO/Repositório + escritores de relatório. | Os DAOs/attempt de `FinanceDao`, `DuplicateDao`, `ValuationDao`, `CollectionDao`, `ReportsDao` existentes são base. Agregações de relatório foram consultadas em `ReportDao` se couber, caso queira criar um novo simples e rastreável; lembre `FR-6164`, 'os grupos/mês/ábaco têm sumar valor. |
| `app:feature` | 7 telas (hub + 6 relatórios) + ViewModels + strings + help. | Não quebrar as telas existentes; não alterar navegação principal (FR-6001). Utilizar `SubscreenTopBar`, `FormColumn`, `MetricCard`, `FlowChipGroup` etc. (FR-6200/FR-6201). |
| `main/res/values` | strings por relatório e documento de ajuda. | `string resource` exibe as unidades, ressalvas, filtros ausentes e bases (FR-6009). |
| `test` (JUnit/Robolectric) | testes de dados/domínio de relatório e estratégia de execução. | cada RF ganha teste de cada camada; testes frios vão comparação/consistência. (consulte SC-010 para patamar). |
| `androidTest` (Compose instrumentado) | UI dos 6 relatórios + hub, por classe de janela, tema, fonte 200%. | cobertura de responsividade/instrução. |
| `core:data` (testes unitários) | Repositório/DAO novo de relatório; prova de consistência (mesmo dados → mesma regra da origem). | copiar estratégia de `FinanceRepositoryTest`, `CollectionProgressTest`. |

### 4.2 Escopo de UI e gráficos

- Gráficos são nativos (FR-6180/FR-6181/FR-6184) somente com tipo de visualização recomendado (barras horizontais/verticais, ranking/lista, indicadores, barra de progresso).
- Toda visualização tem alternativa textual na mesma tela (FR-6182) e teste de acessibilidade (FR-6245/SC-009).
- Sem pizza/fatiamento (FR-6185) e sem `Double` para dinheiro (RC-12).
- A exportação de PDF/CSV/XLSX é reutilizada, com texto de base/filtros/reservas (FR-6282/FR-6283).

## 5. Escopo de testes (por critério)

- **SC-001/SC-004/SC-005** → testes de dados/domínio com bases controladas e consistência com as telas de origem.
- **SC-002** → cenários de ausência de valor/avaliação/zero.
- **SC-003/SC-008/SC-009** → UI responsiva, tema, acessibilidade.
- **SC-006/SC-007** → exportação offline + SAF.
- **SC-010** → benchmark com base grande (`tools/benchmark_seed.py`, `hw_test_26`).
- **SC-012** → suíte de regressão existente (Relatórios/Inventário, Financeiro, Painel, Duplicados, Coleções, Ficha, Responsividade, Tema) deve continuar passando.

## 6. Pendências de ambiguidade e decisão de producao (sem bloco para começar)

Esta sessão de clarificação tem 5 slots. Registro identificado para perguntas prioritárias na rodada de `speckit-plan`:

1. ~~**PD-09 em RF03**~~ — decidido (2026-12-16): RF03 «Últimos 30 dias»; RF02 «Valor estimado».
2. ~~**PD-07 + o duplo sentido do "preservar filtros"**~~ — decidido (2026-12-16): estado próprio por relatório, sem compartilhamento.
3. **PD-02** (o formato "linha = exemplar" cobre R05 e R02) → default de rastreabilidade vs pedidos de "resumo rápido" de futuro.
4. **Escalabilidade de RF02/RF05** para coleções grandes → RF-6303 define não limite arbitrário; preciso escolher uma estratégia de listas longas (LazyColumn/StaggeredGrid paginado sob demanda) e possivelmente DTOs de only-field para rolagem; impacto de UI mais que de domínio.
5. **Criação de novo DAO/Query vs reutilização dos DAOs existentes** → alguns relatórios vão querer um novo `ReportDao`/`StatsDao` simples; aspecto de rastreabilidade e risco de `N+1`; deve ficar documentado nos arquivos de implementação.

## 7. Escopo não implementado aqui

- Não existe novo campo, tabela, migração ou regra de negócio.
- Não há nova aba principal, biblioteca de gráficos/PDF/XLSX de terceiros, permissão nova, escrita no banco, rastreamento de telemetria, conversão de moeda.
- Abertura manuais de apps, QR/NFC e uso físico do aparelho físico do usuário não são englobados.
- A escrita de código começa na próxima etapa (sequência 026 ou `speckit-tasks`), não nesta.

## 8. Rastreabilidade entre spec/requisitos e tarefas

Esta seção é um registro para a próxima troca com o Spec Kit (`speckit-plan`/`speckit-tasks`) de modo a geração dos tasks:

- RF01 (FR-6020–FR-6028)
- RF02 (FR-6040–FR-6050)
- RF03 (FR-6060–FR-6074)
- RF04 (FR-6080–FR-6088)
- RF05 (FR-6100–FR-6114)
- RF06 (FR-6130–FR-6142)
- Filtros (FR-6160–FR-6168)
- Gráficos/acessibilidade (FR-6180–FR-6187, FR-6240–FR-6245)
- UX/padding/responsividade (FR-6200–FR-6208, FR-6220–FR-6226)
- Offline/privacidade/integridade (FR-6260–FR-6265)
- Exportação (FR-6280–FR-6288)
- Desempenho (FR-6300–FR-6306)
- NFR (FR-6320–FR-6330)

Cada uma dessas linhas vira um (ou mais) arquivo (task) na próxima seqüência. Nesta etapa somente registro que o plan dá a estrutura de como IRÌÂ seção J.

## 9. Notas de execução observadas e decisões já consolidadas

- A especificação 025 é Draft aberto, sem controle de tela, sem novo código; este processo de claraificação e planejamento é **pra especificação e documentação**, exatamente como manda o escopo (§2) e o prompt.
- Nenhuma dúvida de 4 ou 5 impede de ser tratada nesta sessão, porque o objetivo não é levantar as perguntas e os pontos que têm a vedor qualquer uma resolução de produto; tais campos terão uma rodada de `speckit-plan` mais concreta (com `speckit-show`). Mas preciso solicitar um `speckit-plan` explicitamente, para essa próxima etapa não se quebrar em "tarefa de implementação".