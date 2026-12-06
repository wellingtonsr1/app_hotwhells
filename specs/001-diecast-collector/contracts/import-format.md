# Contrato — Importação de dados (CSV / XLSX)

**Requisitos**: FR-134 a FR-139 · **Modelo**: [`../data-model.md`](../data-model.md)

Este contrato descreve o que o aplicativo aceita ler. É a única interface pela qual dados entram no app sem digitação, então ele é fechado, versionado e testado por contrato.

## Formatos aceitos

| Item | Regra |
|---|---|
| Extensões | `.csv`, `.xlsx` (primeira planilha do arquivo), `.xlsm` (OOXML; macros ignoradas) |
| Codificação | UTF-8 (com ou sem BOM); Latin-1 aceito apenas com aviso na pré-visualização |
| Delimitador CSV | `,` ou `;`, detectado pela primeira linha |
| Cabeçalho | obrigatório, na primeira linha |
| Limite de linhas | 10.000 linhas por arquivo |
| Limite do arquivo | **20 MB** para o arquivo **compactado** (XLSX); CSV mantém o comportamento atual |
| Limite de descompactação | **512 entradas**, **32 MB por entrada**, **96 MB no total** |
| Limite de estrutura | **256 níveis** de aninhamento XML |
| Planilha | o app lê a primeira aba; abas adicionais são ignoradas com aviso |
| Segurança | nenhum DTD/entidade; nenhum recurso externo; nenhum texto decodificado duas vezes |
| Fora do escopo | `.xls` binário, `.ods`, planilha criptografada; CSV grande e leitura integral (S-07) |

## Colunas

Nomes de cabeçalho em português, sem distinção de caixa, acentos ou espaços extras. Colunas desconhecidas são ignoradas e listadas no relatório como aviso.

| Coluna | Tipo | Obrigatória | Exemplo | Observação |
|---|---|---|---|---|
| `fabricante` | texto | sim | Hot Wheels | cria fabricante se não existir (com confirmação) |
| `marca` | texto | não | Hot Wheels | marca da miniatura |
| `modelo` | texto | sim | Nissan Skyline GT-R R34 | chave de agrupamento com fabricante e escala |
| `veiculo_real` | texto | não | Nissan Skyline GT-R | marca + modelo do veículo real |
| `ano_veiculo_real` | inteiro | não | 1999 | 1900–2100 |
| `escala` | texto | não | 1:64 | padrão `1:64` |
| `serie` | texto | não | Car Culture | criada se não existir (com confirmação) |
| `colecao` | texto | não | JDM Favoritos | `>` indica subcoleção: `Premium > Car Culture` |
| `ano_lancamento` | inteiro | não | 2024 | |
| `numero_colecao` | texto | não | 3/5 | mantido como texto |
| `codigo_fabricante` | texto | não | HKC25 | usado na busca e no código de barras |
| `cor_principal` | texto | não | azul | cria cor se não existir |
| `cores_secundarias` | texto | não | branco; vermelho | separadas por `;` |
| `tipo_carroceria` | texto | não | cupê | |
| `material` | texto | não | zamac | |
| `rodas` | texto | não | 5SP | atributo de variante |
| `base` | texto | não | plástica | atributo de variante |
| `decoracao` | texto | não | racing stripes | atributo de variante |
| `condicao` | enum | não | lacrado | `lacrado`, `solto`, `danificado`, `restaurado`, `incompleto`; padrão `solto` |
| `condicao_embalagem` | enum | não | lacrada | `lacrada`, `aberta`, `danificada`, `sem embalagem` |
| `codigo_interno` | texto | não | HW-0042 | se presente e já existir, conta como duplicata |
| `data_aquisicao` | data | não | 2024-05-18 | ISO `YYYY-MM-DD` ou `dd/MM/yyyy` |
| `preco` | decimal | não | 19,90 | vírgula ou ponto; vazio = não informado |
| `frete` | decimal | não | 8,00 | |
| `desconto` | decimal | não | 2,00 | |
| `moeda` | texto | não | BRL | padrão BRL |
| `loja` | texto | não | Ri Happy | |
| `vendedor` | texto | não | — | |
| `localizacao` | texto | não | Armário A > Estante 2 > Caixa 12 | `>` cria hierarquia |
| `observacoes` | texto | não | etiqueta amassada | ≤ 2.000 caracteres |

## Fases da importação (obrigatórias, nesta ordem)

1. **Leitura**: abre o arquivo via SAF, detecta o tipo nos **primeiros bytes** (assinatura ZIP ou MIME de planilha) e aplica o limite de **20 MB do arquivo compactado** antes de ler tudo; CSV segue o caminho atual.
2. **Parse**: converte cada linha em um registro tipado; **antes**, o XLSX passa pela inspeção de DTD/entidade e pelos limites de descompactação e profundidade; nunca grava.
3. **Validação**: aplica as regras de `data-model.md` (seção "Regras de validação").
4. **Duplicidade**: compara com o banco — modelo por (`fabricante`, `modelo`, `escala`); variante por impressão digital dos atributos; exemplar por `codigo_interno`.
5. **Pré-visualização**: mostra total de linhas, válidas, inválidas, duplicatas, entidades que serão criadas (fabricantes, séries, coleções, cores, localizações) e as 20 primeiras linhas.
6. **Confirmação**: exige ação explícita; por duplicata o usuário escolhe **pular**, **criar mesmo assim** ou **mesclar**.
7. **Aplicação**: transação única para o lote; erro inesperado reverte tudo e informa a linha.

