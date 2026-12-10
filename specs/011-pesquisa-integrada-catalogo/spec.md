# Feature Specification: Pesquisa integrada ao Catálogo

**Feature Branch**: `011-pesquisa-integrada-catalogo`

**Created**: 2026-12-01

**Status**: Implementado, aguardando aprovação (G1) — 24/24 tarefas; `CatalogSearchFlowTest`, `CatalogSearchScreenTest`, `CatalogSearchPerformanceTest`

**Input**: User description: "A pesquisa iniciada na tela Catálogo deve acontecer dentro da própria tela, sem navegar para a tela Busca. Ao tocar na lupa, o campo de pesquisa aparece no Catálogo; ao digitar, a listagem do Catálogo é atualizada automaticamente a cada caractere, sem Enter; ao limpar, a listagem normal volta. A tela Busca existente permanece para os demais fluxos."

**Constituição aplicável**: `.specify/memory/constitution.md` — Art. II.5 (reutilização antes de duplicar), IV.4 (feedback de sucesso/falha), IV.6 e VII.10 (acessibilidade), IV.7 (estado preservado em interrupção do ciclo de vida), VI.10 (offline), VII.2–VII.14 (classes de janela, sem corte/sobreposição, regressão), R.7 (meta provisória de busca), V.1–V.5 e V.10 (verificação e evidência).

> **Âmbito**: uma mudança de apresentação e interação na tela Catálogo. A pesquisa passa a ser feita dentro do Catálogo, em tempo real, reutilizando o mecanismo de busca e os componentes de listagem já existentes. Nenhum requisito cria tela, rota, esquema, migração, dependência, permissão ou regra de negócio nova. A tela Busca existente permanece no aplicativo.

## Contexto e problema

Hoje a lupa do Catálogo abre uma tela independente de Busca. O usuário perde o contexto da listagem — a grade de itens do Catálogo, seus atalhos e a própria navegação inferior — e precisa interpretar os resultados em outra tela. Para quem está corrigindo ou conferindo itens do acervo, esse desvio é sentido como um salto desnecessário: a busca é uma forma de olhar a mesma listagem, não um destino à parte.

O comportamento desejado é o oposto: a lupa revela um campo de pesquisa **na própria tela Catálogo**, a listagem existente passa a mostrar apenas os itens correspondentes **a cada caractere digitado** e, ao limpar o termo, a listagem normal volta. O usuário nunca sai do Catálogo durante a pesquisa e não precisa confirmar a busca.

## Contexto técnico e reutilização (verificado em 2026-12-01)

| Área | Situação atual | O que a pesquisa integrada reaproveita |
|---|---|---|
| Entrada | A lupa do Catálogo dispara uma ação que navega para a rota `catalog/search` (tela Busca) | A lupa passa a alternar o campo inline; a rota da Busca permanece |
| Catálogo | Lista variantes em grade adaptativa; **não possui filtros, ordenação nem modos de visualização**; o estado tem variantes, carregamento e contagem de incompletos | O item, a grade, a navegação e o estado existentes |
| Busca | Tela própria com termo, filtros, ordenação e modos lista/grade/galeria; resultados representam exemplares | O **mecanismo de busca** (critérios/consulta) e a tela, preservada com seus controles |
| Resultados | A busca devolve correspondências por exemplar/variante, em formato próprio da Busca | As correspondências precisam ser mapeadas para os itens do Catálogo (variantes), sem criar cartão novo |
| Navegação | O item do Catálogo abre a tela do modelo; a Busca abre o detalhe do exemplar | O toque no resultado mantém o destino do Catálogo |
| Digitação | A Busca usa debounce curto antes de consultar | O mesmo mecanismo pode ser reutilizado, ajustado apenas se necessário para a percepção de tempo real |

> **Consequência para o plano**: a integração não é “reutilizar a tela Busca dentro do Catálogo”; é reutilizar o mecanismo de busca para restringir a listagem de variantes do Catálogo. Nenhuma consulta ou regra de busca nova deve ser criada.

## Decisões registradas

### D-12 — Tela Busca aposentada (decisão posterior à entrega, 2026-12-01)

**Decisão do produto**: depois da entrega das fases 1–7, a tela Busca foi **removida** do aplicativo. A pesquisa passa a existir **somente** no Catálogo, por termo, em tempo real. A rota `catalog/search`, `SearchScreen`, `SearchViewModel`, os filtros, a ordenação, os modos de visualização, o resultado por exemplar e a ação «Busca avançada» deixaram de existir.

**O que permanece**: `SearchRepository`, `SearchRepositoryImpl`, a tabela FTS4 `search_index`, `SearchIndexDao`, `variantIds` e o pipeline do `CatalogViewModel` (debounce de 50 ms medido em T923, `flatMapLatest`, filtro em memória na ordem do acervo). O repositório também é usado por `FindCatalogMatchesUseCase` e pela leitura de código de barras, então `core/domain` e `core:data` não foram alterados.

**Efeito nos requisitos**: **FR-922**, **FR-938** e **SC-917** ficam **revogados**; o cenário 6 de US2 deixa de se aplicar. Nenhum requisito desta spec foi reescrito para “fazer o código atual passar”: a remoção é registro de uma mudança de escopo do produto, não de uma correção de implementação.

