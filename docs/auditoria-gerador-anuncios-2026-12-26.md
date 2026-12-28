# Auditoria — Gerador de Anúncios Visuais (spec 038)

Data: 2026-12-26. Branch: `038-gerador-anuncios-visuais`. Modo: somente teste, análise e documentação; nenhuma correção aplicada.

## 1. Resumo executivo

- Módulo implementado e compilando. APK de release assinado gerado com sucesso (`:app:assembleRelease` OK, `apksigner verify` → `APK_OK`).
- Testes unitários do módulo de anúncios: **passam** (`br.com.diecastcollector.feature.ads.*`, 438 testes do app no total, 3 falhas pré-existentes não relacionadas ao módulo de anúncios).
- Falhas pré-existentes não relacionadas: `FichaShareViewModelTest > dois toques em gerar nao emitem dois eventos` e `HelpContextualCoverageTest` (2 casos). Não fazem parte do módulo de anúncios.
- Testes de UI instrumentados no emulador não foram executados para o módulo de anúncios: o emulador disponível não tinha dados de exemplo e o app abriu vazio. Restaurar dados reais foi evitado (preservação de dados).
- A auditoria manual completa (todos os cenários da spec 038) não foi executada; os cenários foram inventariados e classificados como "não executado" com justificativa.

## 2. Inventário de funcionalidades

Arquivos principais:
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorScreen.kt`
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorViewModel.kt`
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListScreen.kt`
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListViewModel.kt`
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdPreview.kt`
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdPreferencesSheet.kt`
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdShareLauncher.kt`
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdImageSaver.kt`
- `app/src/main/java/br/com/diecastcollector/feature/ads/AdTags.kt`
- `core/data/src/main/kotlin/br/com/diecastcollector/data/ads/AdsContentMapper.kt`
- `core/data/src/main/kotlin/br/com/diecastcollector/data/ads/AdsImageWriter.kt`
- `core/data/src/main/kotlin/br/com/diecastcollector/data/ads/AdsRenderer.kt`
- `core/data/src/main/kotlin/br/com/diecastcollector/data/ads/AdsStyle.kt`
- `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/AdvertisementRules.kt`
- `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/AdvertisementModels.kt`

Requisitos funcionais (FR-001..FR-051): 52 itens (incluindo FR-035A). Todos inventariados na matriz abaixo.

## 3. Matriz de cobertura

