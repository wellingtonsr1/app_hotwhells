# Quickstart — validação da classificação de raridades

**Feature**: `021-classificacao-raridades` | **Date**: 2026-12-10 | **Plano**: [plan.md](./plan.md)

Guia de execução para provar que a funcionalidade funciona de ponta a ponta. Não contém implementação; os cenários correspondem aos testes T01–T24 da [spec](./spec.md).

## Pré-requisitos

- JDK 17, Android SDK com API 36, `./gradlew` do repositório.
- Para testes instrumentados: emulador/aparelho API 26+ conectado (`adb devices`).
- Nenhuma rede é necessária para a funcionalidade; o aparelho pode ficar em modo avião nos cenários offline.
- Build limpo recomendado após a migração: `./gradlew :app:assembleDebug`.

## 1. Unidade e dados (rápido)

```bash
./gradlew :core:domain:test :core:data:testDebugUnitTest
```

Esperado:
- `RarityRulesTest`: fonte elegível, situação mais forte, dedupe, validação de tiragem/ano.
- `RarityRepositoryTest` (Robolectric/Room em memória): CRUD, unicidade por alvo, projeções de selo.
- `RarityMigrationTest`: banco v4 preservado, seed de 17 tipos, índices parciais ativos.
- `RarityImportExportTest`: colunas opcionais, confirmação sem fonte recusada, reimportação idempotente, roundtrip de backup.

## 2. Migração e seed

1. Instalar a versão atual (schema 4) e criar modelo/variante/exemplar/foto/valor.
2. Instalar o build novo sobre o banco existente.
3. Abrir Catálogo, ficha e histórico: dados intactos, nenhuma classificação criada.
4. Ajustes → Tipos de raridade: 17 tipos predefinidos, todos ativos.
5. Desativar "Modelo promocional", fechar e reabrir o app: continua desativado.
6. Abrir um backup v4: importa sem erro e sem classificação inventada.

## 3. Fluxo principal (US1/US4)

A partir da ficha de uma variante:

1. "Adicionar classificação" → escolher "Super Treasure Hunt (STH)".
2. Situação padrão "Informada pelo colecionador"; salvar.
2a. **Medir SC-3020**: a partir da ficha, contar os toques até a classificação salva. Caminho esperado: "Adicionar classificação" (1) → tipo (2) → salvar (3). Registrar o número no item 11; acima de 3 é falha de aceitação.
3. Confirmar selo na ficha, resumo no Catálogo e entrada em Histórico.
4. Editar para "Confirmada" com fonte de categoria "Oficial" e referência; salvar.
5. Repetir a confirmação sem fonte: botão bloqueado com a mensagem de fonte obrigatória.
6. Tentar confirmar usando apenas fonte "Colecionador": bloqueado (FR-3072).
7. Adicionar "Chase" na mesma variante: duas classificações coexistem.
8. Preencher tiragem, evento, loja e observações; deixar região vazia; salvar e reabrir.
9. Remover a classificação "Chase": confirmação explícita, demais dados e fotos intactos, histórico registra a remoção.

## 4. Error Car (US1)

1. Abrir um exemplar da variante.
2. "Registrar erro de fabricação" → "Error Car"; situação "Informada"; salvar.
3. Confirmar que o selo da variante não mudou, que o Error Car aparece em "Por exemplar" e que outro exemplar da mesma variante não recebeu a classificação.
4. Remover o Error Car: a variante e as fotos permanecem.

## 5. Catálogo, filtro e busca (US3)

Com pelo menos: variante A (TH confirmada), B (Chase informada), C (STH pendente), D (sem classificação), E (Chase + STH):

