# Quickstart: Verificação da Emissão de Comprovantes

**Feature**: `040-comprovantes-vendas-trocas` | **Data**: 2026-12-30 | **Spec**: [spec.md](./spec.md) | **Plano**: [plan.md](./plan.md)

Guia de verificação após a implementação. Não contém código de implementação, migração nem suíte completa; os detalhes de dados e interfaces estão em [data-model.md](./data-model.md), [contracts/ui-contract.md](./contracts/ui-contract.md) e [contracts/receipt-format.md](./contracts/receipt-format.md).

## Pré-requisitos

- JDK 17 no projeto (`JAVA_HOME=$PWD/.tools/jdk-17`).
- Android SDK configurado; emulador ou aparelho para testes instrumentados/renderização (o app funciona offline).
- Dados de teste em cópia descartável/emulador. **Nunca usar dados reais em testes destrutivos.**
- Nenhuma auditoria AFTC deve ser executada por este roteiro; ele serve de apoio à futura AFTC.

## Comandos de verificação (quando a implementação existir)

```bash
# Testes unitários dos módulos
JAVA_HOME=$PWD/.tools/jdk-17 ./gradlew :core:domain:test :core:data:test :app:testDebugUnitTest --console=plain

# Compilação e testes instrumentados (emulador/aparelho conectado)
JAVA_HOME=$PWD/.tools/jdk-17 ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest --console=plain
JAVA_HOME=$PWD/.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest --console=plain

# Manual/ajuda (quando as rotas forem adicionadas)
JAVA_HOME=$PWD/.tools/jdk-17 ./gradlew :app:generateManualHelp :app:verifyManualHelp --console=plain
```

Ajustar os filtros de teste (`--tests`) e o nome do AVD conforme o ambiente. Os comandos acima são exemplos de execução; os nomes finais das classes de teste serão definidos em `tasks.md`.

## Roteiro funcional

### 1. Venda individual

1. Em dados de teste, abrir um exemplar `OWNED`, iniciar uma negociação de venda e concluir com valor e data.
2. Conferir que o diálogo **Negociação concluída** aparece com **Emitir comprovante** e **Concluir sem comprovante**, depois da persistência.
3. Escolher **Concluir sem comprovante**: conferir que nada de comprovante foi criado e o comportamento anterior continua.
4. Repetir a venda e escolher **Emitir comprovante**: conferir pré-visualização com título, código `CP-…`, negociação, data/hora, item, valores registrados, participantes conforme opção e ressalva.
5. Salvar PDF, salvar PNG e compartilhar pelo seletor do Android. Conferir arquivo legível, acentos, imagens proporcionais, ressalva e nome `comprovante-CP-…`.
6. Conferir que exemplar, negociação, evento, oferta, anúncio, financeiro e relatórios não mudaram além do comprovante.

### 2. Troca

1. Concluir uma troca com exemplar recebido e uma troca sem recebido.
2. Emitir os comprovantes e conferir as seções **Miniaturas entregues** e **Miniaturas recebidas**, valores estimados com data da avaliação, diferença (somente com os dois lados) e **Valor informado na negociação** separado (complemento informado, quando aplicável).
3. Conferir que nenhum pagamento é afirmado, que «quem pagou» não aparece sem dado registrado e que nenhum financeiro novo foi criado.

### 3. Emissão posterior, reemissão e histórico

1. Concluir uma negociação sem emitir; abrir o histórico do exemplar e tocar em **Emitir comprovante**.
2. Reabrir pelo histórico; tocar em **Ver comprovante** e reemitir com opções diferentes; conferir mesmo código, revisão incrementada e revisão anterior preservada.
3. Conferir que negociação `OPEN`, `RESERVED` e `CANCELLED` não oferece ação de comprovante.

### 4. Opções, privacidade e personalização

