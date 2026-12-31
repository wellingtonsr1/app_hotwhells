# Matriz de Cobertura — Manual do Usuário

**Versão documentada**: 0.1.0 (versionCode 1)
**Carimbo de geração**: commit e data do `manifest.json` do pacote de ajuda (`:app:generateManualHelp`), o mesmo exibido na central e conferido por `:app:verifyManualHelp`
**Conferência**: 2026-12-10 · 30 destinos · 0 órfãos (revisão da spec 020; a linha 3 é registro histórico, não destino)

Colunas conforme `specs/002-manual-usuario/contracts/coverage-contract.md`.
`Elementos documentados` = `documentados / total` da tabela do capítulo.

| # | Destino / funcionalidade | Tipo | Capítulo / seção | Elementos documentados | Evidência | Status | Observação |
|---|---|---|---|---|---|---|---|
| 1 | Painel (`dashboard`) | destino | [5. Painel](MANUAL_USUARIO_COMPLETO.md#5-painel) | 15/15 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 2 | Catálogo (`catalog`) | destino | [6. Catálogo](MANUAL_USUARIO_COMPLETO.md#6-catalogo) | 9/9 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 3 | Busca (`catalog/search`) | histórico | [7. Busca](MANUAL_USUARIO_COMPLETO.md#7-busca) | 23/23 | `capturas/` (Apêndice A) | DOCUMENTADO | rota aposentada na spec 011; capítulo excluído da ajuda (`excluded.historicalChapters`) |
| 4 | Cadastro inicial (`catalog/create`) | destino | [8. Cadastro inicial](MANUAL_USUARIO_COMPLETO.md#8-cadastro-inicial) | 6/6 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 5 | Formulário de variante e primeiro exemplar (`catalog/variant/{modelId}`) | destino | [9. Formulário de variante e primeiro exemplar](MANUAL_USUARIO_COMPLETO.md#9-formulario-de-variante-e-primeiro-exemplar) | 14/14 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 6 | Incompletos (`catalog/incomplete`) | destino | [10. Incompletos](MANUAL_USUARIO_COMPLETO.md#10-incompletos) | 6/6 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 7 | Edição de modelo (`catalog/model/{modelId}`) | destino | [11. Edição de modelo](MANUAL_USUARIO_COMPLETO.md#11-edicao-de-modelo) | 10/10 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 7b | Tela do modelo (`catalog/model/{modelId}/detail`) | destino | [36. Tela do modelo](MANUAL_USUARIO_COMPLETO.md#36-tela-do-modelo) | 13/13 | sem captura (posterior a 22/11/2026) | DOCUMENTADO | capítulo novo da spec 012 (DG-01) |
| 8 | Edição de variante (`catalog/variant/{variantId}/edit`) | destino | [12. Edição de variante](MANUAL_USUARIO_COMPLETO.md#12-edicao-de-variante) | 7/7 | `capturas/12-edicao-variante.png` | DOCUMENTADO | acesso somente por **Incompletos** |
| 9 | Adicionar exemplar (`exemplar/add/{variantId}`) | destino | [13. Adicionar exemplar](MANUAL_USUARIO_COMPLETO.md#13-adicionar-exemplar) | 9/9 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 10 | Lista de exemplares (`catalog/variant/{variantId}/exemplars`) | destino | [14. Lista de exemplares](MANUAL_USUARIO_COMPLETO.md#14-lista-de-exemplares) | 5/5 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 11 | Detalhe do exemplar (`exemplar/{exemplarId}`) | destino | [15. Detalhe do exemplar](MANUAL_USUARIO_COMPLETO.md#15-detalhe-do-exemplar) | 20/20 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 12 | Coleções (`catalog/collections`) | destino | [16. Coleções](MANUAL_USUARIO_COMPLETO.md#16-colecoes) | 7/7 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 13 | Detalhe de coleção (`collections/{collectionId}`) | destino | [17. Detalhe de coleção](MANUAL_USUARIO_COMPLETO.md#17-detalhe-de-colecao) | 9/9 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 14 | Formulário de coleção (`collections/form`) | destino | [18. Formulário de coleção](MANUAL_USUARIO_COMPLETO.md#18-formulario-de-colecao) | 5/5 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 15 | Séries (`catalog/series`) | destino | [19. Séries](MANUAL_USUARIO_COMPLETO.md#19-series) | 13/13 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 16 | Leitura de código de barras (`catalog/barcode`) | destino | [20. Leitura de código de barras](MANUAL_USUARIO_COMPLETO.md#20-leitura-de-codigo-de-barras) | 11/11 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 17 | Duplicados (`duplicates`) | destino | [21. Duplicados](MANUAL_USUARIO_COMPLETO.md#21-duplicados) | 5/5 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 18 | Negociação (`duplicates/{exemplarId}/negotiation`) | destino | [22. Negociação](MANUAL_USUARIO_COMPLETO.md#22-negociacao) | 12/12 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 19 | Lista de desejos (`wishlist`) | destino | [23. Lista de desejos](MANUAL_USUARIO_COMPLETO.md#23-lista-de-desejos) | 9/9 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 20 | Formulário de desejo (`wishlist/form`) | destino | [24. Formulário de desejo](MANUAL_USUARIO_COMPLETO.md#24-formulario-de-desejo) | 10/10 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 21 | Financeiro (`finance`) | destino | [25. Financeiro](MANUAL_USUARIO_COMPLETO.md#25-financeiro) | 10/10 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 22 | Localizações (`locations`) | destino | [26. Localizações](MANUAL_USUARIO_COMPLETO.md#26-localizacoes) | 9/9 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 23 | Conteúdo da localização (`locations/{locationId}`) | destino | [27. Conteúdo da localização](MANUAL_USUARIO_COMPLETO.md#27-conteudo-da-localizacao) | 3/3 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 24 | Ajustes (`settings`) | destino | [28. Ajustes](MANUAL_USUARIO_COMPLETO.md#28-ajustes) | 20/20 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 25 | Backup e restauração (`settings/backup`) | destino | [29. Backup e restauração](MANUAL_USUARIO_COMPLETO.md#29-backup-e-restauracao) | 8/8 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 26 | Relatórios (`settings/reports`) | destino | [30. Relatórios](MANUAL_USUARIO_COMPLETO.md#30-relatorios) | 5/5 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 27 | Importação (`settings/import`) | destino | [31. Importação](MANUAL_USUARIO_COMPLETO.md#31-importacao) | 6/6 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 28 | Dados da coleção (`settings/data`) | destino | [32. Dados da coleção](MANUAL_USUARIO_COMPLETO.md#32-dados-da-colecao) | 9/9 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 29 | Sobre (`settings/about`) | destino | [33. Sobre](MANUAL_USUARIO_COMPLETO.md#33-sobre) | 4/4 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 30 | Privacidade (`settings/privacy`) | destino | [34. Privacidade](MANUAL_USUARIO_COMPLETO.md#34-privacidade) | 2/2 | `capturas/` (Apêndice A) | DOCUMENTADO | — |
| 31 | Comprovantes — pré-visualização/emissão (`receipts/{negotiationId}`) | destino | [42. Comprovantes](MANUAL_USUARIO_COMPLETO.md#42-comprovantes) | 12/12 | sem captura (posterior a 22/11/2026) | DOCUMENTADO | spec 040 |
| 32 | Ajustes → Comprovantes (`settings/receipts`) | destino | [42. Comprovantes](MANUAL_USUARIO_COMPLETO.md#42-comprovantes) | 12/12 | sem captura (posterior a 22/11/2026) | DOCUMENTADO | spec 040 |

## Funcionalidades transversais

| # | Destino / funcionalidade | Tipo | Capítulo / seção | Elementos documentados | Evidência | Status | Observação |
|---|---|---|---|---|---|---|---|
| 31 | Navegação principal (5 abas) | funcionalidade | [1](MANUAL_USUARIO_COMPLETO.md#1-navegacao-principal) | 5/5 | `capturas/01-painel-vazio.png` | DOCUMENTADO | — |
| 32 | Backup e restauração | funcionalidade | [29](MANUAL_USUARIO_COMPLETO.md#29-backup-e-restauracao) | 8/8 | `capturas/29b-backup-criado.png` | DOCUMENTADO | restauração executada com **Substituir** |
| 33 | Relatórios PDF/CSV/XLSX | funcionalidade | [30](MANUAL_USUARIO_COMPLETO.md#30-relatorios) | 5/5 | `capturas/30-relatorios.png` a `capturas/30e-relatorio-xlsx.png` | DOCUMENTADO | conteúdo dos 3 formatos aberto e conferido |
| 34 | Importação CSV | funcionalidade | [31](MANUAL_USUARIO_COMPLETO.md#31-importacao) | 6/6 | `capturas/31-importacao.png` a `capturas/31c-importacao-concluida.png` | DOCUMENTADO | prévia com 7 inválidas e relatório de erros aberto |
| 35 | Exportação aberta e exclusão | funcionalidade | [32](MANUAL_USUARIO_COMPLETO.md#32-dados-da-colecao) | 9/9 | `capturas/32-dados-da-colecao.png` | DOCUMENTADO | — |
| 36 | Leitura de código de barras | funcionalidade | [20](MANUAL_USUARIO_COMPLETO.md#20-leitura-de-codigo-de-barras) | 11/11 | `capturas/20-codigo-barras.png` | DOCUMENTADO | — |
| 37 | Duplicados e negociação | funcionalidade | [21](MANUAL_USUARIO_COMPLETO.md#21-duplicados) · [22](MANUAL_USUARIO_COMPLETO.md#22-negociacao) | 12/12 | `capturas/21b-duplicados-com-grupo.png` | DOCUMENTADO | — |

## Entidades de domínio

| # | Destino / funcionalidade | Tipo | Capítulo / seção | Elementos documentados | Evidência | Status | Observação |
|---|---|---|---|---|---|---|---|
| 40 | Fabricante | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |
| 41 | Modelo | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |
| 42 | Variante | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |
| 43 | Exemplar | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |
| 44 | Fotografia | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |
| 45 | Série | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |
| 46 | Coleção | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |
| 47 | Localização | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |
| 48 | Aquisição | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |
| 49 | Avaliação | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |
| 50 | Negociação | entidade | [4](MANUAL_USUARIO_COMPLETO.md#4-estrutura-do-dominio) | — | `diagramas/dominio.svg` | DOCUMENTADO | — |

## Entregáveis

| # | Destino / funcionalidade | Tipo | Capítulo / seção | Elementos documentados | Evidência | Status | Observação |
|---|---|---|---|---|---|---|---|
| 51 | MANUAL_USUARIO_COMPLETO.md | entregável | todo o manual | — | este arquivo | DOCUMENTADO | — |
| 52 | MANUAL_USUARIO_COMPLETO.pdf | entregável | todo o manual | — | `MANUAL_USUARIO_COMPLETO.pdf` | DOCUMENTADO | gerado por WeasyPrint |
| 53 | INDICE_FUNCIONALIDADES.md | entregável | — | — | `INDICE_FUNCIONALIDADES.md` | DOCUMENTADO | — |
| 54 | MATRIZ_COBERTURA.md | entregável | — | — | `MATRIZ_COBERTURA.md` | DOCUMENTADO | — |
| 55 | LIMITACOES_DOCUMENTACAO.md | entregável | — | — | `LIMITACOES_DOCUMENTACAO.md` | DOCUMENTADO | lac-01 |
| 56 | capturas/ | entregável | — | 68 imagens | `capturas/` | DOCUMENTADO | ver Apêndice A |

## Conferência automatizada

```text
destinos no código: 30
destinos na matriz: 30
diferença: 0
referências de imagem quebradas: 0  (83 figuras no manual, 0 ausentes, 0 sem texto alternativo)
capturas órfãs: 0  (68 imagens, todas referenciadas)
```

**Como conferir** (2026-12-10): `./gradlew :app:manualRoutes` grava os 30 destinos em
`app/build/generated/manual/routes.txt`; `./gradlew :app:generateManualHelp` falha quando um
capítulo cita rota inexistente ou figura ausente. Contagem de elementos por capítulo conforme a
tabela «Elementos da tela».
