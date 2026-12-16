# Implementation Plan: Ficha somente leitura do exemplar e tela de edição

**Branch**: `024-ficha-exemplar` | **Date**: 2026-12-15 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/024-ficha-exemplar/spec.md` (esclarecida em 2026-12-15)

## Summary

Separar a tela atual do exemplar em dois destinos, reaproveitando `ExemplarDetailViewModel` e os componentes existentes:

1. **Ficha do exemplar (`ExemplarDetail`)**: somente leitura — barra do topo com código, lápis «Editar exemplar», «Etiqueta» e ajuda `?` (`HelpTopBarAction`); resumo da variante, Condição, Embalagem, Observações, datas, Classificações, Disponibilidade/Negociação, resumo de Aquisição e Avaliação, Localização e histórico de movimentação, galeria de fotos por ângulo (sem ações de alterar); Arquivar/Excluir no `CompactActionRow` do fim do conteúdo, como hoje. Ficha e edição mantêm a coluna atual (`Scaffold.contentPadding` + 20/16 dp, espaçamento 14 dp); a edição usa `FormColumn` como os demais formulários.
2. **Ações explícitas na ficha**: Ofertar/Negociar, adicionar/remover classificação, «Editar aquisição», «Adicionar avaliação» e «Mover» abrem diálogo/sheet com os campos atuais (a ficha não tem campos).
3. **Tela «Editar exemplar» (`ExemplarEdit`)**: rota nova `exemplar/{exemplarId}/edit`, aberta pelo lápis; título «Editar exemplar <código>»; campos atuais de Condição, Embalagem, Observações e Fotos; barra fixa no rodapé com «Cancelar» e «Salvar alterações» (desabilitado sem alteração pendente).
4. **Sem mudança de dados**: nenhuma entidade, coluna, regra de negócio, permissão ou dependência nova. A variante não é tocada.

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM 17

**Primary Dependencies**: Compose BOM 2025.01.00 + Material 3, Navigation Compose, Hilt 2.53.1, Room 2.6.1 (sem alteração de schema), `SubscreenTopBar`, `FormColumn`, `AppActionButton`, `CompactActionRow`, `PhotoGrid`, `AdaptiveFieldPair` (já existentes)

**Storage**: nenhuma tabela, coluna ou migração; schema Room continua **5**

**Testing**: JUnit/Robolectric em `:app` (VM/estado), Compose UI Test instrumentado (`ExemplarDetailScreenTest`, `PrimaryActionTest`, `ResponsiveCapturesTest`, `RaritySectionTest`)

**Target Platform**: Android API 26+, `compileSdk`/`targetSdk` 36, offline, sem permissão nova

**Project Type**: aplicativo Android multi-módulo (`:app`, `:core:domain`, `:core:data`, `:core:ui`)

**Performance Goals**: abertura de ficha e edição equivalente à tela atual; sem trabalho pesado na thread principal; nenhuma consulta nova

**Constraints**: só o exemplar neste escopo; sem alterar `VariantFormScreen`, «Editar variante», modelo de dados, etiqueta ou rotas existentes de entrada; fotos adicionadas/removidas/principal ficam pendentes até «Salvar alterações» (ver research D4); seguir padding e padrão UX atuais (FR-5023/FR-5024)

**Scale/Scope**: 2 telas (1 ficha refatorada + 1 tela de edição nova), 1 rota nova, 3 arquivos de produção em `:app` + strings + testes; sem arquivos em `:core:*`

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio | Verificação | Status |
|---|---|---|
| I.1–I.8 — Modelo/Variante/Exemplar e histórico | Nenhuma entidade ou regra muda; variante só é lida; histórico de movimentação continua append-only | Passa |
| I.10–I.11 — migração e valores | Sem migração; nenhum valor monetário alterado no cálculo (Aquisição/Avaliação reutilizam regras atuais) | Passa |
| II.1–II.4 — módulos e fronteiras | Tudo em `:app/feature/catalog`; domínio e dados intocados | Passa |
| II.5 — reutilização antes de duplicar | Reusa `ExemplarDetailViewModel`, componentes `ui/components` e padrão de ficha de `ModelDetailScreen`; sem cópia de lógica | Passa |
| III — segurança e privacidade | Sem permissão, rede, telemetria ou novo dado | Passa |
| IV.4/IV.6 — feedback e acessibilidade | Strings pt-BR, rótulos semânticos, alvos ≥ 48 dp, ações destrutivas com confirmação | Passa |
| V.1–V.10 — testes e verificabilidade | Cenários mapeados em quickstart e contratos; testes UI/VM adaptados | Passa |
| VI.10 — offline | 100 % local | Passa |
| VII.2–VII.14 — classes de janela | Ficha mantém a coluna atual e a edição usa `FormColumn` com largura máxima; teste em 360 dp e tablet, retrato e paisagem | Passa |
| R.4–R.5 — dependências | Nenhuma dependência nova | Passa |
| R.13 — tamanho e startup | Sem biblioteca nova; delta esperado ≈ 0 | Passa |

Nenhuma violação; `Complexity Tracking` não se aplica.

## Project Structure

### Documentation (this feature)

```text
specs/024-ficha-exemplar/
├── plan.md                       # este arquivo
├── research.md                   # fase 0 (D1–D8)
├── data-model.md                 # fase 1
├── quickstart.md                 # fase 1
├── contracts/
│   └── exemplar-detail-ui.md     # telas, ações, estados e navegação
├── checklists/requirements.md
├── spec.md
└── tasks.md                      # /speckit-tasks (não criado aqui)
```

### Source Code (repository root)

```text
app/src/main/java/br/com/diecastcollector/
├── feature/catalog/
│   ├── ExemplarDetailScreen.kt     # EDITAR: ficha somente leitura + ações explícitas (sheets/diálogos)
│   ├── ExemplarEditScreen.kt       # NOVO: formulário (condição, embalagem, observações, fotos) + barra fixa
│   └── ExemplarDetailViewModel.kt  # EDITAR: snapshot de alteração pendente; handlers atuais mantidos
├── navigation/AppNavHost.kt        # EDITAR: rota ExemplarEdit; ExemplarDetail vira ficha
└── res/values/strings.xml          # EDITAR: novos textos pt-BR (títulos, botões, avisos)
app/src/androidTest/java/br/com/diecastcollector/
├── feature/catalog/ExemplarDetailScreenTest.kt   # EDITAR: ficha e edição
└── feature/catalog/ExemplarEditTest.kt           # NOVO: edição, cancelar, alteração pendente, ações
app/src/test/java/br/com/diecastcollector/feature/catalog/
└── ExemplarDetailViewModelTest.kt                # EDITAR/NOVO: alteração pendente e gravação
```

**Structure Decision**: as telas ficam em `:app/feature/catalog`, seguindo o padrão atual; nenhum módulo ou dependência nova. `ExemplarDetailViewModel` continua único para ficha e edição, evitando segunda lógica de carregamento/gravação.

## Fase 0 — Research (concluída)

Ver [research.md](./research.md): D1 rota e estado, D2 separação ficha × formulário, D3 alteração pendente, D4 fotos pendentes até «Salvar alterações», D5 Aquisição/Avaliação/Localização como ações explícitas, D6 padding e padrão UX, D7 navegação e retorno, D8 testes. Sem `NEEDS CLARIFICATION`.

Pontos decididos com base na spec e registrados em research (também em spec Clarifications):
- Aquisição, Avaliação e Localização hoje usam campos inline; com FR-5001/FR-5009 passam a ser leitura na ficha e edição em diálogo/sheet aberto por ação explícita.
- Fotos adicionadas, removidas ou definidas como principal ficam pendentes na edição e são descartadas por Cancelar; «alteração pendente» cobre Condição, Embalagem, Observações e essas ações de foto.
- Arquivar/Excluir permanecem no fim do conteúdo (`CompactActionRow`); a ajuda `?` permanece na barra do topo.
- Padding: a ficha mantém a coluna atual (`horizontal = 20.dp`, `vertical = 16.dp`, espaçamento 14 dp, largura total); a edição usa `FormColumn`.

## Fase 1 — Design (concluída)

- [data-model.md](./data-model.md): entidades e estados existentes; sem mudança de dados.
- [contracts/exemplar-detail-ui.md](./contracts/exemplar-detail-ui.md): contrato de interface — destinos, seções da ficha, ações explícitas, formulário, estados e navegação.
- [quickstart.md](./quickstart.md): cenários de validação ponta a ponta.

## Ordem de implementação (entrada para `/speckit/tasks`)

| # | Incremento | Entrega verificável | Requisitos |
|---|---|---|---|
| 1 | Base do ViewModel | `hasPendingChanges` comparando snapshot de condição, embalagem e observações; testes unitários | FR-5010, FR-5013, SC-004 |
| 2 | Rota e navegação | `ExemplarEdit` em `AppNavHost`; lápis na ficha navega; todas as entradas atuais abrem a ficha | FR-5007, FR-5009, FR-5014–FR-5016 |
| 3 | Ficha somente leitura | `ExemplarDetailScreen` sem campos; seções em leitura; cartão-resumo da variante; galeria por ângulo sem ações; vazios «Não informado»/«Sem fotos» | FR-5001–FR-5008, FR-5018, FR-5023, FR-5024 |
| 4 | Ações explícitas na ficha | Etiqueta, ajuda `?`, Arquivar/Excluir no fim do conteúdo, Ofertando/Negociar, classificações; sheets de Aquisição, Avaliação e Mover reutilizando os handlers atuais | FR-5002, FR-5005, FR-5017, RN-02, RN-03 |
| 5 | Tela «Editar exemplar» | `ExemplarEditScreen` com título, campos, fotos, barra fixa Cancelar/Salvar e desabilitado sem pendência | FR-5009–FR-5013 |
| 6 | Confirmação de descarte | Voltar/gesto/Cancelar com pendência pedem confirmação; sem pendência saem direto; ficha recarrega ao voltar | FR-5011, FR-5012, FR-5014, SC-004 |
| 7 | Acessibilidade, tema e responsividade | Rótulos, alvos, tema escuro, fonte ampliada, compacto e tablet | FR-5020–FR-5022, SC-006 |
| 8 | Testes e regressão | Suíte de ficha/edição e regressão das ações e da etiqueta; atualizar testes que assumiam modo edição | SC-001–SC-005 |

Dependências: 1 → 2 → 3/5; 3 → 4; 5 → 6; 7–8 ao final.

## Medições a registrar

| Medição | Método | Limite |
|---|---|---|
| Tamanho do APK release | `:app:assembleRelease` + `ls -l` | sem aumento relevante (nenhuma biblioteca nova) |
| Abertura de ficha e edição | teste instrumentado/observação | equivalente à tela atual |

## Complexity Tracking

Não se aplica: nenhuma violação de princípio, sem tabela nova, sem módulo novo, sem dependência nova.
