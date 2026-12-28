# Quinta Auditoria — Gerador de Anúncios Visuais (SPEC 038) — Correção do P-27 e Validação Final

- **Data:** 2026-12-27
- **Branch:** `038-gerador-anuncios-visuais` (sem troca de branch)
- **HEAD:** `f0ffbe7` (nenhum commit, push ou merge executado)
- **Relatório anterior:** [auditoria-gerador-anuncios-2026-12-27-v4.md](auditoria-gerador-anuncios-2026-12-27-v4.md)
- **Evidências anteriores preservadas:** `build/ads-audit-3/`, `build/ads-audit-4/`
- **Evidências desta rodada:** `build/ads-audit-5/`
- **Escopo:** correção do P-27 (disponibilidade na geração), testes de regressão, correções documentais (P-20, P-25, P-26), reavaliação das pendências parciais e validação final.

---

## 1. Resumo executivo

- **P-27 corrigido e validado.** Antes de gerar, salvar ou compartilhar, o editor reconfere no banco a disponibilidade atual dos exemplares e trata cada cenário (individual indisponível, lote com itens indisponíveis, lote com menos de 2 válidos, alteração após a prévia, cancelamento, confirmação, nova tentativa).
- **Testes:** 18 testes novos (16 no app, 2 no domínio). Regressão completa verde: **domínio 288/288, dados 518/518, app 456/456** (total **1.262/1.262**) e `:app:assembleDebugAndroidTest` OK.
- **Validação funcional em emulador (API 36):** cenários executados com capturas e banco conferido. Nenhum anúncio inválido foi persistido. Cancelar preserva a seleção. Confirmar remove só os indisponíveis. O acervo (`exemplar`, `duplicate_offer`, `negotiation`, `photo`) ficou **idêntico à linha de base**.
- **Documentação:** P-20, P-25 e P-26 corrigidos; manual renumerado (40. Vitrine, 41. Anúncios), com o novo comportamento de revalidação documentado. Manual regenerado no pacote de ajuda; `ManualStampTest` e `HelpContextualCoverageTest` verdes.
- **Pendências parciais remanescentes (não impeditivas):** B-04, B-05, R-11 e R-12.
- **Observação:** `FichaShareViewModelTest` (spec 037, fora do escopo) falhou de forma intermitente nesta rodada por corrida de temporização; não foi alterado e passou na reexecução. Registrado como risco.
- **Matriz dos 69 cenários originais:** 65 aprovados (94,2%), 4 parciais (5,8%), 0 reprovados, 0 bloqueados, 0 não executados.
- **Parecer final:** **APROVADO COM RESSALVAS** (P-27 resolvido; pendências restantes não impeditivas e justificadas). A SPEC 038 **não** foi encerrada formalmente; aguarda autorização expressa.

### Números finais

| Indicador | Valor |
|---|---:|
| Cenários originais | 69 |
| Executados | 69 (100%) |
| Aprovados | 65 (94,2%) |
| Parciais | 4 (5,8%) |
| Reprovados | 0 |
| Bloqueados | 0 |
| Não executados | 0 |
| Testes automatizados (domínio + dados + app) | 1.262/1.262 |
| Testes novos nesta rodada | 18 |

---

## 2. Estado inicial do projeto

- `git status` antes das mudanças: alterações locais preservadas em `app/`, `core/`, `specs/` e `docs/manual/`, além de relatórios e arquivos não rastreados anteriores. Nenhuma delas foi descartada ou sobrescrita.
- Relatório v4: 69 cenários, 63 aprovados, 5 parciais, 1 reprovado (B-07/P-27), parecer **NÃO APROVADO**.
- Base da API 36 (`emulator-5554`): 131 exemplares, 129 fotos, 2 anúncios, 130 ofertas, 1 negociação. Cópia em `build/ads-audit-5/database-diffs/baseline.db`.
- Documento de referência: `AGENTS.md` (economia de contexto e registro compacto).

---

## 3. Causa identificada do P-27

O fluxo de geração `AdEditorViewModel.runFinal()` salvava o rascunho e renderizava a arte usando apenas o estado em memória (`_state.value.draft`). Não havia reconferência da disponibilidade atual:

- `runFinal()` não consultava o repositório antes de `save()`/`buildContent()`;
- `AdvertisementRepositoryImpl.save()` valida o rascunho e persiste, sem revalidar a oferta/exemplar;
- `buildContent()` lê o exemplar por `getExemplar()` sem filtrar disponibilidade.

Por isso um exemplar alterado para `UNAVAILABLE` depois da seleção continuava no lote e era gerado, salvo e compartilhado. Isso violava FR-004 (reconferir na geração) e US3 #3.

