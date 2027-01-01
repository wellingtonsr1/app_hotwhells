<div class="cover">
<h1>Diecast Collector</h1>
<p class="subtitle">Manual do Usuário</p>
<p class="meta">Versão 0.1.0 (versionCode 1)<br>
Carimbo de geração: commit e data do pacote de ajuda<br>
Android 8.0 (API 26) ou superior<br>
Português brasileiro</p>
</div>
**Versão documentada**: 0.1.0 (versionCode 1)
**Referência**: carimbo de geração do pacote de ajuda — commit e data do `manifest.json`
(`:app:generateManualHelp`), o mesmo exibido na central e conferido por `:app:verifyManualHelp`
(capturas regeradas em 22/11/2026 no emulador `diecast_test`; o texto acompanha as revisões
posteriores, registradas no fim do capítulo 35)
**Plataforma**: Android 8.0 (API 26) ou superior
**Idioma**: português brasileiro

> Este manual descreve **somente** o aplicativo implementado na versão acima. A produção é
> exclusivamente documental: nenhum arquivo de código, banco, recurso ou configuração do
> app foi alterado. Onde uma tela ou estado não pôde ser executado ou capturado, o texto diz
> isso no ponto de uso e registra o motivo em `LIMITACOES_DOCUMENTACAO.md`.

## Sumário

