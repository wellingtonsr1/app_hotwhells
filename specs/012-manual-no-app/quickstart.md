# Quickstart — validar a central de ajuda (012)

Guia de execução e verificação. Formato do pacote em [`contracts/manual-package.md`](./contracts/manual-package.md); marcação da fonte em [`contracts/source-markup.md`](./contracts/source-markup.md); superfície no app em [`contracts/help-ui.md`](./contracts/help-ui.md).

## Pré-requisitos

- JDK 17 e o wrapper do projeto (`./gradlew`).
- `docs/manual/MANUAL_USUARIO_COMPLETO.md` e `docs/manual/capturas/` presentes.
- Emulador ou aparelho API 26+ para os testes instrumentados; nenhum acesso à rede é necessário.

## 1. Gerar o pacote e conferir que ele é derivado da fonte

```bash
./gradlew :tools:manualgen:test          # parser e validador (JVM, segundos)
./gradlew :app:generateManualHelp        # escreve app/build/generated/manual/assets/manual/
./gradlew :app:verifyManualHelp          # lê o pacote empacotado e o compara com a fonte atual (não regenera)
```

Esperado: as três tarefas verdes; `manifest.json` com `stamp.commit` igual ao `git rev-parse --short HEAD`; `manual.version` igual à versão declarada no cabeçalho do manual.

**Prova de FR-1012/SC-1012**: com o pacote gerado, editar uma linha do manual e rodar `./gradlew :app:verifyManualHelp` — a task **não regenera**, compara o `manual.sha256`/`stamp.commit` do pacote empacotado com a fonte e o `HEAD` atuais e **falha** dizendo qual dos dois divergiu. Rodar `:app:generateManualHelp` e repetir a verificação: passa.

## 2. Conferir a cobertura tela ↔ capítulo

```bash
./gradlew :app:testDebugUnitTest --tests '*ManualCoverageTest*'
```

Esperado: **30 destinos** de `Destination` mapeados, **0** sem `tela`/`cobre`, **0** duplicados, **0** capítulos de assunto com `tela`/`cobre`, capítulo 7 ausente do manifest.

**Prova de FR-1016**: acrescentar um `data object` novo em `Destination` sem declarar capítulo — o teste falha nomeando a rota. Remover depois.

## 3. Rodar o app

```bash
./gradlew :app:installDebug
```

Roteiro (emulador em modo avião, depois de instalar):

1. **Ajustes → Ajuda e Manual**: a central abre no índice; cinco abas continuam na barra inferior.
2. Abrir «29. Backup e restauração»: texto, tabelas e figuras aparecem sem rede; rodapé mostra versão declarada, carimbo (commit + data) e versão do app.
3. **Pesquisa**: digitar `frete` mostra resultados a partir da primeira letra; digitar `FRETE` e `fréte` devolve o mesmo conjunto; apagar volta ao índice; termo inexistente mostra a mensagem de nenhum resultado.
4. **Ajuda contextual**: em Duplicados, tocar o ícone do topo abre o capítulo 21; fechar devolve a tela com filtros e rolagem preservados. Na tela do modelo (`catalog/model/{id}/detail`) abre o capítulo 36 (DG-01).
5. **Ajuda rápida**: no formulário de variante, preencher «Série», tocar o ícone do campo «Ano» e conferir a explicação; fechar mantém os valores e devolve o foco.
6. **FAQ / solução de problemas**: itens aparecem sob o grupo do índice do capítulo de origem; abrir um item cai no ponto do trecho.
7. **Histórico**: abrir dois capítulos, voltar à central e ver os dois em «Continuar de onde parei»; limpar com confirmação.
8. **Processo encerrado**: fechar o app pelo sistema, reabrir — a central volta ao índice e o histórico permanece.

## 4. Janelas, tema e acessibilidade

```bash
./gradlew :app:connectedDebugAndroidTest --tests '*HelpScreenTest*'
```

Cobrir, por teste instrumentado ou evidência registrada com o tamanho usado (V.10):

| Configuração | Esperado |
|---|---|
| Compacta (360 dp), retrato | índice, capítulo e busca em coluna única, sem rolagem horizontal |
| Média (700 dp) e expandida (900 dp) | lista-detalhe; largura de leitura limitada; figuras na coluna de texto |
| Paisagem em altura compacta | nada sob insets nem inalcançável |
| Fonte 200% + tema escuro | títulos e tabelas legíveis, sem corte |
| TalkBack e D-pad | títulos/parágrafos em ordem, figuras com descrição, alvos ≥ 48 dp |

## 5. Desempenho e tamanho (medir, não afirmar)

```bash
./gradlew :app:assembleRelease
stat -c%s app/build/outputs/apk/release/app-release.apk
./gradlew :app:connectedBenchmarkAndroidTest   # ou macrobenchmark existente
```

| Medida | Meta | Onde registrar |
|---|---|---|
| Abrir a central (índice) | ≤ 300 ms | `specs/012-manual-no-app/plan.md` §Verificação |
| Abrir capítulo | ≤ 300 ms | idem |
| Pesquisa por termo | ≤ 200 ms | idem |
| Abrir ajuda rápida | ≤ 200 ms | idem |
| ∆ APK (release, com e sem o pacote) | ≤ 12 MB | idem; se estourar, a spec é revista (SC-1013) |

## 6. Regressão

```bash
./gradlew :app:testDebugUnitTest :core:domain:test :app:connectedDebugAndroidTest
git diff --stat -- app/src/main/java/br/com/diecastcollector/navigation app/src/main/res app/src/main/AndroidManifest.xml
```

Esperado: suíte verde, nenhum teste removido/ignorado/afrouxado, `bottomTabs` com cinco itens, nenhuma permissão nova, `applicationId` e versões de app inalterados.

## Limites conhecidos deste guia

- O pacote é gerado no build; não há passo manual de «atualizar assets».
- As figuras não são re-codificadas na geração (R-05). Se a medição de APK estourar 12 MB, a decisão de otimização precisa de ADR e revisão da spec.
- Os tempos só podem ser declarados depois de medidos em aparelho/emulador (V.8, V.9).
