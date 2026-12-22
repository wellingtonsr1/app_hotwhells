# Data Model: Reformulação visual e funcional da tela Painel

## Existing entities reused

### DashboardSnapshot
- Mantido como está.
- Continua sendo calculado na leitura pelo repositório.

### DashboardEntry
- Campos existentes: id, title, subtitle, date.
- Adição proposta: `photoPath: String?` opcional, vindo da junção com a tabela `photo`.
- Adição proposta: `series: String?` opcional, vindo da junção `variant.series_id` com a tabela `series` (FR-010).
- Nenhuma migração de banco é necessária.

### CollectionProgress
- Mantido como está.
- Usado na seção de progresso das coleções.

## UI-only concepts

### QuickIndicator
- Ícone, valor, descrição e destino opcional.
- Não persistido.

### RecentAcquisitionCard
- Fotografia, modelo, fabricante, série, data.
- Não persistido.

## Validation rules
- Valores financeiros permanecem em centavos.
- Números derivados não são armazenados.
- A ausência de foto é representada por `null`, não por string vazia.
