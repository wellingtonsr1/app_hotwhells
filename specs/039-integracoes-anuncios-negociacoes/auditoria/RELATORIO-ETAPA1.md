# Relatório da Etapa 1 — Auditoria da SPEC 039

Data: 2026-12-29. Escopo: análise estática, inventário funcional e planejamento de testes. Nenhum código, spec, banco, migração ou teste foi alterado; nenhum commit/push/merge foi feito. Alterações locais preservadas.

## 1. Resumo executivo

A implementação da SPEC 039 está presente no working tree (não commitada) sobre `main` (`fd7446e`), com banco v7, migração 6→7, tabela `advertisement_closure`, hook transacional em `closeSale`/`closeTrade`, encerramento por motivo, validações de reativação/compartilhamento, backup/restauração, diálogos e documentação. Todos os 62 itens de `tasks.md` estão marcados [x] e há registros de suíte unitária e instrumentada verdes (778/778 instrumentados em 2026-12-29, antes do último ajuste visual do diálogo).

A auditoria mapeou **250 cenários** em 19 áreas (5 áreas de requisitos/regras de negócio, 10 de cobertura funcional/interface, 4 transversais). Na análise estática: 144 cobertos por testes existentes, 82 parciais, 10 manuais pendentes, 9 sem cobertura e 5 divergentes. Foram identificados 15 problemas de implementação/rastreabilidade, 8 divergências documentais e 10 riscos. Nenhum bloqueio técnico foi encontrado; os pontos de maior atenção são: tipo de negociação ativa divergente do motivo escolhido (P-002), «movimentação financeira» sem evidência (P-011), caminho antigo de encerramento sem motivo ainda no ViewModel (P-001), rollback de `closeAd`/reativação sem teste (P-012) e fluxos instrumentados ausentes de Trocado/lote/troca pela ficha (P-015).

## 2. Estado encontrado

- Branch `main`, commit `fd7446e`; 86 entradas no working tree (69 modificados, 17 novos, incluindo toda a pasta da SPEC 039, `AdClosureDialogs.kt`, `ClosureEntity`, schema 7 e testes novos).
- Banco v7 (`AppDatabase.VERSION = 7`); migrações 1→7; `DatabaseModule` registra `MIGRATION_6_7`; schema `7.json` presente.
- Backup inclui `advertisement_closure`; restauração sanitiza vínculo inválido de negociação com aviso.
- Emulador `emulator-5554` (AVD `diecast_test`) ativo; `adb` e JDK 17 em `.tools/`.
- Registros de teste anteriores: unitários verdes (2026-12-29); instrumentados 778/778 verdes (2026-12-29); classes de anúncios reexecutadas após ajuste do diálogo (com 1 timeout transitório em `AdClosureFlowTest.desistiDeVender...`, aprovado ao repetir isolado).

## 3. Inventário funcional

- **Anúncios individuais**: criar (oferta disponível), editar, visualizar arte, reservar, marcar disponível, encerrar por 4 motivos, reativar, compartilhar, ver histórico.
- **Anúncios em lote**: criar/editar com 2+ itens, encerrar por Vendido/Trocado com seletor de item `OWNED`, Desisti/Outro, reativar bloqueado se item fora do acervo, compartilhar com validação, histórico.
- **Encerramento**: diálogo de motivo (4 opções + Cancelar + Continuar) → confirmação com consequências → para Vendido/Trocado, controle de lote → tela de negociação existente (modo venda/troca) → conclusão → retorno a Meus anúncios com mensagem; para Desisti/Outro, gravação direta via `closeAd`.
- **Negociação/venda/troca**: abertura, reserva, conclusão pela ficha/Duplicados/anúncio, cancelamento; hook único `closeSale`/`closeTrade` encerra todos os anúncios ativos do exemplar com motivo, data e vínculo; exemplar `SOLD`/`TRADED`.
- **Desistência/outro motivo**: `WITHDRAWN`, exemplar e oferta inalterados, sem negociação/financeiro/evento; descrição obrigatória e limitada a 200 para Outro motivo.
- **Histórico/legado**: `advertisement_closure` append-only; legado e registros antigos exibem «Motivo não informado» sem data/vínculo; reativação limpa campos atuais e mantém histórico.
- **Persistência/backup**: migração 6→7 aditiva sem backfill; backup/restauração preservam novos campos, vínculos e itens; backup antigo restaura como legado; vínculo inválido anulado com aviso em substituir e mesclar.
- **Interface/ajuda**: Meus anúncios sem ações antigas; tela de negociação com contexto de encerramento; manual cap. 41 e ajuda contextual atualizados; ações antigas «Negociação concluída»/«Retirar» fora do menu, porém o ViewModel mantém o caminho antigo (P-001).

