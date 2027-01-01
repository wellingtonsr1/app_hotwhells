# PROGRESSO — SPEC 042 — Ampliação dos temas visuais do Gerador de Anúncios

- **SPEC:** 042 — Ampliação dos temas visuais do Gerador de Anúncios (ampliação da SPEC 038)
- **Diretório:** `docs/testes/auditorias/042-temas-visuais-anuncios/`
- **Estado:** CONCLUÍDA (2027-01-01)
- **Branch/commit de referência:** `main` / `de5ce38` + alterações da SPEC 042 no working tree (sem commit)

## Resumo das alterações

| Arquivo | Alteração |
|---|---|
| `core/domain/.../model/AdvertisementModels.kt` | `AdsTemplate` ganhou `MINIMAL`, `FUTURISTIC`, `RACING`, `VINTAGE`, `LUXURY`, `CATALOG`. Identificador persistido pelo nome do enum; modelos antigos não mudam. |
| `core/domain/.../usecase/AdvertisementRules.kt` | `individualTemplates` em ordem fixa (3 originais + 6 novos); `availableTemplates(INDIVIDUAL)` devolve os 9; lote continua com `BATCH`. |
| `core/data/.../ads/AdsStyle.kt` | `AdsPalette` ganhou tokens de forma com valores padrão iguais ao desenho da SPEC 038 (raio de painel/preço/foto, brilho, faixa diagonal, largura da barra, contorno). Paletas dos 6 novos modelos. Esportivo, Premium, Promocional e Lote mantêm os valores originais. |
| `core/data/.../ads/AdsImageWriter.kt` | Fundos decorativos dos 6 modelos; uso dos tokens de forma nos blocos, células do lote, foto e preço. Layout e conteúdo compartilhados. |
| `core/data/.../ads/AdsContentMapper.kt` | Rótulo dos 6 modelos no conteúdo exportado. |
| `app/.../ads/AdEditorScreen.kt` + `strings.xml` | Rótulos dos 6 modelos na seleção existente (FlowRow de FilterChip); tela e etapas preservadas. |
| `docs/manual/MANUAL_USUARIO_COMPLETO.md` | Lista dos nove modelos e regra de troca sem perder dados. |
| Testes | `AdvertisementRulesTest`, `AdsImageWriterTest` (18 combinações, artes diferentes, campos vazios/extensos), `AdvertisementRepositoryImplTest` (persistência pelo nome), `AdEditorViewModelTest` (troca entre 9 modelos preserva dados e não salva), `AdEditorNavigationTest` (9 modelos visíveis, seleção, troca sem perder dados, 360/700/1000 dp, paisagem e fonte 200%). |

## Decisões técnicas

- **Sem migração de banco:** o modelo é gravado pelo nome do enum (`AdsTemplate.name`), então os valores antigos (`SPORT`, `PREMIUM`, `PROMO`, `BATCH`) continuam válidos. Schema v9 inalterado.
- **Anúncio em lote:** preservado o funcionamento atual (modelo único «Lote»), como manda a SPEC 038 e a regra de negócio existente («Modelo Lote é exclusivo de lotes»). Os nove modelos ficam disponíveis no anúncio individual. Nenhuma regra de negócio foi alterada.
- **Seleção:** reutilizado o `FlowRow` de `FilterChip` já existente; nenhuma tela, rota ou etapa nova.
- **Tema do app:** paletas fixas na arte; a interface continua seguindo o tema claro/escuro do app.

## Etapas

| Etapa | Estado | Resumo |
|---|---|---|
| 1 — Análise | Concluída | Arquitetura da SPEC 038 mapeada: enum + paleta + desenho + layout compartilhado; banco sem necessidade de migração. |
| 2 — Estrutura compartilhada | Concluída | Tokens de forma em `AdsPalette` com padrões originais; testes de regras/dados existentes verdes. |
| 3 — Novos modelos | Concluída | 6 modelos implementados e renderizados nos 2 formatos; evidências visuais em `evidencias/`. |
| 4 — Seleção | Concluída | Seleção existente mostra os 9 modelos; responsividade e acessibilidade cobertas por teste instrumentado. |
| 5 — Integração | Concluída | Persistência, edição e troca de modelo validadas; anúncios antigos continuam válidos. |
| 6 — Testes | Concluída | JVM completo e instrumentados de anúncios verdes; 18 combinações geradas e inspecionadas. |
| 7 — Documentação | Concluída | Manual e registros desta pasta atualizados. |

## Testes executados (2027-01-01)

- JVM (JDK 17): `./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest` → `BUILD SUCCESSFUL`.
- Instrumentado (AVD `diecast_test`, API 36): `AdEditorNavigationTest` 14/14; `AdClosureAccessibilityTest`, `AdClosureFlowTest`, `AdClosureHistoryReceiptTest`, `AdShareBlockedFlowTest` 14/14. 0 falhas.
- Visual: 18 imagens (9 modelos × vertical/quadrado) + 4 sem foto em `evidencias/`; inspeção amostral de Minimalista, Futurista, Racing, Vintage, Luxo, Catálogo e Esportivo.

## Pendências / limitações

- Nenhuma pendência impeditiva.
- Não houve revisão visual manual de todas as 18 imagens uma a uma nem teste de TalkBack falado; a amostra inspecionada tem textos legíveis e sem sobreposição.
- A suíte instrumentada completa do app não foi reexecutada; foram executadas as classes de anúncios.
