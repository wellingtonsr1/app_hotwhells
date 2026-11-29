# Contrato — Comportamento observável de mídia, diálogos, backup e busca

**Requisitos**: FR-601–FR-608, FR-628–FR-642, FR-646 | **Critérios**: SC-607–SC-612, SC-615

Contrato das superfícies afetadas: o que o usuário e os testes podem observar, sem depender de detalhe interno de implementação.

## 1. Leitura de imagem escolhida/capturada

**Escopo**: `PhotoCaptureActions` (galeria e câmera) e `BarcodeScanScreen` (câmera).

| Situação | Comportamento exigido |
|---|---|
| Antes da escolha | Nenhuma leitura, nenhum estado de carregamento |
| Durante a leitura | Indicador visível + texto pt-BR; botões de origem desabilitados; tela continua respondendo e rolável |
| Leitura concluída (foto) | Revisão de foto abre com os bytes exatos do arquivo (sem recompressão) |
| Leitura concluída (código) | `RecognitionViewModel.onImageCaptured(bytes)` recebe os bytes; o `busy` existente assume a etapa de reconhecimento |
| Leitura falha | Estado de carregamento encerra; mensagem pt-BR; nenhuma revisão/leitura aberta; câmera: temporário removido; tela utilizável |
| Cancelamento da origem | Nenhum estado é alterado, nenhum temporário é criado |
| Saída da tela durante a leitura | Leitura é cancelada; nenhum callback tardio abre revisão |
| Rotação/recomposição | Nenhuma leitura duplicada; estado de carregamento não fica preso; revisão abre se a leitura concluir |

**Garantia de thread**: `openInputStream`/`readBytes` nunca executam na thread principal. Verificável por `ContentResolver` falso que registra a thread de chamada.

**Fora do contrato**: redimensionar/recomprimir na captura (o pipeline de armazenamento existente continua responsável por R.3).

**Strings novas**: `media_reading_image` (pt-BR, "Lendo imagem…") e `media_read_error` ("Não foi possível ler a imagem. Tente escolher o arquivo novamente.").

## 2. Decodificação para reconhecimento (ML Kit)

**Escopo**: `MlKitBarcodeProvider` e `MlKitTextProvider`.

| Item | Contrato |
|---|---|
| Limite | Maior lado do bitmap decodificado ≤ **1.280 px** |
| Fator | Potência de 2, calculada a partir das dimensões de origem e do limite |
| Imagem pequena | Origem ≤ 1.280 px no maior lado ⇒ fator 1 (sem perda) |
| Orientação | A amostragem não altera a orientação percebida do resultado |
| Liberação | Bitmap reciclado ao fim, **inclusive** em erro do provedor ou exceção |
| Resultado | Mesmo valor de código de barras e mesmas sugestões de texto que a decodificação sem amostragem para imagens legíveis |
| Falha | Erro tipado → proposta "não identificado" com caminho manual na tela; app não encerra |
| Rede | Nenhuma; provedor on-device (VI.10, R.11) |

**Fora do contrato**: qualidade de OCR em fotos ilegíveis ou desfocadas (limite físico do modelo).

## 3. Insets de diálogos de tela cheia

**Escopo**: `MediaDialogScaffold` (galeria/visualizador) e `PhotoEditorScreen` (editor), via `Modifier.dialogInsetsPadding()`.

| Item | Contrato |
|---|---|
| Fonte 1 | `WindowInsets.safeDrawing` da janela do diálogo |
| Fonte 2 | Leitura passiva de `rootWindowInsets` da janela do diálogo, repetida uma vez após o primeiro frame |
| Fonte 3 | `WindowMetrics`/`WindowInsets` da janela (API ≥ 30) |
| Composição | Por lado, o maior valor entre as fontes disponíveis (sem padding duplo) |
| Activity hospedeira | Listener e janela **não são tocados**; estado de insets da tela é idêntico antes e depois do diálogo |
| Dimensão por `getIdentifier` | **Proibida** |
| API 26–29 | Sem fonte reportando embaixo, não se inventa altura; conteúdo continua alcançável pela janela |
| Classes de janela | Compacta (< 600 dp), média (600–839 dp), expandida (≥ 840 dp), retrato e paisagem |
| Sistema | Navegação por gestos, três botões, barra oculta, recorte de câmera e dobra |
| Acessibilidade | Alvos ≥ 48 dp, contraste ≥ 4.5:1, fonte do sistema até 200%, foco visível, rótulo semântico no fechar |
| Lint | Sem `InternalInsetResource`, `DiscouragedApi` e `ModifierFactoryExtensionFunction` |