## 4. Matriz completa de cenários

Ver `MATRIZ-TESTES.md` — 250 cenários (`T039-001` a `T039-250`) com requisito, pré-condição, ação, resultado esperado, etapa e status. Resumo por área:

| Área | Faixa de IDs | Cenários |
|---|---|---|
| A. Diálogo e seleção de motivo | T039-001 a 024 | 24 |
| B. Vendido pelo anúncio | T039-025 a 048 | 24 |
| C. Trocado pelo anúncio | T039-049 a 066 | 18 |
| D. Integração inversa (ficha/Duplicados) | T039-067 a 080 | 14 |
| E. Desisti de Outro motivo | T039-081 a 096 | 16 |
| F. Lote | T039-097 a 114 | 18 |
| G. Reativação | T039-115 a 130 | 16 |
| H. Compartilhamento | T039-131 a 148 | 18 |
| I. Transação, idempotência e concorrência | T039-149 a 166 | 18 |
| J. Persistência, migração, legado e histórico | T039-167 a 186 | 20 |
| K. Backup e restauração | T039-187 a 198 | 12 |
| L. Interface, navegação, acessibilidade e responsividade | T039-199 a 224 | 26 |
| M. Documentação, ajuda e preservação | T039-225 a 232 | 8 |
| N. Regressão, arquitetura e desempenho | T039-233 a 244 | 12 |
| O. Auditoria, logs e riscos | T039-245 a 250 | 6 |

Status na análise estática: Coberto 144, Parcial 82, Manual pendente 10, Ausente 9, Divergente 5. Cenários sem cobertura: T039-028 (movimentação financeira), 058/059 (Trocado instrumentado), 075 (troca pela ficha instrumentada), 096 (rollback closeAd), 112 (lote instrumentado), 130 (rollback reativação), 164 (concorrência), 227 (README). Divergentes: 035 (negociação ativa de outro tipo), 089 (GAVE_UP com descrição), 142 (bloqueio por status em memória), 179 (vínculo sem valor no histórico), 182 (data do encerramento na venda).

## 5. Verificação das 14 regras de negócio obrigatórias

| # | Regra | Situação | Evidência/observação |
|---|---|---|---|
| 1 | Centralização no domínio/repositório | Atende (com ressalva) | Regras puras em `AdvertisementRules`; persistência em `AdvertisementRepositoryImpl` e `NegotiationRepositoryImpl`; UI valida descrição e bloqueia status em memória (P-005, P-014) |
| 2 | Dois caminhos de encerramento | Atende | Encerrar anúncio → negociação existente; conclusão pela ficha/Duplicados → mesmo hook |
| 3 | Encerramento automático após venda/troca | Atende | `closeActiveAdsForExemplar` na mesma transação; testes de dados cobrem AVAILABLE/RESERVED e outros exemplares |
| 4 | Preservação dos demais exemplares do lote | Atende | Testes de dados; composição `advertisement_item` preservada; instrumentado de conclusão ausente |
| 5 | Desistência sem movimentação financeira | Atende | Testes verificam ausência de negociação/evento/oferta alterada; «financeiro» não verificado como entidade (P-011) |
| 6 | Cancelamento sem efeitos colaterais | Atende | Cancelar diálogos/negociação sem gravar; coberto em VM/dados; UI parcial |
| 7 | Prevenção de duplicidade | Atende (parcial) | `row_version`, `activeNegotiation`, busy/working; sem teste de concorrência simultânea |
| 8 | Validação da situação real dos exemplares | Atende | `itemsWithExemplar` + `canReactivate`/`canShare`/`closureTargets`; sem N+1 (teste de performance) |
| 9 | Bloqueio de compartilhamento | Atende (parcial) | Todas as entradas mapeadas (lista/editor/gerador); texto/específicos e Reativar no editor parciais (P-005–P-008) |
| 10 | Reativação só com todos OWNED | Atende | Domínio + repositório + UI; lote específico a confirmar em E2 |
| 11 | Preservação do histórico legado | Atende | Campos nulos, sem backfill, «Motivo não informado»; teste de legado |
| 12 | «Motivo não informado» | Atende | Cartão e histórico; título e data não inventados |
| 13 | Migração 6→7 | Atende | `MIGRATION_6_7` aditiva + `MigrationTest` (v6→v7, cadeia, FKs, índices parciais); sem downgrade |
| 14 | Remoção das ações antigas da interface | Atende na UI (ressalva no VM) | `statusTransitions` não oferece CLOSED/WITHDRAWN; porém `onRequestStatus(CLOSED)`/`confirmClosed` e diálogo «Negociação concluída» seguem no VM/tela (P-001) |

