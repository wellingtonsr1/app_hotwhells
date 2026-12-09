# Quickstart: validar a reorganização de Ajustes (018)

**Data**: 2026-12-08 | **Contexto**: [spec.md](./spec.md) · [plan.md](./plan.md) ·
[contracts/ajustes-grupos.md](./contracts/ajustes-grupos.md)

---

## Pré-requisitos

- JDK 17 e Android SDK do projeto:

```bash
export JAVA_HOME="$PWD/.tools/jdk-17"
export ANDROID_HOME="$PWD/.tools/android-sdk"
export ANDROID_SDK_ROOT="$PWD/.tools/android-sdk"
```

- Emulador/dispositivo Android (API 26–36) para os testes instrumentados.

---

## 1. Compilar

```bash
./gradlew :app:assembleDebug
```

**Esperado**: `BUILD SUCCESSFUL`, sem erro de compilação em `SettingsScreen.kt` nem nos testes.

---

## 2. Testes de unidade (regressão de estado)

```bash
./gradlew :app:testDebugUnitTest --tests '*SettingsDiagnosticsViewModelTest*'
```

**Esperado**: estados de diagnóstico e preferências sem regressão; 0 falhas, 0 ignorados.
A ordem e os textos da tela são verificados no teste instrumentado da seção 3, porque a
suíte JVM deste projeto não usa Compose UI Test.

---

## 3. Testes instrumentados de UI

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.settings.SettingsGroupingDeviceTest
```

**Esperado**:

- quatro títulos com semântica de cabeçalho (`heading()`), na ordem;
- Aparência antes do primeiro grupo, com cabeçalho de grupo e o cartão "Esquema de
  cores" (emenda de 2026-12-09);
- avisos condicionais depois dos três cartões e antes do texto informativo;
- texto informativo presente, integral e sem ação de clique;
- 0 falhas.

---

## 4. Classes de janela e acessibilidade

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.settings.SettingsResponsiveTest
```

**Esperado**:

- classes compacta (411 dp), média (700 dp) e expandida (1000 dp) sem corte, sobreposição ou
  rolagem horizontal;
- largura de leitura preservada em M/E;
- títulos, descrições e bloco informativo legíveis com fonte ampliada (200%);
- alvos de toque ≥ 48 dp.

Para evidência visual, as capturas existentes podem ser geradas e inspecionadas:

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.ResponsiveCapturesTest
```

---

## 4.1 Foco e teclado/D-pad

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.settings.SettingsFocusDeviceTest
```

**Esperado**:

- Tab/D-pad percorre os 11 cartões e o botão de exportar do Diagnóstico na ordem visual;
- títulos de grupo não recebem foco;
- foco visível nos temas claro e escuro;
- nenhuma armadilha de foco e retorno ao cartão de origem ao fechar o diálogo do lembrete.

---

## 5. Regressão

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

**Esperado**: suíte do app verde, 0 testes removidos/ignorados e lint sem novos erros.

---

## 6. Checklist manual (evidência registrada)

Com o app instalado, em retrato:

| Passo | Claro | Escuro |
|---|---|---|
| Aparência aparece antes de "Dados e backup", com cabeçalho de grupo e o cartão "Esquema de cores" | [ ] | [ ] |
| Grupo 1 tem os 3 cartões na ordem e o texto informativo ao final | [ ] | [ ] |
| Avisos condicionais aparecem entre os cartões e o texto | [ ] | [ ] |
| Grupo 2 tem só Localizações | [ ] | [ ] |
| Grupo 3 tem Importar planilha antes de Relatórios | [ ] | [ ] |
| Grupo 4 tem Diagnóstico, Ajuda, Privacidade e Sobre, nessa ordem | [ ] | [ ] |
| Títulos são discretos, não parecem cartões e não são clicáveis | [ ] | [ ] |
| Texto informativo não parece botão e quebra linha corretamente | [ ] | [ ] |
| Rolagem vertical natural, sem rolagem horizontal | [ ] | [ ] |
| Tab/D-pad percorre os cartões na ordem visual, sem pular o Diagnóstico | [ ] | [ ] |
| Indicador de foco visível em todos os cartões e no botão de exportar | [ ] | [ ] |
| Barra inferior (Painel, Catálogo, Desejos, Financeiro, Ajustes) inalterada | [ ] | [ ] |

Registrar o tamanho/classe usado e as capturas em `docs/validacao.md` (V.10).

---

## 7. Rastreabilidade mínima

| Requisito | Verificação |
|---|---|
| FR-002–FR-008 | teste de ordem + `data-model.md` §5 |
| FR-004/FR-005/FR-013 | comparação com `backup_promise_shared` e textos atuais |
| FR-009 | teste de semântica `heading` + ausência de clique |
| FR-010/FR-011 | matriz de ações + Aparência/Diagnóstico |
| FR-012 | teste com avisos visíveis e ausentes |
| FR-014/FR-015/FR-018 | `SettingsResponsiveTest`, tema claro/escuro, fonte 200% |
| FR-019 / SC-011 | `SettingsFocusDeviceTest` (Tab/D-pad, foco visível, sem armadilha) |
| FR-016 | teste de navegação inferior existente |
| FR-017 | nenhuma mudança fora de `SettingsScreen.kt` e strings de título |
