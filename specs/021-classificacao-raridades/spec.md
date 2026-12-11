# Feature Specification: Identificação e classificação de raridades

**Feature Branch**: `021-classificacao-raridades`

**Created**: 2026-12-10

**Status**: Em implementação em 2026-12-11 — domínio, schema v5, telas de classificação e tipos, selo/filtro do Catálogo, backup e relatório XLSX prontos. Pendências e evidência em `tasks.md` e `docs/validacao.md`.

**Input**: User description: "Criar um sistema de identificação e classificação de miniaturas especiais, raras, limitadas e diferenciadas (Treasure Hunt, Super Treasure Hunt, Chase, edições limitadas, variantes raras, Error Cars, edições especiais, exclusividades de evento, de loja e de distribuidor, séries especiais e outras), integrado ao cadastro, catálogo, filtros, busca, relatórios, fotografias, duplicados, desejos, financeiro e importação/exportação. Distinguir classificação, confirmação e fonte. Não classificar automaticamente por cor, aparência ou preço; não transformar em avaliação financeira."

**Constituição aplicável**: `.specify/memory/constitution.md` — Art. I.1–I.4 (Modelo/Variante/Exemplar e integridade), I.8 (histórico append-only), II (modularidade e reutilização), III (privacidade), IV (usabilidade, idioma pt-BR, acessibilidade), V (testes e verificabilidade), VI.2–VI.3 (fabricante-agnóstico), VI.10 (offline obrigatório), VII (classes de janela, tema, fonte), R.7 (desempenho), Anexo B (rastreabilidade).

> **Âmbito desta SPEC**: documentação e especificação. A implementação depende de aprovação das decisões pendentes (seção 14) e de `/speckit-plan` / `/speckit-tasks`.

---

## 1. Contexto e problema (verificado no código em 2026-12-10)

O aplicativo distingue corretamente **Modelo**, **Variante** e **Exemplar** (`core/domain/.../model/CatalogModels.kt`; tabelas `car_model`, `variant`, `exemplar`). A variante já registra atributos que descrevem uma edição — `edition`, `series_id`, `release_year`, `collection_number`, `series_number`, `manufacturer_code`, `wheels_type`, `base_type`, `decoration`, `packaging_type` — mas **nenhum campo indica que a variante seja especial, rara, limitada ou classificada**.

Consequências hoje:

1. O colecionador não consegue registrar que uma variante é TH, STH, Chase, edição limitada, exclusividade, variante rara, Error Car ou edição especial.
2. Não existe distinção entre "o usuário acredita que é raro" e "a classificação foi confirmada por fonte confiável". Essa distinção é o núcleo desta funcionalidade.
3. O Catálogo não tem filtros de espécie alguma (somente a pesquisa por termo, integrada na SPEC 011). Não há como localizar as peças especiais do acervo.
4. O relatório existente é um inventário único de exemplares (PDF/XLSX/CSV), sem recorte por edição especial.
5. O histórico (`history_entry`) já é append-only e polimórfico, mas nenhuma classificação é registrada nele.

O risco a evitar é o inverso do CRUD: **transformar "parece raro" em "é raro"**. A funcionalidade deve registrar classificação, confirmação e fonte como informações independentes, e nunca inferir raridade por cor, aparência ou preço.

## 2. Escopo

### 2.1 No escopo

- Catálogo local de **tipos de classificação** (predefinido e editável), agrupados por família (TH/STH, chase e especiais, variantes, outras).
- Associação de **uma ou mais classificações** a uma variante, com estado de confirmação e fonte.
- Registro de atributos complementares aplicáveis à classificação (edição, série, ano, fabricante, código, tiragem, região, evento, loja, descrição, observações, referências).
- Diferenciação entre variante especial e miniatura convencional do mesmo modelo, sem duplicar registros.
- Exibição discreta no Catálogo, na ficha da variante/exemplar e no detalhe do modelo.
- Filtro e pesquisa por classificação e por situação de confirmação, combinados com a pesquisa existente.
- Recorte de raridades no relatório de inventário existente.
- Histórico de alterações de classificação na trilha já existente.
- Inclusão de classificações em importação/exportação e backup.
- Testes de todos os fluxos, incluindo offline, tema e responsividade.

### 2.2 Fora do escopo (nesta versão)

- Reconhecimento automático de raridade por fotografia, IA ou OCR.
- Base externa obrigatória de raridades (catálogo mundial, API de fabricante, sincronização).
- Avaliação financeira automática, sugestão de preço ou alteração de valores por causa da classificação.
- Autenticação, laudo ou perícia de autenticidade; o app registra classificação e fonte, não certifica a peça.
- Filtros gerais de Catálogo não relacionados a raridade (cor, ano, fabricante) — ver Dependências.
- Notificações, compartilhamento público ou vitrine.

## Clarifications

### Session 2026-12-10

- Q: Em qual nível o app deve guardar a classificação de raridade? → A: Na variante, com Error Car podendo ser vinculado ao exemplar.
- Q: Qual deve ser o escopo do filtro no Catálogo nesta SPEC? → A: Somente filtro de raridade/confirmação; filtros gerais ficam para SPEC futura.
- Q: Como a classificação deve guardar a comprovação fotográfica? → A: Reutilizar fotos do exemplar, com referência/URL opcional e sem nova tabela de fotos.
- Q: Que tipo de fonte pode elevar uma classificação a "Confirmada"? → A: Fonte oficial do fabricante, documentação de distribuidor ou publicação especializada; fonte de colecionador/usuário mantém no máximo "Informada".
- Q: Com vários tipos de raridade selecionados, o filtro deve exigir qualquer tipo ou todos? → A: Qualquer tipo (OU) dentro da dimensão; dimensões diferentes (tipo, situação, termo) combinam com E.

## 3. Reutilização e conflitos verificados