**Efeito nos testes**: `SearchScreenTest` e `SearchPhotoReactivityTest` foram removidos junto com a tela. Em `CatalogSearchScreenTest`, o caso `buscaAvancadaDisparaCallback` e as medições do ícone removido saíram; as demais asserções (termo, limpar, encerrar, foco, alvos de 48 dp, estados vazios, janelas, fonte, paisagem) continuam intactas — nenhuma foi afrouxada. `SearchRepositoryTest` (11 casos, inclui `variantIds`) permanece verde, porque protege a busca que ficou.

### D-01 — A pesquisa integrada é por termo; filtros, ordenação e modos de visualização continuam na tela Busca

**Fato verificado no código (2026-12-01)**: a tela Catálogo não possui filtros, ordenação nem modos de visualização. Ela lista as variantes numa grade adaptativa, com os atalhos de incompletos, coleções, duplicados e código de barras. Filtros, ordenação e os modos lista/grade/galeria pertencem à tela Busca.

**Decisão**: a pesquisa integrada acrescenta apenas o **termo** à listagem do Catálogo. Os filtros, a ordenação e os modos de visualização existentes permanecem na tela Busca, que continua no aplicativo para os fluxos que os utilizam. O Catálogo não ganha uma segunda superfície de filtros nesta feature.

**Por quê**: é a menor alteração que atende ao comportamento desejado (campo + resultados na própria listagem), preserva a identidade visual do Catálogo (Art. VII.9) e evita duplicar controles (Art. II.5). A seção 4 do pedido (“filtros, ordenação, modos de visualização”) é atendida preservando esses recursos na tela Busca, não os recriando no Catálogo.

**Alternativa documentada e não adotada**: mover ou embutir o painel de filtros/ordenação/modos da Busca no Catálogo. Rejeitada por ampliar o escopo, duplicar controles e contrariar a orientação de menor alteração possível.

**Se o produto quiser filtros no Catálogo**: é uma decisão de escopo separada, que deve ser registrada e especificada antes de implementar; esta spec não a presume. Se o Catálogo vier a ter filtros ativos, o termo deve ser combinado com eles.

### D-02 — A lupa alterna o campo; limpar, encerrar e «Busca avançada» são ações distintas

**Decisão**: tocar na lupa **revela** o campo de pesquisa na área superior do Catálogo e coloca o foco nele. O campo tem três ações separadas:

- **Limpar** apaga o termo e devolve a listagem normal, mantendo o campo aberto e o teclado disponível;
- **Encerrar** (fechar/voltar) esconde o campo, encerra a pesquisa e devolve o cabeçalho normal do Catálogo;
- **Busca avançada** (FR-938) abre a tela Busca existente, com filtros, ordenação e modos de visualização intactos, para quem precisa desses recursos.

**Por quê**: RF07/RF12 e CA07/CA12 pedem limpar e encerrar como comportamentos distintos. Uma única ação ambígua faria o usuário perder o campo ao limpar o texto. Como a lupa deixa de ser o ponto de entrada da tela Busca (FR-901, FR-902), «Busca avançada» é o caminho explícito para os recursos que a pesquisa integrada não oferece, sem os duplicar no Catálogo (FR-910, FR-922).

**Alternativa documentada e não adotada**: campo de pesquisa sempre visível no Catálogo. Rejeitada por acrescentar altura permanente e alterar a aparência normal da tela fora da pesquisa.

### D-03 — Resultados são os próprios itens do Catálogo

**Decisão**: os itens correspondentes são apresentados com o mesmo componente de item, as mesmas informações, as mesmas imagens e a mesma navegação da listagem normal do Catálogo. Tocar num resultado abre o mesmo destino de detalhe que o item abriria fora da pesquisa.

**Por quê**: RF04, RF10, CA04, CA05 e CA06 exigem que o resultado pareça e se comporte como Catálogo. Uma lista de resultados paralela seria uma segunda implementação de apresentação (Art. II.5) e quebraria a continuidade visual.

**Alternativa documentada e não adotada**: reutilizar o cartão de resultado da tela Busca dentro do Catálogo. Rejeitada porque o cartão da Busca representa o exemplar e tem outra hierarquia visual; o Catálogo lista variantes e deve continuar coerente consigo mesmo.

### D-04 — Pesquisa dinâmica: filtra a cada caractere, sem confirmação

**Decisão**: a pesquisa é **incremental e em tempo real**. A filtragem começa no primeiro caractere e a listagem é recalculada a cada novo caractere ou remoção, sem Enter, botão de pesquisar ou confirmação. O mecanismo de debounce existente é reutilizado com intervalo de **no máximo 150 ms**, ajustável para baixo por medição (FR-936). A lista MUST NOT passar por estado intermediário entre dois termos e MUST preservar a rolagem em **100% dos refinos em que o primeiro item visível continuar no conjunto filtrado**; quando ele deixar de existir, a lista volta ao topo sem animação (FR-937).

**Por quê**: RF13–RF20 e CA13–CA17 pedem resposta a cada caractere, termos parciais e sensação de fluidez. Consultar a cada tecla sem cuidado pode gerar consultas excessivas; ignorar o debounce existente pode duplicar a lógica. A decisão equilibra as duas exigências.

**Alternativa documentada e não adotada**: pesquisa somente ao confirmar (Enter/botão). Rejeitada por contrariar RF17/CA16 e a expectativa de tempo real.

**Alternativa documentada e não adotada**: debounce longo para “economizar” consultas. Rejeitada por prejudicar a percepção de resposta imediata e a redução progressiva da lista (RF15).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Pesquisar sem sair do Catálogo, em tempo real (Priority: P1)

