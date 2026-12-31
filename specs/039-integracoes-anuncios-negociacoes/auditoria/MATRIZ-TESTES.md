# Matriz de testes — SPEC 039 (auditoria)

Etapa 1 (análise estática e planejamento). Data: 2026-12-29. Base: código em `main` (commit `fd7446e`, alterações locais não commitadas).

Coluna **Etapa**: etapa planejada de execução/validação — E2 = testes unitários/dados/ViewModel; E3 = testes instrumentados (emulador/UI); E4 = validação manual, acessibilidade, regressão final e evidências.
Coluna **Status** (análise estática em E1): Coberto (teste existente identificado), Parcial (parte coberta ou cobertura indireta), Ausente (sem teste/evidência localizada), Divergente (implementação difere do contrato), Manual pendente.

## A. Diálogo Encerrar anúncio e seleção de motivo (FR-601, FR-602, FR-606, FR-607, FR-608, FR-635–FR-638)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-001 | FR-601 | Menu de anúncio AVAILABLE oferece Encerrar anúncio | Anúncio individual AVAILABLE | Abrir Meus anúncios e menu ⋮ | Item «Encerrar anúncio» visível | E3 | Coberto (`AdClosureFlowTest`) |
| T039-002 | FR-601 | Menu de anúncio RESERVED oferece Encerrar anúncio | Anúncio RESERVED | Abrir menu ⋮ | Item «Encerrar anúncio» visível | E3 | Parcial (código ativo; sem teste direto) |
| T039-003 | FR-601 | Anúncio CLOSED não oferece Encerrar anúncio | Anúncio CLOSED | Abrir menu ⋮ | Sem «Encerrar anúncio» | E3 | Parcial (código; sem teste negativo direto) |
| T039-004 | FR-601 | Anúncio WITHDRAWN não oferece Encerrar anúncio | Anúncio WITHDRAWN | Abrir menu ⋮ | Sem «Encerrar anúncio» | E3 | Parcial (código; sem teste negativo direto) |
| T039-005 | FR-601 | Ações antigas removeram-se da interface | Anúncio ativo/encerrado | Abrir cartão e menu ⋮ | «Negociação concluída» e «Retirar» ausentes | E3 | Parcial (UI remove; ViewModel mantém `confirmClosed` e teste do caminho antigo) |
| T039-006 | FR-602 | Diálogo mostra 4 motivos e ações | Anúncio ativo | Abrir Encerrar anúncio | Vendido, Trocado, Desisti de vender, Outro motivo, Cancelar, Continuar | E3 | Coberto (`AdClosureFlowTest`, `AdClosureAccessibilityTest`) |
| T039-007 | FR-602 | Continuar desabilitado sem seleção | Diálogo aberto | Observar botão Continuar | Botão desabilitado | E3 | Parcial (código `enabled = selected != null`) |
| T039-008 | FR-602/607 | Cancelar no passo de motivo não grava | Diálogo aberto | Tocar Cancelar | Diálogo fecha; anúncio, exemplar, negociação e financeiro inalterados | E3 | Parcial (código; sem teste instrumentado direto) |
| T039-009 | FR-636 | Voltar do dispositivo/toque fora equivale a cancelar | Diálogo aberto | Pressionar Voltar | Fecha sem gravar | E3 | Parcial (BackHandler nos diálogos; sem teste) |
| T039-010 | FR-607 | Cancelar confirmação de Vendido/Trocado não navega nem grava | Motivo selecionado, passo 1 | Tocar Cancelar | Fecha; nada gravado/navegado | E3 | Parcial (sem teste dedicado) |
| T039-011 | FR-607 | Cancelar passo de Outro motivo descarta texto | Outro motivo no passo 1 | Digitar e Cancelar | Fecha; nenhum anúncio alterado | E3 | Parcial (sem teste dedicado) |
| T039-012 | FR-608 | Confirmação de Vendido informa consequência | Vendido selecionado | Continuar | Texto: exemplar sai do acervo e anúncios ativos serão encerrados | E3 | Coberto (`AdClosureAccessibilityTest`, `AdClosureFlowTest`) |
| T039-013 | FR-608 | Confirmação de Trocado informa consequência | Trocado selecionado | Continuar | Texto de consequência de troca | E3 | Parcial |
| T039-014 | FR-608 | Confirmação de Desisti informa que só o anúncio encerra | Desisti selecionado | Continuar | Texto: só este anúncio; exemplar fica no acervo | E3 | Parcial |
| T039-015 | FR-606/608 | Outro motivo exige descrição e informa consequência | Outro motivo selecionado | Abrir passo 1 | Campo obrigatório e texto de consequência | E3 | Coberto (`AdClosureFlowTest.outroMotivoExigeDescricaoValida`) |
| T039-016 | FR-606 | Descrição vazia/espacos bloqueia com erro inline | Outro motivo, descrição vazia | Confirmar | Erro «Informe a descrição do motivo.»; nada gravado | E3 | Coberto (`AdClosureFlowTest`, `AdClosureAccessibilityTest`) |
| T039-017 | FR-606 | Descrição acima de 200 caracteres bloqueia | Outro motivo, 201 caracteres | Confirmar | Erro de limite; nada gravado | E3 | Parcial (validação testada em dados/VM; fluxo UI sem teste) |
| T039-018 | FR-606 | Contador aparece no limite | Outro motivo, 200 caracteres | Observar campo | Contador 200/200 | E3 | Parcial (contador em `AdClosureDialogs`; sem teste localizado) |
| T039-019 | FR-606 | Descrição com espaços é normalizada | Outro motivo, «  x  » | Confirmar | Descrição gravada como «x» | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-020 | FR-635 | Textos do diálogo em pt-BR | Diálogo aberto | Ler textos | Textos pt-BR claros | E4 | Manual pendente |
| T039-021 | FR-638 | Opções são seleção única com papel RadioButton e alvo ≥ 48 dp | Diálogo aberto | Inspecionar semântica/tamanho | Semântica de seleção e alvos ≥ 48 dp | E3 | Parcial (alvos testados; TalkBack manual pendente) |
| T039-022 | FR-638 | Fonte do sistema 200% sem corte, com rolagem | Fonte 200% | Abrir diálogo e passo Outro motivo | Conteúdo rola; ações alcançáveis | E3 | Coberto (`AdClosureAccessibilityTest.outroMotivoMostraErroInlineEConteudoRolaEmFonteGrande`) |
| T039-023 | FR-637 | Classes compacta, média e expandida | 360 dp, média e ≥ 840 dp | Abrir diálogo | Sem corte ou sobreposição | E3 | Parcial (`AdClosureAccessibilityTest` média/expandida; compacta parcial) |
| T039-024 | FR-637/638 | Paisagem, dobra, tema claro/escuro | Paisagem/tema claro e escuro | Abrir diálogo | Legível, sem corte; estado não depende de cor | E4 | Manual pendente |

## B. Encerrar como Vendido pelo anúncio (FR-603, FR-609, FR-630–FR-634, SC-601)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-025 | FR-603 | Confirmar Vendido abre negociação em modo venda | Anúncio ativo | Motivo Vendido → Continuar → Confirmar | Tela de negociação com contexto «Encerrar anúncio como vendido» | E3 | Coberto (`AdClosureFlowTest.encerrarComoVendido...`) |
| T039-026 | FR-603 | Pré-seleção de SALE com closeReason=SOLD | Rota com adId e closeReason SOLD | Abrir tela | Tipo SALE pré-selecionado | E2 | Coberto (`NegotiationViewModelAdCloseTest`) |
| T039-027 | FR-603/634 | Venda registra exatamente 1 negociação concluída e 1 evento | Anúncio ativo | Concluir venda com valor válido | 1 negociação CLOSED, 1 evento | E2 | Coberto (`NegotiationRepositoryTest`, `AdClosureFlowTest`) |
| T039-028 | SC-601 | Venda gera 1 movimentação financeira | Anúncio ativo | Concluir venda | 1 lançamento financeiro existente | E2 | Parcial em E2 — definição confirmada: «lançamento financeiro» = negociação CLOSED em `observeDisposals` (`FinanceDao`), não há tabela financeira própria; `FinanceRepositoryTest` cobre venda concluída com valor e `NegotiationRepositoryTest` cobre 1 negociação CLOSED, mas não há assert de `observeDisposals` no fluxo iniciado pelo anúncio (P-011) |
| T039-029 | FR-603 | Exemplar negociado vira SOLD | Anúncio ativo | Concluir venda | Exemplar SOLD e auditado | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-030 | FR-603 | Anúncio selecionado fica CLOSED com motivo SOLD, data e vínculo | Anúncio ativo | Concluir venda | Campos de encerramento corretos e linha em `advertisement_closure` | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-031 | FR-603 | Todos os anúncios ativos do exemplar fecham | Individual + lote + RESERVED | Concluir venda | Todos CLOSED com SOLD | E2 | Coberto (`NegotiationRepositoryTest.venda concluida encerra todos...`) |
| T039-032 | FR-610 | Anúncios de outros exemplares intactos | Anúncio de outro exemplar ativo | Concluir venda | Outro anúncio inalterado | E2 | Coberto (`ExemplarAdAutoCloseTest`) |
| T039-033 | FR-611 | Anúncio já encerrado não é reescrito | Anúncio WITHDRAWN com motivo anterior | Concluir venda | Motivo e histórico anteriores preservados | E2 | Coberto (`NegotiationRepositoryTest.conclusao preserva anuncio ja encerrado...`) |
| T039-034 | FR-609 | Negociação ativa existente é reaproveitada | Exemplar com negociação OPEN/RESERVED | Encerrar anúncio → Vendido | Abre a negociação existente; não cria segunda | E2/E3 | Coberto (`NegotiationViewModelAdCloseTest.com negociacao ativa...`) |
| T039-035 | FR-609 | Negociação ativa de tipo divergente do motivo | Negociação ativa TRADE; motivo SOLD | Concluir | Esperado: bloquear ou avisar a divergência; motivo/mensagem coerentes | E2 | Divergente confirmado em E2 (`NegotiationViewModel.preselectType` retorna se há ativa; sem teste que valide tipo ativo x closeReason; P-002) |
| T039-036 | FR-603 | Valor vazio ou inválido bloqueia sem alterar dados | Anúncio ativo, valor vazio | Concluir venda | Mensagem pt-BR; nenhum registro criado | E3 | Parcial (regra coberta em dados/VM; fluxo UI sem caso) |
| T039-037 | FR-603 | Venda de lote pelo anúncio encerra o lote inteiro | Lote ativo | Concluir venda de um item | Lote CLOSED; demais exemplares OWNED | E2/E3 | Parcial (dados cobertos; fluxo instrumentado sem conclusão) |
| T039-038 | FR-630 | Falha no meio da venda causa rollback integral | Trigger que aborta insert de histórico | Concluir venda | Nada parcial: negociação, exemplar e anúncios inalterados | E2 | Coberto (`NegotiationRepositoryTest.falha no encerramento automatico desfaz...`) |
| T039-039 | FR-631 | Cliques repetidos em Concluir não duplicam | Operação em andamento | Tocar Concluir várias vezes | 1 negociação, 1 evento, 1 financeiro, 1 registro | E2/E3 | Parcial (testes de dados/VM; UI sem teste de duplo toque na conclusão) |
| T039-040 | FR-631 | Segunda conclusão após fechada é recusada | Negociação já fechada | Chamar closeSale de novo | Erro; nenhum registro novo | E2 | Coberto (`NegotiationRepositoryTest.conclusao recusa estado ja fechado...`) |
| T039-041 | FR-603 | Sucesso retorna a Meus anúncios com mensagem | Modo anúncio | Concluir venda | Retorno à lista com «Anúncio encerrado como vendido.» | E3 | Coberto (`AdClosureFlowTest`, `NegotiationViewModelAdCloseTest`) |
| T039-042 | FR-607/636 | Cancelar/Voltar na negociação em modo anúncio não grava | Modo anúncio | Voltar sem concluir | Retorno a Meus anúncios sem mensagem; dados inalterados | E2/E3 | Parcial (VM coberto; UI sem teste direto) |
| T039-043 | FR-612 | Conclusão pela ficha não força retorno a Meus anúncios | Origem ficha/Duplicados | Concluir venda | Permanece o comportamento atual; anúncios fechados | E2 | Coberto (`ExemplarNegotiationAutoCloseTest`) |
| T039-044 | FR-635 | Falha de domínio na venda mostra erro pt-BR | Erro simulado | Concluir | Mensagem acionável; estado preservado | E2/E3 | Parcial |
| T039-045 | NFR-608 | Cartão de Meus anúncios reflete o encerramento | Modo anúncio | Concluir e voltar | Cartão mostra Encerrado, motivo e data | E3 | Coberto (`AdClosureFlowTest`) |
| T039-046 | FR-631 | Recriação de tela durante conclusão não duplica | Atividade recriada | Recriar | Nenhum registro duplicado | E2 | Parcial (coberto na integração inversa; modo anúncio sem teste) |
| T039-047 | FR-603 | Anúncio RESERVED aceito no encerramento por venda | Anúncio RESERVED | Concluir venda | Anúncio CLOSED com SOLD | E2 | Coberto (consulta de ativos inclui RESERVED; testes de dados) |
| T039-048 | FR-634 | Resultado igual ao fechamento iniciado pela ficha | Anúncio ativo, sem adId de origem | Concluir pela ficha | Mesmo resultado da origem anúncio | E2 | Coberto (`ExemplarAdAutoCloseTest`, `NegotiationRepositoryTest`) |

