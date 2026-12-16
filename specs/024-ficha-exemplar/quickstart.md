# Quickstart — Ficha do exemplar e tela de edição

**Feature**: 024-ficha-exemplar | **Date**: 2026-12-15

Guia de validação ponta a ponta. Complementa [contracts/exemplar-detail-ui.md](./contracts/exemplar-detail-ui.md) e [spec.md](./spec.md).

## Pré-requisitos

- JDK 17 (`export JAVA_HOME="$PWD/.tools/jdk-17"; export PATH="$JAVA_HOME/bin:$PATH"`).
- Android SDK em `local.properties` (`.tools/android-sdk`).
- Build: `./gradlew :app:assembleDebug --offline --console=plain`.

## Cenários

### 1. Ficha somente leitura
1. Abrir o app → Catálogo → escolher uma miniatura → «Ver exemplares» → tocar no exemplar.
2. Conferir: barra do topo com código, lápis, «Etiqueta» e ajuda `?`; cartão-resumo da variante; Condição, Embalagem, Observações, datas, Classificações, Disponibilidade/negociação, Aquisição, Avaliação, Localização/histórico, galeria de fotos por ângulo; Arquivar/Excluir no fim do conteúdo.
3. Confirmar que não há campo de texto, chip interativo, teclado nem botão «Salvar».
4. Tocar em textos, selos e fotos: nada muda; foto amplia e volta à ficha.
5. Exemplar sem observação/embalagem/fotos mostra «Não informado», «Não informada», «Sem fotos».

### 2. Editar o exemplar
1. Na ficha, tocar no lápis «Editar exemplar».
2. Conferir título «Editar exemplar <código>» e barra fixa «Cancelar»/«Salvar alterações» com Salvar desabilitado.
3. Mudar a Condição: Salvar habilita.
4. Tocar em «Cancelar»: aparece confirmação de descarte; «Descartar» volta à ficha com o valor anterior.
5. Repetir, alterar e tocar em «Salvar alterações»: volta à ficha com o novo valor e a data de alteração atualizada.
6. Abrir a edição e voltar sem alterar: sai direto, sem diálogo.
7. Adicionar ou remover uma foto na edição: a mudança fica pendente, habilita «Salvar alterações» e é descartada por «Cancelar»/descartar.

### 3. Ações explícitas na ficha
1. «Etiqueta» → prévia com 1 etiqueta (spec 023, US6-1).
2. Negociação (Ofertando/Negociar), Classificações (adicionar/remover), Aquisição (sheet), Avaliação (sheet), Mover (sheet), Arquivar e Excluir: mesmos fluxos e confirmações de hoje.

### 4. Navegação e origem
1. Abrir o exemplar a partir de localização/duplicados/negociação: voltar retorna à origem.
2. Ficha → edição → salvar/cancelar: volta à ficha, sem duplicar telas na pilha.

### 5. Tema, fonte e tamanho de tela
1. Abrir ficha e edição em tema claro e escuro, fonte ampliada, celular compacto e tablet (retrato/paisagem): textos legíveis, botões acessíveis, padding e barra de topo iguais às telas atuais.

### 6. Regressão de variante
1. «Editar variante» nos pontos atuais continua abrindo o formulário de variante como antes.

## Testes automatizados

- `./gradlew :app:testDebugUnitTest --offline` (ViewModel e estado de alteração pendente).
- Testes instrumentados de UI: `ExemplarDetailScreenTest`, `ExemplarEditTest`, `PrimaryActionTest`, `ResponsiveCapturesTest`, `RaritySectionTest` (emulador/dispositivo).
- Resultado esperado: todos passando; nenhum campo editável na ficha; confirmação de descarte só com pendência.
