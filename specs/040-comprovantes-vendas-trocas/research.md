# Research: Emissão Opcional de Comprovantes de Vendas e Trocas

**Feature**: `040-comprovantes-vendas-trocas` | **Data**: 2026-12-30 | **Spec**: [spec.md](./spec.md)

**Status**: decisões D-040-01…D-040-16 **APROVADAS integralmente em 2026-12-30**; as recomendações técnicas foram adotadas. Nada foi implementado; `plan.md`/`tasks.md` ainda não foram criados e aguardam autorização expressa.

## Base analisada

| Área | Evidência verificada | Consequência para a SPEC |
|---|---|---|
| Negociação | `NegotiationEntity`/`NegotiationEventEntity`; `NegotiationRepositoryImpl.closeSale/closeTrade`; `NegotiationScreen`/`NegotiationViewModel` | Uma negociação = 1 exemplar + recebido opcional na troca; sem lote/misto; sem forma de pagamento/desconto/valor unitário/pagador; `amount` é «Valor discutido»; venda exige valor; cancelar só ativo; concluída é imutável no app |
| Histórico | `NegotiationHistoryScreen` por exemplar dentro da tela de negociação | Ação de comprovante entra no histórico existente; não há histórico global |
| Anúncios | SPEC 038/039; `AdvertisementClosureEntity`; hook `closeActiveAdsForExemplar` | Em lote, só o negociado muda de estado; comprovante não altera anúncios |
| Financeiro | `FinanceDao.observeDisposals`, `FinanceRepositoryImpl` | Leitura derivada de `negotiation`; emissão não cria lançamento |
| Banco | `AppDatabase.VERSION = 7`; 31 entidades; `AppSettingEntity` chave/valor; `FileBackupService` | Migração 7→8 se aprovada; preferências em `app_setting`; backup inclui DB + `images/` referenciadas por `photo.path` |
| Fotos | `PhotoEntity.path` relativo a `filesDir`; `ImageStore` | Snapshot de foto exige cópia privada se preservação histórica rigida for aprovada |
| Exportação | `PdfReportWriter` (PDF 1.4 manual, WinAnsi, sem imagens), `PdfLabelWriter`; `ReportExport` SAF; `LabelPrint` `PrintManager`; `AdImageSaver` `MediaStore`; `AdShareLauncher`/`FichaShareLauncher` `FileProvider` | Reaproveitar padrões nativos e SAF/MediaStore/FileProvider; avaliar renderer com imagens |
| Configurações/ajuda | `SettingsScreen`; `Help*`; `docs/manual`; AFTC em `docs/testes/` | Nova seção **Ajustes → Comprovantes**; manual/ajuda contextual na implementação; futura AFTC usa cenários da spec |

## Decisões aprovadas em 2026-12-30

| ID | Decisão | Status |
|---|---|---|
| D-040-01 | Snapshot na conclusão; legado na primeira emissão | Aprovada |
| D-040-02 | Regenerar PDF/PNG sob demanda | Aprovada |
| D-040-03 | UUID estável, 1 comprovante por negociação, revisões numeradas | Aprovada |
| D-040-04 | Cópia imutável da foto com checksum no snapshot | Aprovada |
| D-040-05 | Legado com snapshot `LEGACY_AT_EMISSION` e aviso | Aprovada |
| D-040-06 | Código de exibição derivado do UUID (`CP-` + 12 hex) | Aprovada |
| D-040-07 | Omitir campos financeiros ausentes; não alterar negociação | Aprovada |
| D-040-08 | Sem dependência nova; APIs nativas de PDF/PNG | Aprovada |
| D-040-09 | PNG extenso em imagens sequenciais numeradas | Aprovada |
| D-040-10 | Backup inclui tabelas, fotos de snapshot e logotipo; exclui exportados/cache | Aprovada |
| D-040-11 | Migração aditiva 7 → 8 | Aprovada |
| D-040-12 | Preferências em `app_setting`; logotipo validado/limitado | Aprovada |
| D-040-13 | Não criar modalidade de lote/mista; suportar N itens | Aprovada |
| D-040-14 | Impressão nativa com PDF gerado | Aprovada |
| D-040-15 | PDF via SAF; PNG via `MediaStore` com tratamento Android 8–9 | Aprovada |
| D-040-16 | Constituição inalterada; sem dependência nova | Aprovada |

## Decisões propostas (detalhamento)