## C. Encerrar como Trocado pelo anúncio (FR-604, FR-609, SC-601)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-049 | FR-604 | Confirmar Trocado abre negociação em modo troca | Anúncio ativo | Trocado → Continuar → Confirmar | Tela de negociação com contexto «Encerrar anúncio como trocado» | E3 | Coberto (`AdClosureFlowTest.lotePedeItem...`, `NegotiationViewModelAdCloseTest`) |
| T039-050 | FR-604 | Pré-seleção de TRADE com closeReason=TRADED | Rota com closeReason TRADED | Abrir tela | Tipo TRADE pré-selecionado | E2 | Coberto (`NegotiationViewModelAdCloseTest`) |
| T039-051 | FR-604 | Troca sem exemplar recebido conclui | Anúncio ativo | Concluir troca sem recebido | Exemplar TRADED; anúncios CLOSED com TRADED | E2 | Coberto (`NegotiationRepositoryTest.troca concluida encerra anuncios...`) |
| T039-052 | FR-604 | Troca com exemplar recebido válido | Recebido OWNED diferente | Concluir troca | Vínculo preservado; recebido permanece OWNED | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-053 | FR-604 | Exemplar recebido inválido é recusado | Recebido SOLD ou o próprio negociado | Concluir troca | Erro pt-BR; nada gravado | E2 | Coberto (`NegotiationRepositoryTest.troca recusa receber o proprio...`) |
| T039-054 | FR-604 | Troca não gera movimentação financeira | Anúncio ativo | Concluir troca | Nenhum lançamento financeiro novo | E2 | Coberto em E2 — por FR-087 a troca gera item em `observeDisposals` com `amount` nulo (sem valor); `FinanceRepositoryTest` verifica amount nulo e `ExemplarAdAutoCloseTest` não cria valor financeiro (P-011) |
| T039-055 | FR-604 | Troca encerra todos os anúncios ativos com TRADED, data e vínculo | Individual + lote ativos | Concluir troca | Todos CLOSED com TRADED e vínculo | E2 | Coberto (`NegotiationRepositoryTest`, `ExemplarAdAutoCloseTest`) |
| T039-056 | FR-604 | Troca preserva anúncio já encerrado | Anúncio WITHDRAWN anterior | Concluir troca | Histórico anterior intacto | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-057 | FR-604 | Troca em lote encerra o lote inteiro sem retirar os demais | Lote ativo com 2+ itens | Concluir troca de um item | Lote CLOSED; demais OWNED | E2 | Coberto (dados) |
| T039-058 | FR-604 | Fluxo instrumentado de troca completa (sem e com recebido) | Anúncio ativo | Trocado → confirmar → concluir | Retorno a Meus anúncios com «Anúncio encerrado como trocado.» | E3 | Ausente (T026 marcado [x], mas não há caso de conclusão de troca em `AdClosureFlowTest`; ver EVIDENCIAS) |
| T039-059 | FR-604 | Fluxo instrumentado de recebido inválido na UI | Tela de negociação modo troca | Informar recebido inválido | Erro pt-BR; nada gravado | E3 | Ausente |
| T039-060 | FR-609 | Negociação ativa existente reaproveitada no modo troca | Negociação ativa | Encerrar → Trocado | Abre a ativa; não cria segunda | E2 | Coberto (`NegotiationViewModelAdCloseTest`) |
| T039-061 | FR-604 | Sucesso com closeReason TRADED sinaliza retorno | Modo anúncio | Concluir troca | Retorno a Meus anúncios com mensagem de troca | E2 | Coberto (`NegotiationViewModelAdCloseTest`) |
| T039-062 | FR-630 | Falha no meio da troca causa rollback | Falha injetada | Concluir troca | Nada parcial | E2 | Parcial (rollback testado na venda; mesmo hook na troca) |
| T039-063 | FR-604 | Estado do exemplar recebido após troca não é alterado | Recebido OWNED | Concluir troca | Recebido continua OWNED | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-064 | FR-604 | Disponibilidade dos exemplares não muda pelo encerramento automático | Ofertas SALE/TRADE/BOTH | Concluir troca | `duplicate_offer` inalterada | E2 | Coberto (`ExemplarAdAutoCloseTest`) |
| T039-065 | FR-604 | Recusa de segunda negociação ativa em modo troca | Negociação ativa existente | Tentar abrir nova | Bloqueio sem tocar no exemplar | E2 | Coberto (`NegotiationRepositoryTest.segunda negociacao ativa...`) |
| T039-066 | FR-604/638 | Aviso de troca e ações acessíveis | Modo troca | Inspecionar tela | Rótulos claros e ações ≥ 48 dp | E3 | Parcial |

## D. Integração inversa (exemplar → anúncios) (FR-610, FR-611, FR-612, FR-632)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-067 | FR-610 | Venda pela ficha fecha individual e lote do exemplar | Anúncios ativos do mesmo exemplar | Concluir venda pela ficha | Ambos CLOSED com SOLD, data e vínculo | E2 | Coberto (`ExemplarAdAutoCloseTest`) |
| T039-068 | FR-610 | Troca pela ficha fecha anúncios com TRADED | Anúncios ativos | Concluir troca pela ficha | Anúncios CLOSED com TRADED | E2 | Coberto (`ExemplarAdAutoCloseTest`) |
| T039-069 | FR-610 | Anúncio de outro exemplar não muda | Outro anúncio ativo | Concluir pela ficha | Intacto | E2 | Coberto (`ExemplarAdAutoCloseTest`, `ExemplarAdAutoCloseFlowTest`) |
| T039-070 | FR-610 | Nenhum anúncio ativo residual após conclusão | Anúncios AVAILABLE e RESERVED | Concluir venda/troca | Zero anúncios ativos do exemplar negociado | E2 | Coberto (`ExemplarAdAutoCloseTest`) |
| T039-071 | FR-611 | Anúncios já encerrados preservam motivo e histórico | CLOSED/WITHDRAWN anteriores | Concluir pela ficha | Motivos anteriores e histórico intactos | E2 | Coberto (`ExemplarAdAutoCloseTest`) |
| T039-072 | FR-610 | Conclusão associada a negociação ativa em RESERVED | Negociação RESERVED | Concluir | Anúncios ativos fechados | E2 | Parcial |
| T039-073 | FR-612 | Mesmo resultado pela ficha e pelo anúncio | Dois cenários equivalentes | Comparar estados finais | Negociação, evento, exemplar e anúncio idênticos | E2 | Coberto (`ExemplarAdAutoCloseTest` + `NegotiationRepositoryTest`) |
| T039-074 | FR-610 | Fluxo instrumentado pela ficha (venda) | Dois anúncios ativos | Negociar → Venda na ficha | Lista e histórico atualizados sem abrir Meus anúncios | E3 | Coberto (`ExemplarAdAutoCloseFlowTest`) |
| T039-075 | FR-610 | Fluxo instrumentado pela ficha (troca) | Dois anúncios ativos | Negociar → Troca na ficha | Anúncios fechados com TRADED | E3 | Ausente (T031 pedia venda e troca; só venda coberta) |
| T039-076 | FR-610 | Conclusão iniciada em Duplicados | Negociação aberta por Duplicados | Concluir | Anúncios ativos fechados | E2 | Parcial (mesmo repositório; sem teste específico de Duplicados) |
| T039-077 | FR-612 | Cancelaamento não fecha anúncios | Anúncio ativo | Cancelar negociação | Anúncio ativo; disponibilidade inalterada | E2 | Coberto (`ExemplarAdAutoCloseTest`, `NegotiationRepositoryTest`) |
| T039-078 | FR-631 | Recriar a tela não duplica encerramento | Conclusão já feita | Recriar tela de negociação | Nenhum segundo registro | E2 | Coberto (`ExemplarNegotiationAutoCloseTest`) |
| T039-079 | FR-612 | Conclusão sem adId não força retorno a Meus anúncios | Origem ficha | Concluir | Mensagem local; sem retorno forçado | E2 | Coberto (`ExemplarNegotiationAutoCloseTest`) |
| T039-080 | FR-610/NFR-608 | Venda pela ficha com exemplar de oferta UNAVAILABLE | Oferta UNAVAILABLE | Concluir | Anúncio fecha; disponibilidade inalterada | E2 | Coberto (`ExemplarAdAutoCloseTest`) |

## E. Desisti de vender e Outro motivo (FR-605, FR-606, FR-607, SC-603)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-081 | FR-605 | Desisti de vender retira só o anúncio | Anúncio ativo | Desisti → confirmar | Anúncio WITHDRAWN com GAVE_UP e data; exemplar e oferta iguais | E2/E3 | Coberto (`AdvertisementRepositoryImplTest`, `AdClosureFlowTest`) |
| T039-082 | FR-605 | Desisti não cria negociação, evento ou financeiro | Anúncio ativo | Desisti → confirmar | Zero registros novos; outros anúncios do exemplar intactos | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-083 | FR-605 | Desisti não altera outros anúncios do mesmo exemplar | Dois anúncios do mesmo exemplar | Desisti de um | Outro anúncio continua AVAILABLE | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-084 | FR-605 | Reativação permitida após Desisti | Anúncio WITHDRAWN, exemplar OWNED | Reativar | Anúncio AVAILABLE | E3 | Coberto (`AdClosureFlowTest.desistiDeVender...`) |
| T039-085 | FR-606 | Outro motivo grava descrição, motivo e data | Anúncio ativo | Outro motivo com descrição válida | WITHDRAWN com OTHER, descrição e data | E2/E3 | Coberto (`AdvertisementRepositoryImplTest`, `AdClosureFlowTest`) |
| T039-086 | FR-606 | Outro motivo sem descrição é recusado | Anúncio ativo | closeAd OTHER sem descrição | Erro de validação pt-BR; nada gravado | E2 | Coberto (`AdvertisementRepositoryImplTest.closeAd valida descricao...`) |
| T039-087 | FR-606 | Outro motivo com descrição > 200 é recusado | Anúncio ativo | closeAd OTHER com 201 caracteres | Erro; nada gravado | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-088 | FR-606 | Limite exato de 200 caracteres é aceito | Anúncio ativo | closeAd OTHER com 200 caracteres | Encerramento aceito | E2 | Coberto em E2 (`AdvertisementRepositoryImplTest.closeAd valida descricao e recusa sold traded`) |
| T039-089 | FR-606 | Desisti com descrição informada | Anúncio ativo | closeAd GAVE_UP com texto | Esperado: descrição nula (contrato) ou regra da spec; ver P-003 | E2 | Divergente (implementação grava descrição em GAVE_UP; ver PROBLEMAS P-003) |
| T039-090 | FR-605/606 | Outro motivo não altera exemplar, oferta, negociação ou financeiro | Anúncio ativo | Outro motivo com descrição | Tudo inalterado exceto o anúncio | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-091 | FR-605/606 | Desisti/Outro em anúncio de lote retira só o anúncio | Lote ativo | Desisti ou Outro | Lote WITHDRAWN; todos os exemplares OWNED | E2 | Parcial em E2 — `closeAd` não trata lote; testes de `closeAd` usam anúncio individual |
| T039-092 | FR-607 | Cancelar Desisti/Outro não grava | Diálogo de confirmação | Cancelar | Nada alterado | E3 | Parcial |
| T039-093 | FR-605 | Desisti em anúncio RESERVED | Anúncio RESERVED | Desisti → confirmar | WITHDRAWN com GAVE_UP | E2 | Parcial |
| T039-094 | FR-631 | Toques repetidos em Desisti/Outro | Botão confirmar | Dois toques rápidos | Um único encerramento e um histórico | E2/E3 | Coberto (`AdsListViewModelTest.toques repetidos em encerrar gravam uma vez`) |
| T039-095 | FR-607 | Erro de domínio exibido sem alterar estado | Erro simulado | Confirmar | Mensagem pt-BR; anúncio inalterado | E2 | Parcial |
| T039-096 | FR-630 | Falha no meio do closeAd faz rollback | Falha injetada (ex.: insert de histórico) | closeAd | Nada parcial | E2 | Ausente em E2 — nenhum teste injeta falha em `closeAd` (P-012) |

