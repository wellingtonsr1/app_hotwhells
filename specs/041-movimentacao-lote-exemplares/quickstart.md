# Quickstart: Validação Futura da Movimentação em Lote de Exemplares

**Feature**: `041-movimentacao-lote-exemplares` · **Data**: 2026-12-31 · **Status**: roteiro previsto; nada foi implementado nem executado nesta tarefa. **Decisões D-041-01…D-041-14 aprovadas em 2026-12-31**: D-041-01 (acesso pelo detalhe + menu do cartão; sem Catálogo), D-041-04 (seleção com filtro), D-041-06 (bloquear destino = origem real no lote; individual inalterado), D-041-10 (sem desfazer), toque na linha (FR-811) e as demais (D-041-02, 03, 05, 07, 08, 09, 11, 12, 13, 14) conforme `research.md`. Nenhuma implementação foi iniciada; aguarda autorização expressa.

> Este roteiro será usado **após** a autorização expressa e a implementação. Usar sempre dados fictícios, banco descartável e AVD/dispositivo de teste. Nunca usar o acervo real.

## Pré-requisitos (quando autorizado)

- JDK 17 em `JAVA_HOME` (ex.: `$PWD/.tools/jdk-17`) e Android SDK em `ANDROID_HOME`.
- Emulador/AVD de teste (ex.: `diecast_test`, API 36) iniciado; APK debug instalado (`br.com.diecastcollector.debug`).
- Banco de teste com: pelo menos 2 localizações ativas com hierarquia (ex.: `Estante` → `Prateleira 1`), uma localização arquivada, localizações com nomes semelhantes, exemplares fictícios OWNED (incluindo 90+ para o fluxo de busca, 1.000 para volume), exemplares de mesma variante/modelo, exemplo com anúncio ativo, negociação, histórico financeiro e fotos; um exemplar vendido e um arquivado para conferir exclusão do escopo.

## Comandos de teste previstos

```bash
# Suítes JVM (domínio, dados, app)
JAVA_HOME=$PWD/.tools/jdk-17 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest

# Instrumentados novos de movimentação em lote e regressão de Localizações/Etiquetas
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=\
br.com.diecastcollector.feature.locations.LocationContentsBatchSelectionTest

# Suíte relacionada (regressão do individual e integrações) — executar conforme tarefas
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<classes de locations/ficha/labels/backup>
```

Registrar evidências (logs, saídas e capturas) na pasta de evidências do teste/auditoria; nunca declarar desempenho sem medição registrada.

## Roteiro manual (AVD com dados fictícios)

