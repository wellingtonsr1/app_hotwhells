# UI Contract: Painel

## Sections in order
1. Header
2. Backup warning card (when applicable)
3. Main collection card
4. Quick indicators (2 columns on phones, adaptive on larger screens)
5. Latest acquisitions
6. Financial summary
7. Collection statistics
8. Collection progress
9. Empty/error/loading states

## Interactions
- Tap acquisition item -> open exemplar details.
- Tap "Ver todas" -> existing catalog route ordered by acquisition, when available.
- Quick indicator tap -> existing destination when available.

## Accessibility
- All icons have content descriptions.
- Financial values readable by screen readers.
- Touch targets >= 48 dp.