### D-040-01 — Momento do snapshot histórico

| Alternativa | Vantagens | Desvantagens | Impacto/risco |
|---|---|---|---|
| A. Criar snapshot na **conclusão** da negociação (recomendada) | Cumpre «dados no momento em que ocorreu»; foto/dados congelados antes de qualquer edição; legado continua com fallback | Altera a transação de conclusão (nova escrita em tabela nova); aumenta um pouco o banco mesmo sem comprovante | Requer aprovação para tocar `closeSale`/`closeTrade`; falha no snapshot deve fazer rollback da conclusão |
| B. Criar snapshot na **primeira emissão** | Não altera conclusão; só grava quando o usuário pede | Dados podem ter mudado entre a negociação e a emissão; não cumpre fielmente o momento da negociação | Risco de histórico incorreto; exige aviso mesmo para negociações novas |
| C. Não criar snapshot; ler dados atuais sempre | Zero escrita nova | Viola preservação histórica; reemissão muda após edição/remoção | Inaceitável para o requisito |

**Recomendação**: A para negociações concluídas após a feature; para negociações já concluídas (legado), criar snapshot congelado na primeira emissão confirmada com origem `LEGACY_AT_EMISSION` e aviso. A transação de conclusão só grava snapshot quando a negociação é concluída; não cria comprovante nem obriga emissão.

### D-040-02 — Armazenar documentos ou regenerar

| Alternativa | Vantagens | Desvantagens | Impacto/risco |
|---|---|---|---|
| A. Regenerar PDF/PNG sob demanda a partir de snapshot/opções (recomendada) | Menos espaço; sem arquivos permanentes; backup leve; conteúdo sempre íntegro pelo snapshot | Regeração pode falhar; exige renderer determinístico/versionado | Necessário versionar opções/formato e testar renderização |
| B. Armazenar PDF/PNG no app | Abertura mais rápida; arquivo idêntico ao emitido | Duplica dados; espaço; backup maior; risco de divergência/arquivo corrompido | Aumenta backup, limpeza e integridade |
| C. Armazenar só o PDF e gerar PNG | Meio-termo | Ainda duplica; PNG derivado pode divergir | Complexidade sem ganho relevante |

**Recomendação**: A. Guardar snapshot + revisão (opções/hash), nunca PDF/PNG permanente no banco. Temporários em `cacheDir/receipts/` e limpeza. Exportados pelo usuário (SAF/galeria) são externos ao backup.

### D-040-03 — Identidade, numeração e versões

| Alternativa | Vantagens | Desvantagens | Impacto/risco |
|---|---|---|---|
| A. UUID estável por comprovante + código de exibição curto derivado do UUID; 1 comprovante por negociação; revisões numeradas imutáveis (recomendada) | Único sem coordenação; reemissão preserva identidade; auditoria completa; sem colisão após backup | Duas tabelas novas (`receipt`, `revision`); mais linhas por reemissão | Concorrência exige unicidade por negociação e idempotência |
| B. Um novo UUID por emissão | Simples | Reemissão cria «outro» comprovante; perde identidade; difícil rastrear | Contraria requisito de identidade estável |
| C. Numeração sequencial por ano/data | Bonita para o usuário | Conflito em concorrência/restauração; data não garante unicidade; precisa contador | Risco de colisão e duplicidade |

**Recomendação**: A. `receipt.id` UUID; `display_code` ex.: `CP-` + 12 caracteres hexadecimais do UUID (ex.: `CP-7F3A9C2B1D4E`), gerado e verificado com índice único; `negotiation_id` único; `revision_number` 1..N por comprovante; revisões imutáveis. UUID não depende de data/hora.

### D-040-04 — Preservação da foto

| Alternativa | Vantagens | Desvantagens | Impacto/risco |
|---|---|---|---|
| A. Copiar a foto selecionada para diretório privado imutável com checksum (recomendada) | Representa fielmente a foto da negociação; resiste a edição/exclusão do original; verificável | Consome espaço; backup precisa incluir a cópia; precisa limpeza/gestão | Requer alteração no backup e cópia na transação da conclusão/primeira emissão |
| B. Guardar só `photo_id`/caminho + checksum e usar placeholder se mudar | Sem cópia; backup inalterado | Foto original histórica se perde após edição exclusão; comprovante fica sem foto | Mais simples, mas preservação parcial |
| C. Guardar bytes no banco | Backup automático via DB | Banco incha; transações pesadas; ruim para Room/backup | Risco de desempenho e tamanho |

