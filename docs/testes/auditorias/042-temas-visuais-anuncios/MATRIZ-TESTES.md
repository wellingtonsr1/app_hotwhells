# MATRIZ-TESTES — SPEC 042 — Ampliação dos temas visuais do Gerador de Anúncios

Data de execução: 2027-01-01. Evidências: `EV-042-01` (JVM), `EV-042-02` (instrumentado), `EV-042-03` (imagens).

| Cenário | Requisito | Resultado esperado | Evidência | Estado |
|---|---|---|---|---|
| 9 modelos individuais disponíveis na ordem fixa | §5, §9.1, §23.2 | `availableTemplates(INDIVIDUAL)` devolve 9 modelos | `AdvertisementRulesTest` · EV-042-01 | APROVADO |
| 18 combinações modelo × formato | §8, §21.2 | JPEG 1080×1920/1080×1080, tamanho > 1000, sem falha | `AdsImageWriterTest` · EV-042-01 | APROVADO |
| Artes visualmente diferentes entre modelos | §5, §22 | Nenhum par de modelos gera bytes iguais | `AdsImageWriterTest` · EV-042-01 | APROVADO |
| Campos opcionais vazios e textos extensos | §21.3 | Arte gerada nos 6 novos modelos nos 2 formatos | `AdsImageWriterTest` · EV-042-01 | APROVADO |
| Preservação dos 3 modelos originais | §4, §23.1 | Valores padrão da paleta e desenho iguais à SPEC 038 | `AdsStyle.kt` (tokens padrão) · regressão JVM EV-042-01 | APROVADO |
| Persistência dos novos modelos | §15, §16 | Salvar e reler pelo nome do enum mantém o modelo; sem migração | `AdvertisementRepositoryImplTest` · EV-042-01 | APROVADO |
| Troca entre os 9 modelos preserva dados | §7, §23.6 | Preço, pagamento, promoção, formato e itens preservados; nada salvo | `AdEditorViewModelTest` · EV-042-01 | APROVADO |
| Seleção dos 9 modelos na tela existente | §10, §12 | 9 chips na etapa 4; seleção única; sem etapa nova | `AdEditorNavigationTest` · EV-042-02 | APROVADO |
| Responsividade da seleção | §18, §21.7 | 9 modelos selecionáveis em 360/700/1000 dp, paisagem e fonte 200% | `AdEditorNavigationTest` · EV-042-02 | APROVADO |
| Regressão de anúncios | §21.6, §21.8 | Testes JVM de anúncios e classes de encerramento/compartilhamento verdes | EV-042-01, EV-042-02 | APROVADO |
| Validação visual | §22 | Imagens dos 9 modelos nos 2 formatos + sem foto; inspeção amostral sem sobreposição/corte | EV-042-03 | APROVADO (amostra) |

## Mapa de evidências

- **EV-042-01:** JVM completo — `:core:domain:test`, `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest` (`BUILD SUCCESSFUL`, 0 falhas).
- **EV-042-02:** Instrumentado AVD API 36 — `AdEditorNavigationTest` 14/14 e classes de anúncios 14/14.
- **EV-042-03:** `evidencias/EV-042-*.jpg` — 18 combinações + 4 sem foto.