## F. Anúncio de lote (FR-613 a FR-616, FR-603/604/605/606, SC-611)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-097 | FR-614 | Iniciar Vendido/Trocado em lote abre seletor | Lote ativo com 2 OWNED | Encerrar → Vendido/Trocado → confirmação | Diálogo «Qual exemplar será negociado?» | E3 | Coberto (`AdClosureFlowTest.lotePedeItem...`) |
| T039-098 | FR-614 | Aviso obrigatório de encerramento integral | Seletor de lote aberto | Observar texto | Aviso: lote inteiro encerrado, demais no acervo | E3 | Coberto (`AdClosureFlowTest`, `AdClosureAccessibilityTest`) |
| T039-099 | FR-614 | Itens fora do acervo não são selecionáveis | Lote com exemplar SOLD | Abrir seletor | Item indicado e desabilitado | E3 | Coberto (`AdClosureAccessibilityTest.loteLista...`, `AdvertisementRepositoryImplTest`) |
| T039-100 | FR-614 | Somente itens OWNED são selecionáveis | Lote misto | Abrir seletor | Apenas OWNED selecionáveis | E2/E3 | Coberto (`AdvertisementRepositoryImplTest.closureTargets`, `AdClosureAccessibilityTest`) |
| T039-101 | FR-615 | Lote sem item OWNED é bloqueado | Todos os itens fora do acervo | Abrir Encerrar → Vendido/Trocado | Mensagem pt-BR; não permite continuar | E2/E3 | Parcial (repositório e VM cobertos; UI mostra estado vazio; sem teste instrumentado direto) |
| T039-102 | FR-614 | Cancelar no seletor não altera nada | Seletor aberto | Cancelar/Voltar | Lote e exemplares inalterados | E3 | Parcial |
| T039-103 | FR-613 | Venda de item de lote encerra o anúncio inteiro | Lote ativo | Concluir venda de um item | Anúncio CLOSED com SOLD, data e vínculo | E2 | Coberto (`NegotiationRepositoryTest.venda de item de lote...`) |
| T039-104 | FR-613 | Demais exemplares do lote permanecem OWNED sem registros | Lote com 2+ itens | Vender um item | Outro exemplar OWNED; sem negociação/financeiro/evento | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-105 | FR-613 | Composição do lote preservada | Lote encerrado | Consultar anúncio e itens | `advertisement_item` inalterado | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-106 | FR-613 | Troca de item de lote encerra o anúncio inteiro | Lote ativo | Concluir troca de um item | Anúncio CLOSED com TRADED; demais OWNED | E2 | Coberto (dados) |
| T039-107 | FR-613 | Lote com 1 item restante OWNED pode ser negociado | Lote com 1 OWNED e 1 SOLD | Concluir venda/troca | Lote CLOSED; apenas o negociado muda | E2 | Parcial em E2 — sem teste específico de lote 1 OWNED + 1 SOLD na conclusão |
| T039-108 | FR-613 | Anúncio individual do mesmo exemplar também fecha | Individual + lote do mesmo exemplar | Concluir venda de item do lote | Ambos CLOSED | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-109 | FR-616 | Reativação do lote bloqueada com item fora do acervo | Lote CLOSED com item SOLD | Reativar | Bloqueio com mensagem pt-BR | E2/E3 | Ausente em E2 — regra cobre todos os itens, mas não há teste de reativação de lote |
| T039-110 | FR-620 | Compartilhamento do lote bloqueado após encerramento | Lote CLOSED | Compartilhar | Bloqueio sem abrir seletor | E2/E3 | Parcial |
| T039-111 | FR-614 | Escolher item navega com adId, exemplar e motivo | Seletor aberto | Tocar item OWNED | Tela de negociação no modo correto | E3 | Coberto (`AdClosureFlowTest.lotePedeItem...`) |
| T039-112 | FR-613 | Fluxo instrumentado completo de lote (venda e troca) | Lote ativo | Selecionar item → concluir | Lote encerrado; outro exemplar conservado | E3 | Ausente (T041 marcado [x]; teste só chega à tela de negociação) |
| T039-113 | FR-613 | Lote com item não-OWNED não seleciona na UI | Lote misto | Abrir seletor | Item fora do acervo desabilitado | E3 | Coberto (`AdClosureAccessibilityTest`) |
| T039-114 | FR-608 | Confirmação de lote antes de selecionar item | Lote ativo | Motivo → confirmação → seletor | Avisos apresentados antes da conclusão | E3 | Parcial (confirmação antes do seletor; aviso integral dentro do seletor) |

## G. Reativação (FR-617, FR-618, FR-619, SC-606)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-115 | FR-617 | Reativar anúncio WITHDRAWN com exemplar OWNED | Anúncio WITHDRAWN | Reativar | Anúncio AVAILABLE | E2/E3 | Coberto (`AdvertisementRepositoryImplTest`, `AdClosureFlowTest`) |
| T039-116 | FR-617 | Reativar anúncio CLOSED legado com exemplar OWNED | Anúncio CLOSED sem motivo, exemplar OWNED | Reativar | Permitido; depois compartilha | E2 | Coberto (`AdvertisementRepositoryImplTest.anuncio legado encerrado...`) |
| T039-117 | FR-618 | Reativar bloqueado com exemplar SOLD | Anúncio encerrado, exemplar SOLD | Reativar | Erro pt-BR; anúncio inalterado | E2 | Coberto (`AdvertisementRepositoryImplTest.reativacao valida exemplares...`) |
| T039-118 | FR-618 | Reativar bloqueado com exemplar TRADED | Exemplar TRADED | Reativar | Bloqueio pt-BR | E2 | Parcial em E2 — regra de domínio exige OWNED; repositório testado só com SOLD |
| T039-119 | FR-618 | Reativar bloqueado com exemplar ARCHIVED | Exemplar ARCHIVED | Reativar | Bloqueio pt-BR | E2 | Parcial em E2 — regra de domínio exige OWNED; repositório testado só com SOLD |
| T039-120 | FR-618 | Reativar bloqueado com exemplar ausente | Item aponta exemplar inexistente | Reativar | Bloqueio MISSING pt-BR | E2 | Parcial em E2 — regra `canReactivate` cobre MISSING; reativação com exemplar ausente não testada no repositório |
| T039-121 | FR-618 | Mensagem identifica o exemplar ofensor | Exemplar fora do acervo | Reativar | Mensagem cita código/modelo ou impede claramente | E2/E3 | Parcial (mensagem do repositório cita código; UI mostra texto genérico; ver P-007) |
| T039-122 | FR-617 | Reativação limpa os 4 campos de encerramento | Anúncio encerrado com motivo/data/vínculo | Reativar | Campos nulos; status AVAILABLE | E2 | Coberto (`AdvertisementRepositoryImplTest.reativacao valida exemplares...`) |
| T039-123 | FR-626 | Reativar preserva histórico append-only | Anúncio com 1 encerramento | Reativar | Linha de histórico mantida | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-124 | FR-619 | Regra na camada de domínio e persistência | Anúncio encerrado | Chamar updateStatus direto | Validação ocorre no repositório, não só na UI | E2 | Coberto (`AdvertisementClosureRulesTest`, `AdvertisementRepositoryImplTest`) |
| T039-125 | FR-616 | Lote com qualquer item fora do acervo não reativa | Lote CLOSED com 1 SOLD | Reativar | Bloqueio mesmo com outros OWNED | E2 | Ausente em E2 — sem teste de reativação de lote |
| T039-126 | FR-618 | Estado real no momento da operação | Estado em memória desatualizado | Reativar | Decisão pelo estado do banco | E2 | Coberto (validação no repositório) |
| T039-127 | FR-617 | Reservar/marcar disponível continuam funcionando | Anúncio AVAILABLE/RESERVED | Reservar e marcar disponível | Transições inalteradas | E2 | Coberto (`AdvertisementRepositoryImplTest.mudar estado...`) |
| T039-128 | FR-618 | Bloqueio na UI de reativar mostra impedimento | Anúncio com exemplar fora do acervo | Tocar Reativar | Mensagem pt-BR; não altera | E2 | Coberto (`AdsListViewModelTest.reativar bloqueado...`) |
| T039-129 | FR-618 | Reativar com row_version divergente | Versão esperada desatualizada | Reativar | StaleWrite; sem alteração | E2 | Parcial em E2 — StaleWrite testado em `closeAd`; reativação não testada |
| T039-130 | FR-630 | Falha no meio da reativação não limpa campos parcialmente | Falha injetada | Reativar | Rollback integral | E2 | Ausente em E2 — sem teste de falha injetada na reativação (P-012) |

## H. Compartilhamento (FR-620 a FR-623, SC-607)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-131 | FR-620 | Compartilhar anúncio ativo com todos OWNED | AVAILABLE/RESERVED, OWNED | Compartilhar | Seletor abre | E2 | Coberto (`AdvertisementRepositoryImplTest.validateShare...`) |
| T039-132 | FR-620 | Bloquear anúncio CLOSED | Anúncio CLOSED | Compartilhar | Bloqueio sem abrir seletor | E2/E3 | Coberto (`AdShareBlockedFlowTest.anuncioEncerrado...`, `AdEditorViewModelTest`) |
| T039-133 | FR-620 | Bloquear anúncio WITHDRAWN | Anúncio WITHDRAWN | Compartilhar | Bloqueio com texto de retirado | E2/E3 | Coberto (`AdsListViewModelTest.retirado nao compartilha...`, `AdEditorViewModelTest`) |
| T039-134 | FR-620 | Bloquear anúncio ativo com exemplar SOLD/TRADED/ARCHIVED | Exemplar fora do acervo | Compartilhar | Bloqueio pt-BR; sem seletor | E2/E3 | Coberto (`AdShareBlockedFlowTest.anuncioAtivoComExemplarForaDoAcervo...`, `AdvertisementRepositoryImplTest`) |
| T039-135 | FR-620 | Bloquear anúncio com exemplar ausente | Item sem exemplar | Compartilhar | Bloqueio MISSING | E2 | Coberto (`AdvertisementRepositoryImplTest.validateShare...`) |
| T039-136 | FR-620 | Bloquear lote com um item fora do acervo | Lote misto | Compartilhar | Bloqueio | E2 | Parcial |
| T039-137 | FR-621 | Meus anúncios revalida ao compartilhar | Anúncio ativo | Compartilhar | `validateShare` antes de renderizar | E2 | Coberto (`AdsListViewModelTest.compartilhar valida exemplares...`) |
| T039-138 | FR-621 | Editor (etapa 4) revalida ao compartilhar | Anúncio existente ativo | Compartilhar no editor | `validateShare` antes de salvar/renderizar | E2 | Coberto (`AdEditorViewModelTest.compartilhar revalida exemplares...`) |
| T039-139 | FR-621 | Pré-visualização/gerador compartilhando | Anúncio novo ou existente | Compartilhar | Mesma validação/revalidação de disponibilidade | E2 | Parcial (compartilhamento no editor/gerador; não há outro ponto de arte) |
| T039-140 | FR-621 | Compartilhamento individual e de lote | Individual e lote | Compartilhar | Validação em ambos | E2 | Parcial |
| T039-141 | FR-622 | Revalidação imediata antes de operar | Estado de tela desatualizado | Compartilhar | Decisão pelo banco | E2 | Coberto (validação no repositório) |
| T039-142 | FR-622 | Bloqueio por status na UI/VM sem chamar repositório | Anúncio CLOSED/WITHDRAWN na lista | Compartilhar | Bloqueia antes do repositório | E2 | Divergente (bloqueio de status em memória em `AdsListViewModel.onShare`/`AdEditorViewModel`; ver P-005) |
| T039-143 | FR-623 | Bloqueio de encerrado explica e oferece Reativar | Anúncio encerrado | Tentar compartilhar | Mensagem explica; na lista oferece Reativar | E3 | Parcial (na lista sim; no editor não oferece Reativar; ver P-006) |
| T039-144 | FR-623 | Após reativar, compartilhamento funciona | Anúncio legado reativado | Compartilhar | Seletor abre | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-145 | NFR-602 | Validação sem consulta por linha | 10.000 exemplares/50.000 fotos | validateShare e reativação | Sem N+1; tempos registrados | E2 | Coberto (`AdValidationPerformanceTest`) |
| T039-146 | FR-635 | Mensagem de bloqueio pt-BR no editor | Anúncio encerrado/exemplar fora | Compartilhar no editor | Snackbar com texto específico | E2/E3 | Coberto (`AdEditorViewModelTest`) |
| T039-147 | FR-623 | Texto específico de retirado no diálogo/editor | WITHDRAWN | Compartilhar | Texto «retirado de circulação» | E2 | Parcial (mensagem do repositório para WITHDRAWN usa texto de encerrado; UI usa texto específico; ver P-008) |
| T039-148 | FR-622 | Compartilhar gera arte no cache apenas se validar | Anúncio ativo | Compartilhar | Arquivo só após validação | E2/E3 | Coberto (`AdsListViewModelTest.compartilhar gera cache...`, `AdShareBlockedFlowTest`) |

