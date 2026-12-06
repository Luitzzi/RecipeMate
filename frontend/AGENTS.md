# Frontend

Conventions: [techstack](../docs/conventions/frontend/techstack.md) · [API usage](../docs/conventions/frontend/api-usage.md) · [design system](../docs/conventions/frontend/design-system.md) · [i18n](../docs/conventions/frontend/i18n-translations.md)

- **Styling: `design-docs/design-tokens.md` is the source of truth.** Only use its tokens (`src/theme/tokens.ts`), never invent values. If a token is missing, say so.
- Ant Design APIs / semantic styling: use the `ant-design-consistency` skill, never read `design-docs/antd-docs/` directly (very large).

## Checks

Run from `frontend/`:

- `npm run lint`
- `npm run format:check` (fix with `npm run format`)
- `npm run build` — type check + build
