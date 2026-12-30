# Research: Integração de anúncios com negociações (SPEC 039)

Decisões tomadas no planejamento a partir da spec aprovada, do relatório de análise e do código atual (`main`, `fd7446e`). Não há `NEEDS CLARIFICATION` pendente: D-603 é adotada como 200 caracteres (proposta da spec aprovada) e D-605 é resolvida nesta fase.

## R-039-01 — Modelo de motivo e legado

- **Decision**: criar `enum class AdClosureReason { SOLD, TRADED, GAVE_UP, OTHER }` no domínio. A ausência de motivo (legado, incluindo registros de ações antigas) é representada por `NULL` no banco e `null` no domínio, exibida como «Motivo não informado». Não criar valor de enum sentinela.
- **Rationale**: Art. I.9 (desconhecido como `NULL`/estado explícito); evita migrar ou inventar motivo para anúncios existentes; mantém o enum com os quatro motivos de negócio.
- **Alternatives considered**: valor `LEGACY`/`UNKNOWN` no enum (polui regras e pode ser confundido com motivo real); backfill de `CLOSED` como `OTHER` (inventa informação, proibido).

## R-039-02 — Persistência: migração 6 → 7 e histórico append-only

- **Decision**: `AppDatabase.VERSION = 7` com `MIGRATION_6_7` aditiva:
  - `advertisement`: `closure_reason TEXT`, `closure_description TEXT`, `closed_at INTEGER`, `closed_negotiation_id TEXT REFERENCES negotiation(id) ON DELETE SET NULL` (+ índice).
  - nova tabela `advertisement_closure` (`id` PK, `ad_id` FK CASCADE, `reason`, `description`, `closed_at`, `negotiation_id` FK SET NULL) para histórico append-only.
  - nenhum backfill; linhas existentes ficam com colunas nulas.
- **Rationale**: atende FR-624 a FR-627 e FR-626 (reativar e encerrar de novo sem apagar registro); segue o padrão das migrações 1→2…5→6 (índice parcial de `variant`/raridade removido antes da validação e recriado no callback). `ON DELETE SET NULL` preserva o encerramento se uma negociação deixar de existir; negociação nunca é excluída no app.
- **Alternatives considered**: só colunas em `advertisement` (perde histórico ao reativar/encerrar de novo); tabela só de histórico sem colunas atuais (exige join em toda lista e filtro).

## R-039-03 — Transação única e um só fluxo de venda/troca

- **Decision**: estender `NegotiationRepositoryImpl.closeSale` e `closeTrade` (dentro do `transactionRunner.inTransaction` existente) com um helper interno que busca todos os anúncios ativos (`AVAILABLE`/`RESERVED`) vinculados ao exemplar negociado via `advertisement_item`, atualiza cada anúncio para `CLOSED` com motivo/data/vínculo e `row_version`, e insere `advertisement_closure`. Se algum anúncio ativo não puder ser atualizado (corrida), lança `DomainError.StaleWrite` e a transação inteira faz rollback. Nenhum método novo de venda/troca é criado.
- **Rationale**: FR-610 a FR-612, FR-630 a FR-634; garante ausência de anúncio ativo residual e elimina divergência entre encerrar pelo anúncio e pela ficha. O lançamento financeiro existente (aquisições/vendas conforme fluxo atual) permanece inalterado.
- **Alternatives considered**: hook na camada de ViewModel depois de `closeSale` (não atômico; viola R-602); novo caso de uso de venda/troca (duplicidade, proibido por FR-632).

## R-039-04 — Encerramento pelo anúncio: reutilizar tela/rota de negociação