O colecionador está na tela Catálogo, toca na lupa e vê o campo de pesquisa aparecer ali mesmo. A partir do **primeiro caractere** digitado, a própria listagem do Catálogo começa a mostrar apenas os itens correspondentes; cada novo caractere refina a lista, e apagar caracteres amplia os resultados novamente. Não há Enter, botão de pesquisar nem confirmação. Ao limpar o termo, a listagem normal volta; ao encerrar, o campo some e o Catálogo volta ao estado habitual.

**Why this priority**: é o valor central da mudança — transformar a busca de um destino separado em uma forma de filtrar a listagem que já está na frente do usuário, com resposta imediata.

**Independent Test**: abrir o Catálogo, tocar na lupa, digitar o primeiro caractere de um termo que corresponda a itens do acervo e conferir que a lista já foi filtrada; digitar mais caracteres e conferir o refinamento; apagar caracteres e conferir a ampliação; limpar tudo e conferir a volta da listagem completa; encerrar e conferir o cabeçalho normal.

**Acceptance Scenarios**:

1. **Given** a tela Catálogo com a listagem normal, **When** o usuário toca na lupa, **Then** um campo de pesquisa aparece na própria tela, recebe foco e o usuário permanece no Catálogo.
2. **Given** o campo de pesquisa aberto, **When** o usuário digita o primeiro caractere de um termo correspondente, **Then** a listagem do Catálogo já aparece filtrada, sem confirmação adicional (CA13).
3. **Given** um termo em digitação, **When** o usuário acrescenta caracteres, **Then** a lista é refinada progressivamente, mostrando cada vez menos itens conforme o termo fica mais específico (CA14).
4. **Given** um termo em digitação, **When** o usuário apaga caracteres, **Then** os resultados são recalculados e ampliados, voltando a incluir itens que o termo mais longo excluía (CA15).
5. **Given** o campo com um termo, **When** o usuário digita, **Then** não é necessário pressionar Enter, tocar em pesquisar ou confirmar a operação (CA16).
6. **Given** digitação contínua, **When** a lista é atualizada a cada caractere, **Then** a interface permanece fluida, sem travar ou perder caracteres (CA17).
7. **Given** o campo com um termo que não corresponde a nenhum item, **When** a listagem é atualizada, **Then** aparece uma mensagem em pt-BR de que nenhum item foi encontrado, distinta do estado de acervo vazio, com caminho para limpar ou encerrar.
8. **Given** o campo com um termo e resultados exibidos, **When** o usuário aciona limpar, **Then** o termo é apagado e a listagem normal volta, mantendo o campo aberto e o teclado disponível.
9. **Given** o campo com ou sem termo, **When** o usuário aciona encerrar, **Then** o campo some, a pesquisa termina e o cabeçalho normal do Catálogo volta.
10. **Given** qualquer termo pesquisado no Catálogo, **When** a pesquisa acontece, **Then** o aplicativo não navega para a tela Busca em momento algum.

---

### User Story 2 - Preservar os recursos existentes da Busca e a identidade do Catálogo (Priority: P2)

O colecionador pesquisa no Catálogo e vê os resultados na grade de itens que já conhece, sem que a tela ganhe uma segunda barra de filtros. Quem precisa de filtros, ordenação ou dos modos lista/grade/galeria continua usando a tela Busca, que permanece no aplicativo com o comportamento atual. A pesquisa do Catálogo não duplica nem conflita com esses controles.

**Why this priority**: o pedido exige preservar filtros, ordenação e modos de visualização; como esses recursos vivem na tela Busca, preservá-los significa mantê-los lá e não recriá-los no Catálogo. Duplicá-los ampliaria o escopo e criaria duas superfícies concorrentes.

**Independent Test**: conferir que os resultados do Catálogo usam a grade e o cartão do Catálogo; acionar «Busca avançada» e conferir que a tela Busca existente abre; abrir a tela Busca e conferir que filtros, ordenação e modos de visualização continuam funcionando; conferir que o Catálogo não ganhou controles de filtro/ordenação/modo.

**Acceptance Scenarios**:

1. **Given** a pesquisa integrada com resultados, **When** a listagem é exibida, **Then** ela usa a grade e o cartão de item do Catálogo, não o cartão de resultado da Busca.
2. **Given** a tela Busca, **When** a feature é entregue, **Then** filtros, ordenação e modos de visualização continuam disponíveis e funcionando como antes.
3. **Given** o Catálogo após a feature, **When** o usuário procura controles de filtro, ordenação ou modo de visualização, **Then** eles não foram acrescentados ao Catálogo; continuam na tela Busca.
4. **Given** uma pesquisa em andamento, **When** o usuário limpa o termo, **Then** a listagem normal do Catálogo volta; se o Catálogo vier a ter filtros ativos, eles devem ser respeitados.
5. **Given** um item adicionado, editado, arquivado ou excluído durante a pesquisa, **When** a listagem é atualizada, **Then** o novo estado aparece sem recarregar manualmente.
6. **Given** o campo de pesquisa aberto, **When** o usuário aciona «Busca avançada», **Then** a tela Busca existente é aberta e seus filtros, ordenação e modos de visualização continuam disponíveis e intactos (FR-938).

---

### User Story 3 - Abrir os detalhes e continuar no Catálogo (Priority: P3)

O colecionador encontra o item pela pesquisa, toca nele e chega ao mesmo destino de detalhe que chegaria pela listagem normal. Ao voltar, o Catálogo continua com o termo e os resultados da pesquisa, e a navegação inferior permanece visível e funcional durante todo o fluxo.