## I. Transação, idempotência e concorrência (FR-630–FR-634, NFR-601, BR-604/605/610)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-149 | FR-630 | Conclusão e encerramento na mesma transação | Anúncio ativo | Concluir venda/troca | Tudo gravado de uma vez | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-150 | NFR-601 | Rollback integral em falha de insert de histórico | Trigger injetado | Concluir venda | Nada parcial | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-151 | FR-630 | Rollback em falha de updateClosure (0 linhas) | Corrida simulada | Concluir | StaleWrite; rollback | E2 | Parcial em E2 — código lança StaleWrite; sem teste de corrida |
| T039-152 | FR-631 | Reexecução de venda não cria registros extras | Venda já concluída | Repetir conclusão | Erro; sem novos registros | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-153 | FR-631 | Reexecução de closeAd não duplica histórico | Anúncio já WITHDRAWN | closeAd de novo | Erro de estado; sem nova linha | E2 | Coberto (`AdvertisementRepositoryImplTest.closeAd recusa estado inativo...`) |
| T039-154 | FR-631 | Row_version divergente gera StaleWrite | Versão antiga | closeAd/updateStatus | StaleWrite; sem alteração | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-155 | FR-632 | Regra centralizada no repositório | Dois caminhos (anúncio e ficha) | Concluir pelos dois | Chamam o mesmo `closeSale`/`closeTrade` | E1/E2 | Coberto (análise de código + testes) |
| T039-156 | FR-632 | Nenhum fluxo paralelo de venda/troca | Código do app | Inspecionar chamadores | Apenas repositório/casos de uso existentes | E1 | Coberto (análise: `NegotiationViewModel`, `ExemplarDetail`, Duplicados) |
| T039-157 | FR-633 | Reutilização de `AdvertisementRepository` e regras | closeAd/validateShare | Inspecionar | Reusa repositório, regras, auditoria e schema | E1 | Coberto |
| T039-158 | FR-631 | Idempotência na UI contra dupla confirmação na venda | Tela de negociação | Dois toques em Concluir | 1 conclusão | E2/E3 | Parcial (VM `working`; sem teste de duplo toque na conclusão) |
| T039-159 | BR-602 | Desisti/Outro sem evento de conclusão | Anúncio ativo | closeAd | Nenhum `negotiation_event` novo | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-160 | BR-603 | Só anúncios ativos são fechados automaticamente | Anúncio CLOSED/WITHDRAWN + ativo | Concluir venda | Apenas ativos atualizados | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-161 | BR-604 | Não resta anúncio ativo de exemplar fora do acervo | Vários anúncios ativos | Concluir venda/troca | Zero ativos restantes | E2 | Coberto (`ExemplarAdAutoCloseTest`) |
| T039-162 | BR-605 | Só o exemplar negociado muda de estado no lote | Lote ativo | Concluir | Demais sem alteração | E2 | Coberto (`NegotiationRepositoryTest`) |
| T039-163 | BR-609 | Cancelar não altera acervo, anúncio, financeiro ou evento de conclusão | Negociação ativa | Cancelar | Tudo inalterado; evento de cancelamento apenas | E2 | Coberto (`ExemplarAdAutoCloseTest`, `NegotiationRepositoryTest`) |
| T039-164 | NFR-601 | Concorrência: dois encerramentos simultâneos | Mesmo anúncio, duas origens | Encerrar em paralelo | Um vence; outro recebe StaleWrite/erro | E2 | Ausente confirmado em E2 — sem teste de concorrência real |
| T039-165 | FR-630 | Interrupção do app no meio da operação | Processo morto | Reabrir app | Sem estado parcial; transação desfeita | E4 | Manual pendente |
| T039-166 | NFR-607 | Erros tipados e mensagens pt-BR no encerramento | Erros de validação/estado | Chamar repositório | `DomainError.Validation`/`StaleWrite`/`NotFound` com pt-BR | E2 | Parcial (genéricos tipados; UI faz parsing de texto; ver P-004) |

## J. Persistência, migração, legado e histórico (FR-624–FR-629, NFR-605)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-167 | FR-627 | Migração 6→7 aditiva | Banco v6 com anúncios | Abrir v7 | Colunas novas e tabela criada; dados preservados | E2 | Coberto (`MigrationTest.migracaoV6ParaV7...`) |
| T039-168 | FR-627 | Anúncios antigos ficam com campos nulos | Banco v6 com anúncios CLOSED/WITHDRAWN | Migrar | Campos nulos; sem motivo inventado | E2 | Coberto (`MigrationTest`) |
| T039-169 | FR-627 | Índices parciais de fingerprint/raridade recriados | Banco v6→v7 | Abrir | Índices recriados no onOpen | E2 | Coberto (`MigrationTest`) |
| T039-170 | FR-627 | Cadeia completa de migrações v1→v7 | Banco v1 | Abrir v7 | Todas as tabelas e colunas | E2 | Coberto (`MigrationTest`) |
| T039-171 | FR-627 | Foreign keys aplicadas (advertisement.closed_negotiation_id e advertisement_closure.negotiation_id) | Banco v7 | Verificar FK | SET NULL e CASCADE funcionando | E2 | Coberto (`MigrationTest.foreignKeysSaoAplicadas`) |
| T039-172 | NFR-605 | Reversão da migração | — | Aplicar downgrade | Não previsto pelo Room; registrar decisão | E1 | Parcial (não há downgrade; política de reversão deve ser documentada) |
| T039-173 | FR-624 | Novo encerramento grava motivo, descrição, data e vínculo | Fluxos novos | Encerrar | Campos no anúncio e linha em `advertisement_closure` | E2 | Coberto (`AdvertisementRepositoryImplTest`, `NegotiationRepositoryTest`) |
| T039-174 | FR-624 | Legado exibe motivo não informado | Anúncio CLOSED/WITHDRAWN sem motivo | Abrir cartão | «Motivo não informado» sem data | E3 | Coberto (`AdClosureFlowTest.anuncioLegado...`, `AdsListScreen`) |
| T039-175 | FR-624 | Registro antigo de ação removida preservado | Anúncio encerrado antes da 039 | Abrir cartão/histórico | «Motivo não informado»; sem vínculo/data inventados | E2 | Coberto (`AdvertisementRepositoryImplTest.anuncio legado...`) |
| T039-176 | FR-626 | Encerrar, reativar e encerrar de novo | Anúncio reativado | Encerrar novamente | 2 linhas de histórico; a primeira preservada | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-177 | FR-625 | Cartão de encerrado mostra motivo e data | Anúncio CLOSED com SOLD | Abrir Meus anúncios | «Vendido em dd/MM/yyyy HH:mm» | E3 | Coberto (`AdClosureFlowTest`, `AdsListScreen.closureLine`) |
| T039-178 | FR-625 | Histórico mostra motivo, descrição, data e vínculo | Anúncio com encerramentos | Abrir histórico | Itens corretos e ordem mais recente primeiro | E2/E3 | Coberto (`AdsListViewModelTest.historico...`, `AdClosureFlowTest`) |
| T039-179 | FR-625/FR-628 | Vínculo no histórico mostra dados da negociação | Encerramento por venda com valor | Abrir histórico | Contrato pedia «Venda concluída · R$ …»; hoje só rótulo genérico | E2 | Divergente (ver P-009) |
| T039-180 | FR-625 | Histórico vazio em legado | Anúncio legado sem linhas | Abrir histórico | Texto de legado | E3 | Coberto (`AdClosureFlowTest.anuncioLegado...`) |
| T039-181 | FR-625 | Anúncio ativo não mostra linha de encerramento | Anúncio AVAILABLE | Abrir cartão | Sem linha de motivo/data | E3 | Parcial |
| T039-182 | FR-624 | Venda grava `closed_at` com a data da venda informada | Venda com data retroativa | Concluir | `closed_at` = início do dia informado (contrato diz `agora`) | E2 | Divergente (ver P-010) |
| T039-183 | FR-626 | Reativar limpa campos atuais e mantém histórico | Anúncio encerrado | Reativar | Campos nulos; histórico preservado | E2 | Coberto (`AdvertisementRepositoryImplTest`) |
| T039-184 | FR-629 | Nenhuma exclusão de anúncio/exemplar | Anúncio/exemplar com histórico | Inspecionar operações | Sem exclusão; FK de exemplar bloqueia exclusão com anúncio | E2 | Coberto (`AdvertisementRepositoryImplTest.exclusao de exemplar...`) |
| T039-185 | FR-627 | Schema 7 exportado e coerente | Build | Conferir `7.json` | Schema v7 com tabela/colunas/índices | E2 | Coberto (arquivo presente; build verde em 2026-12-29) |
| T039-186 | FR-624 | Valores desconhecidos em `closure_reason` não quebram leitura | Banco com valor inválido | Abrir anúncio | Fallback nulo sem crash | E2 | Parcial em E2 — código `runCatching`; sem teste |

## K. Backup e restauração (FR-628, SC-609, Q5)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-187 | FR-628 | Roundtrip preserva motivo, descrição, data, vínculo e histórico | Anúncio encerrado novo | Exportar e restaurar | Tudo preservado | E2 | Coberto (`AdvertisementClosureBackupTest.roundtrip...`) |
| T039-188 | FR-628 | Tabela nova no schema de backup e relatório | Backup gerado | Conferir contagem/relatório | `advertisement_closure` incluída e contada | E2 | Coberto (`BackupService.ReportEntity`; confirmar `BackupServiceTest` em E2) |
| T039-189 | FR-628 | Backup antigo sem a tabela | Pacote v6 | Restaurar em v7 | Anúncios como legado; sem perda silenciosa | E2 | Coberto (`AdvertisementClosureBackupTest.pacoteAntigo...`) |
| T039-190 | FR-628/Q5 | Vínculo inválido em modo substituir | Pacote com vínculo a negociação inexistente | Restaurar | Vínculo anulado; aviso `CLOSURE_LINKS`/`warnings`; anúncio preservado | E2 | Coberto (`AdvertisementClosureBackupTest.vinculoParaNegociacaoInexistenteViraAvisoEmReplace`) |
| T039-191 | FR-628/Q5 | Vínculo inválido em modo mesclar | Pacote com vínculo inválido | Mesclar | Linha inserida com vínculo nulo; aviso; sem perder anúncio | E2 | Coberto (`AdvertisementClosureBackupTest.mesclagemComVinculoInexistente...`) |
| T039-192 | FR-628 | Vínculo inválido em `advertisement.closed_negotiation_id` | Pacote com vínculo no anúncio | Restaurar | Vínculo anulado com aviso | E2 | Parcial em E2 — testes cobrem vínculo inválido em `advertisement_closure`; coluna do anúncio não testada |
| T039-193 | FR-628 | Inconsistência de outra FK continua erro | Pacote com FK inválida fora de negociação | Validar | Pacote inválido (ERROR) | E2 | Parcial em E2 — sem teste de FK inválida fora de negociação |
| T039-194 | FR-628 | Backup restaurado mantém composição do lote | Lote encerrado | Exportar/restaurar | Itens do lote preservados | E2 | Parcial em E2 — roundtrip da 039 usa anúncio individual; sem cenário específico de lote |  
| T039-195 | FR-628 | Integridade pós-restauração em v7 | Banco restaurado | Verificar integridade | v7 e tabela nova reconhecidos | E2 | Coberto (`DatabaseIntegrityTest`, `BackupIntegrityTest` atualizados) |
| T039-196 | FR-628 | Aviso em pt-BR ao usuário na restauração | Pacote com vínculo inválido | Restaurar pela UI | Aviso visível | E3 | Parcial (testes de dados; UI de backup não testada para o aviso) |
| T039-197 | FR-628 | Backup com encerramentos de vários anúncios e reativações | Anúncio com 2 encerramentos | Roundtrip | Histórico append-only preservado | E2 | Parcial em E2 — roundtrip cobre 1 encerramento |
| T039-198 | FR-628 | `advertisement_closure` em `TABLES`, `EXPORT_TABLES` e `MERGE_ORDER` | Código | Inspecionar `DatabaseSchema` | Presente nos três | E1 | Coberto |

## L. Interface, navegação, acessibilidade e responsividade (FR-635–FR-638, NFR-607/608, SC-610/612)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-199 | FR-636 | Origem Meus anúncios navega para negociação com argumentos | Anúncio individual ativo | Vendido → confirmar | Rota de negociação com adId, closeReason e closeSource | E3 | Coberto (`AdClosureFlowTest`) |
| T039-200 | FR-636 | Retorno após sucesso | Modo anúncio | Concluir | Pop até Meus anúncios com mensagem | E3 | Coberto (`AdClosureFlowTest`) |
| T039-201 | FR-636 | Retorno ao cancelar/Voltar antes de concluir | Modo anúncio | Voltar | Volta para Meus anúncios sem mensagem de sucesso | E3 | Parcial |
| T039-202 | FR-636 | Origem ficha/Duplicados preserva retorno atual | Origem ficha | Concluir ou voltar | Sem retorno forçado a anúncios | E2 | Coberto (`ExemplarNegotiationAutoCloseTest`) |
| T039-203 | FR-636 | Diálogos Desisti/Outro fecham e permanecem em Meus anúncios | Anúncio ativo | Confirmar Desisti/Outro | Diálogo fecha; snackbar de sucesso | E3 | Parcial |
| T039-204 | FR-636 | Botão Voltar do app e do dispositivo seguem as mesmas regras | Diálogos e negociação | Voltar | Mesmo comportamento de cancelar | E3 | Parcial (BackHandler; sem teste) |
| T039-205 | FR-636 | Recriação de tela preserva estado do fluxo | Rotação durante diálogo | Girar tela | Diálogo/descrição preservados (rememberSaveable) | E3 | Parcial (rememberSaveable; sem teste) |
| T039-206 | FR-636 | Recriação durante negociação em modo anúncio não gera duplicidade | Tela recriada | Recriar | Nenhum registro duplicado; retorno correto | E2/E3 | Parcial |
| T039-207 | FR-638 | TalkBack lê motivos, confirmações, lote e histórico | Diálogos | Navegar com TalkBack | Leitura correta e ordem de foco | E4 | Manual pendente |
| T039-208 | FR-638 | Contraste ≥ 4.5:1 nos novos textos | Tema claro e escuro | Inspecionar | Contraste adequado | E4 | Manual pendente |
| T039-209 | FR-638 | Alvos ≥ 48 dp em botões, itens e ações | Diálogos e lista | Medir/inspecionar | Todos ≥ 48 dp | E3 | Parcial (alvos do diálogo testados; demais por código) |
| T039-210 | FR-638 | Estado selecionado não depende só de cor | Diálogo de motivo | Selecionar | Rádio + semântica indicam seleção | E3 | Parcial |
| T039-211 | FR-637 | Diálogo em paisagem compacta | Paisagem | Abrir diálogo | Rolagem vertical; sem corte | E4 | Manual pendente |
| T039-212 | FR-637 | Diálogo em dobra/tablet | ≥ 840 dp | Abrir diálogo | Largura limitada; ações visíveis | E3 | Coberto (`AdClosureAccessibilityTest.dialogoDeMotivoSeAdaptaAMediaEExpandida`) |
| T039-213 | FR-637 | Diálogo em 360 dp | Compacta | Abrir diálogo | Sem corte | E3 | Parcial |
| T039-214 | FR-637 | Fonte 200% no histórico e seletor de lote | Fonte 200% | Abrir | Conteúdo rola e ações alcançáveis | E3 | Coberto (`AdClosureAccessibilityTest.loteLista...`, `outroMotivo...`) |
| T039-215 | FR-635 | Feedback de sucesso/falha em pt-BR | Encerramento bem/mal sucedido | Confirmar | Snackbar/erro claro | E2/E3 | Parcial |
| T039-216 | NFR-608 | Cartão atualizado imediatamente após encerrar | Lista aberta | Desisti/Outro | Fluxo do Room atualiza o cartão | E3 | Parcial |
| T039-217 | FR-636 | Estado de erro não fecha o diálogo indevidamente | Falha em closeAd | Confirmar | Erro exibido; dados não alterados | E2/E3 | Parcial |
| T039-218 | FR-635 | Diálogo de lote acessível e rolável | Lote com vários itens | Abrir seletor | Lista rola; itens alcançáveis | E3 | Coberto (`AdClosureAccessibilityTest.loteLista...`) |
| T039-219 | FR-636 | Ação Encerrar indisponível durante operação | Operação em andamento | Tocar novamente | Bloqueado por busy | E2/E3 | Parcial |
| T039-220 | FR-636 | Ações antigas continuam fora da interface após voltar de telas | Navegar e voltar | Abrir Meus anúncios | Menu sem ações antigas | E3 | Parcial (`AdsListScreen.statusTransitions`) |
| T039-221 | FR-638 | Ordem de foco coerente no passo de descrição | Outro motivo | Abrir passo 1 | Foco no campo/rotação | E4 | Manual pendente |
| T039-222 | FR-637 | Inset/dobra sem sobreposição no histórico | Dobra | Abrir histórico | Sem sobreposição | E4 | Manual pendente |
| T039-223 | FR-635 | Tema claro/escuro nos diálogos | Alternar tema | Abrir diálogo | Legível nos dois | E4 | Manual pendente |
| T039-224 | FR-636 | Diálogo de confirmação de Desisti/Outro fecha por Voltar | Passo 1 | Voltar | Fecha sem gravar | E3 | Parcial |

