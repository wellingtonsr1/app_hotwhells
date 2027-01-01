# PROBLEMAS — SPEC 038 — Gerador de anúncios visuais

Severidades padronizadas: `Crítica`, `Alta`, `Média`, `Baixa`.
Escala de prioridade: `P0`, `P1`, `P2`, `P3`. (Critérios em `docs/testes/procedimentos/aftc/README.md`.)

Estados da correção: `ABERTO`, `EM_CORRECAO`, `CORRIGIDO`, `DESCARTADO`.
Estados da revalidação: `NAO_REVALIDADO`, `EM_REVALIDACAO`, `REVALIDADO_OK`, `REVALIDADO_FALHA`.

## Problemas registrados (Etapa 1 — análise estática)

### P-001 — Manual do usuário desatualizado sobre anúncio só de troca

- **Identificador:** P-001
- **Título:** Manual do usuário desatualizado sobre anúncio só de troca
- **Descrição:** O capítulo de Anúncios do `docs/manual/MANUAL_USUARIO_COMPLETO.md` (linhas ~4120–4215) ainda afirma que, na etapa 2, o preço, a condição do preço e ao menos uma forma de pagamento são sempre obrigatórios, e não menciona o fluxo de troca pura sem preço/pagamento/condição nem o rótulo «Disponível para troca». A implementação e a SPEC 038 (FR-008/009/013/014/021) já foram atualizadas.
- **Severidade:** Baixa
- **Prioridade:** P2
- **Data de abertura:** 2026-12-31
- **Data de correção:** 2026-12-31
- **Data de revalidação:** 2026-12-31
- **Funcionalidade afetada:** Gerador de anúncios visuais / documentação
- **Requisito relacionado:** FR-051; US4; FR-008/009/013/014
- **Teste relacionado:** `T038-066`
- **Passos para reprodução:** Ler `docs/manual/MANUAL_USUARIO_COMPLETO.md`, capítulo 41 (Anúncios), seção de operação do editor.
- **Resultado esperado:** Manual descreve que anúncio só de troca dispensa preço, condição do preço e formas/condição de pagamento, e mostra «Disponível para troca» na arte.
- **Resultado obtido:** Texto orienta informar preço, condição e ao menos uma forma de pagamento sem distinguir troca pura.
- **Evidências:** `docs/manual/MANUAL_USUARIO_COMPLETO.md` (linhas 4170–4200; análise estática, sem `EV` de execução).
- **Possível impacto:** Usuário pode achar que troca pura exige preço/pagamento; requisito de documentação (FR-051) não atendido.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

### P-002 — Cabeçalho da SPEC 038 remete à auditoria anterior (2026-12-27)

- **Identificador:** P-002
- **Título:** Cabeçalho da SPEC 038 remete à auditoria anterior (2026-12-27)
- **Descrição:** O campo **Status** de `specs/038-gerador-anuncios-visuais/spec.md` ainda informa «CONCLUÍDA COM RESSALVAS (2026-12-27)» e aponta para `docs/auditoria-gerador-anuncios-2026-12-27-v5.md`, anterior à revisão de troca pura (2026-12-31) e à auditoria AFTC atual.
- **Severidade:** Baixa
- **Prioridade:** P3
- **Data de abertura:** 2026-12-31
- **Data de correção:** 2026-12-31
- **Data de revalidação:** 2026-12-31
- **Funcionalidade afetada:** Documentação / rastreabilidade
- **Requisito relacionado:** Rastreabilidade (AGENTS.md §8); FR-051 (documentação técnica)
- **Teste relacionado:** `T038-066`
- **Passos para reprodução:** Abrir o início de `specs/038-gerador-anuncios-visuais/spec.md`.
- **Resultado esperado:** Status e referência de auditoria coerentes com a execução AFTC vigente.
- **Resultado obtido:** Status e link apontam para a auditoria v5 de 2026-12-27.
- **Evidências:** `specs/038-gerador-anuncios-visuais/spec.md` (linhas 5–7).
- **Possível impacto:** Rastreabilidade documental desatualizada; sem impacto funcional.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

### P-003 — Clarificação da spec fala em «sem bloco de preço na arte», mas a arte mostra «Disponível para troca» no bloco