---

## 4. Correção implementada

1. **Regra centralizada no domínio** (`AdvertisementRules`):
   - `unavailableExemplarIds(draft, availableIds)` — lista, na ordem do rascunho e sem repetição, os IDs ausentes da disponibilidade atual;
   - `withoutUnavailableItems(draft, unavailableIds)` — remove só os indisponíveis, preserva os demais e renumera `sortOrder`.
2. **Revalidação no `AdEditorViewModel.runFinal()`**:
   - antes de qualquer gravação/renderização, consulta `repository.getAvailableExemplars(ids)` (fonte atual no banco);
   - se todos disponíveis: segue o fluxo normal, sem confirmação extra (Cenário A);
   - individual indisponível: bloqueia, informa o nome e oferece só **Voltar à seleção** (Cenário D);
   - lote com itens indisponíveis e ao menos 2 válidos: diálogo lista os afetados e oferece **Continuar sem eles** (remove só os indisponíveis e repete a conferência antes de salvar) ou **Voltar à seleção** (cancela, preserva o rascunho) (Cenário B; T08–T11);
   - lote com menos de 2 válidos: bloqueia, informa o motivo e oferece só **Voltar à seleção** (Cenário C);
   - todos indisponíveis: bloqueia sem criar anúncio vazio nem registros (Cenário F);
   - alteração após a prévia: a conferência acontece em `runFinal()`, logo a prévia não contorna a validação (Cenário E, T10);
   - confirmação refaz a conferência; nova tentativa após a disponibilidade voltar gera o anúncio (T14).
3. **Novo estado e diálogo** (`AdEditorUiState.availabilityNotice` + `AdAvailabilityNotice`; `AvailabilityNoticeDialog` em `AdEditorScreen`):
   - título «Disponibilidade alterada»;
   - textos: individual indisponível; lote insuficiente; confirmação de remoção com plural («Deseja continuar com 2 exemplares disponíveis?»);
   - botões **Continuar sem eles** e **Voltar à seleção**; mensagens em `strings.xml` (`ad_availability_*`).
4. **Sem efeitos colaterais no acervo:** o app não altera `exemplar`, oferta, negociação nem foto; só grava o anúncio na confirmação/salvamento.

Divergência com a SPEC: nenhuma. O comportamento implementado detalha o FR-004 existente (a SPEC foi apenas esclarecida, sem mudar requisito).

---

## 5. Arquivos modificados

**Código de produção**
- `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/AdvertisementRules.kt` — novas funções puras de disponibilidade.
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorViewModel.kt` — estado/aviso, revalidação em `runFinal()`, `onAvailabilityContinue()`, `onAvailabilityReturnToSelection()`.
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorScreen.kt` — `AvailabilityNoticeDialog`.
- `app/src/main/res/values/strings.xml` — strings e plural `ad_availability_*`.

**Testes**
- `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/AdvertisementRulesTest.kt` — +2 testes.
- `app/src/test/java/br/com/diecastcollector/feature/ads/AdEditorViewModelTest.kt` — +16 testes (T01–T14, T09b, B04) e suporte no dublê (mudar disponibilidade e falhar gravação).
- `app/src/test/java/br/com/diecastcollector/feature/help/HelpContextualCoverageTest.kt` — apenas comentário do capítulo.

**Documentação e ferramenta de ajuda**
- `docs/manual/MANUAL_USUARIO_COMPLETO.md` — P-20, P-25, P-27 e histórico (Apêndice D).
- `specs/038-gerador-anuncios-visuais/spec.md` — FR-004 esclarecido e US4 #4 corrigido (P-26).
- `specs/038-gerador-anuncios-visuais/contracts/ui-contract.md` — P-26, rótulos do Catálogo/Meus anúncios (P-20) e comportamento detalhado da disponibilidade (P-27).
- `tools/manualgen/src/main/kotlin/br/com/diecastcollector/manualgen/Main.kt` — grupos editoriais com os capítulos renumerados (40 Vitrine, 41 Anúncios).

**Evidências novas (não versionadas):** `build/ads-audit-5/**` e este relatório.

Nenhuma dependência foi adicionada; nenhum arquivo de banco/esquema foi alterado.

---

## 6. Testes adicionados

Detalhamento em `build/ads-audit-5/tests/resumo-testes.md`.

