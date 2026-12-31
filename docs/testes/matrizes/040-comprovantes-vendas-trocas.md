# Matriz de rastreabilidade — SPEC 040 (Comprovantes de vendas e trocas)

Regra: só há evidência onde o teste foi escrito e executado (JVM) ou compilado
(instrumentado, sem emulador nesta máquina). Cenários instrumentados não executados
ficam marcados como «compilado, não executado».

## Requisitos → testes

| Requisito | Teste JVM | Teste instrumentado | Status |
|---|---|---|---|
| FR-001…FR-005 (snapshot no fechamento, legado) | `NegotiationSnapshotRecorderTest`, `ReceiptRepositoryTest`, `ReceiptPreservationTest` | `ReceiptPdfPngRendererTest` (compilado) | Executado JVM |
| FR-010…FR-016 (conteúdo, opções, privacidade) | `ReceiptContentBuilderTest`, `ReceiptTradeContentTest`, `ReceiptOptionsContentTest` | `ReceiptSaleFlowTest`, `ReceiptHistoryFlowTest` (compilados) | Executado JVM |
| FR-020…FR-029 (emissão, idempotência, revisão) | `ReceiptRepositoryTest`, `ReceiptPreferencesTest` | — | Executado JVM |
| FR-030…FR-039 (PDF/PNG, layout, impressão) | `ReceiptLayoutEngineTest`, `ReceiptDeliveryTest`, `ReceiptFileStoreTest` | `ReceiptPdfPngRendererTest` (compilado) | Executado JVM |
| FR-040…FR-049 (histórico/ação contextual) | `ReceiptHistoryActionTest`, `ReceiptOfferFlowTest`, `NegotiationViewModelAdCloseTest` | `ReceiptHistoryFlowTest`, `AdClosureHistoryReceiptTest` | Executado JVM e emulador (040-A) |
| FR-746a (ação no histórico de encerramento do anúncio) | `AdvertisementRepositoryImplTest`, `ReceiptHistoryActionTest` | `AdClosureHistoryReceiptTest`, `AdClosureReceiptFlowTest` | Executado JVM e emulador OK |
| FR-050…FR-059 (preferências/logotipo) | `ReceiptPreferencesTest`, `ReceiptOptionsViewModelTest`, `ReceiptErrorViewModelTest` | — | Executado JVM |
| FR-060…FR-069 (backup, preservação, controle de dados) | `ReceiptBackupTest`, `ReceiptPreservationTest`, `ReceiptMigrationTest` | — | Executado JVM |
| FR-070…FR-079 (falhas, recuperação, desempenho) | `ReceiptFailureHandlingTest`, `ReceiptPerformanceTest` | — | Executado JVM |

## Cenários CT-701…CT-732

| Cenário | Cobertura | Evidência |
|---|---|---|
| CT-701, CT-702 | oferta pós-conclusão, recusa e aceite | `ReceiptOfferFlowTest`, `ReceiptSaleFlowTest` (compilado) |
| CT-703, CT-704, CT-705, CT-706 | venda/troca e retorno à origem | `NegotiationViewModelAdCloseTest`, `ExemplarNegotiationAutoCloseTest` |
| CT-707, CT-708, CT-724, CT-725 | ação contextual por status/tipo | `ReceiptHistoryActionTest`, `ReceiptHistoryFlowTest`, `AdClosureHistoryReceiptTest`, `AdClosureReceiptFlowTest` (emulador OK) |
| CT-709, CT-716, CT-718 | falhas de foto/render/escrita e nova tentativa | `ReceiptFailureHandlingTest`, `ReceiptErrorViewModelTest` |
| CT-710, CT-711, CT-712, CT-728 | opções, privacidade e identidade | `ReceiptOptionsViewModelTest`, `ReceiptOptionsContentTest` |
| CT-713…CT-715, CT-717 | entrega (salvar/compartilhar/imprimir) | `ReceiptDeliveryTest` (JVM), `ReceiptPdfPngRendererTest` (compilado) |
| CT-719, CT-720, CT-721, CT-722 | preservação e legado | `ReceiptPreservationTest`, `ReceiptPreferencesTest` |
| CT-723, CT-726 | backup, limpeza e exclusão total | `ReceiptBackupTest`, `ReceiptFileStoreTest` |
| CT-727, CT-731 | troca sem recebido e valor informado | `ReceiptTradeContentTest` |
| CT-729, CT-730, CT-732 | offline/privacidade e destino negado | parcial JVM (`ReceiptDeliveryTest`); instrumentado pendente |

## Limitações

- Executados no emulador `hotwheels_test` (API 36): `ReceiptPdfPngRendererTest` (5),
  `ReceiptSaleFlowTest` + `ReceiptHistoryFlowTest` (5), e os testes de troca, entrega,
  opções, preferências, preservação, classes de janela, acessibilidade, offline/privacidade
  e regressão de negociação (17). Todos OK.
- Extensão 040-A (2026-12-30): `AdClosureHistoryReceiptTest` (3) e
  `AdClosureReceiptFlowTest` (1: venda por anúncio → exemplar `SOLD` fora do acervo ativo →
  Meus anúncios → histórico → Emitir → salvar PNG → voltar → Ver → reemitir revisão 2;
  anúncio, encerramento, exemplar e financeiro inalterados) OK; `AdClosureFlowTest` (5)
  OK após ajustar o fluxo à oferta pós-conclusão. JVM: `AdvertisementRepositoryImplTest` e
  `ReceiptHistoryActionTest` OK.
- Não verificado em aparelho: TalkBack manual, rotação/paisagem, fonte 200%, tema escuro
  visual e permissões Android 8–9.
- Mediçäo de tempo do `ReceiptPerformanceTest` é JVM, não aparelho de referência.

## Revisão visual (2026-12-30)

| Item | Teste/evidência | Status |
|---|---|---|
| Cabeçalho com logo oficial, slogan, bandeira e filete | Amostras `evidencias/revisao-visual/comprovante-venda.png` e `comprovante-troca.png`; `ReceiptPdfPngRendererTest` | Executado (emulador + inspeção visual) |
| Identidade só com campos preenchidos | `ReceiptLayoutEngineTest` (identidade só preenchida), `ReceiptContentBuilderTest` | Executado JVM |
| Data/horário, Nº do comprovante em linha única, sem UUID público | `ReceiptLayoutEngineTest` (UUID oculto, código em linha única), `ReceiptContentBuilderTest` (resumo acessível sem UUID) | Executado JVM |
| Revisão discreta (> 1) e ausência de «rev. 1» | `ReceiptLayoutEngineTest`, `ReceiptContentBuilderTest` | Executado JVM |
| Itens, campos opcionais e nomes longos | `ReceiptLayoutEngineTest`, `ReceiptTradeContentTest` | Executado JVM |
| Paginação 1/2/5/10/20 itens | `ReceiptLayoutEngineTest` | Executado JVM |
| Complemento da troca em destaque | `ReceiptTradeContentTest`, amostra visual de troca | Executado JVM + inspeção visual |
| Aviso de legado único | `ReceiptLayoutEngineTest`, amostra visual de troca | Executado JVM + inspeção visual |
| Exportação/preview/compartilhamento/impressão | `ReceiptSaleFlowTest`…`ReceiptOfflinePrivacyTest` (pacote `feature.receipts`, 20 testes), `ReceiptDeliveryTest`, `ReceiptOfferFlowTest` | Executado JVM e emulador |
| Regressão de negociação e preferências | `NegotiationRegressionTest`, `ReceiptPreferencesScreenTest` | Executado emulador |
