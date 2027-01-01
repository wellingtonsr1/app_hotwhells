# Implementation Plan: Gerador de anúncios visuais

**Branch**: `038-gerador-anuncios-visuais` | **Date**: 2026-12-26 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/038-gerador-anuncios-visuais/spec.md`

## Summary

Adicionar a ação **Gerar anúncio** no detalhe do exemplar disponível (`duplicate_offer.availability` em `SALE`/`TRADE`/`BOTH`) e a área **Meus anúncios**. O colecionador preenche dados comerciais em etapas (foto, preço, pagamento, retirada, contato, texto), escolhe modelo visual (Esportivo, Premium, Promocional, Minimalista, Futurista, Racing, Vintage, Luxo e Catálogo; Lote no lote) e formato (1080 × 1920 ou 1080 × 1080), vê a pré-visualização renderizada pelo mesmo escritor da imagem final e salva na galeria ou compartilha pelo seletor do Android. Tudo offline, local, sem dependência nova, sem permissão nova em Android 10+. Anúncios são persistidos em duas tabelas novas (migração 5→6); preferências comerciais ficam em `app_setting`. Nenhuma operação altera o acervo.

## Technical Context

**Language/Version**: Kotlin, Jetpack Compose (minSdk 26, targetSdk 36)

**Primary Dependencies**: Compose Material 3 + `material3-adaptive`/`windowsizeclass` (já usados), Hilt, Room, Coroutines/Flow, Navigation Compose, AndroidX Core (`FileProvider`), Android `Bitmap`/`Canvas`/`Paint` (já usados em `FichaImageWriter`)

**Storage**: Room (SQLite) v5 → v6; fotos JPEG em `filesDir/images/...`; imagem temporária em `cacheDir/anuncios/`; imagem salva via `MediaStore` (`Pictures/DiecastCollector`); preferências em `app_setting`

**Testing**: JUnit + Robolectric (regras, ViewModel, render em JVM com Robolectric), Room em memória (migração 5→6, DAOs, backup), Compose UI Test instrumentado (fluxo em etapas, pré-visualização, classes de janela, acessibilidade, tema)

**Target Platform**: Android (smartphones, tablets e dobráveis, retrato e paisagem)

**Project Type**: mobile-app

**Performance Goals**: pré-visualização em até 1 s após mudança (com debounce); imagem final em até 2 s para até 6 exemplares; lista de anúncios em menos de 1 s (R.7)

**Constraints**: offline-first; grátis de rede e conta; sem dependência externa; sem migração destrutiva; geração na thread de IO (R.12); arte com cores fixas do modelo; interface em pt-BR, tema claro/escuro, fonte 200%; classes de janela compacta/média/expandida; nenhum dado do acervo alterado por anúncio

**Scale/Scope**: exemplares ilimitados na coleção; lote com até 6 fotos visíveis e total informado; 9 modelos visuais (3 originais + 6 da SPEC 042); 2 formatos; 2 tabelas novas; 1 rota nova (`ads`) + 1 rota de edição/etapa se necessário; ~1 tela de lista + 1 fluxo de criação/edição

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **Art. I (integridade)**: anúncio em tabelas próprias com FK para exemplar (`RESTRICT`) e foto (`SET NULL`); estado do anúncio separado do exemplar; migração 5→6 aditiva e testada; `row_version` no anúncio; nenhuma escrita no acervo. Passa.
- **Art. II (modularidade)**: domínio puro (`AdvertisementModels`, regras de validação/preço/texto), repositório de anúncios, escritor de imagem em `:core:data` no mesmo padrão de `FichaRenderer`; ViewModel por fluxo em `:app`; sem regra na UI. Passa.
- **Art. III (segurança e privacidade)**: sem rede; sem dados pessoais automáticos; contato e local só entram quando o usuário escolhe; arte sem endereço completo, financeiros, notas ou código interno; imagem gerada sem EXIF; `FileProvider` só lê o arquivo temporário. Passa.
- **Art. IV (idioma, usabilidade, acessibilidade)**: pt-BR; etapas; validação com mensagem acionável; alvos ≥ 48 dp; leitor de tela; fonte 200%; confirmação em Negociação concluída e Retirado; estado do formulário preservado em `SavedStateHandle`. Passa.
- **Art. V (testes)**: domínio, DAO/migração em Room, render em JVM/Robolectric, ViewModel, Compose UI Test com compacta e expandida, backup com novos dados. Passa.
- **Art. VI (offline, independência)**: reaproveita `Canvas`, `FileProvider`, `ImageStore`, `app_setting`; sem biblioteca nova. Passa.
- **Art. VII (responsividade)**: layout adaptativo em compacta/média/expandida, pré-visualização em dois painéis em expandida, rotação livre, insets/dobra, sem corte. Passa.
- **R.1/R.8 (3FN, migração)**: formas de pagamento em tabela filha (`advertisement_payment`); `advertisement` e `advertisement_item` normalizadas; migração aditiva testada ida e reversão. Passa.
- **R.5/R.13 (dependências)**: nenhuma dependência nova. Passa.
- **R.9 (permissões)**: sem permissão nova em Android 10+; `WRITE_EXTERNAL_STORAGE` apenas em API 26–28 ao salvar, solicitada em contexto, com recusa tratada. Passa.
- **R.12 (ciclo de vida)**: geração em `Dispatchers.IO`; estado do formulário em `SavedStateHandle`; operação longa sobrevive a rotação e recriação. Passa.

Gates: aprovados. Reavaliados depois da Phase 1: sem violações.

## Project Structure

### Documentation (this feature)

```text
specs/038-gerador-anuncios-visuais/
├── plan.md              # Este arquivo
├── research.md          # Phase 0 — decisões (R-001…)
├── data-model.md        # Phase 1 — DER, dicionário, migração, backup
├── quickstart.md        # Phase 1 — roteiro de verificação manual
├── contracts/
│   ├── ui-contract.md       # fluxo, etapas, acessibilidade, strings, tags
│   └── ad-format.md         # modelos visuais, formatos, conteúdo e arquivo
├── checklists/
│   └── requirements.md
├── spec.md
└── tasks.md             # Phase 2
```

### Source Code (repository root)

```text
app/src/main/java/br/com/diecastcollector/
├── navigation/AppNavHost.kt                      # rotas Ads, AdEditor (criação/edição), destino do fluxo
├── feature/catalog/
│   ├── ExemplarDetailScreen.kt                   # ação «Gerar anúncio» (condição: oferta SALE/TRADE/BOTH)
│   ├── CatalogScreen.kt                          # atalho «Meus anúncios» na linha de atalhos
│   └── FichaShareLauncher.kt                     # referência do padrão reaproveitado em feature/ads/AdShareLauncher.kt
├── feature/duplicates/
│   ├── DuplicatesScreen.kt                       # iniciar anúncio individual/lote dos disponíveis
│   └── ExemplarOfferSheet.kt                     # (se necessário) atalho «Gerar anúncio» após marcar oferta
└── feature/ads/
    ├── AdsListScreen.kt                          # «Meus anúncios» (lista, estado, ações)
    ├── AdsListViewModel.kt
    ├── AdEditorScreen.kt                         # fluxo em etapas + pré-visualização
    ├── AdEditorViewModel.kt                      # estado em SavedStateHandle, validação, render
    ├── AdPreview.kt                              # exibição da imagem pré-renderizada
    ├── AdImageSaver.kt                           # MediaStore / permissão API 26–28
    ├── AdPreferencesSheet.kt                     # salvar/limpar preferências
    └── AdTags.kt                                 # marcas de teste

