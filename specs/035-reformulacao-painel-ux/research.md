# Research: Reformulação visual e funcional da tela Painel

## Decisions

### R-001 — Reutilizar o snapshot existente
- **Decision**: Manter `DashboardRepository.observeSnapshot()` como única fonte de dados.
- **Rationale**: Preserva cálculos financeiros e estatísticos existentes e evita duplicação.
- **Alternatives considered**: Criar um novo repositório agregado; rejeitado por risco de divergência.

### R-002 — Fotografias nas últimas aquisições
- **Decision**: Estender a consulta de aquisições recentes para incluir o caminho da foto principal, sem migração de banco.
- **Rationale**: A tabela `photo` já armazena o caminho relativo; a consulta pode fazer a junção.
- **Alternatives considered**: Carregar fotos em uma segunda consulta; rejeitado por complexidade e recomposições.

### R-003 — Layout adaptativo
- **Decision**: Usar `LazyColumn` para seções e `WindowSizeClass` para a grade de indicadores.
- **Rationale**: Reutiliza o padrão já adotado pelo Painel e atende smartphones e tablets.
- **Alternatives considered**: Grade fixa de três colunas; rejeitado por truncamento em fonte ampliada.

### R-004 — Seção Destaques da coleção
- **Decision**: Não criar nova regra de negócio nem campo no banco; omitir a seção na v1 por ausência de dados de favoritos.
- **Rationale**: A constituição proíbe migração sem necessidade comprovada.
- **Alternatives considered**: Usar exemplares de maior valor como destaque; adiado para análise futura.

### R-005 — Navegação nos indicadores rápidos
- **Decision**: Tornar clicáveis apenas os cards com destino existente; os demais permanecem informativos.
- **Rationale**: Evita criar destinos inexistentes.
- **Alternatives considered**: Criar novas rotas; rejeitado por escopo.

### R-006 — Preservação de estados
- **Decision**: Manter estados de carregamento, erro e coleção vazia existentes.
- **Rationale**: Evita regressão e mantém mensagens claras.
- **Alternatives considered**: Novos estados intermediários; rejeitado por complexidade.
