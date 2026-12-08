# Feature Specification: Busca tolerante e decisão do OCR

**Feature Branch**: `019-busca-tolerante-e-ocr`

**Created**: 2026-12-08

**Status**: Draft — busca a corrigir; OCR decidido para remoção

**Input**: User description: "Etapa 4 — Busca e OCR (AF-06/AF-03): busca tolerante e fim do código morto. Objetivo: encontrar F-150/GT-R; APK menor ou recurso entregue. Dependências: decisão sobre OCR. Riscos: regressão na busca (testar acentos e prefixos). Esforço: P (busca) / M (OCR). Testes: unidade da tokenização; instrumentado de busca e de revisão. Conclusão: casos de teste verdes; nenhum código morto."

**Origem**: `docs/auditoria-geral-2026-12-04.md`, achados **AF-06** (busca não encontra termos com hífen/dois-pontos) e **AF-03** (OCR de embalagem implementado, mas sem fluxo de UI e sem consumidor).

**Constituição aplicável**: `.specify/memory/constitution.md` — Art. II.5 (reutilização antes de duplicar), IV.4 (feedback claro), IV.6 e VII.10 (acessibilidade), VI.10 (offline), V.1–V.5 e V.10 (verificação e evidência), R.7 (meta provisória de busca).

## Contexto e problema

### Busca (AF-06)

O índice textual já quebra o conteúdo em palavras pelos separadores naturais da linguagem — `F-150` vira os termos `f` e `150`; `GT-R` vira `gt` e `r`; `1:64` vira `1` e `64`. A consulta, porém, remove os separadores e procura um único prefixo (`f150*`, `gtr*`, `164*`), que nunca casa com o índice. O resultado é que justamente os nomes mais comuns de miniaturas — com hífen, dois-pontos ou barra — não são encontrados, embora a busca por palavras simples, sem acento e por prefixo funcione.

O comportamento desejado é uma busca tolerante: o usuário digita o termo como o vê na embalagem (`F-150`, `GT-R`, `1:64`) e encontra os itens, com a mesma tolerância a acentos, caixa e prefixos que já existe hoje.

### OCR (AF-03)

O aplicativo carrega uma biblioteca de reconhecimento de texto e possui um provedor de OCR de embalagem já implementado, mas nenhuma tela o utiliza: só a leitura de código de barras está ligada ao fluxo de reconhecimento. Isso mantém no aplicativo um recurso prometido (sugestões por OCR) que o usuário não alcança, além de peso de instalação. A auditoria classifica como decisão de escopo: **entregar o fluxo de OCR** ou **remover o provedor e a dependência**, sem manter o meio-termo.

## Clarifications

### Session 2026-12-08

- Q: A busca deve encontrar nomes com hífen também quando o usuário digita tudo junto, como “F150” ou “GTR”? → A: Nesta etapa, só a forma com separador; “F-150” encontra, “F150” continua sem correspondência.
- Q: Quando o termo tiver só separadores (por exemplo “---”), a tela deve mostrar a listagem normal ou “nenhum resultado”? → A: Tratar como campo vazio e mostrar a listagem normal, mantendo o campo aberto.

## Decisões e escopo

### D-01 — A busca é corrigida no comportamento existente, sem criar uma segunda busca

A correção atua na forma como o termo digitado é preparado para consultar o índice já existente. Não há índice novo, tabela nova, tela nova nem critério de busca paralelo. A busca do Catálogo, a busca do manual e a comparação de sugestões por texto continuam usando o mesmo mecanismo, e os resultados continuam sendo os mesmos itens de hoje.

### D-02 — O OCR de embalagem será removido (decisão de 2026-12-08)

**Decisão**: remover o OCR de embalagem inalcançável — provedor, parser, ligação de injeção e dependência —, em vez de construir um fluxo novo. O reconhecimento por código de barras permanece intacto. A entrega do recurso de OCR fica fora desta spec e só deve voltar se houver demanda e decisão de produto próprias.