| Área | Situação real hoje | O que esta funcionalidade reaproveita / altera |
|---|---|---|
| Modelo de domínio | `Variant` tem atributos de edição; `Exemplar` é a unidade física; `fingerprint` identifica a variante | Classificação é atributo **da variante**; Error Car pode ser registrado no exemplar (D-01). O `fingerprint` **não** muda por causa da classificação |
| Banco | Room v4, schema exportado, migrações 1→4 | Nova(s) tabela(s) + migração 4→5; nenhuma coluna existente é removida ou reinterpretada |
| Catálogo | Grade de variantes, pesquisa inline em tempo real (SPEC 011), sem filtros | Indicador discreto no cartão; filtro de raridade sobre o mesmo pipeline em memória |
| Ficha | `ModelDetailScreen` lista variantes; `ExemplarDetailScreen` mostra exemplar e fotos | Bloco "Classificações" na variante e marcação de Error Car no exemplar |
| Cadastro/edição | `VariantFormScreen` / `UpdateVariantUseCase` | Seção opcional "Classificações" no formulário de variante (não obrigatória) |
| Relatórios | `ReportsRepository` gera um inventário de exemplares em PDF/XLSX/CSV | Nova seção/planilha de raridades no mesmo relatório; não cria tela nova |
| Histórico | `history_entry` (`entity_type`, `entity_id`, `field`, `old_value`, `new_value`, `at`, `source`), append-only | Registra criação, alteração de situação e remoção de classificação |
| Fotos | `photo` pertence ao exemplar, com ângulo, principal, original preservado | Fotos de evidência reaproveitam as fotos do exemplar; sem tabela de foto própria (D-06) |
| Duplicados | Agrupamento por variante (Art. I.3) | A classificação não cria nem separa grupo de duplicados; duas variantes continuam distintas |
| Desejos | `WishlistEntry` com item, título, foto e link de referência | Classificações podem ser exibidas no desejo; não altera regra de desejo |
| Financeiro | Valores e histórico financeiro independentes | Nenhum valor é lido, escrito ou sugerido a partir da classificação |
| Importação | CSV pt-BR mapeado por cabeçalho, com pré-visualização e relatório de erros | Novos campos opcionais de classificação; ausência não invalida a linha |
| Exportação/backup | Backup completo do banco + imagens | Novas tabelas entram automaticamente no backup; CSV recebe colunas opcionais |
| Busca | FTS4 `search_index`, consulta por variante | A classificação entra no índice para ser encontrável por termo (ex.: "chase") |
| Rede | Nenhuma dependência online | Tudo local; nenhuma chamada de rede é introduzida |

**Conflito identificado**: RF08 pressupõe "filtros atuais do Catálogo", que **não existem**. A SPEC cria somente o filtro de raridade/confirmação, dentro do mecanismo de pesquisa existente. Um sistema geral de filtros é dependência separada (seção 12). **Confirmado na sessão de esclarecimento de 2026-12-10.**

## 4. Decisões de projeto registradas

### D-01 — A classificação principal é da variante; Error Car pode ser do exemplar

Raridade de catálogo (TH, STH, Chase, edição limitada, exclusividade, variante rara, edição especial) descreve um **item de catálogo**: duas unidades iguais compartilham a classificação. Error Car descreve uma **unidade física** (erro de montagem/pintura) e pode variar entre exemplares da mesma variante.

Regra: a classificação é associada à variante; quando o tipo exigir, a associação pode ser qualificada por exemplar. A interface oferece o vínculo com exemplar apenas para tipos marcados como "por exemplar". Duas classificações idênticas para o mesmo alvo são impedidas (Regra de negócio RN-02). **Confirmado na sessão de esclarecimento de 2026-12-10.**

### D-02 — Três informações independentes

Toda classificação carrega três informações separadas, nunca fundidas em um rótulo:

| Informação | Exemplo | Obrigatória |
|---|---|---|
| Tipo de classificação | Super Treasure Hunt | Sim |
| Situação da confirmação | Informada pelo colecionador | Sim (padrão) |
| Fonte | Catálogo oficial do fabricante | Não; obrigatória apenas para "Confirmada" |

Uma miniatura "que o usuário acha rara" e uma "confirmada por catálogo oficial" têm o mesmo tipo e situações diferentes. Nenhuma tela exibe "rara" sem indicar a situação. "Confirmada" só é alcançável com fonte de categoria elegível (oficial, distribuidor ou publicação especializada), conforme FR-3072.

### D-03 — Catálogo de tipos local, predefinido e evolutível

Os tipos são registros locais, semeados na primeira execução, agrupados por família. O usuário pode criar tipos próprios, desativar tipos que não usa e reativá-los. Desativar um tipo **não** apaga classificações existentes; apenas impede novas associações. Nenhuma base externa é necessária.

### D-04 — Nenhuma classificação automática

O aplicativo não infere TH, STH, Chase ou qualquer tipo por cor, brilho, rodas, preço, ano ou semelhança visual. Toda classificação nasce de ação explícita do usuário. A identificação assistida por foto fica para evolução futura (D-09) e, quando existir, produzirá **sugestão pendente**, nunca confirmação.

### D-05 — Raridade não é valor

Classificar não altera valor de aquisição, avaliação, estimativa, total investido nem qualquer campo financeiro. Relatórios de raridade contam peças, não somam dinheiro. Nenhuma tela sugere preço com base na classificação.

### D-06 — Evidência fotográfica reaproveita as fotos do exemplar

Não há tabela de fotos por classificação. A classificação referencia fotos já existentes do exemplar (frente, verso, embalagem, detalhe) e aceita uma referência textual/URL opcional (mesmo padrão de `ReferenceLink` usado em Desejos), sem baixar conteúdo. O app não exige foto para classificar. **Confirmado na sessão de esclarecimento de 2026-12-10.**

### D-07 — Confirmação é um estado, não um selo permanente

A situação pode evoluir: pendente → informada → confirmada, ou confirmada → contestada. Toda mudança registra data, origem e motivo opcional no histórico. A fonte é reavaliável: trocar a fonte de uma classificação confirmada exige nova fonte válida.

### D-08 — A classificação é dado do acervo, não rótulo de marketing

Os nomes exibidos seguem o catálogo de tipos e o idioma do produto (pt-BR). Nomes de terceiros aparecem apenas como conteúdo (ex.: "Treasure Hunt"), nunca na identidade do app (IP.3).

