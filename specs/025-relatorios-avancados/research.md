# Research — Relatórios avançados da coleção

**Feature**: 025-relatorios-avancados | **Data**: 2026-12-16
Complementa [spec.md](./spec.md) (§16 decisões) e [plan.md](./plan.md).

## D1 — População: todos os status (PD-01)
Decidido: incluir `OWNED`, `SOLD`, `TRADED`, `ARCHIVED`, com saídas identificadas à parte.
Impacto: consultas sem filtro fixo `status = 'OWNED'`; SC-005 (consistência) compara o subconjunto `OWNED`; a nota de origem explica a diferença face ao Financeiro.

## D2 — Unidade de RF02/RF05 (PD-02)
Decidido: linha = exemplar. Modelo e variante são identificação. Evita somar valores de exemplares diferentes e mantém o drill-down para a ficha.

## D3 — Filtros: Categoria e Situação (PD-03)
Decidido: sem filtro «Categoria» (não há campo no modelo) e sem filtro «Situação» (não filtrável na v1). As ausências vão na documentação e no manual.

## D4 — Gráficos nativos (PD-04)
Decidido: Compose/Canvas, sem biblioteca externa. Sem delta de APK nem risco de startup (R.13). Toda visualização tem lista textual equivalente (FR-6182).

## D5 — Exportação reutilizada (PD-05)
Decidido: PDF com indicadores e tabelas, XLSX com aba de resumo + abas de dados, CSV com a tabela principal. Reutiliza `ReportFormat`, `ReportWriters` e `PdfReportWriter`; neutralizar fórmulas em CSV/XLSX (FR-6265).

## D6 — Sem evolução histórica da completude (PD-06)
Decidido: só o estado atual, com a nota «Evolução histórica não disponível». Sem nova tabela nem migração; schema fica na v5.

## D7 — Filtros por relatório (PD-07)
Decidido: estado próprio por relatório; sem partilha entre relatórios; voltar do drill-down preserva o estado do relatório aberto (FR-6163, FR-6168).

## D8 — Comparação de períodos (PD-08)
Decidido: janela imediatamente anterior de mesma duração, automática; anterior = 0 mostra «sem base de comparação» (FR-6067, RC-09).

## D9 — Padrões de abertura (PD-09)
Decidido: RF03 «Últimos 30 dias»; RF02 «Valor estimado»; sempre visíveis e com «Limpar filtros».

## D10 — Acesso a dados
Preferência: reutilizar DAOs existentes (`FinanceDao`, `DashboardDao`, `DuplicateDao`, `ValuationDao`, `CollectionDao`) com consultas novas; só criar `ReportDao` simples se não houver consulta equivalente. Agregar no banco (FR-6300) e carregar detalhe do drill-down sob demanda.

## D11 — Listas longas em RF02/RF05
Sem limite arbitrário (FR-6303): `LazyColumn`, recomputar só quando dados ou filtros mudarem (FR-6302). DTOs leves por linha; medir com a base de 500 do `tools/benchmark_seed.py` (FR-6304).

## D12 — Regras reutilizadas
`Acquisition.totalCost()` (RC-04), ordem `date DESC, created_at DESC` do `ValuationDao` (RC-05), `CollectionProgressCalculator` (RC-11), regra de duplicatas por `variant_id` (RC-10). Nenhuma regra nova em domínio sem necessidade.
