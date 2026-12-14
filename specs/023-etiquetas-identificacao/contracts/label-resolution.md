# Contrato — Leitura e resolução de etiqueta

**Requisitos**: FR-4006–FR-4007, FR-4038–FR-4044, D-05, D-06, RN-08, RN-10.

## 1. Fronteira

A leitura de etiqueta é **resolução determinística**, separada do reconhecimento de produto. Ela reusa a captura de foto e o decodificador ML Kit (`MlKitBarcodeProvider`) e não usa `RecognitionProposal`, confiança, sugestão de cadastro nem escrita (D-06).

```text
LabelScanScreen ──► LabelScanViewModel ──► ResolveLabelUseCase ──► LabelResolver (domínio)
        │                                         │
   foto estática                          ExemplarRepository / LocationRepository
   ou texto digitado
```

## 2. Entrada

| Origem | Formato | Regra |
|---|---|---|
| Câmera | texto do primeiro código decodificado | mesmo `capturePhoto` do fluxo de código de barras |
| Digitação | `DCC1:...`, `HW-000123` ou `L-7K3M-9QX2` | campo sempre editável, inclusive sem permissão de câmera (FR-4044) |

## 3. Saída

```text
sealed interface LabelResolution
  data class ExemplarFound(val exemplarId: String)
  data class LocationFound(val locationId: String, val path: String)
  data class LocationArchived(val locationId: String)
  data class ExemplarRetired(val exemplarId: String, val situation: String)
  data object UnknownLabel
  data object UnsupportedVersion
  data object MalformedPayload
  data class NotFound(val input: String)
  data class InvalidCode(val input: String)
```

- `ExemplarFound`/`ExemplarRetired` → detalhe do exemplar; `LocationFound`/`LocationArchived` → conteúdo da localização.
- Nenhuma rota protegida é aberta: ler etiqueta não autentica nem autoriza (FR-4043, D-05).
- Falha de leitura não trava a tela: mensagem + campo para digitar (FR-4007).
- Resolução 100% local e offline (FR-4042, NFR-4001).

## 4. Regras de resolução

1. Normalizar o texto (trim, sem quebra de linha, maiúsculas para código).
2. Se começa com `DCC`, validar versão antes do tipo e do UUID.
3. Se é código de exemplar (`^[A-Z]{2}-\d{6}$`), buscar por `internal_code` (FR-4048).
4. Se é código de localização, decodificar Crockford e procurar a localização cujo `id` produz aquele código.
5. Consultar o repositório só depois da validação sintática.
6. Devolver o caminho hierárquico **atual**, nunca o impresso (RN-10).

## 5. Contrato de UI

| Situação | Tela | Ação oferecida |
|---|---|---|
| exemplar válido | detalhe do exemplar | — |
| localização válida | conteúdo da localização (itens + sublocalizações) | etiquetar itens |
| arquivado | ficha com situação | restaurar, quando existir |
| não encontrado / inválido | permanece na leitura | digitar de novo |
| sem permissão de câmera | permanece na leitura | digitar o código |

## 6. Regressão obrigatória

- `BarcodeScanScreen` e `MlKitBarcodeProvider` mantêm comportamento atual (FR-4050, SC-4010).
- A rota nova é independente: nenhuma alteração no fluxo de cadastro por código de barras (P-07-A).