app/src/main/res/values/strings.xml               # strings pt-BR
app/src/main/res/xml/file_paths.xml               # cache-path "." já cobre cacheDir/anuncios

core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── model/AdvertisementModels.kt                  # Advertisement, AdvertisementItem, AdsTemplate, AdsFormat, status, enums
├── repository/AdvertisementRepository.kt         # CRUD de anúncios, itens, pagamentos, preferências
└── usecase/AdvertisementRules.kt                 # validação de preço/texto, sugestões, frases, montagem do AdContent

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── db/entity/AdvertisementEntity.kt              # tabela advertisement
├── db/entity/AdvertisementItemEntity.kt          # tabela advertisement_item
├── db/entity/AdvertisementPaymentEntity.kt       # tabela advertisement_payment
├── db/dao/AdvertisementDao.kt                    # consultas e upsert transacional
├── repository/AdvertisementRepositoryImpl.kt
├── ads/AdsContentMapper.kt                       # monta AdContent (texto/estilo) a partir dos dados
├── ads/AdsImageWriter.kt                         # Bitmap/Canvas: 9 modelos × 2 formatos
├── ads/AdsRenderer.kt                            # interface + DefaultAdsRenderer (padrão FichaRenderer)
└── db/AppDatabase.kt                             # VERSION 6, MIGRATION_5_6, novas entidades/DAOs
    db/DatabaseSchema.kt                          # incluir tabelas novas em TABLES/EXPORT_TABLES/MERGE_ORDER
    storage/FileBackupService.kt                  # backup/restauração cobrindo as tabelas novas
    domain/backup/BackupService.kt                # ReportEntity.canonical com rótulos pt-BR

