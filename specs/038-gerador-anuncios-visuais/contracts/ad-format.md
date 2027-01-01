# Ad Format Contract: imagem do anúncio

## Formatos

| Formato | Dimensões | Proporção | Uso |
|---|---|---|---|
| `VERTICAL` (padrão) | 1080 × 1920 px | 9:16 | WhatsApp Status, Instagram Stories |
| `SQUARE` | 1080 × 1080 px | 1:1 | Publicações em redes sociais |

- Margem segura: 64 px em todos os lados no vertical; 56 px no quadrado; área de texto nunca entra na margem.
- Saída: JPEG qualidade 92, sem EXIF, nome `anuncio-<8 primeiros caracteres do id>.jpg`.
- Cores e fundo fixos do modelo visual (não seguem o tema do app).
- Fotos: manter proporção original (`scale` com ajuste, nunca esticar); recorte centralizado permitido; nunca trocar por foto de outro exemplar.

## Conteúdo permitido na arte

- Nome do app `Diecast Collector`, modelo, fabricante, escala.
- Foto do exemplar (ou espaço reservado legível com ícone e "Sem foto").
- Preço e condição (Fixo/Negociável), preço do conjunto, preços por unidade, quantidade.
- Formas de pagamento (rótulos pt-BR), condição de pagamento, texto de "Outra forma".
- Frase de retirada, cidade, UF, bairro, referência (se informados).
- Contato somente se `contact_enabled` e com texto.
- Texto promocional (se não vazio).
- Lote: identificação do conjunto (ex.: "Lote com N exemplares"), quantidade total, grade de até 6 fotos.

## Conteúdo proibido (verificação de contrato)

Série, código interno, frete/transportadora/Correios, preço de aquisição, valor estimado, notas privadas, localização do acervo, endereço completo (logradouro/número/complemento), dados de negociação existente, dados pessoais do dispositivo/conta, logotipos de terceiros, marcas d'água configuráveis.

## Modelos visuais

### Esportivo (`SPORT`, individual)
Fundo preto quase total; faixas e acentos vermelho e amarelo; preço em bloco de destaque; composição dinâmica (diagonal/faixas); tipografia condensada em caixa alta nos títulos; elementos gráficos abstratos do universo automotivo (não copiar marcas).

### Premium (`PREMIUM`, individual)
Fundo escuro (grafite/azul-noite) com detalhe discreto; fotografia em destaque com moldura fina; tipografia serifada/sóbria nos títulos e sans-serif nos dados; poucos elementos decorativos; preço com hierarquia elegante.

### Promocional (`PROMO`, individual)
Cores chamativas (alto contraste, ex.: amarelo/laranja sobre escuro); preço em grande destaque; faixa de mensagem promocional; bloco de pagamento e retirada em evidência.

### Minimalista (`MINIMAL`, individual, SPEC 042)
Fundo claro (branco/cinza-claro), linhas finas, moldura discreta e vermelho como detalhe pontual; tipografia moderna e fotografia em destaque.

### Futurista (`FUTURISTIC`, individual, SPEC 042)
Azul-escuro/preto com ciano e roxo, gradiente, grade digital, molduras angulares e detalhes luminosos discretos.

### Racing (`RACING`, individual, SPEC 042)
Preto, vermelho, branco e cinza com amarelo de detalhe; bandeira quadriculada, faixas de velocidade e formas diagonais de competição.

### Vintage (`VINTAGE`, individual, SPEC 042)
Creme, bege, marrom, vermelho-escuro e verde-oliva; moldura retrô, linhas ornamentais e textura suave de papel envelhecido.

### Luxo (`LUXURY`, individual, SPEC 042)
Preto e grafite com champanhe e dourado discreto; molduras finas, linhas elegantes e acabamento metálico simulado.

### Catálogo (`CATALOG`, individual, SPEC 042)
Branco, cinza, azul e grafite com vermelho pontual; grade organizada, divisórias, molduras retangulares e alinhamento reto.

### Lote (`BATCH`, lote)
Composição em grade das fotos (até 6) com cartões; identificação do conjunto; quantidade total; preços unitários e/ou do conjunto; condições comerciais em bloco legível. No bloco de preço, o preço do conjunto aparece com o rótulo "Preço do lote completo"; sem preço do conjunto, o rótulo é "Preço por unidade" com o menor valor ("a partir de …").

## Regras de layout e texto

- Texto promocional: até 80 caracteres; quebra em até 2 linhas; se exceder, reduzir corpo até mínimo legível (≥ 28 px) e truncar com "…" somente na pré-visualização, nunca cortado na borda; validação impede excesso.
- Nome do modelo: até 60 caracteres, quebra em até 2 linhas com `ellipsize`.
- Preço: formato `R$ 1.234,56`; sem centavos quando `.00`? Não: manter centavos conforme `MoneyCents` para consistência; destaque no modelo.
- Nenhum bloco pode sobrepor outro: o layout é calculado por seções empilhadas com altura mínima reservada; se a soma exceder a área, reduzir espaçamentos e corpos nessa ordem, nunca cortar conteúdo obrigatório. Teste de layout garante que todos os blocos cabem nas duas proporções com os limites de texto.
- Acessibilidade da imagem: conteúdo textual também fica disponível como descrição semântica na pré-visualização (TalkBack).

## Pipeline

1. `AdContentMapper.buildContent(ad, items, exemplarData, photoLoader)` → `AdvertisementContent`.
2. `AdsRenderer.render(content, template, format): ByteArray` (JPEG) — mesma função para pré-visualização (decodificada para `Bitmap`) e para arquivo final.
3. Pré-visualização: executada com debounce; imagem final: ao tocar **Salvar**/**Compartilhar**, grava em `cacheDir/anuncios/`.
4. Falha: `DomainResult` com erro tipado; UI mostra mensagem e não prossegue.