**Why this priority**: pesquisar só tem utilidade se o item encontrado continuar navegável; e a navegação inferior é a garantia de que o usuário não ficou preso a uma tela sem saída.

**Independent Test**: pesquisar, tocar num resultado, conferir que o detalhe correto abre; voltar e conferir que o termo e os resultados continuam; conferir que a navegação inferior responde durante a pesquisa.

**Acceptance Scenarios**:

1. **Given** um resultado exibido na listagem do Catálogo, **When** o usuário toca no item, **Then** o mesmo destino de detalhe da listagem normal abre para aquele item.
2. **Given** um detalhe aberto a partir de um resultado, **When** o usuário volta, **Then** o Catálogo mantém o termo e os resultados.
3. **Given** a pesquisa aberta, **When** o usuário observa a tela, **Then** a navegação inferior continua visível e seus destinos continuam funcionando.
4. **Given** a navegação inferior, **When** o usuário troca de aba e volta ao Catálogo, **Then** o aplicativo não cria entradas duplicadas no histórico nem perde o estado de forma inconsistente.

---

### User Story 4 - A pesquisa se adapta à janela, ao tema e à fonte (Priority: P4)

A pesquisa integrada funciona em janela compacta (a partir de 360 dp), média e expandida, em retrato e paisagem, nos temas claro e escuro e com a fonte do sistema ampliada. O campo, os resultados e as ações continuam inteiros, alcançáveis e legíveis, mesmo com o teclado aberto.

**Why this priority**: a constituição exige declarar e verificar o comportamento em cada classe de janela (Art. VII.2 e V.10); uma alteração de interface no Catálogo não pode nascer presa a um tamanho.

**Independent Test**: renderizar o Catálogo com a pesquisa aberta em 360 dp, 700 dp e 1.000 dp, nos dois temas e com fonte 200%, e conferir ausência de corte, sobreposição, rolagem horizontal e ação inalcançável.

**Acceptance Scenarios**:

1. **Given** janela compacta, **When** a pesquisa abre, **Then** o campo ocupa a largura disponível, a listagem continua em coluna única como hoje e a navegação inferior permanece visível.
2. **Given** janela média ou expandida, **When** a pesquisa abre, **Then** o campo limita a largura de leitura, a listagem aproveita o espaço conforme o comportamento atual e nada é esticado pela tela inteira.
3. **Given** fonte em 200% ou tema escuro, **When** a pesquisa é exibida, **Then** o campo, o termo, as ações de limpar/encerrar e os resultados continuam legíveis e alcançáveis, com cores do tema.
4. **Given** a janela em paisagem ou com altura reduzida, **When** o campo e os resultados são exibidos, **Then** nada fica sob insets, sob a dobra ou inacessível.
5. **Given** o teclado aberto durante a digitação, **When** o usuário digita, **Then** o campo e os resultados permanecem alcançáveis, a lista continua rolável e o teclado permanece disponível.

---

### Edge Cases

- Termo vazio: a listagem normal volta imediatamente, sem mensagem de “nenhum resultado”.
- Termo só com espaços: é tratado como vazio; a listagem normal volta.
- Primeiro caractere: a lista já é filtrada (CA13), inclusive quando o caractere é comum e corresponde a muitos itens.
- Termo parcial: a pesquisa aceita correspondência parcial, sem exigir a palavra completa (RF19).
- Acentuação e caixa: a pesquisa segue os mesmos critérios do mecanismo existente (por exemplo, “serie” encontra “Série”), sem criar regra nova.
- Caracteres especiais ou muito longos: a pesquisa não quebra, não fecha a tela e não mostra erro técnico.
- Apagar caracteres até o último: os resultados são ampliados a cada remoção; ao apagar tudo, a listagem normal volta.
- Digitação muito rápida: nenhuma tecla é perdida; a lista pode ser atualizada em sequência, sem travar a interface.
- Nenhum resultado: mensagem própria, distinta do estado de acervo vazio; o campo continua aberto e o termo visível para correção.
- Catálogo vazio: o estado de acervo vazio existente continua sendo exibido; pesquisar num acervo vazio mostra o estado de nenhum resultado, não uma tela em branco.
- Item adicionado, editado, arquivado ou excluído durante a pesquisa: a listagem reflete o novo estado, sem exigir recarregar manualmente.
- Item sem foto: mantém o marcador neutro já usado pelo Catálogo.
- Item arquivado: continua fora da listagem, como no Catálogo normal.
- Rotação, redimensionamento ou recriação da janela: o termo, os resultados e o estado aberto/fechado do campo são preservados.
- Processo encerrado em segundo plano: ao reabrir, o Catálogo volta ao estado normal; o termo não é persistido entre sessões.
- Toque duplo na lupa: o campo não abre duas vezes nem empilha entradas de navegação.
- Voltar do detalhe: o Catálogo mantém a pesquisa; voltar novamente a partir do Catálogo não cria ciclo.
- Rolagem: ao refinar a lista, a posição de rolagem é preservada em 100% dos casos em que o primeiro item visível continua no conjunto filtrado; se ele deixar de existir, a lista volta ao topo sem animação e sem estado intermediário.
- Teclado aberto em janela compacta: o campo não fica coberto; a lista permanece rolável e o teclado continua disponível.
- TalkBack/D-pad: o foco entra no campo ao abrir, as ações têm rótulo e o foco volta à lupa ao encerrar.

## Requirements *(mandatory)*

