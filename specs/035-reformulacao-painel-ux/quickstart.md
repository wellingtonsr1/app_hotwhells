# Quickstart: Reformulação do Painel

## Validation scenarios

1. Abrir o Painel com coleção não vazia e verificar o card principal e os indicadores rápidos.
2. Verificar que as últimas aquisições exibem fotos sem deformação.
3. Verificar os temas claro e escuro.
4. Executar os testes do Painel existentes.

## Commands

- `./gradlew :app:compileDebugKotlin`
- `./gradlew :app:connectedDebugAndroidTest --tests "br.com.diecastcollector.feature.dashboard.DashboardScreenTest"`

## Evidência (T021, 2026-12-22)

- `:core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.repository.DashboardQueryTest"`: passou.
- `:app:connectedDebugAndroidTest` com `DashboardScreenTest` (13 testes) e `ListsResponsiveTest` (14 testes) no emulador `hw_test_26` (API 26): 27 testes, 0 falhas.
- Cobertura da T021 no `DashboardScreenTest`: `colecaoVaziaDizOQueFazer`, `falhaDeLeituraNaoViraZero`, `valoresZeradosNaoQuebramOQuadro`, `cardEIndicadoresCabemNaPrimeiraTelaEm360x640` (SC-001) e `contrasteDoPainelAtendeNosTemasClaroEEscuro` (SC-005; pares `onPrimary/primary`, `onSurface/surface`, `onSurfaceVariant/surface`, `primary/surface`, `onSecondaryContainer/secondaryContainer` medidos com `ContrastAssert`).
- Capturas visuais do tema claro com dados de exemplo: `docs/validacao-035-painel.png` e `docs/validacao-035-painel-scroll.png`.
- Observação: SC-001 foi medido sem o aviso de backup pendente. Quando esse aviso aparece, ele ocupa o topo da tela e os 4 indicadores exigem rolagem.