**Recomendação**: A. Cópia JPEG/PNG redimensionada ou original? Copiar o arquivo selecionado (preferir cópia do original; se muito grande, copiar versão já usada/validada) com SHA-256; se cópia falhar, usar placeholder e não bloquear a negociação? (**observação para aprovação**: a cópia na conclusão não pode fazer concluir venda falhar por falta de espaço; comportamento recomendado: na conclusão, tentar copiar; se falhar, registrar snapshot sem foto e alerta de foto indisponível, sem desfazer a negociação — ou conclusão continua e foto pode ser congelada depois? Escolher em aprovação). **Recomendação operacional**: nunca falhar a conclusão por causa da foto; snapshot guarda checksum e marca `photo_unavailable`.

### D-040-05 — Negociações antigas sem snapshot

| Alternativa | Vantagens | Desvantagens | Impacto/risco |
|---|---|---|---|
| A. Permitir com snapshot `LEGACY_AT_EMISSION` e aviso de limitação (recomendada) | Atende emissão posterior; congela o conteúdo a partir da primeira emissão; não inventa | Dados podem já estar alterados; precisa aviso claro | Usuário pode achar que é dado original; aviso obrigatório |
| B. Bloquear toda negociação antiga | Nunca mostra dado possivelmente alterado | Não atende requisito de emissão posterior para negociações antigas | Perde funcionalidade |
| C. Emitir sempre com dados atuais sem congelar | Simples | Reemissão mudaria; histórico instável | Contraria preservação |

**Recomendação**: A; bloquear apenas se faltarem dados mínimos (negociação concluída existente, tipo, data e item identificável). Aviso no preview e no documento quando `snapshot_source = LEGACY_AT_EMISSION`: «Dados disponíveis na primeira emissão; o cadastro pode ter mudado após a negociação.»

### D-040-06 — Formato do código de exibição

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| A. `CP-` + 12 hex do UUID (recomendada) | Único, legível, sem contador/database lock | Código longo para falar em voz alta |
| B. `CP-AAAAMMDD-XXX` | Data visível | Data não garante unicidade; pode colidir em restauração; exige contador |
| C. UUID completo | Máxima unicidade | Ilegível em comprovante/impressão |

**Recomendação**: A, com UUID completo armazenado; índice único no código; colisão improvável tratada no domínio com nova derivação determinística/segunda tentativa (ou usar 16 hex se preferido).

### D-040-07 — Forma de pagamento, desconto, valor unitário e pagador

| Alternativa | Vantagens | Desvantagens | Impacto/risco |
|---|---|---|---|
| A. Não criar campos; omitir ausentes (recomendada) | Zero alteração no fluxo de negociação; fiel ao registrado | Comprovante não mostra forma de pagamento/desconto/pagador | Limitação documentada; proposta futura |
| B. Adicionar campos à negociação nesta SPEC | Comprovante mais completo | Amplia escopo; altera fluxo/banco de negociação; exige UI de conclusão | Risco de regressão na SPEC 007/039 |

**Recomendação**: A. Registrar proposta futura separada. No preview, não permitir digitar dados que não existam na negociação (evita inventar).

### D-040-08 — Geração de PDF e PNG e dependências

| Alternativa | Vantagens | Desvantagens | Impacto/risco |
|---|---|---|---|
| A. APIs nativas: `android.graphics.pdf.PdfDocument`/Canvas para PDF; Bitmap/Canvas/PNG para imagem; abstração testável (recomendada) | Sem dependência nova; suporta imagens, acentos com fontes do sistema, multipágina; offline | `PdfDocument` não roda em JVM pura; testes de bytes exigem instrumentação/Robolectric ou renderer abstrato | Exige desenho de layout testável separado do backend |
| B. Biblioteca externa (iText/PDFBox/Coil etc.) | Recursos prontos | Nova dependência; licença/tamanho; fora da política R.4/R.5 | Depende de aprovação e revisão de licença |
| C. Estender `PdfReportWriter` manual | Testável em JVM; sem dependência | Embarcar imagens/fontes/acentos e quebra de linha manual é custoso/arriscado | Mais esforço e risco visual |

**Recomendação**: A, sem biblioteca nova. Modelo de layout puro (blocos, linhas, páginas) testável em JVM; backend Android para PDF/PNG verificado em instrumentados; se a aprovação exigir teste JVM de bytes, avaliar estrutura compatível. Nenhuma dependência é instalada nesta etapa.