## M. Documentação, ajuda e preservação (FR-639, FR-640)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-225 | FR-639 | Manual atualizado com os 4 motivos e consequências | Documento | Conferir capítulo 41 e negociação | Textos completos | E1 | Coberto (`MANUAL_USUARIO_COMPLETO.md`, cap. 41) |
| T039-226 | FR-639 | Ajuda contextual cobre os novos fluxos | Texto da ajuda | Executar `HelpContextualCoverageTest` | Termos novos encontrados | E2 | Coberto em E2 (`HelpContextualCoverageTest` verde na suíte unitária) |
| T039-227 | FR-639 | README atualizado | Arquivo | Conferir menção à 039 | Atualizado conforme T056 | E1 | Ausente (README não menciona SPEC 039; ver P-013) |
| T039-228 | FR-640 | SPECs 007 e 038 sem alterações não autorizadas | Diff documental | Inspecionar | Apenas revisões de 2026-12-28 | E1 | Parcial (verificar diff atual; há mudanças locais em ambos os specs) |
| T039-229 | FR-640 | Alterações locais preservadas | Working tree | Inspecionar | Nada revertido | E1 | Coberto (86 entradas não commitadas preservadas) |
| T039-230 | FR-639 | `docs/continua.md` e `docs/encerramento-spec-038.md` atualizados | Arquivos | Conferir | Registram a 039 | E1 | Coberto (menções presentes) |
| T039-231 | FR-639 | `tools/manualgen`/índice funcional atualizados se aplicável | Arquivo | Conferir | Coerentes com o manual | E1 | Parcial |
| T039-232 | FR-639 | Ajuda contextual exibe texto de legado | Ajuda em Meus anúncios | Abrir | Cobre registros antigos | E2 | Ausente em E2 — `HelpContextualCoverageTest` não verifica texto de legado |

## N. Regressão, arquitetura e desempenho (SC-613, NFR-602/604, R-601)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-233 | SC-613 | Suíte unitária completa verde | Working tree atual | Rodar `:core:domain:test :core:data:test :core:ui:test :app:testDebugUnitTest` | Verde | E2 | Coberto em E2 — 1321 testes (domain 292, data 542, app 487; `core:ui` sem testes), 0 falhas, 0 ignorados, `--rerun-tasks` (log `audit039-etapa2-unit.log`) |
| T039-234 | SC-613 | Suíte instrumentada completa verde | Emulador | Rodar `:app:connectedDebugAndroidTest` | Verde (778 testes em registro anterior) | E3 | Coberto em registro anterior (reverificar na E3) |
| T039-235 | SC-613 | Regressão de Meus anúncios e compartilhamento | Anúncios | Testes de ads | Sem regressão | E2/E3 | Coberto (testes existentes) |
| T039-236 | SC-613 | Regressão de negociação e Duplicados | Negociação | Testes das classes existentes | Sem regressão | E2/E3 | Coberto (testes existentes) |
| T039-237 | SC-613 | Regressão de backup/restauração e integridade | Backup | Testes de backup | Sem regressão | E2 | Coberto |
| T039-238 | SC-613 | Regressão de ajuda contextual | Ajuda | Testes de ajuda | Sem regressão | E2/E3 | Coberto |
| T039-239 | SC-613 | Regressão de financeiro e relatórios | Financeiro | Testes existentes | Sem regressão | E2 | Coberto em E2 — `FinanceRepositoryTest`, `FinancialRepositoryTest`, `ReportRepositoryTest`, `ReportsRepositoryTest` verdes |
| T039-240 | NFR-604 | Arquitetura preservada (domínio/dados/app) | Módulos | Inspecionar | Regras no domínio/repositório; sem regra na UI | E1 | Parcial (há validação de descrição no diálogo, duplicando limite; ver P-014) |
| T039-241 | NFR-604 | `core:ui` sem dependência de `core:data`/`app` | Gradle | Inspecionar | Mantido | E1 | Coberto |
| T039-242 | NFR-602 | Desempenho com 10.000 exemplares e 50.000 fotos | Dados gerados | Rodar `AdValidationPerformanceTest` | Abaixo da meta; sem N+1 | E2 | Coberto em E2 — teste verde, tempo 1,262 s (JUnit) |
| T039-243 | NFR-603 | Offline integral | Sem rede | Usar fluxos | Funciona offline | E4 | Manual pendente |
| T039-244 | R-601 | Revisão documental 007/038 registrada | Docs | Conferir | Opção B registrada; sem nova alteração de requisitos | E1 | Coberto |

## O. Auditoria, logs e riscos (NFR-607, R-602–R-610)

| ID | Requisito | Cenário | Pré-condição | Ação | Resultado esperado | Etapa | Status |
|---|---|---|---|---|---|---|---|
| T039-245 | NFR-607 | Auditoria registra status e closure_reason | Encerramento novo | Inspecionar `history_entry` | Registros `advertisement` com valores corretos | E2 | Parcial em E2 — código grava via `AuditLogWriter`; sem assert específico de `history_entry` |
| T039-246 | NFR-607 | Auditoria registra venda/troca na integração inversa | Conclusão pela ficha | Inspecionar | Registros por anúncio | E2 | Parcial em E2 — sem assert específico de `history_entry` |
| T039-247 | NFR-607 | Logs sem dados sensíveis | Fluxos | Inspecionar logs | Sem descrição/contato em log | E1 | Parcial (não há log dos novos fluxos) |
| T039-248 | R-602 | Transação parcial não ocorre | Falha em cada passo | Testar | Rollback | E2 | Parcial em E2 — rollback coberto só na venda; `closeAd`/reativação sem teste (P-012) |
| T039-249 | R-603 | Lote não retira indevidamente | Lote | Testar | Demais preservados | E2 | Coberto |
| T039-250 | R-609 | Compartilhamento indevido bloqueado | Diversos pontos | Testar | Bloqueio | E2/E3 | Parcial (lista/editor cobertos; lote/outros pontos parciais) |


## Resultado da Etapa 2 — execução (2026-12-29)

- Comando: `JAVA_HOME=$PWD/.tools/jdk-17 ./gradlew :core:domain:test :core:data:test :core:ui:test :app:testDebugUnitTest --rerun-tasks --console=plain`.
- Resultado: `BUILD SUCCESSFUL` em 5m24s; 146 tarefas executadas (log `.tools/audit039-etapa2-unit.log`).
- Testes executados: `:core:domain` 292 (0 falhas); `:core:data` 542 (0 falhas); `:app:testDebugUnitTest` 487 (0 falhas); `:core:ui` sem testes. Total 1321, 0 falhas, 0 ignorados.
- `AdValidationPerformanceTest.validacoesEListagemComDezMilExemplaresECinquentaMilFotos`: verde, 1,262 s.
- Itens da matriz reclassificados em E2: T039-028, 035, 054, 088, 091, 096, 107, 109, 118, 119, 120, 125, 129, 130, 151, 164, 186, 192, 193, 194, 197, 226, 232, 233, 239, 242, 245, 246, 248.
- Cenários E2 que permanecem sem teste: 028 (parcial, P-011), 035 (divergente, P-002), 096 e 130 (rollback, P-012), 109, 125 (reativação de lote), 164 (concorrência), 232 (ajuda legado).


## Resultado da Etapa 2 — testes funcionais (execução manual e instrumentada, 2026-12-29)

Ambiente isolado: emulador `diecast_test` (API 36), app debug `br.com.diecastcollector.debug`, banco de teste semeado via `sqlite3` (10 anúncios, 14 exemplares; nada do banco real). Logs: `.tools/audit039-e2-funcional-targeted.log` (12 testes verdes), `.tools/audit039-e2-funcional-relacionados.log` (18 testes verdes). Evidências visuais em `auditoria/evidencias-etapa2/`. Status conforme a tarefa: PENDENTE, EM_EXECUCAO, APROVADO, REPROVADO, PARCIAL, BLOQUEADO, NAO_EXECUTADO.

### Executados (manual UI + persistência conferida no banco de teste)

