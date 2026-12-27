# Análise de consistência — Spec 038 (portão G5)

Data: 2026-12-26 · Branch: `038-gerador-anuncios-visuais` · Escopo: implementação local das tarefas T001–T044.

## 1. Rastreabilidade Constituição ↔ Spec ↔ Plano ↔ Tarefas ↔ Testes

| Tema | Requisitos | Implementação | Testes / evidência | Situação |
|---|---|---|---|---|
| Elegibilidade do anúncio (próprio, venda/troca; demais estados sem ação) | FR-001, FR-002, FR-003, FR-004, FR-050 | `AdvertisementDao` (join `duplicate_offer`), `AdvertisementRepositoryImpl`, `ExemplarDetailScreen` (`Gerar anúncio` condicionado), `CatalogScreen` (**Meus anúncios**), `DuplicatesScreen` (**Anúncio**/**Anúncio em lote**) | `AdvertisementRepositoryImplTest.disponiveis...`; `AdEditorViewModelTest.exemplar indisponivel...` | Coberto (sem UI instrumentada) |
| Fluxo em 4 etapas, sem gravar antes de Salvar/Compartilhar | FR-010, FR-035A, SC-005 | `AdEditorViewModel` (`runFinal` só em `onSave`/`onShare`), `AdEditorScreen` | `AdEditorViewModelTest` ("abrir... não salva", "salvar só acontece no clique", "compartilhar grava...") | Coberto na JVM/Robolectric |
| Preço e condição única do anúncio (>0 até R$ 1.000.000,00) | FR-015–FR-018, FR-026 | `AdvertisementRules.parsePrice`, `validate`, `buildAdvertisement`; `AdDraft`, `Advertisement` | `AdvertisementRulesTest` (limites, lote, condição) | Coberto |
| Formas de pagamento e condição de pagamento | FR-013, FR-014, FR-019 | `AdPaymentMethod`, `AdPaymentCondition`, UI chips/radios, `AdvertisementPaymentEntity` | `AdvertisementRepositoryImplTest.salvar.../preferencias...`; `AdvertisementRulesTest` | Coberto |
| Retirada e contato opcionais (ligar/desligar) | FR-019, FR-020, FR-021, FR-051 | `AdEditorScreen` chaves `Exibir retirada`/`Exibir contato`; `validate`; `buildContent` | `AdvertisementRulesTest` (retirada/contato), `AdvertisementRepositoryImplTest.conteudo...` | Coberto |
| Preferências em `app_setting` chave `ads.preferences` | FR-022, FR-023, SC-010 | `AdvertisementRepositoryImpl.load/save/clearPreferences` (JSON), `AdPreferencesSheet`, `applyPreferences` | `AdvertisementRepositoryImplTest.preferencias...`; `AdEditorViewModelTest.preferencias...`; `AdvertisementRulesTest.preferencias...` | Coberto |
| 4 modelos × 2 formatos, JPEG 92, 1080×1920/1080×1080, sem EXIF | FR-024–FR-031, FR-048, SC-004 | `AdsStyle`, `AdsImageWriter`, `AdsContentMapper`, `AdsRenderer` | `AdsImageWriterTest` (dimensões/SOI/EOI nos 4 modelos), `AdsContentMapperTest` | Coberto quanto a formato/dimensões; composição visual não inspecionada em tela |
| Pré-visualização igual à arte final | FR-030, SC-003 | `AdEditorViewModel.renderPreview` usa mesmo `AdvertisementRepository.buildContent` + `AdsRenderer` | `AdEditorViewModelTest` (prévia renderizada com o mesmo renderer) | Coberto na lógica; UI não vista |
| Demais estados do anúncio (Disponível/Reservado/Concluída/Retirado), sem exclusão, sem alterar acervo | FR-002, FR-040–FR-043, FR-046, FR-047 | `AdvertisementDao.updateStatus` com `row_version`, `AdsListViewModel/Screen`, confirmação de CLOSED, bloqueio de compartilhar Retirado, FK RESTRICT e `ExemplarDependents.ads` | `AdvertisementRepositoryImplTest` (estado independente, stale, retirado/reativar, exclusão bloqueada); `AdsListViewModelTest`; `MigrationTest.migracaoV5ParaV6...` | Coberto |
| Lote: mínimo 2, até 6 fotos, preço por item e/ou total, quantidade 1..99 | FR-027–FR-029, FR-032, FR-033 | `AdvertisementRules.validate` (lote), `buildContent` (`take(6)`), `AdEditorScreen` | `AdvertisementRulesTest` (lote), `AdvertisementRepositoryImplTest.modelos de lote`, `AdsImageWriterTest.lote...` | Coberto (limite de 6 fotos validado no domínio) |
| Compartilhar e salvar na galeria; permissão só API 26–28 | FR-034–FR-038, FR-052, FR-053 | `AdShareLauncher` (FileProvider), `AdImageSaver` (MediaStore Q+ / pasta pública <Q), `AdEditorScreen` pede `WRITE_EXTERNAL_STORAGE` só <Q; manifesto `maxSdkVersion="28"` | `AdEditorViewModelTest.compartilhar...`; `salvar...` (Robolectric API 28); `docs/dependencias.md` | Parcial: gravação real na galeria em aparelho/emulador não verificada |
| Migração aditiva 5→6, backup/integridade | Constituição Art. VI; FR-044 | `AppDatabase` VERSION 6 + `MIGRATION_5_6`; `DatabaseSchema`; `BackupService.ReportEntity` | `MigrationTest.migracaoV5ParaV6...`; `BackupServiceTest`, `DatabaseIntegrityTest`, `DiagnosticsListingTest` ajustados para `VERSION` | Coberto |
| Sem dependência nova, offline, sem INTERNET | FR-045, FR-052 | Nenhuma dependência adicionada; manifesto mantém remoção de `INTERNET`; documentação em `docs/dependencias.md` | Revisão do manifesto e `docs/dependencias.md`; build offline executado | Coberto por revisão/build |
| UI pt-BR, Material 3, tema, fonte 200%, marcas `AdTags` | FR-049, FR-050, contrato `ui-contract.md` | `AdEditorScreen`, `AdListScreen`, `AdPreview`, `AdPreferencesSheet`, `AdTags`, strings `ad_*`/`ads_*` | Compilação `:app:compileDebugKotlin`; sem teste instrumentado de acessibilidade/telas | Parcial: não visualizado em aparelho/emulador |
| Documentação e manual | FR-054, T042 | Capítulo 40 (Anúncios) no manual, referências em §15/§21, `README.md`, `docs/dependencias.md`; `manualgen` recalcula 40 tópicos | `:tools:manualgen:test` e `:app:generateManualHelp` | Coberto |

## 2. Testes executados nesta implementação

- `:core:domain:test` — `AdvertisementRulesTest` (16 testes).
- `:core:data:testDebugUnitTest` — `AdvertisementRepositoryImplTest`, `AdsImageWriterTest`, `AdsContentMapperTest`, `MigrationTest` (inclui 5→6), `DiagnosticsListingTest`, `BackupServiceTest`, `DatabaseIntegrityTest`, `RarityBackupTest`.
- `:app:testDebugUnitTest` — `AdEditorViewModelTest`, `AdsListViewModelTest` (Robolectric).
- `:tools:manualgen:test` + `:app:generateManualHelp`.
- Build: `JAVA_HOME=.tools/jdk-17 ./gradlew :app:compileDebugKotlin --offline` concluído.

## 3. Pendências e riscos apontados (sem contradição de requisitos)

1. **T041 — acessibilidade e UI instrumentada**: não foi criado `AdAccessibilityTest` nem executados testes de interface (sem emulador neste ambiente). Revisão manual necessária para fonte 200%, ordem de foco, contraste e classes de janela compacta/média/expandida; todas as telas usam Material 3, strings pt-BR e alvos ≥ 48 dp no código.
2. **T043 — evidências em dispositivo**: tempos de abertura/prévia/geração (SC-001, SC-004), modo avião, tema claro/escuro e capturas não foram medidos/gerados. Não há captura nova nem registro de evidência em aparelho.
3. **Galeria Android 10+**: `AdImageSaver` usa `MediaStore`; o caminho API 29+ não foi exercitado em Robolectric (o teste cobre o caminho API 28). Validar em aparelho/emulador API 29+.
4. **Testes unitários de tela (Compose)** não foram adicionados; a lógica de ViewModel, repositório, migração e renderer está coberta na JVM/Robolectric.
5. **FR-043**: exclusão de exemplar com anúncio é bloqueada por FK RESTRICT e a tela recarrega `dependents.ads`; mensagem específica de bloqueio depende do mapeamento genérico de erro de armazenamento já existente.

Nenhum requisito aprovado foi alterado ou omitido; as lacunas acima são de verificação em dispositivo/UI, não de implementação de regra de negócio.