> Numeração a partir de FR-901 para não colidir com as especificações 001–010.

### Ativação e encerramento

- **FR-901**: A ação de pesquisa do Catálogo (lupa) MUST revelar um campo de pesquisa dentro da própria tela Catálogo, sem navegar para outra tela.
- **FR-902**: A pesquisa iniciada pelo Catálogo MUST NOT abrir a tela Busca; o Catálogo MUST permanecer como a tela corrente durante toda a pesquisa.
- **FR-903**: O campo MUST aceitar digitação, edição, colagem e remoção de caracteres, exibindo o termo atual.
- **FR-904**: O campo MUST ter uma ação de **limpar**, que apaga o termo em uma ação e devolve a listagem normal, e uma ação de **encerrar**, que esconde o campo e restaura o cabeçalho normal do Catálogo.
- **FR-905**: O termo, o estado aberto/fechado do campo e os resultados MUST sobreviver a rotação, redimensionamento e recriação de janela, conforme Art. IV.7.
- **FR-906**: A navegação inferior MUST permanecer visível e funcional durante a pesquisa, sem criar entradas duplicadas no histórico ao alternar abas.

### Resultados e convivência com o Catálogo

- **FR-907**: Enquanto o termo não for vazio, a listagem do Catálogo MUST exibir somente os itens correspondentes, usando os mesmos critérios e regras do mecanismo de pesquisa já existente.
- **FR-908**: Os resultados MUST ser atualizados automaticamente à medida que o termo muda, sem ação adicional de confirmação.
- **FR-909**: Com o termo vazio, o Catálogo MUST voltar a exibir sua listagem normal; se o Catálogo tiver filtros ativos, eles MUST ser respeitados. Hoje o Catálogo não possui filtros próprios; os filtros existentes permanecem na tela Busca.
- **FR-910**: A pesquisa integrada MUST NOT adicionar filtros, ordenação ou modos de visualização ao Catálogo; esses controles MUST permanecer na tela Busca, com o comportamento atual.
- **FR-911**: Os resultados MUST usar a mesma apresentação de item do Catálogo — imagem, informações, contagens e ações — e MUST preservar a navegação existente para os detalhes.
- **FR-912**: Quando nenhum item corresponder, o Catálogo MUST exibir uma mensagem em pt-BR de nenhum resultado, distinta do estado de acervo vazio, mantendo o termo visível e o caminho para limpar ou encerrar.
- **FR-913**: A pesquisa MUST NOT alterar dados, regras de ordenação, composição de itens ou tratamento de itens arquivados do Catálogo; ela apenas restringe o que é exibido.
- **FR-914**: Tocar num resultado MUST abrir o mesmo destino de detalhe que o item abriria na listagem normal; ao voltar, o termo e os resultados MUST ser preservados.

### Pesquisa dinâmica e incremental (Live Search)

- **FR-928**: A filtragem MUST começar assim que o usuário digitar o primeiro caractere (RF13).
- **FR-929**: Cada novo caractere digitado MUST atualizar imediatamente os resultados apresentados, na própria tela e sem ação adicional (RF14; ver FR-908 e FR-932).
- **FR-930**: A lista MUST ser progressivamente reduzida conforme o termo aumenta e os critérios são refinados (RF15).
- **FR-931**: A remoção de caracteres MUST recalcular e ampliar novamente os resultados correspondentes (RF16).
- **FR-932**: A pesquisa MUST funcionar sem pressionar Enter, tocar em pesquisar ou confirmar a operação (RF17).
- **FR-933**: A atualização MUST ocorrer na própria tela Catálogo, sem navegação para outra tela em momento algum da pesquisa (RF18; ver FR-901 e FR-902).
- **FR-934**: A pesquisa MUST aceitar termos parciais, sem exigir correspondência exata (RF19).
- **FR-935**: A correspondência textual MUST ser a mesma já usada pela tela Busca — termo parcial, sem acento, prefixo —, sem critério de busca próprio da feature (RF20; ver FR-907).
- **FR-936**: O debounce MUST ser de **no máximo 150 ms** — valor inicial, curto o bastante para a atualização ser percebida como imediata e longo o bastante para agrupar teclas rápidas — e MUST ser reduzido ou removido quando a medição de NFR-901/SC-909 indicar latência acima da meta. Dentro da janela do debounce MUST NOT haver consulta por caractere, e a consulta anterior MUST ser cancelada quando um novo termo chega (NFR-905).
- **FR-937**: A atualização MUST evitar piscadas: **0 estados intermediários** de carregamento, de lista vazia ou de «nenhum resultado» entre dois termos — a lista anterior permanece até o novo conjunto chegar. A rolagem MUST ser preservada em **100% dos refinos em que o primeiro item visível continuar no conjunto filtrado**; quando ele deixar de existir, a lista MUST voltar ao topo **sem animação** e sem estado intermediário. O campo MUST manter o foco e o teclado disponível em **100% das digitações** (Art. IV.7).

### Interface, acessibilidade e adaptação