### D-09 — Evolução futura explicitamente adiada

Reconhecimento por foto/IA, catálogo mundial de referência e sincronização entre aparelhos não fazem parte desta SPEC. A modelagem deixa espaço para uma futura "sugestão automática", mas a v1 não a implementa.

### D-10 — O CSV de inventário é reimportável sem edição

O CSV do relatório de inventário serve também como arquivo de importação: exportar, corrigir em
planilha e reimportar não exige renomear coluna nem acrescentar campo.

Consequências:
- O cabeçalho usa os nomes que o importador reconhece: `codigo_interno`, `modelo`, `fabricante`,
  `condicao` e `variante` (esta ignorada na entrada), mais `raridades`,
  `raridade_situacao`, `raridade_fonte` e `error_cars`.
- `fabricante` entra no relatório só por causa disso; sem ele a importação recusa a linha com
  `E001`.
- `condicao` sai com o código do domínio (`SEALED`) e o importador aceita esse código e o rótulo
  em pt-BR, para arquivos antigos continuarem válidos.
- `error_cars` é exportado e ignorado na entrada: o tipo é de escopo exemplar e continua manual.
- O PDF e o XLSX mantêm as mesmas colunas na tabela «Inventário».

## 5. Histórias de usuário

### User Story 1 — Registrar que uma variante é especial, com confiança declarada (Priority: P1)

Como colecionador, ao editar ou cadastrar uma variante, quero marcar que ela é TH, STH, Chase, edição limitada, exclusividade ou variante especial, informando se a classificação é confirmada, informada por mim ou está pendente, e qual a fonte, para que meu acervo reflita o que eu realmente sei sobre cada peça.

**Why this priority**: é o núcleo da funcionalidade; sem classificação com situação e fonte, nada mais tem valor. Entrega sozinha um MVP útil.

**Independent Test**: em uma instalação limpa, criar um modelo e uma variante, abrir a seção "Classificações", adicionar "Super Treasure Hunt" com situação "Informada pelo colecionador", salvar, reabrir e verificar persistência. Repetir adicionando "Confirmada" com fonte.

**Acceptance Scenarios**:

1. **Given** uma variante sem classificações, **When** o usuário adiciona "Treasure Hunt" com situação padrão, **Then** a classificação é salva, exibida na ficha e o histórico registra a criação com data e origem.
2. **Given** uma classificação "Informada pelo colecionador", **When** o usuário altera para "Confirmada" e escolhe uma fonte, **Then** a situação muda, a fonte é registrada e o histórico guarda o valor anterior, o novo e a data.
3. **Given** uma classificação "Confirmada", **When** o usuário tenta salvar sem fonte, **Then** o sistema impede a confirmação e explica que fonte é obrigatória.
4. **Given** uma variante comum, **When** o usuário salva o cadastro sem tocar em classificações, **Then** nada muda no comportamento atual e nenhum campo novo é exigido.
5. **Given** uma variante com duas classificações independentes (ex.: Chase e exclusividade de loja), **When** o usuário salva, **Then** ambas coexistem e são exibidas separadamente.

---

### User Story 2 — Distinguir classificação de valor e de autenticidade (Priority: P1)

Como colecionador, quero que o app deixe claro o que é classificação, o que é confirmação e o que é fonte, e que nunca trate "raro" como "valioso", para não tomar decisões com informação que o app inventou.

**Why this priority**: é a regra que protege o dado e a confiança do usuário; um sistema que "chuta" raridade é pior do que nenhum.

**Independent Test**: classificar uma variante com valor financeiro registrado e verificar que nenhum valor, total ou estimativa muda; verificar que o app não oferece classificação automática em nenhuma tela.

**Acceptance Scenarios**:

1. **Given** uma variante com valor de aquisição, **When** recebe classificação STH, **Then** valor, total investido e relatórios financeiros permanecem idênticos.
2. **Given** fotos de uma variante, **When** o usuário abre a classificação, **Then** o app não sugere automaticamente nenhum tipo e não afirma raridade por aparência.
3. **Given** uma classificação "Informada pelo colecionador", **When** exibida no Catálogo, **Then** aparece com indicação de não confirmada (texto/ícone acessível), nunca como selo de "rara".

---

### User Story 3 — Encontrar as peças especiais no Catálogo (Priority: P2)

Como colecionador, quero ver quais variantes são especiais na listagem e filtrar/ pesquisar por tipo e por situação de confirmação, combinando com a busca por termo, para conferir meu acervo sem percorrer tudo.

**Why this priority**: sem descoberta, o dado fica preso na ficha. Depende da US1.

**Independent Test**: com cinco variantes, três classificadas (TH confirmada, Chase informada, STH pendente), filtrar por "TH" e verificar que só uma aparece; filtrar "não confirmadas" e verificar duas; digitar um termo junto com o filtro e verificar interseção.

**Acceptance Scenarios**:

1. **Given** variantes classificadas, **When** o Catálogo é aberto, **Then** cada cartão mostra um indicador discreto da(s) família(s) e o número de classificações.
2. **Given** o filtro "Super Treasure Hunt" ativo, **When** o usuário digita um termo de busca, **Then** o resultado é a interseção dos dois critérios.
3. **Given** o filtro "Pendentes de confirmação", **When** aplicado, **Then** aparecem apenas classificações nessa situação, contadas uma vez por variante.
4. **Given** nenhum resultado para a combinação, **When** o filtro é aplicado, **Then** o estado vazio explica a combinação e permite limpar os filtros.
5. **Given** uma variante com três classificações, **When** o filtro é por família, **Then** ela aparece uma única vez.

---

### User Story 4 — Registrar evidências, fontes e informações complementares (Priority: P2)

Como colecionador, quero anexar à classificação as informações que a sustentam — código, tiragem, evento, loja, região, descrição, observações, referências e fotos do exemplar — para poder revisar e defender a classificação depois.

**Why this priority**: é o que separa registro organizado de palpite; depende da US1.