| ID | Resultado esperado | Resultado obtido | Dados de teste | Evidência | Status |
|---|---|---|---|---|---|
| T039-001 | Menu oferece Encerrar anúncio (AVAILABLE) | Menu com Encerrar anúncio, Compartilhar, Reservar, Ver histórico | ad1 (R$101, e1 OWNED) | `g1-ad1-menu.png` | APROVADO |
| T039-006 | 4 motivos + Cancelar/Continuar | Dialogo com Vendido, Trocado, Desisti, Outro motivo, Cancelar, Continuar e textos de consequência | ad1 | `g1-ad1-dialog-motivos.png` | APROVADO |
| T039-007 | Continuar desabilitado sem seleção | Toque em Continuar sem seleção não avança e não grava | ad1 | dump de UI; DB ad1 AVAILABLE | APROVADO |
| T039-008 | Cancelar não grava | Dialogo fecha; ad1, e1, negociação e financeiro inalterados | ad1 | DB: ad1 AVAILABLE, closures 0 | APROVADO |
| T039-010 | Cancelar confirmação não grava | Confirmação fechada sem gravar (ad1 e ad10) | ad1, ad10 | DB inalterado | APROVADO |
| T039-012 | Confirmação de Vendido informa consequência | Texto: «o exemplar sai do acervo e todos os anúncios ativos vinculados serão encerrados» | ad1 | `g1-ad1-confirmacao-vendido.png` | APROVADO |
| T039-013 | Confirmação de Trocado informa consequência | Mesmo texto de consequência exibido no motivo Trocado | ad4 | `g5-lote-confirmacao-troca.png` | APROVADO |
| T039-014 | Confirmação de Desisti informa que só o anúncio encerra | Texto: «Encerrar somente este anúncio? O exemplar continua no acervo e pode ser anunciado de novo depois.» | ad10 | `g6-desisti-confirmacao.png` | APROVADO |
| T039-015 | Outro motivo exige descrição e informa consequência | Passo 1 com «O exemplar continua no acervo», campo Descrição e botão Encerrar anúncio | ad2 | `g3-outro-motivo-passo1.png` | APROVADO |
| T039-016 | Descrição vazia bloqueia com erro inline | Erro «Informe a descrição do motivo.» exibido; nada gravado | ad2 | `g3-outro-motivo-erro-vazio.png` | APROVADO |
| T039-017 | Descrição >200 bloqueia | Entrada de 201 caracteres truncada pelo IME/adb (51 gravados); limite validado em teste de dados E2; fluxo UI >200 não confirmado | ad2 | `g3-outro-motivo-erro-201.png` | PARCIAL |
| T039-018 | Contador 200/200 | Não observado | — | — | NAO_EXECUTADO |
| T039-025 | Vendido abre negociação em modo venda | Tela «Encerrar anúncio como vendido», T001, Abrir negociação | ad1 | `g1-ad1-negociacao-modo-venda.png` | APROVADO |
| T039-027 | Venda registra 1 negociação CLOSED e 1 evento | 1 negociação SALE CLOSED (R$ 120,00), eventos Reservado + Venda concluída | ad1 | DB negotiation/negotiation_event | APROVADO |
| T039-030 | Anúncio CLOSED SOLD com data e vínculo + closure | ad1 CLOSED, SOLD, closed_at 29/12/2026 00:00, vínculo com a negociação, 1 linha em advertisement_closure | ad1 | DB advertisement/advertisement_closure | APROVADO |
| T039-041 | Retorno a Meus anúncios com mensagem | Retornou a Meus anúncios após concluir venda; mensagem «Anúncio encerrado como vendido.» não capturada no dump (coberta por `AdClosureFlowTest`) | ad1 | `g1-ad1-venda-concluida.png`; teste instrumentado | APROVADO |
| T039-045 | Cartão reflete encerramento | Cartão mostra «Encerrado • 29/12/2026 19:27» e «Vendido em 29/12/2026 00:00», ações Reativar/Editar | ad1 | dump de UI | APROVADO |
| T039-036 | Valor vazio bloqueia com mensagem pt-BR | Bloqueia (nada gravado), mas nenhuma mensagem visível no diálogo | ad1 | `g1-ad1-venda-valor-vazio.png`, `-2.png` | REPROVADO (P-016) |
| T039-054 | Troca sem movimentação financeira | Troca gera negociação TRADE CLOSED sem valor; `movement` e `acquisition` sem novos registros; `observeDisposals` mostra troca com amount nulo | ad4/e5 | DB negotiation/movement/acquisition | APROVADO |
| T039-081 | Desisti retira só o anúncio | ad10 WITHDRAWN/GAVE_UP, closure row, descrição nula; e14 OWNED e row_version 0 | ad10/e14 | `g6-desisti-concluido.png`; DB | APROVADO |
| T039-082 | Desisti não cria negociação/evento/financeiro | Nenhuma negociação/evento/movimento novo; outro anúncio (ad3/ad5) intacto | ad10 | DB | APROVADO |
| T039-085 | Outro motivo grava descrição, motivo e data | ad2 WITHDRAWN/OTHER, descrição gravada, closed_at preenchido, closure row | ad2 | `g3-outro-motivo-historico.png`; DB | APROVADO |
| T039-086 | Outro motivo sem descrição recusado | Erro inline, nada gravado | ad2 | `g3-outro-motivo-erro-vazio.png` | APROVADO |
| T039-097 | Lote: Vendido/Trocado abre seletor | «Qual exemplar será negociado?» com itens T005/T006 | ad4 (e5 OWNED, e6 SOLD) | `g5-lote-seletor.png` | APROVADO |
| T039-098 | Aviso obrigatório de encerramento integral | «O anúncio de lote inteiro será encerrado. Os demais exemplares continuam no acervo, sem alteração.» | ad4 | `g5-lote-seletor.png` | APROVADO |
| T039-099 | Itens fora do acervo não selecionáveis | T006 aparece como «T006 (fora do acervo)»; toque não navega | ad4 | dump de UI | APROVADO |
| T039-100 | Somente OWNED selecionáveis | T005 selecionável; T006 desabilitado | ad4 | `g5-lote-seletor.png` | APROVADO |
| T039-103 | Venda/troca de item de lote encerra anúncio inteiro | Troca do item T005: ad4 CLOSED/TRADED, vínculo com negociação | ad4/e5 | DB advertisement/advertisement_closure | APROVADO |
| T039-104 | Demais exemplares do lote permanecem OWNED sem registros | e6 permaneceu SOLD (já fora do acervo); nenhum registro novo para e6 | ad4 | DB exemplar/negotiation | APROVADO |
| T039-106 | Troca de item de lote encerra anúncio inteiro | ad4 CLOSED/TRADED; e5 TRADED; e6 SOLD; ad3 (outro lote, mesmo exemplar e3/e4?) não aqui — ad3 intacto no cenário | ad4 | `g5-lote-tela-troca.png`, `g5-lote-troca-concluida.png`; DB | APROVADO |
| T039-111 | Escolher item navega com adId, exemplar e motivo | Tela «Encerrar anúncio como trocado», T005 | ad4/e5 | `g5-lote-tela-troca.png` | APROVADO |
| T039-112 | Fluxo instrumentado completo de lote | Concluído manualmente (troca do item do lote); fluxo instrumentado automatizado continua ausente | ad4 | `g5-lote-troca-concluida.png`; DB | APROVADO (manual) |
| T039-058 | Troca concluída pelo anúncio | Trocado → confirmação → tela trocado → Abrir negociação → Concluir troca: e5 TRADED, ad4 CLOSED/TRADED, retorno a Meus anúncios | ad4/e5 | `g5-lote-troca-concluida.png`; DB | APROVADO (manual) |
| T039-116 | Reativar anúncio CLOSED legado com exemplar OWNED | ad9 legado reativado: AVAILABLE, campos de encerramento nulos | ad9/e13 | `g2-reativar-legado.png`; DB | APROVADO |
| T039-117 | Reativar bloqueado com exemplar SOLD | Toque em Reativar em ad1 (e1 SOLD): ad1 permanece CLOSED | ad1/e1 | `g2-reativar-bloqueado-sold.png`; DB | APROVADO |
| T039-122 | Reativação limpa os 4 campos de encerramento | ad2 e ad9: closure_reason, description, closed_at e closed_negotiation_id nulos; AVAILABLE | ad2, ad9 | DB | APROVADO |
| T039-123 | Reativar preserva histórico append-only | Linha de advertisement_closure mantida após reativar ad2 | ad2 | DB advertisement_closure | APROVADO |
| T039-131 | Compartilhar anúncio ativo com todos OWNED | Seletor de compartilhamento Android abre («Sharing image», Quick Share…) | ad2 (reativado) | `g8-compartilhar-ativo.png` | APROVADO |
| T039-132 | Bloquear anúncio CLOSED | Menu de ad1 encerrado não oferece Compartilhar (só histórico) | ad1 | dump de UI | APROVADO |
| T039-134 | Bloquear anúncio ativo com exemplar fora do acervo | ad8 (e12 SOLD) e ad4 (lote com e6 SOLD): não abre seletor; anúncio inalterado | ad8, ad4 | `g4-compartilhar-exemplar-vendido-bloqueado.png`, `g5-compartilhar-lote-parcial-bloqueado.png`; DB | APROVADO |
| T039-143 | Bloqueio de encerrado explica e oferece Reativar | Cartão de anúncio encerrado mostra Reativar; menu não mostra Compartilhar | ad1 | `g2-reativar-bloqueado-sold.png`; dump | APROVADO |
| T039-144 | Após reativar, compartilhamento funciona | ad2 reativado e depois compartilhado: seletor abriu | ad2 | `g8-compartilhar-ativo.png` | APROVADO |
| T039-174 | Legado exibe motivo não informado | Cartão ad9 «Motivo não informado»; histórico com texto de legado | ad9 | `g2-legado-historico.png`; dump | APROVADO |
| T039-178 | Histórico mostra motivo, descrição, data e vínculo | Histórico de ad2 mostra «Outro motivo em 29/12/2026 19:35» + descrição; ad2 após troca tem 2 linhas (OTHER e TRADED) | ad2 | `g3-outro-motivo-historico.png`; DB advertisement_closure | APROVADO |
| T039-180 | Histórico vazio em legado | «Motivo não informado. Este anúncio foi encerrado por uma versão anterior ou por uma ação antiga.» | ad9 | `g2-legado-historico.png` | APROVADO |
| T039-075 | Troca pela ficha encerra anúncios | Ficha T002 → Negociar → Troca → Concluir troca: ad2 CLOSED/TRADED, e2 TRADED, vínculo e closure row | ad2/e2 | `g9-ficha-troca-concluida.png`; DB | APROVADO (manual + `ExemplarNegotiationLifecycleTest`) |
| T039-109 | Reativação do lote bloqueada com item fora do acervo | Reativar ad6 (lote com e10 TRADED) bloqueado; ad6 permanece CLOSED | ad6 | `g7-reativar-lote-bloqueado.png`; DB | APROVADO |
| T039-125 | Lote com qualquer item fora do acervo não reativa | Mesmo cenário ad6; ad5 (todos OWNED) reativado com sucesso | ad6, ad5 | `g7-reativar-lote-bloqueado.png`, `g7-reativar-lote-permitido.png`; DB | APROVADO |
| T039-245 | Auditoria registra status e closure_reason | history_entry com advertisement/status AVAILABLE→CLOSED, closure_reason→SOLD, exemplar OWNED→SOLD | ad1/e1 | DB history_entry | APROVADO (manual) |
| T039-246 | Auditoria registra venda/troca na integração inversa | history_entry por anúncio na conclusão pela ficha (verificado na troca ad2) | ad2/e2 | DB history_entry | APROVADO (manual) |
| T039-069 | Anúncio de outro exemplar não muda | ad3 (e3/e4) permaneceu AVAILABLE após venda de e1 (ad1) e troca de e5 (ad4) | ad3 | DB | APROVADO (manual, complementar) |

### Reexecutados por teste instrumentado (30 testes verdes em 2026-12-29)

| Classe | Testes | Resultado |
|---|---|---|
| `AdClosureFlowTest` | 5 | APROVADO |
| `AdClosureAccessibilityTest` | 4 | APROVADO |
| `AdShareBlockedFlowTest` | 2 | APROVADO |
| `ExemplarAdAutoCloseFlowTest` | 1 | APROVADO |
| `AdEditorNavigationTest` | 1 | APROVADO |
| `DuplicatesFlowTest`, `DuplicatesResponsiveTest`, `DuplicatesUnchangedTest` | 6 | APROVADO |
| `ExemplarNegotiationLifecycleTest` (venda/troca/cancelamento pela ficha) | 1 | APROVADO |
| `ExemplarAvailabilityFlowTest` | 10 | APROVADO |

### Resumo de status da Etapa 2 funcional

- Cenários com execução manual/UI registrada nesta etapa: 46 (todos listados acima).
- Testes instrumentados executados: 30 (12 + 18), 0 falhas.
- Suíte unitária/dados/ViewModel (rodada anterior, 1321 testes): verde; não repetida.
- Reprovado: T039-036 (P-016).
- Parciais por limitação de execução/evidência: T039-017, 018, 028, 035, 091, 096, 107, 118, 119, 120, 129, 130, 151, 164, 186, 192, 193, 194, 197, 232, 248, 250.
- Sem execução manual (não executados nesta etapa; cobertos por teste ou E3/E4): demais itens E3/E4 da matriz.


## Resultado da Etapa 3 — testes avançados (2026-12-29)

| ID | Resultado esperado | Resultado obtido | Evidência técnica | Status |
|---|---|---|---|---|
| T039-002 | Menu RESERVED oferece Encerrar anúncio | ad3 RESERVED: menu com Encerrar anúncio, Compartilhar, Marcar disponível, Ver histórico | `evidencias-etapa3/e3-menu-reserved.png` | APROVADO |
| T039-096 | Rollback em falha de `closeAd` | Código em transação; simulação SQL com trigger de falha no insert de closure: rollback integral (ad8 AVAILABLE, 0 closure); teste automatizado ausente | `evidencias-etapa3/transacoes-concorrencia.txt` A2; `AdvertisementRepositoryImpl.closeAd` | PARCIAL (P-012) |
| T039-130 | Rollback em falha de reativação | Código em transação; sem teste automatizado; `StaleWrite` testado em closeAd | `AdvertisementRepositoryImpl.updateStatus` | PARCIAL (P-012) |
| T039-151 | Rollback em updateClosure com 0 linhas | `updateClosure` retorna 0 → StaleWrite; simulação SQL de versão divergente com rollback; sem teste de corrida | A1/A3; `AdvertisementDao.updateClosure` | PARCIAL |
| T039-154 | Row_version divergente gera StaleWrite | Teste `closeAd recusa estado inativo versao divergente...` verde; simulação SQL: 1ª atualização ok, 2ª com versão antiga obtém 0 linhas | A1; XML `AdvertisementRepositoryImplTest` | APROVADO |
| T039-164 | Concorrência: dois encerramentos simultâneos | Guarda otimista confirmada em SQL; sem teste de concorrência real na app | A1; R-12 | PARCIAL |
| T039-167 | Migração 6→7 aditiva | Teste `migracaoV6ParaV7AcrescentaEncerramentoDeAnuncio` verde (E2); execução SQL em banco v6 descartável: tabela e colunas criadas, dados preservados | `evidencias-etapa3/migracao-6-7.txt` B1/B2; XML `MigrationTest` | APROVADO |
| T039-168 | Anúncios antigos com campos nulos | B2: anúncios AVAILABLE/CLOSED/WITHDRAWN migrados com 4 campos novos NULL | `migracao-6-7.txt` B2 | APROVADO |
| T039-169 | Índices parciais recriados | B2: índices de fingerprint e raridade recriados via CALLBACK.onOpen | `migracao-6-7.txt` B2; `MigrationTest` | APROVADO |
| T039-170 | Cadeia v1→v7 | `MigrationTest` (14 testes, `migracoesCobremTodasAsVersoesDoSchema`) verde na E2 | XML `MigrationTest` | APROVADO |
| T039-171 | Foreign keys aplicadas (advertisement/closure) | B2: `foreign_key_check=[]`; SET NULL em `closed_negotiation_id` e closure.negotiation_id; CASCADE de closure via ad; RESTRICT de negotiation_event | `migracao-6-7.txt` B2; `MigrationTest.foreignKeysSaoAplicadas` | APROVADO |
| T039-172 | Reversão da migração | Não prevista pelo Room; documento registra ausência de downgrade | Análise E1 | PARCIAL |
| T039-185 | Schema 7 exportado e coerente | 7.json confere com 6.json + migração; migração SQL reproduz schema | schema 7.json; B2 | APROVADO |
| T039-186 | `closure_reason` desconhecido não quebra leitura | ad7 com closure_reason='BOGUS': card mostra «Encerrado» + «Motivo não informado», sem crash | execução no AVD `evidencias-etapa3/e3-estado-inconsistente-lista.png` | APROVADO |
| T039-028 | Venda gera 1 movimentação financeira | `movement=0`, `acquisition=0`; 1 negociação SALE CLOSED 12000 em observeDisposals; sem assert direto no fluxo do anúncio | banco de teste v7; `FinanceRepositoryTest` verde | PARCIAL (P-011) |
| T039-054 | Troca sem movimentação financeira | 2 negociações TRADE CLOSED sem valor; movement/acquisition 0 | banco de teste v7 | APROVADO |
| T039-248 | Transação parcial não ocorre | Rollback de venda em teste; simulações SQL de closeAd/closeSale sem estado parcial; sem testes automatizados para closeAd/reativação | A2/A3; `NegotiationRepositoryTest` | PARCIAL |
| T039-035 | Negociação ativa de tipo divergente | Sem teste de execução; divergência P-002 confirmada | análise E2 | PARCIAL |
| T039-232 | Ajuda contextual exibe texto de legado | Não verificado | — | NAO_EXECUTADO |