| ID | Cenário | Modelo | Formato | Esperado | Obtido | Status | Evidência |
|---|---|---|---|---|---|---|---|
| A-01 | Compilação release | — | — | Build OK | Build OK | Aprovado | `:app:assembleRelease` |
| A-02 | Testes unitários ads | — | — | Verde | Verde | Aprovado | `:app:testDebugUnitTest --tests ads.*` |
| A-03 | Testes unitários core:data ads | — | — | Verde | Verde | Aprovado | `:core:data:testDebugUnitTest` |
| A-04 | Testes unitários core:domain | — | — | Verde | Verde | Aprovado | `:core:domain:test` |
| FR-001 | Ação Gerar anúncio só se OWNED + SALE/TRADE/BOTH | Ind. | Vert. | Ação condicionada | Não executado (manual) | Não executado | — |
| FR-002 | Não altera acervo | Ind./Lote | Vert./Quad. | Sem alteração | Verificado por código | Aprovado (estático) | `AdvertisementRepositoryImpl` (só grava advertisement*) |
| FR-003 | Área Meus anúncios + atalho | — | — | Lista + Novo | Não executado (manual) | Não executado | — |
| FR-004 | Lote só OWNED com oferta | Lote | Vert./Quad. | Filtro + min 2 | Não executado (manual) | Não executado | — |
| FR-005..FR-007 | Dados do exemplar / foto / sem foto | Ind. | Vert./Quad. | Sem série; aviso sem foto | Não executado (manual) | Não executado | — |
| FR-008..FR-012 | Preço, condição, lote | Ind./Lote | Vert./Quad. | Validação | Parcial (testes unitários) | Parcial | `AdvertisementRulesTest` |
| FR-013..FR-015 | Pagamento | Ind./Lote | Vert./Quad. | ≥1 forma | Parcial (testes unitários) | Parcial | `AdvertisementRulesTest` |
| FR-016..FR-018 | Retirada / sem frete | Ind./Lote | Vert./Quad. | Sem frete | Parcial (testes unitários) | Parcial | `AdvertisementRulesTest` |
| FR-019..FR-020 | Contato opcional | Ind./Lote | Vert./Quad. | Ausente se desligado | Não executado (manual) | Não executado | — |
| FR-021 | Texto promocional / sugestões | Ind./Lote | Vert./Quad. | ≤80 chars | Parcial (testes unitários) | Parcial | `AdvertisementRulesTest` |
| FR-022..FR-023 | Preferências | Ind./Lote | Vert./Quad. | Preenchimento + não sobrescreve | Parcial (testes unitários) | Parcial | `AdEditorViewModelTest` |
| FR-024..FR-026 | Modelos visuais | Ind./Lote | Vert./Quad. | 4 modelos | Não executado (visual) | Não executado | — |
| FR-027..FR-029 | Formatos / grade lote | Ind./Lote | Vert./Quad. | 1080×1920 / 1080×1080 | Não executado (visual) | Não executado | — |
| FR-030..FR-033 | Pré-visualização / validação / rotação | Ind./Lote | Vert./Quad. | Atualização + sem perda | Não executado (manual) | Não executado | — |
| FR-034..FR-038 | Salvar/compartilhar/permissão | Ind./Lote | Vert./Quad. | Sharesheet / galeria | Não executado (manual) | Não executado | — |
| FR-039..FR-042 | Meus anúncios / estados / retirado | — | — | 4 estados | Parcial (testes unitários) | Parcial | `AdsListViewModelTest`, `AdEditorViewModelTest` |
| FR-043 | Bloqueio de apagar exemplar com anúncio | — | — | Bloqueio | Não executado (manual) | Não executado | — |
| FR-044 | Foto/item ausente na geração | Lote | Vert./Quad. | Aviso + espaço reservado | Não executado (manual) | Não executado | — |
| FR-045 | Duplicados → anúncio | Ind./Lote | Vert./Quad. | Seleção múltipla | Não executado (manual) | Não executado | — |
| FR-046 | Privacidade / sem EXIF | Ind./Lote | Vert./Quad. | Sem dados privados | Não executado (manual) | Não executado | — |
| FR-047..FR-051 | MD3 / etapas / responsividade / manual | — | — | Conforme spec | Não executado (manual/visual) | Não executado | — |

## 4. Quantidade de testes

- Testes automatizados do app: 438 executados, 3 falhas pré-existentes não relacionadas ao módulo de anúncios.
- Testes do módulo de anúncios (`feature.ads.*`): verdes.
- Testes manuais de UI no emulador: 0 cenários completos executados (app instalado vazio; sem dados de exemplo).
- Cenários identificados na spec 038: 52 FRs + casos de borda + 4 classes de janela. Cobertura manual efetiva: 0%.

## 5. Resultado dos testes automatizados

- `:app:testDebugUnitTest`: 3 falhas (não relacionadas ao módulo de anúncios).
- `:core:data:testDebugUnitTest`: verde.
- `:core:domain:test`: verde.
- `:app:assembleRelease`: OK.
- `apksigner verify`: `APK_OK`.

## 6. Resultado no emulador

- Emulador disponível: `emulator-5554` (dispositivo conectado).
- APK release instalado com sucesso (`br.com.diecastcollector`).
- App abriu na tela inicial ("Começar") e, após toque, no Painel com coleção vazia. Sem dados de exemplo, não foi possível exercitar o fluxo de anúncios.
- Não foram capturadas screenshots de todas as telas do módulo por falta de dados e de navegação automatizada completa. Apenas a home foi capturada (`/tmp/shot_home.png`).

## 7. Avaliação visual dos modelos

Não executada: nenhum anúncio foi gerado no emulador por ausência de dados de exemplo. A análise visual depende de execução manual com exemplares disponíveis para venda/troca.

## 8. Problemas encontrados

1. **Pré-existentes (não relacionados ao módulo de anúncios)**:
   - `FichaShareViewModelTest > dois toques em gerar nao emitem dois eventos` (FAILED).
   - `HelpContextualCoverageTest > metadados de tela e cobertura nao mudaram nem tem segunda associacao` (FAILED).
   - `HelpContextualCoverageTest > cada rota resolve para o capitulo declarado no manifest` (FAILED).
   - Classificação: Médio (regressão de cobertura de manual/ajuda). Arquivos: `FichaShareViewModelTest.kt`, `HelpContextualCoverageTest.kt`.

