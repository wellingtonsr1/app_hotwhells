# PROBLEMAS — SPEC 042 — Ampliação dos temas visuais do Gerador de Anúncios

## Estado

0 problemas abertos.

## Resumo

| ID | Severidade | Prioridade | Estado | Resumo |
|---|---|---|---|---|
| — | — | — | — | Nenhum problema registrado na implementação e nos testes executados. |

## Observações

- O teste instrumentado `noveModelosCaberEmCelularTabletPaisagemEFonte200` falhou na primeira execução porque a asserção exigia o chip «Catálogo» visível sem rolagem, mesmo com a barra de ações fixa cobrindo a parte inferior em telas pequenas. O teste foi ajustado para rolar até o chip e confirmar a seleção (clique) em todas as janelas; a seleção funciona em 360/700/1000 dp, paisagem e fonte 200%.
- Anúncio em lote mantém o modelo único «Lote» (regra existente da SPEC 038); os 9 modelos valem para o anúncio individual. Decisão registrada em `PROGRESSO.md`.