**Rationale**: o aplicativo carrega peso e promete um recurso que nenhuma tela oferece; remover é o caminho de menor risco e maior ganho imediato, e evita manter uma superfície de revisão sem uso. A busca é independente e pode ser entregue na mesma etapa.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Encontrar miniaturas pelo nome como está na embalagem (Priority: P1)

O colecionador procura por um modelo cujo nome tem hífen ou dois-pontos, como `F-150`, `GT-R` ou `1:64`. Digita o termo como aparece na embalagem e vê os itens correspondentes na listagem, sem precisar adivinhar uma grafia alternativa (sem hífen, tudo junto ou só uma das palavras). A busca continua tolerante a acentos, maiúsculas/minúsculas e termos parciais, como hoje.

**Why this priority**: é o valor central e o menor esforço da etapa; hoje a busca falha exatamente nos nomes mais característicos do domínio, o que o usuário percebe como defeito.

**Independent Test**: com itens cadastrados que contenham `F-150`, `GT-R` e `1:64`, pesquisar cada termo e conferir que os itens aparecem; repetir com acentos, caixa trocada e prefixos; confirmar que buscas que já funcionavam continuam iguais.

**Acceptance Scenarios**:

1. **Given** um item cujo nome contém `F-150`, **When** o usuário pesquisa `F-150`, **Then** o item aparece nos resultados.
2. **Given** um item cujo nome contém `GT-R`, **When** o usuário pesquisa `gt-r` ou `GT-R`, **Then** o item aparece nos resultados.
3. **Given** um item cujo nome contém `1:64`, **When** o usuário pesquisa `1:64`, **Then** o item aparece nos resultados.
4. **Given** um item cujo nome contém `Skyline R34`, **When** o usuário pesquisa `skyline r34`, `SKYLINE` ou `sky`, **Then** o item aparece nos resultados, como hoje.
5. **Given** um item cujo nome tem acento, **When** o usuário pesquisa com ou sem acento, **Then** o item aparece nos resultados, como hoje.
6. **Given** um termo com separadores repetidos ou espaços extras (`F--150`, `  GT-R  `), **When** o usuário pesquisa, **Then** a busca não quebra e encontra o mesmo item.
7. **Given** um termo sem correspondência, **When** o usuário pesquisa, **Then** a listagem mostra o estado de nenhum resultado já existente, sem erro técnico.

---

### User Story 2 - Remover o OCR de embalagem inalcançável (Priority: P2)

O responsável pelo produto decide — e esta spec registra — que o OCR de embalagem será removido, porque não há tela que o ofereça. O aplicativo deixa de carregar código e peso de um recurso que o usuário não alcança, e o reconhecimento por código de barras continua funcionando exatamente como hoje.

**Why this priority**: é a segunda frente da etapa; sem a remoção, o achado AF-03 permanece aberto e o aplicativo segue prometendo um recurso inexistente.

**Independent Test**: procurar reconhecimento por foto em todas as telas e confirmar que não existe; confirmar que provedor, parser e dependência de OCR saíram; instalar e usar o fluxo de código de barras para confirmar que segue intacto.

**Acceptance Scenarios**:

1. **Given** o aplicativo após a remoção, **When** o usuário procura reconhecimento por foto de embalagem, **Then** nenhuma tela oferece a opção e nenhum texto promete o recurso.
2. **Given** o aplicativo após a remoção, **When** o usuário lê um código de barras, **Then** o fluxo de correspondência, revisão e aceite continua funcionando como antes.
3. **Given** a remoção, **When** o aplicativo é instalado, **Then** ele funciona sem a biblioteca de OCR e sem código órfão.

---

### Edge Cases