- **Identificador:** P-003
- **Título:** Clarificação da spec fala em «sem bloco de preço na arte», mas a arte mostra «Disponível para troca» no bloco
- **Descrição:** A clarificação de 2026-12-26 em `spec.md` diz que troca pura «fica sem preço e sem bloco de preço na arte». A implementação corrigida mantém o bloco de destaque, substituindo o preço por «Disponível para troca», para garantir a identificação visível (FR-008/FR-021 e correção de 2026-12-31). Os FRs e o resultado visual são coerentes; a clarificação histórica ficou ambígua.
- **Severidade:** Baixa
- **Prioridade:** P3
- **Data de abertura:** 2026-12-31
- **Data de correção:** 2026-12-31
- **Data de revalidação:** 2026-12-31
- **Funcionalidade afetada:** Documentação / requisitos
- **Requisito relacionado:** FR-008; FR-021; Clarifications Q-troca
- **Teste relacionado:** `T038-013`, `T038-038`
- **Passos para reprodução:** Comparar a seção **Clarifications** com `AdsImageWriter` e com a arte de troca pura.
- **Resultado esperado:** Documento alinhado ao comportamento aprovado (bloco de destaque sem valor monetário, com «Disponível para troca»).
- **Resultado obtido:** Clarificação diz «sem bloco de preço na arte»; implementação usa o bloco com o rótulo de troca.
- **Evidências:** `specs/038-gerador-anuncios-visuais/spec.md` (Clarifications, Q do preço); `core/data/.../AdsImageWriter.kt`; arte validada manualmente pelo usuário em 2026-12-31 (imagem no histórico da conversa, não copiada para `evidencias/`).
- **Possível impacto:** Interpretação divergente em testes futuros; sem impacto funcional.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

### P-004 — Teste DuplicatesUnchangedTest desatualizado após a oferta de comprovante (SPEC 040)

- **Identificador:** P-004
- **Título:** Teste DuplicatesUnchangedTest desatualizado após a oferta de comprovante (SPEC 040)
- **Descrição:** `DuplicatesUnchangedTest.duplicadosMantemAsMassasEAsAcoes` conclui a venda pela negociação e espera diretamente a mensagem «Venda concluída.». Após a SPEC 040, o app abre primeiro a oferta de comprovante (`ReceiptOfferDialog`), que exige escolher **Emitir comprovante** ou **Concluir sem comprovante**. O teste não trata esse passo e falha deterministicamente por timeout, embora as verificações anteriores de Duplicados tenham passado. Não é defeito funcional da SPEC 038 nem de Duplicados; é um teste de regressão desatualizado.
- **Severidade:** Média
- **Prioridade:** P2
- **Data de abertura:** 2026-12-31
- **Data de correção:** 2026-12-31
- **Data de revalidação:** 2026-12-31
- **Funcionalidade afetada:** Duplicados / testes instrumentados (regressão da SPEC 038)
- **Requisito relacionado:** FR-045; SC-006; SPEC 040 (oferta de comprovante)
- **Teste relacionado:** `T038-061`
- **Passos para reprodução:** Executar `DuplicatesUnchangedTest.duplicadosMantemAsMassasEAsAcoes` em emulador; após «Concluir venda» com valor 45,00, aguardar «Venda concluída.».
- **Resultado esperado:** O teste atualiza o fluxo de conclusão (tocar **Concluir sem comprovante**) e valida a saída do grupo de Duplicados.
- **Resultado obtido:** `ComposeTimeoutException` após 10 s em `DuplicatesUnchangedTest.kt:113`; a oferta de comprovante fica bloqueando a mensagem antiga.
- **Evidências:** `evidencias/EV-007-instrumentados-responsivo-backup.log`, `evidencias/EV-008-repro-duplicados-unchanged.log`
- **Possível impacto:** Suíte instrumentada de Duplicados não fecha verde; risco de falso negativo em futuras regressões. Sem impacto no comportamento do app.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

## Problemas registrados (Etapa 4 — execução complementar de 2026-12-31)

### P-005 — Rótulo «Quantidade» quebra no meio da palavra com fonte 200% na etapa 2 do lote