- **ViewModel P-27 (T01–T14, + T09b):** individual disponível/indisponível, lote todo disponível, um indisponível, vários indisponíveis, menos de 2 válidos, todos indisponíveis, cancelamento, confirmação (salvar e compartilhar), alteração após prévia, preservação de preços/fotos/ordem dos demais, ausência de anúncio inválido persistido, acervo e disponibilidade inalterados, nova tentativa após retorno da disponibilidade.
- **B-04 (parcial):** falha da gravação no repositório → erro exibido, `busy=false`, nenhum anúncio salvo, rascunho preservado; **Tentar de novo** conclui.
- **Domínio:** cálculo dos IDs ausentes na ordem do rascunho; remoção de indisponíveis preservando preços/fotos/ordem e reindexando.

---

## 7. Resultados da regressão

`build/ads-audit-5/logs/regression.log` — `./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebugAndroidTest --max-workers=1` (BUILD SUCCESSFUL):

| Módulo/tarefa | Antes (v4) | Novos | Agora | Resultado |
|---|---:|---:|---:|---|
| `:core:domain:test` | 286/286 | +2 | **288/288** | 0 falhas |
| `:core:data:testDebugUnitTest` | 518/518 | 0 | **518/518** | 0 falhas |
| `:app:testDebugUnitTest` | 440/440 | +16 | **456/456** | 0 falhas |
| `:app:assembleDebugAndroidTest` | OK | — | **OK** | APK gerado |
| **Total** | **1.244** | **+18** | **1.262** | |

Revalidação especial:
- **P-15** (rolagem de diálogos): `AdvertisementRulesTest` e UI verdes; diálogo de lote a 200% inalterado.
- **P-21** (ajuda contextual): `HelpContextualCoverageTest` verde (35 telas, 10 coberturas); manual regenerado e `ManualStampTest` verde.
- **P-23** (artes): `AdsImageWriterTest`/`AdsContentMapperTest` verdes; artes geradas na validação sem regressão visual.
- **P-24** (AndroidTest): assemble OK.
- **P-27**: 16 testes novos verdes + validação funcional.
- **F-15** (WITHDRAWN/Reativar): testes existentes verdes; bloqueio de compartilhamento inalterado.

**Observação de instabilidade (pré-existente, fora do escopo):** `FichaShareViewModelTest > dois toques em gerar nao emitem dois eventos` falhou de forma intermitente (corrida entre `generate()` e a conclusão em IO); não foi alterado e passou na reexecução. `ReportsViewModelTest` falhou uma vez sob carga paralela por tempo esgotado e também passou nas reexecuções. Recomenda-se tratar à parte.

---

## 8. Validação funcional (emulador API 36 isolado)

Log: `build/ads-audit-5/logs/P27_funcional.txt`. Capturas: `screenshots/01`–`25`.

| Passo | Resultado |
|---|---|
| 1. Criar anúncio individual válido (Audi RS6/e021, R$ 150,00) | Salvo: `7f00211b…` INDIVIDUAL, imagem 1080×1920 sem EXIF |
| 2. Lote com 3 selecionados; alterar x001 para `UNAVAILABLE` após a prévia; Salvar | Diálogo «Disponibilidade alterada» lista «Exemplar Massa 001» e pede confirmação para continuar com 2; nada salvo |
| 3. Cancelar («Voltar à seleção») | Etapa 1; rascunho com 3 itens preservado; banco inalterado |
| 4. Repetir até a etapa 4 e confirmar («Continuar sem eles») | Salvo: `39f003a1…` BATCH com e009 e e021, nessa ordem; x001 excluído; imagem salva; oferta de x001 continuou `UNAVAILABLE` |
| 5. Lote de 2 com 1 indisponível (x002) | Diálogo de lote insuficiente («precisa de ao menos 2 exemplares disponíveis»), só «Voltar à seleção»; nada salvo |
| 6. Lote de 8 exemplares e formato quadrado; Salvar | Salvo: `4a17f0ca…` BATCH com 8 itens; imagem 1080×1080 sem EXIF |

Conferência do banco (`database-diffs/db-diff.txt`):

| Tabela | Antes | Depois | Resultado |
|---|---:|---:|---|
| `exemplar` | 131 | 131 | **IGUAL** |
| `duplicate_offer` | 130 | 130 | **IGUAL** (disponibilidades alteradas para teste foram restauradas) |
| `negotiation` | 1 | 1 | **IGUAL** |
| `photo` | 129 | 129 | **IGUAL** |
| `advertisement` | 2 | 5 | +3 anúncios de teste; os 2 originais permanecem iguais |
| `advertisement_item` | 3 | 14 | +11 itens dos 3 anúncios de teste |