1. **Pontos de acesso** (D-041-01): abrir `Localizações` → cartão «Estante» → menu de três pontos → «Mover exemplares»: abre o detalhe em modo de seleção. Abrir o detalhe de «Estante» (toque no cartão) → ações «Etiquetar esta localização», «Etiquetar itens» e «Mover exemplares» visíveis; tocar em «Mover exemplares». Conferir que no **Catálogo** não existe ação nova de movimentação em lote (a ficha continua igual). Sem exemplares, a ação não aparece e o estado vazio permanece. Fora do modo de seleção, tocar em uma linha da lista abre a ficha do exemplar (como hoje).
2. **Seleção e toque na linha** (FR-811; D-041-04): marcar 1, 3 e 10 exemplares; conferir contagem e botão «Mover N exemplares» (plural/desabilitado em 0). Marcar dois exemplares da mesma variante: só o tocado é marcado. Tocar em qualquer ponto da linha ou no checkbox alterna a seleção **só** daquele exemplar e **não** abre a ficha; repetir com TalkBack ativo. Desmarcar um; «Desmarcar todos» limpa a seleção e mantém a pesquisa (não sai do modo); «Cancelar» sai do modo (com confirmação de descarte se houver seleção/observação).
3. **Pesquisa** (D-041-04): pesquisar «CKS» → marcar 15; pesquisar «Hot Wheels» → marcar 25 (soma 40); pesquisar outro modelo → marcar mais 50 (total 90). Conferir que a seleção anterior permaneceu. Com filtro ativo, «Selecionar resultados (N)» marca só os N visíveis; «Selecionar todos (M)» mostra aviso de que incluirá os M − N itens fora da pesquisa e exige confirmação; ao confirmar, marca todo o escopo (inclusive sublocalizações e itens ocultos); ao cancelar, nada muda. «Desmarcar todos» limpa a seleção e mantém a pesquisa; «Cancelar» sai do modo. Pesquisar termo sem resultado: estado vazio, seleção preservada, limpar pesquisa, continuar com os 90. Limpar/fechar/reabrir a busca: seleção preservada.
4. **Destino e observação**: tocar em «Mover 90 exemplares» → escolher destino pelo seletor com caminho hierárquico (testar nomes semelhantes, sublocalização da origem, localização raiz, localização vazia, «Sem localização»). Preencher «Observação da movimentação (opcional)» («Reorganização da coleção») e, em outra execução, deixar vazia.
5. **Validações** (D-041-06): tentar prosseguir sem destino; escolher destino igual à origem real de um dos selecionados → bloqueio com aviso (quantidade/exemplares) e a ação «Desmarcar exemplares já no destino»; usar a ação e confirmar que só os afetados saem da seleção e o avanço fica liberado; alterar o destino também resolve. Remover/alterar (em outro ponto) um exemplar selecionado antes de confirmar; destino removido/arquivado; exemplar não OWNED; execução sem seleção. Nada deve ser gravado e as mensagens devem ser claras em pt-BR. Nos testes de dados, confirmar que `moveMany` também recusa o lote inteiro quando o destino é a origem real de qualquer exemplar.
6. **Confirmação**: conferir o diálogo com origem única (origem, destino, quantidade, observação, pergunta) e com múltiplas origens (origens agrupadas com contagem, localizações de origem, total, destino). Cancelar na confirmação/destino volta à seleção preservando. Confirmar.
7. **Resultado**: mensagem de sucesso com plural e destino («90 exemplares movimentados para Caixa Preta - 02.» / «… para Sem localização.»); modo de seleção encerrado; lista/contadores/árvore atualizados sem reiniciar; exemplares movidos para fora do escopo somem e para dentro do escopo aparecem com a nova localização real; Catálogo e ficha mostram a nova localização; cada exemplar tem seu registro no histórico com origem real, destino, data/horário e a observação (quando informada); históricos anteriores intactos. Conferir que **não** existe ação «Desfazer» após o sucesso (D-041-10); a tela permanece na localização aberta.
8. **Individual (impeditivo)**: repetir o fluxo da ficha (Mover, Mover para, Sem localização, observação opcional, Cancelar, Mover, histórico) e pela ficha aberta pelo Catálogo; incluir «mover com a mesma localização + observação» (regra atual do individual, mantida por D-041-06) e conflito de versão. Deve ser idêntico ao comportamento anterior; no lote, a mesma localização é bloqueada. Conferir que a ficha continua abrindo ao tocar em um exemplar fora do modo de seleção.
9. **Cancelamento/descartes**: cancelar na seleção, no destino e na confirmação; sair com seleção/observação preenchida (diálogo de descarte); voltar do Android. Nada gravado; contadores iguais.
10. **Duplicidade/recuperação**: toque duplo em «Confirmar movimentação»; rotação durante seleção e durante processamento; fechar/encerrar o app durante a execução e reabrir; operação duplicada. Um único processamento/registro por exemplar; estado íntegro.
11. **Integrações**: gerar etiquetas de localização/itens após a movimentação; conferir relatórios por localização; conferir anúncio ativo, negociação, financeiro e comprovantes do exemplar movido (inalterados); gerar backup e restaurar (vínculos/históricos/observações preservados); modo avião (tudo funciona).
12. **UI/acessibilidade**: repetir em compacta/paisagem/tablet; fonte 200%; tema escuro; TalkBack ativo (anúncio de linha, estado de seleção, toque na linha alterna a seleção e não abre a ficha, quantidade, confirmação, erro); rolar até o último exemplar com a barra fixa visível; contraste e alvos ≥ 48 dp.

## Critérios de sucesso do roteiro

- Todos os cenários `T041-001…T041-093` aplicáveis aprovados com evidência registrada.
- `CA-824`/`CA-825` (movimentação individual) comprovados; nenhuma regressão na suíte relacionada.
- Nenhuma alteração fora do previsto (`location_id`, `movement`, `history_entry`); schema v9; backup/restauração preservados.
- Desempenho medido e registrado para 100 e 1.000 exemplares (NFR-801).
- Regras confirmadas conferidas no roteiro: acesso pelo detalhe + menu do cartão e nenhum acesso novo no Catálogo (D-041-01); seleção com filtro conforme D-041-04; bloqueio de destino = origem real no lote com ação de desmarcar e individual inalterado (D-041-06); ausência de desfazer (D-041-10); toque na linha alterna a seleção no modo de seleção e abre a ficha fora dele (FR-811).

## Fora do escopo deste roteiro

Nenhuma execução nesta tarefa; nenhum código/banco/dado real; nenhuma AFTC (o procedimento AFTC é próprio e posterior à implementação).