**Independent Test**: adicionar a uma classificação código de edição, tiragem 5.000, evento, região e uma referência; reabrir e verificar todos os campos; verificar que campos não aplicáveis podem ficar vazios.

**Acceptance Scenarios**:

1. **Given** uma classificação existente, **When** o usuário preenche apenas código e evento, **Then** salva sem exigir tiragem, loja ou referência.
2. **Given** tiragem desconhecida, **When** o campo fica vazio, **Then** a interface exibe "não informada", nunca zero.
3. **Given** uma fonte do tipo "publicação especializada", **When** salva, **Then** a fonte é exibida com sua categoria (oficial, distribuidor, especializada, colecionador, usuário, outra) e pode sustentar "Confirmada".
4. **Given** um exemplar com fotos, **When** o usuário seleciona uma foto como evidência, **Then** a classificação referencia a foto existente sem alterá-la.
5. **Given** apenas uma fonte do tipo "colecionador" ou "usuário", **When** o usuário tenta marcar "Confirmada", **Then** o sistema bloqueia e oferece manter "Informada" ou registrar fonte elegível.

---

### User Story 5 — Relatórios e integridade do acervo (Priority: P3)

Como colecionador, quero um recorte no relatório mostrando quantas peças especiais tenho por tipo, fabricante, série, ano e quantas estão pendentes, sem contagens duplicadas, e quero que importação e backup preservem essas informações.

**Why this priority**: valor agregado; depende do dado classificado (US1–US4).

**Independent Test**: gerar o relatório de inventário com variantes de múltiplas classificações e conferir os totais; exportar backup, restaurar e comparar; importar CSV com e sem colunas de classificação.

**Acceptance Scenarios**:

1. **Given** uma variante com Chase e exclusividade de loja, **When** o relatório é gerado, **Then** ela conta uma vez em cada tipo correspondente e o total geral não soma linhas duplicadas.
2. **Given** o relatório por tipo, **When** gerado, **Then** inclui contagem de TH, STH, Chase, limitadas, variantes especiais, Error Cars e pendentes.
3. **Given** um backup completo, **When** restaurado em outro aparelho, **Then** tipos, classificações, situações, fontes e históricos são preservados.
4. **Given** um CSV sem colunas de classificação, **When** importado, **Then** as linhas são aceitas e nenhuma classificação é inventada.
5. **Given** um CSV com classificação e fonte, **When** importado, **Then** a situação resultante é "informada pelo colecionador", salvo indicação explícita de confirmação com fonte válida.

---

### Edge Cases

- **Tipo desativado com classificações existentes**: as classificações continuam visíveis e editáveis para correção/remoção; não é possível criar novas com esse tipo até reativá-lo.
- **Tipo removido pelo usuário**: se houver classificações vinculadas, a remoção é bloqueada (arquivamento lógico); o sistema oferece desativar.
- **Duas classificações do mesmo tipo na mesma variante**: bloqueado com mensagem; o usuário deve editar a existente.
- **Classificação confirmada sem fonte** (importação ou dado antigo): rebaixada a "pendente de confirmação" com aviso, nunca exibida como confirmada.
- **Fonte excluída ou referência inválida**: a classificação mantém o texto da fonte; a referência é marcada como indisponível, sem perder a classificação.
- **Variante fundida/separada** (Merge/Split existentes): classificações acompanham a variante resultante; no merge, duplicatas do mesmo tipo são consolidadas mantendo a situação mais forte e o histórico das duas; no split, a variante nova nasce sem classificação, com aviso de que a original permanece classificada.
- **Variante arquivada**: classificações não aparecem em filtros/relatórios do acervo ativo; permanecem no histórico e voltam se a variante for reativada.
- **Exemplar de variante classificada é removido**: a classificação da variante permanece; Error Car vinculado ao exemplar é encerrado com registro no histórico.
- **Tiragem oficial e estimativa**: apenas valor confirmado com fonte é exibido como tiragem; estimativas são registradas em observações, não no campo de tiragem.
- **Classificação em miniatura de fabricante sem TH/STH**: categorias não aplicáveis ficam disponíveis, mas nada é imposto; o catálogo de tipos não presume Hot Wheels.
- **Muitas classificações** (ex.: 10 por variante): interface mostra as principais e um resumo "mais N", sem quebrar o cartão.
- **Fonte duplicada**: a mesma fonte pode sustentar várias classificações; não é duplicidade.
- **Backup antigo (schema 4)**: abre sem classificação, sem erro; migração preserva todos os dados.
- **Filtro de raridade + busca + rolagem**: estado preservado ao girar a tela, trocar tema ou interromper o app.
- **Fonte e situação em conflito** (tentativa de confirmar com fonte do tipo "colecionador" ou "usuário"): o sistema bloqueia a confirmação e explica a regra; a classificação permanece no máximo "informada".

## 6. Requisitos

### 6.1 Classificação (RF01–RF02)

- **FR-3060**: O sistema MUST permitir associar zero, uma ou várias classificações a uma variante, sem tornar o preenchimento obrigatório.
- **FR-3061**: O sistema MUST oferecer famílias de classificação: (A) Treasure Hunt e Super Treasure Hunt; (B) Chase, edição limitada, exclusividade de evento, exclusividade de loja/distribuidor, edição especial; (C) variantes (cor, pintura, acabamento, rodas, componentes, embalagem, outras); (D) Error Car, pré-produção/protótipo, promocional e outras categorias configuráveis.
- **FR-3062**: O sistema MUST permitir que tipos sejam criados, renomeados, descritos, desativados e reativados, preservando classificações existentes.
- **FR-3063**: O sistema MUST impedir duas classificações ativas do mesmo tipo para o mesmo alvo (variante ou exemplar).
- **FR-3064**: O sistema MUST permitir classificar Error Car no exemplar, sem exigir que a variante inteira seja classificada (D-01).
- **FR-3065**: A classificação MUST ser independente do `fingerprint` da variante; classificar não cria, divide nem funde variantes e não altera a detecção de duplicados.

### 6.2 Informações complementares (RF03)