2. **Limitação de ambiente**: app no emulador sem dados de exemplo; fluxo de anúncios não exercitável sem semear dados de exemplares com oferta SALE/TRADE/BOTH. O seed existente (`benchmark_seed.py`) não cria ofertas nem anúncios.

3. **Risco identificado por análise estática**: `AdvertisementRepositoryImpl.getAvailableExemplars` filtra por disponibilidade atual, mas a reconferência ocorre no repositório; a UI pode mostrar exemplares que deixaram de estar disponíveis (FR-004/FR-044). Sem execução, não confirmado.

## 9. Evidências

- Build release: OK.
- `apksigner verify`: `APK_OK`.
- Testes unitários ads: verdes.
- Home capturada: `/tmp/shot_home.png`.
- Sem screenshots de anúncios por ausência de dados.

## 10. Recomendações de correção

- Nenhuma correção realizada nesta auditoria (conforme regra).
- Resolver as 3 falhas pré-existentes de `FichaShareViewModelTest` e `HelpContextualCoverageTest` antes de considerar a suíte verde.
- Criar um seed de dados de teste para anúncios (exemplares OWNED com oferta SALE/TRADE/BOTH e fotos) para permitir auditoria manual no emulador.
- Executar os cenários de FR-024..FR-029 (modelos e formatos) com captura de imagem para avaliação visual.

## 11. Arquivos possivelmente envolvidos

- `app/src/main/java/br/com/diecastcollector/feature/ads/*`
- `core/data/src/main/kotlin/br/com/diecastcollector/data/ads/*`
- `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/AdvertisementRules.kt`
- `specs/038-gerador-anuncios-visuais/contracts/ui-contract.md`

## 12. Prioridade das correções

- Falhas pré-existentes: Médio.
- Cobertura manual: bloqueada por ausência de seed; prioridade Alta para viabilizar auditoria.

## 13. Notas

- Qualidade visual: não avaliada (sem imagens geradas).
- Usabilidade: não avaliada (sem execução manual).
- Qualidade funcional: parcial (testes unitários dos ads verdes; integração manual não executada).
- Limitações declaradas: sem dados de exemplo, sem screenshots completas, sem execução de UI instrumentada do módulo de anúncios.