- **FR-915**: O campo de pesquisa MUST ser integrado à estrutura visual do Catálogo, preservando tokens de tema, identidade, tipografia e a navegação inferior (Art. VII.9).
- **FR-916**: A lupa, o campo, a ação de limpar e a ação de encerrar MUST ter rótulos semânticos e alvos de toque de no mínimo 48 dp; o foco MUST ir para o campo ao abrir e voltar à lupa ao encerrar (Art. IV.6, VII.10).
- **FR-917**: O estado de resultados e a mensagem de nenhum resultado MUST ser acessíveis a leitores de tela; cada item MUST manter a descrição semântica que já tem no Catálogo (Art. IV.6).
- **FR-918**: Em janelas compacta (< 600 dp), média (600–839 dp) e expandida (≥ 840 dp), em retrato e paisagem, o campo e os resultados MUST permanecer utilizáveis, sem corte, sobreposição, rolagem horizontal ou ação inalcançável (Art. VII.2, VII.5).
- **FR-919**: Em janelas média e expandida, o campo MUST limitar a largura de leitura e a listagem MUST manter o comportamento adaptativo atual, sem esticar o conteúdo pela tela inteira (Art. VII.7).
- **FR-920**: A pesquisa MUST funcionar nos temas claro e escuro e com fonte do sistema em 100% e 200%, sem perder texto essencial nem ação (Art. VII.10).
- **FR-921**: Com o teclado aberto, o campo e os resultados MUST permanecer alcançáveis e a tela MUST respeitar os insets do sistema (Art. VII.8).

### Preservação e restrições técnicas

- **FR-922** (**revogado por D-12**): A tela Busca existente MUST permanecer disponível para os demais fluxos; seus pontos de entrada, filtros, ordenação, modos de visualização e comportamento MUST NOT ser removidos ou alterados por esta feature.
- **FR-923**: A feature MUST reutilizar o mecanismo de pesquisa existente e a listagem/apresentação do Catálogo; MUST NOT criar uma segunda implementação de pesquisa, consultas duplicadas ou regras de negócio paralelas (Art. II.5).
- **FR-924**: A feature MUST NOT alterar esquema de banco, migração, dados existentes, regras de negócio, `applicationId`, nome do aplicativo, permissões ou dependências.
- **FR-925**: As funcionalidades existentes do Catálogo MUST permanecer intactas: exibição de miniaturas, imagens, informações, navegação para detalhes, atualização após inclusão/edição/exclusão, temas claro e escuro e navegação inferior. Os filtros, a ordenação e os modos de visualização existentes MUST permanecer na tela Busca.
- **FR-926**: Todo texto visível MUST estar em pt-BR nos recursos de texto localizáveis do aplicativo, sem texto de interface fixo no código.
- **FR-927**: Os testes existentes MUST continuar verdes; nenhum teste MUST ser removido, ignorado ou afrouxado (Art. V.4).
- **FR-938** (**revogado por D-12**): Como a lupa deixa de navegar para a tela Busca (FR-901, FR-902), o campo de pesquisa do Catálogo MUST oferecer uma ação explícita de **«Busca avançada»** que abre a tela Busca existente, de modo que seus filtros, ordenação e modos de visualização permaneçam alcançáveis a partir do Catálogo (FR-910, FR-922); essa ação MUST NOT alterar o estado, os controles ou o comportamento da tela Busca e MUST ter rótulo semântico e alvo de toque de no mínimo 48 dp (Art. IV.6).

### Requisitos não funcionais

- **NFR-901**: Os resultados MUST aparecer em até 300 ms para o volume de referência de 10.000 exemplares, sem bloquear a thread principal (meta provisória de R.7, a confirmar com medição).
- **NFR-902**: A digitação MUST NOT causar perda de caracteres, travamento perceptível ou atualização da lista em saltos que escondam o campo. Critério verificável: a inserção contínua de **20 caracteres** MUST resultar no termo completo no campo (**0 caracteres perdidos**), com **0 passagens por estado vazio ou de carregamento** e **nenhum bloqueio da thread principal superior a 100 ms** durante a digitação.
- **NFR-903**: Tudo MUST funcionar offline, sem permissão nova e sem telemetria (Art. VI.10).
- **NFR-904**: Abrir, limpar e encerrar a pesquisa MUST NOT criar entradas adicionais no histórico de navegação.
- **NFR-905**: O número de consultas durante uma digitação MUST ser limitado (por debounce ou cancelamento de consultas anteriores), sem consultas por caractere quando o mecanismo existente já as evita.
- **NFR-906**: A interface MUST permanecer fluida durante a digitação contínua: **0 piscadas** (nenhum estado intermediário), **0 saltos de rolagem** quando o primeiro item visível continua no conjunto e **0 perdas de foco** do campo; o bloqueio da thread principal MUST NOT exceder 100 ms por caractere (NFR-902).

### Key Entities

- **Item do Catálogo**: representação já existente na listagem (modelo/variante, foto, informações e contagem). A pesquisa não cria uma nova entidade de item.
- **Termo de pesquisa**: texto digitado pelo usuário; é estado transitório de interface, não dado de negócio persistido.
- **Resultado**: subconjunto dos itens do Catálogo que correspondem ao termo (e a filtros ativos, se houver). Não é uma coleção persistida nem uma segunda fonte de dados.

## Window Classes *(obrigatório pela Art. VII.2)*

| Classe de janela | Comportamento da pesquisa |
|---|---|
| **Compacta** (< 600 dp) | Campo ocupa a largura disponível na área superior; listagem continua em coluna única como hoje; navegação inferior visível; teclado não cobre o campo nem torna a lista inacessível. |
| **Média** (600–839 dp) | Campo com largura de leitura limitada; grade mantém as colunas adaptativas atuais; navegação inferior visível; sem rolagem horizontal. |
| **Expandida** (≥ 840 dp) | Campo integrado à área superior com largura máxima; grade mantém o aproveitamento atual do espaço; sem rolagem horizontal; ações visíveis. |
| **Paisagem / altura compacta** | Campo e resultados utilizáveis; nada sob insets ou sob a dobra; lista rolável. |
| **Fonte 200% e tema escuro** | Campo, termo, ações e resultados legíveis e alcançáveis; cores do tema; nenhum texto essencial cortado. |

