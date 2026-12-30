# Encerramento formal — SPEC 038: Gerador de Anúncios Visuais

## 1. Identificação da SPEC

- **SPEC:** 038 — Gerador de Anúncios Visuais
- **Pasta:** [`specs/038-gerador-anuncios-visuais/`](../specs/038-gerador-anuncios-visuais/)
- **Branch:** `038-gerador-anuncios-visuais`
- **Status final:** CONCLUÍDA COM RESSALVAS
- **Parecer:** APROVADO COM RESSALVAS
- **Data de encerramento:** 2026-12-27
- **Auditoria de referência:** [auditoria-gerador-anuncios-2026-12-27-v5.md](auditoria-gerador-anuncios-2026-12-27-v5.md) (v5)
- **Cobertura de execução:** 100% (69/69 cenários)
- **Taxa de aprovação:** 94,2% (65 aprovados, 4 parciais)
- **Defeitos impeditivos conhecidos:** zero

## 2. Objetivo do módulo

Permitir ao colecionador gerar artes promocionais de miniaturas disponíveis para venda ou troca (`SALE`, `TRADE`, `BOTH`), a partir das fotografias e dados já cadastrados, prontas para compartilhar por WhatsApp, Instagram e outros aplicativos. Inclui anúncio individual e em lote, preferências comerciais, modelos visuais, formatos vertical e quadrado, pré-visualização, salvamento/compartilhamento, área **Meus anúncios** e integração com **Duplicados**. Toda operação é offline e nunca altera o acervo.

## 3. Resumo das funcionalidades entregues

- Geração de anúncio individual e em lote (mínimo 2 exemplares; lote com grade de até 6 fotos e total informado).
- Modelos visuais Esportivo, Premium, Promocional e Lote; formatos Vertical (1080 × 1920) e Quadrado (1080 × 1080).
- Pré-visualização fiel à imagem final, com edição em 4 etapas e preservação do rascunho.
- Exportação para a galeria (`Pictures/DiecastCollector`) e compartilhamento pelo seletor do Android, sem EXIF e sem dados proibidos.
- Histórico e gerenciamento em **Meus anúncios**, com estados Disponível, Reservado, Negociação concluída e Retirado, reativação e bloqueio de exclusão definitiva.
- Revalidação de disponibilidade antes de gerar, salvar ou compartilhar (P-27).
- Integração de entrada a partir do detalhe do exemplar, Catálogo e Duplicados.
- Preferências comerciais persistidas em `app_setting`; ajuda contextual e manual atualizados (capítulos 40. Vitrine e 41. Anúncios).
- Rodapé e detalhes: ver [`spec.md`](../specs/038-gerador-anuncios-visuais/spec.md), [`plan.md`](../specs/038-gerador-anuncios-visuais/plan.md) e [`contracts/`](../specs/038-gerador-anuncios-visuais/contracts/).

## 4. Resultado das auditorias

| Rodada | Relatório | Resultado |
|---|---|---|
| 1ª | [auditoria-gerador-anuncios-2026-12-26.md](auditoria-gerador-anuncios-2026-12-26.md) | Reprovado com achados |
| 2ª | [auditoria-gerador-anuncios-2026-12-26-v2.md](auditoria-gerador-anuncios-2026-12-26-v2.md) | Achados P-01 a P-14 e seguintes |
| 3ª | [auditoria-gerador-anuncios-2026-12-27-v3.md](auditoria-gerador-anuncios-2026-12-27-v3.md) | Correções P-15 a P-22 |
| 4ª | [auditoria-gerador-anuncios-2026-12-27-v4.md](auditoria-gerador-anuncios-2026-12-27-v4.md) | 63 aprovados, 5 parciais, 1 reprovado (B-07/P-27); NÃO APROVADO |
| 5ª | [auditoria-gerador-anuncios-2026-12-27-v5.md](auditoria-gerador-anuncios-2026-12-27-v5.md) | **APROVADO COM RESSALVAS** |