- **FR-3066**: Cada classificação MUST aceitar, opcionalmente: nome da edição, série, ano, fabricante, código de edição, tiragem oficial, região/país, evento, loja/distribuidor, descrição das características, observações, referências e fotos de evidência.
- **FR-3067**: O sistema MUST NOT exigir campos não aplicáveis ao tipo; o formulário deve mostrar apenas os campos pertinentes ao tipo selecionado.
- **FR-3068**: Tiragem MUST ser registrada como número inteiro positivo e exibida como "não informada" quando ausente; zero MUST NOT ser usado como desconhecido.
- **FR-3069**: Referências MUST aceitar texto e URL opcional, sem download automático de conteúdo.

### 6.3 Situação e fonte (RF04–RF05, seção 5)

- **FR-3070**: Toda classificação MUST ter situação: confirmada por fonte confiável, informada pelo colecionador, pendente de confirmação ou contestada.
- **FR-3071**: A situação padrão de nova classificação MUST ser "informada pelo colecionador".
- **FR-3072**: "Confirmada" MUST exigir ao menos uma fonte registrada com categoria elegível (oficial do fabricante, documentação de distribuidor ou publicação especializada), além de referência. Fonte de colecionador ou do próprio usuário MUST NOT elevar a classificação acima de "informada pelo colecionador".
- **FR-3073**: O sistema MUST permitir alterar a situação depois, registrando data, origem e motivo opcional no histórico.
- **FR-3074**: O sistema MUST diferenciar fontes oficiais do fabricante, documentação de distribuidor, publicações especializadas, referências de colecionadores e informação do próprio usuário.
- **FR-3075**: O sistema MUST NOT apresentar classificação não confirmada como fato nem estimativa como tiragem oficial.
- **FR-3076**: O sistema MUST NOT classificar automaticamente por cor, aparência, preço, ano ou semelhança; nenhuma sugestão automática na v1.

### 6.4 Variantes e duplicados (RF06)

- **FR-3077**: O sistema MUST permitir descrever a diferença entre a variante especial e a convencional (cor, pintura, acabamento, rodas, componentes, decoração, embalagem, código) nos campos da classificação/variante existentes.
- **FR-3078**: A existência de classificação MUST NOT impedir que a variante especial e a convencional coexistam no mesmo modelo.
- **FR-3079**: A classificação MUST NOT ser usada como critério de agrupamento de duplicados; o agrupamento continua por variante (Art. I.3).

### 6.5 Catálogo e descoberta (RF07–RF08)

- **FR-3080**: O cartão do Catálogo MUST exibir indicador visual discreto, acessível, das classificações da variante, sem alterar a identidade visual existente.
- **FR-3081**: A ficha da variante e o detalhe do modelo MUST exibir as classificações com tipo, situação e (quando houver) fonte resumida.
- **FR-3082**: O Catálogo MUST oferecer filtro por família/tipo de raridade e por situação de confirmação, combinável com a pesquisa por termo existente.
- **FR-3083**: O filtro MUST retornar cada variante no máximo uma vez, mesmo com várias classificações.
- **FR-3084**: Limpar a pesquisa MUST preservar o filtro de raridade, e limpar o filtro MUST preservar o termo, até que o usuário limpe explicitamente cada um.
- **FR-3085**: A pesquisa por termo MUST encontrar variantes por nome do tipo de classificação (ex.: "chase") e por tipo de fonte, através do índice de busca existente.
- **FR-3102**: Dentro da dimensão de tipos, várias seleções MUST combinar em OU (peças com qualquer tipo selecionado); entre dimensões distintas (tipo, situação, termo de busca), a combinação MUST ser em E.

### 6.6 Relatórios (RF09)

- **FR-3086**: O relatório de inventário existente MUST ganhar um recorte de raridades com: total de TH, STH, Chase, edições limitadas, variantes especiais, Error Cars e pendentes de confirmação.
- **FR-3087**: O relatório MUST distribuir as classificações por fabricante, série e ano, quando o dado existir.
- **FR-3088**: Uma variante com múltiplas classificações MUST contar uma vez por tipo e uma única vez nos totais gerais; o relatório MUST declarar essa regra no cabeçalho/rodapé.
- **FR-3089**: O recorte MUST NOT somar valores financeiros nem apresentar estimativa de mercado.

### 6.7 Histórico, edição e remoção (RF10)

- **FR-3090**: Criar, alterar situação, alterar fonte, editar campos e remover classificação MUST registrar entrada em `history_entry` com entidade, campo, valor anterior, novo valor, data e origem.
- **FR-3091**: Remover classificação MUST exigir confirmação e MUST NOT afetar fotos, observações, valores, localização ou demais dados do exemplar/variante.
- **FR-3092**: O histórico de classificação MUST ser visível na ficha da variante/exemplar, no mesmo padrão de histórico existente.
- **FR-3093**: Editar a classificação MUST ser possível offline e sem sair do fluxo de cadastro/edição da variante.

### 6.8 Importação, exportação e backup

- **FR-3094**: Exportação CSV MUST incluir colunas opcionais de classificação (tipos, situações, fontes resumidas) sem quebrar o formato atual nem leitores antigos.
- **FR-3095**: Importação MUST aceitar arquivos sem as colunas de classificação, preservando o comportamento atual.
- **FR-3096**: Importação com classificação MUST validar tipo, situação e fonte; linha com classificação inválida MUST gerar erro localizado no relatório de importação, sem importar classificação confirmada sem fonte.
- **FR-3097**: Backup/restauração MUST incluir tipos, classificações, fontes, vínculos com fotos e histórico, com integridade verificada.
- **FR-3098**: Reimportar o mesmo arquivo MUST NOT duplicar classificações (idempotência por tipo + alvo).

### 6.9 Tipos e referência (seção 4)

- **FR-3099**: O sistema MUST semear os tipos predefinidos na primeira execução, com descrição e características de identificação, associáveis a fabricantes quando aplicável.
- **FR-3100**: O catálogo de tipos MUST funcionar offline e MUST NOT depender de base externa.
- **FR-3101**: O sistema MUST permitir desativar tipos não usados, mantendo dados históricos.

