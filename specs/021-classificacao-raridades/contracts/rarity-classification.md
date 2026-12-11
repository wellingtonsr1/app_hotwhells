# Contrato — Classificação de raridades (domínio e interface)

**Feature**: `021-classificacao-raridades` | **Date**: 2026-12-10 | **Modelo**: [data-model.md](../data-model.md)

Este contrato define o comportamento observável que os testes T01–T24 verificam. Nomes de classes são indicativos; a semântica e as mensagens são vinculantes.

## 1. Comandos de domínio

### 1.1 `SaveRarityClassification`

Entrada: `variantId`, `typeId`, `exemplarId?`, `status`, campos complementares opcionais, `sources`, `photoIds`.

Pré-condições:
- variante existe e não está arquivada (classificar variante arquivada é bloqueado com mensagem);
- tipo existe, está ativo e seu `target_scope` é compatível com a presença de `exemplarId`;
- quando `exemplarId` existe, o exemplar pertence a `variantId` e está ativo (status `OWNED` ou equivalente existente);
- não existe outra classificação ativa do mesmo tipo para o mesmo alvo (exceto a própria, em edição).

Pós-condições:
- classificação criada ou atualizada com `updated_at`;
- situação `CONFIRMED` só persiste com ≥ 1 fonte elegível;
- `production_quantity`, se presente, > 0;
- `history_entry` recebe uma entrada por campo alterado (`type`, `status`, `source`, `data`);
- dados da variante, exemplar, fotos, valores e localização inalterados.

### 1.2 `RemoveRarityClassification`

Entrada: `classificationId`, `reason?`.

- Exige confirmação explícita na UI.
- Remove fontes e vínculos de foto em cascata; grava `history_entry` com `field = "deleted"` e resumo `tipo — situação`.
- Não remove fotos, exemplares, variantes, valores nem notas do exemplar.
- Idempotente: remover classificação já removida devolve sucesso sem novo histórico.

### 1.3 `SaveRarityType` / `SetRarityTypeActive`

- Criar tipo de usuário: nome único (sem caixa/acento), família, escopo, descrição e características opcionais.
- Tipo de sistema: permite renomear exibição, descrição e características; não permite trocar `code`, `target_scope` nem excluir.
- Desativar: `is_active = 0`; classificações existentes permanecem e continuam editáveis.
- Excluir tipo de usuário: somente sem classificações vinculadas; caso contrário, bloquear e oferecer desativar.
- Nenhuma operação apaga histórico.

## 2. Validações e mensagens

| Código | Condição | Mensagem (pt-BR) |
|---|---|---|
| `RARITY_TYPE_REQUIRED` | tipo ausente | "Escolha o tipo de classificação." |
| `RARITY_TYPE_INACTIVE` | tipo desativado | "Este tipo está desativado. Reative-o em Ajustes para usar." |
| `RARITY_SCOPE_MISMATCH` | exemplar em tipo de variante ou vice-versa | "Este tipo é aplicado à variante." / "Este tipo é aplicado a um exemplar." |
| `RARITY_EXEMPLAR_REQUIRED` | tipo de escopo exemplar sem exemplar | "Escolha o exemplar com o erro." |
| `RARITY_EXEMPLAR_NOT_IN_VARIANT` | exemplar de outra variante | "O exemplar selecionado não pertence a esta variante." |
| `RARITY_DUPLICATE` | mesmo tipo e alvo | "Esta variante já tem essa classificação." |
| `RARITY_CONFIRMATION_REQUIRES_SOURCE` | confirmada sem fonte elegível | "Para confirmar, registre uma fonte oficial, de distribuidor ou publicação especializada." |
| `RARITY_SOURCE_INELIGIBLE` | fonte de colecionador/usuário para confirmar | "Fonte de colecionador ou do próprio usuário mantém a classificação como informada." |
| `RARITY_QUANTITY_INVALID` | tiragem ≤ 0 | "A tiragem deve ser maior que zero. Deixe vazio se não souber." |
| `RARITY_YEAR_INVALID` | ano fora do intervalo | "Informe um ano válido." |
| `RARITY_NAME_DUPLICATE` | nome de tipo repetido | "Já existe um tipo com esse nome." |
| `RARITY_TYPE_IN_USE` | exclusão de tipo com uso | "Este tipo tem classificações. Desative-o em vez de excluir." |
| `RARITY_VARIANT_ARCHIVED` | variante arquivada | "Reative a variante para alterar classificações." |

Validação de situação:
- `CONFIRMED` exige fonte elegível; sem ela, a UI não habilita o botão e explica a regra.
- `DISPUTED` exige fonte (qualquer) ou observação com pelo menos 10 caracteres.
- `PENDING` e `REPORTED` não exigem fonte.

## 3. Situação mais forte e consolidação

Ordem canônica: `CONFIRMED` (3) > `DISPUTED` (2) > `REPORTED` (1) > `PENDING` (0).

- Selo do Catálogo exibe a situação mais forte da variante; o detalhe lista todas as situações.
- Merge de variantes: vence a classificação de situação mais forte; em empate, a mais antiga (`created_at`); fontes da perdedora são anexadas; histórico registra a consolidação.
- Nenhuma consolidação apaga fonte ou histórico.

## 4. Contrato do Catálogo

### 4.1 Selo no cartão

- Presente apenas quando `count ≥ 1`.
- Renderização: ícone de estrela + `count` (ex.: "2"), em cor neutra do tema, sem deslocar texto existente.
- `contentDescription`: "2 classificações especiais; situação: confirmada" (situação mais forte; plural correto).
- Toque no selo abre folha com tipo, situação e fonte resumida de cada classificação; a folha é somente leitura, com atalho para a ficha.
- Com mais de 4 classificações, a folha lista todas com rolagem; o cartão continua mostrando apenas a contagem.

