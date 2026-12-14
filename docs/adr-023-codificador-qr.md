# ADR-023 — Codificador de QR Code com `com.google.zxing:core`

**Status**: aceito em 2026-12-14 · **Spec**: [023-etiquetas-identificacao](../specs/023-etiquetas-identificacao/spec.md) · **Constituição**: R.4, R.5, R.13, VI.10

## Contexto

A spec 023 exige gerar QR Code no aparelho, offline, sem serviço externo, para etiquetas de exemplar (`DCC1:EX:<uuid>`) e de localização (`DCC1:LC:<uuid>`) — FR-4008–FR-4012, NFR-4001, NFR-4011, D-04, D-08.

O projeto **já decodifica** QR e código de barras com ML Kit on-device (`com.google.mlkit:barcode-scanning` 17.3.0, `MlKitBarcodeProvider`), mas **não codifica**: o ML Kit não gera símbolos. Não existe hoje nenhuma dependência que produza uma matriz de QR.

A escolha está restrita por três fatos do projeto:

- Sem rede e sem permissão de internet (removida com `tools:node="remove"`): gerador em nuvem está fora.
- Release minificado com R8 e `shrinkResources`, arm-only (`arm64-v8a`, `armeabi-v7a`), com APK de ~20,2 MiB por causa das bibliotecas nativas do ML Kit.
- Stack fixada na Constituição (R.14/R.16): Kotlin + Compose + Room + ML Kit; a codificação é acessório, não substitui o decodificador.

## Alternativas consideradas

| Alternativa | Prós | Contras |
|---|---|---|
| **`com.google.zxing:core` 3.5.3, só para codificar** (escolhida) | Maduro e onipresente; Apache-2.0; JVM puro, sem `ContentProvider`, sem inicializador, sem rede; `QRCodeWriter` cobre versão automática e nível de correção; roda em teste JVM sem emulador | Dependência nova; exige R8 e medição de tamanho (R.13) |
| `journeyapps:zxing-android-embedded` | Traz tela de captura pronta | Só faz sentido para leitura; adiciona Activity e recursos que o app não usa (a leitura já existe); APK maior |
| Codificador próprio (Reed-Solomon + máscaras) | Zero dependência | Implementar QR completo é risco alto e manutenção permanente para um ganho de poucos KB; erros sutis só aparecem em impressão |
| Gerar QR por serviço/web (API pública) | Nenhum código local | Violaria VI.10 e III (rede proibida, dado do acervo saindo do aparelho) |
| Biblioteca Compose de QR (ex.: `qrose`) | API de UI pronta | Menos madura, ainda depende de um codificador; adiciona dependência de UI onde basta uma matriz |
| Usar ML Kit para gerar | Já presente | ML Kit não tem codificador; não é opção |

## Decisão

Adotar **`com.google.zxing:core` 3.5.3** (Apache-2.0), declarada no catálogo (`gradle/libs.versions.toml`, `zxing = "3.5.3"`, `zxing-core`) e consumida em `:core:data` (`implementation(libs.zxing.core)`), usada **apenas** por `QRCodeWriter.encode(...)` para produzir a matriz de módulos.

Regras de uso:

- Nenhuma API de leitura do zxing é usada em produção: leitura continua no ML Kit (`MlKitBarcodeProvider`), como manda a spec (FR-4038, P-07-A). O zxing só decodifica em **teste JVM** (T08).
- O codificador fica atrás de uma interface de domínio (`QrEncoder`), com a implementação zxing em `:core:data`; trocar de biblioteca depois é mudar uma classe, sem tocar em layout, PDF ou testes de formato.
- Correção de erro **M** e versão automática; zona quieta de 4 módulos aplicada pelo layout, não pelo codificador.
- Nada de rede, de inicializador automático (`androidx.startup`) ou de permissão nova.

## Impacto medido em R.13

Medição feita nesta data, com o release real (`:app:assembleRelease`, R8 + `shrinkResources`, `abiFilters = arm64-v8a, armeabi-v7a`), comparando o APK antes e depois de adicionar a dependência **com o caminho de codificação alcançável** (chamada temporária a `QRCodeWriter` em `DiecastApp.onCreate`, removida em seguida):

| Versão do APK | Bytes | Δ |
|---|---|---|
| Sem zxing (linha de base) | 21.228.323 | — |
| Com zxing 3.5.3, `QRCodeWriter` alcançável | 21.244.707 | **+16.384 bytes (+16,0 KiB, +0,077%)** |

- Sem a chamada alcançável o R8 removeria a biblioteca e a medição daria zero; por isso a sonda temporária existiu.
- O custo real fica perto do mínimo porque o R8 mantém apenas o caminho `QRCodeWriter` → `Encoder` → `ReedSolomonEncoder` → `BitMatrix`, descartando escritores de outros formatos e o leitor.
- A dependência **não** tem `ContentProvider`, `Initializer` nem reflexão: não há custo de inicialização de processo. Tempo de abertura não foi medido nesta etapa; entra na verificação de R.13/startup do plano.
- Referência de comparação: manter-se abaixo de 1% do APK é aceitável para a v1 (ADR-006 registrou +67 KB para DataStore).

## Consequências

- **Positivas**: QR gerado offline e de forma determinística; versão do símbolo e nível de correção vêm de código maduro; teste JVM consegue codificar e decodificar sem emulador, o que torna T08 rápido e determinístico.
- **Negativas**: mais uma dependência de terceiro a acompanhar; a 3.5.3 é a última linha estável e o projeto do zxing evolui devagar (risco baixo, aceito).
- **Limites**: a codificação é síncrona e rápida (~ms por símbolo); para 1.000 etiquetas o custo dominante é o PDF, não o QR (NFR-4002). O zxing não entra em: prévia, layout, PDF ou leitura, exceto como decodificador de teste.
- **Plano de substituição**: se a biblioteca ficar sem manutenção, for incompatível com `targetSdk` novo ou o tamanho crescer acima de 1% do APK, substituir a implementação de `QrEncoder` por (a) `qrose` + codificador interno, (b) `zxing-cpp` embarcado, ou (c) codificador próprio restrito a versão 3/M. A interface e os testes de formato (`contracts/label-format.md`) permanecem; só a classe de codificação muda. Nenhuma etiqueta impressa é invalidada: o conteúdo `DCC1:...` independe do codificador.
- **Riscos aceitos**: nenhum dado do acervo passa pela biblioteca (só o texto do payload); a licença Apache-2.0 é compatível com a distribuição por sideload e com o futuro AAB (R.15).

## Registro

- Spec: [`specs/023-etiquetas-identificacao/spec.md`](../specs/023-etiquetas-identificacao/spec.md) — NFR-4011, P-03-A, seção 14.
- Plano: [`specs/023-etiquetas-identificacao/plan.md`](../specs/023-etiquetas-identificacao/plan.md) — decisão D1 e tarefa do inventário de dependências.
- Inventário: [`docs/dependencias.md`](./dependencias.md) §1 recebe a linha do `com.google.zxing:core` na tarefa de implementação (R.5), com esta finalidade, versão, licença, custo e plano de substituição.
- Medição: 2026-12-14, `:app:assembleRelease` (R8 ligado), APK 21.228.323 → 21.244.707 bytes; sonda temporária removida, `git diff` dos arquivos de build limpo depois da medição.