- **Identificador:** P-005
- **Título:** Rótulo «Quantidade» quebra no meio da palavra com fonte 200% na etapa 2 do lote
- **Descrição:** Na etapa 2 do editor de anúncio de lote, com fonte do sistema em 200%, o campo «Quantidade» fica estreito ao lado de «Preço por unidade (R$)» e o rótulo se parte como «Quantidad» / «e». O texto continua legível e o campo não e cortado, mas a quebra no meio da palavra prejudica a apresentação.
- **Severidade:** Baixa
- **Prioridade:** P3
- **Data de abertura:** 2026-12-31
- **Data de correção:** 2026-12-31
- **Data de revalidação:** 2026-12-31
- **Funcionalidade afetada:** Editor de anúncio (lote) / acessibilidade visual
- **Requisito relacionado:** FR-047; FR-049
- **Teste relacionado:** `T038-063`
- **Passos para reprodução:** Ajustes → Fonte 200%; abrir Meus anúncios → Editar um anúncio de lote → etapa 2 (Preço e pagamento); observar o rótulo do campo Quantidade.
- **Resultado esperado:** Rótulo «Quantidade» em linha única ou quebra apenas entre palavras, sem partir a palavra.
- **Resultado obtido:** Rótulo exibido como «Quantidad» e «e» em linhas separadas.
- **Evidências:** `evidencias/EV-024-fonte200-editor-etapa2.png` (antes); `evidencias/EV-027-revalidacao-P005-fonte200.png`, `evidencias/EV-027-revalidacao-P005-fonte-normal.png` (depois)
- **Possível impacto:** Cosmético; sem perda de dado nem bloqueio de fluxo.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`
- **Correção:** `AdEditorScreen.kt` (etapa 2): com `LocalDensity.current.fontScale > 1.3f`, os campos «Preço por unidade (R$)» e «Quantidade» do item do lote são empilhados em `Column` com `fillMaxWidth`; em fonte normal permanecem lado a lado em `Row` com os mesmos pesos (1f/0,7f).

## Problemas registrados (Rodada 2 — 2027-01-01)

### P-006 — Documentação da SPEC 038 ainda descreve 3/4 modelos

- **Identificador:** P-006
- **Título:** Documentação da SPEC 038 ainda descreve 3/4 modelos
- **Descrição:** A implementação passou a oferecer 9 modelos individuais (SPEC 042), e o manual do usuário já lista os nove. A SPEC 038 (`spec.md` FR-024, FR-025 e SC-003), `plan.md`, `quickstart.md`, `contracts/ui-contract.md`, `research.md`, `analysis.md`, `tasks.md` e o `README.md` ainda citam apenas Esportivo/Premium/Promocional/Lote (3 ou 4 modelos).
- **Severidade:** Baixa
- **Prioridade:** P3
- **Data de abertura:** 2027-01-01
- **Data de correção:** 2027-01-01
- **Data de revalidação:** 2027-01-01
- **Funcionalidade afetada:** SPEC 038 — Gerador de anúncios visuais
- **Requisito relacionado:** FR-024; FR-025; SC-003
- **Teste relacionado:** `T038-035`, `T038-036`, `T038-066`
- **Passos para reprodução:** 1. Abrir `specs/038-gerador-anuncios-visuais/spec.md` em FR-024/FR-025/SC-003. 2. Comparar com a seleção de modelos no editor (9 opções) e com o manual.
- **Resultado esperado:** Documentação técnica da feature coerente com os modelos oferecidos (ou referência explícita à SPEC 042).
- **Resultado obtido:** Documentos da SPEC 038 e README citam 3/4 modelos; somente o manual foi atualizado.
- **Evidências:** leitura estática de `specs/038-gerador-anuncios-visuais/` e `README.md` em 2027-01-01.
- **Possível impacto:** Nenhum em execução; risco de rastreabilidade e de interpretação da aceitação (SC-003 citava quatro modelos).
- **Correção aplicada (2027-01-01, autorizada):** `specs/038-gerador-anuncios-visuais/spec.md` (FR-024, FR-025 e SC-003), `plan.md`, `quickstart.md`, `contracts/ui-contract.md`, `contracts/ad-format.md`, `research.md`, `analysis.md`, `tasks.md` e `README.md` atualizados para os 9 modelos individuais (Esportivo, Premium, Promocional, Minimalista, Futurista, Racing, Vintage, Luxo e Catálogo) e Lote no lote, com referência à SPEC 042.
- **Revalidação (2027-01-01):** `EV-034` — conferência por busca textual (nenhuma menção residual a 3/4 modelos) e testes `:tools:manualgen:test` + `HelpContextualCoverageTest` aprovados (28 testes, 0 falhas). `T038-066` passou a `APROVADO`.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`
