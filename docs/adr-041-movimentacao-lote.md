# ADR-041 — Movimentação em lote: modo de seleção embutido e transação única com helper compartilhado

**Status**: aceito em 2026-12-31 (decisões `D-041-02`, `D-041-05`, `D-041-07`, `D-041-11` aprovadas em 2026-12-31) · **Spec**: [041-movimentacao-lote-exemplares](../specs/041-movimentacao-lote-exemplares/spec.md) · **Constituição**: R.4, R.5, R.8, R.17, II.5, VI.9

## Contexto

A spec 041 permite mover vários exemplares `OWNED` de uma localização (e sublocalizações) para outra localização ou para **Sem localização**, em uma única operação, com observação opcional e um registro de histórico por exemplar. A movimentação individual (`ExemplarRepository.move`, sheet **Mover** da ficha) deve permanecer idêntica.

Decisões técnicas relevantes que exigem registro (R.4):

1. Onde fica o modo de seleção (rota nova × modo na tela de conteúdo existente).
2. Como a listagem entrega a origem real e a versão de cada exemplar para validação e resumo por origem.
3. Como reutilizar o campo de destino do sheet individual sem duplicar regra nem mudar o individual.
4. Como gravar o lote com atomicidade, detecção de concorrência e sem duplicar a regra da movimentação individual.
5. Se o campo de destino compartilhado e os demais pontos exigem dependência, schema ou migração novos.

Restrições: schema **v9** inalterado (37 entidades, sem coluna/tabela de lote); `movement` imutável; sem dependência nova; offline; ajuda contextual por rota no manifesto (contagem fixa de 36 telas em `HelpContextualCoverageTest`); backup atual preservado.

## Alternativas consideradas

| Tema | Alternativa | Prós | Contras |
|---|---|---|---|
| Modo de seleção | **Modo embutido na tela de conteúdo (`LocationContents`), com argumento opcional `mover=true`** (escolhida, `D-041-02`) | Reutiliza listagem, pesquisa, grade, estados vazios e rota; sem rota/tela nova no manifesto nem tópico novo de ajuda (R-041-04 evitado); volta natural pelo `BackHandler` | Estado de seleção passa a viver no `LocationContentsViewModel` (mais campos e testes no mesmo VM) |
| Modo de seleção | Rota/tela nova de seleção | VM e tela deduzidos | Duplica listagem/pesquisa/grade; quebra a contagem fixa da ajuda e o mapa de rotas; risco de divergência com a tela de conteúdo (R-041-02, R-041-04) |
| Origem real/versão | **Estender a leitura existente `InventoryItem`/`InventoryRow`/`observeContents` com `locationId` e `rowVersion`** (escolhida, `D-041-05`) | Uma consulta só; sem N+1; defaults preservam os consumidores atuais; sem schema novo | Altera o modelo de leitura e o mapper (aditivo; coberto por `LocationRepositoryTest`) |
| Origem real/versão | Consultar cada exemplar ao confirmar | Nenhuma mudança na leitura | N consultas por operação (1.000 exemplares); risco de desempenho (R-041-07) |
| Campo de destino | **Extrair componente neutro `LocationTargetField`** (escolhida, `D-041-07`) | Mesmo seletor, textos e acessibilidade nos dois fluxos; sem duplicação (II.5) | Refatoração do `MoveSheet` exige regressão da ficha (R-041-01) |
| Campo de destino | Componente próprio no lote | Zero toque no individual | Dois seletores divergentes; textos e comportamento duplicados |
| Gravação do lote | **`ExemplarRepository.moveMany` em transação única com helper privado `applyMove` compartilhado com `move`** (escolhida, `D-041-11`) | Atomicidade (tudo ou nada), `row_version` por exemplar, um `movement` e uma `history_entry` por exemplar, erros tipados; individual permanece idêntico | Transação longa em 1.000 exemplares; desempenho medido (905 ms) |
| Gravação do lote | Chamar `move` por exemplar em laço | Reuso direto | Sem atomicidade; sucesso parcial; duplicidade em toque repetido; viola FR-836 |
| Identificador de lote | **Sem coluna/tabela `batch_id`** (escolhida, `D-041-09`) | Schema v9, sem migração, backup atual preservado; histórico por exemplar atende ao requisito | Sem agrupamento por operação (registrado como fora do escopo) |