## 4. Ciclo do temporário de restauração

| Evento | Contrato |
|---|---|
| Inspeção inicia | Pode criar `cache/backup-restore-*.bin` |
| Inspeção falha | Arquivo removido antes de a falha ser exibida |
| Restauração confirmada | Arquivo permanece enquanto o worker o usa |
| Restauração termina (sucesso) | Arquivo removido antes de o resumo ser exibido |
| Restauração falha | Arquivo removido; banco e fotos anteriores intactos; mensagem acionável |
| Restauração pendente cancelada | Arquivo removido; estado inicial; nada gravado |
| Processo morto no meio | Órfão removido na próxima inspeção, por idade (> 24 h) |
| Operação viva | Varredura não remove o arquivo em uso |

**Verificação**: inspeção do diretório de cache após cada evento; nenhum arquivo `backup-restore-*` ao final.

## 5. Resultado da mesclagem

| Item | Contrato |
|---|---|
| Conteúdo | Preserva os dois lados; contagens de inseridos/mantidos/ignorados; nada sobrescrito |
| Ações na tela | **Somente** "Reiniciar app" |
| Texto | Explica em pt-BR que os dados mesclados aparecem ao reiniciar |
| Antes do reinício | Consultas reativas já abertas refletem o estado mesclado (observação atualizada ao fim do serviço) |
| Navegação para fora | Nenhuma tela exibe contagem ou item anterior à mesclagem |
| Após reiniciar | Tela e banco coincidem |

**Regra de implementação**: se a versão do Room em uso não expuser a atualização pública da observação, este contrato **não** pode ser cumprido pela via de refresh; nesse caso a implementação MUST fechar o banco ao fim do MERGE (como no REPLACE) e adaptar os testes de mesclagem para reabrir o banco, registrando a decisão. Não é aceitável manter a sessão com dados velhos.

## 6. Reatividade da busca a fotos

| Item | Contrato |
|---|---|
| Entidades observadas | As 12 atuais + tabela de fotos |
| Eventos que reemitem | Inserir foto, remover foto, trocar `is_primary`, trocar o caminho da foto principal |
| Efeito | Cartão de resultado passa a mostrar a foto atual; sem ação do usuário |
| Telas simultâneas | Todas as buscas abertas atualizam (janela dividida/dobra) |
| Filtros/ordenação | Inalterados; conjunto de resultados não muda por causa da foto |
| Latência | Nova emissão em < 300 ms após a gravação (SC-612) |
| Custo | Nenhuma consulta por linha; mesma consulta parametrizada de hoje |

## 7. Strings e acessibilidade

| Chave | Uso | Conteúdo |
|---|---|---|
| `media_reading_image` | estado de carregamento em captura e scanner | "Lendo imagem…" |
| `media_read_error` | falha de leitura | "Não foi possível ler a imagem. Tente escolher o arquivo novamente." |
| `import_preview_creations` | pré-visualização | "Serão criados: %1$d fabricantes · %2$d modelos · %3$d variantes · %4$d cores" |
| `import_preview_creations_aux` | pré-visualização | "%1$d séries · %2$d coleções · %3$d marcas · %4$d veículos reais · %5$d localizações" |
| `backup_merged_body` | resultado da mesclagem (texto ajustado) | "Os dados mesclados aparecem depois de reiniciar o aplicativo." |

Regras: pt-BR (IV.1); indicador de carregamento com rótulo semântico (TalkBack); nenhuma informação transmitida só por cor; textos novos não alteram terminologia existente (exemplar, variante, série, coleção).

## 8. Fora deste contrato

- Desempenho de abertura de listas e de busca (mantido o existente; R.7).
- Aparência/tema: nenhum token novo; os diálogos herdam o tema ativo (Spec 006).
- Novas telas, rotas, permissões ou dependências.