## Relatório de erros

CSV separado, com cabeçalho `linha,campo,codigo,mensagem,valor_informado`.

| Código | Significado | Ação sugerida ao usuário |
|---|---|---|
| `E001` | campo obrigatório vazio | preencher `fabricante` e `modelo` |
| `E002` | número inválido | usar vírgula ou ponto decimal, sem símbolo de moeda |
| `E003` | data inválida | usar `AAAA-MM-DD` ou `DD/MM/AAAA` |
| `E004` | valor fora do domínio (enum) | usar um dos valores listados |
| `E005` | duplicata de variante | escolher pular, criar ou mesclar |
| `E006` | texto acima do limite | reduzir para 120/2.000 caracteres |
| `E007` | hierarquia de localização inválida | usar `>` entre níveis, sem nível vazio |
| `E008` | valor monetário negativo | corrigir o sinal |
| `E009` | aquisição sem `data_aquisicao` | preencher a data ou remover preço/frete/desconto/loja/vendedor/moeda |
| `E010` | veículo real incompleto | informar `veiculo_real` como marca e modelo (ex.: `Nissan Skyline`); ano exige veículo |
| `E011` | pacote XLSX com DTD ou entidade | escolher um arquivo sem DTD/entidade; nada foi importado |
| `E012` | pacote XLSX acima do limite de tamanho | reduzir o arquivo/planilha; nada foi importado |
| `E013` | pacote XLSX inválido ou truncado | escolher um arquivo `.xlsx`/`.xlsm` válido; nada foi importado |
| `E014` | planilha XLSX com estrutura inválida | corrigir/reexportar a planilha; nada foi importado |

Os códigos `E001`–`E010` permanecem com o mesmo significado, o mesmo texto e o mesmo relatório
`linha,campo,codigo,mensagem,valor_informado`.

## Garantias

- Nenhuma linha é gravada antes da confirmação na pré-visualização (FR-136).
- Arquivo malformado, vazio ou com cabeçalho ausente é rejeitado com mensagem acionável, sem gravação parcial (edge case da spec).
- Campos desconhecidos entram como `NULL`, nunca como zero ou texto vazio (Art. I.9).
- A mesma importação executada duas vezes com `codigo_interno` presente não duplica exemplares (FR-138).
- O arquivo XLSX compactado acima de **20 MB** é recusado com `E012` **antes** de ser carregado
  inteiro em memória; a leitura é limitada e nada é extraído para disco.
- O ZIP com mais de **512 entradas**, uma entrada acima de **32 MB** ou total acima de **96 MB** é
  recusado com `E012` **durante** a leitura, sem terminar de descompactar.
- Qualquer parte XML ou `.rels` com DTD/entidade, inclusive não usada, em comentário ou CDATA, é
  recusada com `E011` antes do parse; nenhum recurso externo é resolvido.
- XML malformado ou com mais de **256 níveis** é recusado com `E014`; ZIP inválido/truncado é
  recusado com `E013`.
- O texto é decodificado **uma única vez**; `&amp;` e `&lt;` literais são preservados.
- `.xlsm` é aceito como planilha; macros são ignoradas e nada é executado.
- A recusa é atômica: banco com o mesmo hash de antes; nada é gravado.
- O CSV permanece **inalterado** nesta feature; o limite e a leitura em fluxo do CSV ficam em S-07.

## Destino persistido (feature 008)

O detalhamento coluna a coluna está em
[`specs/008-estabilizar-fluxos-criticos/contracts/import-persistence-contract.md`](../../008-estabilizar-fluxos-criticos/contracts/import-persistence-contract.md).

- `fabricante` → `manufacturer.name`; `marca` → `brand` do fabricante; `modelo` + `escala` →
  `car_model` (escala ausente = `1:64`).
- `veiculo_real` é **marca + modelo** separados por espaço; `ano_veiculo_real` vai para
  `real_vehicle.year`. Uma palavra ou ano sem veículo é E010.
- `serie` cria/reaproveita a série raiz do fabricante; `colecao` cria a hierarquia por `>`.
- `cor_principal` e `cores_secundarias` (`;`) viram `color`; a principal e as secundárias
  entram no fingerprint da variante, assim como `serie`.
- `localizacao` cria a hierarquia por `>`: profundidade 1 = armário, 2 = estante, 3 = caixa,
  4+ = compartimento; o exemplar nasce vinculado ao nó folha.
- `data_aquisicao` preenchida cria `acquisition` com preço, frete, desconto (centavos), moeda
  (padrão `BRL`), loja e vendedor. Sem data, qualquer um desses campos gera E009 — nada é
  descartado em silêncio nem inventado.
- Entidades auxiliares homônimas **ativas** são reaproveitadas (caixa e espaços ignorados,
  acento respeitado); arquivadas não são reutilizadas nem reativadas.
- `numero_colecao` e `condicao_embalagem` divergentes atualizam a variante existente e ficam
  registrados no histórico; a importação não cria movimentação de localização.
- A pré-visualização estima as criações sem gravar; a aplicação é transacional e registra
  criação de exemplar, condição, localização, vínculo de variante e preço na auditoria.