core/domain/src/test/kotlin/...                   # regras, modelos
core/data/src/test/kotlin/...                     # DAO Room em memória, migração 5→6, backup, writer (Robolectric)
app/src/test/java/...                             # ViewModel, mapeamento de estado
app/src/androidTest/java/...                      # fluxo Compose, acessibilidade, compacta/expandida, tema
docs/manual/MANUAL_USUARIO_COMPLETO.md            # capítulo «Anúncios» + §15 (detalhe) e §21 (Duplicados)
README.md / docs/dependencias.md                  # atualização se necessário
```

**Structure Decision**: seguir a estrutura por feature em `:app`, domínio em `:core:domain` e dados em `:core:data`. Sem módulo novo, sem biblioteca nova, sem `WebView`. O escritor de imagem fica em `:core:data/ads` no mesmo padrão de `ficha` (interface `AdsRenderer` para o ViewModel não depender de `Bitmap`).

## Complexity Tracking

Nenhuma violação identificada.

## Correções pós-segunda auditoria (2026-12-27)

- Sem refatoração de arquitetura, banco, navegação ou dependências.
- `AdsImageWriter`: layout do lote (legenda fora da foto, grade adaptativa) e do preço (ajuste por largura e altura).
- `AdEditorViewModel`: rascunho/etapa em `SavedStateHandle` (`AdDraft`/`AdDraftItem` passam a `Serializable`), flag `dirty` e erros por etapa.
- `AdvertisementRules`: `suggestionsFor` e aplicação de `pickupPhrase` das preferências.
- `AdEditorScreen`/`AdsListScreen`/`DuplicatesScreen`: seleção de foto, avisos MD3, erros inline, descarte, miniatura compacta e remoção do código interno do formulário.
- Relatório: `docs/correcoes-gerador-anuncios-2026-12-26.md`; tarefas T045–T058 em `tasks.md`; evidências em `build/ads-correcoes-3/`.

## Correção de navegação Wizard (2026-12-27)

- Editor mantido como uma única rota com etapas internas, para não acumular etapas na pilha.
- `AdEditorUiState.finished` passou a sinalizar apenas salvamento bem-sucedido; a tela chama `onSaved`, grava `RouteArgs.AD_SAVED_MESSAGE` na entrada anterior e faz `popBackStack()`.
- Compartilhamento não sinaliza saída automática, porque o Android não permite identificar com segurança conclusão ou cancelamento do seletor.
- Confirmação de descarte e `BackHandler` movidos para `AdEditorContent`, permitindo teste direto.
- Mensagem de salvamento exibida pela tela de origem via `Snackbar` (`SavedStateHandle`).
- `discardDraft()` limpa rascunho temporário e chaves do `SavedStateHandle`, sem alterar anúncios salvos.
- `runFinal()` ganhou guardas contra `busy`, `finished` e compartilhamento duplicado.
- Navegação posteriormente simplificada em 2026-12-28 (seção «Ajuste de UX — navegação Wizard» abaixo): o X foi removido e o rodapé passou a usar Cancelar.
- Voltar nas etapas 2, 3 e 4 retorna à etapa anterior; na etapa 1 retorna à origem sem dados ou pede confirmação com dados.
- Testes: `AdEditorViewModelTest` (salvamento, erro, toques repetidos, compartilhamento, cancelamento, falha, tentativa novamente, descarte, navegação entre etapas) e `AdEditorNavigationTest` (navegação, acessibilidade, confirmação, classes de janela e temas claro/escuro).
- Limitação documentada: o compartilhamento permanece na etapa 4 porque o callback do `Intent.createChooser` indica apenas a escolha de destino, não a conclusão real do envio.

## Ajuste de UX — navegação Wizard (2026-12-28)

- Ícone **X** removido do cabeçalho nas quatro etapas; cabeçalho mantém seta **Voltar**, título, indicador de etapa e barra de progresso.
- Botão **Voltar** do rodapé substituído por **Cancelar** (secundário, alvo ≥ 48 dp) nas quatro etapas: etapas 1–3 com **Cancelar** e **Continuar**; etapa 4 com **Cancelar**, **Salvar** e **Compartilhar** (duas linhas para não truncar rótulos).
- **Cancelar** reutiliza a confirmação de descarte e `discardDraft()`: sem alterações pendentes retorna direto à origem; com alterações pendentes exibe «Descartar alterações?» e «As alterações não salvas serão descartadas. Deseja realmente sair?», com «Continuar editando» e «Descartar e sair». Confirmar preserva anúncios salvos.
- Seta do cabeçalho e botão Voltar do Android retornam à etapa anterior nas etapas 2–4; na etapa 1, retornam à origem sem dados ou confirmam quando há dados pendentes.
- Testes: `AdEditorNavigationTest` (10 testes) atualizado para o novo comportamento; 21/21 instrumentados no API 36 e 21/21 no API 26; suíte unitária completa 1.271/1.271; `:app:assembleDebug` e `:app:assembleDebugAndroidTest` OK.

## Encerramento (2026-12-27)

- **Status**: CONCLUÍDA COM RESSALVAS.
- **Parecer**: APROVADO COM RESSALVAS (auditoria v5, [auditoria-gerador-anuncios-2026-12-27-v5.md](../../docs/auditoria-gerador-anuncios-2026-12-27-v5.md)).
- **Cobertura**: 69/69 cenários executados (100%); 65 aprovados (94,2%), 4 parciais, 0 reprovados, 0 bloqueados, 0 não executados; 1.262/1.262 testes automatizados; 0 defeitos impeditivos conhecidos.
- **P-27** (revalidação de disponibilidade) corrigido e validado; **P-15, P-20, P-21, P-23, P-24, P-25 e P-26** resolvidos.
- **Ressalvas não impeditivas**: B-04 (falha real de I/O/disco cheio), B-05 (memória em massa ampliada), R-11 (TalkBack) e R-12 (ordem de foco).
- **Pendência externa**: intermitência em `FichaShareViewModelTest` (SPEC 037), a investigar separadamente.
- Documento de encerramento: [encerramento-spec-038.md](../../docs/encerramento-spec-038.md).