### 4.2 Filtro

- Ação "Filtrar" no cabeçalho do Catálogo, com contagem de filtros ativos no rótulo acessível.
- Folha com duas seções: **Tipo** (agrupado por família; seleção múltipla) e **Situação** (seleção múltipla).
- Semântica: OU dentro de cada seção; E entre seções; E com o termo de busca (R-05).
- Chips dos filtros ativos aparecem abaixo da busca quando abertos; "Limpar" remove apenas o filtro, preservando o termo; fechar a busca preserva o filtro.
- Estado vazio: "Nenhuma miniatura corresponde à busca e aos filtros." com ações "Limpar filtros" e "Limpar busca" separadas.
- Cada variante aparece no máximo uma vez, mesmo com várias classificações.
- Busca por termo encontra o nome do tipo ("chase", "treasure") e a família; não altera o resultado financeiro nem a ordenação existente.

### 4.3 Ficha da variante

- Seção "Classificações" recolhida quando vazia; expandida quando há dados.
- Cada item: nome do tipo, situação (texto + ícone), fonte principal (título + categoria), ações "Editar", "Histórico" e "Remover".
- **Fonte principal**: fonte elegível mais antiga por `consulted_at`; em empate ou ausência, a mais antiga por `created_at`; se não houver elegível, a mais antiga de qualquer categoria; empate final pelo menor `id`. A mesma regra vale para CSV e relatório.
- Botão "Adicionar classificação" abre seletor por família, com busca; tipos `EXEMPLAR` não aparecem aqui.
- Error Cars existentes aparecem em bloco separado, "Por exemplar", com código interno e atalho para a unidade.
- No cadastro novo, a seção mostra a dica "Salve a variante para registrar classificações"; nenhum campo é obrigatório.

### 4.4 Ficha do exemplar

- Ação "Registrar erro de fabricação" abre a mesma folha, limitada a tipos `EXEMPLAR`.
- Exibe tipo, situação, fonte e vínculo com as fotos do exemplar.
- Remover Error Car não afeta a variante nem outras unidades.

### 4.5 Ajustes — Tipos de raridade

- Lista agrupada por família, com ativo/inativo, contagem de uso e origem (predefinido/usuário).
- Criar/editar tipo de usuário; ativar/desativar; excluir apenas sem uso.
- Tipos de sistema: editar nome exibido/descrição; não excluir.
- Toda alteração mostra feedback de sucesso/falha (Art. IV.4).

## 5. Acessibilidade e adaptação

- Todo selo, chip e ação tem rótulo para leitor de tela; a contagem não é a única informação.
- Alvos de toque ≥ 48 dp; contraste AA nos estados claro/escuro.
- Fonte 200%: chips quebram linha, a folha rola e nenhum texto é cortado.
- 360 dp: selo não empurra o nome do modelo para fora; filtro ocupa a largura com margem.
- Tablet/dobrável: folha limitada em largura, conteúdo em duas colunas quando houver espaço; mesma ordem de leitura.
- Retrato/paisagem: estado do filtro e do termo preservado ao girar.

## 6. Histórico

- Criar: `field = "type"`, `new_value = <tipo>`, `source = "rarity"`.
- Alterar situação: `field = "status"`, `old_value`/`new_value` legíveis, data e motivo (se informado) em `source`/observação.
- Alterar dados: uma entrada por campo alterado, com valores anteriores/novos.
- Remover: `field = "deleted"`, `new_value = "<tipo> — <situação>"`.
- A ficha mostra as entradas em ordem decrescente de data, sem editar o passado.

## 7. Terminologia

| Termo canônico | Uso | Evitar |
|---|---|---|
| **Classificação especial** | Rótulo guarda-chuva exibido ao usuário | "rara" como rótulo ou estado |
| **Rara** | Apenas em texto descritivo de um tipo, nunca como situação | "Rara" como selo, filtro ou status |
| **Error Car** | Nome do tipo e da classificação de escopo exemplar | Usar "erro" como tipo; "Error Car" na variante |
| **Erro de fabricação** | Explicação em linguagem simples na ação do exemplar | Nome alternativo do tipo |
| **Tipo** | Categoria do catálogo de referência | "raridade" para o tipo |
| **Situação** | Nível de confirmação (`CONFIRMED`, `REPORTED`, `PENDING`, `DISPUTED`) | "status" na interface |
| **Fonte** | Origem que sustenta a classificação | "referência" para a fonte inteira |
| **Não confirmada** | Situação `REPORTED`, `PENDING` ou `DISPUTED` | "rara" ou "especial" como se fossem confirmação |

Regras: o selo do Catálogo mostra contagem + situação, nunca só "rara"; a ficha usa "classificação especial" como título da seção; o formulário usa "Error Car" com a explicação "erro de fabricação" uma única vez.

## 8. Não conformidades que devem falhar em teste

1. Persistir `CONFIRMED` sem fonte elegível.
2. Criar duas classificações do mesmo tipo para a mesma variante.
3. Criar duas classificações do mesmo tipo para o mesmo exemplar.
4. Aceitar exemplar de outra variante.
5. Oferecer Error Car no formulário da variante.
6. Exibir selo "rara" sem situação.
7. Filtrar por tipo e retornar a mesma variante duas vezes.
8. Somar valores financeiros no relatório de raridades.
9. Reativar automaticamente tipo desativado ao reinstalar o seed.
10. Apagar classificação ao arquivar variante.
11. Copiar classificação de variante no split.
12. Perder fontes ao consolidar merge.
