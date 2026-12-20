**Release:** TODO · **Priority:** Should · [**Epic**]()

## Goal

Users rate recipes with 1–5 stars and an optional comment. Each recipe shows its average rating, which helps to find
good recipes in the search and later in the feed and newsletter.

## Key decisions

- **One rating per user and recipe:** `RecipeRatingEntity` has the composite key (`recipe_id`, `owner_id`). Rating
  again overwrites the old value (`PUT .../me`).
- **Only viewable recipes:** a user can read and write ratings of a recipe they can view (own or public), checked via
  `AccessGuard.assertCanView`. See [authorization](../../conventions/backend/authorization.md).
- **Ratings are public reviews:** everyone who can view the recipe sees all ratings with stars, comment, date and
  username.
- **Average computed in the query:** `RecipeEntity.averageRating` is a Hibernate `@Formula` (`avg` over
  `recipe_ratings`), not a stored column, so it can't get out of sync. `null` if the recipe has no rating.
- **Ratings list sorted by date:** newest first, 20 per page, the client sort is ignored.

## Data model

```mermaid
erDiagram
    users ||--o{ recipe_ratings : gives
    recipes ||--o{ recipe_ratings : receives
    recipe_ratings {
        bigint recipe_id PK
        uuid owner_id PK
        int rating "1-5"
        string comment
        date date
    }
```

## API

| Method | Path                                       | Purpose                                              |
|--------|--------------------------------------------|------------------------------------------------------|
| GET    | `/api/recipies/{recipeId}/ratings/?page&size` | All ratings of the recipe, newest first, 20 per page |
| GET    | `/api/recipies/{recipeId}/ratings/me`      | Own rating, 404 if not rated                         |
| PUT    | `/api/recipies/{recipeId}/ratings/me`      | Create or update the own rating                      |
| DELETE | `/api/recipies/{recipeId}/ratings/me`      | Delete the own rating, 404 if not rated              |

`RecipeRatingUiDTO`: `rating` (1–5), `comment`, `date`, `recipeId`, `username` (set by the backend).
`RecipeUiDTO` gets `averageRating` (nullable). The rating count comes from `totalElements` of the ratings page.
Paging follows the [pagination convention](../../conventions/pagination.md).

## Components

| Component                    | Responsibility                                                                     |
|------------------------------|------------------------------------------------------------------------------------|
| `RecipeRatingUiController`   | REST endpoints above                                                               |
| `RecipeRatingService`        | Access checks via `AccessGuard`, create or update, delete                          |
| `RecipeRatingRepository`     | Paged ratings of a recipe, own rating by composite key                             |
| `RecipeRatingMapper`         | Entity ↔ DTO, sets the username                                                    |
| `DatabaseSeeder`             | Example ratings of both test users for the seeded recipes, some stay unrated       |
| `RecipeFacts.tsx`            | Fact card with the average and count, click scrolls to the ratings                 |
| `RecipeRatings.tsx`          | Ratings section: own rating first, edit/delete menu, modal with stars and comment, "load more" |
| `useRecipeRatings.ts`        | Loads own and paged ratings, save/delete, updates the average after a change       |

## Features

- [x] `RecipeRatingEntity`, CRUD endpoints and access checks
- [x] Seeded example ratings
- [x] Average rating and count on the recipe overview page
- [x] Ratings section with create/edit/delete of the own rating on the recipe overview page
- [ ] Average rating on the recipe card in the search
- [ ] Sort or filter the recipe search by rating

## Open questions

- Can users rate their own recipes? Currently allowed: it distorts the average, but helps to sort the own collection.
- Show the average from a minimum number of ratings only?
- Should Mate see ratings, e.g. to suggest well-rated recipes?
- Deleting a recipe or user must remove its ratings: no `on delete cascade` yet, add it once recipe/user deletion exists.
