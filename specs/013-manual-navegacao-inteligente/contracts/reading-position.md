# Contrato — Última posição de leitura

**Feature**: 013-manual-navegacao-inteligente · **Dono**: `ManualHistoryStore` (DataStore `manual_history`)

A posição de retomada é uma preferência local da ajuda. Não entra no banco da coleção, no backup,
na importação, nos relatórios, na sincronização ou no pacote de ajuda (FR-2025, FR-2038).

---

## 1. Formato persistido

Chave: `manual_last_position` (`stringPreferencesKey`), no mesmo `DataStore<Preferences>` do
histórico (`@ManualHistoryDataStore`, arquivo `manual_history`).

```json
{
  "topicId": "15-detalhe-do-exemplar",
  "sectionId": "regras",
  "updatedAt": "2026-12-03T18:20:11Z"
}
```

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `topicId` | String | sim | não vazio; validado contra o manifest na leitura |
| `sectionId` | String? | não | `null` quando a leitura está na introdução; validado contra `topic.sections` |
| `updatedAt` | String ISO-8601 | sim | gerado por `Clock.instant()`; usado para diagnóstico/ordenação |

Serialização compacta (sem espaços) para não inflar a preferência. Um único objeto, não uma lista.

---

## 2. API

```kotlin
public data class ReadingPosition(
    public val topicId: String,
    public val sectionId: String?,
    public val updatedAt: Instant,
)

// ManualHistoryStore
public suspend fun lastPosition(): ReadingPosition?
public suspend fun recordPosition(topicId: String, sectionId: String?)
public suspend fun clearHistory()   // apaga a lista E a posição
```

- `recordPosition` grava o objeto com o instante atual; não altera a lista de histórico.
- `recordRead` (spec 012) continua igual e não grava a posição.
- `clearHistory` remove `KEY` e `POSITION_KEY` na **mesma** transação `dataStore.edit { … }`
  (clarificação Q2).
- `lastPosition` devolve `null` para chave ausente, JSON inválido, `topicId` vazio ou
  `updatedAt` ilegível (neste último caso, mantém a posição com `Instant.EPOCH`; não derruba a
  central).

Validação contra o pacote acontece na central, não no store (o store não conhece o manifest):

```kotlin
val resume = lastPosition
    ?.takeIf { manifest.topic(it.topicId) != null }
    ?.let { position ->
        val sectionOk = position.sectionId == null ||
            manifest.topic(position.topicId)?.sections?.any { s -> s.id == position.sectionId } == true
        position.copy(sectionId = position.sectionId.takeIf { sectionOk })
    }
```

- Tópico inexistente → sem ação de retomar (posição não apagada silenciosamente; será substituída
  na próxima leitura).
- Seção inexistente → retoma no início do capítulo.
- Pacote ausente/ilegível → comportamento de erro da central; nenhuma exceção nova.

---

## 3. Gatilhos de gravação

| Evento | Grava? | Regra |
|---|---|---|
| Capítulo aberto | sim | `(topicId, null)` após o conteúdo aparecer |
| Primeira seção visível | sim | `(topicId, sectionId)` |
| Leitura no painel da central (lista-detalhe) | sim | mesma regra do leitor: capítulo ao abrir e seção visível com debounce |
| Rolagem muda a seção visível | sim, com atraso | 300–400 ms; o atraso é cancelado se mudar de novo |
| Rolagem dentro da mesma seção | não | evita gravação por quadro |
| Sumário aberto/fechado | não | é estado de interface, não posição |
| Busca/FAQ abre bloco | sim | grava o capítulo; a seção do bloco é a visível |
| Anterior/próximo/início | sim | grava o novo capítulo ao abrir; «Início» preserva a posição anterior |
| Processo encerrado | não | o último valor gravado permanece |
| Limpar histórico | apaga | lista + posição |

A gravação nunca bloqueia a interface: `viewModelScope` + `DataStore` (chamada `suspend`).

---

## 4. Leitura e apresentação na central

- `HelpHistoryViewModel` expõe `lastPosition: StateFlow<ReadingPosition?>` além de `history`.
- `refresh()` lê histórico e posição; `HelpHubScreen` já chama `refresh()` ao voltar de um capítulo.
- A central exibe uma única seção «Continuar de onde parei»; quando a posição for válida, o
  primeiro item é «Continuar leitura», com o título do capítulo e da seção, e abre
  `HelpDestination(topicId = topicId, sectionId = sectionId)`.
- Os demais itens da lista de até 5 capítulos continuam abaixo, sem repetir o capítulo já exibido
  na retomada; cada um abre o capítulo no início.
- A posição e a lista continuam sendo estados distintos no armazenamento, mas a apresentação é
  unificada e a limpeza é única (Q2).

---

## 5. Testes

| Cenário | Camada | Resultado esperado |
|---|---|---|
| Gravar/ler posição com seção | JVM/DataStore (Robolectric) | mesmo `topicId`/`sectionId`/instante |
| Gravar posição com `sectionId = null` | JVM | introdução preservada |
| JSON corrompido | JVM | `null`, sem exceção |
| `topicId` vazio | JVM | `null` |
| Limpar histórico | JVM | lista vazia **e** posição `null` |
| Posição válida | JVM | ação de retomar aparece |
| Tópico removido | JVM | ação não aparece |
| Seção removida | JVM | abre no início do capítulo |
| Processo recriado | Instrumentado | última posição disponível ao reabrir a central |
| Rolagem rápida | Instrumentado | grava a seção final, não uma intermediária por quadro |
| Backup/exportação | Regressão | nenhum arquivo/pacote novo inclui a posição |

---

## 6. Fora do contrato

Não há sincronização entre aparelhos, exportação, limite de tamanho (um objeto), migração de
esquema Room, indexação em banco ou registro da posição no histórico de 5 capítulos. O arquivo é
apagado junto com os dados do app, como qualquer preferência local.