Resumo E3: 12 itens APROVADO, 8 PARCIAL, 1 NAO_EXECUTADO entre os cenários técnicos avaliados; nenhuma falha crítica nova; R-11/R-12 registrados.

## Matriz consolidada — Etapa 4 (classificação final, 2026-12-29)

Classificação por cenário após as quatro etapas. Aprovado exige evidência de execução (teste automatizado verde ou execução manual registrada).

| Status | Quantidade | Percentual |
|---|---:|---:|
| APROVADO | 165 | 66.0% |
| REPROVADO | 0 | 0.0% |
| PARCIAL | 76 | 30.4% |
| BLOQUEADO | 0 | 0.0% |
| NAO_EXECUTADO | 9 | 3.6% |
| **Total** | **250** | **100%** |

### Classificação por cenário

| ID | Etapa | Status final |
|---|---|---|
| T039-001 | E3 | APROVADO |
| T039-002 | E3 | APROVADO |
| T039-003 | E3 | APROVADO |
| T039-004 | E3 | APROVADO |
| T039-005 | E3 | APROVADO |
| T039-006 | E3 | APROVADO |
| T039-007 | E3 | APROVADO |
| T039-008 | E3 | APROVADO |
| T039-009 | E3 | PARCIAL |
| T039-010 | E3 | APROVADO |
| T039-011 | E3 | PARCIAL |
| T039-012 | E3 | APROVADO |
| T039-013 | E3 | APROVADO |
| T039-014 | E3 | APROVADO |
| T039-015 | E3 | APROVADO |
| T039-016 | E3 | APROVADO |
| T039-017 | E3 | APROVADO |
| T039-018 | E3 | APROVADO |
| T039-019 | E2 | APROVADO |
| T039-020 | E4 | APROVADO |
| T039-021 | E3 | PARCIAL |
| T039-022 | E3 | APROVADO |
| T039-023 | E3 | PARCIAL |
| T039-024 | E4 | PARCIAL |
| T039-025 | E3 | APROVADO |
| T039-026 | E2 | APROVADO |
| T039-027 | E2 | APROVADO |
| T039-028 | E2 | PARCIAL |
| T039-029 | E2 | APROVADO |
| T039-030 | E2 | APROVADO |
| T039-031 | E2 | APROVADO |
| T039-032 | E2 | APROVADO |
| T039-033 | E2 | APROVADO |
| T039-034 | E2/E3 | APROVADO |
| T039-035 | E2 | APROVADO |
| T039-036 | E3 | APROVADO |
| T039-037 | E2/E3 | PARCIAL |
| T039-038 | E2 | APROVADO |
| T039-039 | E2/E3 | PARCIAL |
| T039-040 | E2 | APROVADO |
| T039-041 | E3 | APROVADO |
| T039-042 | E2/E3 | PARCIAL |
| T039-043 | E2 | APROVADO |
| T039-044 | E2/E3 | PARCIAL |
| T039-045 | E3 | APROVADO |
| T039-046 | E2 | PARCIAL |
| T039-047 | E2 | APROVADO |
| T039-048 | E2 | APROVADO |
| T039-049 | E3 | APROVADO |
| T039-050 | E2 | APROVADO |
| T039-051 | E2 | APROVADO |
| T039-052 | E2 | APROVADO |
| T039-053 | E2 | APROVADO |
| T039-054 | E2 | APROVADO |
| T039-055 | E2 | APROVADO |
| T039-056 | E2 | APROVADO |
| T039-057 | E2 | APROVADO |
| T039-058 | E3 | APROVADO |
| T039-059 | E3 | NAO_EXECUTADO |
| T039-060 | E2 | APROVADO |
| T039-061 | E2 | APROVADO |
| T039-062 | E2 | PARCIAL |
| T039-063 | E2 | APROVADO |
| T039-064 | E2 | APROVADO |
| T039-065 | E2 | APROVADO |
| T039-066 | E3 | PARCIAL |
| T039-067 | E2 | APROVADO |
| T039-068 | E2 | APROVADO |
| T039-069 | E2 | APROVADO |
| T039-070 | E2 | APROVADO |
| T039-071 | E2 | APROVADO |
| T039-072 | E2 | PARCIAL |
| T039-073 | E2 | APROVADO |
| T039-074 | E3 | APROVADO |
| T039-075 | E3 | APROVADO |
| T039-076 | E2 | PARCIAL |
| T039-077 | E2 | APROVADO |
| T039-078 | E2 | APROVADO |
| T039-079 | E2 | APROVADO |
| T039-080 | E2 | APROVADO |
| T039-081 | E2/E3 | APROVADO |
| T039-082 | E2 | APROVADO |
| T039-083 | E2 | APROVADO |
| T039-084 | E3 | APROVADO |
| T039-085 | E2/E3 | APROVADO |
| T039-086 | E2 | APROVADO |
| T039-087 | E2 | APROVADO |
| T039-088 | E2 | APROVADO |
| T039-089 | E2 | PARCIAL |
| T039-090 | E2 | APROVADO |
| T039-091 | E2 | PARCIAL |
| T039-092 | E3 | PARCIAL |
| T039-093 | E2 | PARCIAL |
| T039-094 | E2/E3 | APROVADO |
| T039-095 | E2 | PARCIAL |
| T039-096 | E2 | PARCIAL |
| T039-097 | E3 | APROVADO |
| T039-098 | E3 | APROVADO |
| T039-099 | E3 | APROVADO |
| T039-100 | E2/E3 | APROVADO |
| T039-101 | E2/E3 | PARCIAL |
| T039-102 | E3 | PARCIAL |
| T039-103 | E2 | APROVADO |
| T039-104 | E2 | APROVADO |
| T039-105 | E2 | APROVADO |
| T039-106 | E2 | APROVADO |
| T039-107 | E2 | PARCIAL |
| T039-108 | E2 | APROVADO |
| T039-109 | E2/E3 | APROVADO |
| T039-110 | E2/E3 | PARCIAL |
| T039-111 | E3 | APROVADO |
| T039-112 | E3 | APROVADO |
| T039-113 | E3 | APROVADO |
| T039-114 | E3 | PARCIAL |
| T039-115 | E2/E3 | APROVADO |
| T039-116 | E2 | APROVADO |
| T039-117 | E2 | APROVADO |
| T039-118 | E2 | PARCIAL |
| T039-119 | E2 | PARCIAL |
| T039-120 | E2 | PARCIAL |
| T039-121 | E2/E3 | PARCIAL |
| T039-122 | E2 | APROVADO |
| T039-123 | E2 | APROVADO |
| T039-124 | E2 | APROVADO |
| T039-125 | E2 | APROVADO |
| T039-126 | E2 | APROVADO |
| T039-127 | E2 | APROVADO |
| T039-128 | E2 | APROVADO |
| T039-129 | E2 | PARCIAL |
| T039-130 | E2 | PARCIAL |
| T039-131 | E2 | APROVADO |
| T039-132 | E2/E3 | APROVADO |
| T039-133 | E2/E3 | APROVADO |
| T039-134 | E2/E3 | APROVADO |
| T039-135 | E2 | APROVADO |
| T039-136 | E2 | PARCIAL |
| T039-137 | E2 | APROVADO |
| T039-138 | E2 | APROVADO |
| T039-139 | E2 | PARCIAL |
| T039-140 | E2 | PARCIAL |
| T039-141 | E2 | APROVADO |
| T039-142 | E2 | PARCIAL |
| T039-143 | E3 | APROVADO |
| T039-144 | E2 | APROVADO |
| T039-145 | E2 | APROVADO |
| T039-146 | E2/E3 | APROVADO |
| T039-147 | E2 | PARCIAL |
| T039-148 | E2/E3 | APROVADO |
| T039-149 | E2 | APROVADO |
| T039-150 | E2 | APROVADO |
| T039-151 | E2 | PARCIAL |
| T039-152 | E2 | APROVADO |
| T039-153 | E2 | APROVADO |
| T039-154 | E2 | APROVADO |
| T039-155 | E1/E2 | APROVADO |
| T039-156 | E1 | PARCIAL |
| T039-157 | E1 | PARCIAL |
| T039-158 | E2/E3 | PARCIAL |
| T039-159 | E2 | APROVADO |
| T039-160 | E2 | APROVADO |
| T039-161 | E2 | APROVADO |
| T039-162 | E2 | APROVADO |
| T039-163 | E2 | APROVADO |
| T039-164 | E2 | PARCIAL |
| T039-165 | E4 | NAO_EXECUTADO |
| T039-166 | E2 | PARCIAL |
| T039-167 | E2 | APROVADO |
| T039-168 | E2 | APROVADO |
| T039-169 | E2 | APROVADO |
| T039-170 | E2 | APROVADO |
| T039-171 | E2 | APROVADO |
| T039-172 | E1 | PARCIAL |
| T039-173 | E2 | APROVADO |
| T039-174 | E3 | APROVADO |
| T039-175 | E2 | APROVADO |
| T039-176 | E2 | APROVADO |
| T039-177 | E3 | APROVADO |
| T039-178 | E2/E3 | APROVADO |
| T039-179 | E2 | APROVADO |
| T039-180 | E3 | APROVADO |
| T039-181 | E3 | PARCIAL |
| T039-182 | E2 | PARCIAL |
| T039-183 | E2 | APROVADO |
| T039-184 | E2 | APROVADO |
| T039-185 | E2 | APROVADO |
| T039-186 | E2 | APROVADO |
| T039-187 | E2 | APROVADO |
| T039-188 | E2 | APROVADO |
| T039-189 | E2 | APROVADO |
| T039-190 | E2 | APROVADO |
| T039-191 | E2 | APROVADO |
| T039-192 | E2 | PARCIAL |
| T039-193 | E2 | PARCIAL |
| T039-194 | E2 | PARCIAL |
| T039-195 | E2 | APROVADO |
| T039-196 | E3 | PARCIAL |
| T039-197 | E2 | PARCIAL |
| T039-198 | E1 | PARCIAL |
| T039-199 | E3 | APROVADO |
| T039-200 | E3 | APROVADO |
| T039-201 | E3 | PARCIAL |
| T039-202 | E2 | APROVADO |
| T039-203 | E3 | PARCIAL |
| T039-204 | E3 | PARCIAL |
| T039-205 | E3 | APROVADO |
| T039-206 | E2/E3 | PARCIAL |
| T039-207 | E4 | NAO_EXECUTADO |
| T039-208 | E4 | NAO_EXECUTADO |
| T039-209 | E3 | PARCIAL |
| T039-210 | E3 | PARCIAL |
| T039-211 | E4 | APROVADO |
| T039-212 | E3 | APROVADO |
| T039-213 | E3 | PARCIAL |
| T039-214 | E3 | APROVADO |
| T039-215 | E2/E3 | PARCIAL |
| T039-216 | E3 | PARCIAL |
| T039-217 | E2/E3 | PARCIAL |
| T039-218 | E3 | APROVADO |
| T039-219 | E2/E3 | PARCIAL |
| T039-220 | E3 | PARCIAL |
| T039-221 | E4 | NAO_EXECUTADO |
| T039-222 | E4 | NAO_EXECUTADO |
| T039-223 | E4 | APROVADO |
| T039-224 | E3 | PARCIAL |
| T039-225 | E1 | PARCIAL |
| T039-226 | E2 | APROVADO |
| T039-227 | E1 | NAO_EXECUTADO |
| T039-228 | E1 | PARCIAL |
| T039-229 | E1 | PARCIAL |
| T039-230 | E1 | PARCIAL |
| T039-231 | E1 | PARCIAL |
| T039-232 | E2 | NAO_EXECUTADO |
| T039-233 | E2 | APROVADO |
| T039-234 | E3 | APROVADO |
| T039-235 | E2/E3 | APROVADO |
| T039-236 | E2/E3 | APROVADO |
| T039-237 | E2 | APROVADO |
| T039-238 | E2/E3 | APROVADO |
| T039-239 | E2 | APROVADO |
| T039-240 | E1 | PARCIAL |
| T039-241 | E1 | PARCIAL |
| T039-242 | E2 | APROVADO |
| T039-243 | E4 | NAO_EXECUTADO |
| T039-244 | E1 | PARCIAL |
| T039-245 | E2 | APROVADO |
| T039-246 | E2 | APROVADO |
| T039-247 | E1 | PARCIAL |
| T039-248 | E2 | PARCIAL |
| T039-249 | E2 | APROVADO |
| T039-250 | E2/E3 | PARCIAL |

