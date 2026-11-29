# Quickstart — verificação dos fluxos estabilizados

**Feature**: `008-estabilizar-fluxos-criticos` | **Fase**: 1 | **Data**: 2026-11-29

Roteiro para provar, ao fim da implementação, que a importação grava tudo o que valida, que as imagens não bloqueiam a interface, que a restauração não deixa resíduo, que os diálogos respeitam insets e que a busca reage a fotos. Cada cenário indica o critério que comprova e a evidência a registrar.

## Pré-requisitos

- JDK 17 e Android SDK com `compileSdk 36`; emulador ou aparelho com API 26+ (para gestos, um aparelho/emulador com navegação por gestos; para três botões, o mesmo com navegação de três botões habilitada).
- `./gradlew` do repositório (wrapper presente).
- Nenhuma rede necessária: o app é offline e o ML Kit é on-device.
- Bases de teste geradas na hora pelos próprios testes (Room em memória/Robolectric). Para o roteiro manual, usar uma instalação limpa (`./gradlew :app:installDebug`).

## Comandos de verificação

**Dados e domínio (`:core:data`)**

```bash
./gradlew :core:data:testDebugUnitTest \
  --tests "br.com.diecastcollector.data.importexport.*" \
  --tests "br.com.diecastcollector.data.db.SearchDaoPhotoReactivityTest" \
  --tests "br.com.diecastcollector.data.storage.BackupServiceTest" \
  --tests "br.com.diecastcollector.data.recognition.BitmapSamplingTest"
```

Esperado: 0 falhas. `CsvImportServiceTest` cobre as 30 colunas; `CsvImportContractTest` cobre E009/E010; `ImportScaleTest` mede 900 linhas válidas; `SearchDaoPhotoReactivityTest` cobre foto; `BackupServiceTest` cobre o `Flow` reativo após MERGE.