### 6.10 Requisitos não funcionais

- **NFR-001 (offline)**: cadastro, consulta, filtro, relatório e importação de classificações MUST funcionar sem rede; nenhuma funcionalidade essencial pode exigir conexão (VI.10).
- **NFR-002 (integridade)**: nenhuma operação de classificação pode perder ou alterar dados preexistentes; migração 4→5 MUST preservar 100% dos registros (Art. I).
- **NFR-003 (desempenho)**: Catálogo com 10.000 exemplares MUST filtrar por raridade em menos de 1 s; a classificação não pode degradar a abertura do Catálogo (R.7).
- **NFR-004 (acessibilidade)**: indicadores e filtros MUST ter rótulo acessível, contraste AA, alvo de toque mínimo e funcionar com fonte ampliada (Art. IV, VII).
- **NFR-005 (responsividade)**: MUST funcionar em 360 dp a tablet/dobrável, retrato e paisagem, sem corte ou sobreposição (Art. VII).
- **NFR-006 (tema)**: MUST respeitar tema claro e escuro, incluindo cores dos indicadores de família/situação.
- **NFR-007 (idioma)**: interface, mensagens e relatórios em pt-BR; identificadores de código em inglês.
- **NFR-008 (privacidade)**: classificações, fontes e fotos permanecem locais; nenhum dado é enviado a terceiros.
- **NFR-009 (rastreabilidade)**: toda alteração de classificação gera histórico consultável.
- **NFR-010 (compatibilidade)**: backup de schema 4 deve abrir no schema 5; backup de schema 5 não deve ser aberto silenciosamente em versão anterior.

### 6.11 Regras de negócio

- **RN-01**: Classificação não é autenticação. O app registra o que o usuário sabe e a fonte; não certifica a peça.
- **RN-02**: Um mesmo tipo não se repete no mesmo alvo.
- **RN-03**: Classificação confirmada exige fonte de categoria elegível (oficial, distribuidor ou publicação especializada); sem fonte elegível, a situação máxima é "informada pelo colecionador".
- **RN-04**: A classificação não altera valor, total investido, avaliação nem estimativa de mercado.
- **RN-05**: A classificação não altera o fingerprint nem o agrupamento de duplicados.
- **RN-06**: Desativar tipo não apaga classificação; remover tipo com uso é bloqueado.
- **RN-07**: Tiragem só é "confirmada" com fonte confiável; caso contrário, é observação.
- **RN-08**: A situação mais forte prevalece em consolidações (confirmada > contestada > informada > pendente), preservando o histórico das duas.
- **RN-09**: Importação nunca eleva a situação a "confirmada" sem fonte válida.
- **RN-10**: Categorias não se aplicam universalmente a todos os fabricantes; o sistema não impõe TH/STH a marcas que não as usam.

## 7. Key Entities / modelo conceitual

| Entidade | Representa | Atributos conceituais | Relacionamentos |
|---|---|---|---|
| **Tipo de classificação** (`RarityType`) | Categoria do catálogo de referência | id, nome, família (A–D), descrição, características de identificação, escopo (variante/exemplar), fabricantes aplicáveis (opcional), ativo, ordem, predefinido | 1:N classificações; N:N fabricantes (opcional) |
| **Classificação** (`RarityClassification`) | Vínculo entre um alvo e um tipo | id, tipo, variante (obrigatório), exemplar (opcional, quando escopo do tipo), situação, nome da edição, série, ano, fabricante, código, tiragem, região, evento, loja/distribuidor, descrição, observações, criado/atualizado | N:1 tipo; N:1 variante; N:1 exemplar; 1:N fontes; 1:N referências de foto |
| **Fonte** (`RaritySource`) | Origem que sustenta a classificação | id, classificação, categoria (oficial, distribuidor, especializada, colecionador, usuário, outra), título, referência/URL, data da consulta, observação | N:1 classificação |
| **Evidência fotográfica** | Foto existente usada como prova | id da foto, classificação, legenda opcional | N:1 classificação; N:1 foto (sem posse do arquivo) |
| **Tipo × fabricante** (opcional) | Aplicabilidade | tipo, fabricante | — |
| **Histórico** | Trilha de alterações | reaproveita `history_entry` com `entity_type = rarity_classification` | polimórfico |

**Invariantes**: classificação sempre ligada a uma variante existente; vínculo com exemplar só quando o tipo permitir e o exemplar pertencer à variante; nenhuma classificação órfã após merge/split/arquivamento; fonte obrigatória para situação confirmada.

**Projeções de leitura**: resumo por variante (tipos ativos + situação mais forte), contagens por família/situação/fabricante/série/ano para catálogo e relatório, linha do histórico por classificação.

## 8. Fluxos de interface

### 8.1 Cadastrar/editar classificação (variante)

1. Formulário de variante → seção opcional "Classificações" (recolhida quando vazia).
2. "Adicionar classificação" → seletor por família, com busca e descrição curta; tipos desativados não aparecem.
3. Formulário da classificação: tipo (fixo após criação), situação (padrão "informada"), fonte (obrigatória se confirmada), campos complementares pertinentes, fotos do exemplar (se houver) e referências.
4. Salvar → validação → gravação + histórico → retorno à variante com resumo atualizado.
5. Editar/remover pelos mesmos controles; remoção pede confirmação com resumo do que será mantido.

### 8.2 Catálogo

1. Cartão da variante: indicador discreto (ícone/etiqueta curta por família) + contagem; toque no indicador abre detalhe das classificações (bottom sheet) com situação.
2. Ação "Filtrar" no cabeçalho → painel com famílias, tipos e situação; chips ativos visíveis abaixo da busca.
3. Busca por termo e filtros coexistem; limpar um não limpa o outro.
4. Estado vazio explica a combinação e oferece "Limpar filtros".

### 8.3 Ficha da variante / exemplar / modelo

- Bloco "Classificações" com tipo, situação (rótulo + ícone), fonte resumida e atalho para editar/histórico.
- No exemplar: seção "Error Car" quando houver classificação de escopo exemplar.
- No modelo: resumo "N de M variantes classificadas" com atalho para o filtro.

