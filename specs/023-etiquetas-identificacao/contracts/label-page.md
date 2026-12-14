# Contrato — Página de etiquetas (prévia e PDF)

**Requisitos**: FR-4019–FR-4037, D-07, NFR-4002–NFR-4004, RN-04.

## 1. Princípio

Uma única composição lógica é consumida por dois renderizadores: Compose (prévia) e `PdfDocument` (arquivo). Não existe segundo cálculo de layout (D-07).

```text
LabelSheetConfig ──► LabelLayoutEngine ──► List<LabelPage>
                                              │
                        ┌─────────────────────┴─────────────────────┐
                 ComposeLabelRenderer                        PdfLabelRenderer
                    (Canvas, dp)                             (PdfDocument, pt)
```

## 2. Modelo de página

```text
LabelPage(
  widthMm: Float, heightMm: Float,
  labels: List<PlacedLabel>
)
PlacedLabel(
  xMm: Float, yMm: Float, widthMm: Float, heightMm: Float,
  qr: QrBlock?,            // matriz de módulos + ladoMm (≥ 20 mm)
  code: TextBlock,          // obrigatório se qr == null
  lines: List<TextBlock>,   // nome, fabricante, caminho, quantidade + data
  truncations: Set<LabelField>   // sinalizado na prévia (FR-4031)
)
TextBlock(text: String, sizePt: Float, maxChars: Int, bold: Boolean)
```

- Unidades: milímetros na composição; cada renderizador converte (Prévia: dp por escala de papel; PDF: 1 mm = 2,8346 pt).
- Papel A4: 210 × 297 mm nos dois sentidos; margens e espaçamento vêm da configuração.
- Quebra de página: linha só recebe etiqueta se a altura inteira couber; nenhuma etiqueta é dividida (FR-4032, SC-4006).
- Ordem de preenchimento: esquerda→direita, topo→base.
- Guias de recorte: linhas de 0,2 mm nas bordas da etiqueta quando o modelo não é folha adesiva (FR-4034).
- Texto truncado com reticências; o código nunca é truncado (FR-4024).

## 3. Modelos predefinidos

| Modelo | Dimensão | Por A4 (retrato) | Campos |
|---|---|---|---|
| Miniatura | 50 × 30 mm | 24 | QR, código, nome, fabricante/série |
| Caixa | 70 × 40 mm | 12 | QR, código, nome, caminho, quantidade + data |
| Estante/Prateleira | 90 × 50 mm | 6 | QR, código, nome, tipo, caminho |

## 4. Validações (bloqueiam a prévia com mensagem)

| Condição | Resultado |
|---|---|
| etiqueta maior que a área útil | recusa; sugere o maior tamanho que cabe |
| margens que não deixam espaço para uma etiqueta | recusa |
| QR visível e lado < 20 mm | recusa (FR-4012, RN-04) |
| QR e código ocultos | recusa (RN-03) |
| total de etiquetas > 1.000 | recusa com o limite (FR-4018) |

## 5. Exportação

- Um único PDF paginado, gerado no aparelho (`PdfDocument`), texto vetorial (NFR-4004).
- Destino por SAF; nome sugerido `etiquetas-diecast-AAAA-MM-DD-HHmmss.pdf` (FR-4033).
- Sem arquivo temporário residual; cancelamento do seletor não grava nada.
- Geração em segundo plano com progresso; 1.000 etiquetas com memória estável (NFR-4002–4003).
- Diálogo de impressão do sistema é opcional e nunca bloqueia a exportação (FR-4036–4037).

## 6. Verificações obrigatórias (T17–T21)

1. Dimensões do PDF iguais à configuração, medidas em pontos (tolerância ±0,5 mm).
2. Nenhuma etiqueta cortada na quebra de página.
3. QR decodificável a 300 dpi por leitor externo.
4. Prévia e PDF com a mesma contagem de páginas e a mesma ordem.
5. Cancelamento e falha de gravação mostram resultado explícito e não alteram dados.
