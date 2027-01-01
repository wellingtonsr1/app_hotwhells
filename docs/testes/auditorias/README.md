# Auditorias AFTC

Índice das auditorias do projeto. O procedimento está em [`../procedimentos/aftc/README.md`](../procedimentos/aftc/README.md).

Cada auditoria nova fica em `docs/testes/auditorias/<identificador-da-feature>/` com `PROGRESSO.md`, `MATRIZ-TESTES.md`, `EVIDENCIAS.md`, `PROBLEMAS.md`, `RETOMADA.md` e `RELATORIO-FINAL.md`.

## Auditorias neste diretório

| Auditoria | Caminho | Situação |
|---|---|---|
| SPEC 042 — Temas visuais dos anúncios | [`042-temas-visuais-anuncios/`](042-temas-visuais-anuncios/) | Implementação concluída (2027-01-01): 9 modelos (18 combinações) com evidências visuais; JVM completo e instrumentados de anúncios verdes; sem problemas abertos |
| SPEC 041 — Movimentação em lote de exemplares | [`041-movimentacao-lote-exemplares/`](041-movimentacao-lote-exemplares/) | Auditoria concluída e revalidada (2027-01-01): 93/93 `APROVADO`; `APROVADA` (`P-001` e `P-002` corrigidos/revalidados); relatório final com adendo |
| SPEC 040 — Comprovantes de vendas e trocas | [`040-comprovantes-vendas-trocas/`](040-comprovantes-vendas-trocas/) | Concluída, revalidada e fechada (2026-12-30) — classificação `APROVADA COM RESSALVAS` (68/68 cenários aprovados; problemas corrigidos; ressalva de áudio do TalkBack); estado verificado em 2026-12-31 (HEAD `9fb077c`): sem alterações na SPEC 040 desde o fechamento (`EV-016`) |
| SPEC 038 — Gerador de anúncios visuais | [`038-gerador-anuncios-visuais/`](038-gerador-anuncios-visuais/) | Rodada 1 encerrada em 2026-12-31 (`APROVADA`, 73/73; `P-001`…`P-005` `REVALIDADO_OK`). Rodada 2 concluída e revalidada em 2027-01-01 após a SPEC 042: 84/84 `APROVADO`; `P-006` corrigido e revalidado (`EV-034`); classificação `APROVADA`; relatório da rodada 2 no `RELATORIO-FINAL.md` |

## Auditorias existentes fora deste diretório (somente referência, sem recriação)

| Auditoria | Caminho original | Situação |
|---|---|---|
| SPEC 039 — Integração de anúncios com negociações | [`specs/039-integracoes-anuncios-negociacoes/auditoria/`](../../../specs/039-integracoes-anuncios-negociacoes/auditoria/) | Auditoria original concluída (4 etapas, 2026-12-29, `APROVADA COM RESSALVAS`); nova rodada de revalidação concluída em 2026-12-31 — `APROVADA COM RESSALVAS` (165 `APROVADO`, 0 `REPROVADO`, 76 `PARCIAL`, 9 `NÃO EXECUTADO`; P-018 corrigido e revalidado; relatório: Adendos 5 e 6) |
| SPEC 038 — Gerador de anúncios visuais | [`docs/auditoria-gerador-anuncios-2026-12-27-v5.md`](../../auditoria-gerador-anuncios-2026-12-27-v5.md) | Concluída (formato anterior) |
| Regressão SPEC 037 | [`docs/auditoria-regressao-spec-037-2026-12-27.md`](../../auditoria-regressao-spec-037-2026-12-27.md) | Concluída (formato anterior) |

Os arquivos originais não são movidos nem sobrescritos. Para retomar uma delas com o AFTC, seguir `05-retomada.md` e usar o local original.
