**Release:** TODO · **Priority:** Should · [**Epic**]()

**Status:** planned, not implemented.

## Goal

Users rate recipes with 1–5 stars. Each recipe shows its average rating, which helps to find good recipes in the search
and later in the feed and newsletter.

## Key decisions (proposed)

- **One rating per user and recipe:** `RatingEntity` with a unique constraint on (`user_id`, `recipe_id`). Rating again
  overwrites the old value.
- **Only viewable recipes:** a user can rate a recipe they can view (own or public), checked via `AccessGuard`.
- **Ratings are private:** others only see the average and the count, never who rated what.
- **Average computed in the query:** no stored average on the recipe, so it can't get out of sync.
- **Deleted with the recipe or user:** `on delete cascade`, like the folder join table.

## Data model

```mermaid
erDiagram
    users ||--o{ ratings : gives
    recipes ||--o{ ratings : receives
    ratings {
        bigint id
        uuid user_id
        bigint recipe_id
        int stars "1-5"
    }
```

## API (proposed)

| Method | Path                         | Purpose                                   |
|--------|------------------------------|-------------------------------------------|
| PUT    | `/api/recipes/{id}/rating`   | Create or update the own rating (`stars`) |
| GET    | `/api/recipes/{id}/rating`   | Own rating, 404 if not rated              |
| DELETE | `/api/recipes/{id}/rating`   | Remove the own rating                     |

`RecipeUiDTO` gets `averageRating` (nullable) and `ratingCount`.

## Features

- [ ] `RatingEntity`, CRUD endpoints, access checks and tests (own / public / foreign)
- [ ] Star input on the recipe overview page
- [ ] Average rating on the recipe card and the overview page
- [ ] Sort or filter the recipe search by rating

## Open questions

- Can users rate their own recipes? It distorts the average, but helps to sort the own collection.
- Show the average from a minimum number of ratings only?
- Should Mate see ratings, e.g. to suggest well-rated recipes?