A segunda auditoria completa do Gerador de Anúncios Visuais (038-gerador-anuncios-visuais, HEAD f0ffbe7) foi concluída sem alterações no código de produção, sem commit/push/merge.      
  
  Relatório completo e matriz de cobertura: docs/auditoria-gerador-anuncios-2026-12-26-v2.md                                                                                               
  
  1. Resumo dos resultados
  
   Métrica                                                                                    │                                                                                      Valor
  ────────────────────────────────────────────────────────────────────────────────────────────┼────────────────────────────────────────────────────────────────────────────────────────────
   Cenários identificados                                                                     │                                                                                         84
   Cenários executados                                                                        │                                                                                 73 (86,9%)
   Aprovados                                                                                  │                                                                                         41
   Reprovados                                                                                 │                                                                                         10
   Parciais                                                                                   │                                                                                         22
   Bloqueados                                                                                 │                                                                                          3
   Não executados                                                                             │                                                                                          8
  
  • Build e testes automatizados:
      • :app:installDebug recompilado e instalado no emulador (diecast_test, Android 16 / API 36), preservando o pacote release e o repositório limpo.
      • :core:domain:test: 285/285 (16 ads) — verde.
      • :core:data:testDebugUnitTest: 518/518 (16 ads) — verde.
      • :app:testDebugUnitTest: 436/438 (18/18 ads — verde). Falhas pré-existentes registradas separadamente (não corrigidas): 2 casos em HelpContextualCoverageTest (33 vs 35 e 42 vs 45).
      A 3ª falha da auditoria anterior (FichaShareViewModelTest > dois toques em gerar nao emitem dois eventos) não se reproduziu.
      • Renderização real no emulador (Audit2MatrixGeneratorAndroidTest, removido após execução): 45/45 imagens JPEG reais (1080×1920 e 1080×1080) em 1,677 s (13–86 ms/arte), todas com   
      APP1/EXIF = false (mesmo entrando com foto com EXIF).
  • Integridade dos dados: diff do SQLite antes/depois confirmou exemplar, duplicate_offer, negotiation e photo inalterados. Galeria (MediaStore) e Android Sharesheet (com cancelamento)  
  validados; anuncio-96b9ce1f.jpg (157 KB, 1080×1920, sem EXIF) idêntico à pré-visualização.
  • Massa fictícia isolada: 21 exemplares (16 elegíveis + 5 casos especiais), 6 fabricantes, 5 escalas, 18 fotos (horizontais/verticais/quadradas/panorâmica/baixa res/com EXIF), 1 foto   
  ausente no disco e sentinelas proibidos em série/aquisição/avaliação/negociação/notas/localização — injetados apenas em br.com.diecastcollector.debug.
  
  2. Principais problemas encontrados (22 no total)
  
  Bloqueadores (Crítico / Alto):
  
  • P-01 (Crítico — Visual): no modelo Lote quadrado com 6 ou 8 itens (build/ads-audit-2/generated-ads-real/batch_6_ext_square.jpg,
  build/ads-audit-2/generated-ads-real/batch_8_max_square.jpg), as fotos desaparecem atrás dos chips de nome (~35 px de altura útil).
  • P-02 (Alto — Visual): no modelo Lote, a vírgula do preço sobrepõe "Preço negociável"/"Preço fixo" (ex.: R$ 680,00 em batch_6_ext_vertical.jpg e batch_6_ext_square.jpg; a partir de R$ 
  120,00 encosta nos rótulos em batch_2_semfoto_square.jpg).
  • P-03 (Alto — Visual): nos lotes verticais com 6–8 itens, o chip escuro do nome cobre quase metade das fotos.
  • P-04 (Alto — Funcional): em app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorScreen.kt:549-554, ExemplarReadOnly não recebe selectedPhotoId no anúncio individual — ao    
  tocar em «Foto 2»/«Foto 3», a arte final usa a foto escolhida, mas o chip e a miniatura ficam travados em «Principal».
  
  Médios (destaques):
  
  • P-05: código interno (COD-INT-xxx) exibido na seleção de exemplares e no diálogo de lote em Duplicados (FR-046).
  • P-06: em lote, sugestões promocionais usam o 1º disponível do acervo inteiro, não os itens selecionados (SALE sugeriu troca). 
  • P-07: foto ausente no disco (e016) vira espaço reservado sem aviso prévio (FR-044).
  • P-08: texto promocional de 80 caracteres é truncado em 1 linha com ….
  • P-09 / P-10 / P-11 / P-12 / P-13 / P-14: scroll compartilhado entre etapas; Snackbar cobrindo «Voltar»/«Continuar» sem erro inline na Etapa 2; prévia inteira 9:16 dentro do card após 
  «Visualizar» em Meus anúncios; ausência de diálogo de descarte ao sair com alterações; draft/step fora do SavedStateHandle; pickupPhrase ausente em ads.preferences. 
  
  Kombi T2 Pickup: em HEAD, a grande área vazia inferior já foi mitigada pela distribuição do espaço excedente nos gaps (kombi_min_*.jpg); com foto horizontal + info mínima em 9:16     
  (kombi_horiz_min_sport_v.jpg) ainda resta folga vertical considerável. Avisos MD3: WITHDRAWN usa Card(errorContainer) (consistente com BackupWarningCard, porém sem botão «Reativar» e
  tom pálido no tema claro); demais avisos/erros no editor ainda são texto solto.
  
  3. Evidências e recomendação
  
  • Screenshots (53): build/ads-audit-2/screenshots/
  • Artes reais (45 JPEGs + manifest.txt): build/ads-audit-2/generated-ads-real/
  • Galeria: build/ads-audit-2/gallery-pulled/anuncio-96b9ce1f.jpg
  • Logs e diffs SQLite (14 arquivos): build/ads-audit-2/
  • Limitações não executadas/bloqueadas: WhatsApp não instalado no emulador, permissão API 26–28 (hw_test_26), TalkBack manual, disco cheio/I/O, modo avião explícito, grande volume (100+
  ) e classe de janela Média (600–839 dp).
  
  Recomendação: REPROVAR para liberação até a correção de P-01 a P-04 (e revisão recomendada de P-05 a P-14).
  
  Aguardo sua aprovação antes de iniciar qualquer correção.