Resultado final (v5, 69 cenários originais): 65 aprovados (94,2%), 4 parciais (5,8%), 0 reprovados, 0 bloqueados, 0 não executados.

## 5. Correções realizadas

Registradas como resolvidas:

| Identificador | Descrição |
|---|---|
| P-15 | Rolagem dos diálogos |
| P-20 | Atualização do manual |
| P-21 | Ajuda contextual |
| P-23 | Composição visual |
| P-24 | Compilação AndroidTest |
| P-25 | Numeração e referências do manual |
| P-26 | Contrato e US4 #4 |
| P-27 | Revalidação de disponibilidade |

Detalhamento técnico e evidências em: [auditoria-gerador-anuncios-2026-12-27-v5.md](auditoria-gerador-anuncios-2026-12-27-v5.md) (P-27) e [correcoes-gerador-anuncios-2026-12-26.md](correcoes-gerador-anuncios-2026-12-26.md) (P-01 a P-14). O defeito impeditivo P-27 foi corrigido e validado na v5.

## 6. Resultado da regressão

- Testes automatizados: **1.262/1.262** (`:core:domain` 288/288, `:core:data` 518/518, `:app` 456/456) e `:app:assembleDebugAndroidTest` OK.
- 18 testes novos na v5 (16 no app, 2 no domínio).
- Validação funcional em emulador API 36 aprovada; acervo (`exemplar`, `duplicate_offer`, `negotiation`, `photo`) idêntico à linha de base.
- Log e evidências: `build/ads-audit-5/logs/regression.log`.

## 7. Matriz consolidada

| Status (69 cenários) | Quantidade | Percentual |
|---|---:|---:|
| APROVADO | 65 | 94,2% |
| PARCIAL | 4 | 5,8% |
| REPROVADO | 0 | 0% |
| BLOQUEADO | 0 | 0% |
| NÃO EXECUTADO | 0 | 0% |

A matriz detalhada por cenário está na seção 10 da [auditoria v5](auditoria-gerador-anuncios-2026-12-27-v5.md).

## 8. Ressalvas aceitas

Todas não impeditivas:

- **B-04 — Falha de escrita/I/O:** falha do repositório coberta por teste automatizado; disco cheio e falha real de escrita na galeria não simulados.
- **B-05 — Desempenho com massa ampliada:** massa com mais de 100 exemplares e lote de 8 validados; consumo de memória não medido.
- **R-11 — TalkBack:** árvore de acessibilidade e elementos semânticos verificados; validação completa da experiência falada pendente.
- **R-12 — Ordem de foco:** árvore de foco e retorno após diálogo verificados; navegação manual completa com TalkBack pendente.

Cobertura complementar registrada:

- Android API 26 validada; APIs 27 e 28 não validadas individualmente.
- Compartilhamento real validado conforme evidências da auditoria.
- WhatsApp não validado especificamente.
- P-03 aprovado, incluindo lote de oito exemplares.

As ressalvas não foram convertidas em aprovações sem evidência.

## 9. Pendências externas

- `FichaShareViewModelTest` (SPEC 037): falhou de forma intermitente durante a regressão e passou na reexecução. Não constitui defeito do Gerador de Anúncios Visuais. Investigação separada registrada em [investigacao-ficha-share-viewmodel-test-2026-12-27.md](investigacao-ficha-share-viewmodel-test-2026-12-27.md): causa comprovada (corrida no teste) e correção aplicada/validada (RESOLVIDO).
- Decisão sobre eventual «limite de oito exemplares» no lote: não há requisito de máximo 8 na SPEC (apenas mínimo 2); mudança de requisito não aplicada.

## 10. Localização das evidências

- Evidências da v5: `build/ads-audit-5/` (`logs/`, `screenshots/01`–`25`, `performance/`, `generated-ads/`, `database-diffs/`, `tests/`, `tools/`).
- Evidências anteriores preservadas: `build/ads-audit-3/`, `build/ads-audit-4/`, `build/ads-correcoes-3/`.
- Relatórios e correções: `docs/auditoria-gerador-anuncios-*.md` e `docs/correcoes-gerador-anuncios-2026-12-26.md`.