- Termo formado só por separadores (`---`, `::`) ou vazio: tratado como busca vazia; a listagem normal volta, sem erro e sem estado de nenhum resultado.
- Termo sem separador (`F150`, `GTR`, `164`): está fora do escopo desta etapa; permanece sem correspondência e é registrado como limitação conhecida, sem bloquear a entrega da forma com separador.
- Termo com um único caractere antes do separador (`F-`, `1:`): não deve derrubar a busca nem esconder resultados válidos; se não houver correspondência, o estado de nenhum resultado aparece.
- Termo com vários separadores e palavras (`F-150 XLT 1:64`): a busca combina as palavras e separadores sem exigir ordem fixa, como hoje.
- Termo com caracteres especiais de busca (aspas, asterisco, parênteses): não deve causar erro nem consulta inválida.
- Termo muito longo: a busca não trava e devolve o que corresponder.
- Caixa e acentos: o comportamento existente é preservado; a correção não pode tornar a busca sensível a caixa ou acento.
- Nome indexado apenas com uma das partes (`F` ou `150`): a busca por `F-150` só retorna itens que contenham as duas partes, sem resultados falsos.
- Itens arquivados continuam fora dos resultados, como hoje.
- OCR removido: nenhum atalho, texto, tela ou promessa de reconhecimento por foto permanece; a leitura de código de barras e a entrada manual continuam disponíveis.

## Requirements *(mandatory)*

> Numeração a partir de FR-1901 para não colidir com as especificações anteriores.

### Busca tolerante (AF-06)

- **FR-1901**: A busca MUST encontrar itens cujo texto contenha termos separados por hífen, dois-pontos, barra ou outros separadores não alfanuméricos, quando o usuário digitar o termo com esses separadores.
- **FR-1902**: A preparação do termo MUST tratar cada sequência alfanumérica como um termo de busca independente, preservando a lógica de prefixo já existente.
- **FR-1903**: A busca MUST continuar tolerante a acentos e a maiúsculas/minúsculas, sem regressão em relação ao comportamento atual.
- **FR-1904**: A busca MUST continuar aceitando termos parciais e várias palavras em qualquer ordem.
- **FR-1905**: Separadores repetidos, no início/fim ou cercados por espaços MUST ser ignorados, sem alterar o resultado nem gerar erro.
- **FR-1906**: Um termo sem nenhuma sequência alfanumérica (por exemplo `---` ou `::`) MUST ser tratado como busca vazia: a listagem normal volta, o campo permanece aberto e o estado de nenhum resultado MUST NOT aparecer.
- **FR-1907**: A correção MUST NOT alterar índice, esquema, dados existentes, ordenação, filtros ou apresentação dos resultados; ela atua apenas sobre o termo digitado.
- **FR-1908**: O comportamento MUST ser o mesmo para a busca do Catálogo e para qualquer consumidor do mesmo mecanismo (comparação de sugestões por texto e busca do manual não podem regredir).

### OCR de embalagem (AF-03) — remoção decidida

- **FR-1909**: O aplicativo MUST remover o OCR de embalagem inalcançável: provedor de texto, parser de embalagem, ligação de injeção e dependência correspondente.
- **FR-1910**: A remoção MUST NOT alterar o reconhecimento por código de barras nem o fluxo de revisão e aceite que já existe.
- **FR-1911**: Nenhuma tela, texto, permissão ou promessa de interface MUST permanecer referindo OCR de embalagem como recurso disponível. O rótulo de origem histórica (`recognition_source_ocr`) só pode permanecer para exibir registros antigos e MUST NOT ser alcançável por fluxo novo.
- **FR-1912**: MUST NOT restar código de OCR sem consumidor após a remoção, exceto os valores de enum e o rótulo estritamente necessários para ler `recognition_result.source` histórico (`valueOf`), documentados como compatibilidade de leitura.
- **FR-1913**: A remoção MUST NOT alterar banco, migração, dados, `applicationId`, nome do aplicativo ou o comportamento do código de barras.

### Requisitos não funcionais

- **NFR-1901**: A busca MUST responder em até 300 ms para 10.000 exemplares (meta provisória R.7), sem regressão mensurável em relação ao comportamento atual.
- **NFR-1902**: A correção MUST funcionar offline, sem permissão nova e sem telemetria.
- **NFR-1903**: Nenhum teste de comportamento mantido (busca, catálogo, código de barras ou revisão) pode ser removido, ignorado ou afrouxado. Testes exclusivos do OCR removido saem junto com o recurso e não contam como comportamento mantido.
- **NFR-1904**: A busca MUST continuar sem bloquear a thread principal e sem perder caracteres durante a digitação.