1. Desligar valores, participantes, observações, fotos e alguns detalhes; conferir que a pré-visualização e o arquivo omitem somente esses dados e que os dados originais permanecem no banco.
2. Conferir padrão: participantes desligados; fotos, valores, observações e detalhes ligados.
3. Em **Ajustes → Comprovantes**, salvar formato preferido, nome de exibição/coleção/apelido, logotipo e padrões; abrir nova emissão e conferir aplicação; ajustar individualmente sem alterar os padrões.
4. Testar logotipo inválido/ausente e foto ausente/corrompida: emissão continua com fallback/placeholder.

### 5. Preservação histórica e legado

1. Após emitir, alterar nome, cor, condição e foto do exemplar; reemitir e conferir snapshot original.
2. Arquivar/remover o exemplar do acervo; conferir que o comprovante continua acessível/reemitível.
3. Em banco de teste com negociação antiga sem snapshot: primeira emissão mostra aviso de dados atuais e congela o conteúdo; nova reemissão mantém o mesmo conteúdo.
4. Simular negociação sem dados mínimos: bloqueio com motivo claro, sem invenção.

### 6. Fluxo de anúncio e anúncio em lote

1. Encerrar anúncio por **Vendido** e por **Trocado**; conferir a oferta de comprovante e que o retorno para Meus anúncios mantém a mensagem existente.
2. Em anúncio de lote, conferir que o comprovante contém somente o exemplar negociado; nenhum outro item do lote ou anúncio é alterado.

### 7. Salvar, compartilhar, imprimir e cancelar

1. Salvar PDF pelo seletor de documentos; salvar PNG na galeria (`Pictures/DiecastCollector`); conferir Android 8–9 com permissão negada tratada.
2. Abrir seletor de compartilhamento; cancelar e conferir que a negociação e o comprovante permanecem, sem erro de negociação.
3. Testar **Imprimir** com e sem serviço de impressão.
4. Gerar documento extenso (100 itens em teste de layout/render): PDF multipágina e PNG em partes numeradas, sem cortes, com totais na última parte.

### 8. Integridade, erros, offline e backup

1. Antes/depois de cada operação, comparar contagens/estados de negociação, eventos, exemplares, fotos, ofertas, anúncios, financeiro e relatórios: devem ser iguais.
2. Testar duplo toque e duas tentativas simultâneas de emissão/reemissão: um comprovante e uma revisão por solicitação.
3. Matar o app durante a geração/reabrir: negociação íntegra, sem comprovante pela metade, temporários limpos.
4. Simular falta de espaço, falha de PDF/PNG, falha de persistência, permissão negada e destino indisponível: mensagens em pt-BR, nova tentativa segura e sem efeito colateral.
5. Modo avião: todas as operações de comprovante funcionam.
6. Criar backup após emissões, restaurar e conferir comprovantes, snapshots, revisões, preferências e logotipo; restaurar backup antigo schema 7 e conferir funcionamento como legado. Conferir que PDF/PNG exportados não estão no ZIP do backup.

### 9. Migração, interface, acessibilidade e manual

1. Validar migração 7→8 com schema `8.json`, preservação de dados e restauração de backup antigo (testes automatizados).
2. Repetir o fluxo em compacta/média/expandida, retrato/paisagem, tablet, tema claro/escuro e fonte 200%: sem corte/sobreposição; documento sempre claro.
3. Com TalkBack: títulos, ações, switches, resumo de privacidade, páginas, progresso e erros são anunciados; resumo textual do documento é acessível.
4. Conferir manual/ajuda contextual nas telas novas e `verifyManualHelp`/testes de cobertura verdes.

## Resultado esperado

- Todos os critérios `CA-701…CA-732` e cenários `CT-701…CT-732` verificáveis com evidência.
- Nenhuma alteração em negociação, acervo, anúncios, financeiro ou relatórios além do comprovante/snapshot aprovados.
- Nenhuma falha aberta; testes existentes verdes.

## Limitações esperadas desta versão

- Sem venda em lote de vários exemplares, troca com mais de um item por lado ou negociação mista (registradas como propostas futuras).
- Sem forma de pagamento, desconto, valor unitário ou pagador de complemento (omitidos quando ausentes).
- Sem histórico global de negociações; ação no histórico existente por exemplar.