**Interface (`:app`, instrumentado)**

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.PhotoCaptureTest
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.recognition.BarcodeScanScreenTest
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.package=br.com.diecastcollector.feature.transfer
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.ui.components.DialogInsetsResponsiveTest
```

**Regressão e Lint**

```bash
./gradlew testDebugUnitTest
./gradlew :app:lintDebug
```

Esperado: suíte verde (nenhum teste removido ou ignorado) e nenhum aviso novo; `DialogInsets` sem `InternalInsetResource`, `DiscouragedApi` e `ModifierFactoryExtensionFunction`.

## Cenários manuais

### A. Importação completa (SC-601, SC-602, SC-604, SC-605)

1. Instalação limpa → **Ajustes → Importar planilha** → escolher `importacao-completa.csv` com uma linha contendo as 30 colunas.
2. Conferir na pré-visualização: 1 válida, 0 inválidas, e as contagens de criação (fabricante, modelo, variante, cor, série, coleção, marca, veículo real, localização).
3. Confirmar a importação e abrir o exemplar importado:
   - aquisição com data, preço/frete/desconto, moeda, loja e vendedor;
   - localização em `Armário A → Estante 2 → Caixa 12`;
   - série, coleção, marca, veículo real e cores secundárias;
   - busca encontrando a variante por série e por coleção.
4. Importar o mesmo arquivo novamente: 0 importados, exemplares e aquisições com as mesmas contagens.
5. Repetir com o `.xlsx` equivalente: mesmo resultado.
6. Criar um segundo arquivo com `preco` preenchido e `data_aquisicao` vazia: a linha aparece como inválida com mensagem sobre a data; salvar o relatório e conferir a coluna `codigo = E009`.
7. Repetir com `veiculo_real = Skyline` (uma palavra): linha inválida com `E010`.

**Evidências**: captura da pré-visualização, captura do detalhe do exemplar, saída do relatório de erros, contagens do teste de importação.

### B. Captura e leitura sem bloquear a tela (SC-607, SC-608)

1. Com uma foto de 12 MP na galeria, abrir o cadastro de foto e escolher a imagem.
2. Observar: a tela continua respondendo, o indicador "Lendo imagem…" aparece e a revisão abre com a foto correta.
3. Repetir pela câmera; conferir que o temporário `camera_capture_*` não sobra no cache.
4. Revogar/remover a origem (ex.: escolher um URI inválido em teste instrumentado): mensagem em pt-BR, sem revisão vazia, botões voltam a funcionar.
5. Na tela de código de barras, fotografar uma embalagem: indicador local durante a leitura, resultado igual ao de uma foto pequena.
6. Rodar o teste instrumentado de ML Kit com 12 MP: nenhum `OutOfMemoryError`; dimensão decodificada ≤ 1.280 px; 100 iterações sem crescimento monotônico de memória.

**Evidências**: gravação curta da tela (ou `gfxinfo`/frame stats) durante a leitura, saída do teste de 12 MP, inspeção do cache.

### C. Ciclo de restauração (SC-609, SC-610)

1. Gerar um backup com fotos e anotar o tamanho.
2. **Ajustes → Backup → Restaurar**, escolher o pacote e confirmar a restauração.
3. Durante o fluxo, verificar que existe exatamente um `backup-restore-*.bin` no cache; ao final (sucesso), verificar que não existe nenhum.
4. Repetir com um pacote corrompido: falha exibida, dados anteriores intactos, nenhum temporário.
5. Escolher um pacote, ver o resumo e tocar **Cancelar**: nenhum temporário, nada gravado.
6. Mesclar o mesmo pacote: o cartão exibe apenas **Reiniciar app**; nenhum caminho oferece permanecer na sessão; antes de reiniciar, uma tela de busca/catálogo já aberta passa a refletir o item mesclado; após reiniciar, contagens coincidem.

**Evidências**: `ls -la` do cache antes/depois, captura do cartão de mesclagem, contagens antes/depois.

### D. Diálogos e insets (SC-611, SC-615)

1. Em navegação por gestos, abrir a galeria em tela cheia e fechar; comparar o padding da tela hospedeira antes e depois (nenhuma mudança).
2. Repetir em navegação de três botões: o rodapé do diálogo e o botão fechar ficam acima da barra; nada cortado.
3. Repetir em janela compacta (360 dp), média (700 dp) e expandida (1.000 dp), retrato e paisagem.
4. Tema claro e escuro; fonte do sistema em 200%: conteúdo legível, ações alcançáveis, TalkBack anuncia o botão fechar.
5. Rodar `:app:lintDebug`: nenhum aviso em `DialogInsets`.

**Evidências**: capturas por classe de janela/tema/modo de navegação, relatório de Lint.

### E. Busca reage à foto (SC-612)

1. Abrir a busca, anotar o cartão de um exemplar com foto principal.
2. Em outra tela (ou em janela dividida), trocar a foto principal por outra.
3. Voltar à busca sem tocar em nada: o cartão mostra a foto nova em menos de 300 ms.
4. Remover a foto principal: o cartão cai para a próxima foto ou para o estado sem foto.
5. Com duas buscas abertas (janela dividida/dobra), as duas atualizam.

**Evidências**: gravação/medição do tempo de atualização, captura das duas janelas.

## Matriz rápida de evidências

| Critério | Evidência mínima |
|---|---|
| SC-601–SC-605 | Saída dos testes de importação (CSV e XLSX) + capturas do detalhe e do relatório de erros |
| SC-606 | Tempo medido em `ImportScaleTest` |
| SC-607–SC-608 | Teste instrumentado + captura/medição de frames + inspeção do cache |
| SC-609–SC-610 | Inspeção do cache + captura do cartão de mesclagem + teste de `Flow` reativo |
| SC-611, SC-615 | Capturas por janela/tema/navegação + `lintDebug` |
| SC-612 | Teste de DAO + medição da atualização na tela |
| SC-613 | `git diff --stat` de `core/data/schemas`, `AppDatabase.kt`, migrações, `AndroidManifest.xml`, `build.gradle.kts` |
| SC-614 | Suíte completa verde |

## Limitações conhecidas deste roteiro

- Testes instrumentados exigem aparelho/emulador; em ambiente sem dispositivo, registrar a impossibilidade e não declarar os SC correspondentes como verificados.
- A medição de memória do ML Kit usa o comportamento observável (dimensão decodificada e execuções repetidas), não um profiler dedicado; se o ambiente permitir, complementar com Android Studio Profiler.
- O roteiro manual não substitui os testes automatizados; serve para registrar evidência visual e de comportamento onde o teste não alcança (por exemplo, gesto de navegação real).