### Key Entities

- **Termo de busca**: texto digitado pelo usuário, estado transitório de interface; não é dado persistido.
- **Item indexado**: registro já existente no índice textual; a correção não cria nem altera registros.
- **Código de barras**: reconhecimento visual mantido; não é alterado por esta feature.

## Success Criteria *(mandatory)*

- **SC-1901**: 100% dos termos de teste com separadores (`F-150`, `GT-R`, `1:64`) retornam os itens correspondentes; 0 falhas nesses casos.
- **SC-1902**: 100% dos casos de acentos, caixa e prefixos que já funcionavam continuam retornando os mesmos resultados.
- **SC-1903**: Nenhum item falso-positivo é introduzido: um termo com duas partes não retorna itens que contenham apenas uma delas.
- **SC-1904**: A busca mantém a meta provisória de até 300 ms para 10.000 exemplares, com medição registrada.
- **SC-1905**: Ao final, 0 trechos de OCR sem consumidor permanecem no aplicativo; o código de barras continua funcionando.
- **SC-1906**: 0 telas, textos ou permissões prometem reconhecimento por foto após a remoção.
- **SC-1907**: A suíte de comportamento mantido (busca, catálogo, código de barras e revisão) permanece verde, sem testes removidos, ignorados ou afrouxados; testes exclusivos do OCR removido saem junto com o recurso, conforme NFR-1903.
- **SC-1908**: Termos sem separador (`F150`, `GTR`) continuam sem correspondência nesta etapa; a limitação está declarada e não há regressão nos termos que já funcionavam.

## Assumptions

- A grafia do nome no cadastro é a mesma que o usuário vê na embalagem; a busca não precisa de sinônimos ou transliteração.
- Esta etapa cobre a forma com separador (`F-150`, `GT-R`, `1:64`). A forma concatenada (`F150`, `GTR`, `164`) é limitação conhecida e candidata a etapa futura, não requisito desta spec.
- O índice existente já separa as palavras por caracteres não alfanuméricos; a correção está no termo digitado, não no índice (a confirmar no plano).
- A meta de 300 ms é a provisória de R.7 e será confirmada por medição, não presumida.
- A busca do manual tem seu próprio índice e não é afetada por esta correção; o termo “manual não pode regredir” refere-se a não compartilhar indevidamente a mudança.
- O OCR de embalagem foi decidido para remoção em 2026-12-08; não há fluxo de revisão por OCR nesta entrega.
- O código de barras é o único reconhecimento visual do aplicativo e permanece como está.
- Nenhuma alteração de banco, migração, permissão, `applicationId` ou nome do aplicativo é necessária para a busca.

## Riscos

| Risco | Impacto | Mitigação |
|---|---|---|
| Tokenização diferente da usada no índice | Continuar sem encontrar termos | Testes de unidade com a mesma regra de separadores do índice e casos reais (`F-150`, `GT-R`, `1:64`) |
| Consulta com muitos termos | Lentidão em base grande | Manter o limite e a meta de 300 ms; medir com 10.000 itens |
| Regressão em acentos/prefixos | Busca piora em casos que funcionavam | Suíte existente de busca verde e casos comparativos antes/depois |
| Termos só com separadores ou especiais | Erro de consulta | Tratar como vazio e escapar/ignorar caracteres de operador |
| Remoção do OCR quebrar o código de barras | Reconhecimento deixa de funcionar | Remover apenas o provedor/parser de texto e a dependência, com teste do fluxo de código de barras |
| Sobra de texto ou permissão prometendo OCR | Usuário procura recurso inexistente | Varredura de recursos e telas; teste de que nenhuma opção de OCR aparece |

## Critérios de conclusão

- SC-1901–SC-1908 verificados com evidência real registrada (comando, saída, resultado) e limitações declaradas.
- Checklist de requisitos sem itens pendentes.
