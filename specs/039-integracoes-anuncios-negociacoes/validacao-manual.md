# Validação do quickstart (T061) — SPEC 039

Data: 2026-12-28. Ambiente: emulador Android API 36 (`diecast_test`), build debug.

## Resultado por seção

| Seção | Resultado | Evidência |
|---|---|---|
| 1. Build e testes focados | OK | `:core:domain:test`, `:core:data:testDebugUnitTest`, `:core:ui:test`, `:app:testDebugUnitTest` verdes; androidTest compila |
| 2. Encerrar como Vendido | OK (automatizado) | `AdClosureFlowTest.encerrarComoVendidoConcluiVendaERetornaComMensagem` (emulador), `NegotiationViewModelAdCloseTest`, `AdvertisementRepositoryImplTest` |
| 3. Encerrar como Trocado | OK (automatizado) | `AdClosureFlowTest.lotePedeItemOwnedEAvisaEncerramentoIntegral` (inicia Trocado), `NegotiationViewModelAdCloseTest` (TRADED), `AdvertisementRepositoryImplTest`/`NegotiationRepositoryTest` |
| 4. Concluir venda/troca pela ficha | OK (automatizado) | `ExemplarAdAutoCloseFlowTest.vendaPelaNegociacaoEncerraOsDoisAnunciosAtivosDoExemplar` (emulador), `ExemplarNegotiationAutoCloseTest` |
| 5. Desisti de vender e Outro motivo | OK (automatizado) | `AdClosureFlowTest.desistiDeVenderRetiraSoOAnuncioEPermiteReativar`, `outroMotivoExigeDescricaoValida`, `AdsListViewModelTest` |
| 6. Lote | OK (automatizado) | `AdClosureFlowTest.lotePedeItemOwnedEAvisaEncerramentoIntegral`, `AdvertisementRepositoryImplTest` (lote/reativação/compartilhamento) |
| 7. Reativação, compartilhamento e legado | OK (automatizado) | `AdShareBlockedFlowTest` (emulador), `AdClosureFlowTest.anuncioLegadoMostraMotivoNaoInformadoEHistorico`, `AdEditorViewModelTest` |
| 8. Banco, legado, backup e restauração | OK (automatizado) | `MigrationTest` v6→v7, `AdvertisementClosureBackupTest`, `BackupIntegrityTest`, `DatabaseIntegrityTest` |
| 9. Acessibilidade, responsividade e ajuda | Parcial | `AdClosureAccessibilityTest` (alvos ≥ 48 dp, fonte 200%, compacta/média, erro inline) e `HelpContextualCoverageTest` verdes; leitura manual com TalkBack não executada |

## Observações

- `UniqueExemplarWarningTest` falhou uma vez por timeout/lentidão do emulador e passou ao repetir sozinho.
- `BackupIntegrityTest` foi atualizado para o schema v7 (versão atual do banco).
- `HelpContextualTest` e `HelpContextualReturnTest` foram atualizados para o estado vazio
  atual do Catálogo («Nenhuma miniatura ainda») e para o botão **Duplicados** sem rolagem
  (a tela não tem área rolável nesse ponto).
- Validação manual interativa com TalkBack e em aparelho físico permanece pendente.

- Testes antigos com textos desatualizados foram corrigidos: plural «exemplar(es)» →
  «exemplar» em `CadastroToquesTest`, `CatalogFlowTest`, `CatalogFlowExpandedTest` e
  `DemoRecordingTest`; `NavigationBarTest` passou a esperar «Resumo financeiro» na aba
  Financeiro vazia; resolução do cap. 21 nos testes de ajuda ajustada.
- As classes corrigidas foram reexecutadas no emulador API 36 e passaram:
  `AdClosureFlowTest` 5, `AdShareBlockedFlowTest` 2, `AdClosureAccessibilityTest` 4,
  `ExemplarAdAutoCloseFlowTest` 1, `BackupIntegrityTest`, `HelpContextualTest`,
  `HelpContextualReturnTest`, `HelpQuickHelpTest`, `CadastroToquesTest` 3,
  `CatalogFlowTest`, `CatalogFlowExpandedTest`, `DemoRecordingTest`, `NavigationBarTest`.