### Atualização pós-correções (2026-12-29)

- T039-035 (P-002), T039-036 (P-016) e T039-205 (P-017) foram verificados manualmente no AVD após as correções e passam a **APROVADO**: matriz final = 164 aprovados (65,6%), 1 reprovado (T039-179/P-009, 0,4%), 76 parciais (30,4%), 0 bloqueados, 9 não executados (3,6%).
- Evidências: `evidencias-etapa3/e5-fix-p002-mismatch.png`, `e5-fix-p016-venda-vazia.png`, `e5-fix-p017-rotacao.png`; EVIDENCIAS.md seção 20.

### Atualização pós-correções 2 (2026-12-29)

- P-009 corrigido (histórico mostra valor da negociação vinculada: «Venda concluída · R$ …»); T039-179 passa a **APROVADO**, confirmado por teste de dados (`AdvertisementRepositoryImplTest.P-009 closuresFor carrega valor da negociacao vinculada`) e código da UI (`AdClosureDialogs`). Matriz final = 165 aprovados (66,0%), 0 reprovados, 76 parciais (30,4%), 0 bloqueados, 9 não executados (3,6%).
- P-004, P-007, P-008, P-011, P-013 e P-015 corrigidos/reconciliados (ver PROBLEMAS.md).


## Revalidação — 2026-12-31 (nova rodada, baseline `228ded2`)

Motivo: o commit `228ded2` (2026-12-31, «Conclui anúncios de troca pura e implementa comprovantes de vendas e trocas») alterou arquivos das áreas da SPEC 039 depois da auditoria concluída em 2026-12-29 (baseline `d0d20a3`). O estado anterior (matriz consolidada de 2026-12-29) é preservado como histórico. Os cenários abaixo voltam a `NECESSITA REVALIDAÇÃO` até nova execução com evidência (procedimento `06-revalidacao.md`). Os demais mantêm o status anterior até evidência em contrário.

### A. Conclusão de venda/troca pelo anúncio e pela ficha — `NegotiationViewModel`/`NegotiationScreen` (oferta de comprovante após concluir; `finished` no modo anúncio só após «Concluir sem comprovante»; retorno de tela de comprovante)

`NECESSITA REVALIDAÇÃO`: T039-025, 027, 034, 035, 036, 037, 039, 041, 042, 043, 044, 045, 046, 048, 049, 051, 054, 055, 057, 058, 059, 067, 068, 069, 070, 071, 072, 073, 074, 075, 076, 078, 079, 158, 199, 200, 201, 202, 206, 215.

### B. Histórico de encerramentos e cartão — `AdsListScreen`/`AdsListViewModel`/`AdClosureDialogs` (recarga do histórico ao abrir; ação Emitir/Ver comprovante por linha; cartão de anúncio sem preço)

`NECESSITA REVALIDAÇÃO`: T039-174, 175, 177, 178, 179, 180, 181, 205, 216, 222, 223.

### C. Editor, lista, compartilhamento e reativação — `AdEditorScreen`/`AdEditorViewModel`/`AdsListScreen` (troca pura sem preço/condição/pagamento; sincronização de disponibilidade; reabertura; layout local em fonte > 1,3)

`NECESSITA REVALIDAÇÃO`: T039-084, 115, 122, 123, 130, 131, 132, 133, 134, 136, 137, 138, 139, 140, 141, 142, 143, 144, 146, 147, 148, 250.

### D. Persistência, migração e backup — `AdvertisementEntity.priceMode` anulável; `MIGRATION_8_9` (recriação não destrutiva de `advertisement`); schema `9.json`; `DatabaseSchema`/`ReferencedImagePaths`

`NECESSITA REVALIDAÇÃO`: T039-167, 168, 169, 170, 171, 173, 176, 183, 184, 185, 186, 187, 188, 189, 190, 191, 192, 194, 195, 197, 198.

### E. Regressão, suítes e desempenho

`NECESSITA REVALIDAÇÃO`: T039-233 (suíte unitária completa), T039-234 (suíte instrumentada completa), T039-235, T039-236, T039-237, T039-238, T039-239, T039-242, T039-248 (R-11/R-12).

### F. Correções de problemas a conferir após o novo commit

P-001, P-002, P-004, P-005, P-006, P-007, P-008, P-009, P-016 e P-017 tocam arquivos alterados por `228ded2` e voltam a `NECESSITA REVALIDAÇÃO` (procedimento `06-revalidacao.md`). P-003, P-010, P-011, P-012, P-013, P-014 e P-015 (documentação/testes) são reavaliados na execução. Riscos remanescentes: R-07 (TalkBack/contraste/dobra/aparelho físico), R-11, R-12.

### Observação de análise (Etapa 1)

- `AdvertisementRepositoryImpl.kt` não foi alterado em `d0d20a3..HEAD`; as regras de `closeAd`, `validateShare`, `closuresFor` e reativação permanecem as da auditoria de 2026-12-29.
- Evidência desta análise: `evidencias-revalidacao/EV-021-diff-revalidacao-2026-12-31.txt`; EVIDENCIAS.md seção 21.

### Resultado da revalidação — Etapa 2 (2026-12-31)

Evidências: EV-022 a EV-025 (resumo em EV-025).

- **Suíte unitária completa (T039-233): APROVADO.** `BUILD SUCCESSFUL` em 5m 19s; domain 341, data 1230, app 524 (2095 execuções; 0 falhas, 0 ignorados). Classes da 039 verdes: AdvertisementRepositoryImplTest 25, NegotiationRepositoryTest 16, ExemplarAdAutoCloseTest 5, AdvertisementClosureRulesTest 4, AdvertisementRulesTest 26, AdvertisementClosureBackupTest 5, MigrationTest 15 (inclui v8→v9), DatabaseIntegrityTest 9, BackupServiceTest 20, FinanceRepositoryTest 5, AdValidationPerformanceTest 1 (1,341 s), AdsListViewModelTest 12, AdEditorViewModelTest 45, NegotiationViewModelAdCloseTest 12, ExemplarNegotiationAutoCloseTest 4, HelpContextualCoverageTest 6.
- **Testes instrumentados direcionados (16 classes; 47 testes): 45 verdes, 2 reprovados.** Classes verdes: AdClosureAccessibilityTest, AdClosureFlowTest, AdClosureHistoryReceiptTest, AdEditorNavigationTest, AdShareBlockedFlowTest, ExemplarAdAutoCloseFlowTest, NegotiationRegressionTest, DuplicatesUnchangedTest, AdClosureReceiptFlowTest, ReceiptHistoryFlowTest, ExemplarNegotiationResponsiveTest, ExemplarStateConsistencyTest, ExemplarAvailabilityFlowTest, BackupIntegrityTest. Reprovados: `ExemplarNegotiationFlowTest.abrirConcluirVendaPelaFichaAtualizaListaEDuplicados` e `ExemplarNegotiationLifecycleTest.vendaTrocaECancelamentoPelaFicha` (P-018; falha determinística).
- **Blocos A–D:** revalidados sem regressão nos fluxos cobertos pelos testes verdes (conclusão pelo anúncio e pela ficha com oferta de comprovante; histórico/cartão; editor/lista/compartilhamento/reativação; migração 8→9, integridade e backup). Cenários com evidência direta verde voltam a `APROVADO`; os que não têm execução direta nesta rodada mantêm o status de 2026-12-29.
- **Bloco E:** T039-233, 235, 237, 238, 239 e 242 `APROVADO`; **T039-234 e T039-236 `REPROVADO`** (2 falhas instrumentadas — P-018). T039-248/R-11/R-12 sem execução nova.
- **Problemas revalidados por testes verdes:** P-001, P-002, P-003, P-004, P-005, P-006, P-007, P-008, P-009, P-012 (e Aspectos 040-A de closuresFor). **P-016 e P-017:** confirmados por revisão estática (validação inline e `rememberSaveable` preservados); sem teste automatizado direto — reexecução manual pendente. P-010, P-011, P-013, P-014 e P-015: sem nova execução direta nesta etapa.
- **Novo problema:** P-018 (Média/P1). Riscos mantidos: R-07 (TalkBack/contraste/dobra/aparelho físico), R-11, R-12.
- **Pendências manuais (Etapa 4):** acessibilidade/responsividade (207, 208, 221, 222, 223), paisagem/tema/fonte, P-016/P-017 em UI.

### Resultado da Etapa 3 — integridade e integração (2026-12-31)

Evidências: EV-026 a EV-028.

- **Migração 8→9 e schema 9 (T039-167..171, 185, 198 / D):** `APROVADO` — EV-027 (13 PASS / 0 FAIL) + `MigrationTest` 15 (inclui v8→v9 e a cobertura de todas as versões do schema). Preserva anúncios, itens, pagamentos, closures, negociação, eventos e exemplar; `price_mode` aceita nulo; índices e FK recriados; `foreign_key_check` vazio.
- **Integridade/FKs/rollback/concorrência (T039-149..154, 248):** revalidado sem novo problema. Simulação: CASCADE, RESTRICT, SET NULL, rollback em falha de FK e `row_version` obsoleto (0 linhas) corretos; rollbacks de closeAd/reativação e da venda cobertos por testes verdes (P-012, NegotiationRepositoryTest). R-11/R-12 permanecem (sem teste de concorrência simultânea/índice único).
- **Backup/restauração e privacidade (T039-187..198):** AdvertisementClosureBackupTest 5, DatabaseIntegrityTest 9, BackupServiceTest 20, ReceiptBackupTest e BackupIntegrityTest verdes; `ReferencedImagePaths` inclui comprovantes sem perder as origens anteriores.
- **Integração com comprovantes (SPEC 040):** `AdClosureHistoryReceiptTest` (3) e `AdClosureReceiptFlowTest` verdes.
- **Risco novo R-13 (Baixo):** `DROP TABLE advertisement` da migração cascateia se as FKs estiverem ativas; no app a migração roda antes do `onOpen` (FKs desligadas), sem perda (EV-027 + teste). Sem impacto observado.
- Sem código, spec ou teste alterado; sem commit/push/merge.

### Resultado da Etapa 4 — UX, acessibilidade, regressão e consolidação (2026-12-31)

Evidências: EV-029 a EV-033 (revalidação manual) e EV-021 a EV-028.

- **P-016 (T039-036) e P-017 (T039-205):** revalidados manualmente no AVD — erro inline de valor vazio e diálogo preservado com seleção após rotação (EV-030, EV-033). `APROVADO`.
- **Acessibilidade/responsividade:** TalkBack (207, 221), contraste (208), dobra (222) e aparelho físico/tablet (R-07) permanecem `NÃO EXECUTADO`/`PARCIAL` (limitação de ambiente, sem AVD headless). Paisagem/tema/fonte do diálogo de encerramento mantêm as evidências da E4 de 2026-12-29. Histórico com ação de comprovante coberto por teste instrumentado verde.
- **Regressão:** suíte unitária completa verde (2095 execuções; T039-233 `APROVADO`); instrumentados direcionados 45/47 verdes; **T039-234 e T039-236 `REPROVADO`** (P-018).
- **Contagens finais (250 cenários):**

| Status | Quantidade | Percentual |
|---|---:|---:|
| APROVADO | 163 | 65,2% |
| REPROVADO | 2 | 0,8% |
| PARCIAL | 76 | 30,4% |
| BLOQUEADO | 0 | 0,0% |
| NÃO EXECUTADO | 9 | 3,6% |
| **Total** | **250** | **100%** |

- Total aplicável = 250 − 0 (NÃO APLICÁVEL) = 250. Cobertura de execução = (163 + 2) ÷ 250 = 66,0%. Taxa de aprovação = 163 ÷ 250 = 65,2%.
- **Classificação final: REPROVADA** — cenários obrigatórios T039-234 e T039-236 REPROVADOS (vinculados a SC-613), por P-018 (Média/P1). Zero problemas Críticos/Altos. A reprovação é de testes instrumentados desatualizados pela SPEC 040; os fluxos da SPEC 039 seguem cobertos por testes verdes.
- Sem código, spec ou teste alterado; sem commit/push/merge.

### Correção de P-018 — revalidação (2026-12-31)

- Ajuste nos testes `ExemplarNegotiationFlowTest` e `ExemplarNegotiationLifecycleTest` (tratam a oferta de comprovante da SPEC 040). Evidências: EV-034 (2 classes, 2 testes verdes) e EV-035 (16 classes, 47 testes verdes, zero falhas).
- **T039-234 e T039-236:** `REPROVADO` → `APROVADO` (histórico de P-018 preservado).
- **Contagens finais (250 cenários):**

| Status | Quantidade | Percentual |
|---|---:|---:|
| APROVADO | 165 | 66,0% |
| REPROVADO | 0 | 0,0% |
| PARCIAL | 76 | 30,4% |
| BLOQUEADO | 0 | 0,0% |
| NÃO EXECUTADO | 9 | 3,6% |
| **Total** | **250** | **100%** |

- Total aplicável = 250; cobertura de execução = 165 ÷ 250 = 66,0%; taxa de aprovação = 165 ÷ 250 = 66,0%.
- **Classificação final: APROVADA COM RESSALVAS** — cenários obrigatórios aprovados; zero problemas Críticos/Altos abertos; restam 76 parciais e 9 não executados (limitações de ambiente/acessibilidade manual) e riscos R-07, R-11, R-12 e R-13.
- Sem commit/push/merge.
