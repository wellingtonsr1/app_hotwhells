# Research — Identificação e classificação de raridades

**Feature**: `021-classificacao-raridades` | **Date**: 2026-12-10 | **Plano**: [plan.md](./plan.md)

Todas as decisões abaixo foram tomadas contra o código atual (Room v4, `CALLBACK` com índice parcial e `SearchIndexSync`, `SupportRepositories.mergeVariants`, `FileBackupService.TABLES`, `CsvImportService`). Nenhuma exige dependência nova.

## R-01 — Unicidade por alvo com dois índices únicos parciais

**Decisão**: `rarity_classification` tem `variant_id` sempre preenchido e `exemplar_id` opcional. Dois índices únicos parciais são criados no `CALLBACK.onOpen`:

```sql
CREATE UNIQUE INDEX IF NOT EXISTS index_rarity_variant_type
  ON rarity_classification(variant_id, rarity_type_id) WHERE exemplar_id IS NULL;
CREATE UNIQUE INDEX IF NOT EXISTS index_rarity_exemplar_type
  ON rarity_classification(exemplar_id, rarity_type_id) WHERE exemplar_id IS NOT NULL;
```

**Rationale**: o Room 2.6.1 não expressa índice parcial em `@Index`, e o projeto já resolveu o mesmo problema no `variant.fingerprint` (índice criado no `CALLBACK`, removido antes da validação de migração). O índice no banco garante a regra mesmo em importação, restauração ou escrita concorrente; a validação no domínio continua para dar mensagem amigável.

**Alternativas consideradas**:
- Coluna `target_key` única (`variant:<id>:<type>` / `exemplar:<id>:<type>`): duplica a verdade e pode divergir dos IDs reais.
- Validação apenas no caso de uso: não protege importação/restauração.
- Índice único simples em `(variant_id, rarity_type_id)`: impediria dois Error Cars do mesmo tipo em exemplares diferentes da mesma variante.

## R-02 — Seed no `onOpen`, com IDs estáveis, fora da migração

**Decisão**: `RaritySeed.install(db)` roda no `CALLBACK.onOpen`, após a criação do índice parcial, usando `INSERT OR IGNORE` com IDs determinísticos (`rarity-th`, `rarity-sth`, `rarity-chase`, `rarity-limited`, ...). A migração 4→5 só cria tabelas e índices.

**Rationale**: o `onOpen` roda em banco novo e em banco migrado, o que evita duplicar o seed em dois caminhos. `INSERT OR IGNORE` não reativa tipo que o usuário desativou e não sobrescreve nome/descrição editados. IDs estáveis tornam a mesclagem de backup idempotente.

**Alternativas consideradas**:
- Seed dentro da migração: não cobre instalação nova, que não executa migração.
- Seed na primeira abertura por `app_setting`: estado extra desnecessário e sujeito a falha parcial.
- IDs aleatórios: quebrariam a idempotência de restauração por tipo.

## R-03 — Pesquisa por tipo sem alterar o FTS4

**Decisão**: manter `search_index` e seus triggers como estão. No `CatalogViewModel`, quando há termo, o conjunto final é a **união** dos IDs devolvidos pelo FTS com os IDs cujos nomes de tipo/família (e categorias de fonte) contêm o termo normalizado. O filtro por raridade e a busca continuam a ser aplicados em memória sobre a lista de variantes.

**Rationale**: adicionar coluna ao FTS4 exigiria recriar a tabela, alterar `SearchIndexSync.COLUMNS` e criar triggers para `rarity_classification`/`rarity_type`; é a maior área de risco de regressão da busca existente. A união em memória usa a mesma lista já carregada e mantém o limite de 20.000 do Catálogo.

**Alternativas consideradas**:
- Concatenar nomes de raridade em `notes` no índice: mistura dados e exige reindexação em toda edição de classificação.
- Tabela FTS própria para raridades: segunda busca a manter e ordenar.
- Recriar o FTS4 com nova coluna: mudança destrutiva desproporcional ao ganho.

**Consequência**: a busca por tipo não encontra variantes fora do conjunto de variantes ativas, o que é o comportamento desejado. O teste T12 valida a união; o T13 valida a interseção com o termo.

## R-04 — Selos como projeção separada

**Decisão**: `RarityDao.observeBadges()` devolve linhas `(variantId, typeName, family, status)` somente para variantes ativas com classificações; o repositório agrega em `Map<String, RaritySummary>`. `VariantSummary` e `VariantDao.observeSummaries()` não mudam.

**Rationale**: um `JOIN` de classificação na consulta de resumo multiplicaria linhas por variante e quebraria a contagem de exemplares. A projeção separada tem custo O(classificações) e é combinada no ViewModel com a lista.

**Alternativas consideradas**:
- `GROUP_CONCAT` na consulta de resumo: obriga a parsear texto e complica a ordenação por situação.
- Consulta por item no cartão: N+1 inaceitável em 10.000 variantes.
- Subconsulta correlacionada por cartão: mesmo custo da consulta única, porém repetido.