## Success Criteria *(mandatory)*

- **SC-901**: 100% das pesquisas iniciadas no Catálogo mantêm o usuário no Catálogo; 0 navegações para a tela Busca a partir do Catálogo.
- **SC-902**: O usuário consegue ativar a pesquisa, digitar um termo e ver a listagem restrita sem confirmação adicional, a partir do primeiro caractere.
- **SC-903**: Limpar o termo em 1 ação restaura a listagem normal do Catálogo em 100% dos casos; se houver filtros ativos no Catálogo, eles são respeitados.
- **SC-904**: 100% dos toques em resultados abrem o mesmo detalhe da listagem normal; voltar preserva termo e resultados.
- **SC-905**: 100% das pesquisas sem correspondência exibem a mensagem de nenhum resultado, distinta do estado de acervo vazio.
- **SC-906**: A navegação inferior permanece visível e funcional em 100% dos estados de pesquisa.
- **SC-907**: Nenhuma regressão: a suíte existente do Catálogo e da tela Busca permanece verde; nenhum teste é removido, ignorado ou afrouxado.
- **SC-908**: A pesquisa funciona em compacta, média e expandida, retrato e paisagem, temas claro e escuro, fonte 100% e 200%, sem corte, sobreposição ou rolagem horizontal.
- **SC-909**: A busca responde em até 300 ms para 10.000 exemplares (meta provisória R.7), comprovada por medição reproduzível registrada.
- **SC-910**: `git diff` comprova ausência de alteração de esquema, migração, dependência, permissão, `applicationId` ou nome do aplicativo.
- **SC-911**: Ao digitar o primeiro caractere de um termo com correspondência, a lista já aparece filtrada em 100% dos casos (CA13).
- **SC-912**: Ao digitar caracteres adicionais, os resultados são atualizados progressivamente em 100% dos casos (CA14).
- **SC-913**: Ao apagar caracteres, os resultados são recalculados e ampliados em 100% dos casos (CA15).
- **SC-914**: A pesquisa funciona sem pressionar Enter em 100% dos casos (CA16).
- **SC-915**: Em digitação contínua de 20 caracteres, **0 caracteres perdidos**, **0 estados vazios ou de carregamento intermediários** e nenhum bloqueio da thread principal acima de 100 ms (CA17, NFR-902).
- **SC-916**: **100%** dos refinos preservam a rolagem quando o primeiro item visível continua no conjunto filtrado; quando ele deixa de existir, a lista volta ao topo sem animação; **0 piscadas**; o campo mantém foco e teclado em **100%** das digitações (FR-937, NFR-906).
- **SC-917** (**revogado por D-12**): 100% dos acionamentos de «Busca avançada» abrem a tela Busca existente a partir do Catálogo, com filtros, ordenação e modos de visualização disponíveis, e 0 regressões no comportamento dessa tela (FR-938, FR-922).

## Assumptions

- **Entrada**: a lupa da tela Catálogo é o único ponto de entrada da pesquisa no Catálogo; não há outro campo de busca embutido hoje.
- **Formato dos itens**: o Catálogo lista variantes; os resultados da pesquisa continuam sendo itens do Catálogo (variantes), não uma lista de exemplares como a da tela Busca.
- **Controles**: o Catálogo não tem filtros, ordenação nem modos de visualização hoje; esses recursos permanecem na tela Busca e não são duplicados (D-01).
- **Campo**: o campo aparece na área superior do Catálogo, alternado pela lupa, com ações separadas de limpar e encerrar (D-02) e com «Busca avançada» (FR-938).
- **Estado**: o termo é estado de sessão; sobrevive a rotação/recriação de janela, mas não é persistido entre sessões do aplicativo.
- **Tela Busca**: permanece no aplicativo e em suas rotas para os demais fluxos; apenas a lupa do Catálogo deixa de navegar para ela.
- **Navegação de resultados**: tocar num resultado mantém o destino de detalhe já usado pelo Catálogo (a tela do modelo); nenhuma rota nova é criada.
- **Debounce**: o mecanismo existente pode ser reutilizado; o intervalo é ajustado apenas se necessário para manter a sensação de tempo real e evitar consultas excessivas. Nenhum valor é fixado na spec; o plano e a medição definem.
- **Dados e desempenho**: o mecanismo de pesquisa existente é suficiente; a meta de 300 ms é a provisória de R.7 e será confirmada por medição, não presumida.
- **Escopo**: a mudança é de apresentação e interação; não altera banco, regras de negócio, backup, permissões ou dependências.
- **Acessibilidade**: o padrão é o já praticado no aplicativo — alvos de 48 dp, rótulos semânticos, contraste e respeito ao tamanho de fonte do sistema.

## Riscos e possíveis regressões