- **Decision**: **Vendido** e **Trocado** não abrem segunda tela de negociação. `AdsList` coleta motivo (e exemplar no lote) e confirma consequências; navega para a rota existente `duplicates/{exemplarId}/negotiation` com argumentos opcionais `adId` e `closeReason` (`SOLD`/`TRADED`, ver contrato). `NegotiationViewModel` lê os argumentos, pré-seleciona o tipo (`SALE`/`TRADE`), mostra contexto de encerramento e reaproveita a negociação ativa se existir (Q3); sem negociação ativa, usa o fluxo existente de abertura na própria tela e conclui com o diálogo existente. Após sucesso com `adId`, retorna a `ads` com mensagem de sucesso; cancelar/Voltar retorna sem gravar.
- **Rationale**: FR-603/604/609, Q3 e FR-636; nenhuma rota nova, nenhuma lógica de negócio duplicada; a tela existente já bloqueia dupla negociação ativa e já concentra abertura, conclusão e cancelamento.
- **Alternatives considered**: diálogo de venda/troca dentro de Meus anúncios (duplicaria formulários e regras); rota nova de encerramento (duplicaria fluxo, proibido).

## R-039-05 — Encerramento sem negociação (Desisti/Outro)

- **Decision**: novo método `AdvertisementRepository.closeAd(adId, reason, description, expectedRowVersion)` limitado a `GAVE_UP` e `OTHER`; transação atualiza o anúncio para `WITHDRAWN`, grava motivo/descrição/data/hora (data/hora para esses dois motivos) e insere `advertisement_closure`. `OTHER` exige descrição não vazia até 200 caracteres; `GAVE_UP` não aceita descrição (ou ignora/normaliza para nulo). Não toca exemplar, oferta, negociação nem financeiro; não encerra outros anúncios do mesmo exemplar.
- **Rationale**: FR-605/606; separa claramente intenção comercial de saída do acervo e reduz superfície de erro.
- **Alternatives considered**: reutilizar `updateStatus` para tudo (não registraria motivo/data/histórico e misturaria ações antigas com novo fluxo).

## R-039-06 — Ações antigas removidas e dados legados

- **Decision**: as ações antigas **Negociação concluída** (`CLOSED`) e **Retirar** (`WITHDRAWN`) são removidas da interface (Q1/Q2 revisadas na Opção B, 2026-12-28). Registros já existentes criados por essas ações ou por versões anteriores permanecem com os campos de encerramento nulos e são exibidos como «Motivo não informado». `updateStatus` continua aceitando apenas reservar/marcar disponível e a reativação validada; não há mais caminho de interface que grave `CLOSED`/`WITHDRAWN` sem motivo, data e histórico. Reativar limpa apenas os campos de encerramento atuais; o histórico em `advertisement_closure` não é apagado.
- **Rationale**: Q1/Q2 revisadas; FR-601/FR-624/FR-625/FR-626; evita ação redundante na interface e mantém compatibilidade apenas dos dados históricos.
- **Alternatives considered**: manter as duas ações antigas ao lado de «Encerrar anúncio» (rejeitado na revisão de 2026-12-28 por redundância); gravar linha de histórico com campos nulos (complexidade sem requisito).

## R-039-07 — Reativação e compartilhamento no domínio/persistência

- **Decision**:
  - Regras puras em `AdvertisementRules` (ou `AdClosureRules` no mesmo módulo): `canReactivate(exemplars)` e `canShare(status, exemplars)` retornam motivo de bloqueio tipado (`NOT_OWNED`, `MISSING`, `NOT_ACTIVE`, etc.).
  - `AdvertisementRepositoryImpl.updateStatus`: quando o alvo é `AVAILABLE` e o estado atual é `CLOSED`/`WITHDRAWN`, consulta todos os itens/exemplares em uma query e bloqueia com `DomainError.Validation` em pt-BR se qualquer exemplar não existir ou não estiver `OWNED`; reativação permitida limpa os campos de encerramento atuais na mesma transação. `RESERVED → AVAILABLE` mantém o comportamento atual.
  - `AdvertisementRepository.validateShare(adId)`: consulta o anúncio e todos os itens/exemplares em uma query; exige `AVAILABLE`/`RESERVED` e todos os exemplares existentes e `OWNED` (Q4). É chamado imediatamente antes de compartilhar em `AdsListViewModel.onShare` e `AdEditorViewModel.runFinal(share=true)`, após a revalidação de disponibilidade existente e antes de renderizar/abrir o seletor. Em falha, não renderiza nem abre o seletor; mensagem em pt-BR.
- **Rationale**: FR-617 a FR-623, SC-606/607; validação não depende do estado visual; consulta única por operação evita N+1.
- **Alternatives considered**: validar só no ViewModel/UI (viola FR-618/FR-622); bloquear só por status do anúncio (não detecta exemplar vendido/trocado/arquivado/ausente).