- A suíte `connectedDebugAndroidTest` completa (778 testes) não foi concluída nesta
  execução; a execução foi interrompida após 40 testes para priorizar as classes afetadas
  e as de regressão da SPEC 039.

## Tentativa da suíte instrumentada completa (2026-12-28, segunda execução)

- `:app:connectedDebugAndroidTest` completo: interrompido pelo crash do emulador aos
  178/778 testes (erro de buffer gráfico do `swiftshader` no teste com foto).
- Falhas observadas antes do crash (classes antigas, sem relação direta com a SPEC 039):
  `CatalogSearchFlowTest` (2, sem foco de janela no Espresso),
  `SettingsDiagnosticsSafTest` (2, mesmo motivo),
  `AddExemplarScreenTest.mostraApenasCamposDoExemplar` (botão fora da área visível),
  `CatalogRarityTest`/`CatalogRarityPerformanceTest` (nó «Salvar» não encontrado),
  `CreateCatalogEntryScreenTest.cadastroComComFotoChegaAoColecao` (crash do emulador).
- T059 permanece aberto até a suíte completa terminar sem falhas.

## Suíte completa final (2026-12-29)

- Unitários: `:core:domain:test`, `:core:data:test`, `:core:ui:test`, `:app:testDebugUnitTest` — **verdes** (exit 0).
- Instrumentados: `:app:connectedDebugAndroidTest` completo no emulador `diecast_test` (API 36) — **778 testes, 0 falhas, 0 erros, 0 ignorados** (1h07m).
- Correções de app feitas para eliminar regressões reais:
  - `VariantFormScreen.kt`: defaults de `VariantFormContent` sem `hiltViewModel`.
  - `HelpHistoryViewModel.kt`: leitura/posição/histórico gravados no escopo do app (`@ApplicationScope`), para não perder a escrita ao voltar do capítulo.
  - `DiagnosticsScreen.kt`: linha "Resultado" mostra o rótulo curto em vez da mensagem duplicada.
  - `SettingsScreen.kt`: cabeçalho de Ajustes centralizado com largura máxima de 720 dp.
- Testes antigos desatualizados ajustados sem afrouxar asserções (rolagem até botões, rótulos atuais, plural "exemplar faltante", capítulo 41, histórico de ajuda, largura da moldura nas verificações de exibição, 68 dp do cabeçalho de Coleções, benchmark com banco limpo via `freshInstallRule`, menu de ações com cinco rótulos em 360 dp).
- Pendências manuais: leitura com TalkBack e validação em aparelho físico.

## Atualização E4 — auditoria SPEC 039 (2026-12-29)

- Interface manual no AVD `diecast_test`: menus CLOSED/WITHDRAWN sem «Encerrar anúncio»; contador e erro acima de 200 caracteres; tema escuro; paisagem; fonte 200%; Financeiro com venda/trocas. Evidências em `auditoria/evidencias-etapa3/e4-*.png` e `auditoria/EVIDENCIAS.md` §19.
- Verificação manual pós-correções: aviso de negociação ativa de tipo divergente, erro inline de valor vazio na venda e diálogo preservado após rotação. Evidências `auditoria/evidencias-etapa3/e5-fix-*.png` e `auditoria/EVIDENCIAS.md` §20.
- Suíte unitária completa reexecutada após as correções: verde (`auditoria/PROGRESSO.md`; `.tools/final-unit.log`).
- Definição registrada (P-011): «lançamento financeiro» da venda/troca = negociação `CLOSED` derivada em `FinanceDao.observeDisposals`; a tabela `movement` é de localização (FR-091).
- Pendências manuais: leitura com TalkBack, contraste medido, dobra e aparelho físico.