## Decisão

- **Modo de seleção** embutido na tela `LocationContents`, com rota `locations/{locationId}?mover={mover}` (default `false`) e um ponto de entrada no menu do cartão da árvore (`LocationsScreen`) que usa o mesmo fluxo. Sem rota nova, sem ponto novo no Catálogo e sem tópico novo de ajuda.
- **Leitura estendida**: `InventoryItem` ganha `locationId: String? = null` e `rowVersion: Long = 0L`; `observeContents` seleciona `e.location_id` e `e.row_version`; consulta, ordem e escopo não mudam. Sem padrão de schema novo.
- **Campo de destino** no componente neutro `LocationTargetField` (`ui/components`), usado pelo sheet individual e pelo lote; o lote mostra o caminho hierárquico para desambiguar nomes semelhantes.
- **Execução**: `ExemplarRepository.moveMany(requests, toLocationId, note): DomainResult<Int>` em transação única (`TransactionRunner.inTransaction`), com helper privado `applyMove` compartilhado com `move`, validações 1–9 do `contracts/data-contract.md`, `setLocation` com `row_version`, um `movement` e uma `history_entry` por exemplar. A observação única é normalizada (`trim().ifBlank { null }`) e replicada em cada `movement.note`, sem alterar `exemplar.notes`.
- **Individual preservada**: `move` mantém assinatura, regras (mesma localização aceita com observação), mensagens e auditoria; `MoveSheet` mantém textos, ordem e opções.
- **Sem dependência, schema ou migração novos**: schema v9, backup e restauração atuais, offline.

## Consequências

- **Positivas**: um só fluxo de listagem/pesquisa/seleção; sem duplicação de regra; atomicidade e concorrência garantidas no repositório; sem alteração de schema, backup ou dependências; ajuda contextual sem rota nova.
- **Negativas**: o `LocationContentsViewModel` fica maior (seleção, destino, observação, execução, reconciliação, mensagem), compensado por `LocationBatchRules` puras e `LocationBatchMoveViewModelTest`.
- **Limite conhecido**: não há desfazer nem identificador comum de operação nesta versão (`D-041-10`, `D-041-09`); a seleção não é persistida após morte do processo e é reconciliada com a lista atual ao reabrir (`FR-821`).
- **Metas de desempenho**: as metas de `NFR-801` são provisórias (`D-041-14`); no AVD API 36 foram medidas abertura 257 ms, busca 182 ms (mediana, aquecida), lote de 100 em 520 ms e de 1.000 em 905 ms (`LocationBatchPerformanceTest`).
- **Rastreabilidade**: `FR-802–FR-803`, `FR-805`, `FR-823`, `FR-836`, `FR-844`, `FR-850`, `NFR-801`, `NFR-806`, `NFR-807`, `NFR-810`; alternativas detalhadas em [`specs/041-movimentacao-lote-exemplares/research.md`](../specs/041-movimentacao-lote-exemplares/research.md).

## Registro

- Spec e plano: [`specs/041-movimentacao-lote-exemplares/spec.md`](../specs/041-movimentacao-lote-exemplares/spec.md), [`plan.md`](../specs/041-movimentacao-lote-exemplares/plan.md) e [`contracts/`](../specs/041-movimentacao-lote-exemplares/contracts/data-contract.md).
- Tarefas: `T092` da spec 041 em [`tasks.md`](../specs/041-movimentacao-lote-exemplares/tasks.md).
- Sem mudança de `applicationId`, banco, esquema Room, dependências ou funcionamento offline; a Constituição não foi alterada.