1. Abrir Catálogo: selo apenas em A, B, C e E; D sem selo; E mostra contagem 2.
2. Filtrar por "Treasure Hunt": somente A.
3. Selecionar "Chase" e "Super Treasure Hunt": aparecem B, C e E; cada uma uma vez.
4. Adicionar situação "Pendente": aparecem C e (se E tiver pendente) E; B fica fora.
5. Digitar um termo que case com B e manter o filtro: interseção correta; limpar o termo preserva o filtro e vice-versa.
6. Buscar "chase": variantes com esse tipo aparecem mesmo sem a palavra no nome do modelo.
7. Estado vazio: mensagem explica busca + filtros e oferece as duas ações de limpeza.
8. Girar a tela com filtro ativo: estado preservado.

## 6. Ficha, tema e acessibilidade (T19/T20)

1. Repetir os fluxos em tema claro e escuro: selo, chips, folha e mensagens legíveis, contraste AA.
2. Fonte em 200%: nenhum texto cortado; chips quebram linha; folha rola.
3. 360 dp, tablet/dobrável, retrato e paisagem: sem sobreposição; selo não empurra o nome do modelo.
4. TalkBack: selo anuncia contagem e situação; botões e chips têm rótulo; a folha é navegável.

## 7. Relatório (US5)

```bash
# pela tela Relatórios, gerar o inventário em PDF, XLSX e CSV
```

Esperado:
- Resumo com contagem distinta por tipo; E (Chase + STH) conta uma vez em cada tipo e uma vez no total de variantes classificadas.
- Error Car em seção própria, contado por exemplar.
- Pendentes listados apenas em "Raridades — pendentes".
- Nenhum valor financeiro somado ou alterado.
- Rodapé declara a regra de contagem.

## 8. Importação, exportação e backup (US5)

1. Exportar o inventário e conferir `raridades`, `raridade_situacao`, `raridade_fonte`, `error_cars`.
2. Importar o CSV exportado em instalação limpa: classificações recriadas, sem duplicar.
3. Importar CSV sem as colunas: comportamento atual, sem classificação.
4. Importar linha com `confirmada` e fonte de colecionador: erro localizado, nenhuma classificação confirmada.
5. Backup completo → restaurar em instalação limpa → comparar tipos, classificações, fontes, fotos e históricos.
6. Restaurar sobre banco com seed: sem tipos duplicados.

## 9. Integridade (T16/T22)

1. Anotar valor de aquisição, avaliação, fotos, notas e localização de uma variante/exemplar.
2. Classificar, confirmar, contestar e remover; conferir que nada acima mudou.
3. Conferir que o `fingerprint` da variante e os grupos de duplicados são idênticos antes e depois de classificar, confirmar e remover.
4. Unir duas variantes classificadas: classificação do mesmo tipo consolidada com a situação mais forte; fontes preservadas; histórico registra.
5. Separar exemplares para outra variante: Error Car acompanha o exemplar; classificação de variante não é copiada para a variante de destino.
6. Arquivar a variante: some das listas e do relatório ativo; reativar traz de volta.

## 10. Offline e performance

1. Modo avião: repetir os fluxos 3–6, a gestão de tipos em Ajustes, o relatório e o backup; nada exige conexão.
2. Confirmar que nenhum dado de classificação, fonte ou foto sai do aparelho e que nenhuma tela nova abre conexão (NFR-008).
3. Acervo de 10.000 exemplares (cenário existente): aplicar filtro de raridade e medir até 1 s; registrar o valor em `docs/validacao.md` com comando e aparelho.

## 11. Evidência de conclusão

Registrar em `docs/validacao.md`:
- comandos executados e contagem de testes/falhas;
- versão do build e schema (v5);
- tempo do filtro e dispositivo;
- número de toques medido para SC-3020 (esperado ≤ 3);
- confirmação de que nenhuma tela usa "rara" como rótulo/situação e de que "Error Car" é o nome do tipo;
- capturas de tema claro/escuro e 360 dp/tablet;
- qualquer limitação encontrada (ex.: CSV aplica uma situação por linha).

Critério de saída: T01–T24 aprovados, migração preservada, backup roundtrip íntegro e nenhuma alteração financeira.