## R-05 — Semântica do filtro

**Decisão**: dentro da dimensão de tipos, OU; dentro da dimensão de situação, OU; entre dimensões (tipo × situação × termo), E. Cada variante aparece no máximo uma vez. O filtro é aplicado após a lista de variantes e após o conjunto de IDs da busca.

**Rationale**: é o comportamento previsível de filtros por categoria e evita resultado vazio ao marcar TH e Chase. "E" entre dimensões preserva a expectativa de refinar o resultado. O estado vazio informa quais dimensões estão ativas e oferece limpar.

**Alternativas consideradas**:
- E entre tipos: tornaria a seleção múltipla quase sempre vazia.
- OU global (inclusive situação × tipo): resultado difícil de explicar e de testar.

## R-06 — Contagens de relatório sem duplicidade

**Decisão**: cada contagem por tipo/família é `COUNT(DISTINCT variant_id)`; totais gerais são variantes distintas classificadas, independentemente de quantos tipos tenham. Error Car é contado por exemplar e aparece em seção própria, fora dos totais de variante. Distribuição por fabricante/série/ano usa a variante como unidade e `DISTINCT` na chave.

**Rationale**: atende FR-3088 e evita a leitura errada de "soma de tipos = total do acervo". Separar Error Car respeita a modelagem por exemplar (D-01) e o significado físico do erro.

**Alternativas consideradas**:
- Somar linhas da tabela de classificação: erra em múltiplos tipos.
- Contar exemplares para todos os tipos: inflaria TH/STH pelo número de unidades.
- Ignorar Error Car: descumpriria RF09.

## R-07 — Formato de importação/exportação CSV

**Decisão**: três colunas opcionais em pt-BR:

```text
raridades,raridade_situacao,raridade_fonte
"Treasure Hunt (TH);Chase",informada,"Publicação especializada: Guia 2024"
```

- `raridades`: nomes ou códigos de tipo separados por `;`; cada item é resolvido por código estável ou nome (sem diferenciar caixa/acento).
- `raridade_situacao`: `confirmada`, `informada`, `pendente` ou `contestada`; aplicada a todas as classificações da linha.
- `raridade_fonte`: `título|categoria|referência` (categoria e referência opcionais), também aplicada ao conjunto.
- Sem as colunas, a linha é importada como hoje.
- Situação `confirmada` só é aceita com fonte de categoria elegível; caso contrário a linha gera erro localizado e nenhuma classificação é gravada.
- Reimportar a mesma linha não duplica: a chave é `(tipo, alvo)`; campos complementares só preenchem o que estiver vazio.

**Rationale**: mantém o CSV legível e compatível com leitores existentes, sem inventar um formato por classificação. O caso avançado (situações diferentes por tipo na mesma linha) é raro e pode ser ajustado no app.

**Alternativas consideradas**:
- Uma coluna por tipo: explode o número de colunas e quebra a cada tipo configurável.
- JSON em uma célula: ilegível na planilha e frágil na edição manual.
- Várias linhas por variante: duplicaria o cadastro e a contagem de exemplares.

**Limitação registrada**: ao importar múltiplos tipos na mesma linha, todos compartilham situação e fonte. Documentado no contrato e no guia de validação.

## R-08 — Backup e restauração

**Decisão**: adicionar `rarity_type`, `rarity_type_manufacturer`, `rarity_classification`, `rarity_source` e `rarity_classification_photo` a `FileBackupService.TABLES` e `MERGE_ORDER`, nesta ordem topológica. A PK padrão `id` cobre as tabelas com UUID; `rarity_classification_photo` usa PK composta (`classification_id`, `photo_id`). `search_index` continua fora e é reconstruído na abertura.

**Rationale**: o serviço exporta/importa por lista explícita de tabelas; esquecer uma tabela perderia dados silenciosamente. A ordem respeita FKs. IDs de seed estáveis evitam duplicar tipos na restauração por mesclagem.

**Alternativas consideradas**:
- Descobrir tabelas por `sqlite_master`: incluiria FTS e tabelas internas, com risco de corrupção.
- Backup só do banco: já é o modo atual; a lista de tabelas serve ao modo JSON/CSV e à mesclagem.

**Verificação**: teste de roundtrip com classificação, fonte, vínculo de foto e tipo customizado; restauração em banco vazio e em banco com seed.

## R-09 — Histórico reaproveitado

**Decisão**: usar `history_entry` com `entity_type = "rarity_classification"`, `entity_id = <id da classificação>`, `field` em `{type, status, source, data, deleted}`, `old_value`/`new_value` legíveis e `source = "rarity"`. A remoção grava `field = "deleted"` com o resumo do tipo; as fontes da classificação não são apagadas do histórico.

