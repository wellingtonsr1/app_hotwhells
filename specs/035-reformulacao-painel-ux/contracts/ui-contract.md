# UI Contract: Painel

## Sections in order
1. Header
2. Backup warning card (when applicable)
3. Main collection card ("Minha coleção", total, "Exemplares cadastrados", summary of models and variants)
4. Quick indicators (2 columns on phones, adaptive on larger screens)
5. Latest acquisitions (full-width photo card, model and date below; manufacturer and series when available)
6. Collapsible "Resumo da coleção" (starts collapsed; subtitle "Modelos, variantes, séries, coleções e avaliações"), containing in order:
   1. Financial summary
   2. Collection statistics
   3. Collection progress
   4. Latest entries
7. Empty/error/loading states

## Interactions
- Tap acquisition item -> open exemplar details.
- Tap "Ver todas" -> expand the acquisitions list in the Painel (first 5 items shown; limit 50; button becomes "Ver menos").
- Quick indicators -> informational only; not clickable.
- Tap "Resumo da coleção" -> expand or collapse the group in place; state kept across recreation.

## Accessibility
- All icons have content descriptions.
- Financial values readable by screen readers.
- Touch targets >= 48 dp.