### D-040-09 — Estratégia para PNG extenso

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| A. PNG único com altura limitada e redução de fonte (recomendada? não para extenso) | Um arquivo | Fonte ilegível em muitos itens; risco de limite de bitmap |
| B. Várias imagens sequenciais numeradas com altura máxima (recomendada) | Preserva legibilidade; compartilhável com `ACTION_SEND_MULTIPLE`; previsível | Vários arquivos para salvar/compartilhar; precisa numeração/continuidade |
| C. PNG único muito alto | Simples | Limites de memória/aplicativos de mensagens; pode falhar |

**Recomendação**: B. Limite técnico de altura por parte (ex.: 2000–4000 px; definir no plan em teste) e largura mínima 1080 px; cada parte com cabeçalho/rodapé «Parte X de Y»; se caber em uma imagem, um único PNG. PDF sempre multipágina.

### D-040-10 — Backup e restauração

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| A. Incluir tabelas novas (já vão no DB), fotos de snapshot e preferências/logotipo no `FileBackupService`; excluir cache/exportados (recomendada) | Restauração completa; sem duplicação | Requer alteração no serviço de backup e testes com backup antigo/novo |
| B. Incluir só tabelas no DB; não copiar fotos de snapshot | Simples | Comprovante restaurado perde fotos; snapshot incompleto |
| C. Incluir também PDF/PNG exportados | Arquivos disponíveis | Backupa dados externos/duplicados; cresce muito; não é necessário |

**Recomendação**: A. Exportados (SAF/galeria) e cache não entram. `manifest` e exportações podem ganhar contagem de comprovantes; restauração antiga continua válida.

### D-040-11 — Migração de banco

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| A. Migração aditiva **7 → 8**, apenas tabelas novas (recomendada) | Preserva todos os dados; não altera colunas existentes; reversível por backup/versão anterior; testável | Requer schema 8 e testes de migração ida/volta |
| B. Reutilizar `negotiation_event`/JSON em `app_setting` | Sem tabela nova | Sem integridade referencial/consultas; difícil garantir unicidade/concorrência; backup/limpeza piores |
| C. Alterar `negotiation` com colunas de snapshot | Menos tabelas | Mexe na entidade central da SPEC 007; mais risco de regressão |

**Recomendação**: A, condicionada à aprovação. Tabelas conceituais em `data-model.md`; nenhuma migração será executada nesta etapa.

### D-040-12 — Preferências e logotipo

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| A. Preferências em `app_setting` (`receipts.preferences`, JSON), logotipo validado/tamanho limitado persistido como base64 na mesma chave ou em arquivo privado incluído no backup (recomendada: `app_setting` base64 com limite) | Segue padrão de `ads.preferences`; backup automático do DB; sem tabela nova | JSON/base64 pode crescer; precisa limite (ex.: 256 KB) e validação de imagem |
| B. Nova tabela/coluna para preferências e logo | Tipagem/consulta | Mais migração; foge do padrão de preferências |
| C. Arquivo de logo em `filesDir` sem base64, incluído no backup | DB leve | Precisa alterar backup e caminhos; mais partes móveis |

**Recomendação**: A, com limite de tamanho/validação; alternativa C fica registrada se o responsável preferir arquivo. Decidir junto com D-040-10.

### D-040-13 — Lote e negociações mistas

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| A. Não criar modalidade; comprovante suporta N itens por lado; fluxo atual gera 1+1 (recomendada) | Respeita escopo; não altera negociação/SPEC 007/039 | Venda em lote de vários exemplares e troca multi-item continuam inexistentes |
| B. Criar negociação em lote/mista nesta SPEC | Comprovante consolidado «completo» | Amplia muito o escopo; exige nova modalidade, UI, banco, regras e testes; contraria «não criar nova modalidade» |

**Recomendação**: A. Registrar limitações e propostas futuras na spec.

### D-040-14 — Impressão

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| A. `PrintManager` nativo com PDF gerado (recomendada) | Reaproveita padrão de `LabelPrint`; sem dependência; funciona com serviços do Android | Requer serviço de impressão; não disponível em todo aparelho |
| B. Não oferecer impressão | Menos escopo | Deixa de atender «avaliar mecanismo nativo» |