Imagens geradas (galeria → `generated-ads/`): `anuncio-7f00211b.jpg` (1080×1920), `anuncio-39f003a1.jpg` (1080×1920), `anuncio-4a17f0ca.jpg` (1080×1080); todas JPEG, `exif_len=0`.

---

## 9. Correções documentais

- **P-20 (manual):** corrigidos os rótulos e descrições desatualizados: atalho do Catálogo é **Anúncios** (abre **Meus anúncios**); botões **Anúncio individual** / **Anúncio em lote**; **Visualizar** abre a arte em tela cheia (visualizador), não miniatura; transições de estado no menu ⋮ / **Reativar** no cartão; lote sem máximo de exemplares (mínimo 2) e até 6 fotos na arte; nova seção de revalidação de disponibilidade; mensagens e problemas comuns atualizados; Apêndice D atualizado.
- **P-25 (manual):** capítulos renumerados — **40. Vitrine** e **41. Anúncios** — com sumário, âncoras, referências cruzadas («capítulo 40» para Vitrine, «capítulo 41» para Anúncios) e grupos editoriais do `manualgen` ajustados. O capítulo 39 (Diagnóstico e suporte) permanece.
- **P-26 (SPEC/contrato):** US4 #4 (`spec.md`) e `ui-contract.md` agora descrevem o comportamento real: anúncio Retirado não compartilha; o editor mostra o aviso de bloqueio; a lista oferece **Reativar**. O contrato também registra os rótulos reais do Catálogo/Meus anúncios (P-20).
- **P-27 (documentação):** FR-004 detalhado; contrato descreve os três caminhos do diálogo e as strings `ad_availability_*`; manual descreve o comportamento, mensagens e alternativas.

---

## 10. Matriz consolidada dos 69 cenários originais

Referência de cobertura mantida igual à v4. Status atualizado nesta rodada:

| ID | Cenário | v4 | v5 |
|---|---|---|---|
| B-07 | Alteração concorrente de disponibilidade | REPROVADO | **APROVADO** |
| P-03 | Tempo de prévia/exportação pela UI | PARCIAL | **APROVADO** (lote 8 medido; GPU por software) |
| B-01, B-02, B-03, B-06 | Compartilhamento real, API 26, modo avião, interrupção | APROVADO | **APROVADO** |
| B-04 | Falha de disco/I-O | PARCIAL | **PARCIAL** |
| B-05 | Lista com 100+ exemplares | PARCIAL | **PARCIAL** |
| R-11 | TalkBack ativo | PARCIAL | **PARCIAL** |
| R-12 | Ordem de foco com leitor de tela | PARCIAL | **PARCIAL** |
| A-01..A-06, V-01..V-14, F-01..F-17, R-01..R-10, R-13, R-14, I-01..I-08, P-01, P-02 | Demais cenários | APROVADO | **APROVADO** |

| Status (69 originais) | Quantidade | % |
|---|---:|---:|
| APROVADO | 65 | 94,2% |
| PARCIAL | 4 | 5,8% |
| REPROVADO | 0 | 0% |
| BLOQUEADO | 0 | 0% |
| NÃO EXECUTADO | 0 | 0% |

Reavaliação das parciais:
- **B-04 (PARCIAL):** acrescentado teste de falha de gravação com erro, preservação do rascunho e nova tentativa. Falha real de escrita na galeria/disco cheio continua não simulada (não se enche armazenamento do aparelho). Justificativa aceita como não impeditiva.
- **B-05 (PARCIAL):** massa de 108 exemplares funciona; lote de 8 executado de novo e medido. Consumo de memória não medido. Não existe limite máximo no lote na SPEC (apenas mínimo 2); o brief desta rodada cita «limite de oito» — **não há requisito de máximo 8**; se for desejado, é mudança de requisito e não foi aplicada.
- **R-11/R-12 (PARCIAL):** sem nova execução com TalkBack (emulador sem áudio e limite de gestos já registrados); o novo diálogo usa `AlertDialog` + `Text`/`TextButton` com o mesmo padrão dos diálogos já validados. Sem defeito comprovado.
- **P-03 (APROVADO):** lote de 8 medido (`performance/ui-summary-5.json`): entrada da etapa 4 com prévia 142,9–652,2 ms (12 quadros); troca vertical→quadrado 49,1–932,8 ms (25 quadros); salvamento na galeria ~403 ms após o toque. Individual e lote 2 da v4 permanecem (0,32–1,0 s; salvar 0,65–0,78 s). Condições: emulador API 36, GPU por software — tempos conservadores.

---

## 11. Resultado dos novos testes

