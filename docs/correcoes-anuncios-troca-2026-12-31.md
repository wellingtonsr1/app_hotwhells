# Correção — Anúncios exclusivamente para troca (SPEC 038)

Data: 2026-12-31. Escopo: preço e condição do preço por disponibilidade do exemplar.
Sem commit/push (não autorizado).

## 1. Diagnóstico

- Disponibilidade vem de `duplicate_offer.availability` (`SALE`, `TRADE`, `BOTH`, `UNAVAILABLE`), lida por `AdvertisementRepositoryImpl.getExemplar/getAvailableExemplars` para `AdAvailableExemplar.availability`.
- Estado anterior (correção parcial): `AdDraftItem.availability`, preço opcional só quando **todos** os itens eram `TRADE`, bloco de preço oculto na arte e campo de preço oculto no formulário.
- Lacunas encontradas:
  1. `priceMode` (fixo/negociável) continuava obrigatório na validação, visível no formulário e `NOT NULL` no banco (`advertisement.price_mode`). Exigiria valor fictício.
  2. Lote com modalidades diferentes tratava o lote inteiro como venda: item `TRADE` exigia preço e condição.
  3. Troca pura não mostrava a identificação "Disponível para troca" na arte (usava "Aceito propostas de troca!").
  4. Mudança de disponibilidade durante o fluxo não atualizava o rascunho.
  5. Reabertura de anúncio de troca sem exemplar disponível podia voltar a exigir preço.
- Já correto: individual venda/venda-troca exigindo preço, validação de valor/limite, formatação monetária, bloqueio de indisponível, geração individual/lote, edição, compartilhamento, integrações da SPEC 039 (não dependem de preço do anúncio; usam vínculo e estado), backup por tabela/coluna.

## 2. Correções

- Domínio (`AdvertisementRules`): `itemRequiresPrice` (só `TRADE` dispensa preço), `requiresPrice`, `isTradeOnly`. Validação e montagem ignoram preço e `priceMode` em item `TRADE`; lote misto exige preço apenas dos itens de venda/venda-troca e do conjunto. `Advertisement.priceMode` e `AdvertisementContent.priceMode` passam a aceitar nulo. Rótulos padrão: `TRADE` → "Disponível para troca"; `BOTH` → "Aceito propostas de troca!".
- Persistência: `AdvertisementEntity.priceMode` anulável; banco v8 → v9 com `MIGRATION_8_9` (recriação não destrutiva da tabela `advertisement`, cópia integral das colunas, FKs diferidas, índices recriados). Schema `9.json` gerado. Registro em `DatabaseModule`. Mapeamento repositório trata nulo. Dados históricos não são limpos; ao reeditar anúncio de troca, salvar grava preço e `priceMode` nulos.
- Interface (`AdEditorScreen`): campos de preço por item só para item que exige preço; condição do preço oculta quando não exige; aviso "Anúncio para troca: sem preço.". `AdsListScreen` mostra "Disponível para troca" quando não há preço.
- ViewModel: sincroniza disponibilidade dos itens quando a oferta muda; reabertura infere `TRADE` para anúncio salvo sem preço e exemplar sem oferta atual.
- Arte (`AdsImageWriter`): bloco de preço omitido sem preço; rótulo de condição nulo não é desenhado; layout recalcula vãos. Backup/restauração: sem mudança de código; testado com anúncio de troca (nulo preservado).
- Arte de troca pura: o bloco de destaque (antes reservado ao preço) passa a mostrar «Disponível para troca», mantendo a composição equilibrada e a identificação visível mesmo com texto promocional personalizado. Sugestões de texto de troca pura não incluem «Garanta já o seu!» nem «Disponível para venda!».
- Ajuste complementar (etapa 2 de troca): em troca pura, formas e condição de pagamento também não se aplicam. A validação não exige pagamento; o formulário oculta os controles e o título da etapa vira «Troca»; o anúncio é salvo sem formas/condição de pagamento e a arte não mostra bloco de pagamento. Venda e lote com item de venda continuam exigindo pagamento. Spec FR-013/FR-014 atualizada.

## 3. Banco

- Versão anterior: 8. Nova versão: 9.
- Migração: `MIGRATION_8_9` em `AppDatabase.kt`; schema exportado `core/data/schemas/.../9.json`.

## 4. Testes executados (aprovados)

- `:core:domain:test --tests "*AdvertisementRulesTest*"`: regras por disponibilidade, troca sem preço/condição, tentativa de preço ignorada, lote só troca, lote misto, rótulos.
- `:core:data:testDebugUnitTest --tests "...MigrationTest" --tests "...AdvertisementRepositoryImplTest" --tests "...AdvertisementClosureBackupTest" --tests "...BackupServiceTest" --tests "...ReceiptMigrationTest" --tests "...ads.*" --tests "...DatabaseIntegrityTest" --tests "...ExemplarAdAutoCloseTest"`: migração v8→v9 preservando dados e aceitando nulo, persistência de anúncio de troca, backup/restauração, arte sem preço nos 4 modelos e 2 formatos.
- `:app:testDebugUnitTest --tests "br.com.diecastcollector.feature.ads.*" --tests "br.com.diecastcollector.feature.duplicates.*"`: editor (troca avança e salva sem preço/condição, mudança de disponibilidade atualiza regra), fechamento/reabertura e integrações.
- `:app:compileDebugAndroidTestKotlin`: compila; teste de UI adicionado em `AdEditorNavigationTest` (troca oculta preço/condição; venda mantém).

## 5. Pendências / limitações

- Testes instrumentados e validação visual em emulador (troca venda→troca, troca→venda, lote misto, todos os pontos de entrada, tema claro/escuro, tablets, prévia/salvar/compartilhar/reabrir) **não executados** nesta sessão.
- Testes instrumentados listam migração em `DatabaseModule`/helpers atualizados com `MIGRATION_8_9`; aparelho real não verificado.
- Documentação manual do usuário não atualizada além da spec 038.

## 6. Validação manual sugerida

1. Instalar o app mantendo dados da versão anterior (v8) e conferir anúncios existentes.
2. Marcar exemplar só como Troca, abrir Gerador pelo detalhe/catálogo/duplicados: etapa 2 sem campo de preço e sem condição; prévia e arte sem preço, com "Disponível para troca".
3. Venda e Venda e troca: campo de preço e condição visíveis e obrigatórios.
4. Lote misto: item de troca sem preço, item de venda com preço; lote só troca sem preço.
5. Salvar, compartilhar, reabrir e editar; trocar disponibilidade e conferir atualização.
6. Encerrar por Trocado/Vendido e conferir integração com negociação e financeiro do exemplar intactos.
