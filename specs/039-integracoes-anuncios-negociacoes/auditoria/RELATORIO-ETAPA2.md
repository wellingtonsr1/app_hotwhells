# Relatório da Etapa 2 — Auditoria da SPEC 039

Data: 2026-12-29. Base: `main`, commit `fd7446e`, 86 entradas no `git status` (inalterado desde a E1).

## 1. Escopo executado

1. Suíte unitária/dados/ViewModel (`--rerun-tasks`): `BUILD SUCCESSFUL` em 5m24s; 1321 testes, 0 falhas, 0 ignorados (domain 292, data 542, app 487; `core:ui` sem testes). Log `.tools/audit039-etapa2-unit.log`.
2. Testes instrumentados em emulador isolado (`diecast_test`, API 36): 30 testes, 0 falhas (12 da SPEC 039 + 18 relacionados). Logs `.tools/audit039-e2-funcional-targeted.log` e `.tools/audit039-e2-funcional-relacionados.log`.
3. Execução manual de UI sobre banco de teste isolado (10 anúncios, 14 exemplares; SQL em AVD de teste), com conferência de persistência via `sqlite3`: 46 cenários registrados e 29 capturas em `auditoria/evidencias-etapa2/`.

## 2. Matriz atualizada

`MATRIZ-TESTES.md`, seção «Resultado da Etapa 2 — testes funcionais (execução manual e instrumentada, 2026-12-29)»: 46 cenários com ID, resultado esperado, resultado obtido, dados de teste, evidência visual, evidência de persistência, status e data. Status conforme a tarefa (PENDENTE, EM_EXECUCAO, APROVADO, REPROVADO, PARCIAL, BLOQUEADO, NAO_EXECUTADO).

## 3. Quantidade executada e cobertura

- Cenários executados manualmente na E2 funcional: **46** (todos com persistência e/ou captura). Cobertura manual: **46/250 = 18,4%**.
- Testes instrumentados executados: **30** (12 + 18), 0 falhas.
- Suíte unitária executada: **1321** testes, 0 falhas.
- Status dos 46 cenários manuais: APROVADO 43; REPROVADO 1 (T039-036); PARCIAL 2 (T039-017, 018); NAO_EXECUTADO 0 entre os listados como executados (itens não executados estão fora da tabela).
- Cobertura executada total (cenários com evidência de execução em alguma rodada): ver pendências; cenários E2 sem teste/execução permanecem parciais (28, 35, 91, 96, 107, 118, 119, 120, 129, 130, 151, 164, 186, 192, 193, 194, 197, 232, 248, 250).

## 4. Fluxos cobertos na execução funcional

- Encerramento pela tela do anúncio: Vendido (completo), Trocado (via lote), Desisti de vender, Outro motivo (validação vazia e gravação), Cancelar (motivo e confirmação), continuar sem seleção.
- Encerramento pela miniatura/ficha: venda e cancelamento (teste instrumentado `ExemplarNegotiationLifecycleTest`), troca pela ficha com encerramento automático do anúncio vinculado (manual + teste), venda pela ficha com encerramento de dois anúncios (`ExemplarAdAutoCloseFlowTest`).
- Comparação dos fluxos: venda e troca pelo anúncio e pela ficha produzem mesmo estado final (anúncio CLOSED com motivo e vínculo, closure row, exemplar SOLD/TRADED, negociação CLOSED, evento e histórico); venda grava valor, troca não.
- Individual e lote: individual, múltiplos anúncios do mesmo exemplar, lote com exemplares OWNED/SOLD, troca de um item do lote preserva os demais, item não-OWNED não selecionável, anúncio de outro exemplar intacto.
- Reativação: individual e legado permitidos (OWNED), lote todos OWNED permitido, exemplar SOLD/TRADED bloqueia (individual e lote), campos de encerramento limpos, histórico preservado.
- Compartilhamento: ativo válido abre seletor; encerrado, exemplar vendido e lote parcial bloqueados.
- Histórico: motivo, descrição, data, vínculo, preservação após reativação, legado «Motivo não informado».
- Financeiro: venda gera 1 negociação CLOSED com valor em `observeDisposals`; troca sem valor; `movement`/`acquisition` sem novos registros.
- Auditoria: `history_entry` com status e closure_reason por anúncio/exemplar.

## 5. Problemas encontrados

- **P-016 (novo, Média)**: concluir venda com valor vazio bloqueia a gravação, mas a mensagem «Informe o valor recebido para concluir a venda.» não fica visível no diálogo. T039-036 REPROVADO. Evidências `g1-ad1-venda-valor-vazio.png` e `-2.png`.
- Confirmados: P-002 (negociação ativa de tipo divergente segue sem teste de execução), P-010 (closed_at da venda = início do dia informado, observado no cartão: «Vendido em 29/12/2026 00:00»), P-011 (definição de movimentação financeira).
- P-012: rollback de `closeAd`/reativação continua sem teste.

## 6. Cenários bloqueados

- Nenhum cenário ficou BLOQUEADO por ambiente. O emulador e a instalação transcorreram normalmente.

## 7. Cenários não executados

- T039-002 (menu RESERVED), 005, 017 (limite UI >200 não confirmado), 018 (contador), 024, 039/158 (duplo toque na conclusão), 042/201 (Voltar na negociação em modo anúncio), 044/095 (erro de domínio na UI), 046/205/206 (recriação de tela), 059 (recebido inválido na UI), 096/130 (rollback), 164 (concorrência), 196 (aviso de restauração na UI), 207/208/221–223 (acessibilidade/contraste/foco/tema), 211 (paisagem), 213 (360 dp), 232 (ajuda legado), entre outros itens E3/E4.

## 8. Pendências para a Etapa 3

- Executar os cenários E3 remanescentes da matriz (lista nas pendências do `PROGRESSO.md`).
- Cobertura automatizada ausente (não criar testes nesta auditoria): T039-035, 096, 130, 164, 232.
- Validar na UI o limite de 200 caracteres e o contador (017/018).
- Reconciliação documental (P-013, P-015, D-08) ao final da E4.

## 9. Restrições

Nenhum arquivo de código, spec, banco, migração ou teste foi alterado. Nenhum commit, push ou merge. Dados exclusivamente de teste no AVD `diecast_test`; banco real não utilizado.
