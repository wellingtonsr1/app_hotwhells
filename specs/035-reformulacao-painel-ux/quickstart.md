# Quickstart: Reformulação do Painel

## Validation scenarios

1. Abrir o Painel com coleção não vazia e verificar o card principal e os indicadores rápidos.
2. Verificar que as últimas aquisições exibem fotos sem deformação.
3. Verificar os temas claro e escuro.
4. Executar os testes do Painel existentes.

## Commands

- `./gradlew :app:compileDebugKotlin`
- `./gradlew :app:connectedDebugAndroidTest --tests "br.com.diecastcollector.feature.dashboard.DashboardScreenTest"`