| Conjunto | Testes | Resultado |
|---|---:|---|
| P-27 ViewModel (T01–T14, T09b) | 15 | 15/15 APROVADO |
| P-27 Domínio | 2 | 2/2 APROVADO |
| B-04 ViewModel | 1 | 1/1 APROVADO |
| **Total novo** | **18** | **18/18** |

Os 18 testes novos passaram junto com os 1.244 existentes (1.262 no total).

---

## 12. Pendências remanescentes

| ID | Status | Motivo / observação |
|---|---|---|
| P-27 | **RESOLVIDO** | Código, testes, validação funcional e documentação |
| P-20 | **RESOLVIDO** | Manual/contrato alinhados ao comportamento implementado |
| P-25 | **RESOLVIDO** | Capítulos 40/41, sumário, referências e manualgen |
| P-26 | **RESOLVIDO** | US4 #4 e contrato ajustados ao fluxo real (Reativar na lista) |
| B-04 | PARCIAL | Falha real de I/O na galeria/disco cheio não simulada; caminho de erro do repositório coberto por teste |
| B-05 | PARCIAL | Memória não medida; sem limite máximo no lote na SPEC («limite de oito» não é requisito) |
| R-11 / R-12 | PARCIAL | TalkBack/ordem de foco sem execução completa (limites do emulador) |
| — | Limitações | API 27/28 não testadas; WhatsApp não instalado |
| — | Observação | `FichaShareViewModelTest` intermitente (spec 037, fora do escopo) |
| — | Escopo | SPEC 038 **não** encerrada formalmente; aguarda autorização |

---

## 13. Evidências

`build/ads-audit-5/` (sem sobrescrever `build/ads-audit-3/` e `build/ads-audit-4/`):

- `logs/`: `P27_funcional.txt`, `regression.log`.
- `screenshots/`: `01`–`25` (individual, lote indisponível, cancelamento, confirmação, lote insuficiente, lote 8/P-03).
- `performance/`: `batch8_step4_frames.json`, `batch8_square_frames.json`, `batch8_save.json`, `ui-summary-5.json`.
- `generated-ads/`: `anuncio-7f00211b.jpg`, `anuncio-39f003a1.jpg`, `anuncio-4a17f0ca.jpg`.
- `database-diffs/`: `baseline.db`, `after-validation.db`, `db-diff.txt`.
- `tests/`: `resumo-testes.md`.
- `tools/`: cópia isolada do helper de UI (`uia.py`).

**Preservação dos dados:** o AVD de teste manteve íntegros `exemplar`, `duplicate_offer`, `negotiation` e `photo` (comparação idêntica à linha de base); os 2 anúncios pré-existentes permanecem iguais. As disponibilidades alteradas durante o teste (x001, x002) foram restauradas aos valores originais. Nenhum dado real do usuário foi tocado. Nenhum commit, push, merge, reset ou clean foi executado.

---

## 14. Riscos residuais

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| Teste `FichaShareViewModelTest` intermitente (spec 037) | Média | Baixo (CI) | Tratar fora do escopo (sincronização do teste ou do estado `generating`) |
| Falha real de escrita na galeria/disco cheio | Baixa | Médio | Complementar teste de I/O isolado |
| TalkBack não validado por completo | Média | Baixo-médio | Roteiro manual em aparelho físico |
| API 27/28 sem cobertura | Atual | Baixo | Criar AVDs quando exigido |
| Memória da seleção com 100+ exemplares não medida | Baixa | Baixo | Perfilamento quando necessário |
| Se «máximo de 8 exemplares» for requisito novo | — | Baixo | Requer decisão e mudança de SPEC antes de implementar |

---

## 15. Parecer final

**APROVADO COM RESSALVAS** para a SPEC 038.

- **P-27 corrigido e validado:** requisito FR-004 atendido; nenhum anúncio inválido persistido; acervo e disponibilidade preservados; testes automatizados e validação funcional aprovados.
- **Regressão aprovada:** 1.262/1.262 testes verdes; `assembleDebugAndroidTest` OK; P-15, P-21, P-23, P-24, P-27 e F-15 revalidados.
- **Documentação consistente:** P-20, P-25 e P-26 resolvidos; manual regenerado e conferido pelo carimbo.
- **Ressalvas não impeditivas:** B-04, B-05, R-11 e R-12 permanecem parciais com justificativa técnica; API 27/28 e WhatsApp não cobertos; `FichaShareViewModelTest` intermitente fora do escopo.
- **Ação necessária para liberação plena:** decidir sobre o «limite de oito exemplares» (não previsto na SPEC) e, se desejado, tratar as ressalvas acima.

Nenhum commit, push ou merge foi realizado. A SPEC 038 não foi encerrada formalmente.
