# Quickstart: verificar a integração de anúncios com negociações

Pré-condições: app instalado em aparelho/emulador Android (API 26+); ao menos dois exemplares `OWNED` com foto e oferta de venda/troca; acesso a **Meus anúncios**; um anúncio individual ativo e um anúncio de lote ativo com dois exemplares; opcionalmente um anúncio legado `CLOSED`/`WITHDRAWN` anterior à SPEC 039.

## 1. Build e testes focados

```bash
export JAVA_HOME="$PWD/.tools/jdk-17"; export ANDROID_HOME="$PWD/.tools/android-sdk"
./gradlew :core:domain:test :core:data:test :core:ui:test :app:testDebugUnitTest --offline
./gradlew :app:assembleDebug --offline
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.AdClosureFlowTest --offline
```

(Os nomes exatos das classes/suítes finais ficam em `tasks.md`; executar também os testes de regressão listados na spec 039.)

## 2. Encerrar anúncio individual como Vendido

1. Em **Meus anúncios**, abrir o menu ⋮ de um anúncio `AVAILABLE` e tocar em **Encerrar anúncio**.
2. Conferir os quatro motivos e cancelar: nada muda.
3. Escolher **Vendido**; conferir o aviso de que o exemplar sai do acervo e os anúncios ativos vinculados serão encerrados.
4. Continuar; concluir a venda com valor válido no fluxo de negociação existente.
5. Conferir: uma única negociação concluída, um evento de conclusão, um lançamento financeiro existente, exemplar `SOLD`, todos os anúncios ativos do exemplar `CLOSED` com motivo `Vendido`, data/hora e vínculo; retorno a **Meus anúncios** com mensagem de sucesso.
6. Repetir com valor vazio/inválido e cancelar: nenhum dado alterado.

## 3. Encerrar anúncio individual como Trocado

1. Abrir **Encerrar anúncio → Trocado** em anúncio ativo de outro exemplar.
2. Concluir a troca sem exemplar recebido e depois com exemplar recebido válido: exemplar `TRADED`, anúncios ativos `CLOSED` com motivo `Trocado`, sem financeiro novo, recebido inalterado.
3. Informar o próprio exemplar ou exemplar fora do acervo como recebido: recusa em pt-BR, nada gravado.

## 4. Concluir venda/troca pela ficha do exemplar (integração inversa)

1. Criar dois anúncios ativos para o mesmo exemplar (individual e lote) e um anúncio de outro exemplar.
2. Pela ficha do exemplar, concluir **Negociar → Venda** (valor válido).
3. Conferir: os dois anúncios do exemplar ficaram `CLOSED` com motivo `Vendido`, data e vínculo; o anúncio de outro exemplar não mudou; exemplar `SOLD`.
4. Repetir com troca: motivo `Trocado`.

## 5. Desisti de vender e Outro motivo

1. Em anúncio ativo, escolher **Desisti de vender**; confirmar. Conferir: só o anúncio fica `WITHDRAWN`, exemplar `OWNED`, oferta e outros anúncios do exemplar intactos, sem negociação/financeiro/evento; reativar funciona.
2. Escolher **Outro motivo**: campo vazio bloqueia; acima de 200 caracteres bloqueia; descrição válida fica registrada; anúncio `WITHDRAWN`, exemplar `OWNED`, sem negociação/financeiro.
3. Reativar e encerrar de novo por outro motivo: o histórico mostra os dois encerramentos (o anterior não foi apagado).

## 6. Lote

1. Em anúncio de lote ativo com dois exemplares, abrir **Encerrar anúncio → Vendido**.
2. Conferir seletor de exemplar (somente `OWNED`), aviso de que o lote inteiro será encerrado e os demais ficam no acervo; cancelar não muda nada.
3. Selecionar um exemplar e concluir venda: só o exemplar negociado vira `SOLD`; o outro continua `OWNED`, sem negociação nem financeiro; o anúncio inteiro vira `CLOSED` com motivo/data/vínculo e itens preservados no histórico.
4. Tentar **Reativar** e **Compartilhar** o lote: bloqueados com mensagem pt-BR.
5. Repetir o encerramento por **Trocado** em outro lote: mesmo comportamento, sem financeiro.
6. Lote sem nenhum item `OWNED`: bloqueio explicativo ao iniciar.

## 7. Reativação, compartilhamento e registros antigos

1. Anúncio `CLOSED`/`WITHDRAWN` com exemplar `SOLD`/`TRADED`/`ARCHIVED`: **Reativar** bloqueado com explicação em pt-BR.
2. Anúncio ativo com exemplar vendido/trocado/arquivado/ausente (simulado em teste): **Compartilhar** em Meus anúncios, editor, pré-visualização, gerador, individual e lote é bloqueado imediatamente, sem abrir seletor.
3. Anúncio `CLOSED` legado com exemplar `OWNED`: compartilhar bloqueado; reativar permitido; depois de reativado, compartilhar funciona.
4. Ações antigas **Negociação concluída** e **Retirar**: não aparecem mais em Meus anúncios; **Encerrar anúncio** (quatro motivos ou **Cancelar**) é a única entrada. Registros antigos dessas ações exibem «Motivo não informado»; nenhum efeito no acervo.
5. Cancelar negociação (aberta pelo anúncio ou pela ficha): exemplar, anúncio, financeiro e eventos de conclusão inalterados; é possível tentar de novo.

## 8. Banco, legado, backup e restauração

1. Atualizar o app sobre banco v6 com anúncios existentes: migração 6 → 7 aplicada; anúncios preservados; `CLOSED`/`WITHDRAWN` antigos exibem «Motivo não informado»; nenhum motivo/data inventado.
2. Gerar backup com anúncios encerrados novos (motivo, descrição, data, vínculo, lote) e restaurar em banco vazio: dados e vínculos preservados.
3. Restaurar backup antigo (v6 ou anterior) em banco v7: anúncios restaurados como legado; nenhuma perda silenciosa.
4. Em teste automatizado, restaurar pacote com vínculo de negociação inexistente: restauração conclui, somente o vínculo inválido é removido, aviso aparece no relatório.

## 9. Acessibilidade, responsividade e ajuda

1. TalkBack: ler diálogo de motivo, aviso de lote, confirmação, campo de descrição, histórico e mensagens de bloqueio; foco inicial e ordem coerentes; botões com rótulos claros.
2. Testar em 360 dp, tablet (expansão ≥ 840 dp), paisagem, tema claro/escuro e fonte do sistema em 200%: nenhum corte, sobreposição ou ação inalcançável.
3. Ajuda contextual e manual: conferir textos dos quatro motivos, consequências, lote, bloqueios de reativação/compartilhamento e registros antigos; `HelpContextualCoverageTest` verde.
4. Regressão: executar suíte de SPEC 007, SPEC 038, gerador, Meus anúncios, compartilhamento, histórico, financeiro e backup/restauração.
