# Contrato de interface — Ficha do exemplar e tela de edição

**Feature**: 024-ficha-exemplar | **Date**: 2026-12-15

Contrato interno de UI/navegação (sem API externa). Serve a testes de UI e à implementação.

## Destinos

| Destino | Rota | Entrada | Saída |
|---|---|---|---|
| `Destination.ExemplarDetail` (ficha) | `exemplar/{exemplarId}` | todas as entradas atuais: Catálogo, lista de exemplares, localização, duplicados, negociação | voltar → origem; `finished` (Arquivar/Excluir) → `onDone()` |
| `Destination.ExemplarEdit` (edição) | `exemplar/{exemplarId}/edit` | lápis «Editar exemplar» na ficha | Salvar (sucesso), Cancelar ou descartar → `popBackStack()` para a ficha |

Regra: nenhuma outra rota existente muda. `VariantForm`/`VariantEdit` não são tocados.

## Ficha do exemplar (`ExemplarDetailScreen`)

**Cabeçalho (`SubscreenTopBar`)**
- Voltar (retorna à origem).
- Título: código do exemplar (ex.: `HW-000081`).
- Ação «Etiqueta»: abre a prévia da etiqueta com este exemplar (`onLabel(LabelPreset.forExemplar(id))`, `autoPreview = true`).
- Ação «Editar exemplar»: ícone de lápis, `contentDescription` «Editar exemplar», navega para `ExemplarEdit`.
- Ajuda `?` (`HelpTopBarAction`): mantida na barra do topo, como hoje.

**Conteúdo somente leitura (sem `OutlinedTextField`, sem chips clicáveis, sem botão de salvar)**
1. Datas de cadastro/alteração e selo de arquivado (quando arquivado).
2. Cartão-resumo da variante: miniatura, nome do modelo, cor/ano. Sem ação de editar variante.
3. **Condição**: valor em texto/selo (ex.: «Lacrado»).
4. **Embalagem**: valor em texto/selo; se nulo, «Não informada».
5. **Observações**: texto; se vazio, «Não informado».
6. **Classificações**: lista em leitura + ação explícita «Adicionar/Remover classificação» (fluxos atuais).
7. **Fotografias**: `PhotoGrid` em modo somente leitura com abas/seletor de ângulo como filtro; toque amplia a foto (visualizador atual); sem Galeria/Câmera e sem ações de remover/editar/definir principal; se não houver fotos, «Sem fotos».
8. **Disponibilidade e negociação**: textos atuais + ações explícitas «Ofertando» e «Negociar» com os comportamentos atuais.
9. **Aquisição**: resumo atual (total, sem valor ou «Nenhuma aquisição registrada») + ação explícita que abre sheet com os campos atuais (preço, frete, desconto, data, loja, vendedor, forma, observações) e «Salvar aquisição».
10. **Avaliação**: valores/histórico atuais em leitura + ação «Adicionar avaliação» que abre sheet com os campos atuais e o botão atual.
11. **Localização e movimentação**: localização atual e histórico de movimentação em leitura + ação «Mover» que abre sheet com destino e nota atuais e o botão atual.
12. **Dependentes**: avisos/bloqueios atuais em leitura.
13. **Arquivar/Excluir**: `CompactActionRow` no fim do conteúdo, como hoje, com as confirmações atuais.

**Estados**
- Carregando: indicador atual.
- Inexistente (`notFound`): mensagem atual e retorno seguro.
- Erros/avisos: snackbar atual (`message`).
- Arquivado: selo e bloqueios atuais.

**Regras de leitura**
- Nenhum toque em texto/selo altera dado (FR-5008).
- A ficha nunca grava; ações explícitas gravam pelos handlers atuais do ViewModel.
- A ficha mantém a coluna e o padding atuais (`Scaffold.contentPadding` + `horizontal = 20.dp`, `vertical = 16.dp`, espaçamento 14 dp, largura total, sem `FormColumn`); divisores, tipografia e botões seguem os das telas atuais (FR-5023/FR-5024).

## Edição do exemplar (`ExemplarEditScreen`)

**Cabeçalho**
- Voltar (seta): tenta sair pela regra de descarte.
- Título: «Editar exemplar <código>».

**Conteúdo (formulário)**
- Usa `FormColumn` como os demais formulários, com a barra fixa fora da rolagem.
- Condição (chips atuais).
- Embalagem (chips atuais).
- Observações (campo atual).
- Fotografias: `PhotoGrid` completo atual (abas de ângulo, Galeria/Câmera, remover, definir principal, girar/editar, restaurar) — adicionar/remover/principal pendentes até «Salvar alterações» (research D4).

**Barra fixa no rodapé**
- «Cancelar» (secundário) e «Salvar alterações» (primário).
- «Salvar alterações» desabilitado enquanto `!hasPendingChanges || saving || loading || notFound`; habilitado quando há alteração pendente.
- A barra fica visível e sobe acima do teclado (`imePadding`/insets).

**Saída e confirmação**
- Sem alteração pendente (`!hasPendingChanges`): Cancelar, seta de voltar e gesto do sistema fazem `popBackStack()` direto, sem diálogo.
- Com alteração pendente: Cancelar, seta de voltar e gesto abrem diálogo de confirmação com «Descartar» e «Continuar editando». «Descartar» faz `popBackStack()` sem gravar; «Continuar editando» fecha o diálogo.
- Texto do diálogo deixa claro que descarta Condição, Embalagem e Observações (fotos já gravadas não são revertidas).
- Salvar: desabilitado enquanto `saving`; em sucesso volta à ficha com os dados atualizados; em erro mostra a mensagem atual e mantém a edição; conflito de versão mantém o diálogo atual.

**Estados**
- Carregando, inexistente, salvando e conflito: comportamentos atuais do ViewModel.

## Acessibilidade e responsividade

- Todos os textos vêm de `strings.xml` (pt-BR).
- Alvos de toque ≥ 48 dp; ícone de lápis com `contentDescription` «Editar exemplar»; botões com rótulo textual.
- Elementos de leitura da ficha não têm aparência de campo ou botão (sem `OutlinedTextField`, sem `FilterChip` interativo, sem contorno de ação).
- Classes de janela compacta, média e expandida: ficha mantém a coluna atual; edição usa `FormColumn` com largura máxima; sem corte de texto com fonte ampliada; tema claro/escuro.

## Mapa de testes por requisito

| Requisito | Teste principal |
|---|---|
| FR-5001, FR-5008, SC-001/002 | `ExemplarDetailScreenTest`: ficha sem campos; toque em selo não altera |
| FR-5002, FR-5003, FR-5004, FR-5006 | `ExemplarDetailScreenTest`: cabeçalho, cartão-resumo, valores, vazios, galeria |
| FR-5005, FR-5017, FR-5018 | `ExemplarEditTest`/`ExemplarDetailScreenTest`: ações explícitas, etiqueta, arquivado/inexistente |
| FR-5007, FR-5009, FR-5014–FR-5016 | testes de navegação e título |
| FR-5010–FR-5013, SC-003/004 | `ExemplarDetailViewModelTest` + `ExemplarEditTest`: pendência, salvar, cancelar/voltar |
| FR-5019 | regressão: `VariantForm`/«Editar variante» inalterados |
| FR-5020–FR-5024, SC-006 | testes de acessibilidade, tema e tamanho de tela |
