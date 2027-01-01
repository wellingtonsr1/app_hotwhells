# Quickstart: verificar o Gerador de anúncios visuais

Pré-condições: app instalado em aparelho/emulador Android (API 26+), ao menos dois exemplares `OWNED` com foto, um marcado como disponível para venda (`SALE`) e outro para troca (`TRADE`), via Duplicados ou Detalhe do exemplar.

## 1. Build e testes focados

```bash
./gradlew :core:domain:test --tests "*Advertisement*"
./gradlew :core:data:test --tests "*Advertisement*" --tests "*Migration*" --tests "*Backup*"
./gradlew :app:testDebugUnitTest --tests "*Ads*"
./gradlew :app:connectedDebugAndroidTest --tests "*Ads*"
```

## 2. Anúncio individual

1. Abrir o detalhe do exemplar com oferta `SALE`: aparece **Gerar anúncio**.
2. Abrir um exemplar `UNAVAILABLE`: **Gerar anúncio** não aparece.
3. Tocar em **Gerar anúncio**; conferir foto, modelo, fabricante e escala (sem série).
4. Etapa 2: preço inválido (vazio, 0, texto) bloqueia; informar `19,90`, condição Fixo, Pix + Dinheiro.
5. Etapa 3: ligar **Exibir retirada** e conferir cidade/UF obrigatórias (bairro e referência opcionais); desligar e conferir que nada de retirada aparece na arte; ligar **Exibir contato** e digitar contato; escolher sugestão de texto.
6. Etapa 4: alternar entre os 9 modelos (Esportivo, Premium, Promocional, Minimalista, Futurista, Racing, Vintage, Luxo, Catálogo) e Vertical/Quadrado; a pré-visualização muda e não corta texto.
7. **Salvar** grava em `Pictures/DiecastCollector`; **Compartilhar** abre o seletor do Android com `anuncio-*.jpg`; os dois também gravam o anúncio em **Meus anúncios**; sair sem salvar/compartilhar não cria anúncio.
8. Conferir que o exemplar, a oferta e a negociação não mudaram.

## 3. Anúncio de lote

1. Em **Meus anúncios** (ou Duplicados), iniciar lote; selecionar 2+ disponíveis; conferir preços diferentes por item e preço do conjunto.
2. Gerar a arte: modelo Lote, fotos em grade, total de exemplares, preços corretos.
3. Lote com mais de 6 exemplares: mostrar até 6 fotos e o total.
4. Tornar um item indisponível antes de gerar: aviso e recarga da seleção.

## 4. Preferências e Meus anúncios

1. Salvar preferências a partir do formulário (incluindo contato).
2. Abrir novo anúncio: campos preenchidos; com **Exibir contato** desligado, contato não aparece na arte.
3. Editar um anúncio e salvar: preferências inalteradas.
4. Em Meus anúncios, mudar estado para Reservado, depois Negociação concluída (confirmação explícita), depois Retirado; compartilhar Retirado deve oferecer reativar.
5. Conferir contagens de acervo inalteradas.

## 5. Casos de borda

1. Exemplar sem foto: aviso; arte com espaço reservado.
2. Rotação/tema/fonte 200% no meio do formulário: dados preservados, nenhum corte em 360 dp e em tablet.
3. Salvar em Android 8–9 com permissão negada: explicação; compartilhar continua funcionando.
4. Backup contendo anúncios: restaurar em banco vazio e conferir anúncios, itens e pagamentos presentes (sem perda de relacionamentos).