**Recomendação**: A, com botão oculto/desabilitado e explicação quando não houver serviço; salvar/compartilhar/PNG não dependem de impressora.

### D-040-15 — Salvamento e permissões

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| A. PDF via SAF (`CreateDocument`); PNG via `MediaStore` na galeria com tratamento existente Android 8–9 (recomendada) | Sem permissão em Android 10+; reusa padrões de relatórios e anúncios | Android 8–9 exige permissão de escrita para PNG; recusa tratada |
| B. PDF e PNG via SAF | Sem permissão em nenhuma versão | PNG não vai para galeria, contrariando fluxo de compartilhamento comum |
| C. Armazenar em pasta privada e exportar tudo via SAF | Simples | Usuário não encontra facilmente na galeria/arquivos |

**Recomendação**: A, preservando tratamento existente de permissão em Android 8–9. Nenhuma permissão nova além do já existente padrão.

### D-040-16 — Constituição e dependências

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| A. Manter Constituição intacta; usar APIs existentes e padrão arquitetural atual (recomendada) | Sem emenda; menor risco; segue Art. I–VII e R.1–R.15 | Algumas limitações visuais/funcionais vs bibliotecas externas |
| B. Emendar Constituição/adicionar biblioteca | Recursos prontos | Fora do escopo e depende de aprovação formal |

**Recomendação**: A. Nenhuma alteração constitucional, nenhuma dependência instalada nesta etapa.

## Impactos previstos (não implementados)

- **Módulos**: `core:domain` (modelos/regras elegibilidade/snapshot/identidade/opções/estados), `core:data` (entidades/DAOs/migração 7→8, repositório de comprovantes, renderer/layout PDF/PNG, backup), `app` (tela/oferta/histórico/pré-visualização/configurações/ajuda/compartilhamento/salvamento/impressão), `core:ui` apenas se componentes reutilizáveis.
- **Reutilização**: `AdShareLauncher`/`FichaShareLauncher` (padrão `FileProvider`), `AdImageSaver` (MediaStore), `ReportExport`/SAF, `LabelPrint` (PrintManager), `SettingsScreen` (seção/grupos), `app_setting` (preferências), `Help*`/manual.
- **Banco**: v7 → v8 aditiva se aprovada; tabelas conceituais em `data-model.md`.
- **Backup**: incluir tabelas, fotos de snapshot e preferências/logotipo; exportados/cache fora.
- **Dependências**: nenhuma nova proposta; nenhuma instalada.
- **Riscos**: ver R-701…R-710 em `spec.md`.

## Decisões aprovadas

D-040-01 a D-040-16 foram **aprovadas integralmente em 2026-12-30**, com as recomendações técnicas propostas. A aprovação cobre exclusivamente as decisões documentais: não autoriza implementação, migração, alteração de código, testes, commit, push ou merge. Próxima etapa: aguardar autorização expressa para elaborar `plan.md`, consolidar `data-model.md`, criar `contracts/`, `quickstart.md` e `tasks.md`.

## Phase 0 — pesquisa técnica e decisões de planejamento (2026-12-30)

As decisões abaixo resolvem os detalhes técnicos restantes do plano. Nenhuma linha de código, schema ou dependência foi alterada nesta etapa.