## 11. Riscos residuais

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| `FichaShareViewModelTest` intermitente (SPEC 037) | Média | Baixo | Tratar separadamente no escopo da SPEC 037 |
| Falha real de escrita na galeria/disco cheio | Baixa | Médio | Complementar teste de I/O isolado |
| TalkBack não validado por completo | Média | Baixo-médio | Roteiro manual em aparelho físico |
| API 27/28 sem cobertura | Atual | Baixo | Criar AVDs quando exigido |
| Memória da seleção com 100+ exemplares não medida | Baixa | Baixo | Perfilamento quando necessário |

## 12. Parecer de encerramento

**APROVADO COM RESSALVAS.** A SPEC 038 é formalmente encerrada como **CONCLUÍDA COM RESSALVAS**.

- Defeitos impeditivos conhecidos: zero. P-27 corrigido e validado.
- Regressão automatizada aprovada (1.262/1.262) e validação funcional aprovada.
- Documentação consistente entre spec, plano, tarefas, contrato, manual, ajuda contextual, auditoria v5 e este registro de ressalvas.
- Ressalvas B-04, B-05, R-11 e R-12 permanecem parciais com justificativa técnica e são aceitas como não impeditivas.
- Nenhum código de produção, teste ou dado real foi alterado nesta etapa de encerramento.

## 13. Correção de navegação Wizard (2026-12-27)

Após o encerramento, foi aplicada uma correção de navegação sem alterar as funcionalidades da SPEC 038:

- Editor mantido como rota única com etapas internas.
- `finished` passou a sinalizar apenas salvamento bem-sucedido; sucesso retorna à origem com «Anúncio salvo.».
- Compartilhamento permanece na etapa 4 (limitação documentada do Android).
- Sem X no cabeçalho; seta Voltar e Voltar do Android retornam à etapa anterior (ou à origem na etapa 1); botão Cancelar no rodapé nas quatro etapas, com confirmação «Descartar alterações?» quando há alterações pendentes.
- `discardDraft()` limpa rascunho temporário; guardas evitam salvamento/compartilhamento duplicado.
- Testes do ajuste de UX: `AdEditorViewModelTest` e `AdEditorNavigationTest` (10/10 no API 36 e 10/10 no API 26); unitários `feature.ads.*` verdes.

### Validação final (2026-12-28)

- Suíte unitária completa: **1.271/1.271** aprovados (`:core:domain` 288, `:core:data` 518, `:app` 465).
- Instrumentados no API 36: **21/21** aprovados — `AdEditorNavigationTest` 10, `FichaShareSheetTest` 7, `FichaShareWindowTest` 4.
- Instrumentados no API 26: **21/21** aprovados — mesmos 21 casos.
- Builds: `:app:assembleDebug` e `:app:assembleDebugAndroidTest` OK.
- Validações automáticas de acessibilidade/UX: sem X no cabeçalho, Cancelar com alvo ≥ 48 dp nas quatro etapas, confirmação «Descartar alterações?», seta Voltar, temas claro/escuro e cabeçalho sem sobreposição nas classes de janela testadas.
- Pendências manuais declaradas: TalkBack completo (R-11), ordem de foco completa (R-12) e revisão visual manual em aparelho físico.
- Evidências do ajuste de UX (2026-12-28): `build/audit-038-ux/` (`unit.log`, `api36.log`, `api26.log`).

## 14. Data de encerramento

2026-12-27.

## 15. Revisões documentais autorizadas — Opção B (2026-12-28)

A pedido do responsável, foram aplicadas apenas revisões documentais na SPEC 038 (e na
SPEC 007) para registrar a integração de anúncios com negociações da SPEC 039: ações antigas
**Negociação concluída** e **Retirar** removidas da interface, estados do anúncio renomeados
para **Encerrado**/**Retirado**, motivo de encerramento e histórico. Nenhum requisito novo
foi alterado.