### 8.4 Relatório

- Tela Relatórios → opção "Incluir raridades" marcada por padrão no relatório de inventário.
- Saída: seção de resumo (contagens por tipo/família/situação) + tabela por variante classificada; planilha adicional no XLSX; CSV com colunas de classificação.

## 9. Estratégia de testes

Testes de domínio (JVM) para regras; testes instrumentados/Compose para telas, tema e classes de janela; testes de dados para migração, DAO, importação e backup.

| # | Cenário obrigatório | Tipo | Requisito |
|---|---|---|---|
| T01 | Classificar variante como TH | Domínio + UI | FR-3060/3061 |
| T02 | Classificar variante como STH | Domínio + UI | FR-3061 |
| T03 | Classificar variante como Chase | Domínio + UI | FR-3061 |
| T04 | Registrar edição limitada com tiragem confirmada | Domínio | FR-3066/3068 |
| T05 | Registrar variante especial (cor/rodas) | Domínio | FR-3077 |
| T06 | Registrar Error Car no exemplar | Domínio + UI | FR-3064 |
| T07 | Múltiplas classificações independentes | Domínio + UI | FR-3060/3063 |
| T08 | Classificação pendente de confirmação | Domínio | FR-3070/3071 |
| T09 | Confirmar posteriormente com fonte | Domínio + histórico | FR-3072/3073 |
| T10 | Registrar fontes por categoria | Domínio | FR-3074 |
| T11 | Editar e remover classificação preservando dados | Domínio + UI | FR-3090/3091 |
| T12 | Pesquisar por tipo de raridade | UI/VM | FR-3085 |
| T13 | Combinar filtro de raridade com busca | UI/VM | FR-3082–3084 |
| T14 | Exibir classificações no Catálogo (uma vez por variante) | UI | FR-3080/3083 |
| T15 | Gerar relatório sem contagem dupla | Relatório | FR-3086–3088 |
| T16 | Preservar dados originais (variante, exemplar, fotos, valores) | Dados | FR-3091/NFR-002 |
| T17 | Funcionar offline (sem rede disponível) | Instrumentado | NFR-001 |
| T18 | Importar/exportar classificações e backup/restauração | Dados | FR-3094–3098 |
| T19 | Tema claro e escuro (indicadores e filtros) | UI | NFR-006 |
| T20 | Responsividade em 360 dp e tablet, retrato/paisagem, fonte 200% | UI | NFR-004/005 |
| T21 | Migração 4→5 preserva acervo | Dados | NFR-002 |
| T22 | Merge/split de variantes com classificações | Domínio | Edge cases |
| T23 | Bloqueio de classificação confirmada sem fonte | Domínio + UI | FR-3072 |
| T24 | Classificação não altera financeiro | Domínio + relatório | RN-04 |

## 10. Critérios de sucesso

### Measurable Outcomes

- **SC-3020**: O usuário classifica uma variante como especial em **até 3 toques** a partir da ficha, sem preencher campos obrigatórios novos.
- **SC-3021**: **100%** das classificações exibem situação e distinguem confirmada de não confirmada.
- **SC-3022**: **100%** das classificações confirmadas possuem ao menos uma fonte registrada (verificável por consulta).
- **SC-3023**: Filtrar o Catálogo por raridade em acervo de 10.000 exemplares responde em **menos de 1 s**.
- **SC-3024**: Relatório de raridades não apresenta **nenhuma** contagem duplicada em testes com múltiplas classificações.
- **SC-3025**: Backup/restauração preserva **100%** de tipos, classificações, fontes e históricos em teste de ida e volta.
- **SC-3026**: **100%** dos cenários T01–T24 aprovados, incluindo offline, tema e responsividade.
- **SC-3027**: Nenhum valor financeiro muda após classificação (verificação automatizada).
- **SC-3028**: **Zero** classificações automáticas: nenhuma tela oferece tipo pré-selecionado por aparência/cor/preço.

## 11. Dependências

| Dependência | Situação | Impacto |
|---|---|---|
| Modelo Variante/Exemplar e fingerprint | Implementado (Room v4) | Base da associação e das regras de integridade |
| `history_entry` append-only | Implementado | Histórico sem tabela nova |
| Pesquisa integrada do Catálogo (SPEC 011) | Implementado | Ponto de combinação do filtro |
| Filtros gerais de Catálogo | **Não existem** | Esta SPEC cria apenas o filtro de raridade; filtros de cor/ano ficam para SPEC futura |
| Fotografias por exemplar | Implementado | Evidência reaproveita fotos existentes |
| Relatório de inventário PDF/XLSX/CSV | Implementado | Recebe a seção de raridades |
| Importação CSV e backup | Implementado | Recebem colunas/tabelas novas |
| Desejos com referência | Implementado | Reaproveita padrão de referência; sem alteração de regra |
| Merge/Split de variantes | Implementado | Regras de consolidação de classificação |
| Migração Room 4→5 + schema exportado | A criar no plano | Deve preservar dados e permitir reversão por backup |
| Aprovação das decisões da seção 14 | **Resolvida em 2026-12-10** | Libera `/speckit-plan` |

## 12. Riscos

| Risco | Prob. | Impacto | Mitigação |
|---|---|---|---|
| Confundir classificação com valor | Média | Alto | RN-04, FR-3089, SC-3027; texto explícito na interface |
| Usuário marcar tudo como "confirmado" | Média | Alto | FR-3072 exige fonte; FR-3075 não apresenta como fato; auditoria no histórico |
| Sobrecarga do cadastro | Média | Médio | Seção opcional recolhida; nenhum campo obrigatório (FR-3067, SC-3020) |
| Modelagem presa a Hot Wheels | Média | Médio | IP.2/VI.2; tipos por fabricante opcionais; categorias desativáveis |
| Duplicação de classificações por importação repetida | Média | Médio | FR-3098 idempotência |
| Merge/split perder classificações | Baixa | Alto | T22; consolidação com RN-08 e histórico |
| Contagem dupla em relatórios | Média | Médio | FR-3088; T15 |
| Migração corromper acervo | Baixa | Crítico | NFR-002; T21; backup pré-migração |
| Filtro degradar Catálogo | Baixa | Médio | NFR-003; filtro em memória sobre o pipeline existente |
| Escopo crescer para IA/avaliação | Média | Alto | Fora de escopo explícito (2.2, D-04, D-09) |

