# RecipeMate

AI assisted recipe management: recipe import (website, image, chat), cooking mode, week planning, shopping list.

- `backend/` Spring Boot REST API, `frontend/` React + Ant Design, `docs/` MkDocs incl. conventions.
- `frontend/src/generated/interface-api.ts` is generated from backend `*UiDTO` / `*UiController`: run `mise run ts-gen` after changing them.
- All tasks: `mise tasks` (`mise run dev` starts everything).

## Conventions

The docs are the source of truth. Read the relevant ones before writing code:

- Git: [git-usage](docs/conventions/git-usage.md)
- Backend: [techstack](docs/conventions/backend/techstack.md) · [conventions](docs/conventions/backend/bce-pattern-and-data-flow.md) · [authorization](docs/conventions/backend/authorization.md) · [rate limiting](docs/conventions/backend/rate-limiting.md)
- Frontend: [techstack](docs/conventions/frontend/techstack.md) · [API usage](docs/conventions/frontend/api-usage.md) · [design system](docs/conventions/frontend/design-system.md) · [i18n](docs/conventions/frontend/i18n-translations.md)
- Backend + frontend: [pagination](docs/conventions/pagination.md)

## Checks

Run the checks of every changed area: [backend](backend/AGENTS.md#checks) · [frontend](frontend/AGENTS.md#checks).
Changed `*UiDTO` / `*UiController`: run the backend checks first, then the frontend checks.

## Answer style

- Professional, concise, structured. No filler words.
- If unsure, say so.
- If something does not fit the conventions, say so and offer an alternative.