| Risco | Impacto | Mitigação |
|---|---|---|
| Consultas excessivas a cada tecla | Desempenho e consumo | Reutilizar o debounce/cancelamento existente; limitar consultas e medir (FR-936, NFR-905) |
| Debounce longo demais | Sensação de atraso e perda do tempo real | Intervalo curto, ajustado por medição; teste de percepção (D-04, SC-915) |
| O Catálogo lista variantes e o mecanismo de busca devolve correspondências por exemplar/variante | Resultado com formato diferente do item do Catálogo | Mapear as correspondências para os itens da listagem existente, sem criar cartão novo (D-03, FR-911) |
| Atualização da lista a cada caractere | Piscadas e saltos de rolagem | Atualização estável: 0 estados intermediários e rolagem preservada em 100% dos refinos com o primeiro item visível mantido (FR-937, SC-916) |
| Foco e teclado em janela compacta | Campo coberto ou lista inacessível | Teste instrumentado com teclado/IME e insets (FR-921) |
| Recriação de janela/rotação | Termo e resultados perdidos | Estado preservado e teste de recriação (FR-905) |
| Alteração no cabeçalho do Catálogo | Regressão visual fora da pesquisa | Campo só visível durante a pesquisa; testes de regressão da tela normal (FR-925) |
| Tela Busca sem entrada a partir do Catálogo | Fluxo existente pode ficar sem ponto de entrada | Manter a tela e suas rotas; verificar e registrar os demais pontos de entrada antes de remover qualquer acesso (FR-922) |
| Expectativa de filtros no Catálogo | Escopo divergente do código atual | D-01 registra que filtros/ordenação/modos vivem na Busca; se o produto quiser no Catálogo, é escopo separado |

## Matriz de rastreabilidade

| Requisito | Princípio | Verificação |
|---|---|---|
| FR-901–FR-906 | Art. IV.7, IV.6, VII.2 | Testes instrumentados de ativação, limpeza, encerramento e recriação |
| FR-907–FR-914 | Art. II.5, IV.4, VI.10 | Testes de pesquisa, restauração, nenhum resultado e navegação |
| FR-928–FR-937 | Art. II.5, IV.4, VII.10, R.7 | Testes de primeiro caractere, refino, remoção, ausência de Enter, parcial, fluidez, debounce e rolagem |
| FR-915–FR-921 | Art. VII.5, VII.7, VII.8, VII.10 | Testes responsivos e de acessibilidade nas classes de janela |
| FR-922–FR-927 | Art. II.5, V.4, V.10 | Suíte de regressão do Catálogo e da Busca; `git diff` |
| FR-938 | Art. II.5, IV.6, VII.10 | Teste instrumentado da ação «Busca avançada» e da abertura da tela Busca; `SearchScreenTest` verde |
| NFR-901–NFR-906 | R.7, V.8 | Medição reproduzível registrada |

## Plano preliminar de implementação *(detalhamento na fase `/speckit-plan`)*

1. **Inspeção**: mapear o estado atual do Catálogo (lista de variantes, carregamento, contagem de incompletos) e o mecanismo de busca usado pela tela Busca; identificar o ponto único de consulta e o mapeamento de correspondências para itens do Catálogo.
2. **Estado**: acrescentar o termo de pesquisa e o estado aberto/fechado do campo ao estado já existente do Catálogo, sem criar uma segunda fonte de estado nem uma segunda fonte de resultados. Preservar o estado em recriação de janela.
3. **Consulta**: restringir a listagem de variantes pelas correspondências do mecanismo de busca, reutilizando a consulta existente; quando não houver termo, manter o caminho atual sem alteração. Não acrescentar filtros, ordenação ou modos de visualização ao Catálogo.
4. **Tempo real**: reutilizar o debounce/cancelamento existente, ajustando o intervalo apenas se necessário; garantir atualização a cada caractere (inclusive o primeiro), refino progressivo e ampliação ao apagar, sem Enter.
5. **Interface**: integrar o campo à área superior do Catálogo, com limpar e encerrar, foco, rótulos e alvos de 48 dp; manter a listagem e o item existentes.
6. **Estabilidade visual**: 0 estados intermediários entre termos, rolagem preservada em 100% dos refinos com o primeiro item visível mantido (ao desaparecer, topo sem animação) e teclado disponível durante toda a digitação (FR-937).
7. **Estados**: mensagem de nenhum resultado distinta do acervo vazio; restaurar a listagem ao limpar; esconder o campo ao encerrar.
8. **Preservação**: manter a tela Busca e suas rotas, com filtros, ordenação e modos de visualização intactos; remover apenas a navegação da lupa do Catálogo para ela.
9. **Testes**: ativação, primeiro caractere, digitação/refino, remoção/ampliação, ausência de Enter, nenhum resultado, limpeza, restauração, abertura de detalhe, navegação inferior, temas, classes de janela, recriação e regressão da Busca.
10. **Verificação**: compilar, rodar os testes focados e a regressão; medir a resposta para 10.000 exemplares; registrar evidência real; confirmar por `git diff` que não houve mudança de esquema, dependência, permissão, `applicationId` ou nome.

## Critérios de conclusão

- Comportamento implementado conforme esta spec, com a pesquisa dentro do Catálogo, em tempo real, e nenhuma navegação para a Busca a partir da lupa.
- Testes automatizados cobrindo o caminho feliz, a pesquisa incremental (primeiro caractere, refino, remoção, ausência de Enter) e os casos de borda relevantes, verdes, sem remover ou afrouxar testes existentes.
- Verificação nas classes de janela compacta, média e expandida, nos dois temas e com fonte 200%, sem corte, sobreposição ou ação inalcançável.
- Tela Busca preservada e funcional, incluindo filtros, ordenação e modos de visualização.
- Evidência de execução registrada (comando, saída, resultado) e limitações declaradas.
- `git diff` sem alteração de esquema, migração, dependência, permissão, `applicationId` ou nome do aplicativo.
