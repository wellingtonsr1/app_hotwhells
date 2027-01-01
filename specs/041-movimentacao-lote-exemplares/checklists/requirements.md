# Specification Quality Checklist: Movimentação em Lote de Exemplares entre Localizações

**Purpose**: Validar completude e qualidade da especificação antes da implementação
**Created**: 2026-12-31
**Feature**: [spec.md](../spec.md)

## Qualidade do conteúdo

- [x] Especificação focada no valor para o usuário e nas regras de negócio
- [x] Linguagem compreensível para responsáveis não técnicos, com termos técnicos explicados quando necessários
- [x] Seções obrigatórias concluídas (contexto, clarificações, histórias, casos de borda, requisitos, entidades, estados, regras, critérios, cenários, riscos, dependências, decisões, rastreabilidade, procedência)
- [x] Decisões arquiteturais separadas em `research.md` (D-041-01…D-041-14) e aprovadas em 2026-12-31
- [x] Estrutura segue o padrão Spec Kit do projeto (specs 039/040) e a Constituição v1.3.0

## Completude dos requisitos

- [x] Todos os requisitos funcionais (FR-801…FR-862), não funcionais (NFR-801…NFR-814), regras (BR-801…BR-825) e critérios de aceite (CA-801…CA-834) têm identificador único
- [x] Requisitos são testáveis e sem ambiguidade relevante; termos de UI/textos definidos
- [x] Critérios de aceite são verificáveis e rastreados aos requisitos e cenários
- [x] Todos os 80 cenários obrigatórios do pedido estão contemplados (T041-001…T041-080) + 13 extras (T041-081…T041-093)
- [x] Casos de borda identificados (seleção preservada, resultados × todos, mesma origem, múltiplas origens, sublocalizações, destino arquivado/inexistente, Sem localização, exemplares não OWNED, concorrência/`row_version`, rollback, toque duplo, rotação/morte do app, descarte, 1.000 exemplares, acessibilidade, janelas)
- [x] Escopo e fora de escopo delimitados (sem desfazer, sem ID de lote, sem schema/migração, sem rota nova, sem ponto novo no Catálogo, sem novos filtros)
- [x] Dependências, premissas e limitações atuais identificadas (CMP/constituição, R.14/R.16, banco v9, ajuda 36 telas)
- [x] Movimentação individual comprovadamente preservada por requisitos e critérios (FR-807–FR-810, CA-824–CA-825)
- [x] Integridade de acervo, exemplares, histórico, anúncios, negociações, financeiro, relatórios, backup e etiquetagem coberta
- [x] Observação única replicada no histórico, privacidade (logs sem dados sensíveis), offline, responsividade por classes de janela e acessibilidade contempladas
- [x] Estratégia de testes (unidade, Room isolado, instrumentados, regressão, desempenho) e futura AFTC contempladas sem resultados fictícios
- [x] Manual/ajuda contextual previstos para a implementação sem rota nova (FR-856; T091)

## Prontidão da feature

- [x] Requisitos funcionais têm critérios de aceite claros
- [x] Cenários cobrem fluxos principais, alternativos e erros
- [x] `research.md`, `data-model.md`, `contracts/ui-contract.md`, `contracts/data-contract.md`, `plan.md`, `quickstart.md`, `tasks.md` (T001…T097) e `analysis.md` elaborados e coerentes
- [x] Nenhum resultado fictício de teste ou auditoria foi criado
- [x] Nenhum código de produção, banco, migração, dependência, build, SPEC anterior ou Constituição foi alterado
- [x] **Aprovado para implementação** — decisões D-041-01…D-041-14 aprovadas em 2026-12-31 (G2/G3); implementação autorizada e executada depois disso (2026-12-31; ver `PROGRESSO.md`)

## Observações

- `041-movimentacao-lote-exemplares` estava livre; a última SPEC é a 040.
- D-041-06 **confirmada** (clarificação de 2026-12-31): o lote bloqueia destino = origem real (com ação para desmarcar os exemplares já no destino); o fluxo individual permanece como está (mesma localização aceita com observação).
- D-041-10 **confirmada** (clarificação de 2026-12-31): desfazer fica fora do escopo (melhoria futura).
- Clarificação de 2026-12-31 também confirmou D-041-01 (detalhe + menu do cartão; sem Catálogo), D-041-04 (seleção com filtro) e incorporou em FR-811 que, no modo de seleção, o toque na linha alterna a seleção (a ficha só abre fora do modo).
- Decisões restantes (D-041-02, 03, 05, 07, 08, 09, 11, 12, 13 e 14) **aprovadas em bloco em 2026-12-31** conforme recomendação de `research.md` (opção A); todas as decisões D-041-01…14 aprovadas.
- Nenhuma auditoria funcional foi executada; a futura AFTC deverá usar `T041-001…T041-093`, os critérios desta SPEC e o procedimento `docs/testes/procedimentos/aftc/README.md`.
- Nenhum commit/push foi feito nesta elaboração.