## 13. Matriz de rastreabilidade (resumo)

| Requisito do pedido | Requisitos da SPEC | Testes |
|---|---|---|
| RF01 classificação | FR-3060–3065 | T01–T03, T06 |
| RF02 múltiplas | FR-3060, FR-3063 | T07, T23 |
| RF03 complementares | FR-3066–3069 | T04, T10 |
| RF04 situação | FR-3070–3075 | T08, T09, T23 |
| RF05 identificação visual | FR-3066, FR-3069, FR-3076, D-06 | T10, sem automação |
| RF06 variantes | FR-3077–3079 | T05, T22 |
| RF07 catálogo | FR-3080–3081 | T14 |
| RF08 filtros/pesquisa | FR-3082–3085, FR-3102 | T12, T13 |
| RF09 relatórios | FR-3086–3089 | T15 |
| RF10 histórico/edição | FR-3090–3093 | T11, T16 |
| Catálogo de referência | FR-3099–3101 | T01–T03 |
| Fontes/confiabilidade | FR-3072, FR-3074, RN-03/07/09 | T09, T10 |
| Offline | NFR-001 | T17 |
| Importação/exportação | FR-3094–3098 | T18 |
| Interface/tema/responsividade | NFR-004–006 | T19, T20 |

## 14. Decisões de escopo e pendências

### Resolvidas na sessão de esclarecimento de 2026-12-10

| # | Decisão | Resposta aprovada | Onde foi incorporada |
|---|---|---|---|
| 1 | Nível da classificação | Variante; Error Car pode ser do exemplar (D-01) | D-01, FR-3064 |
| 2 | Escopo do filtro no Catálogo | Somente raridade/confirmação; filtros gerais em SPEC futura | Seção 3, FR-3082 |
| 3 | Evidência fotográfica | Fotos do exemplar + referência/URL, sem tabela própria (D-06) | D-06, FR-3066 |
| 4 | Fonte que confirma | Oficial, distribuidor ou publicação especializada; colecionador/usuário não confirma | FR-3072, RN-03 |
| 5 | Lógica de múltiplos filtros | OU entre tipos; E entre dimensões (tipo, situação, termo) | FR-3102 |

### Incorporadas ao escopo (não são pendências)

- Classificações entram no índice de busca por termo (FR-3085).
- Recorte de raridades dentro do relatório de inventário existente (FR-3086–3088).
- Consolidação de classificações em merge de variantes, com a situação mais forte (RN-08, edge cases).

### Evolução futura (não implementar agora)

- Reconhecimento assistido por foto/IA como sugestão pendente (D-09).
- Catálogo mundial de referência de raridades, atualizável online de forma opcional.
- Sincronização de classificações entre aparelhos (fora da v1, A13).
- Galeria pública/vitrine de peças especiais (fora da v1, A8).
- Filtros gerais de Catálogo (cor, ano, fabricante).

### Dependências de outras SPECs

- SPEC 011 (pesquisa no Catálogo) — ponto de integração do filtro.
- SPEC 007 (negociação de qualquer exemplar) — garante que classificação não interfira em ofertas.
- SPEC 014 (endurecer importação) — base para validação das novas colunas.
- SPEC 017 (restauração de integridade) — base para backup/restauração com novas tabelas.

### Decisões arquiteturais pendentes (para ADR no plano)

- Forma de armazenamento do vínculo opcional com exemplar (coluna anulável vs tabela de alvo polimórfico) e seu reflexo no índice único parcial.
- Estratégia de seed dos tipos predefinidos (callback de criação do banco vs migração de dados), considerando que o banco já está na versão 4.
- Formato do resumo de classificação no `search_index` (campo agregado vs índice próprio), sem quebrar a busca existente.
- Representação da "situação mais forte" e das fontes na exportação CSV, preservando leitura por versões anteriores.

## 15. Assumptions

- O aplicativo é de instância pessoal única, offline-first (A1/A10), sem contas; portanto não há permissões por usuário nem conflito multiusuário.
- O acervo de referência é o do próprio usuário; não há catálogo mundial obrigatório (A3).
- O usuário entende a diferença entre "acredito que é raro" e "está confirmado"; a interface reforça, mas não substitui, esse julgamento.
- A classificação é feita predominantemente na variante; Error Cars são exceção tratada no exemplar.
- Relatórios de raridade são recortes do inventário existente; não há dashboard novo nesta versão.
- O volume de referência continua o da Constituição: até 10.000 exemplares e 50.000 fotos (A6/R.7).
- Não há requisito legal de retenção específico para classificações; aplicam-se as regras de privacidade e backup já existentes.
- A primeira versão não altera o esquema de identidade de Modelo/Variante/Exemplar nem o `fingerprint`.

## 16. Critérios de conclusão

- [x] Decisões essenciais da seção 14 aprovadas e registradas (sessão de 2026-12-10).
- [ ] Plano (`/speckit-plan`) e tarefas (`/speckit-tasks`) derivados desta SPEC.
- [ ] Migração 4→5 com schema exportado e teste de preservação aprovado.
- [ ] FR-3060–FR-3101 e NFR-001–NFR-010 verificados.
- [ ] T01–T24 aprovados, incluindo offline, tema claro/escuro e classes de janela.
- [ ] SC-3020–SC-3028 medidos e registrados.
- [ ] Matriz de rastreabilidade completa (G5) sem requisito órfão.
- [ ] Confirmação de que nenhum valor financeiro é derivado de classificação.

---

**Nenhuma implementação foi realizada nesta etapa.** Este documento é a especificação da funcionalidade; código, migração, telas e testes serão produzidos apenas após aprovação e nas fases seguintes do Spec Kit.