## 6. Requisitos sem cobertura (ou cobertura parcial relevante)

- FR-601/602/636/638: negativos de UI (ações antigas ausentes, CLOSED/WITHDRAWN sem Encerrar, Cancelar/Voltar no diálogo, paisagem/tema/dobra/TalkBack).
- FR-603/SC-601: movimentação financeira (P-011); fluxo instrumentado de Trocado e de lote concluídos.
- FR-609: negociação ativa de tipo divergente (P-002).
- FR-622/623: revalidação de status no repositório para encerrados, Reativar no editor, mensagens com exemplar/status.
- FR-625: valor no vínculo do histórico.
- FR-628: demais cenários de vínculo (anúncio e `advertisement_closure` na mesma restauração), aviso na UI.
- FR-630/SC-604: rollback de `closeAd` e reativação; concorrência simultânea.
- FR-637/638: paisagem, dobra, tema claro/escuro, TalkBack manual, contraste.
- FR-639: README sem menção à 039; `manualgen`/índice a confirmar.
- NFR-607: testes de auditoria/logs.

## 7. Riscos identificados

Ver `PROBLEMAS.md` — R-01 a R-10. Principais: divergência de motivo/mensagem com negociação ativa de outro tipo (R-01); caminho antigo de encerramento sem motivo (R-02); classificação de erros por texto (R-03); definição de movimentação financeira (R-04); rollback incompleto (R-05); fluxos instrumentados ausentes (R-06); acessibilidade/responsividade manual (R-07); estado em memória no compartilhamento (R-08); reconciliação documental (R-09); alterações não commitadas (R-10).

## 8. Divergências documentais e de implementação

- Documentais: descrição em `GAVE_UP` (data-model/spec x data-contract/R-039-05); definição de «movimentação financeira»; `closed_at` da venda; nomes de strings do ui-contract; histórico sem valor do vínculo; status de `spec.md` ainda «aguardando autorização de implementação»; tarefas [x] sem evidência completa (D-01 a D-08).
- Implementação: P-001 a P-015 em `PROBLEMAS.md`.

## 9. Pré-requisitos para a Etapa 2

1. Autorização expressa do responsável para iniciar a Etapa 2.
2. Confirmar o escopo da Etapa 2 (proposta: execução da suíte unitária/dados/ViewModel e validação dos cenários E2; E3/E4 nas etapas seguintes).
3. Ambiente: `JAVA_HOME=$PWD/.tools/jdk-17`; emulador `emulator-5554` ativo para as etapas seguintes.
4. Decidir como tratar os achados P-001 a P-015 na Etapa 2: apenas registrar evidência/confirmar lacunas ou corrigir somente se autorizado (a Etapa 1 não corrige).
5. Confirmar com a SPEC 007 a definição de movimentação financeira (P-011).
6. Manter as alterações locais intactas e não commitar sem autorização.

## 10. Encerramento

Arquivos de controle gravados em `specs/039-integracoes-anuncios-negociacoes/auditoria/`: `PROGRESSO.md`, `RETOMADA.md`, `MATRIZ-TESTES.md`, `EVIDENCIAS.md`, `PROBLEMAS.md`, `RELATORIO-ETAPA1.md`. Cenários identificados: **250**. Ponto de continuidade: `RETOMADA.md`. Etapa 1 concluída; aguardando autorização expressa para a Etapa 2.