## R-039-08 — Anúncio de lote

- **Decision**: no encerramento por **Vendido/Trocado** de lote, `AdsList` mostra seletor de exemplar apenas com itens `OWNED` e aviso de que o anúncio inteiro será encerrado e os demais exemplares permanecem. O exemplar escolhido é o da rota de negociação; o hook transacional fecha o anúncio de lote inteiro (uma linha `advertisement`) e não altera `advertisement_item` nem os demais exemplares. Se nenhum item estiver `OWNED`, bloqueia. Sem lote, o único item é o alvo.
- **Rationale**: FR-613 a FR-616; BR-605; a composição histórica do lote não muda.
- **Alternatives considered**: encerrar itens individualmente (o anúncio não tem estado por item; proibido); clonar lote com restantes (cria anúncio novo e duplica dados, fora do escopo).

## R-039-09 — Backup/restauração (Q5)

- **Decision**: incluir `advertisement_closure` em `DatabaseSchema.TABLES`, `EXPORT_TABLES` e `MERGE_ORDER` (depois de `advertisement` e `negotiation`) e `ReportEntity.canonical` (`advertisementClosures` = «Encerramentos de anúncio»). Na restauração:
  - Validação do pacote: `PRAGMA foreign_key_check` do banco do backup; violações restritas a `advertisement.closed_negotiation_id` e `advertisement_closure.negotiation_id` para `negotiation` inexistente não invalidam o pacote: o vínculo é anulado na cópia de trabalho e vira aviso (`BackupValidationItem` WARN) que entra em `RestoreReport.warnings`.
  - Mesclagem: em `mergeRow`, se o pai `negotiation` não existir no backup para essas colunas, a coluna é anulada e o registro é inserido (não descartado nem adiado para sempre), com aviso contabilizado.
  - Backup antigo (≤ 6 ou sem a tabela): mescla só tabelas existentes; Room aplica `MIGRATION_6_7` no banco restaurado; anúncios viram legado nulo. Nenhum dado é perdido silenciosamente.
- **Rationale**: FR-628, SC-609, Q5; segue o mecanismo de mesclagem/validação existente em `FileBackupService`.
- **Alternatives considered**: bloquear restauração (rejeitado em Q5); manter vínculo inválido (rejeitado em Q5; quebraria FK).

## R-039-10 — Interface, acessibilidade, responsividade e ajuda

- **Decision**: criar componentes compartilhados em `feature/ads/AdClosureDialogs.kt` (seleção de motivo, descrição de outro motivo, seletor de lote com aviso, confirmação, histórico de encerramentos) seguindo os diálogos MD3 existentes (`AlertDialog`/folhas modais), com `AdTags` novos para testes. Reutilizar `AppActionButton`/padrão de cartão existente. Textos em `strings.xml`. Ajuda contextual e manual atualizados ao final; `HelpContextualCoverageTest` cobre os novos textos. **Não alterar** SPEC 007/038 nesta implementação sem autorização explícita (FR-640); registrar as revisões propostas na spec 039.
- **Rationale**: FR-635 a FR-639; Art. IV e VII; evita duplicação de diálogos entre lista e negociação.
- **Alternatives considered**: diálogos locais em cada tela (duplicação); nova tela de histórico (desnecessária; diálogo na lista já atende FR-625).

## R-039-11 — D-603 e D-605

- **Decision**: adotar **200 caracteres** para a descrição de **Outro motivo** (obrigatória) e para descrição complementar opcional; constante em `AdvertisementRules` (`MAX_CLOSURE_DESCRIPTION = 200`). A apresentação do encerramento pelo anúncio reutiliza a rota/tela de negociação existente com argumentos opcionais e componentes de diálogo compartilhados (R-039-04/10).
- **Rationale**: proposta da spec aprovada; fecha as pendências D-603 e D-605 sem nova rodada de esclarecimento.
- **Alternatives considered**: limite diferente (sem justificativa); tela dedicada de encerramento (duplicaria fluxo e foi rejeitada por D-605 na spec).
