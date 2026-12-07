# Frontend techstack

TypeScript · React 19 · Vite · Ant Design v6 (+ `@ant-design/x`) · React Router · oidc-client-ts (Keycloak) · i18next · dayjs · lucide-react

Commands: `npm run dev` · `build` · `lint` · `format`. No tests yet.

## Structure

```
src/
├── api/          # useApi, httpClient
├── common/       # shared components and hooks
├── generated/    # generated from the backend, never edit
├── page/<page>/  # <Page>Page.tsx + components/, hooks/, utils/
└── theme/        # design tokens
```

Code used by one page stays in its page folder, otherwise `common/`.

## Code style

Enforced by ESLint / Prettier:

- Arrow functions, `type` instead of `interface`.
- Imports via `#/` alias, no `../`.
- API data uses the generated types, never redeclare them.