1. [Navegação principal](#1-navegacao-principal)
2. [Antes de começar](#2-antes-de-comecar)
3. [Primeiros passos](#3-primeiros-passos)
4. [Estrutura do domínio](#4-estrutura-do-dominio)
5. [Painel](#5-painel)
6. [Catálogo](#6-catalogo)
7. [Busca](#7-busca)
8. [Cadastro inicial](#8-cadastro-inicial)
9. [Formulário de variante e primeiro exemplar](#9-formulario-de-variante-e-primeiro-exemplar)
10. [Incompletos](#10-incompletos)
11. [Edição de modelo](#11-edicao-de-modelo)
12. [Edição de variante](#12-edicao-de-variante)
13. [Adicionar exemplar](#13-adicionar-exemplar)
14. [Lista de exemplares](#14-lista-de-exemplares)
15. [Detalhe do exemplar](#15-detalhe-do-exemplar)
16. [Coleções](#16-colecoes)
17. [Detalhe de coleção](#17-detalhe-de-colecao)
18. [Formulário de coleção](#18-formulario-de-colecao)
19. [Séries](#19-series)
20. [Leitura de código de barras](#20-leitura-de-codigo-de-barras)
21. [Duplicados](#21-duplicados)
22. [Negociação](#22-negociacao)
23. [Lista de desejos](#23-lista-de-desejos)
24. [Formulário de desejo](#24-formulario-de-desejo)
25. [Financeiro](#25-financeiro)
26. [Localizações](#26-localizacoes)
27. [Conteúdo da localização](#27-conteudo-da-localizacao)
28. [Ajustes](#28-ajustes)
29. [Backup e restauração](#29-backup-e-restauracao)
30. [Relatórios](#30-relatorios)
31. [Importação](#31-importacao)
32. [Dados da coleção](#32-dados-da-colecao)
33. [Sobre](#33-sobre)
34. [Privacidade](#34-privacidade)
35. [Exemplo completo: Nissan Skyline GT-R R34](#35-exemplo-completo-nissan-skyline-gt-r-r34)
36. [Tela do modelo](#36-tela-do-modelo)
37. [Etiquetas e identificação](#37-etiquetas-e-identificacao)
38. [Relatórios analíticos](#38-relatorios-analiticos)
40. [Vitrine](#40-vitrine)
41. [Anúncios](#41-anuncios)

# 1. Navegação principal

<!-- help
assunto: true
-->


> **Tela**: todas as telas de primeiro nível · **Acesso**: barra inferior · **Capturas**: `capturas/01-painel-vazio.png`, `capturas/05b-painel-com-dados.png`

<div class="fig-row">
<figure>
<img src="capturas/01-painel-vazio.png" alt="Painel vazio">
<figcaption>Figura 1.1 — Painel vazio</figcaption>
</figure>

<figure>
<img src="capturas/05b-painel-com-dados.png" alt="Painel com dados">
<figcaption>Figura 1.2 — Painel com dados</figcaption>
</figure>
</div>

### Finalidade

A barra inferior dá acesso direto às cinco áreas do aplicativo sem empilhar telas: Painel,
Catálogo, Desejos, Financeiro e Ajustes.

### Como acessar

A barra aparece na parte de baixo das telas de primeiro nível. Ela **não** aparece em telas
filhas (detalhe de exemplar, busca, formulários, backup etc.), que voltam pelo botão
«Voltar» ou pelo gesto de voltar do Android.

### Identificação visual

| Aba | Ícone | Posição | O que abre |
|---|---|---|---|
| **Painel** | casa | 1ª, à esquerda | resumo do acervo |
| **Catálogo** | lista | 2ª | lista de miniaturas |
| **Desejos** | coração | 3ª, centro | lista de desejos |
| **Financeiro** | cifrão | 4ª | investido, estimado e gastos |
| **Ajustes** | engrenagem | 5ª, à direita | hub de opções do app |

A aba ativa fica destacada; as demais aparecem com ícone e rótulo em cor secundária.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Painel** | aba | barra inferior, 1ª | abre o resumo do acervo | tela Painel |
| **Catálogo** | aba | barra inferior, 2ª | abre a lista de miniaturas | tela Coleção |
| **Desejos** | aba | barra inferior, 3ª | abre a lista de desejos | tela Lista de desejos |
| **Financeiro** | aba | barra inferior, 4ª | abre o resumo financeiro | tela Financeiro |
| **Ajustes** | aba | barra inferior, 5ª | abre as opções do app | tela Ajustes |

### Como utilizar

1. Toque na aba desejada.
2. Trocar de aba não empilha telas: cada aba volta ao seu início e preserva o estado anterior
   (lista rolada, filtro aplicado).
3. Para sair de uma tela filha, use **Voltar** na barra superior ou o gesto/botão do Android.

### Exemplos

Na captura `01-painel-vazio.png`, a coleção está vazia e a aba **Painel** aparece destacada.
Com o acervo do exemplo já cadastrado (`05b-painel-com-dados.png`), a mesma barra continua
visível, agora com números no resumo.

### Regras e validações

- A barra só existe em rotas de primeiro nível; dentro de Busca, Exemplares, Backup etc. ela
  desaparece para dar lugar às ações da tela.
- O estado de cada aba é preservado ao alternar entre elas.

### Mensagens e situações especiais

- **Tela filha sem barra**: comportamento esperado, não é erro.
- **Voltar do sistema**: retorna à tela anterior; na primeira tela, sai do app.

### Dicas

- Use as abas para alternar entre consulta (Catálogo), planejamento (Desejos), conferência de
  valores (Financeiro) e configuração (Ajustes) sem perder o contexto.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| A barra desapareceu | você está em uma tela filha | use **Voltar** para retornar |
| A aba abriu no início | comportamento normal | role novamente ou reaplique o filtro |

---

# 2. Antes de começar

<!-- help
assunto: true
-->


> **Tela**: introdução · **Acesso**: abertura do app · **Capturas**: `capturas/01-painel-vazio.png`

<div class="fig-row">
<figure>
<img src="capturas/02-catalogo-vazio.png" alt="Catalogo vazio">
<figcaption>Figura 2.1 — Catalogo vazio</figcaption>
</figure>

<figure>
<img src="capturas/28-ajustes.png" alt="Ajustes">
<figcaption>Figura 2.2 — Ajustes</figcaption>
</figure>
</div>

### Finalidade

Explicar os conceitos que o aplicativo usa, o que ele faz, o que ele **não** faz e onde os
dados ficam, antes do primeiro cadastro.

### Como acessar

Abra o aplicativo. A primeira tela é o **Painel**; com a coleção vazia, ele mostra
«Coleção vazia» e a instrução para cadastrar a primeira miniatura.

### Identificação visual

Título **Painel** na barra superior, mensagem central «Coleção vazia» e a barra inferior com
as cinco abas.

### Conceitos essenciais

| Conceito | Definição | Exemplo |
|---|---|---|
| **Modelo** | o veículo em miniatura, independente de pintura ou edição | Nissan Skyline GT-R R34 |
| **Variante** | a versão específica do modelo: cor, rodas, série, ano | Skyline R34 azul, 2025, 1:64 |
| **Exemplar** | a unidade física que você possui | o Skyline azul na caixa 12 |
| **Série** | agrupamento do fabricante ao qual a variante pertence | Mainline 2025 |
| **Coleção** | lista planejada com quantidade esperada por item | «Skyline 2025» |
| **Localização** | onde o exemplar está guardado | Caixa 12 |
| **Aquisição** | compra registrada (data, preço, frete, desconto, loja) | R$ 19,90 + R$ 4,50 |
| **Avaliação** | estimativa de valor em uma data | R$ 45,00 em 22/11/2026 |

### Requisitos

- Android 8.0 (API 26) ou superior.
- Aplicativo instalado por APK (sideload). Não há conta, login nem loja.
- Funciona **offline**: catálogo, fotos, busca, filtros, finanças e relatórios são locais.

### O que o app não faz

- Não sincroniza entre aparelhos nem usa nuvem.
- Não identifica o carrinho sozinho por código de barras: a leitura apenas sugere dados.
- Não emite os “11 relatórios” de documentos antigos: gera o **inventário** em PDF, CSV ou XLSX.
- Importa **CSV** e **planilha XLSX/XLSM** (primeira aba); não abre `.xls` binário, `.ods` nem planilha criptografada.

### Onde os dados ficam

No armazenamento privado do app, no próprio aparelho. Desinstalar o app apaga os dados, a
menos que exista um pacote de backup guardado fora dele.

### Como utilizar

1. Leia os conceitos acima; eles aparecem em todas as telas.
2. Siga para «Primeiros passos» (capítulo 3) para cadastrar a primeira miniatura.
3. Faça o primeiro backup ao final, como descrito no passo 10.

### Exemplos

O exemplo do manual usa o **Nissan Skyline GT-R R34 azul, 2025, 1:64**, cadastrado com
aquisição de R$ 19,90 + R$ 4,50 de frete e avaliação de R$ 45,00.

### Regras e validações

- Modelo, variante e exemplar são entidades distintas; não funda as três em um único cadastro.
- Dois exemplares da mesma variante são duplicados; duas variantes do mesmo modelo não são.

### Mensagens e situações especiais

- «Coleção vazia» aparece no Painel quando não há exemplares ativos.
- Sem internet, todas as funções continuam disponíveis.

### Dicas

- Cadastre o modelo uma vez e crie variantes para cada cor/edição; depois só acrescente
  exemplares.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| «Coleção vazia» mesmo após instalar | nenhum exemplar cadastrado ainda | cadastre a primeira miniatura |
| Dados “sumiram” | app desinstalado ou dados limpos | restaure um pacote de backup |

---

# 3. Primeiros passos

<!-- help
assunto: true
-->


> **Tela**: roteiro completo · **Acesso**: abertura do app · **Capturas**: `capturas/01-painel-vazio.png` a `capturas/29b-backup-criado.png`

<div class="fig-row">
<figure>
<img src="capturas/03-cadastro-inicial.png" alt="Cadastro inicial">
<figcaption>Figura 3.1 — Cadastro inicial</figcaption>
</figure>

<figure>
<img src="capturas/04-cadastro-preenchido.png" alt="Cadastro preenchido">
<figcaption>Figura 3.2 — Cadastro preenchido</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/05-formulario-variante-vazio.png" alt="Formulario variante vazio">
<figcaption>Figura 3.3 — Formulario variante vazio</figcaption>
</figure>

<figure>
<img src="capturas/06-formulario-variante-preenchido.png" alt="Formulario variante preenchido">
<figcaption>Figura 3.4 — Formulario variante preenchido</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/13-adicionar-exemplar.png" alt="Adicionar exemplar">
<figcaption>Figura 3.5 — Adicionar exemplar</figcaption>
</figure>

<figure>
<img src="capturas/15b-detalhe-exemplar-aquisicao.png" alt="Detalhe exemplar aquisicao">
<figcaption>Figura 3.6 — Detalhe exemplar aquisicao</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/17b-adicionar-item-colecao.png" alt="Adicionar item colecao">
<figcaption>Figura 3.7 — Adicionar item colecao</figcaption>
</figure>

<figure>
<img src="capturas/29b-backup-criado.png" alt="Backup criado">
<figcaption>Figura 3.8 — Backup criado</figcaption>
</figure>
</div>

### Finalidade

Levar uma instalação vazia até uma coleção pequena, com fotos, aquisição, localização,
coleção e o primeiro backup, na ordem em que o aplicativo permite.

### Como acessar

Abra o app e siga os passos abaixo na sequência. Nenhum passo exige conhecimento de código.

### Identificação visual

Cada passo indica a tela e o rótulo exato do botão. As capturas mostram o resultado esperado.

### Como utilizar

1. **Abra o Catálogo.** Toque na aba **Catálogo**. A tela mostra «Nenhuma miniatura ainda».
2. **Inicie o cadastro.** Toque em **+ Mini**.
3. **Informe fabricante e modelo.** Em «Nova miniatura», preencha **Fabricante**
   (`Hot Wheels`) e **Modelo** (`Nissan Skyline GT-R R34`). A **Escala** já vem `1:64`.
   Toque em **Salvar miniatura**.
4. **Cadastre a variante e o primeiro exemplar.** Em «Cadastrar variante», preencha
   **Cor principal** (`Azul`) e **Ano** (`2025`). Escolha a **Condição do exemplar**
   (por exemplo, **Lacrado**). Opcionalmente, use **Galeria** ou **Câmera** em
   «Fotografias» para anexar imagens. Toque em **Salvar variante e exemplar**.
5. **Confira o catálogo.** A tela volta para **Coleção** e mostra o modelo com
   «Hot Wheels · 2025 · 1 exemplar».
6. **Abra o exemplar.** Toque em **Ver exemplares** e depois no código interno
   (por exemplo, `HW-000001`).
7. **Registre a aquisição.** Na seção **Aquisição**, preencha **Preço pago (R$)** (`19,90`),
   **Frete (R$)** (`4,50`), **Data da compra** e **Loja**. Toque em **Salvar aquisição**.
   O app mostra «Custo total: R$ 24,40».
8. **Registre uma avaliação.** Em **Avaliações**, preencha **Valor estimado (R$)** (`45,00`)
   e **Fonte** (`colecionador`). Toque em **Registrar avaliação**. O app mostra
   «Valor estimado atual: R$ 45,00».
9. **Guarde o exemplar em uma localização.** Volte aos **Ajustes** → **Localizações** →
   **+ Local**, nome `Caixa 12`, tipo **Caixa**, **Salvar**. Volte ao exemplar, em
   **Localização atual** escolha `Caixa 12` em **Mover para** e toque em **Mover**.
10. **Crie uma coleção.** No **Catálogo** → **Coleções** → **+ Coleção**, nome
    `Skyline 2025`, **Salvar coleção**. Abra a coleção, toque em **+ Item**, escolha a
    variante e confirme. O progresso passa a **100%**.
11. **Confira os números.** Abra o **Painel** e depois o **Financeiro**: o investido deve ser
    `R$ 24,40`, o estimado `R$ 45,00` e a diferença `R$ 20,60`.
12. **Faça o primeiro backup.** **Ajustes** → **Backup e restauração** → **Criar backup**.
    Escolha a pasta no seletor do sistema e confirme. O app mostra «Backup criado», com data,
    contagem de exemplares/fotos e tamanho. Copie o arquivo para fora do aparelho.

### Exemplos

As capturas `03-cadastro-inicial.png` e `04-cadastro-preenchido.png` mostram o passo 3;
`05-formulario-variante-vazio.png` e `06-formulario-variante-preenchido.png`, o passo 4;
`15b-detalhe-exemplar-aquisicao.png`, o passo 7; `15c-detalhe-exemplar-avaliacao.png`, o
passo 8; `15e-detalhe-exemplar-movido.png`, o passo 9; `17c-detalhe-colecao-com-item.png`, o
passo 10; `25-financeiro.png`, o passo 11; e `29b-backup-criado.png`, o passo 12.

### Regras e validações

- Só **Fabricante** e **Modelo** são obrigatórios no primeiro passo; a escala precisa estar no
  formato `1:N`.
- A variante e o primeiro exemplar nascem juntos; as fotos ficam ligadas a esse exemplar.
- O código interno do exemplar é gerado pelo app (`HW-000001`, `HW-000002`…) e é único.
- O custo total é preço + frete − desconto.

### Mensagens e situações especiais

- «Nenhuma miniatura ainda»: catálogo vazio.
- «Esta variante já tem 1 exemplar(es).»: aviso ao abrir **Novo exemplar**.
- «Backup criado»: pacote gravado; inclui banco, fotos e manifesto.
- Se a permissão de câmera for recusada, a galeria continua funcionando.

### Dicas

- Cadastre a localização antes de mover o exemplar; assim ele já nasce no lugar certo.
- Faça o backup antes de trocar de aparelho ou limpar os dados do app.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| «Salvar miniatura» não avança | fabricante ou modelo em branco; escala fora de `1:N` | preencha os campos e confira a escala |
| Não encontro «Incompletos» | não há cadastro incompleto | o botão só aparece quando há pendência |
| O backup não abre em outro app | o pacote é um ZIP próprio do app | restaure pelo próprio app |

---

# 4. Estrutura do domínio

<!-- help
assunto: true
-->


> **Tela**: conceitual · **Acesso**: leitura · **Capturas**: `diagramas/dominio.svg`

### Finalidade

Mostrar como o aplicativo organiza o acervo: fabricante, modelo, variante, exemplar,
fotografia, série, coleção, localização, aquisição e avaliação.

### Como acessar

Este capítulo não tem tela própria; os conceitos aparecem em Catálogo, Coleções,
Localizações, Financeiro e nos formulários.

### Identificação visual

O diagrama `diagramas/dominio.svg` resume os relacionamentos.

### Entidades e relacionamentos

| Entidade | Campos que o usuário informa | Relação |
|---|---|---|
| **Fabricante** | nome, país | tem vários modelos e séries |
| **Marca** | nome | pertence a um fabricante |
| **Veículo real** | marca, modelo, ano, país | é representado por um modelo |
| **Modelo** | nome, escala, carroceria, material, país, observações | pertence a um fabricante; tem várias variantes |
| **Série** | nome, série superior, ano | pertence a um fabricante |
| **Cor** | nome, valor hexadecimal | cor principal e secundárias da variante |
| **Variante** | cor, cores secundárias, rodas, base, decoração, ano, números, edição, código do fabricante, embalagem | pertence a um modelo; tem vários exemplares |
| **Exemplar** | código interno, condição, embalagem, status, localização, observações | pertence a uma variante |
| **Fotografia** | ângulo, arquivo, principal/ordem | pertence a um exemplar |
| **Aquisição** | data, preço, frete, desconto, loja, vendedor, forma | pertence a um exemplar |
| **Avaliação** | data, valor, fonte, observações | pertence a um exemplar (histórico) |
| **Coleção / item** | nome, descrição, coleção superior; item esperado | agrupa variantes ou modelos |
| **Localização** | nome, tipo, localização superior | guarda exemplares e sublocalizações |
| **Negociação** | tipo, status, contraparte, canal, valor | pertence a um exemplar do acervo (duplicado ou único) |

### Como utilizar

1. Cadastre o fabricante e o modelo.
2. Crie a variante (cor, ano, série) junto do primeiro exemplar.
3. Acrescente exemplares quando tiver mais de uma unidade da mesma variante.
4. Organize com coleções e localizações; registre aquisição e avaliações no exemplar.

### Exemplos

`Hot Wheels` → `Nissan Skyline GT-R R34` → variante `Azul 2025` → exemplar `HW-000001`
(condição `Lacrado`, localização `Caixa 12`, aquisição R$ 24,40, avaliação R$ 45,00).

### Regras e validações

- Um modelo tem N variantes; uma variante tem N exemplares.
- Duplicidade é detectada por **variante + exemplar**, nunca pelo nome do modelo.
- Identificadores são internos e estáveis; corrigir um nome não quebra relacionamentos.
- Exclusão de entidade com dependentes é bloqueada; use arquivamento.

### Mensagens e situações especiais

- «Sem variante cadastrada»: modelo criado e variante não concluída.
- «Falta: cor principal, ano»: variante incompleta.

### Dicas

- Use séries e coleções para recortes diferentes: série é do fabricante; coleção é sua.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Dois “carros iguais” não aparecem em Duplicados | são variantes diferentes | confira cor/ano/série antes de tratar como duplicata |
| Não consigo excluir um exemplar | há vínculos (fotos, aquisição, histórico) | use **Arquivar exemplar** |

---

# 5. Painel

<!-- help
tela: dashboard
-->


> **Tela**: `dashboard` · **Arquivo**: `feature/dashboard/DashboardScreen.kt` · **Acesso**: aba **Painel** · **Capturas**: `capturas/01-painel-vazio.png`, `capturas/05b-painel-com-dados.png`

<div class="fig-row">
<figure>
<img src="capturas/01-painel-vazio.png" alt="Painel vazio">
<figcaption>Figura 5.1 — Painel vazio</figcaption>
</figure>

<figure>
<img src="capturas/05b-painel-com-dados.png" alt="Painel com dados">
<figcaption>Figura 5.2 — Painel com dados</figcaption>
</figure>
</div>

### Finalidade

Mostrar, em uma tela, o tamanho do acervo, o valor investido e estimado, as últimas entradas
e o progresso das coleções.

### Como acessar

Toque na aba **Painel** na barra inferior.

### Identificação visual

Título **Painel**. A tela tem três blocos: grade de indicadores, cartão de estimativa e listas
de últimas aquisições/cadastros. Com a coleção vazia, mostra apenas a mensagem central.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Exemplares** | indicador | grade, 1ª posição | conta exemplares com status “possuído” | número |
| **Modelos** | indicador | grade | conta modelos que têm exemplar possuído | número |
| **Variantes** | indicador | grade | conta variantes com exemplar possuído | número |
| **Fabricantes** | indicador | grade | conta fabricantes com exemplar possuído | número |
| **Séries** | indicador | grade | conta séries em uso | número |
| **Coleções** | indicador | grade | conta coleções ativas | número |
| **Variantes repetidas** | indicador | grade | conta variantes com mais de um exemplar possuído | número |
| **Na lista de desejos** | indicador | grade | conta desejos em aberto | número |
| **Investido** | indicador | grade | soma preço + frete − desconto | valor em R$ |
| **Estimado** | indicador | grade | soma da última avaliação de cada exemplar | valor em R$ |
| **Diferença** | indicador | grade | estimado − investido | valor em R$ |
| **Estimativa** | etiqueta | cartão de estimativa | identifica que o número é estimativa | — |
| **Últimas aquisições** | lista | corpo | mostra as aquisições mais recentes | modelo, fabricante, data |
| **Últimos cadastros** | lista | corpo | mostra os cadastros mais recentes | modelo, fabricante, data |
| **Progresso das coleções** | lista | corpo | mostra «N de M itens» por coleção | — |

### Como utilizar

1. Abra a aba **Painel**.
2. Leia os indicadores de cima para baixo; os financeiros ficam no fim da grade.
3. Confira no cartão de estimativa a data da avaliação mais recente e quantos exemplares
   ficaram fora por não ter avaliação.
4. Use as listas para reencontrar o que entrou por último.

### Exemplos

Com o acervo fictício do manual, que tem duas unidades do Skyline e uma única avaliação de
R$ 45,00: `6` Exemplares, `5` Modelos, `5` Variantes, `1` Fabricante, `0` Séries, `1` Coleção,
`1` Variante repetida, `1` Na lista de desejos, **Investido R$ 44,30**,
**Estimado R$ 45,00**, **Diferença R$ 0,70** — e «5 exemplar(es) sem avaliação ficam de fora
da estimativa».

Cada miniatura sem aquisição nem avaliação (como o `Dodge Charger 1970`) soma um exemplar,
modelo e variante, mas não mexe em **Investido**, **Estimado** e **Diferença**; o rodapé da
estimativa conta quantos exemplares ficaram de fora.

### Regras e validações

- Todos os indicadores consideram apenas exemplares com status **possuído**; vendidos,
  trocados e arquivados ficam de fora.
- **Modelos** conta apenas modelos que têm exemplar possuído, por isso um modelo sem variante
  não aparece.
- O estimado usa a avaliação mais recente de cada exemplar; sem avaliação, o exemplar não
  entra na soma.
- As datas do cartão e das listas aparecem no formato `dd/mm/aaaa` (`28/11/2026`); o banco
guarda a data em ISO e o aplicativo só formata na tela.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Coleção vazia» | nenhum exemplar possuído | cadastre a primeira miniatura |
| «Cadastre a primeira miniatura para ver o resumo do acervo aqui.» | idem | use **Catálogo** → **+ Mini** |
| «Não foi possível ler a coleção» | falha ao ler o banco | feche e abra o app; se persistir, verifique o banco local |
| «Nada registrado ainda.» | listas sem itens | — |
| «Nenhuma coleção ativa.» | sem coleções | crie uma em **Coleções** |

### Dicas

- Registre avaliações no detalhe do exemplar para o **Estimado** refletir o acervo.
- A **Diferença** é estimativa, não lucro realizado.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Investido menor que o esperado | aquisição sem preço contribui com zero | abra o exemplar e informe o preço |
| Modelos menor que o catálogo | modelo sem variante/exemplar não conta | complete o cadastro em **Incompletos** |

---

# 6. Catálogo

<!-- help
tela: catalog
-->


> **Tela**: `catalog` · **Arquivo**: `feature/catalog/CatalogScreen.kt` · **Acesso**: aba **Catálogo** · **Capturas**: `capturas/02-catalogo-vazio.png`, `capturas/07-catalogo-com-miniatura.png`, `capturas/02b-catalogo-com-incompleto.png`

<div class="fig-row">
<figure>
<img src="capturas/02-catalogo-vazio.png" alt="Catalogo vazio">
<figcaption>Figura 6.1 — Catalogo vazio</figcaption>
</figure>

<figure>
<img src="capturas/07-catalogo-com-miniatura.png" alt="Catalogo com miniatura">
<figcaption>Figura 6.2 — Catalogo com miniatura</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/02b-catalogo-com-incompleto.png" alt="Catalogo com incompleto">
<figcaption>Figura 6.3 — Catalogo com incompleto</figcaption>
</figure>

<figure>
<img src="capturas/07b-catalogo-com-foto.png" alt="Catalogo com dois modelos">
<figcaption>Figura 6.4 — Catálogo com dois modelos; o Skyline tem um exemplar com foto anexada,
que o cartão não exibe</figcaption>
</figure>
</div>

### Finalidade

Listar as miniaturas do acervo agrupadas por variante e dar acesso ao cadastro, à busca, às
coleções, aos duplicados e à leitura de código de barras.

### Como acessar

Toque na aba **Catálogo**. No menu de três pontos do cabeçalho, **Vitrine** abre a
apresentação em tela cheia do acervo inteiro (capítulo 40).

### Identificação visual

Título **Coleção**. No topo, uma linha de ações (Incompletos, Coleções, Duplicados, Código de
barras) e o ícone de busca. No corpo, um cartão por variante. No canto inferior direito,
o botão **+ Mini**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **(ícone de lupa)** | ícone | barra superior, à direita | abre o campo de pesquisa na própria tela | lista filtrada no Catálogo |
| **Incompletos (N)** | botão | topo, 1ª ação | abre cadastros pendentes | tela Cadastros incompletos |
| **Coleções** | botão | topo | abre as coleções | tela Coleções |
| **Duplicados** | botão | topo | abre os grupos de repetidos | tela Duplicados |
| **Código de barras** | botão | topo | abre a leitura | tela Código de barras |
| **+ Mini** | botão flutuante | canto inferior direito | inicia o cadastro | tela Nova miniatura |
| cartão da variante | item de lista | corpo | abre o modelo e destaca a variante de origem | tela do modelo |
| **Ver exemplares** | botão | cartão | abre a lista de unidades | tela Exemplares |
| «N exemplar(es)» | indicador | cartão | mostra a contagem de exemplares | — |

### Como utilizar

1. Toque em **+ Mini** para cadastrar uma miniatura nova.
2. Toque no cartão da variante para abrir a **tela do modelo**, com a variante de origem
   destacada; de lá você cadastra outro exemplar ou edita a variante.
3. Toque em **Ver exemplares** para listar, abrir ou mover as unidades existentes.
4. Use **Incompletos** quando o botão aparecer, para completar cadastros parados.
5. Use o ícone de busca para filtrar o acervo.

### Exemplos

Após o roteiro do capítulo 3, o catálogo mostra «Nissan Skyline GT-R R34» com
«Hot Wheels · 2025 · 1 exemplar». Com um modelo sem variante, aparece também
**Incompletos (1)** no topo (`02b-catalogo-com-incompleto.png`).

### Regras e validações

- O botão **Incompletos (N)** só aparece quando há pelo menos um cadastro pendente.
- O cartão agrupa por **variante**; dois exemplares da mesma variante aparecem em um único
  cartão com a contagem.
- Toque no cartão abre a **tela do modelo** (capítulo 36), não o detalhe do exemplar nem o
  cadastro de uma nova unidade. Para o detalhe, use **Ver exemplares**; para cadastrar outro
  exemplar da variante, use **+ Exemplar** na tela do modelo.
- Variante sem modelo projetado não navega: o toque no cartão é ignorado.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhuma miniatura ainda» | catálogo vazio | toque em **+ Mini** |
| «Toque em + Mini para cadastrar a primeira. Depois, toque na variante para registrar um exemplar.» | idem | siga a instrução |
| «nenhum exemplar» | variante sem unidade ativa | toque em **Ver exemplares** → **+ Exemplar** |

### Dicas

- **Ver exemplares** é o caminho para o detalhe, aquisição, avaliação e movimentação.
- Use **Coleções** para acompanhar o que falta comprar.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Toquei na variante e abriu a tela do modelo | comportamento esperado | use **+ Exemplar** para cadastrar, ou **Ver exemplares** para o detalhe |
| Não vejo “Incompletos” | não há pendências | — |
| A lista não atualiza após salvar | voltar de tela deve recarregar | se persistir, reabra o app |

---

# 7. Busca

<!-- help
assunto: true
historico: true
-->


> **Tela aposentada (spec 011, decisão de 2026-12-01).** A pesquisa passou a acontecer na
> própria tela Catálogo e a rota `catalog/search` não existe mais; filtros, ordenação e
> modos de visualização foram removidos com a tela. Esta seção fica como registro da
> versão 0.1.0 documentada acima.
>
> Para a pesquisa atual, veja [6. Catálogo](#6-catalogo): a lupa abre o campo no topo e a
> lista filtra a cada caractere.

> **Tela**: `catalog/search` · **Arquivo**: `feature/search/SearchScreen.kt` · **Acesso**: ícone de lupa no Catálogo · **Capturas**: `capturas/07-busca.png`

<div class="fig-row">
<figure>
<img src="capturas/07-busca.png" alt="Busca">
<figcaption>Figura 7.1 — Busca</figcaption>
</figure>
</div>

### Finalidade

Encontrar exemplares por texto e combinar filtros, alternando entre grade, lista, galeria e
agrupamentos.

### Como acessar

No **Catálogo**, toque no ícone de lupa («Buscar no acervo») na barra superior.

### Identificação visual

Título **Busca**, campo de texto no topo, botão **Filtros** e seletor **Ordenar por**. O
resultado aparece abaixo, com a contagem.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| campo de busca | campo | topo | procura por «Nome, série, coleção ou código» | resultados filtrados |
| **Filtros** | botão | topo | abre o painel de filtros | seções de filtro |
| **Limpar tudo** | botão | topo | remove busca e filtros | lista completa |
| **Ordenar por** | seletor | topo | escolhe a ordem | **Nome**, **Ano**, **Aquisição** ou **Valor** |
| **Grade** | opção | topo | mostra cartões | — |
| **Lista** | opção | topo | mostra linhas | — |
| **Galeria** | opção | topo | mostra fotos principais | — |
| **Coleção** | agrupamento | topo | agrupa por coleção | — |
| **Fabricante** | agrupamento | topo | agrupa por fabricante | — |
| **Série** | agrupamento | topo | agrupa por série | — |
| **Fabricante** (filtro) | filtro | painel | restringe ao fabricante | chips |
| **Modelo** | filtro | painel | restringe ao modelo | chips |
| **Série** | filtro | painel | restringe à série | chips |
| **Coleção** | filtro | painel | restringe à coleção | chips |
| **Ano** | filtro | painel | restringe ao ano | chips |
| **Cor principal** | filtro | painel | restringe à cor | chips |
| **Escala** | filtro | painel | restringe à escala | chips |
| **Condição** | filtro | painel | restringe à condição | chips |
| **Situação** | filtro | painel | restringe ao status do exemplar | chips |
| **Localização** | filtro | painel | restringe à localização | chips |
| **Faixa de preço** | filtro | painel | **Mínimo (R$)**, **Máximo (R$)** e **Aplicar faixa** | resultados na faixa |
| **Limpar filtros** | botão | painel | zera os filtros | — |
| **Fechar** | botão | painel | fecha o painel | — |

### Como utilizar

1. Digite no campo de busca; o resultado é atualizado enquanto você digita.
2. Toque em **Filtros** e marque um ou mais valores. Chips ativos aparecem no topo.
3. Ajuste a ordem em **Ordenar por** e o formato em **Grade**, **Lista** ou **Galeria**.
4. Agrupe por **Coleção**, **Fabricante** ou **Série** para recortes.
5. Toque em um resultado para abrir o **detalhe do exemplar**.

### Exemplos

Busque `Skyline` e o app lista as duas unidades do exemplo. Filtre **Condição** `Lacrado` e
**Localização** `Caixa 12` para ver apenas o que está guardado nessa caixa.

### Regras e validações

- A busca é tolerante a acentos e maiúsculas/minúsculas (índice de texto do banco).
- Os filtros são combináveis; «Nenhuma opção cadastrada.» aparece em filtro sem valores.
- «Nenhum exemplar encontrado.» com a dica de ajustar a busca ou limpar filtros.
- A **Galeria** destaca a foto principal e marca quem ainda não tem foto.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhum exemplar encontrado.» | busca/filtros sem resultado | ajuste o texto ou **Limpar filtros** |
| «Ajuste a busca ou limpe os filtros.» | idem | idem |
| «Nenhuma opção cadastrada.» | filtro sem dados | cadastre o dado ou ignore o filtro |

### Dicas

- Use **Faixa de preço** para achar o que está dentro do orçamento.
- O agrupamento por **Fabricante** ajuda em acervos com várias marcas.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Busca sem resultado com filtro ativo | filtro restritivo | **Limpar filtros** |
| Foto não aparece na galeria | exemplar sem foto principal | adicione foto no cadastro da variante |

---

# 8. Cadastro inicial

<!-- help
tela: catalog/create
elementos:
  create-manufacturer: Fabricante
  create-model: Modelo
  create-scale: Escala
-->


> **Tela**: `catalog/create` · **Arquivo**: `feature/catalog/CreateCatalogEntryScreen.kt` · **Acesso**: **+ Mini** no Catálogo · **Capturas**: `capturas/03-cadastro-inicial.png`, `capturas/04-cadastro-preenchido.png`

<div class="fig-row">
<figure>
<img src="capturas/03-cadastro-inicial.png" alt="Cadastro inicial">
<figcaption>Figura 8.1 — Cadastro inicial</figcaption>
</figure>

<figure>
<img src="capturas/04-cadastro-preenchido.png" alt="Cadastro preenchido">
<figcaption>Figura 8.2 — Cadastro preenchido</figcaption>
</figure>
</div>

### Finalidade

Criar o **modelo** e iniciar o cadastro da miniatura. Fabricante e modelo são obrigatórios;
a variante, o exemplar e as fotos vêm na tela seguinte.

### Como acessar

**Catálogo** → **+ Mini**. Se você veio da leitura de código de barras, o código lido chega
preenchido no formulário da variante.

### Identificação visual

Título **Nova miniatura**. Texto de apoio: «Só fabricante e modelo são obrigatórios…».
Três campos e o botão **Salvar miniatura**. Os campos abrem **vazios**: nada do que foi
digitado numa abertura anterior reaparece.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Fabricante** | campo de texto | corpo, 1º | informa o fabricante | cria ou reaproveita o fabricante |
| **Sugestões de fabricante** | lista | sob o campo Fabricante | fabricantes já cadastrados que combinam com o texto digitado | preenche o campo |
| **Modelo** | campo de texto | corpo, 2º | informa o modelo | cria o modelo |
| **Sugestões de modelo** | lista | sob o campo Modelo | modelos já cadastrados que combinam com o texto digitado, com a escala | preenche o campo |
| **Escala** | campo de texto | corpo, 3º | define a escala | padrão `1:64` |
| **Salvar miniatura** | botão | corpo | grava e avança | tela **Cadastrar variante** |

### Como utilizar

1. Toque em **Fabricante** e comece a digitar (`Hot`). Se a marca já existir, aparece a
   sugestão; toque nela para reaproveitar o cadastro, ou continue digitando para criar uma nova.
2. Toque em **Modelo** e digite (`Skyline`). Escolha a sugestão quando o modelo já existir.
3. Confira a **Escala** (`1:64`).
4. Toque em **Salvar miniatura**.
5. Continue na tela **Cadastrar variante** (capítulo 9).

### Exemplos

Captura `04-cadastro-preenchido.png`: fabricante `Hot Wheels`, modelo
`Nissan Skyline GT-R R34`, escala `1:64`.

### Regras e validações

- **Fabricante** e **Modelo** são obrigatórios e limitados a 120 caracteres.
- A escala deve estar no formato `1:N`, com N entre 1 e 999.
- O aplicativo reaproveita fabricante já existente pelo nome.
- A sugestão só aparece depois de tocar no campo e digitar ao menos duas letras; campo vazio
  ou com uma letra não mostra lista.
- Ao tocar numa sugestão, o campo recebe o nome e o cartão de sugestões fecha. Nomes
  equivalentes ao digitado (mesma marca ou modelo, mesmo com outra caixa ou pontuação) não
  são sugeridos, e a lista mostra no máximo 5 opções.
- Se você sair antes de concluir a variante, o modelo fica em **Incompletos**.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Não foi possível salvar: Informe o fabricante.» | fabricante em branco | preencha o campo |
| «Não foi possível salvar: Informe o modelo.» | modelo em branco | preencha o campo |
| «Não foi possível salvar: Escala deve estar no formato 1:N, como 1:64.» | escala inválida | corrija para `1:64` |

### Dicas

- Use o nome comercial completo do modelo; a cor e o ano ficam na variante.
- Deixe a escala `1:64` para a maioria dos Hot Wheels.
- Prefira escolher a sugestão em vez de redigitar o nome: isso evita fabricantes e modelos
  repetidos com grafias diferentes.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Não avança | campo obrigatório vazio | preencha fabricante e modelo |
| Escala recusada | formato diferente de `1:N` | use `1:64` |

---

# 9. Formulário de variante e primeiro exemplar

<!-- help
tela: catalog/variant/{modelId}
elementos:
  variant-form-color: Cor principal
  variant-form-year: Ano
  variant-form-series: Série / Coleção
  exemplar-form-condition: Condição do exemplar
-->


> **Tela**: `catalog/variant/{modelId}` · **Arquivo**: `feature/catalog/VariantFormScreen.kt` · **Acesso**: após **Salvar miniatura**; item de **Incompletos** · **Capturas**: `capturas/05-formulario-variante-vazio.png`, `capturas/06-formulario-variante-preenchido.png`

<div class="fig-row">
<figure>
<img src="capturas/05-formulario-variante-vazio.png" alt="Formulario variante vazio">
<figcaption>Figura 9.1 — Formulario variante vazio</figcaption>
</figure>

<figure>
<img src="capturas/06-formulario-variante-preenchido.png" alt="Formulario variante preenchido">
<figcaption>Figura 9.2 — Formulario variante preenchido</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/06b-seletor-de-fotos.png" alt="Seletor de fotos do Android">
<figcaption>Figura 9.3 — Seletor de fotos aberto por Galeria</figcaption>
</figure>

<figure>
<img src="capturas/06c-variante-com-foto.png" alt="Variante com foto ainda nao salva">
<figcaption>Figura 9.4 — Foto escolhida, marcada como «Ainda não salva» até gravar</figcaption>
</figure>
</div>

### Finalidade

Cadastrar a **variante** (cor, ano, rodas, base, decoração, série, código do fabricante) e o
**primeiro exemplar** (condição), anexando fotos a essa unidade física.

### Como acessar

Fluxo normal: **Catálogo** → **+ Mini** → **Salvar miniatura**.
Fluxo de correção: **Incompletos** → toque no modelo sem variante.

### Identificação visual

Título **Cadastrar variante** e o aviso de que variante e primeiro exemplar são criados juntos.
Formulário rolável, com a seção **Fotografias** ao final e o botão **Salvar variante e exemplar**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Cor principal** | campo | 1ª linha, à esquerda | cor que identifica a variante | nome exibido da variante |
| **Ano** | campo numérico | 1ª linha, à direita | ano de lançamento | — |
| **Cores secundárias** | campo | corpo | cores separadas por vírgula | — |
| **Tipo de rodas (ex: 5SP, Real Riders)** | campo | corpo | tipo de roda | — |
| **Tipo de base (Metal ou Plástico)** | campo | corpo | material da base | — |
| **Decoração / Grafismo** | campo | corpo | decoração | — |
| **Série / Coleção** | campo | corpo | série do fabricante | — |
| **Código do fabricante** | campo | corpo | código da embalagem | vindo da leitura de código de barras, quando houver |
| **Condição do exemplar** | chips | corpo | **Lacrado**, **Solto**, **Danificado**, **Restaurado**, **Incompleto** | condição do exemplar |
| **Fotografias** | grade | corpo | fotos do exemplar | — |
| **Frente / Traseira / Lateral esquerda / Lateral direita** | botões de ângulo | seção de fotos | escolhem o ângulo | foto vinculada ao ângulo |
| **Galeria** | botão | seção de fotos | abre o seletor de imagens | foto adicionada |
| **Câmera** | botão | seção de fotos | abre a câmera | foto adicionada |
| **Salvar variante e exemplar** | botão | fim do formulário | grava variante + exemplar + fotos | volta à tela anterior |

### Como utilizar

1. Preencha **Cor principal** e **Ano**.
2. Opcionalmente, informe cores secundárias, rodas, base, decoração, série e código.
3. Escolha a **Condição do exemplar**.
4. Se quiser fotos, toque em **Galeria** ou **Câmera** e escolha o ângulo.
5. Role até o fim e toque em **Salvar variante e exemplar**.

### Exemplos

Cor principal `Azul`, ano `2025`, condição `Lacrado`; o catálogo passa a mostrar
«Hot Wheels · 2025 · 1 exemplar».

### Regras e validações

- O primeiro exemplar é criado junto; não existe variante sem unidade neste fluxo.
- A cor e o ano compõem o nome exibido da variante; deixá-los em branco gera cadastro
  incompleto.
- O código lido por leitura de código de barras é reaproveitado como **Código do fabricante**.
- A recusa de permissão de câmera não impede usar a galeria.
- Cada foto é vinculada ao exemplar criado e pode ser marcada como principal.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Permissão de câmera recusada…» | permissão negada | use **Galeria** |
| «Remover esta foto?» | ao remover uma foto | confirme em **Remover** |
| «A foto sai deste formulário e o exemplar continua como está…» | diálogo de remoção | — |

### Dicas

- Use ângulos diferentes para documentar a embalagem e a base.
- Cadastre o código do fabricante para facilitar a busca futura.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Botão de salvar fora da tela | formulário rolável | role até o fim |
| Câmera não abre | permissão negada ou sem câmera | use **Galeria** |
| Variante “desapareceu” | cadastro ficou incompleto | abra **Incompletos** |

---

# 10. Incompletos

<!-- help
tela: catalog/incomplete
-->


> **Tela**: `catalog/incomplete` · **Arquivo**: `feature/catalog/IncompleteEntriesScreen.kt` · **Acesso**: **Incompletos (N)** no Catálogo · **Capturas**: `capturas/10b-incompletos-com-item.png`

<div class="fig-row">
<figure>
<img src="capturas/10b-incompletos-com-item.png" alt="Incompletos com item">
<figcaption>Figura 10.1 — Incompletos com item</figcaption>
</figure>

<figure>
<img src="capturas/10c-incompletos-com-variante.png" alt="Incompletos com modelo e variante">
<figcaption>Figura 10.2 — Incompletos com um modelo sem variante e uma variante sem cor/ano</figcaption>
</figure>
</div>

### Finalidade

Listar modelos e variantes que ficaram sem dados obrigatórios e oferecer o atalho de correção.

### Como acessar

No **Catálogo**, toque em **Incompletos (N)**. O botão só aparece quando há pendências.

### Identificação visual

Título **Cadastros incompletos**. Cada item mostra nome do modelo, fabricante e escala, o selo
**Incompleto**, a lista do que falta e o botão de edição.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Incompleto** | selo | item | indica pendência | — |
| «Sem variante cadastrada» | texto | item | modelo sem variante | — |
| «Falta: cor principal, ano» | texto | item | campos pendentes | — |
| **Editar modelo** | botão | item | abre o modelo | tela Modelo e veículo real |
| **Editar variante** | botão | item | abre a variante | tela Editar variante |
| item do modelo | área tocável | item | abre a variante para completar | tela Cadastrar variante |

### Como utilizar

1. Abra **Incompletos**.
2. Para modelo sem variante, toque no item ou em **Editar modelo**.
3. Para variante com campos faltando, toque em **Editar variante**.
4. Complete os dados e salve; a mensagem de confirmação aparece na lista.

### Exemplos

`Modelo Incompleto` · `Hot Wheels · 1:64` · **Incompleto** · «Sem variante cadastrada» ·
**Editar modelo**.

### Regras e validações

- Campos considerados: cor principal e ano da variante; existência de variante.
- Concluir um cadastro remove o item da lista; a mensagem «Modelo atualizado.» ou
  «Variante atualizada.» aparece ao voltar.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhum cadastro incompleto. Todo modelo cadastrado já tem variante.» | lista vazia | — |
| «Modelo atualizado.» / «Variante atualizada.» | após salvar | — |

### Dicas

- Use esta tela como fila de pendências depois de uma sessão de cadastro.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| O item continua na lista | falta outro campo | leia «Falta: …» |
| Não há botão **Editar variante** | o modelo ainda não tem variante | conclua a variante |

---

# 11. Edição de modelo

<!-- help
tela: catalog/model/{modelId}
elementos:
  model-form-name: Nome do modelo
  model-form-scale: Escala
  model-form-body: Tipo de carroceria
  model-form-material: Material
  model-form-country: País de fabricação
  model-form-notes: Observações
  model-form-real-vehicle: Veículo real
-->


> **Tela**: `catalog/model/{modelId}` · **Arquivo**: `feature/catalog/ModelFormScreen.kt` · **Acesso**: **Editar modelo** em Incompletos · **Capturas**: `capturas/11-edicao-modelo.png`

<div class="fig-row">
<figure>
<img src="capturas/11-edicao-modelo.png" alt="Edicao modelo">
<figcaption>Figura 11.1 — Edicao modelo</figcaption>
</figure>
</div>

### Finalidade

Corrigir os dados do modelo e, opcionalmente, cadastrar o veículo real que ele representa.

### Como acessar

Duas portas, a mesma tela:

- **Catálogo** → **Ver exemplares** no cartão da variante → **Editar modelo** (vale para
  qualquer modelo, completo ou não).
- **Incompletos** → **Editar modelo** (só para cadastros com campo faltando).

### Identificação visual

Título **Modelo e veículo real**, barra com **Voltar**, campos do modelo, seção
**Veículo real** e botão **Salvar**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Voltar** | botão | barra superior | descarta e volta | lista de incompletos |
| **Nome do modelo** | campo | corpo, 1º | corrige o nome | — |
| **Escala** | campo | corpo | corrige a escala | — |
| **Tipo de carroceria** | campo | corpo | carroceria | — |
| **Material** | campo | corpo | material | — |
| **País de fabricação** | campo | corpo | país | — |
| **Observações** | campo | corpo | notas | — |
| **Veículo real** | seletor | corpo | **Nenhum** ou veículo existente | vínculo |
| **Novo veículo real** | seção | corpo | **Marca**, **Modelo do veículo**, **Ano**, **País** | cria e vincula |
| **Salvar** | botão | fim | grava | volta com «Modelo atualizado.» |

### Como utilizar

1. Abra o modelo por **Ver exemplares** → **Editar modelo** (ou, se estiver incompleto,
   por **Incompletos**).
2. Corrija nome, escala e demais campos.
3. Para vincular o carro real, preencha **Marca** e **Modelo do veículo** em
   **Novo veículo real**.
4. Toque em **Salvar**.

### Exemplos

Modelo `Nissan Skyline GT-R R34`, veículo real marca `Nissan`, modelo `Skyline GT-R R34`,
ano `1999`.

### Regras e validações

- Nome obrigatório e com até 120 caracteres; escala `1:N`.
- Já existe modelo com o mesmo nome e escala? «Já existe um modelo com esse nome e escala.»
- Ano do veículo real validado («Ano do veículo real inválido.»).

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Informe o nome do modelo.» | nome vazio | preencha |
| «Escala deve estar no formato 1:N.» | escala inválida | corrija |
| «Já existe um modelo com esse nome e escala.» | duplicidade | altere o nome ou a escala |
| «Não foi possível salvar. Tente de novo.» | falha de gravação | tente novamente |

### Dicas

- Corrija o modelo, não a variante, quando o erro for no nome do carro.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Salvar não conclui | validação pendente | confira as mensagens |
| Veículo real não aparece na lista | ainda não cadastrado | use **Novo veículo real** |

---

# 12. Edição de variante

<!-- help
tela: catalog/variant/{variantId}/edit
elementos:
  variant-edit-color: Cor principal
  variant-edit-year: Ano
-->


> **Tela**: `catalog/variant/{variantId}/edit` · **Arquivo**: `feature/catalog/VariantFormScreen.kt` (`VariantEditScreen`) · **Acesso**: **Editar variante** em Incompletos · **Capturas**: `capturas/12-edicao-variante.png`

<div class="fig-row">
<figure>
<img src="capturas/12-edicao-variante.png" alt="Editar variante">
<figcaption>Figura 12.1 — Editar variante de um item de Incompletos</figcaption>
</figure>
</div>

### Finalidade

Completar ou corrigir a variante (cor principal e ano) sem criar uma nova unidade física.
A tela também reúne as ações **Arquivar variante**, **Unir com outra variante** e
**Separar exemplares**.

### Como acessar

**Incompletos** → **Editar variante**. O botão só existe para variante já criada.

### Identificação visual

Título **Editar variante**, aviso «Complete a cor principal e o ano…», os mesmos campos do
cadastro (sem a seção do exemplar), o botão **Salvar alterações** e a seção **Ações da variante**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Cor principal** | campo | corpo | corrige a cor | — |
| **Ano** | campo | corpo | corrige o ano | — |
| **Cores secundárias** a **Código do fabricante** | campos | corpo | demais atributos da variante | — |
| **Salvar alterações** | botão | fim | grava sem criar exemplar | volta com «Variante atualizada.» |
| **Arquivar variante** | ação | seção de ações | tira a variante das listas | exemplares e histórico preservados |
| **Unir com outra variante** | ação | seção de ações | move exemplares para outra variante | variante atual arquivada |
| **Separar exemplares** | ação | seção de ações | cria outra variante com os selecionados | histórico acompanha cada exemplar |

### Como utilizar

1. Abra a variante em **Incompletos**.
2. Preencha **Cor principal** e **Ano**.
3. Toque em **Salvar alterações**.
4. Para corrigir duplicidade de cadastro, use **Unir com outra variante** e escolha o destino.
5. Para dividir um grupo, use **Separar exemplares**, marque as unidades e confirme.

### Exemplos

Variante cadastrada sem ano: preencha `2025` e salve; o item sai dos incompletos.

### Regras e validações

- A edição **não** cria exemplar.
- Arquivar não apaga: exemplares, fotos, aquisições e histórico continuam guardados.
- Unir move os exemplares e arquiva a variante de origem.
- Separar cria uma nova variante e leva aquisição, avaliações, fotos e movimentações de cada
  exemplar selecionado.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Arquivar esta variante?» | ação de arquivar | confirme em **Arquivar** |
| «Não há outra variante ativa deste modelo para receber a união.» | unir sem destino | cadastre outra variante |
| «Esta variante não tem exemplares ativos para separar.» | separar sem unidades | — |

### Dicas

- Prefira **Unir** a excluir quando descobrir que duas variantes são a mesma.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| A tela não abre pelo catálogo | o acesso existe só em **Incompletos** | abra por **Incompletos**, quando a variante estiver sem cor principal ou sem ano |
| O item continua em Incompletos | cor principal ou ano ainda vazios | preencha os dois campos e salve |

---

# 13. Adicionar exemplar

<!-- help
tela: exemplar/add/{variantId}
elementos:
  exemplar-add-condition: Condição
  exemplar-add-location: Localização
  exemplar-add-price: Preço pago (R$)
  exemplar-add-shipping: Frete (R$)
  exemplar-add-discount: Desconto (R$)
  exemplar-add-purchase-date: Data da compra
  exemplar-add-store: Loja
  exemplar-add-notes: Observações
-->


> **Tela**: `exemplar/add/{variantId}` · **Arquivo**: `feature/catalog/AddExemplarScreen.kt` · **Acesso**: toque na variante no Catálogo; **+ Exemplar** na lista · **Capturas**: `capturas/13-adicionar-exemplar.png`

<div class="fig-row">
<figure>
<img src="capturas/13-adicionar-exemplar.png" alt="Adicionar exemplar">
<figcaption>Figura 13.1 — Adicionar exemplar</figcaption>
</figure>
</div>

### Finalidade

Registrar uma nova unidade física de uma variante que já existe, com condição, localização e
aquisição.

### Como acessar

- **Catálogo** → toque no cartão da variante.
- **Exemplares** → **+ Exemplar**.

### Identificação visual

Título **Novo exemplar**, aviso «Esta variante já tem N exemplar(es).», condição,
localização, dados de compra e o botão **Salvar exemplar**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Condição** | chips | corpo | **Lacrado**, **Solto**, **Danificado**, **Restaurado**, **Incompleto** | condição da unidade |
| **Localização** | seletor | corpo | escolhe onde está | vínculo com localização |
| **Preço pago (R$)** | campo | corpo | valor da compra | — |
| **Frete (R$)** | campo | corpo | frete | — |
| **Desconto (R$)** | campo | corpo | desconto | — |
| **Data da compra** | campo de data | corpo | data da aquisição | — |
| **Loja** | campo | corpo | onde comprou | — |
| **Observações** | campo | corpo | notas | — |
| **Salvar exemplar** | botão | fim | grava a unidade | volta à tela anterior |

### Como utilizar

1. Abra a variante e toque em **+ Exemplar** (ou no cartão).
2. Escolha a **Condição**.
3. Selecione a **Localização** (ou deixe «Sem localização»).
4. Preencha preço, frete, desconto, data e loja, se quiser registrar a compra.
5. Toque em **Salvar exemplar**.

### Exemplos

Segunda unidade do Skyline: condição `Lacrado` e preço `19,90`. Em
`13-adicionar-exemplar.png` nenhuma localização estava cadastrada ainda, por isso o seletor
mostra «Sem localização» e o aviso «Nenhuma localização cadastrada ainda.».
O catálogo passa a mostrar «2 exemplares».

### Regras e validações

- O código interno é gerado automaticamente e é único (`HW-000001`, `HW-000002`…).
- O aviso «Esta variante já tem N exemplar(es).» é informativo, não bloqueia.
- Sem localização cadastrada, o seletor mostra «Nenhuma localização cadastrada ainda.» e a
  unidade fica «Sem localização».
- **Preço pago**, **Frete** e **Desconto** abrem teclado numérico com separador decimal, então
  dá para digitar `19,90` sem trocar de teclado.
- Data da compra inválida impede salvar.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Abra esta tela a partir de uma variante para vincular o exemplar.» | rota sem variante | volte e abra pela variante |
| «Nenhuma localização cadastrada ainda.» | sem localizações | crie em **Ajustes → Localizações** |

### Dicas

- Cadastre a localização antes; depois basta selecioná-la.
- Você pode registrar a aquisição agora ou depois, no detalhe.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Não salva | data inválida | use `dd/mm/aaaa` |
| Localização não aparece | nenhuma cadastrada | crie em Localizações |

---

# 14. Lista de exemplares

<!-- help
tela: catalog/variant/{variantId}/exemplars
-->


> **Tela**: `catalog/variant/{variantId}/exemplars` · **Arquivo**: `feature/catalog/ExemplarListScreen.kt` · **Acesso**: **Ver exemplares** no Catálogo · **Capturas**: `capturas/14-lista-exemplares.png`, `capturas/14c-lista-dois-exemplares.png`

<div class="fig-row">
<figure>
<img src="capturas/14-lista-exemplares.png" alt="Lista exemplares">
<figcaption>Figura 14.1 — Lista exemplares</figcaption>
</figure>

<figure>
<img src="capturas/14b-lista-dois-exemplares.png" alt="Lista com dois exemplares">
<figcaption>Figura 14.2 — Lista com dois exemplares</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/14c-lista-dois-exemplares.png" alt="Lista com dois exemplares, detalhe">
<figcaption>Figura 14.3 — Lista com dois exemplares, detalhe</figcaption>
</figure>
</div>

### Finalidade

Listar as unidades físicas de uma variante e abrir o detalhe de cada uma.

### Como acessar

**Catálogo** → **Ver exemplares** no cartão da variante.

### Identificação visual

Título **Exemplares**, com o modelo e o ano da variante logo abaixo (por exemplo
`'16 Lamborghini Centenario Roadster · 2026`) e **Editar modelo** à direita do título. Cada
linha mostra código interno, condição e localização. No canto inferior direito, **+ Exemplar**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| linha do exemplar | item | corpo | abre o detalhe | tela do exemplar |
| código interno | texto | linha | identifica a unidade | — |
| «Lacrado · Sem localização» | texto | linha | condição e localização | — |
| **+ Exemplar** | botão | canto inferior direito | adiciona unidade | tela Novo exemplar |
| **Editar modelo** | botão | ao lado do título | abre o modelo dono da variante | tela Modelo e veículo real |

### Como utilizar

1. Abra **Ver exemplares**.
2. Toque em uma unidade para editar condição, aquisição, avaliações e localização.
3. Use **+ Exemplar** para registrar outra unidade da mesma variante.

### Exemplos

`HW-000001 · Lacrado · Caixa 12` e `HW-000004 · Lacrado · Sem localização`. Em `14b` o
segundo exemplar apareceu antes de ser movido; em `14c` o primeiro já está na `Caixa 12`.

### Regras e validações

- A lista mostra apenas exemplares **ativos**; arquivados não aparecem.
- A ordem segue o cadastro.
- **Editar modelo** abre o modelo dono da variante e volta com «Modelo atualizado.»

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhum exemplar ativo» | todas as unidades arquivadas | restaure/arquive corretamente |
| «Toque em + Exemplar para registrar a primeira unidade desta variante.» | lista vazia | cadastre a unidade |

### Dicas

- O código interno é a forma mais segura de diferenciar unidades iguais.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Unidade não aparece | foi arquivada | consulte o histórico pelo detalhe |

---

# 15. Detalhe do exemplar

<!-- help
tela: exemplar/{exemplarId}
cobre: exemplar/{exemplarId}/edit
-->


> **Tela**: `exemplar/{exemplarId}` · **Arquivo**: `feature/catalog/ExemplarDetailScreen.kt` · **Acesso**: lista de exemplares · **Capturas**: `capturas/15-detalhe-exemplar.png` a `capturas/15e-detalhe-exemplar-movido.png`

> Quando o exemplar está possuído e disponível para venda ou troca, a ficha mostra **Gerar anúncio**; veja o capítulo 41 (Anúncios). Exemplar com anúncio salvo não pode ser excluído.

<div class="fig-row">
<figure>
<img src="capturas/15-detalhe-exemplar.png" alt="Detalhe do exemplar">
<figcaption>Figura 15.1 — Detalhe do exemplar</figcaption>
</figure>

<figure>
<img src="capturas/15b-detalhe-exemplar-aquisicao.png" alt="Aquisição registrada">
<figcaption>Figura 15.2 — Aquisição registrada</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/15c-detalhe-exemplar-avaliacao.png" alt="Avaliação registrada">
<figcaption>Figura 15.3 — Avaliação registrada</figcaption>
</figure>

<figure>
<img src="capturas/15d-detalhe-exemplar-movimentacao.png" alt="Movimentação em andamento">
<figcaption>Figura 15.4 — Movimentação em andamento</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/15e-detalhe-exemplar-movido.png" alt="Exemplar movido de localização">
<figcaption>Figura 15.5 — Exemplar movido de localização</figcaption>
</figure>

<figure>
<img src="capturas/15f-exemplar-com-foto.png" alt="Detalhe de exemplar com foto no cadastro">
<figcaption>Figura 15.6 — Detalhe de um exemplar criado com foto: a imagem não aparece nesta tela</figcaption>
</figure>
</div>

### Finalidade

Concentrar tudo sobre uma unidade física: condição e embalagem, aquisição, avaliações,
localização, movimentação, arquivamento e exclusão.

### Como acessar

**Catálogo** → **Ver exemplares** → toque no código interno.

### Identificação visual

Título com o código interno (`HW-000001`), datas de cadastro/alteração, chips de condição,
embalagem, seção **Aquisição**, **Avaliações**, **Localização atual**, **Histórico de
movimentação** e as ações de arquivar/excluir.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Condição** | chips | corpo | altera a condição | salva com **Salvar alterações** |
| **Embalagem** | chips | corpo | **Lacrada**, **Aberta**, **Danificada**, **Sem embalagem**, **Não informada** | idem |
| **Observações** | campo | corpo | notas da unidade | idem |
| **Salvar alterações** | botão | corpo | grava condição/embalagem/notas | confirmação |
| **Preço pago (R$)**, **Frete (R$)**, **Desconto (R$)** | campos | Aquisição | dados da compra | — |
| **Data da compra**, **Loja**, **Vendedor**, **Forma de aquisição** | campos | Aquisição | dados da compra | — |
| **Salvar aquisição** | botão | Aquisição | grava a aquisição | «Custo total: R$ …» |
| **Valor estimado (R$)** | campo | Avaliações | valor da estimativa | — |
| **Data da avaliação** | campo | Avaliações | data | — |
| **Fonte (ex: colecionador, loja)** | campo | Avaliações | origem da estimativa | — |
| **Observações da avaliação** | campo | Avaliações | notas | — |
| **Registrar avaliação** | botão | Avaliações | acrescenta avaliação | «Valor estimado atual: R$ …» |
| **Localização atual** | indicador | corpo | mostra onde está | — |
| **Mover para** | seletor | corpo | escolhe o destino | — |
| **Observação da movimentação (opcional)** | campo | corpo | nota da mudança | — |
| **Mover** | botão | corpo | registra a movimentação | entrada no histórico |
| **Disponibilidade** | botão | seção **Negociação** | define se a unidade está para venda, troca, ambas ou indisponível | estado mostrado na ficha e nas listas |
| **Negociar** | botão | seção **Negociação** | abre a negociação desta unidade | tela **Negociação** (capítulo 22) |
| **Compartilhar** | ação | barra superior | gera a ficha do exemplar em PDF ou imagem | folha de confirmação e seletor do Android |
| **Arquivar exemplar** | ação | fim | tira do acervo sem apagar | badge «Arquivado — fora do acervo» |
| **Excluir definitivamente** | ação | fim | exclui se não houver vínculos | mensagem de bloqueio quando há vínculos |

### Compartilhar a ficha

Toque em **Compartilhar** na barra superior para gerar uma ficha somente leitura do
exemplar. A folha de confirmação mostra o que entra sempre e os campos opcionais que
existem no exemplar.

- **Sempre incluído**: fabricante, modelo, variante e ano, série, número na série,
  número na coleção, código interno, condição, embalagem, situação (quando vendido,
  trocado, arquivado ou em negociação), fotos e QR de identificação.
- **Campos opcionais**: **Localização**, **Notas**, **Data de aquisição**, **Valor de
  compra** e **Valor estimado**. Todos começam desmarcados em toda abertura; só entram
  no arquivo, no nome e nos metadados se você marcar. O padrão seguro não inclui valores
  financeiros, localização, notas nem data de aquisição.
- **Formatos**: **PDF** (padrão, com todas as fotos, paginado) ou **Imagem** (PNG com a
  foto principal em uma página). O QR usa o mesmo identificador das etiquetas e funciona
  sem internet.
- **Sem fotos**: a folha avisa que a ficha será gerada sem fotos e permite continuar.
- O arquivo é temporário, fica fora da galeria e é apagado ao fechar ou cancelar. Nada
  no acervo é alterado por compartilhar.

### Como utilizar

1. Abra a unidade.
2. Ajuste condição e embalagem e toque em **Salvar alterações**.
3. Em **Aquisição**, informe preço, frete, desconto, data, loja, vendedor e forma; toque em
   **Salvar aquisição**. O app exibe o custo total.
4. Em **Avaliações**, informe valor, data, fonte e observações; toque em **Registrar avaliação**.
5. Em **Localização atual**, escolha o destino em **Mover para** e toque em **Mover**.
6. Em **Negociação**, use **Disponibilidade** para marcar venda/troca e **Negociar** para
   abrir a negociação (capítulo 22) — funciona mesmo quando esta é a única unidade da variante.
7. Para compartilhar, toque em **Compartilhar**, confira o que entra na ficha, escolha
   **PDF** ou **Imagem** e toque em **Gerar e compartilhar**. O seletor do Android abre
   com o arquivo.
8. Se precisar retirar do acervo, use **Arquivar exemplar**.

### Exemplos

Aquisição `19,90 + 4,50` → «Custo total: R$ 24,40»; avaliação `45,00` em `22/11/2026`,
fonte `colecionador` → «Valor estimado atual: R$ 45,00»; movimentação
`Sem localização → Caixa 12`.

### Regras e validações

- Avaliações são **histórico**: cada registro é acrescentado; o valor atual é o mais recente.
- A estimativa é do colecionador, não preço de mercado — o app declara isso na tela.
- Exclusão é bloqueada quando há vínculos: «Exclusão bloqueada: este exemplar tem vínculos.»
- Compartilhar a ficha é **somente leitura**: não altera exemplares, fotos, valores, locais
  nem negociações. O campo opcional desligado não entra no arquivo, no nome nem nos
  metadados.
- Arquivar preserva fotos, aquisição, avaliações e histórico.
- A aquisição sem valor é registrada, mas não entra no investido.
- **Preço pago**, **Frete** e **Desconto** abrem teclado numérico com separador decimal.
- O detalhe **não** exibe as fotos anexadas no cadastro: elas ficam vinculadas ao exemplar,
  entram no backup e são contadas nele, mas não têm galeria nesta tela (Figura 15.6).
- A seção **Negociação** mostra **Disponibilidade** e **Negociar** para qualquer unidade
  possuída, inclusive a única da variante (Figura 22.2); nada aqui exige duplicata.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Exemplar não encontrado. Ele pode ter sido arquivado.» | rota inválida | volte à lista |
| «Nenhuma aquisição registrada.» | sem aquisição | preencha a seção |
| «Aquisição registrada sem valor informado.» | preço em branco | informe o preço |
| «Nenhuma avaliação registrada.» | sem estimativa | registre uma |
| «Nenhuma movimentação registrada.» | sem mudança de local | use **Mover** |
| «Não foi possível carregar a ficha deste exemplar.» | falha ao ler o exemplar | toque em **Tentar de novo** |
| «Não foi possível gerar a ficha. Tente de novo.» | falha ao gravar o arquivo | toque em **Tentar de novo** |

### Dicas

- Registre data e fonte da avaliação; isso permite recalcular o estimado depois.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Não consigo excluir | existem vínculos | use **Arquivar exemplar** |
| Custo total não aparece | falta preço | informe **Preço pago (R$)** |

---

# 16. Coleções

<!-- help
tela: catalog/collections
-->


> **Tela**: `catalog/collections` · **Arquivo**: `feature/organization/CollectionsScreen.kt` · **Acesso**: **Coleções** no Catálogo · **Capturas**: `capturas/16-colecoes-vazio.png`, `capturas/16b-colecoes-com-uma.png`

<div class="fig-row">
<figure>
<img src="capturas/16-colecoes-vazio.png" alt="Colecoes vazio">
<figcaption>Figura 16.1 — Colecoes vazio</figcaption>
</figure>

<figure>
<img src="capturas/16b-colecoes-com-uma.png" alt="Colecoes com uma">
<figcaption>Figura 16.2 — Colecoes com uma</figcaption>
</figure>
</div>

### Finalidade

Acompanhar o que já existe e o que falta em cada coleção planejada, com percentual e unidades.

### Como acessar

**Catálogo** → **Coleções**.

### Identificação visual

Título **Coleções**, ação **Séries** no topo, lista de coleções com percentual e
«N de M unidades possuídas», **+ Coleção** no canto inferior direito e **Voltar**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Séries** | botão | barra superior | abre as séries do fabricante | tela Séries |
| **Voltar** | botão | barra superior | retorna ao catálogo | — |
| **+ Coleção** | botão | canto inferior direito | cria coleção | tela Nova coleção |
| item da coleção | área tocável | corpo | abre o detalhe | tela da coleção |
| **%** | indicador | item | progresso em unidades | — |
| «N de M unidades possuídas» | texto | item | atendido/esperado | — |
| «Sem itens ainda» | texto | item | coleção vazia | — |

### Como utilizar

1. Toque em **+ Coleção**, dê um nome e salve.
2. Abra a coleção e adicione itens (**+ Item**).
3. Acompanhe o percentual na lista.

### Exemplos

`Skyline 2025` · `100%` · `1 de 1 unidades`.

### Regras e validações

- O percentual considera **unidades** esperadas, não o número de linhas.
- Item marcado como não colecionável não conta como unidade esperada.
- Coleções arquivadas não aparecem na lista.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhuma coleção ainda» | lista vazia | toque em **+ Coleção** |
| «Crie uma coleção para acompanhar o que já tem e o que falta comprar.» | idem | idem |
| «Carregando coleções…» | leitura | aguarde |

### Dicas

- Use uma coleção por tema (série, ano, edição) para ver o que falta.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Percentual não sobe | item não vinculado a variante possuída | confira o item na coleção |

---

# 17. Detalhe de coleção

<!-- help
tela: collections/{collectionId}
-->


> **Tela**: `collections/{collectionId}` · **Arquivo**: `feature/organization/CollectionDetailScreen.kt` · **Acesso**: item da lista de coleções · **Capturas**: `capturas/17-detalhe-colecao-vazio.png`, `capturas/17b-adicionar-item-colecao.png`, `capturas/17c-detalhe-colecao-com-item.png`

<div class="fig-row">
<figure>
<img src="capturas/17-detalhe-colecao-vazio.png" alt="Detalhe colecao vazio">
<figcaption>Figura 17.1 — Detalhe colecao vazio</figcaption>
</figure>

<figure>
<img src="capturas/17b-adicionar-item-colecao.png" alt="Adicionar item colecao">
<figcaption>Figura 17.2 — Adicionar item colecao</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/17c-detalhe-colecao-com-item.png" alt="Detalhe colecao com item">
<figcaption>Figura 17.3 — Detalhe colecao com item</figcaption>
</figure>
</div>

### Finalidade

Mostrar o progresso da coleção, o que falta e os itens, permitindo editar, arquivar e
adicionar/remover itens.

### Como acessar

**Catálogo** → **Coleções** → toque na coleção.

### Identificação visual

Título com o nome da coleção, percentual à direita, **Voltar**, **Vitrine**, **Editar**,
**Arquivar**, «N de M unidades possuídas», «N de M itens faltando», seção **Faltando** e
**Itens da coleção**, **+ Item** no canto inferior.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Voltar** | botão | topo | retorna | lista de coleções |
| **Vitrine** | botão | topo | abre os exemplares possuídos com foto da coleção em tela cheia | tela Vitrine |
| **Editar** | botão | topo | abre o formulário | tela Editar coleção |
| **Arquivar** | botão | topo | arquiva a coleção | sai da lista e das contagens |
| **+ Item** | botão | canto inferior direito | abre o seletor de itens | folha «Adicionar item» |
| **Variante** / **Modelo** | opções | folha | tipo do item | busca correspondente |
| **Buscar…** | campo | folha | procura variante/modelo | lista |
| **Fechar** | botão | folha | fecha sem adicionar | — |
| **No progresso** / **Ignorado** | status | item | indica se o item entra no cálculo do progresso | — |
| **⋮** | menu | canto superior direito do item | abre o menu de ações do item | menu com alternância e **Remover** |
| **Tirar do progresso** / **Incluir no progresso** | opção do menu ⋮ | item | tira o item do progresso ou o inclui de volta | status **Ignorado** / **No progresso**; recálculo |
| **Remover** | opção do menu ⋮ | item | pede confirmação para remover o item | diálogo; se confirmar, recálculo |

### Como utilizar

1. Abra a coleção.
2. Toque em **+ Item**, escolha **Variante** ou **Modelo**, busque e toque no item.
3. Ajuste itens no menu **⋮** com **Tirar do progresso**/**Incluir no progresso** ou **Remover**, se necessário.
4. Use **Editar** para nome/descrição e **Arquivar** para tirar a coleção das listas.
5. Toque em **Vitrine** para apresentar os exemplares possuídos com foto da coleção em
tela cheia (capítulo 40).

### Exemplos

Coleção `Skyline 2025` com um item: `100%`, `1 de 1 unidades`, «Nada faltando: todos os itens
estão na estante.».

### Regras e validações

- Item não colecionável conta 0 unidades esperadas e 0 atendidas.
- O item só conta como atendido se existir exemplar possuído da variante (ou de alguma
  variante do modelo).
- Arquivar não apaga itens nem variantes.
- Remover tira o item só desta coleção: os exemplares continuam no acervo.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Coleção não encontrada. Ela pode ter sido arquivada.» | rota inválida | volte à lista |
| «Nada faltando: todos os itens estão na estante.» | tudo atendido | — |
| «Nenhum item ainda. Toque em + Item…» | coleção vazia | adicione item |
| «Item adicionado à coleção.» | após adicionar | — |
| «Arquivar coleção?» | ação de arquivar | confirme |
| «Remover este item da coleção?» | ação de remover | confirme em **Remover** |

### Dicas

- Use **Modelo** como item quando quiser “qualquer variante deste modelo”.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Item aparece faltando | nenhum exemplar possuído | cadastre a unidade |
| Percentual > 100% | não ocorre: o cálculo limita ao esperado | — |

---

# 18. Formulário de coleção

<!-- help
tela: collections/form
-->


> **Tela**: `collections/form` · **Arquivo**: `feature/organization/CollectionFormScreen.kt` · **Acesso**: **+ Coleção**; **Editar** no detalhe · **Capturas**: `capturas/18-formulario-colecao.png`

<div class="fig-row">
<figure>
<img src="capturas/18-formulario-colecao.png" alt="Formulario colecao">
<figcaption>Figura 18.1 — Formulario colecao</figcaption>
</figure>
</div>

### Finalidade

Criar ou editar uma coleção, com nome, descrição e coleção superior.

### Como acessar

- **Coleções** → **+ Coleção**.
- **Detalhe da coleção** → **Editar**.

### Identificação visual

Título **Nova coleção** ou **Editar coleção**, campos, seletor **Coleção superior** e os
botões **Salvar coleção** e **Cancelar**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Nome da coleção** | campo | corpo | nome | — |
| **Descrição (opcional)** | campo | corpo | descrição | — |
| **Coleção superior** | seletor | corpo | hierarquia | **Sem coleção superior** ou outra coleção |
| **Salvar coleção** | botão | fim | grava | volta à lista/detalhe |
| **Cancelar** | botão | fim | descarta | volta |

### Como utilizar

1. Informe o nome.
2. Opcionalmente, descreva e escolha uma coleção superior.
3. Toque em **Salvar coleção**.

### Exemplos

`Skyline 2025`, sem descrição, sem coleção superior.

### Regras e validações

- O nome é obrigatório.
- A coleção superior não pode criar ciclo (o seletor lista apenas coleções válidas).

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Sem coleção superior» | nenhuma hierarquia | comportamento normal |

### Dicas

- Use coleções superiores para agrupar temas (ex.: “JDM” → “Skyline”).

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Não salva | nome vazio | preencha o nome |

---

# 19. Séries

<!-- help
tela: catalog/series
-->


> **Tela**: `catalog/series` · **Arquivo**: `feature/organization/SeriesScreen.kt` · **Acesso**: **Séries** em Coleções · **Capturas**: `capturas/19-series.png`

<div class="fig-row">
<figure>
<img src="capturas/19-series.png" alt="Series">
<figcaption>Figura 19.1 — Series</figcaption>
</figure>
</div>

### Finalidade

Ver e manter as séries do fabricante, com hierarquia, renomeação e arquivamento.

### Como acessar

**Catálogo** → **Coleções** → **Séries**.

### Identificação visual

**Voltar** à esquerda, título **Séries** ao lado dele e **?** à direita. Sob o título
ficam o seletor «Fabricante: Hot Wheels», a contagem de séries e o botão de limpar o
fabricante; logo abaixo, o campo **Buscar série…**. A lista de séries fica no corpo e
**+ Série** no canto inferior direito; cada série tem o menu **⋮** com **Editar** e
**Arquivar**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| seletor de **Fabricante** | seletor | topo, sob o título | escolhe o fabricante | o chip mostra «Fabricante: nome» e a lista daquele fabricante |
| contagem de séries | texto | ao lado do seletor | informa quantas séries o fabricante tem | «0 séries», «1 série», «12 séries» |
| **Limpar fabricante** | botão | à direita do seletor | tira o filtro de fabricante | o chip volta a «Fabricante» e a lista mostra todas as séries |
| **Buscar série…** | campo | topo, sob o seletor | filtra a lista pelo nome | lista só com as séries que casam |
| **+ Série** | botão | canto inferior direito | cria série | diálogo **Nova série** |
| **⋮** | botão | item da série | abre as ações da série | menu com **Editar** e **Arquivar** |
| **Editar** | ação do menu | menu ⋮ | abre o diálogo **Renomear série** | — |
| **Arquivar** | ação do menu | menu ⋮ | arquiva a série | variantes perdem o agrupamento |
| **Nome da série** | campo | diálogo **Nova série** ou **Renomear série** | nome | — |
| **Série superior** | seletor | diálogo **Nova série** ou **Renomear série** | hierarquia | **Sem série superior** |
| **Salvar série** | botão | diálogo | grava | — |
| **Voltar** | botão | topo, à esquerda | retorna às coleções | — |
| **?** | botão | topo, à direita | abre a ajuda da tela | manual da tela |

### Como utilizar

1. Escolha o **Fabricante** no seletor. Use **Limpar fabricante** para ver todas as séries.
2. Toque em **+ Série**, no canto inferior direito, informe o nome e, se quiser, a série superior.
3. Use **Buscar série…** para achar uma série pelo nome.
4. Use **Editar** ou **Arquivar** no menu **⋮** das séries existentes.

### Exemplos

Fabricante `Hot Wheels`, série `Mainline 2025`, sem série superior.

### Regras e validações

- A série pertence a um fabricante.
- Arquivar a série não apaga as variantes; elas apenas deixam de estar agrupadas.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhuma série cadastrada para este fabricante.» | fabricante sem séries | crie com **+ Série** |
| «Nenhuma série encontrada.» | busca sem resultado | troque o texto da busca |
| «Arquivar série?» | ação **Arquivar** | confirme |
| «As variantes continuam existindo; elas só perdem o agrupamento por série.» | diálogo | — |

### Dicas

- Cadastre a série antes da variante para aparecer no seletor **Série / Coleção**.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Série não aparece na variante | outro fabricante selecionado | confira o fabricante |

---

# 20. Leitura de código de barras

<!-- help
tela: catalog/barcode
-->


> **Tela**: `catalog/barcode` · **Arquivo**: `feature/recognition/BarcodeScanScreen.kt` · **Acesso**: **Código de barras** no Catálogo · **Capturas**: `capturas/20-codigo-barras.png`

<div class="fig-row">
<figure>
<img src="capturas/20-codigo-barras.png" alt="Codigo barras">
<figcaption>Figura 20.1 — Codigo barras</figcaption>
</figure>
</div>

### Finalidade

Ler o código da embalagem e **sugerir** dados. Nada entra no catálogo sem confirmação.

### Como acessar

**Catálogo** → **Código de barras**.

### Identificação visual

Título **Código de barras**, aviso de que a leitura só sugere dados, campo **Código**,
**Ler código digitado**, **Usar câmera** e, após a leitura, sugestões e correspondências.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Código** | campo | corpo | digita o código | — |
| **Ler código digitado** | botão | corpo | processa o código | sugestões ou «Não identificado» |
| **Usar câmera** | botão | corpo | abre a câmera | leitura |
| **Sugestões da leitura** | seção | corpo | campos sugeridos | — |
| **Revisar e aplicar** | botão | corpo | abre a revisão | — |
| **Salvar leitura** | botão | revisão | registra a leitura | mensagem de registrado |
| **Descartar** | botão | revisão | descarta | — |
| **Correspondências no catálogo** | seção | corpo | variantes parecidas | — |
| **Adicionar exemplar desta variante** | botão | corpo | abre o cadastro de exemplar | tela Novo exemplar |
| **Cadastrar manualmente** | botão | corpo | abre o cadastro com o código | tela Nova miniatura |
| **Confiança: N%** | indicador | revisão | confiança da sugestão | — |

### Como utilizar

1. Digite o código e toque em **Ler código digitado**, ou use **Usar câmera**.
2. Se a leitura for conclusiva, revise as **Sugestões da leitura**.
3. Toque em **Salvar leitura** para registrar, ou **Descartar**.
4. Se houver correspondência, use **Adicionar exemplar desta variante**.
5. Se preferir, use **Cadastrar manualmente**; o código lido vira **Código do fabricante**.

### Exemplos

Código `7891234567890`: na captura `20-codigo-barras.png` a leitura não achou variante
parecida, então mostra «Nenhuma correspondência no catálogo.» e oferece **Cadastrar
manualmente**; a sugestão traz o próprio código em **Sugestões da leitura**.

### Regras e validações

- Leitura é **assistente**: produz sugestão com confiança e origem; exige confirmação.
- A decodificação óptica por câmera não foi executada nesta documentação — ver `lac-01` em
  `LIMITACOES_DOCUMENTACAO.md`; a tela, a entrada manual e as mensagens foram verificadas.
- «Não identificado» não preenche campo algum.
- Nenhum exemplar é criado automaticamente.
- Recusa de câmera mantém o código digitado funcionando.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Não foi possível ler o código» | falha de leitura | digite o código |
| «A leitura não foi conclusiva…» | sem identificação | preencha manualmente |
| «Nenhuma correspondência no catálogo.» | sem variante parecida | cadastre manualmente |
| «Leitura registrada com o código lido.» | após salvar | — |
| «Sem permissão de câmera…» | permissão negada | digite o código |

### Dicas

- A leitura não substitui a conferência do carrinho: confirme os dados.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Nada foi cadastrado | leitura só sugere | use **Cadastrar manualmente** |
| Câmera não abre | permissão | digite o código |

---

# 21. Duplicados

<!-- help
tela: duplicates
-->


> **Tela**: `duplicates` · **Arquivo**: `feature/duplicates/DuplicatesScreen.kt` · **Acesso**: **Duplicados** no Catálogo · **Capturas**: `capturas/21-duplicados.png`, `capturas/21b-duplicados-com-grupo.png`, `capturas/21c-disponibilidade.png`

> Em cada exemplar disponível, **Anúncio** e **Anúncio em lote** levam ao editor de anúncios; veja o capítulo 41.

<div class="fig-row">
<figure>
<img src="capturas/21-duplicados.png" alt="Duplicados">
<figcaption>Figura 21.1 — Duplicados</figcaption>
</figure>

<figure>
<img src="capturas/21b-duplicados-com-grupo.png" alt="Duplicados com grupo">
<figcaption>Figura 21.2 — Duplicados com grupo</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/21c-disponibilidade.png" alt="Disponibilidade do exemplar">
<figcaption>Figura 21.3 — Folha «Disponibilidade do exemplar», com Troca, Venda,
Troca e venda e Indisponível, condição, valor pretendido e observações</figcaption>
</figure>
</div>

### Finalidade

Mostrar variantes com mais de um exemplar e abrir a negociação de cada unidade.
Duplicidade aqui é um recorte de consulta: **não** é pré-condição para disponibilizar nem
negociar. A mesma disponibilidade e a mesma negociação existem na lista de exemplares e na
ficha do exemplar (capítulo 22).

### Como acessar

**Catálogo** → **Duplicados**.

### Identificação visual

Título **Duplicados**, **Voltar**, agrupamento por variante com «N exemplares nesta
variante» e, por unidade, código, condição, disponibilidade e **Negociar**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Voltar** | botão | topo | retorna | catálogo |
| grupo da variante | cabeçalho | corpo | identifica fabricante/modelo/cor | — |
| **Disponibilidade** | botão | unidade | define troca/venda/ambas/indisponível | — |
| **Negociar** | botão | unidade | abre a negociação | tela Negociação |
| **Indisponível** / **Em negociação** | indicador | unidade | estado atual | — |

### Como utilizar

1. Abra **Duplicados**.
2. Confira o grupo e as unidades.
3. Use **Disponibilidade** para marcar se a unidade está para troca, venda, ambas ou
   indisponível.
4. Toque em **Negociar** para abrir o histórico e registrar a negociação.

### Exemplos

`Hot Wheels · Nissan Skyline GT-R R34 · Azul` — «2 exemplares nesta variante»:
`HW-000001` **Indisponível** e `HW-000004` **Troca**.

### Regras e validações

- Duplicado = mesma **variante**; variantes diferentes do mesmo modelo não entram.
- Unidade reservada por negociação ativa aparece «Em negociação» e não pode entrar em outra.
- Quem tem uma só unidade da variante também pode disponibilizar ou negociar: a ficha e a
  lista de exemplares mostram **Disponibilidade** e **Negociar**, com o aviso «Último
  exemplar da variante» antes de gravar ou de abrir a negociação.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhum duplicado» | nenhuma variante repetida | — |
| «Quando você tiver mais de um exemplar da mesma variante, os repetidos aparecem aqui.» | lista vazia | cadastre outra unidade |
| «Carregando duplicados…» | leitura | aguarde |

### Dicas

- Marque a disponibilidade antes de negociar para não esquecer o estado.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Meu “duplicado” não aparece | é outra variante | confira cor/ano |

---

# 22. Negociação

<!-- help
tela: duplicates/{exemplarId}/negotiation
-->


> **Tela**: `duplicates/{exemplarId}/negotiation` · **Arquivo**: `feature/duplicates/NegotiationScreen.kt` · **Acesso**: **Negociar** em Duplicados, na lista de exemplares ou na ficha · **Capturas**: `capturas/22-negociacao.png`, `capturas/22b-ultimo-exemplar.png`, `capturas/22c-negociar-na-ficha.png`

<div class="fig-row">
<figure>
<img src="capturas/22-negociacao.png" alt="Negociação">
<figcaption>Figura 22.1 — Negociação de uma unidade</figcaption>
</figure>

<figure>
<img src="capturas/22c-negociar-na-ficha.png" alt="Seção Negociação na ficha do exemplar">
<figcaption>Figura 22.2 — A seção Negociação na ficha da unidade, com Disponibilidade e
Negociar mesmo quando ela é a única da variante</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/22b-ultimo-exemplar.png" alt="Aviso Último exemplar da variante">
<figcaption>Figura 22.3 — Aviso «Último exemplar da variante» antes de abrir a negociação</figcaption>
</figure>
</div>

### Finalidade

Abrir, acompanhar e concluir a venda ou troca de **qualquer exemplar do acervo**, com
histórico. Duplicidade não é pré-condição: o exemplar único da variante também pode ser
vendido ou trocado, com o aviso de preservação da coleção.

### Como acessar

**Duplicados** → **Negociar** na unidade, ou **Negociar** na lista de exemplares de uma
variante, ou **Negociar** na seção **Negociação** da ficha do exemplar. As três origens
levam à mesma tela.

### Identificação visual

Título **Negociação**, código e identificação da variante, seção **Nova negociação** com
**Venda**/**Troca**, campos, **Reservar o exemplar**, **Abrir negociação** e **Histórico**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Venda** / **Troca** | opções | corpo | tipo da negociação | — |
| **Contraparte** | campo | corpo | com quem negocia | — |
| **Canal** | campo | corpo | onde negocia | — |
| **Valor discutido (R$)** | campo | corpo | valor | — |
| **Observações** | campo | corpo | notas | — |
| **Reservar o exemplar** | interruptor | corpo | marca a unidade como reservada ao abrir | — |
| **Abrir negociação** | botão | corpo | cria negociação | estado ativo |
| **Concluir venda** | ação | ativa | fecha como venda | exemplar sai do acervo |
| **Concluir troca** | ação | ativa | fecha como troca | exemplar sai e outro entra |
| **Cancelar negociação** | ação | ativa | cancela | unidade volta a ficar disponível |
| **Valor recebido (R$)**, **Data**, **Exemplar recebido**, **Observação da troca** | campos | diálogos de conclusão | dados finais | — |
| **Confirmar cancelamento** / **Manter** | botões | diálogo | confirmam/recusam | — |

### Como utilizar

1. Escolha **Venda** ou **Troca**.
2. Preencha contraparte, canal, valor e observações.
3. Toque em **Abrir negociação** (ou **Reservar o exemplar** para apenas reservar).
4. Ao concluir, use **Concluir venda** ou **Concluir troca** e informe valor/data.
5. Para desistir, use **Cancelar negociação**.

### Exemplos

Venda de `HW-000001` por `R$ 50,00`, contraparte `Colecionador Demo`, canal `WhatsApp`;
concluída, a unidade sai do investido e aparece em **Vendas e trocas** no Financeiro. O
mesmo fluxo vale para o único exemplar de uma variante (Figuras 22.2 e 22.3): o aviso só
explica a saída do acervo e não impede a venda nem a troca.

### Regras e validações

- Abrir negociação reserva o exemplar; ele não pode entrar em outra enquanto ativa.
- Quando a variante tem um único exemplar no acervo, o aviso «Último exemplar da variante»
  aparece antes de abrir a negociação: **Cancelar** não navega nem grava, **Continuar** segue.
  Com negociação já ativa o aviso não aparece.
- O tipo (**Venda**/**Troca**) é pré-selecionado pela disponibilidade registrada do exemplar
  (`Venda` → venda, `Troca` → troca, demais casos → venda) e continua editável.
- Disponibilidade e negociação convivem: com negociação ativa, «Em negociação» aparece junto
  do estado registrado, e a disponibilidade continua editável.
- Concluir venda/troca altera o status do exemplar (vendido/trocado), retirando-o do acervo.
- Cancelar mantém o registro no histórico e devolve a disponibilidade.
- O custo histórico de aquisição não muda.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Carregando negociação…» | leitura | aguarde |
| «Negociação Aberta/Reservada/Concluída/Cancelada» | histórico | — |
| «O exemplar volta a ficar disponível e o cancelamento continua no histórico.» | cancelar | confirme |
| «Nenhuma negociação registrada para este exemplar.» | sem histórico | abra uma |

### Dicas

- Registre o valor discutido desde o início; o histórico mostra a evolução.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Unidade “Em negociação” | negociação ativa | conclua ou cancele |
| Não aparece no investido | vendida/trocada | comportamento esperado |

---

# 23. Lista de desejos

<!-- help
tela: wishlist
-->


> **Tela**: `wishlist` · **Arquivo**: `feature/wishlist/WishlistScreen.kt` · **Acesso**: aba **Desejos** · **Capturas**: `capturas/23-desejos-vazio.png`, `capturas/23b-desejos-com-item.png`

<div class="fig-row">
<figure>
<img src="capturas/23-desejos-vazio.png" alt="Desejos vazio">
<figcaption>Figura 23.1 — Desejos vazio</figcaption>
</figure>

<figure>
<img src="capturas/23b-desejos-com-item.png" alt="Desejos com item">
<figcaption>Figura 23.2 — Desejos com item</figcaption>
</figure>
</div>

### Finalidade

Registrar o que você procura, com prioridade, valor máximo, loja e link, e converter em
exemplar quando comprar.

### Como acessar

Toque na aba **Desejos**.

### Identificação visual

Título **Lista de desejos**, **Novo desejo** no topo, cartões com título, prioridade, status,
valores e ações **Comprei**, **Abrir link** e **Desistir**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Novo desejo** | botão | topo | abre o formulário | tela Novo desejo |
| cartão do desejo | área tocável | corpo | abre para editar | tela Editar desejo |
| **Alta** / **Média** / **Baixa** | indicador | cartão | prioridade | — |
| **Em aberto** / **Adquirido** / **Desistido** | indicador | cartão | status | — |
| **Máximo R$ …** / **Encontrado por R$ …** | texto | cartão | valores | — |
| **Loja: …** | texto | cartão | loja | — |
| **Comprei** | botão | cartão | inicia a conversão | fluxo de compra |
| **Abrir link** | botão | cartão | abre o link em outro app | — |
| **Desistir** | botão | cartão | marca como desistido | mantém histórico |

### Como utilizar

1. Toque em **Novo desejo** e preencha (capítulo 24).
2. Acompanhe por prioridade e status.
3. Ao comprar, toque em **Comprei** e conclua o cadastro do exemplar.
4. Se desistir, toque em **Desistir**.

### Exemplos

`Nissan Skyline GT-R R34 Azul` · **Alta** · **Em aberto** · **Máximo R$ 120,00** ·
`Loja: Loja Demo`.

### Regras e validações

- Prioridade: 1 alta, 2 média, 3 baixa.
- Desistir não apaga o item; muda o status e preserva o histórico.
- Converter em compra cria o exemplar e mantém o vínculo com o desejo.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nada na lista de desejos» | lista vazia | **Novo desejo** |
| «Registre o que você procura…» | idem | idem |
| «Carregando desejos…» | leitura | aguarde |
| «Desejo sem título» | item sem texto | edite e informe |

### Dicas

- Informe o valor máximo para comparar com o valor encontrado.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Link não abre | URL inválida | corrija no formulário |
| Item não aparece em aberto | status adquirido/desistido | confira o status |

---

# 24. Formulário de desejo

<!-- help
tela: wishlist/form
-->


> **Tela**: `wishlist/form` · **Arquivo**: `feature/wishlist/WishlistFormScreen.kt` · **Acesso**: **Novo desejo**; cartão da lista · **Capturas**: `capturas/24-formulario-desejo.png`

<div class="fig-row">
<figure>
<img src="capturas/24-formulario-desejo.png" alt="Formulario desejo">
<figcaption>Figura 24.1 — Formulario desejo</figcaption>
</figure>
</div>

### Finalidade

Criar ou editar um desejo, com vínculo opcional a uma variante do catálogo.

### Como acessar

- **Desejos** → **Novo desejo**.
- **Desejos** → toque no cartão.

### Identificação visual

Título **Novo desejo** ou **Editar desejo**, campo **O que você procura**, busca de variante,
prioridade, valores, loja, link, observações e **Salvar desejo**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **O que você procura** | campo | corpo | descrição livre | — |
| **Buscar variante no catálogo** | campo | corpo | procura variante | **Variante: …** |
| **Remover vínculo** | botão | corpo | desfaz o vínculo | — |
| **Prioridade** | opções | corpo | **Alta**, **Média**, **Baixa** | — |
| **Valor máximo** | campo | corpo | orçamento | — |
| **Valor encontrado** | campo | corpo | preço visto | — |
| **Loja** | campo | corpo | onde viu | — |
| **Link de referência** | campo | corpo | URL | — |
| **Observações** | campo | corpo | notas | — |
| **Salvar desejo** | botão | fim | grava | volta à lista |

### Como utilizar

1. Descreva o que procura.
2. Opcionalmente, busque e vincule uma variante.
3. Escolha a prioridade e informe valores, loja e link.
4. Toque em **Salvar desejo**.

### Exemplos

`Nissan Skyline GT-R R34 Azul`, prioridade **Alta**, valor máximo `120,00`.

### Regras e validações

- A prioridade é validada entre 1 e 3 (alta/média/baixa).
- Valores são opcionais e monetários.
- O link só abre em outro app quando você toca em **Abrir link** na lista.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Variante: …» | vínculo ativo | — |
| «Remover vínculo» | vínculo ativo | desfaz |
| «Informe o que você procura.» | descrição vazia | preencha ou vincule variante |

### Dicas

- Vincule a variante quando já souber exatamente qual edição quer.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Não salva | descrição vazia e sem vínculo | preencha um dos dois |

---

# 25. Financeiro

<!-- help
tela: finance
-->


> **Tela**: `finance` · **Arquivo**: `feature/finance/FinanceScreen.kt` · **Acesso**: aba **Financeiro** · **Capturas**: `capturas/25-financeiro.png`

<div class="fig-row">
<figure>
<img src="capturas/25-financeiro.png" alt="Financeiro">
<figcaption>Figura 25.1 — Financeiro</figcaption>
</figure>
</div>

### Finalidade

Mostrar investido, estimado, diferença, custo médio, gastos por fabricante/série/coleção/mês e
o histórico de vendas e trocas.

### Como acessar

Toque na aba **Financeiro**.

### Identificação visual

Título **Financeiro**, cartões de valores, aviso de estimativa, seção **Vendas e trocas**,
seção **Gastos por grupo** com seletor **Fabricante** / **Série** / **Coleção**, seção
**Gastos por mês** com chips de período, cartão de período **De**/**Até** e ação
**Ver relatório completo**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Investido** | indicador | topo | soma do custo de aquisição | R$ |
| **Estimado** | indicador | topo | soma das últimas avaliações | R$ |
| **Diferença** | indicador | topo | estimado − investido | R$ |
| **Custo médio** | indicador | topo | investido ÷ exemplares com valor | R$ ou **Sem valor** |
| **Estimativa do colecionador — não é preço de mercado.** | aviso | corpo | identifica estimativa | — |
| **Avaliações até …** / «N exemplar(es) sem avaliação…» | texto | corpo | cobertura da estimativa | — |
| **Total em vendas** / **Trocas concluídas** | indicadores | corpo | histórico | — |
| **Gastos por grupo** | seção | corpo | agrupa gastos por **Fabricante**, **Série** ou **Coleção** | um grupo por vez |
| **Fabricante** / **Série** / **Coleção** | chips | corpo | escolhe o agrupamento exibido | atualiza os cartões |
| **Nome do grupo, valor, percentual e barra** | cartões | corpo | distribuição do custo no grupo | percentual sobre o total do grupo |
| **Ver todos (N)** / **Recolher** | botão | corpo | mostra todos os itens ou volta aos 5 primeiros | — |
| **Gastos por mês** | seção | corpo | distribuição mensal e filtro de período | — |
| **Este mês** / **Mês passado** / **Últimos 3 meses** | chips | corpo | aplica um período pronto | atualiza intervalo e lista |
| **PERÍODO** (cartão de período) | cartão | corpo | abre o filtro personalizado | diálogo com **De**/**Até** |
| **De (dd/mm/aaaa)** / **Até (dd/mm/aaaa)** | campos | diálogo | período | — |
| **Aplicar** / **Limpar** | botões | diálogo | aplica/limpa o período | — |
| **Ver relatório completo** | botão | fim de Gastos por mês | abre **Gastos por período** | mantém a lista mensal no Financeiro |

### Como utilizar

1. Leia os quatro valores principais.
2. Confira o aviso de estimativa e a data da última avaliação.
3. Em **Gastos por grupo**, toque em **Fabricante**, **Série** ou **Coleção** para ver um agrupamento por vez; use **Ver todos (N)** para os demais itens.
4. Em **Gastos por mês**, toque em **Este mês**, **Mês passado** ou **Últimos 3 meses**, ou abra o cartão **PERÍODO** e use **De**/**Até** + **Aplicar** para um intervalo personalizado.
5. Toque em **Ver relatório completo** para abrir **Gastos por período** com os relatórios detalhados.
6. Consulte **Vendas e trocas** para o que saiu do acervo.

### Exemplos

Investido `R$ 44,30`; estimado `R$ 45,00`; diferença `R$ 0,70`; custo médio `R$ 22,15`.
Gastos por fabricante: `Hot Wheels R$ 44,30` e `100,0%` do grupo. Gastos por mês: `12/2026 R$ 44,30`.

### Regras e validações

- Investido = Σ(preço + frete − desconto) de exemplares possuídos; aquisição sem preço = 0.
- Estimado = Σ da última avaliação de cada exemplar possuído.
- Diferença pode ser negativa; não é lucro realizado.
- Vendas e trocas concluídas ficam fora do investido.
- Valores em BRL, com centavos.
- O percentual de cada grupo é calculado sobre o total do agrupamento exibido; a barra acompanha esse percentual e não altera os valores.
- Cada mês aparece uma única vez na lista; o total do período é a soma dos meses exibidos.
- O botão **Ver relatório completo** apenas navega para **Gastos por período**; a lista mensal continua disponível no Financeiro.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhuma venda ou troca concluída.» | sem histórico | — |
| «Nenhum gasto por fabricante» / «por série» / «por coleção» | grupo sem gastos com valor | informe preço nas aquisições |
| «Nenhum gasto por mês» | sem aquisições com valor | informe preço nas aquisições |
| «Nenhum gasto no período» | período sem resultados | ajuste ou limpe o período |
| «Nenhuma aquisição com valor.» | gastos sem preço | informe preço nas aquisições |
| «Sem valor» | sem exemplar com valor | registre aquisição |
| «Avaliações até dd/mm/aaaa.» | data da última avaliação (no Financeiro, `22/11/2026`) | — |

### Dicas

- Registre avaliações periódicas para o estimado acompanhar o acervo.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Investido menor que a soma das compras | frete/desconto ou exemplar não possuído | confira aquisição e status |
| Estimado zero | sem avaliações | registre no detalhe |

---

# 26. Localizações

<!-- help
tela: locations
-->


> **Tela**: `locations` · **Arquivo**: `feature/locations/LocationsScreen.kt` · **Acesso**: Ajustes → Localizações · **Capturas**: `capturas/26-localizacoes-vazio.png`, `capturas/26b-localizacao-nova.png`, `capturas/26c-localizacoes-com-caixa.png`

<div class="fig-row">
<figure>
<img src="capturas/26-localizacoes-vazio.png" alt="Localizacoes vazio">
<figcaption>Figura 26.1 — Localizacoes vazio</figcaption>
</figure>

<figure>
<img src="capturas/26b-localizacao-nova.png" alt="Localizacao nova">
<figcaption>Figura 26.2 — Localizacao nova</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/26c-localizacoes-com-caixa.png" alt="Localizacoes com caixa">
<figcaption>Figura 26.3 — Localizacoes com caixa</figcaption>
</figure>
</div>

### Finalidade

Criar e manter a árvore de lugares (ambiente, armário, estante, caixa etc.) e ver quantos
exemplares há em cada subárvore.

### Como acessar

**Ajustes** → **Localizações**.

### Identificação visual

Título **Localizações**, **Voltar**, árvore com nome, tipo, contagem e ações
**Sublocal**, **Renomear**, **Excluir**, e **+ Local** no canto inferior.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **+ Local** | botão | canto inferior | cria localização raiz | diálogo |
| **Sublocal** | botão | item | cria sublocalização | diálogo |
| **Renomear** | botão | item | renomeia | diálogo |
| **Mover exemplares** | item de menu | menu do cartão | abre o conteúdo da localização em modo de seleção | seleção em lote |
| **Excluir** | botão | item | exclui com política | diálogo |
| **Nome** | campo | diálogo | nome | — |
| **Tipo** | seletor | diálogo | **Ambiente**, **Armário**, **Estante**, **Prateleira**, **Caixa**, **Gaveta**, **Vitrine**, **Compartimento**, **Personalizado** | — |
| **Dentro de** | seletor | diálogo | localização superior | **Sem localização superior** |
| **Salvar** / **Cancelar** | botões | diálogo | confirmam/descartam | — |
| **(%d na subárvore)** | indicador | item | total incluindo filhas | — |

### Como utilizar

1. Toque em **+ Local** para criar a raiz (ex.: `Armário`).
2. Use **Sublocal** para criar `Caixa 12` dentro dela.
3. Ao excluir, escolha **Mover os exemplares para outra localização** ou
   **Arquivar os exemplares**.
4. No menu do cartão, **Mover exemplares** abre a localização já no modo de seleção em
lote; a movimentação individual pela ficha do exemplar continua igual.

### Exemplos

`Caixa 12` · tipo `Caixa` · `0 exemplares`, depois `1 exemplar` após mover a unidade.

### Regras e validações

- Tipos disponíveis são os listados no seletor.
- Excluir localização vazia remove da árvore; com exemplares, exige mover ou arquivar.
- A contagem da subárvore soma as filhas.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhuma localização ainda» | árvore vazia | crie com **+ Local** |
| «Localização excluída.» | após excluir vazia | — |
| «Esta localização está vazia e sai da árvore. Nada mais é afetado.» | excluir vazia | confirme |

### Dicas

- Use a hierarquia armário → prateleira → caixa para achar rápido.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Não consigo excluir | há exemplares | escolha mover ou arquivar |
| Contagem estranha | inclui sublocalizações | comportamento esperado |

---

# 27. Conteúdo da localização

<!-- help
tela: locations/{locationId}
-->


> **Tela**: `locations/{locationId}` · **Arquivo**: `feature/locations/LocationContentsScreen.kt` · **Acesso**: item da árvore de Localizações · **Capturas**: `capturas/27-inventario-localizacao.png`

<div class="fig-row">
<figure>
<img src="capturas/27-inventario-localizacao.png" alt="Inventario localizacao">
<figcaption>Figura 27.1 — Inventario localizacao</figcaption>
</figure>
</div>

### Finalidade

Listar os exemplares guardados em uma localização, incluindo as sublocalizações.

### Como acessar

**Ajustes** → **Localizações** → toque em uma localização.

### Identificação visual

Título com o nome da localização, «N exemplares · Inclui as sublocalizações», lista com
variante e «código · localização · condição» e **Voltar**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Voltar** | botão | topo | retorna à árvore | — |
| item do inventário | área tocável | corpo | abre o detalhe do exemplar | tela do exemplar |
| **Mover exemplares** | botão | linha de ações | entra no modo de seleção em lote | seleção de exemplares |
| seleção em lote | caixa de seleção | linha do item | marca ou desmarca o exemplar | contagem e botão **Mover N exemplares** |
| «Inclui as sublocalizações» | indicador | topo | escopo da contagem | — |

### Como utilizar

1. Abra a localização.
2. Confira a contagem e a lista.
3. Toque em um item para abrir o exemplar e movê-lo, se necessário.
4. Para mover vários de uma vez, toque em **Mover exemplares** (ou no item **Mover
exemplares** do menu do cartão, na árvore).
5. Marque os exemplares na lista; use **Selecionar resultados** ou **Selecionar todos**
quando houver pesquisa.
6. Toque em **Mover N exemplares**, escolha o destino (ou **Sem localização**) e,
se quiser, escreva uma observação.
7. Confira o resumo e toque em **Confirmar movimentação**.

### Exemplos

`Caixa 12` — «1 exemplar · Inclui as sublocalizações» — `HW-000001 · Caixa 12 · Lacrado`.

### Regras e validações

- A lista inclui exemplares das sublocalizações.
- Somente exemplares ativos aparecem.
- A movimentação em lote vale para todos os exemplares selecionados ao mesmo tempo: se
  um deles não puder ser movido, nada é alterado.
- O destino não pode ser a mesma localização real de um exemplar selecionado.
- Cada exemplar movido ganha um registro próprio no histórico; a observação é a mesma
  para o lote e não substitui a observação do exemplar.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhum exemplar nesta localização.» | vazia | mova unidades para cá |
| «Carregando inventário…» | leitura | aguarde |
| «N exemplares movimentados para …» | lote concluído | — |
| «Escolha o destino antes de continuar.» | sem destino | escolha o destino |
| «Um ou mais exemplares já estão na localização de destino. Revise a seleção.» | destino igual à origem | desmarque os exemplares já no destino |
| «Não foi possível movimentar os exemplares. Nada foi alterado. Tente novamente.» | falha | tente de novo |

### Dicas

- Use esta tela para conferir uma caixa antes de guardar ou vender.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Item não aparece | está em outra localização | confira no detalhe do exemplar |

---

# 28. Ajustes

<!-- help
tela: settings
-->


> **Tela**: `settings` · **Arquivo**: `feature/settings/SettingsScreen.kt` · **Acesso**: aba **Ajustes** · **Capturas**: `capturas/28-ajustes.png`, `capturas/28b-aparencia-escuro.png`

<div class="fig-row">
<figure>
<img src="capturas/28-ajustes.png" alt="Ajustes em modo claro">
<figcaption>Figura 28.1 — Ajustes em modo claro, com o cabeçalho Aparência e o cartão Esquema de cores no topo</figcaption>
</figure>

<figure>
<img src="capturas/28b-aparencia-escuro.png" alt="Ajustes em modo escuro">
<figcaption>Figura 28.2 — Os mesmos Ajustes em modo escuro, com Escuro selecionado</figcaption>
</figure>
</div>

### Finalidade

Reunir as opções do aplicativo: aparência, localizações, backup, relatórios, importação,
dados, informações, privacidade e o diagnóstico técnico, além do lembrete de backup.

### Como acessar

Toque na aba **Ajustes**.

### Identificação visual

Título **Ajustes**, cabeçalho de grupo **Aparência** no topo, com o cartão **Esquema de
cores** abaixo dele (opções **Sistema**, **Claro** e **Escuro**), cartão **Lembrete de
backup**, cartão **Diagnóstico** (situação e **Exportar diagnóstico**) e as demais entradas
com título e subtítulo, cada grupo com seu cabeçalho e ícone. No fim, a nota de
funcionamento offline.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Aparência** | cabeçalho de grupo | topo | identifica a seção de tema | — |
| **Esquema de cores** | cartão | topo, sob o cabeçalho Aparência | escolhe o tema do app | aplica na hora e guarda a escolha |
| **Sistema** | opção | cartão Esquema de cores | acompanha o tema do Android | paleta do Android |
| **Claro** | opção | cartão Esquema de cores | força a paleta clara | paleta clara |
| **Escuro** | opção | cartão Esquema de cores | força a paleta escura | paleta escura |
| **Lembrete de backup** | cartão | abaixo da aparência | mostra intervalo e último backup | diálogo de configuração |
| **A cada 30 dias · nenhum backup** | texto | cartão | estado do lembrete | — |
| **Diagnóstico** | cartão | abaixo do lembrete de backup | registros técnicos e o que eles contêm | situação e botão de exportação |
| **N eventos · mais antigo em …** | texto | cartão Diagnóstico | quantos eventos existem e desde quando | — |
| **Exportar diagnóstico** | botão | cartão Diagnóstico | abre o seletor de destino | arquivo `.jsonl` gravado na pasta escolhida |
| **Localizações** | entrada | lista, 1ª | abre a árvore de lugares | tela Localizações |
| **Backup e restauração** | entrada | lista, 2ª | abre o backup | tela Backup |
| **Relatórios** | entrada | lista, 3ª | abre os relatórios | tela Relatórios |
| **Importar planilha** | entrada | lista, 4ª | abre a importação CSV | tela Importar |
| **Dados da coleção** | entrada | lista, 5ª | exportar/excluir | tela Dados da coleção |
| **Sobre o app** | entrada | lista, 6ª | versão e pacote | tela Sobre |
| **Política de privacidade** | entrada | lista, 7ª | texto de privacidade | tela Privacidade |
| **Intervalo do lembrete** | seletor | diálogo do lembrete | frequência | **Desligado** ou intervalo |
| **Fazer backup agora** | botão | diálogo do lembrete | abre o backup | tela Backup |
| **Fechar** | botão | diálogo do lembrete | fecha | — |

### Como utilizar

1. Toque na entrada desejada.
2. No cartão **Esquema de cores**, dentro da seção **Aparência**, toque em **Sistema**,
   **Claro** ou **Escuro**: a tela muda na hora e a escolha continua valendo na próxima
   abertura do app.
3. No cartão de lembrete, escolha **Intervalo do lembrete** ou **Fazer backup agora**.
4. Use **Localizações** antes de mover exemplares.
5. No cartão **Diagnóstico**, toque em **Exportar diagnóstico** para salvar uma cópia dos
   registros técnicos; o cartão mostra **Exportando…** até o fim e informa quantos KB foram
   gravados.

### Exemplos

«A cada 30 dias · nenhum backup» indica lembrete ativo e nenhum pacote criado ainda.

«12 eventos · mais antigo em 06/12/2026» indica que o diagnóstico tem 12 registros, o mais
antigo de 6 de dezembro; «Nenhum registro» aparece quando nada foi gravado desde a
instalação ou depois que os arquivos antigos expiraram.

Com o Android no modo escuro e **Sistema** escolhido, o app fica escuro como o sistema; ao
marcar **Claro**, ele volta à paleta clara mesmo com o Android escuro, como nas Figuras 28.1
e 28.2 — o cartão **Esquema de cores** mostra a opção marcada e a troca é imediata.

### Regras e validações

- A aparência é uma preferência local (DataStore, fora do banco e fora do pacote de
  backup) com três valores: **Sistema**, **Claro** e **Escuro**. Ausência ou valor
  ilegível equivale a **Sistema**.
- O lembrete é uma preferência local (SharedPreferences), fora do banco.
- O app não tem conta, login nem internet; a nota «Nada do acervo sai do aparelho» resume isso.
- O **Diagnóstico** guarda até 4 arquivos, com 512 KiB por arquivo e 2 MiB no total; registros
  com mais de 14 dias são apagados automaticamente. Ao atingir o limite, o arquivo mais antigo
  é removido e a gravação continua.
- O diagnóstico registra tipo de evento, data e hora, versão do app, versão do Android, tipo de
  build, identificadores de correlação e códigos de erro. **Não** registra preço, nota,
  observação, senha, token, nome de modelo, caminho, URI, foto, banco nem conteúdo de CSV.
- O arquivo exportado é JSON Lines (uma linha por evento, com uma primeira linha de
  metadados) e pode ser aberto em qualquer editor de texto.
- O diagnóstico **não** entra no backup automático do Android nem no pacote de backup do app,
  e nada é enviado a lugar nenhum: o arquivo só sai do aparelho quando você exporta e escolhe
  o destino.
- Limitações: o app registra a falha fatal no momento em que ela acontece, mas **não** registra
  ANR por conta própria; em Android 11 ou superior, a abertura seguinte acrescenta o motivo do
  encerramento quando o sistema o informa. Uma falha anterior à instalação do tratador de
  crash não é capturada.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhum backup feito ainda.» | sem pacote | crie um backup |
| «Sem backup, a coleção existe só neste aparelho.» | lembrete sem backup | faça o backup |
| «atrasado» / «em dia» / «nenhum backup» | estado do lembrete | — |
| «Desligado» | lembrete desativado | reative se quiser |
| «Nenhum registro» | diagnóstico vazio | use o app e volte; não há nada para exportar |
| «Diagnóstico exportado: 12 KB.» | exportação concluída | o arquivo está na pasta escolhida |
| «Não há registros de diagnóstico para exportar.» | exportação com diagnóstico vazio | use o app antes de exportar |
| «Não foi possível abrir o destino escolhido. Escolha outra pasta.» | seletor sem permissão de escrita | escolha outra pasta ou outro destino |
| «Não foi possível exportar o diagnóstico. Tente novamente.» | falha ao gravar | tente de novo; se repetir, escolha outra pasta |

### Dicas

- Faça o backup pelo cartão de lembrete quando ele indicar atraso.
- Use **Escuro** à noite e **Claro** sob luz forte; **Sistema** evita ter de trocar à mão.
- Exporte o diagnóstico logo depois de reproduzir um problema, antes que os registros de 14
  dias expirem; exportar não apaga nem altera os registros do aparelho.
- O botão **Exportar diagnóstico** fica desabilitado durante a exportação, para não gerar dois
  arquivos ao tocar duas vezes.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Lembrete não aparece | app recém-instalado | configure no cartão |
| Backup “não inclui fotos” | backup automático do Android | use o pacote do app |
| «Nenhum registro» mesmo após um erro | diagnóstico vazio ou já expirado (14 dias) | reproduza o problema e exporte em seguida |
| Exportação falha sempre na mesma pasta | pasta sem permissão de escrita | escolha outra pasta ou o armazenamento interno |
| Diagnóstico não aparece no backup | comportamento esperado | exporte pelo cartão **Diagnóstico** |

---

# 39. Diagnóstico e suporte

<!-- help
tela: settings/diagnostics
-->


> **Tela**: `settings/diagnostics` · **Arquivo**: `feature/settings/DiagnosticsScreen.kt` · **Acesso**: Ajustes → Diagnóstico e suporte

### Finalidade

Consultar eventos técnicos, resumo, filtros, detalhe, exportação e verificação de integridade.

### Como acessar

Ajustes → cartão **Diagnóstico e suporte** → **Abrir**.


---

# 29. Backup e restauração

<!-- help
tela: settings/backup
-->


> **Tela**: `settings/backup` · **Arquivo**: `feature/transfer/BackupScreen.kt` · **Acesso**: Ajustes → Backup e restauração · **Capturas**: `capturas/29-backup.png`, `capturas/29b-backup-criado.png`, `capturas/29c-salvar-backup.png`, `capturas/29d-escolher-backup.png`, `capturas/29e-restaurar-opcoes.png`, `capturas/29f-restauracao-concluida.png`

<div class="fig-row">
<figure>
<img src="capturas/29-backup.png" alt="Backup">
<figcaption>Figura 29.1 — Backup</figcaption>
</figure>

<figure>
<img src="capturas/29b-backup-criado.png" alt="Backup criado">
<figcaption>Figura 29.2 — Backup criado</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/29c-salvar-backup.png" alt="Seletor de destino do backup">
<figcaption>Figura 29.3 — Seletor do sistema para gravar o pacote</figcaption>
</figure>

<figure>
<img src="capturas/29d-escolher-backup.png" alt="Escolher pacote para restaurar">
<figcaption>Figura 29.4 — Escolha do pacote na restauração</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/29e-restaurar-opcoes.png" alt="Como aplicar o backup">
<figcaption>Figura 29.5 — Diálogo «Como aplicar este backup?» com Cancelar, Mesclar e Substituir</figcaption>
</figure>

<figure>
<img src="capturas/29f-restauracao-concluida.png" alt="Restauracao concluida">
<figcaption>Figura 29.6 — «Restauração concluída» e o botão Reabrir o app</figcaption>
</figure>
</div>

### Finalidade

Gerar um pacote portátil com banco, fotos, manifesto com hash e cópias CSV/JSON, e restaurar
esse pacote em outro aparelho (ou no mesmo).

### Como acessar

**Ajustes** → **Backup e restauração**.

### Identificação visual

Título **Backup e restauração** e quatro blocos: aviso compacto **Proteja sua coleção**
(com **Saiba mais sobre o backup**), cartão **Backup manual**, cartão **Backup automático**
(interruptor no cabeçalho e linhas de configuração) e cartão **Últimas operações**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Saiba mais sobre o backup** | botão | aviso inicial | abre a explicação completa do pacote e do backup do Android | diálogo informativo |
| **Criar backup** | botão | cartão Backup manual | abre o seletor de destino | pacote gravado |
| **Restaurar backup** | botão | cartão Backup manual | abre o seletor de arquivo | diálogo de confirmação |
| **Backup automático** | interruptor | cartão Backup automático | liga ou desliga o agendamento | estado Ativo/Inativo |
| **Pasta de destino** | linha selecionável | cartão Backup automático | abre o seletor de pasta | pasta escolhida |
| **Frequência** | linha selecionável | cartão Backup automático | abre as opções de intervalo (7, 14 ou 30 dias) | frequência alterada |
| **Cópias armazenadas** | linha selecionável | cartão Backup automático | abre as opções de retenção (2, 3, 5 ou 10 cópias) | quantidade alterada |
| **Último backup** | linha selecionável | cartão Últimas operações | abre data, arquivo, pasta, origem, contagens, validação e dados técnicos | detalhes do backup |
| **Última restauração** | linha selecionável | cartão Últimas operações | abre o relatório com comparação antes e depois | detalhes da restauração |
| **Voltar** | botão | topo | retorna aos Ajustes | — |
| **Mesclar** | botão | diálogo de restauração | junta sem sobrescrever | dados mesclados |
| **Substituir** | botão | diálogo de restauração | troca pelos dados do pacote | dados substituídos |
| **Cancelar** | botão | diálogo | cancela | — |
| **Reabrir o app** | botão | resultado da restauração | reabre o aplicativo | dados visíveis |
| **Fechar** | botão | resultado | fecha o diálogo | — |

### Como utilizar

1. No cartão **Backup manual**, toque em **Criar backup**.
2. No seletor do sistema, escolha a pasta e confirme; o nome sugerido é
   `colecao-backup-AAAAMMDD-HHMMSS.zip`.
3. Aguarde «Backup criado» e confira data, contagem, tamanho e **Ver verificações**.
4. Copie o arquivo para fora do aparelho.
5. Para restaurar, toque em **Restaurar backup**, escolha o pacote e decida entre
   **Mesclar** e **Substituir**.
6. Ao final, toque em **Reabrir o app**.
7. Para o backup automático, no cartão **Backup automático**, escolha a **Pasta de destino**,
   ligue o interruptor e ajuste **Frequência** e **Cópias armazenadas**.
8. Para rever o último backup ou a última restauração, use **Último backup** ou
   **Última restauração** no cartão **Últimas operações** e toque em **Ver detalhes**.

### Exemplos

Backup do exemplo: «Criado em 22/11/2026 13:25», «6 exemplares · 1 foto», «Tamanho: 478 KB».
A restauração com **Substituir** respondeu «Restauração concluída» e, após **Reabrir o app**, o
painel voltou com os mesmos 6 exemplares — confirmando que o pacote leva banco e fotos.

No cartão **Últimas operações**, o exemplo exibe «Último backup» com
«21/12/2026 às 22:09» e «285 exemplares · 1.296 fotos · 255,3 MB», e «Última restauração»
com «Modo: Substituição». Sem histórico, aparecem «Nenhum backup registrado.» e
«Nenhuma restauração registrada.».

### Regras e validações

- O pacote contém banco, fotos, manifesto com hash e cópias CSV/JSON.
- A restauração valida: pacote reconhecível, formato suportado, arquivos presentes, tamanho,
  checksum, contagens, banco válido, esquema não mais novo e chaves estrangeiras.
- **Substituir** troca os dados atuais; uma cópia do estado anterior fica guardada no aparelho.
- **Mesclar** não sobrescreve: itens novos entram e os existentes são mantidos.
- Depois de **Mesclar**, o cartão de resultado oferece apenas **Reiniciar app**; os dados
  mesclados aparecem ao reiniciar o aplicativo. As telas já abertas deixam de mostrar dado
  anterior à mesclagem.
- Restaurar fecha e reabre o banco; o app precisa ser reaberto.
- O backup automático do Android copia o banco, mas **não** as fotos.
- O cartão **Backup automático** do app é diferente do backup automático do Android: ele
  grava o pacote completo na pasta escolhida, executado com o aparelho conectado à tomada e
  com espaço livre.
- O último backup e a última restauração ficam guardados no aparelho, fora do banco e do
  pacote, e não são alterados por uma restauração.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Backup criado» | pacote gravado | copie para fora do aparelho |
| «Backups mesclados» | mesclagem concluída | reabra o app |
| «Restauração concluída» | substituição concluída | reabra o app |
| «O arquivo escolhido não é um pacote de backup.» | arquivo errado | escolha o `.zip` do app |
| «Este pacote foi criado em um formato que este app não lê.» | formato incompatível | use um pacote da mesma versão/mais antigo |
| «O pacote está incompleto: falta um arquivo listado no manifesto.» | pacote corrompido | use outra cópia |
| «Um arquivo do pacote tem tamanho diferente do registrado no manifesto.» | corrupção | use outra cópia |
| «Um arquivo do pacote está corrompido (hash diferente do manifesto).» | corrupção | use outra cópia |
| «As contagens do pacote não conferem com o banco.» | pacote inconsistente | use outra cópia |
| «O banco dentro do pacote está inválido.» | corrupção | use outra cópia |
| «O pacote é de uma versão mais nova do app. Atualize o app antes de restaurar.» | versão maior | atualize o app |
| «O banco do pacote tem vínculos quebrados.» | pacote inválido | use outra cópia |
| «Não foi possível gravar a restauração. Os dados atuais foram mantidos.» | falha de escrita | tente de novo |

### Dicas

- Guarde mais de um pacote, em locais diferentes.
- Faça backup antes de atualizações grandes.

### Roteiro de restauração

Este roteiro descreve os passos para recuperar o acervo (FR-006, FR-017).

#### Quando usar apenas o backup automático do Android

O backup automático do Android copia apenas o banco de dados — **não** copia as fotos do acervo.
- **Passo 1**: Toque em **Ajustes → Backup e restauração → Restaurar backup**.
- **Passo 2**: Escolha o pacote de backup do sistema.
- **Passo 3**: Toque em **Substituir** ou **Mesclar** (o pacote não traz fotos).
- **Passo 4**: Toque em **Reabrir o app**.
- **Resultado esperado**: O acervo está acessível, mas as fotos que estavam no aparelho ainda não estão no app. Cada foto ausente será sinalizada em todas as superfícies (miniaturas, detalhe, galeria) com o ícone **Foto ausente**. Para recuperá-las, gere um pacote manual (ver abaixo).

#### Para recuperação completa com fotos (pacote manual)

Use o pacote gerado manualmente (backup completo) quando precisar das fotos:
- **Passo 1**: Gere um pacote manual em **Ajustes → Backup e restauração → Criar backup**.
- **Passo 2**: Transfira o arquivo `.zip` para outro aparelho ou para a nuvem.
- **Passo 3**: No aparelho destino, toque em **Ajustes → Backup e restauração → Restaurar backup** e escolha o pacote manual.
- **Passo 4**: Toque em **Substituir** para substituir todo o acervo, ou **Mesclar** para acrescentar itens novos.
- **Passo 5**: Toque em **Reabrir o app**.
- **Resultado esperado**: O acervo está completo com todas as fotos. Se algumas fotos ainda estiverem ausentes (por exemplo, se o pacote foi gerado sem elas ou se houve corrupção), elas continuarão sinalizadas como **Foto ausente** e o aviso de restauração incompleta permanecerá visível até que um novo pacote manual seja gerado.

#### Diferenças entre backup automático e pacote manual

| Aspecto | Backup automático do Android | Pacote manual (app) |
|---|---|---|
| Banco de dados | ✅ Copiado | ✅ Incluso |
| Fotos do acervo | ❌ **Não incluso** | ✅ Incluso (arquivos `images`) |
| Manifestos e CSV/JSON | ❌ Não aplicável | ✅ Incluído |
| Integridade validada | Pela restauração do sistema | ✅ Validada (hash, checksum, contagens) |
| Sinalização de fotos ausentes | Apagado (não há fotos) | ✅ Sinalizado em todas as superfícies |

#### Perguntas frequentes

**P**: As fotos sumiram após o backup automático do Android?
**R**: Sim. O Android faz backup apenas do banco de dados. Para ter as fotos, use sempre o pacote manual gerado pelo app.

**P**: O que acontece se restaurar apenas o backup automático e depois gerar um novo pacote manual?
**R**: O aviso de restauração incompleta permanecerá até que um pacote manual completo seja aplicado. As fotos ausentes continuarão sinalizadas e podem ser recuperadas gerando e aplicando um pacote manual.

### Problemas comuns (atualizada)

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Fotos não aparecem após restaurar backup do Android | backup automático não leva fotos | use o pacote do app |
| App fecha ao restaurar | banco fechado durante a troca | reabra o app (**Reabrir o app**) |
| “Formato não suportado” | pacote de versão mais nova | atualize o app |
| Fotos ausentes após restauração manual | fotos não incluídas no pacote ou corrupção | gere um novo pacote manual |

---

# 30. Relatórios

<!-- help
tela: settings/reports
-->


> **Tela**: `settings/reports` · **Arquivo**: `feature/reports/ReportsScreen.kt` · **Acesso**: Ajustes → Relatórios · **Capturas**: `capturas/30-relatorios.png`, `capturas/30b-salvar-relatorio.png`, `capturas/30c-relatorio-gerado.png`, `capturas/30d-relatorio-csv.png`, `capturas/30e-relatorio-xlsx.png`

<div class="fig-row">
<figure>
<img src="capturas/30-relatorios.png" alt="Relatorios">
<figcaption>Figura 30.1 — Relatórios</figcaption>
</figure>

<figure>
<img src="capturas/30b-salvar-relatorio.png" alt="Seletor de destino do relatorio">
<figcaption>Figura 30.2 — Seletor do sistema com o nome sugerido `colecao-inventario-AAAAMMDD-HHMMSS.pdf`</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/30c-relatorio-gerado.png" alt="Relatorio PDF gerado">
<figcaption>Figura 30.3 — PDF gerado: arquivo e «6 exemplares · 1 páginas»</figcaption>
</figure>

<figure>
<img src="capturas/30d-relatorio-csv.png" alt="Relatorio CSV gerado">
<figcaption>Figura 30.4 — CSV gerado: resumo só com a contagem de exemplares</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/30e-relatorio-xlsx.png" alt="Relatorio XLSX gerado">
<figcaption>Figura 30.5 — XLSX gerado, também sem contagem de páginas</figcaption>
</figure>
</div>

### Finalidade

Gerar o **inventário** do acervo no próprio aparelho, sem conexão, em PDF, CSV ou XLSX. A mesma tela é o hub dos seis relatórios analíticos descritos no capítulo 38.

### Como acessar

**Ajustes** → **Relatórios**.

### Identificação visual

Título **Relatórios**, texto explicativo, seletor **Formato**, botão **Exportar inventário** e
mensagens de andamento/resultado.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Formato** | seletor | corpo | **PDF**, **CSV** ou **XLSX** | formato escolhido |
| **Exportar inventário** | botão | corpo | abre o destino e gera | arquivo gravado |
| **Voltar** | botão | topo | retorna aos Ajustes | — |
| **Inventário gerado** | diálogo | corpo | mostra o nome do arquivo | — |
| **Fechar** | botão | diálogo | fecha | — |

### Como utilizar

1. Escolha o **Formato**.
2. Toque em **Exportar inventário**.
3. Escolha onde salvar no seletor do sistema e confirme.
4. Confira o diálogo «Inventário gerado» com o nome do arquivo.

O conteúdo dos três arquivos é o mesmo inventário, com as colunas **Código**, **Modelo**,
**Variante**, **Condição** e **Fotos**:

```text
Código      Modelo                    Variante        Condição  Fotos
HW-000002   Dodge Charger 1970        Laranja         SEALED    0
HW-900002   Ford GT40 1966            Azul            SEALED    0
HW-900001   Ford Mustang 1965         Vermelho        SEALED    0
HW-000001   Nissan Skyline GT-R R34   Azul            SEALED    1
HW-000004   Nissan Skyline GT-R R34   Azul            SEALED    0
HW-000003   Pontiac Firebird 1968     não informado   SEALED    0
Total de exemplares: 6
```

No PDF o total aparece como «Total de exemplares: 6»; no CSV e no XLSX o total não é escrito —
só as linhas. O CSV é gravado com BOM e quebras CRLF, e o XLSX traz uma planilha chamada
**Inventário** com esses mesmos valores como texto.

O PDF e o XLSX incluem ainda o recorte de raridades (capítulo 32). No PDF ele vem depois do
inventário, em três seções: **Raridades - resumo**, **Raridades - por variante** e
**Raridades - pendentes**. O resumo fecha com a frase «Cada variante é contada uma vez por
tipo; os totais gerais não somam tipos». No XLSX são três planilhas com o mesmo conteúdo:
**Raridades**, **Por variante** e **Pendentes**. O CSV não tem esse recorte além das colunas
de raridade por exemplar.

O CSV traz as colunas `codigo_interno`, `modelo`, `fabricante`, `variante`, `condicao` e as
quatro de raridade: `raridades`, `raridade_situacao`, `raridade_fonte` e `error_cars`.
As três primeiras descrevem a variante do exemplar; `error_cars` lista os Error Cars do
próprio exemplar. Os valores saem vazios quando não há classificação, e a situação sai no
vocabulário do importador (`confirmada`, `informada`, `pendente`, `contestada`).

Este CSV é também um arquivo de importação: para reimportar, não é preciso renomear nem
acrescentar coluna. `error_cars` e `variante` são lidas e ignoradas — a variante é resolvida
pelo modelo, e Error Car continua manual na ficha do exemplar.

O CSV de exemplo em `exemplos/inventario-exemplo.csv` foi capturado antes da decisão D-10 e
mantém o cabeçalho antigo; um arquivo gerado hoje sai com o cabeçalho acima.

Os três arquivos gerados nesta sessão estão preservados em `exemplos/inventario-exemplo.pdf`,
`exemplos/inventario-exemplo.csv` e `exemplos/inventario-exemplo.xlsx`.

### Regras e validações

- O conteúdo é o **inventário de exemplares**; não há outros tipos de relatório.
- PDF informa páginas; CSV e XLSX não.
- As colunas são fixas: código interno, modelo, variante, condição e número de fotos.
- A coluna **Condição** sai com o código interno em maiúsculas (`SEALED`, `LOOSE`, …), não com o
  rótulo em português que a tela mostra.
- **Raridades:** `raridades` e `error_cars` trazem os códigos dos tipos separados por `;`
  (`TH`, `STH`, `CHASE`). `raridade_situacao` traz a situação mais forte da variante e
  `raridade_fonte` traz `título|categoria` da fonte principal, no mesmo formato que o importador lê.
- A geração ocorre no aparelho, sem internet.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Gerando inventário…» | durante a geração | aguarde |
| «Não foi possível gerar o inventário» | falha | tente outro destino/formato |
| «Inventário gerado» | sucesso | — |
| «Geração cancelada» | seletor fechado sem destino | toque em **Exportar inventário** de novo |

### Dicas

- Use CSV para abrir em planilha e PDF para arquivar/imprimir.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Relatório vazio | nenhum exemplar possuído | cadastre unidades |
| Todos os itens importados viraram pendência | CSV sem `cor_principal`/`ano_lancamento` | preencha os campos ou complete em **Incompletos** |
| Coluna digitada errada não aparece em lugar nenhum | coluna desconhecida é ignorada | corrija o cabeçalho e importe de novo |
| Condição aparece em inglês | o relatório usa o código interno | considere `SEALED` = **Lacrado**, `LOOSE` = **Solto** |
| Esperava “11 relatórios” | documento antigo | o app gera o inventário nos 3 formatos |

---

# 31. Importação

<!-- help
tela: settings/import
-->


> **Tela**: `settings/import` · **Arquivo**: `feature/transfer/ImportScreen.kt` · **Acesso**: Ajustes → Importar planilha · **Capturas**: `capturas/31-importacao.png`, `capturas/31b-previa-com-erros.png`, `capturas/31c-importacao-concluida.png`

<div class="fig-row">
<figure>
<img src="capturas/31-importacao.png" alt="Importacao">
<figcaption>Figura 31.1 — Importação</figcaption>
</figure>

<figure>
<img src="capturas/31b-previa-com-erros.png" alt="Previa de CSV com erros">
<figcaption>Figura 31.2 — Prévia de um CSV com 9 linhas, 7 inválidas e 1 duplicata</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/31c-importacao-concluida.png" alt="Importacao concluida">
<figcaption>Figura 31.3 — «2 exemplares importados · 1 pulados por duplicata»</figcaption>
</figure>
</div>

### Finalidade

Importar um arquivo **CSV** com pré-visualização de válidas, inválidas e duplicatas antes de
gravar.

### Como acessar

**Ajustes** → **Importar planilha**.

### Identificação visual

Título **Importar**, texto explicativo, botão **Escolher arquivo CSV** e, após a leitura,
cartão **Pré-visualização** com resumo e ações.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Escolher arquivo CSV** | botão | corpo | abre o seletor | leitura do arquivo |
| **Voltar** | botão | topo | retorna aos Ajustes | — |
| **Pré-visualização** | cartão | corpo | mostra total/válidas/inválidas/duplicatas | — |
| **Salvar relatório de erros** | botão | cartão | grava CSV de erros | arquivo |
| **Importar válidas** | botão | cartão | grava as linhas válidas | «Importação concluída» |
| **Fechar** | botão | diálogo | fecha | — |

### Como utilizar

1. Toque em **Escolher arquivo CSV** e selecione o arquivo.
2. Confira o resumo: «Total: N · Válidas: N · Inválidas: N · Duplicatas: N».
3. Opcionalmente, salve o relatório de erros.
4. Toque em **Importar válidas**.
5. Leia o resultado: «N exemplares importados · N pulados por duplicata».

### Exemplos

CSV com cabeçalho `fabricante;modelo;escala` (ou vírgula) e duas linhas válidas →
«Total: 2 · Válidas: 2 · Inválidas: 0 · Duplicatas: 0» → «2 exemplares importados».

CSV de teste desta documentação (9 linhas, uma coluna desconhecida `cor_errada`):
«Total: 9 · Válidas: 2 · Inválidas: 7 · Duplicatas: 1» → «2 exemplares importados ·
1 pulados por duplicata». O arquivo de erros gravado tinha:

```text
linha,campo,codigo,mensagem,valor_informado
3,fabricante,E001,Campo obrigatório vazio,
4,modelo,E001,Campo obrigatório vazio,
5,condicao,E004,Valor fora do domínio,novo
6,data_aquisicao,E003,Data inválida,31/02/2026
7,preco,E002,Número inválido,abc
8,codigo_interno,E005,Código interno duplicado,HW-000001
9,localizacao,E007,Hierarquia inválida (use > entre níveis),Caixa >> Prateleira
```

Os arquivos usados estão em `exemplos/importacao-com-erros.csv` (entrada) e
`exemplos/import-erros.csv` (relatório de erros gravado pelo app).

### Regras e validações

- Formato aceito: CSV com cabeçalho. Colunas conhecidas incluem fabricante, marca, modelo,
  escala, série, coleção, cor principal, condição, código interno, preço, frete, desconto,
  loja, localização e observações.
- **Fabricante** e **modelo** são obrigatórios.
- O que é gravado: fabricante, marca, modelo, veículo real (marca + modelo), série, coleção
  (com subcoleções por `>`), cores principal e secundárias (separadas por `;`), localização
  (hierarquia por `>`, até compartimento) e todos os dados de aquisição.
- **Data de aquisição:** se houver preço, frete, desconto, loja, vendedor ou moeda, a data é
  obrigatória; sem ela a linha é recusada com `E009` em vez de perder os valores.
- **Veículo real:** informe marca e modelo (ex.: `Nissan Skyline`). Uma palavra só, ou ano sem
  veículo, é recusado com `E010`.
- Entidades auxiliares com o mesmo nome são reaproveitadas; nomes arquivados não são
  reativados. A pré-visualização estima quantos fabricantes, modelos, variantes, cores,
  séries, coleções, marcas, veículos reais e locais serão criados.
- A importação não cria movimentação de localização; a localização informada é o estado
  inicial do exemplar.
- Condição aceita: lacrado, solto, danificado, restaurado, incompleto. O código do domínio
  (`SEALED`, `LOOSE`, `DAMAGED`, `RESTORED`, `INCOMPLETE`) também é aceito, porque é o que o CSV
  exportado traz.
- **Raridades no CSV:** três colunas opcionais — `raridades` (tipos separados por `;`, por nome
  ou código), `raridade_situacao` (`confirmada`, `informada`, `pendente`, `contestada`; ausente
  vale `informada`) e `raridade_fonte` (`título|categoria|referência`; categorias: `oficial`,
  `distribuidor`, `publicacao`, `colecionador`, `usuario`, `outra`).
- **Confirmar exige fonte:** `raridade_situacao=confirmada` só é aceita com fonte `oficial`,
  `distribuidor` ou `publicacao` e título preenchido. Sem isso a linha é recusada com `E021` e
  nenhuma classificação dela é gravada.
- **Tipo de raridade:** o tipo precisa existir e estar ativo em **Ajustes → Dados da coleção →
  Tipos de raridade**. Tipo desconhecido dá `E023`; tipo desativado dá `E024`; Error Car
  (`E025`) não entra por CSV, porque depende de um exemplar e é registrado na ficha dele.
- **Uma situação por linha:** a situação e a fonte valem para todos os tipos daquela linha.
  Para situações diferentes por tipo, ajuste depois na ficha da variante.
- **Reimportar não duplica:** a classificação é única por tipo e variante; a situação só sobe
  (por exemplo, de informada para confirmada) e a fonte nova é acrescentada.
- Linhas inválidas não são gravadas; duplicatas são puladas e contadas.
- A gravação só ocorre após a pré-visualização.
- Duplicata também entra na contagem de **inválidas**; no exemplo, 1 duplicata dentro 7 inválidas.
- O relatório de erros é um CSV com as colunas `linha`, `campo`, `codigo`, `mensagem` e
  `valor_informado`, com códigos `E001` (obrigatório vazio), `E002` (número inválido), `E003`
  (data inválida), `E004` (fora do domínio), `E005` (código duplicado), `E007` (hierarquia de
  localização inválida), `E009` (aquisição sem data), `E010` (veículo real incompleto) e, para
  raridades, `E020` (situação desconhecida), `E021` (confirmada sem fonte elegível), `E022`
  (fonte sem título), `E023` (tipo desconhecido), `E024` (tipo desativado) e `E025` (tipo de
  Error Car) e `E026` (contestada sem fonte).
- **Planilha XLSX/XLSM:** o app lê a primeira aba; abas adicionais são ignoradas com aviso.
  Aceita até 10.000 linhas e arquivo compactado de até 20 MB. Um pacote acima desses limites é
  recusado com `E012` e **nada é importado**. Macros de `.xlsm` são ignoradas e nunca executadas.
- **Recusa de planilha:** o pacote pode ser recusado antes da pré-visualização, sem gravar
  nada. Além de `E012` (acima do limite), há `E011` (pacote com DTD/entidade — arquivo inseguro),
  `E013` (pacote inválido ou truncado) e `E014` (estrutura inválida). Nos quatro casos, escolha
  outro arquivo: corrija/reexporte a planilha ou divida-a em partes menores.
- Colunas desconhecidas são **ignoradas sem aviso na tela**: o texto de apresentação promete
  «o motivo de cada erro», mas a pré-visualização mostra só os totais; os motivos ficam no
  arquivo de erros.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Lendo o arquivo…» | leitura | aguarde |
| «Não foi possível importar» | erro de leitura/gravação | confira o CSV |
| «Importação concluída» | sucesso | — |
| «N exemplares importados · N pulados por duplicata» | resultado | — |
| — (sem mensagem) | ao salvar o relatório de erros | o arquivo é gravado sem confirmação na tela; confira no seletor de arquivos |

### Dicas

- Exporte um CSV pelo próprio app para usar como modelo de cabeçalho.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Todas inválidas | falta fabricante/modelo | corrija o CSV |
| Planilha XLSX não abre | arquivo corrompido ou formato não suportado (`.xls`/`.ods`) | reexporte como `.xlsx` ou salve como CSV |
| Planilha recusada com E011/E012/E013/E014 | arquivo inseguro, grande demais, inválido ou profundo | escolha outro arquivo: reexporte a planilha ou divida-a; nada foi importado |
| Duplicatas não importadas | já existem no acervo | comportamento esperado |

---

# 32. Dados da coleção

<!-- help
tela: settings/data
cobre: settings/rarity-types
-->


> **Tela**: `settings/data` · **Arquivo**: `feature/settings/DataControlScreen.kt` · **Acesso**: Ajustes → Dados da coleção · **Capturas**: `capturas/32-dados-da-colecao.png`

<div class="fig-row">
<figure>
<img src="capturas/32-dados-da-colecao.png" alt="Dados da colecao">
<figcaption>Figura 32.1 — Dados da colecao</figcaption>
</figure>
</div>

### Finalidade

Exportar tudo em formato aberto (banco, fotos, JSON e CSV) e excluir todos os dados do
aparelho com confirmação dupla.

### Como acessar

**Ajustes** → **Dados da coleção**.

### Identificação visual

Título **Dados da coleção**, texto explicativo, **O que está no aparelho** com contagens,
**Exportar tudo** e **Excluir todos os dados**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Exportar tudo** | botão | corpo | grava pacote aberto | «Exportação concluída» |
| **Excluir todos os dados** | botão | corpo | inicia exclusão | primeira confirmação |
| **Exportar antes de excluir** | botão | confirmação | exporta e segue | — |
| **Continuar** | botão | confirmação | avança | segunda confirmação |
| **Excluir definitivamente** | botão | confirmação final | apaga | «Dados excluídos» |
| **Cancelar** | botão | confirmação | cancela | — |
| **Voltar aos Ajustes** | botão | resultado | retorna | — |
| **Fechar** | botão | resultado | fecha | — |
| **Voltar** | botão | topo | retorna aos Ajustes | — |

### Como utilizar

1. Para exportar, toque em **Exportar tudo**, escolha o destino e confirme.
2. Para excluir, toque em **Excluir todos os dados**.
3. Leia o aviso, considere **Exportar antes de excluir** e toque em **Continuar**.
4. Na última confirmação, toque em **Excluir definitivamente**.

### Exemplos

Exportação do exemplo: «Pacote de 478 KB gravado no local escolhido. Guarde-o fora do aparelho.»

### Tipos de raridade

**Ajustes** → **Dados da coleção** → **Tipos de raridade** (`settings/rarity-types`) lista o
catálogo local de tipos, agrupado por família. O usuário cria tipos próprios, renomeia,
desativa e exclui apenas tipos sem uso; os 17 tipos predefinidos podem ser desativados, não
excluídos. Desativar um tipo não apaga as classificações existentes.

### Regras e validações

- A exportação usa o mesmo pacote do backup (banco, fotos, JSON e CSV).
- A exclusão remove registros e fotos; **não há como desfazer**.
- São duas confirmações; a segunda é explícita.
- Exportar antes de excluir é oferecido, não obrigatório.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Não há dados no aparelho.» | acervo vazio | — |
| «Exportando dados…», «Excluindo dados…», «Excluindo fotos restantes…» | exportação/exclusão | aguarde; mantenha o app aberto até terminar |
| «Exportação concluída» | sucesso | guarde o arquivo |
| «Dados excluídos» | exclusão concluída | — |
| «Não foi possível gravar a exportação. Nada foi apagado.» | falha | tente outro destino |
| «A exclusão não terminou. Tente de novo para remover o que restou.» | falha parcial | repita |
| «Excluir todos os dados?» / «Última confirmação» | antes de apagar | leia e confirme |

### Dicas

- Exporte antes de excluir; o pacote permite reconstruir o acervo.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Exportação falha | destino sem permissão/espaço | escolha outra pasta |
| Dados “voltaram” | restauração/backup do Android | desative o backup automático ou limpe de novo |

---

# 33. Sobre

<!-- help
tela: settings/about
-->


> **Tela**: `settings/about` · **Arquivo**: `feature/settings/AboutScreen.kt` · **Acesso**: Ajustes → Sobre o app · **Capturas**: `capturas/33-sobre.png`

<div class="fig-row">
<figure>
<img src="capturas/33-sobre.png" alt="Sobre">
<figcaption>Figura 33.1 — Sobre</figcaption>
</figure>
</div>

### Finalidade

Mostrar versão, código de build, data de compilação e pacote instalado, além de um resumo do
aplicativo.

### Como acessar

**Ajustes** → **Sobre o app**.

### Identificação visual

Título **Sobre**, texto de apresentação, «Versão X (build Y)», «Compilado em …» e
«Pacote: …».

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Voltar** | botão | topo | retorna aos Ajustes | — |
| **Versão … (build …)** | texto | corpo | versão instalada | — |
| **Compilado em …** | texto | corpo | data do build | — |
| **Pacote: …** | texto | corpo | applicationId | — |

### Como utilizar

1. Abra **Sobre o app** para conferir a versão antes de relatar um problema.

### Exemplos

«Versão 0.1.0-debug (build 1)», «Compilado em 22/11/2026 11:48»,
«Pacote: br.com.diecastcollector.debug» (no build de debug).

### Regras e validações

- Os valores são lidos da instalação; não são editáveis.

### Mensagens e situações especiais

- Nenhuma mensagem própria; a tela é informativa.

### Dicas

- Informe versão e pacote ao relatar um defeito.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Versão diferente da manual | build mais novo/antigo | confira o commit documentado |

---

# 34. Privacidade

<!-- help
tela: settings/privacy
-->


> **Tela**: `settings/privacy` · **Arquivo**: `feature/settings/PrivacyPolicyScreen.kt` · **Acesso**: Ajustes → Política de privacidade · **Capturas**: `capturas/34-privacidade.png`

<div class="fig-row">
<figure>
<img src="capturas/34-privacidade.png" alt="Privacidade">
<figcaption>Figura 34.1 — Privacidade</figcaption>
</figure>
</div>

### Finalidade

Explicar, em texto fixo, que os dados ficam no aparelho e o que o aplicativo não coleta.

### Como acessar

**Ajustes** → **Política de privacidade**.

### Identificação visual

Título **Privacidade** e texto corrido em várias seções.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Voltar** | botão | topo | retorna aos Ajustes | — |
| texto da política | texto | corpo | informações de privacidade | — |

### Como utilizar

1. Leia o texto; ele não depende de internet nem de aceite.

### Exemplos

Trechos exibidos: «Seus dados ficam apenas neste aparelho.»; «O app não tem cadastro, login,
anúncio, telemetria nem chamada de rede para servidores próprios.»; a câmera só é usada quando
você escolhe tirar ou anexar uma foto.

### Regras e validações

- O texto é fixo no app; não é carregado de servidor.
- Desinstalar remove os dados, salvo backup do sistema Android.

### Mensagens e situações especiais

- Nenhuma mensagem própria.

### Dicas

- Combine com o capítulo 32 (Dados da coleção) para exportar antes de desinstalar.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Texto cortado | rolagem | role a tela |

---

# 35. Exemplo completo: Nissan Skyline GT-R R34

<!-- help
assunto: true
-->


> **Tela**: exemplo transversal · **Acesso**: capítulos 8–15 e 25 · **Capturas**: `capturas/07-catalogo-com-miniatura.png`, `capturas/15b-detalhe-exemplar-aquisicao.png`, `capturas/17c-detalhe-colecao-com-item.png`, `capturas/05b-painel-com-dados.png`, `capturas/25-financeiro.png`

<div class="fig-row">
<figure>
<img src="capturas/05b-painel-com-dados.png" alt="Painel com dados">
<figcaption>Figura 35.1 — Painel com dados</figcaption>
</figure>

<figure>
<img src="capturas/15-detalhe-exemplar.png" alt="Detalhe exemplar">
<figcaption>Figura 35.2 — Detalhe exemplar</figcaption>
</figure>
</div>
<div class="fig-row">
<figure>
<img src="capturas/25-financeiro.png" alt="Financeiro">
<figcaption>Figura 35.3 — Financeiro</figcaption>
</figure>
</div>

### Finalidade

Mostrar o mesmo registro aparecendo no catálogo, no detalhe, na coleção, no painel e no
financeiro, com números que o leitor pode recalcular.

### Como acessar

Execute o roteiro do capítulo 3 usando os valores abaixo.

### Identificação visual

O registro aparece como `Nissan Skyline GT-R R34` no catálogo, `HW-000001` no detalhe e
`Skyline 2025` na coleção.

### Dados do exemplo

| Campo | Valor |
|---|---|
| Fabricante | `Hot Wheels` |
| Modelo | `Nissan Skyline GT-R R34` |
| Escala | `1:64` |
| Cor principal | `Azul` |
| Ano | `2025` |
| Condição | `Lacrado` |
| Código interno | `HW-000001` (gerado) |
| Localização | `Caixa 12` |
| Preço pago | `R$ 19,90` |
| Frete | `R$ 4,50` |
| Desconto | `R$ 0,00` |
| Custo total | `R$ 24,40` |
| Avaliação | `R$ 45,00` em `22/11/2026`, fonte `colecionador` |
| Coleção | `Skyline 2025`, 1 unidade esperada |

### Como utilizar

1. Cadastre fabricante e modelo (capítulo 8).
2. Crie a variante azul 2025 e o primeiro exemplar (capítulo 9).
3. No detalhe, registre aquisição e avaliação (capítulo 15).
4. Crie a localização e mova o exemplar (capítulos 26 e 15).
5. Crie a coleção e adicione o item (capítulos 16–17).
6. Confira painel e financeiro (capítulos 5 e 25).

### Exemplos de conferência

- Catálogo: «Hot Wheels · 2025 · 1 exemplar».
- Detalhe: «Custo total: R$ 24,40»; «Valor estimado atual: R$ 45,00».
- Coleção: «100%», «1 de 1 unidades».
- Painel (Figura 35.1, com o acervo completo do manual): `6` Exemplares, `5` Modelos,
  `5` Variantes, `1` Fabricante, `0` Séries, `1` Coleção, `1` Variante repetida,
  `1` Na lista de desejos, Investido `R$ 44,30`, Estimado `R$ 45,00`, Diferença `R$ 0,70`.
- Financeiro (Figura 35.3): Investido `R$ 44,30`, Estimado `R$ 45,00`, Diferença `R$ 0,70`,
  Custo médio `R$ 22,15`; Gastos por fabricante `Hot Wheels R$ 44,30`.

### Regras e validações

- O investido usa preço + frete − desconto.
- O estimado usa a avaliação mais recente.
- A diferença é estimativa, não lucro realizado.
- Ao cadastrar um segundo exemplar igual, o painel passa a **2 exemplares** e a
  **1 variante repetida**; a variante continua uma só.

### Mensagens e situações especiais

- Se o painel mostrar «1 exemplar(es) sem avaliação ficam de fora da estimativa», o segundo
  exemplar está sem avaliação — é o comportamento esperado.

### Dicas

- Use este exemplo como teste após restaurar um backup.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Valores diferentes | frete/desconto ou avaliação diferente | reconfira os campos |
| Coleção em 0% | item não adicionado ou variante não possuída | adicione o item correto |

## Revisões do manual

| Data | O que mudou |
|---|---|
| 06/12/2026 | *28*: cartão **Diagnóstico** documentado — situação, **Exportar diagnóstico**, o que é e o que não é registrado, limites (4 arquivos, 512 KiB, 2 MiB, 14 dias), limitação de ANR e exclusão do backup (spec 015). |
| 03/12/2026 | Capa e linha **Referência** passam a citar o carimbo de geração (commit e data do `manifest.json`) no lugar da data fixa «árvore de trabalho 28/11/2026» (DG-04). |
| 28/11/2026 | *5*: datas exibidas em `dd/mm/aaaa`; *8*: campos abrem vazios, sugestões só depois de digitar e o cartão de sugestões fecha ao escolher; *13* e *15*: teclado numérico decimal em preço, frete e desconto; *15*, *21*, *22* e *28*: capturas regeradas com a Aparência (claro/escuro) e a negociação de qualquer exemplar; *5*, *8*, *9*, *11*, *12*, *13*, *18*, *24* e *26*: capturas do Painel e dos formulários regeradas com o layout atual. |
| 22/11/2026 | Capturas regeradas após a renomeação para **Diecast Collector**. |

# 36. Tela do modelo

<!-- help
tela: catalog/model/{modelId}/detail
-->


> **Tela**: `catalog/model/{modelId}/detail` · **Arquivo**: `feature/catalog/ModelDetailScreen.kt` · **Acesso**: toque no cartão da variante no **Catálogo**; **Ver modelo** na lista de exemplares · **Capturas**: nenhuma (tela posterior às capturas de 22/11/2026, registrada em `LIMITACOES_DOCUMENTACAO.md`)

### Finalidade

Reunir, em uma tela só, tudo o que pertence ao **modelo** — a identidade do veículo — e as
variantes que você coleciona dele, com os acessos para editar, criar variante e cadastrar
exemplar sem passar pelo acervo inteiro.

### Como acessar

- No **Catálogo**, toque no cartão de uma variante: a tela abre com o modelo daquela variante
  e destaca a variante de origem («Aberta do acervo»).
- Na **lista de exemplares**, toque em **Ver modelo**.

### Identificação visual

No topo, o nome do modelo e o botão **Editar modelo** (ausente quando o modelo está
arquivado). Abaixo, a linha de contagem («N variantes · N exemplares») e os dados do modelo:
**Fabricante**, **Escala**, **Veículo real** e, quando informados, **Carroceria**, **Material**,
**País de fabricação** e **Observações**. O corpo lista um cartão por variante.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| nome do modelo | título | topo | identifica o modelo aberto | — |
| **Editar modelo** | botão | topo, ao lado do nome | abre a edição do modelo | tela Edição de modelo |
| «N variantes · N exemplares» | indicador | topo, sob o nome | mostra quantas variantes e quantos exemplares o modelo tem | — |
| «Modelo arquivado — somente leitura.» | aviso | topo | informa que o modelo está arquivado | nenhuma ação de escrita aparece |
| **Fabricante**, **Escala**, **Veículo real** | linha de dado | topo | mostram o dado cadastrado | «não informado» quando vazio |
| **Carroceria**, **Material**, **País de fabricação**, **Observações** | linha de dado | topo | aparecem só quando há dado | — |
| cartão da variante | item de lista | corpo | abre a lista de exemplares da variante | tela Exemplares |
| miniatura da variante | imagem | cartão | mostra a foto principal, quando existe | — |
| cor da variante | título do cartão | cartão | identifica a variante | «não informado» quando vazia |
| «Aberta do acervo» | marcador | cartão | indica a variante que veio do Catálogo | — |
| **Editar variante** | botão | cartão | abre a edição da variante | tela Edição de variante |
| **+ Exemplar** | botão | cartão | inicia o cadastro de uma unidade | tela Adicionar exemplar |
| **Criar variante** | botão | corpo, quando não há variante | inicia o cadastro de variante | tela Formulário de variante |

### Como utilizar

1. Toque no cartão de uma variante no **Catálogo** para chegar ao modelo dela.
2. Use **Editar modelo** para corrigir fabricante, escala, veículo real ou observações.
3. Toque no corpo do cartão de uma variante para abrir os exemplares dela.
4. Use **Editar variante** para corrigir cor, série, ano e demais dados da variante.
5. Use **+ Exemplar** para registrar uma unidade nova daquela variante.
6. Sem nenhuma variante, use **Criar variante** para começar.

### Exemplos

No roteiro do capítulo 3, tocar no cartão «Nissan Skyline GT-R R34 · Azul · 2025» no Catálogo
abre a tela do modelo com a linha «1 variante · 1 exemplar» (ou mais, conforme as unidades
registradas) e o cartão da variante «Azul» marcado com «Aberta do acervo».

### Regras e validações

- A variante de origem só é destacada quando a tela foi aberta pelo cartão do Catálogo; aberta
  por **Ver modelo**, nenhum cartão recebe o marcador.
- Modelo arquivado é somente leitura: **Editar modelo**, **Editar variante** e **+ Exemplar**
  não aparecem, e o aviso de arquivamento fica visível.
- Campo opcional vazio aparece como «não informado», nunca em branco.
- Abrir o corpo do cartão leva à lista de exemplares; os botões do cartão têm alvos próprios e
  não disparam essa navegação.
- Modelo ausente (removido enquanto a tela estava aberta) mostra «Modelo não encontrado» com o
  caminho de volta.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhuma variante ainda» | modelo sem variante | toque em **Criar variante** |
| «Modelo arquivado — somente leitura.» | modelo arquivado | desarquive antes de editar |
| «Modelo não encontrado» | o modelo não existe mais | volte ao acervo e escolha outro |
| «Aberta do acervo» | cartão da variante de origem | — |
| «não informado» | campo opcional vazio | preencha na edição, se quiser |

### Dicas

- A tela do modelo é o atalho para trabalhar uma variante por vez sem voltar ao Catálogo.
- **Ver modelo** na lista de exemplares evita procurar o cartão no acervo.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Não encontro **Editar modelo** | modelo arquivado | desarquive o modelo e volte |
| O cartão apertado abriu a lista de exemplares | toquei no corpo do cartão | use os botões do cartão para editar ou cadastrar |
| Nenhum cartão está marcado | abri por **Ver modelo** | o destaque só existe vindo do Catálogo |

### Assuntos relacionados

- [6. Catálogo](#6-catalogo)
- [11. Edição de modelo](#11-edicao-de-modelo)
- [12. Edição de variante](#12-edicao-de-variante)
- [13. Adicionar exemplar](#13-adicionar-exemplar)
- [14. Lista de exemplares](#14-lista-de-exemplares)

---

# 37. Etiquetas e identificação

<!-- help
tela: labels
cobre: labelPreview, labelScan
-->


> **Tela**: `labels` · **Arquivo**: `feature/labels/LabelSelectionScreen.kt` · **Acesso**: ainda sem ponto de entrada no menu (chega no incremento 7 da spec 023) · **Capturas**: nenhuma (tela posterior às capturas de 22/11/2026)

### Finalidade

Preparar a impressão das etiquetas que identificam cada miniatura e cada localização. A
etiqueta leva um QR com só a identidade do registro e o código impresso: o QR identifica, não
descreve.

### Como acessar

A tela de seleção ainda não tem ponto de entrada no menu. Ela é aberta pelo código, com o
contexto de abertura opcional (`EX:<id>` do exemplar ou `LC:<id>` da localização).

### Identificação visual

Uma lista com caixa de marcação por item: nome e código impresso. Cada item marcado mostra a
quantidade de cópias. O rodapé fixo mostra o total de etiquetas e o botão **Prévia**.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| «N etiquetas» | indicador | rodapé | soma as cópias de todos os itens marcados | — |
| **Prévia** | botão | rodapé | monta a prévia da folha | tela Prévia |
| caixa de marcação | controle | linha | marca ou desmarca o item | o total muda |
| «Mais uma cópia» | botão | linha marcada | soma uma cópia do item | o total muda |
| «Menos uma cópia» | botão | linha marcada | tira uma cópia, até o mínimo de uma | o total muda |
| código do item | texto | linha | mostra o código impresso na etiqueta | — |
| aviso de repetição | aviso | topo da lista | informa que o mesmo registro veio de mais de uma entrada | as cópias são somadas |
| «A prévia simula papel claro.» | aviso | Prévia | explica que a folha é sempre clara | — |

### Como utilizar

1. Marque os itens que quer etiquetar.
2. Ajuste as cópias de cada item.
3. Toque em **Prévia** para ver a folha e exportar o PDF.
4. Na Prévia, **Ajustar** volta para a seleção sem perder o que já foi escolhido.

# 38. Relatórios analíticos

<!-- help
tela: settings/reports/composition
cobre: settings/reports/priciest, settings/reports/spending, settings/reports/duplicates, settings/reports/valuations, settings/reports/completion
-->

> **Tela**: `settings/reports/composition` e as cinco rotas irmãs · **Arquivo**: `feature/reports/` · **Acesso**: Ajustes → Relatórios → cartão do relatório · **Capturas**: nenhuma (telas posteriores às capturas de 22/11/2026)

### Finalidade

Apresentar seis leituras da coleção, sempre a partir dos dados locais e sem conexão: composição
por fabricante, série e escala; miniaturas mais caras; gastos por período; duplicatas
disponíveis; modelos mais valorizados; e coleção completa versus incompleta.

### Como acessar

**Ajustes** → **Relatórios** → toque no cartão do relatório desejado. A seta **Voltar** e o
voltar do sistema retornam ao hub de Relatórios.

### Interface da composição

Na tela **Coleção por fabricante, série e escala**, os filtros ficam em seções recolhíveis
(Fabricante, Série, Escala, Variante, Localização e Condição). O cabeçalho de cada seção mostra
a opção ativa e «1 selecionado»; toque no cabeçalho para expandir ou recolher sem perder a
seleção. Listas longas, como Variante, mostram 20 opções e o botão **Mostrar mais** revela o
restante. **Limpar filtros** fica sempre na área de filtros e só está ativo quando há filtro.
A nota de origem aparece depois da lista e antes de **Exportar relatório**.

### Interface das miniaturas mais caras

Na tela **Miniaturas mais caras**, os filtros também ficam em seções recolhíveis (inclusive
período e faixa de valor), com a opção ativa e «1 selecionado» no cabeçalho. Listas extensas
mostram 20 opções e **Mostrar mais**. **Base de valor** fica depois dos filtros e **Ordem**
depois da base; a nota de origem aparece depois do ranking e antes de **Exportar relatório**.
Valores ausentes aparecem com o motivo, sem virar R$ 0,00.

### Interface de Modelos mais valorizados

Na tela **Modelos mais valorizados**, o subtítulo «Valorização da coleção» acompanha o título.
O funil abre um painel de filtros com as oito dimensões atuais (Fabricante, Série, Escala,
Variante, Localização, Condição, Período pela data da avaliação atual e Faixa de valor atual
estimado), com «Mostrar mais», «Limpar filtros» e «Concluir»; o badge do funil mostra a
contagem de dimensões ativas (0 a 8). O **Resumo** mantém os seis indicadores de contagem,
em grade adaptada ao tamanho da tela e da fonte. **Ordenar por variação** usa dois chips de
largura igual: «Percentual» (padrão) e «Absoluto».

Cada cartão do ranking é um exemplar, com posição, foto, modelo, fabricante, série, escala,
valores, variação e a barra percentual. O cartão inicia recolhido e o chevron mostra os
dados complementares: variante, código interno, período, fonte e a linha da base. O toque no
corpo do cartão abre a ficha do exemplar. O ranking mostra os cinco primeiros exemplares;
**Ver todos (N)** e **Recolher** só mudam a exibição, sem alterar indicadores, posição,
exclusões nem exportação. A barra percentual é proporcional ao maior percentual positivo do
ranking; exemplares estáveis, desvalorizados ou com percentual não calculável ficam com o
trilho vazio e o texto indica o motivo. A **nota de origem** fica no fim da rolagem e a
barra fixa **Exportar relatório** abre os formatos PDF, CSV e XLSX, com PDF por padrão.

O que representa a valorização: a diferença entre o custo de aquisição (preço + frete −
desconto) e a avaliação atual estimada (última avaliação cadastrada, uma estimativa do
colecionador e não um preço de mercado). Ficam fora do ranking os exemplares sem avaliação,
sem valor de aquisição ou com datas inconsistentes, listados em **Fora do ranking** com o
motivo. Aquisição igual a zero tem variação absoluta, mas percentual «não calculável». Não há
somas financeiras nem percentual acumulado no Resumo.

### Interface de Coleção completa versus incompleta

Na tela de completude (card **Coleção completa versus incompleta** na lista de relatórios), o
cabeçalho traz o título curto **Completude**, em uma linha, com o funil e a ajuda. O nome completo
é usado no relatório exportado. O funil abre um painel com o filtro de situação: **Todas**, **Completa**,
**Incompleta**, **Sem definição** e **Dados insuficientes**. O badge do funil mostra 1 quando há
filtro ativo. O **Resumo** traz «Coleções analisadas», Completas, Incompletas, Sem definição e
Dados insuficientes, além de **Exemplares esperados** e **Exemplares adquiridos**; esses
números sempre consideram todas as coleções ativas, mesmo com filtro aplicado.

A **Completude geral** é calculada só com as coleções **Completa** e **Incompleta**: soma dos
exemplares adquiridos dividida pela soma dos exemplares esperados, arredondada para baixo e
em porcentagem inteira. Não é a média dos percentuais de cada coleção. Coleções «Sem
definição» e «Dados insuficientes» ficam fora; quando não há base, aparece «—» sem barra. A
barra de cada cartão representa o percentual real da coleção; quando o percentual não é
calculável, não há barra nem 0% ou 100% inventados.

**Ordenar por** tem dois chips: «Alfabética» (padrão) e «Maior percentual» (percentual nulo
por último). Cada coleção é um cartão recolhido que mostra nome, situação, percentual, «X de Y
exemplares», barra e quantos exemplares faltam. Toque no cartão ou no chevron para abrir os
detalhes: itens, unidades esperadas, adquiridas e faltantes, com as listas **Faltantes** e
**Adquiridos**. O botão **Abrir coleção** fica sempre no rodapé do cartão. As **séries sem
definição de itens esperados** ficam em uma seção recolhida, aberta por toque no cabeçalho,
sem percentual nem barra. A nota de origem fica no fim da rolagem e a barra fixa **Exportar
relatório** abre os formatos PDF, CSV e XLSX, com PDF por padrão, exportando todos os
resultados filtrados.

### Critérios de cálculo

- **População**: todos os exemplares entram nos relatórios, inclusive vendidos, trocados e
  arquivados. As saídas são identificadas à parte; por isso um total de relatório pode diferir
  do Financeiro, do Painel e de Duplicados, que contam só os exemplares possuídos.
- **Modelo, variante e exemplar**: um modelo distinto é contado por modelo; exemplares
  diferentes da mesma variante contam como exemplares, nunca como um modelo só.
- **Percentuais**: composição, comparação e valorização usam uma casa decimal, arredondada
  com meio para cima. Total zero mostra «Sem dados» ou «sem base de comparação», nunca 0%.
- **Ausência de valor**: custo de aquisição sem preço, avaliação ausente e itens sem
  definição aparecem com o motivo. Nenhum ausente vira R$ 0,00.
- **Estimativa**: a avaliação é sempre a última cadastrada, pela ordem de data e criação, e é
  exibida como estimativa do colecionador, nunca como preço de mercado. Variações negativas
  aparecem com sinal e texto.
- **Gastos**: a base são as aquisições de exemplares. O total é preço + frete − desconto,
  cada aquisição contada uma vez; vendas e trocas não são gasto. A comparação usa a janela
  imediatamente anterior de mesma duração; personalizado sem data inicial não compara.
- **Duplicatas**: só variantes com mais de um exemplar. Disponível é a oferta de troca, venda ou
  ambos; negociação ativa é mostrada separada e não é disponibilidade.
- **Completude**: usa a mesma regra de Coleções e do Painel, com as unidades previstas dos itens
  colecionáveis. Uma coleção é **Completa** quando os exemplares adquiridos alcançam os
  esperados; **Incompleta** quando faltam unidades; **Sem definição** quando não há itens
  previstos; **Dados insuficientes** quando há item apontando para alvo arquivado/ausente ou
  esperado 0 com outro item positivo. Exemplares duplicados não compensam modelos faltantes,
  porque a contagem é por item previsto. O percentual é inteiro, para baixo, e fica «—» quando
  não há exemplares esperados. Série do catálogo sem coleção não tem percentual nem barra.
- **Filtros**: cada relatório tem o próprio estado. Não existe filtro «Categoria» (não há campo
  no modelo) nem filtro «Situação do exemplar»; os filtros são combinados por E e «Limpar
  filtros» restaura o padrão do relatório.

### Limitações

Não há evolução histórica da completude: o relatório mostra o estado atual e informa «Evolução
histórica não disponível». Desejos e raridades não são base de valor nem de completude.

Fabricantes com nomes diferentes só em maiúsculas/minúsculas (por exemplo, «Hot Wheels» e
«hotweels») continuam como registros separados: o banco identifica cada fabricante por
`id` e o nome único diferencia maiúsculas de minúsculas. O relatório não funde registros
automaticamente.

# 40. Vitrine

<!-- help
tela: showcase
-->

> **Tela**: `showcase` (e `showcase?collectionId=...` quando aberta pela coleção) · **Arquivo**: `feature/showcase/ShowcaseScreen.kt` · **Acesso**: Catálogo → menu de três pontos → **Vitrine**; ou Detalhe de coleção → **Vitrine** · **Capturas**: nenhuma (tela posterior às capturas de 22/11/2026)

### Finalidade

Apresentar a coleção em tela cheia, uma foto principal por vez, em sequência automática,
para mostrar a alguém ou gravar vídeo. A vitrine é somente leitura: nada é editado,
movido ou apagado.

### Como acessar

- Pelo acervo inteiro: **Catálogo** → menu de três pontos → **Vitrine**.
- Por uma coleção: **Catálogo** → **Coleções** → toque na coleção → **Vitrine**.

### Identificação visual

A foto ocupa a área livre com o fundo do tema ao redor. Embaixo ficam a legenda
`fabricante · modelo · variante`, o contador «i de n» e os botões **Pausar**,
**Ocultar legenda** e **Sair**. As barras do sistema ficam ocultas durante a apresentação.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| foto principal | imagem inteira | centro | mostra o exemplar atual, sem corte | — |
| legenda | texto | rodapé | `fabricante · modelo · variante` | pode ser ocultada |
| **Pausar** / **Retomar** | botão | rodapé | para ou volta a sequência automática | «Pausada» aparece acima da legenda |
| **Ocultar legenda** / **Mostrar legenda** | botão | rodapé | esconde ou mostra a legenda | só a foto fica |
| **Sair** | botão | rodapé | encerra a vitrine | volta à tela de origem |

### Como utilizar

1. Abra a vitrine pela coleção ou pelo Catálogo.
2. Espere 4 segundos para a próxima foto ou toque na foto para avançar.
3. Arraste o dedo para a direita para voltar ao exemplar anterior.
4. Use **Pausar** para segurar uma foto, **Ocultar legenda** para mostrar só a imagem e
   **Sair** (ou o Voltar do sistema) para encerrar.

### Exemplos

Vitrine de uma coleção com 8 exemplares possuídos com foto: mostra «1 de 8» no primeiro e
avança a cada 4 segundos; depois do oitavo, volta ao primeiro. Sem nenhum exemplar com
foto, mostra «Nenhuma foto para mostrar» e **Sair**.

### Regras e validações

- Entram só exemplares possuídos (na estante) com foto principal: vendidos, trocados,
arquivados e exemplares sem foto ficam fora.
- A ordem é a da tela de origem (Catálogo ou itens da coleção).
- A legenda não mostra valores, localização nem notas.
- O intervalo é fixo em 4 segundos; pausar e despausar reinicia a espera.
- A tela fica ligada e as barras ocultas enquanto a vitrine está ativa e em primeiro plano;
ao ir para segundo plano ou sair, o aparelho volta ao comportamento normal.
- Chamadas, bloqueio de tela e segundo plano pausam a sequência e retomam no mesmo
exemplar; o app não bloqueia notificações nem chamadas.

### Mensagens e situações especiais

| Mensagem | Quando aparece | O que fazer |
|---|---|---|
| «Nenhuma foto para mostrar» | nenhum exemplar possuído com foto no escopo | volte e cadastre fotos ou escolha outra coleção |
| «Não foi possível carregar a vitrine» | falha ao ler o banco | toque em **Sair** e abra de novo |
| «Pausada» | sequência pausada ou interrompida pelo sistema | toque em **Retomar** |

### Dicas

- Ative o modo «Não perturbe» do aparelho para uma apresentação sem interrupções.
- Para mostrar uma coleção específica, abra a vitrine pelo detalhe dela.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Um exemplar não aparece | não está possuído ou não tem foto | confira a ficha do exemplar e anexe uma foto |
| A foto some e passa para a próxima | arquivo da foto não pôde ser carregado | verifique a foto na ficha do exemplar |
| A sequência não avança | vitrine pausada ou app em segundo plano | toque em **Retomar** e mantenha o app aberto |

---

# 41. Anúncios

<!-- help
tela: ads
cobre: ads/edit
-->

> **Tela**: `ads` (e `ads/edit` para gerar ou editar) · **Arquivo**: `feature/ads/AdsListScreen.kt` e `feature/ads/AdEditorScreen.kt` · **Acesso**: Catálogo → **Meus anúncios**; Detalhe do exemplar → **Gerar anúncio**; Duplicados → **Anúncio** ou **Anúncio em lote** · **Capturas**: nenhuma (tela posterior às capturas de 22/11/2026)

### Finalidade

Criar artes promocionais (JPEG vertical 1080×1920 ou quadrado 1080×1080) com os dados e
fotos de exemplares próprios disponíveis para venda ou troca, em anúncio individual ou em
lote. O anúncio guarda seu próprio estado comercial (Disponível, Reservado, Encerrado ou
Retirado). O encerramento por motivo integra o anúncio com a negociação existente: vendido
e trocado usam o fluxo de venda/troca; os demais motivos só mudam o anúncio.

### Como acessar

- **Catálogo** → atalho **Anúncios** → tela **Meus anúncios** → **Anúncio individual** ou **Anúncio em lote**.
- **Detalhe do exemplar** (possuído e disponível para venda/troca) → **Gerar anúncio**.
- **Duplicados** → **Anúncio** em um exemplar disponível; **Anúncio em lote** no topo.

### Identificação visual

O editor tem quatro etapas numeradas (Dados e foto; Preço e pagamento — ou **Troca** quando
todos os exemplares são só de troca; Retirada, contato e texto; Pré-visualização e arte) com
barra de progresso. A pré-visualização usa a mesma arte da imagem final. A lista **Meus anúncios** mostra cartões com título, preço, estado, data,
miniatura da arte e ações.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Gerar anúncio** | botão | Detalhe do exemplar | abre o editor já com o exemplar | dados da foto e do modelo preenchidos |
| **Anúncios** | atalho | Catálogo | abre **Meus anúncios**, a lista de anúncios salvos | lista local |
| **Continuar** | botão | editor | valida a etapa e avança | próxima etapa |
| **Voltar** | seta | cabeçalho do editor | volta uma etapa; na etapa 1, sai do editor | etapa anterior ou origem |
| **Cancelar** | botão | rodapé do editor (todas as etapas) | desiste do editor e volta à origem | confirmação se houver alterações não salvas |
| **Exibir retirada** | chave | etapa 3 | liga ou desliga a retirada na arte | campos de cidade, UF e referência |
| **Exibir contato** | chave | etapa 3 | liga ou desliga o contato na arte | campo de contato |
| **Preferências comerciais** | botão | etapa 3 | abre a folha de preferências | salvar ou limpar preferências |
| **Salvar** | botão | etapa 4 | grava o anúncio e salva a imagem na galeria | «Imagem salva na galeria.» |
| **Compartilhar** | botão | etapa 4 | grava o anúncio e abre o seletor do Android | escolha do aplicativo de destino |
| **Visualizar** | botão | Meus anúncios | abre a arte do anúncio salvo em tela cheia | visualizador com botão de fechar |
| **Editar** | botão | Meus anúncios | reabre o anúncio no editor | alterações no mesmo anúncio |
| **Encerrar anúncio** | menu ⋮ | Meus anúncios (anúncios ativos) | escolhe **Vendido**, **Trocado**, **Desisti de vender** ou **Outro motivo** | encerramento registrado com motivo e data |
| **Reativar** | botão | Meus anúncios (Encerrado/Retirado) | reativa o anúncio se todos os exemplares estiverem no acervo | estado Disponível |
| **Ver histórico de encerramentos** | menu ⋮ | Meus anúncios | abre a lista de encerramentos do anúncio | motivo, descrição, data e vínculo |

### Como utilizar

1. Abra um exemplar disponível e toque em **Gerar anúncio**, ou use **Catálogo → Anúncios** (tela **Meus anúncios**) e toque em **Anúncio individual** ou **Anúncio em lote**.
2. Na etapa 1, confira o exemplar e escolha a foto (no lote, selecione ao menos 2 exemplares).
3. Na etapa 2, informe o preço (obrigatório, maior que zero e até R$ 1.000.000,00), a
   condição do preço e ao menos uma forma de pagamento. Em anúncio só de troca (todos os
exemplares com oferta **Troca**), a etapa 2 se chama **Troca** e não pede preço, condição do
preço, formas nem condição de pagamento; a arte mostra «Disponível para troca» no lugar do
preço e não exibe pagamento. Em lote misto, só os itens de venda/venda e troca pedem preço.
4. Na etapa 3, ligue **Exibir retirada** e/ou **Exibir contato** se quiser mostrá-los; salve
   preferências comerciais se desejar reutilizá-las em novos anúncios.
5. Na etapa 4, escolha modelo visual e formato e confira a pré-visualização.
6. Toque em **Salvar** ou **Compartilhar**. O anúncio só é gravado nesse momento.
   **Salvar** retorna à tela anterior com a confirmação «Anúncio salvo.»; **Compartilhar** mantém o editor na etapa 4 e abre o seletor do Android.
7. Para desistir a qualquer momento, toque em **Cancelar** no rodapé. Sem alterações pendentes, o app volta direto à origem; com alterações pendentes, confirme em «Descartar e sair» ou mantenha a edição em «Continuar editando». A seta do cabeçalho e o botão Voltar do Android retornam à etapa anterior.

### Regras e validações

- O anúncio individual exige exatamente um exemplar; o lote exige ao menos 2 exemplares
  (sem máximo) e a arte mostra no máximo 6 fotos, na ordem de seleção.
- Antes de gerar, salvar ou compartilhar, o app reconfere a disponibilidade atual dos
  exemplares. Se um exemplar individual ficou indisponível, a geração é bloqueada com aviso
  e volta à seleção. No lote, se um ou mais exemplares ficaram indisponíveis e ainda restam
  ao menos 2 disponíveis, o app lista os afetados e pede confirmação para continuar sem eles;
  se restarem menos de 2, a geração é bloqueada com aviso e volta à seleção. Nada é salvo
  sem confirmação, e o acervo não muda.
- O lote aceita preço por unidade e/ou preço do conjunto; ao menos um preço é obrigatório
  quando há item de venda ou venda/troca. Item só de troca não tem preço; lote só de troca
  dispensa preço, condição do preço e pagamento.
- Cada texto tem limite: promocional e contato 80, outra forma de pagamento 40, outra
  condição e textos de retirada 60 caracteres.
- A retirada ligada exige cidade e UF; o contato ligado exige texto.
- Modelos: Esportivo, Premium, Promocional, Minimalista, Futurista, Racing, Vintage, Luxo e Catálogo no anúncio individual; Lote no anúncio em lote. Os nove modelos usam os mesmos dados e funcionam nos formatos vertical e quadrado; trocar de modelo muda só a arte e preserva o que foi preenchido.
- **Encerrar anúncio → Vendido** reutiliza o fluxo de venda: conclui a venda, marca o exemplar como vendido e encerra todos os anúncios ativos do exemplar com motivo **Vendido**, data/hora e vínculo com a negociação. Com negociação ativa em aberto, ela é reaproveitada.
- **Encerrar anúncio → Trocado** reutiliza o fluxo de troca, com exemplar recebido opcional e válido; encerra os anúncios ativos com motivo **Trocado** e não gera lançamento financeiro.
- **Desisti de vender** e **Outro motivo** mudam só o anúncio selecionado para **Retirado**; o exemplar continua no acervo e pode ser reativado. **Outro motivo** exige descrição com até 200 caracteres.
- Em anúncio de lote, **Vendido/Trocado** pede o item a negociar (somente exemplares no acervo) e avisa que o lote inteiro será encerrado; os demais exemplares permanecem no acervo.
- Venda ou troca concluída pela ficha do exemplar também encerra automaticamente os anúncios ativos do exemplar.
- **Reativar** só é permitido com todos os exemplares existentes e no acervo. **Compartilhar** só é permitido para anúncios ativos (`Disponível`/`Reservado`) com exemplares no acervo.
- Anúncio **Encerrado** ou **Retirado** não é compartilhado: reative antes. Não existe exclusão definitiva. As ações antigas **Negociação concluída** e **Retirar** não existem mais.
- Anúncios encerrados por versões anteriores ou ações antigas mostram «Motivo não informado», sem data ou vínculo inventados.
- Exemplar com anúncio salvo não pode ser excluído do acervo.

### Mensagens e situações especiais

- «Imagem salva na galeria.» após salvar a arte; após salvar, o app retorna à tela de origem e mostra «Anúncio salvo.».
- «Descartar alterações?» com «As alterações não salvas serão descartadas. Deseja realmente sair?», «Continuar editando» e «Descartar e sair» ao cancelar com alterações pendentes.
- «Este anúncio está retirado de circulação. Reative antes de compartilhar.» / «Este anúncio está encerrado. Reative antes de compartilhar.»
- «Não é possível reativar: o exemplar X está fora do acervo / não existe mais.» e «Não é possível compartilhar: o exemplar X está fora do acervo / não existe mais.»
- «Informe a descrição do motivo.» e «A descrição deve ter até 200 caracteres.» no motivo **Outro motivo**.
- «Anúncio encerrado como vendido.» / «Anúncio encerrado como trocado.» / «Anúncio retirado. O exemplar continua no acervo.»
- «Motivo não informado.» no histórico e no cartão de anúncio legado.
- «Este exemplar não está disponível para venda ou troca.» quando o exemplar não atende aos requisitos.
- «Exemplar sem foto»: a arte usa um marcador neutro; o editor avisa antes de continuar.
- «Disponibilidade alterada» ao gerar: exemplar individual indisponível é informado e o app
  volta à seleção; no lote, os exemplares indisponíveis são listados e o app oferece
  **Continuar sem eles** (remove só os indisponíveis) ou **Voltar à seleção**. Com menos de
  2 exemplares disponíveis, o lote não é gerado.
- Em Android 8–9, **Salvar** pede permissão de armazenamento; se negada, use **Compartilhar**.

### Dicas

- Salve as preferências comerciais antes de gerar vários anúncios parecidos.
- Confira a pré-visualização: ela é gerada pelo mesmo renderizador da imagem final.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Não aparece **Gerar anúncio** | exemplar não está possuído ou não está disponível para venda/troca | ajuste a disponibilidade no exemplar |
| Não foi possível gerar a imagem | falha temporária | toque em **Tentar de novo** |
| Permissão negada ao salvar | Android 8–9 sem permissão de armazenamento | use **Compartilhar** ou libere a permissão |
| «Disponibilidade alterada» ao gerar | o exemplar deixou de estar disponível para venda/troca durante a edição | toque em **Voltar à seleção** ou, no lote com 2 ou mais válidos, em **Continuar sem eles** |

---

# 42. Comprovantes

<!-- help
tela: receipts/{negotiationId}
cobre: settings/receipts
-->

> **Tela**: `receipts/{negotiationId}` (pré-visualização e emissão) e `settings/receipts` (Ajustes → Comprovantes) · **Arquivo**: `feature/receipts/ReceiptPreviewScreen.kt` e `feature/receipts/ReceiptPreferencesScreen.kt` · **Acesso**: após concluir uma venda ou troca; histórico da negociação (**Emitir comprovante** / **Ver comprovante**); histórico de encerramentos do anúncio (**Emitir comprovante** / **Ver comprovante**); Ajustes → **Comprovantes** · **Capturas**: nenhuma

### Finalidade

Emitir um comprovante particular de uma venda ou troca concluída. O comprovante registra
os dados da negociação no momento do fechamento e pode ser salvo em PDF ou PNG,
compartilhado ou impresso. Ele não substitui documento fiscal, nota fiscal ou comprovante
bancário. O comprovante não altera o acervo, a negociação, os anúncios nem o financeiro.

### Como acessar

- Ao concluir a venda ou a troca, escolha **Emitir comprovante** na oferta que aparece.
- No histórico da negociação (Duplicados → negociação concluída), toque em **Emitir comprovante** ou **Ver comprovante**.
- Em **Meus anúncios**, abra o menu do anúncio, toque em **Ver histórico de encerramentos** e use **Emitir comprovante** ou **Ver comprovante**. Essa opção funciona mesmo quando o exemplar já saiu do acervo ativo.
- Para mudar os padrões, abra **Ajustes → Comprovantes**.

### Identificação visual

A pré-visualização mostra as páginas (PDF) ou partes (PNG) do documento, com fundo sempre
claro. Em telas largas, os ajustes ficam à esquerda e a pré-visualização à direita. Cada
página ou parte tem o número no rodapé. O resumo textual do documento fica disponível para
leitores de tela.

### Elementos da tela

| Elemento | Tipo | Onde fica | O que faz | Resultado |
|---|---|---|---|---|
| **Emitir comprovante** / **Concluir sem comprovante** | botões | oferta após concluir | abrem a pré-visualização ou seguem sem criar registro | pré-visualização ou conclusão normal |
| **Formato** | opções | pré-visualização | escolhe PDF ou PNG | pré-visualização atualizada |
| **Fotos**, **Valores**, **Participantes**, **Observações** | chaves | pré-visualização | mostram ou ocultam blocos | documento atualizado |
| **Detalhes** | expansão | pré-visualização | exibe código do fabricante, série, escala, cor, variante e estado | campos opcionais |
| **Identidade** | campos | pré-visualização | nome, coleção e apelido opcionais | cabeçalho personalizado |
| **Logotipo** | botão | pré-visualização e Ajustes | escolhe uma imagem PNG, JPEG ou WebP | imagem no cabeçalho |
| **Salvar** | botão | pré-visualização | emite a revisão e salva o arquivo | PDF pelo seletor de destino ou PNG na galeria |
| **Compartilhar** | botão | pré-visualização | emite a revisão e abre o seletor do Android | envio para outro aplicativo |
| **Imprimir** | botão | pré-visualização | emite a revisão em PDF e abre a impressão | diálogo de impressão do Android |
| **Tentar de novo** | botão | pré-visualização | repete a preparação após erro | pré-visualização recarregada |
| **Voltar** | seta | cabeçalho | sai da pré-visualização | origem, sem emitir se nada foi confirmado |
| **Salvar** | botão | Ajustes → Comprovantes | grava formato, identidade e padrões | «Preferências de comprovante salvas.» |

### Como utilizar

1. Conclua uma venda ou troca e toque em **Emitir comprovante**. Para emitir depois, use o histórico da negociação ou o histórico de encerramentos do anúncio.
2. Confira a pré-visualização. Escolha PDF ou PNG e ligue ou desligue os blocos que deseja mostrar.
3. Se quiser, preencha a identidade e escolha um logotipo. Nenhum campo é obrigatório.
4. Toque em **Salvar**, **Compartilhar** ou **Imprimir**. O app emite a revisão antes de entregar o arquivo.
5. Para emitir de novo com outras opções, toque na ação do histórico. O código do comprovante continua o mesmo e o número da revisão aumenta.

### Regras e validações

- Só gera comprovante a negociação **concluída** de **venda** ou **troca**. Negociação aberta, reservada ou cancelada não tem ação de comprovante.
- A ação no histórico de encerramentos só aparece quando o encerramento tem uma negociação concluída de venda ou troca vinculada. Ela não reativa o anúncio nem devolve o exemplar ao acervo.
- Abrir a pré-visualização não cria registro. O comprovante e o snapshot só são gravados ao tocar em **Salvar**, **Compartilhar** ou **Imprimir**.
- O snapshot é congelado na conclusão da negociação. Mudanças posteriores no cadastro, na foto, na avaliação ou na negociação não alteram comprovantes já emitidos nem a pré-visualização de um comprovante emitido.
- Negociações concluídas antes desta versão não têm snapshot. Na primeira emissão, o app usa os dados atuais e mostra o aviso de legado; depois, os dados ficam congelados.
- O código do comprovante tem o formato `CP-` seguido de 12 letras ou números. Cada comprovante é único por negociação.
- Opções padrão: fotos, valores, observações, detalhes e identificação do app ligados; participantes desligados.
- Logotipo aceita PNG, JPEG ou WebP, até 256 KB e até 512×512 pixels. Logotipo inválido não bloqueia a emissão: ele é omitido.
- Foto ausente ou corrompida aparece como **Sem foto**; a emissão continua.
- Troca sem exemplar recebido é permitida; o documento mostra a seção de recebidas vazia.
- Valor estimado vem da última avaliação até a data de fechamento. Diferença estimada é a soma das avaliadas dos entregues menos a das recebidas. Valor informado na troca é um complemento informado, sem afirmar pagamento.
- Ajustes feitos na pré-visualização não mudam os padrões de Ajustes → Comprovantes. Padrões só mudam pela tela de Ajustes.
- Nome de arquivo: `comprovante-<código>-rev<N>`, com `-parteX-deY` para PNG com mais de uma parte.
- PDF e PNG ficam em arquivos privados temporários até a entrega; o cache é limpo ao abrir o app.
- Backup inclui comprovantes, snapshot e arquivos congelados. PDF e PNG exportados não entram no backup.
- **Dados da coleção → Apagar todos os dados** remove os comprovantes e seus arquivos.

### Mensagens e situações especiais

- «Comprovante emitido: CP-… (revisão N).» após emitir.
- «Comprovante salvo.» após salvar PNG na galeria.
- «Esta negociação ainda não foi concluída.», «Negociação cancelada não gera comprovante.», «Esta negociação não tem dados suficientes para um comprovante.» quando não é possível emitir.
- «O logotipo precisa ser PNG, JPEG ou WebP.», «O logotipo deve ter até 256 KB.» e «O logotipo deve ter até 512×512 px.» quando o logotipo é recusado.
- «Não foi possível salvar o comprovante. Verifique o espaço disponível e tente de novo.» quando o destino falha.
- «Dados disponíveis na primeira emissão; o cadastro pode ter mudado após a negociação.» no comprovante de legado.

### Dicas

- Desligue valores ou participantes antes de compartilhar se não quiser mostrar essas informações.
- Use **Ajustes → Comprovantes** para deixar o formato e a identidade prontos para várias emissões.

### Problemas comuns

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| Não aparece ação de comprovante | negociação aberta, reservada ou cancelada | conclua a venda ou a troca primeiro |
| Logotipo recusado | formato, tamanho ou dimensões fora do limite | use PNG, JPEG ou WebP até 256 KB e 512×512 px |
| Foto aparece como «Sem foto» | foto ausente ou corrompida | o comprovante já pode ser emitido; a foto não foi copiada |
| Erro ao salvar PNG | permissão negada ou pouco espaço | libere espaço ou use **Compartilhar** |
| Arquivo não aparece na galeria | destino cancelado | repita **Salvar**; o comprovante já está registrado |

---

## Apêndice A — Registro de evidências

Todas as capturas abaixo foram feitas no emulador `diecast_test` (API 36), com o APK de
debug da árvore de trabalho após a renomeação para **Diecast Collector** (22/11/2026).
O Painel e os formulários foram regerados em 28/11/2026. Todas usam apenas dados fictícios.

| Arquivo | Tela / estado | Origem | Data | Commit | Dados fictícios |
|---|---|---|---|---|---|
| `01-painel-vazio.png` | Painel vazio | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `02-catalogo-vazio.png` | Catálogo vazio | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `02b-catalogo-com-incompleto.png` | Catálogo com incompleto | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `03-cadastro-inicial.png` | Cadastro inicial | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `04-cadastro-preenchido.png` | Cadastro preenchido | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `05-formulario-variante-vazio.png` | Formulario variante vazio | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `05b-painel-com-dados.png` | Painel com dados | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `06-formulario-variante-preenchido.png` | Formulario variante preenchido | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `06b-seletor-de-fotos.png` | Seletor de fotos | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `06c-variante-com-foto.png` | Variante com foto | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `07-busca.png` | Busca | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `07-catalogo-com-miniatura.png` | Catálogo com miniatura | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `07b-catalogo-com-foto.png` | Catálogo com foto | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `10b-incompletos-com-item.png` | Incompletos com item | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `10c-incompletos-com-variante.png` | Incompletos com variante | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `11-edicao-modelo.png` | Edição modelo | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `12-edicao-variante.png` | Edição variante | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `13-adicionar-exemplar.png` | Adicionar exemplar | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `14-lista-exemplares.png` | Lista de exemplares | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `14b-lista-dois-exemplares.png` | Lista com dois exemplares | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `14c-lista-dois-exemplares.png` | Lista com dois exemplares | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `15-detalhe-exemplar.png` | Detalhe do exemplar | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `15b-detalhe-exemplar-aquisicao.png` | Detalhe do exemplar: aquisição | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `15c-detalhe-exemplar-avaliacao.png` | Detalhe do exemplar: avaliação | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `15d-detalhe-exemplar-movimentacao.png` | Detalhe do exemplar: movimentação | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `15e-detalhe-exemplar-movido.png` | Detalhe do exemplar: movido | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `15f-exemplar-com-foto.png` | Exemplar com foto | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `16-colecoes-vazio.png` | Coleções vazio, com a seta e o título no recuo novo | emulador `hw_test` | 09/12/2026 | `árvore local` | sim |
| `16b-colecoes-com-uma.png` | Coleções com uma coleção a 100% («1 de 1 unidades») | emulador `hw_test` | 09/12/2026 | `árvore local` | sim |
| `17-detalhe-colecao-vazio.png` | Detalhe da coleção vazio | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `17b-adicionar-item-colecao.png` | Adicionar item à coleção | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `17c-detalhe-colecao-com-item.png` | Detalhe da coleção com item | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `18-formulario-colecao.png` | Formulário de coleção | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `19-series.png` | Séries com o fabricante Hot Wheels escolhido | emulador `hw_test` | 09/12/2026 | `árvore local` | sim |
| `20-codigo-barras.png` | Código de barras | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `21-duplicados.png` | Duplicados | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `21b-duplicados-com-grupo.png` | Duplicados com grupo | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `21c-disponibilidade.png` | Folha Disponibilidade | emulador `hotwheels_test` | 28/11/2026 | `árvore local` | sim |
| `22-negociacao.png` | Negociação | emulador `hotwheels_test` | 28/11/2026 | `árvore local` | sim |
| `22b-ultimo-exemplar.png` | Aviso «Último exemplar da variante» | emulador `hotwheels_test` | 28/11/2026 | `árvore local` | sim |
| `22c-negociar-na-ficha.png` | Seção Negociação da ficha | emulador `hotwheels_test` | 28/11/2026 | `árvore local` | sim |
| `23-desejos-vazio.png` | Desejos vazio | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `23b-desejos-com-item.png` | Desejos com item | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `24-formulario-desejo.png` | Formulário de desejo | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `25-financeiro.png` | Financeiro | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `26-localizacoes-vazio.png` | Localizações vazio | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `26b-localizacao-nova.png` | Nova localização | emulador `diecast_test` | 28/11/2026 | `árvore local` | sim |
| `26c-localizacoes-com-caixa.png` | Localizações com caixa | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `27-inventario-localizacao.png` | Inventário por localização | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `28-ajustes.png` | Ajustes (modo claro: cabeçalho Aparência e cartão Esquema de cores) | emulador `hw_test` | 09/12/2026 | `árvore local` | sim |
| `28b-aparencia-escuro.png` | Ajustes em modo escuro, com Escuro selecionado | emulador `hw_test` | 09/12/2026 | `árvore local` | sim |
| `29-backup.png` | Backup | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `29b-backup-criado.png` | Backup criado | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `29c-salvar-backup.png` | Salvar backup | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `29d-escolher-backup.png` | Escolher backup | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `29e-restaurar-opcoes.png` | Restaurar opções | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `29f-restauracao-concluida.png` | Restauração concluída | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `30-relatorios.png` | Relatórios | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `30b-salvar-relatorio.png` | Salvar relatório | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `30c-relatorio-gerado.png` | Relatório gerado | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `30d-relatorio-csv.png` | Relatório CSV | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `30e-relatorio-xlsx.png` | Relatório XLSX | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `31-importacao.png` | Importação | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `31b-previa-com-erros.png` | Prévia com erros | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `31c-importacao-concluida.png` | Importação concluída | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `32-dados-da-colecao.png` | Dados da coleção | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `33-sobre.png` | Sobre | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |
| `34-privacidade.png` | Privacidade | emulador `diecast_test` | 22/11/2026 | `árvore local` | sim |

## Apêndice B — Decisões de demonstração

- Fabricante `Hot Wheels`; modelo `Nissan Skyline GT-R R34`; variante `Azul`/`2025`.
- Dois exemplares do Skyline, um deles com foto, para demonstrar **Duplicados** e **Negociação**.
- Um modelo sem variante (`Modelo Incompleto`) e uma variante sem cor nem ano (`Pontiac Firebird
  1968`), esta criada pelo próprio formulário de variante, para demonstrar **Incompletos** e a
  edição da variante.
- Localização `Caixa 12`; coleção `Skyline 2025`; desejo `Nissan Skyline GT-R R34 Azul`.
- Aquisição de `R$ 19,90` + `R$ 4,50` no primeiro exemplar e de `R$ 19,90` no segundo;
  avaliação de `R$ 45,00` em `22/11/2026`, fonte `colecionador`.
- Miniaturas extras (`Dodge Charger 1970` e os dois modelos do CSV de exemplo, `Ford Mustang
  1965` e `Ford GT40 1966`) entraram para capturar catálogo, relatórios e importação: o acervo
  final tem **6 exemplares**, **5 modelos** e **5 variantes**.
- O pacote de backup final é real: «6 exemplares · 1 foto» (478 KB) e foi restaurado com
  **Substituir**.

## Apêndice C — Glossário

| Termo | Significado no app |
|---|---|
| **Modelo** | Identidade do veículo em miniatura, independente de pintura ou edição. |
| **Variante** | Versão específica do modelo (cor, rodas, série, ano). |
| **Exemplar** | Unidade física que você possui, com condição, localização e histórico. |
| **Coleção** | Agrupamento planejado de itens, com quantidade esperada. |
| **Localização** | Onde o exemplar está guardado (caixa, estante, armário). |
| **Aquisição** | Registro da compra: data, preço, frete, desconto e loja. |
| **Avaliação** | Estimativa de valor de um exemplar em uma data. |

## Apêndice D — Histórico de alterações

| Data | Versão | Alteração |
|---|---|---|
| 2026-12-20 | 0.1.0 | Spec 033: capítulo **39. Diagnóstico e suporte** (resumo, integridade do banco, eventos e filtros, última operação de backup, última restauração e exportação) e atualização do capítulo 29 (validação de backup e relatório de restauração). |
| 2026-12-21 | 0.1.0 | Spec 033: testes, acessibilidade e documentação concluídos; mensagens de erro da verificação e da exportação exibidas na tela de diagnóstico; relatório de restauração com tabela Entidade/Antes/Depois. |
| 2026-12-27 | 0.1.0 | Spec 038: capítulos renumerados (40. Vitrine e 41. Anúncios); **Visualizar** descrito como visualizador em tela cheia; exemplares ilimitados no lote com até 6 fotos na arte; nova seção de revalidação de disponibilidade ao gerar (P-27). |
