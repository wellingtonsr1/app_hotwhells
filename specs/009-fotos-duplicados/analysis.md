# Análise: Fotografias na tela Duplicados

**Data**: 2026-11-30 | **Artefatos**: `spec.md`, `plan.md`, `tasks.md`

## Consistência entre artefatos

| Requisito | Plano | Tarefas | Estado |
|---|---|---|---|
| FR-701/702 (foto principal = Catálogo) | D-01 | T701–T703 | Coberto |
| FR-703 (mesmo componente/cache) | D-03 | T704 | Coberto |
| FR-704/NFR-701 (uma consulta) | D-01, NFR-503 | T702 | Coberto |
| FR-705 (marcador sem foto) | D-03 | T705 | Coberto |
| FR-706/707/708 (dados e ações preservados) | — | T704 | Coberto |
| FR-709 (agrupamento intocado) | D-05 | — | Coberto por ausência de mudança |
| FR-710/711 (layout/miniatura) | D-04 | T704 | Coberto |
| FR-712/714 (classes de janela/tema) | D-04 | T707, T711 | Coberto |
| FR-713 (descrição semântica) | — | T706 | Coberto |
| FR-715/716 (sem esquema/dependência/regra) | D-05 | — | Coberto por ausência de mudança |
| FR-717 (testes verdes) | — | T710 | Verificado |
| FR-718 (projeção no domínio) | D-02 | T701, T703 | Coberto |

## Cobertura dos critérios de aceitação da spec original

| Critério | Verificação | Resultado |
|---|---|---|
| Grupo com foto cadastrada | `grupo carrega a foto principal da variante` | Passou |
| Grupo sem foto | `grupo sem foto fica com caminho nulo` + marcador do `ItemThumbnail` | Passou (dados); placeholder por reaproveitamento |
| Grupo com vários exemplares | Agrupamento existente inalterado; foto única por grupo | Preservado |
| Variantes diferentes do mesmo modelo | Consulta agrupa por `variant_id`; foto é por variante | Preservado |
| Carregamento e rolagem | `AsyncImage` do `ItemThumbnail`; sem consulta por linha | Preservado |
| Tema claro e escuro | Cores vêm do `MaterialTheme`; nenhuma cor fixa inserida | Preservado |
| Responsividade | `AdaptiveGrid` 320 dp; texto com `weight(1f)` | Preservado; `DuplicatesResponsiveTest` verde no emulador |
| Disponibilidade e Negociar | `DuplicateRow` inalterado | Preservado |

## Lacunas e limitações

- Os testes instrumentados de UI foram executados no emulador `hw_test` (API 36): `DuplicatesResponsiveTest`, `DuplicatesFlowTest` e `DuplicatesUnchangedTest` — 5 testes, 0 falhas.
- Não há teste de UI dedicado a comparar o pixel da miniatura de Duplicados com o do Catálogo; a igualdade da origem é garantida pela mesma subconsulta e o teste de consulta cobre o caminho retornado.
- O marcador sem foto é o mesmo componente do Catálogo, já coberto pelos testes de aparência existentes.

## Conclusão

Sem inconsistências entre spec, plano e tarefas. Sem violação da constituição. A implementação não altera esquema, dependências, regras de duplicados nem as ações de disponibilidade/negociação.