- **R-040-01 — Renderização**: layout puro em `core:data/receipt` (`ReceiptLayoutEngine`) produz páginas com operações de desenho (texto, retângulo, linha, imagem), com medidor de texto abstrato para testes JVM. Os backends usam APIs nativas: PDF A4 retrato 595 × 842 pt, margem 36 pt, `PdfDocument`/Canvas; PNG com largura 1080 px, altura variável até 4000 px por parte, `Bitmap`/Canvas/PNG. Texto em fonte sem serifa do sistema (regular/negrito), quebra por largura, imagem `contain` sem distorção, placeholder desenhado quando não há foto. Nenhuma biblioteca nova.
- **R-040-02 — Navegação e telas**: nova rota `receipts/{negotiationId}` para pré-visualização/emissão e `settings/receipts` para **Ajustes → Comprovantes**; `SettingsScreen` ganha uma linha na seção Dados e backup; `NegotiationScreen` mostra o diálogo de oferta após conclusão e `NegotiationHistoryScreen` ganha ação de comprovante. A oferta em fluxo de anúncio preserva o retorno e a mensagem já existentes.
- **R-040-03 — Persistência e idempotência**: migração aditiva 7 → 8 com as quatro tabelas de `data-model.md`; `request_id` único na revisão; código de exibição `CP-` + 12 hex maiúsculos do UUID; retry de colisão de código; PDF/PNG nunca persistentes; temporários em `cacheDir/receipts/`, limpos após uso/cancelamento/falha e na abertura do app.
- **R-040-04 — Política de falha da foto no snapshot**: cópia da foto para `filesDir/receipts/photos/...` em arquivo temporário privado e promoção atômica com SHA-256; se a cópia falhar (inclusive falta de espaço), a conclusão da negociação NÃO falha: o item é gravado com `photo_unavailable = 1` e usa placeholder/omissão. Se a transação do banco falhar, o arquivo promovido é removido. Para legado, a mesma política vale na primeira emissão.
- **R-040-05 — Backup, integridade e limpeza**: `DatabaseSchema.TABLES`/`MERGE_ORDER`/`PRIMARY_KEYS` incluem as tabelas novas; `ReferencedImagePaths` passa a ler também fotos de snapshot e logotipos congelados, mas só consulta tabelas existentes no banco lido (backup antigo com schema 7 continua válido); restauração sanitiza somente registros de comprovante com vínculo inexistente e avisa; `DataControlRepositoryImpl.deleteAll` remove `filesDir/receipts/` e `cacheDir/receipts/`; nenhum PDF/PNG exportado entra no backup.
- **R-040-06 — Emissão atômica e geração**: a emissão confirmada valida elegibilidade, monta o conteúdo, renderiza em IO e só então persiste (snapshot legado se preciso + comprovante + revisão) em transação única; falha de renderização não cria registro; falha de persistência descarta arquivo temporário; conflito de revisão faz retry seguro; entrega ao destino (SAF/MediaStore/FileProvider/PrintManager) ocorre após o commit. Salvar/compartilhar/imprimir é a confirmação da emissão; fechar o seletor do sistema depois não apaga o comprovante. Pré-visualização e cancelamento antes da confirmação não criam registro.
- **R-040-07 — Preferências, logotipo e identidade**: `app_setting` chave `receipts.preferences` (JSON versionado); logotipo validado (PNG/JPEG/WebP, até 256 KB, reduzido para até 512 × 512 px quando aplicável) em base64 na preferência e congelado por revisão em `filesDir/receipts/branding/<revisionId>.<ext>` com SHA-256; imagem inválida é ignorada com aviso. Campos de identidade e opções ficam pré-preenchidos pela preferência e podem ser ajustados na pré-visualização apenas para a revisão em curso.
- **R-040-08 — Manual e testes**: documentar as rotas novas (`receipts/{negotiationId}` e `settings/receipts`) no manual e no índice; rodar `:app:generateManualHelp`; testes de domínio/dados JVM, layout puro JVM, renderização PDF/PNG e fluxo em instrumentados, com regressão de negociação/anúncios/backup/ajuda. Nenhuma AFTC é executada nesta etapa.
- **R-040-09 — Desempenho e memória**: renderização fora da thread principal; fotos decodificadas com downscale (maior lado até 1600 px) durante o desenho; PNG dividido em partes de até 4000 px; documento extenso paginado sem segurar bitmaps de todas as páginas ao mesmo tempo quando possível; cancelamento seguro descarta bitmaps e temporários.
- **R-040-10 — Resolução de pendências**: a política de falha de foto do PROGRESSO fica resolvida por R-040-04 (não falhar a conclusão); altura máxima de PNG por parte fica 4000 px; logotipo fica em `app_setting` + cópia congelada por revisão; opções técnicas de exibição ficam agrupadas em «Detalhes do exemplar» na pré-visualização; nenhuma dependência nova; nenhuma emenda à Constituição.
- **R-040-09 — Acesso pelo histórico de encerramento (extensão 040-A, proposta)**: `AdvertisementClosure` já guarda `negotiation_id` (FK opcional para `NegotiationEntity`, `SET_NULL`); não há migração nova. `AdsListScreen`/diálogo **Histórico de encerramentos** expõe apenas um callback `onOpenReceipt(negotiationId)`; a rota `receipts/{negotiationId}` existente faz toda a validação/emissão. Ação derivada da negociação vinculada (CLOSED/SALE ou TRADE) e do resumo de comprovante já observado; nunca altera exemplar, anúncio ou acervo. Mantém separação de regras de anúncio e comprovante (FR-756).