**Rationale**: a tabela é append-only, polimórfica e já exibida na ficha; criar tabela nova duplicaria infraestrutura e quebraria a rastreabilidade existente.

**Alternativas consideradas**:
- Tabela `rarity_history`: mais uma trilha para consultar.
- Auditoria só na classificação: perderia o "de → para" exigido por RF10.

## R-10 — Merge e split de variantes

**Decisão**: `VariantRepositoryImpl.mergeVariants` passa a, na mesma transação: mover as classificações de escopo variante da absorvida para a destino; quando houver o mesmo tipo nas duas, manter a de situação mais forte (`confirmada > contestada > informada > pendente`), anexar as fontes da perdedora à vencedora e registrar no histórico as duas. Classificações de escopo exemplar acompanham os exemplares movidos. O split não copia classificação de variante para a variante de destino: classificações de exemplar acompanham o exemplar movido; a origem mantém as suas.

**Rationale**: merge e split já são transacionais no repositório; consolidar ali evita estado intermediário inconsistente e duplicidade bloqueada pelos índices parciais. Copiar no split criaria classificação sem decisão do usuário.

**Alternativas consideradas**:
- Bloquear merge quando houver classificações: pior usabilidade e não previsto na SPEC.
- Consolidar no caso de uso: fora da transação, abriria janela para violação de unicidade.

## R-11 — Classificação depois da variante existir

**Decisão**: a seção "Classificações" aparece no formulário apenas em modo de edição e na ficha da variante. No cadastro novo, o usuário salva a variante e é levado à ficha, onde classifica. A tela de cadastro mostra uma dica de uma linha.

**Rationale**: evita criar variante sem ID ou manter classificações "pendentes de gravação" no estado do formulário, que já é grande e tem fotos temporárias. Mantém SC-3020 (até 3 toques a partir da ficha) e não exige campo novo no cadastro convencional.

**Alternativas consideradas**:
- Buffer de classificações no `VariantFormViewModel` e gravação após o insert: aumenta o estado, os testes e o risco de perda ao sair da tela.
- Criar variante automaticamente ao abrir a seção: altera o fluxo de cadastro e a regra de fingerprint.

## R-12 — Error Car entra pela ficha do exemplar

**Decisão**: o formulário da variante lista apenas tipos com `target_scope = VARIANT`. A ficha do exemplar oferece "Registrar erro de fabricação" (tipos `EXEMPLAR`), com a mesma folha de edição, gravação e histórico. A seção da variante mostra os Error Cars existentes por exemplar em modo leitura, com atalho para a unidade.

**Rationale**: Error Car é propriedade física (D-01); oferecê-lo na variante induziria ao erro de classificar todas as unidades. A ficha do exemplar é o lugar onde o usuário já vê fotos, condição e notas.

**Alternativas consideradas**:
- Oferecer todos os tipos na variante: exigiria escolher exemplar no meio do formulário e confundiria o escopo.
- Criar tela separada de Error Car: duplicaria a folha de classificação.

## R-13 — Indicador visual e acessibilidade

**Decisão**: um único selo neutro no cartão (ícone de estrela + contagem), com `contentDescription` "N classificações especiais; situação mais forte: X". Famílias não recebem cores distintas no cartão, para não sobrecarregar a grade; a distinção por família aparece na folha de detalhe e no filtro. No detalhe, cada classificação exibe tipo, situação (texto + ícone) e fonte resumida.

**Rationale**: atende RF07 ("discreto", "sem sobrecarga") e NFR-006 (tema claro/escuro) sem depender de novas cores de marca. A contagem evita uma fileira de etiquetas em variantes com muitas classificações.

**Alternativas consideradas**:
- Um chip por tipo: cresce sem limite e quebra o cartão.
- Cor por família: exige paleta nova e falha em contraste/tema.
- Ícone distinto por tipo: ruído visual e difícil de reconhecer em 360 dp.

## R-14 — Desempenho e medição

**Decisão**: selos em uma consulta única; filtro e união de busca em memória; teste de performance reutiliza o cenário de 10.000 exemplares existente e mede a aplicação do filtro. Meta: < 1 s (SC-3023), com registro do valor medido em `docs/validacao.md`, sem prometer número não medido.

**Rationale**: o Catálogo já carrega todas as variantes e aplica busca em memória; adicionar duas operações O(n) sobre a mesma lista mantém o custo dominado pela consulta existente.

**Alternativas consideradas**:
- Filtrar em SQL: exigiria nova consulta reativa e perderia a lista já carregada.
- Paginar o Catálogo: mudança de escopo não prevista.

## Pontos em aberto (para o plano, não bloqueiam)

- Nome final dos IDs de seed e a lista completa de tipos (fechada no `data-model.md`).
- Se a gestão de tipos em Ajustes entra na mesma entrega ou em incremento P8 separado — o plano prevê P8, dependente de P3.
- Texto exato das mensagens de erro (segue `strings.xml` e o padrão de validação existente).
