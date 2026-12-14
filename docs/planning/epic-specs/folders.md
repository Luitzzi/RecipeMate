**Release:** R2 · **Priority:** Should · [**Epic**](https://github.com/Luitzzi/RecipeMate/issues/60)

## Goal

Users group their recipes into folders ("My recipes"), e.g. "Christmas baking" or "Quick dinners". A recipe can be in
several folders. Opening a folder shows its recipes in the recipe search.

## Key decisions

- **Folders belong to exactly one user:** `FolderEntity` is an `OwnedEntity` with `owner` not nullable, there are no
  public folders. See [authorization](../../conventions/backend/authorization.md).
- **Unique names per user:** a second folder with the same name is rejected (`AlreadyExistsException`).
- **Many-to-many:** folders reference recipes, recipes don't know their folders. Deleting a folder or a recipe only
  removes the join table entries (`on delete cascade`).
- **Folder content via the recipe search:** no separate endpoint for the recipes of a folder. `RecipeFilterUiDTO.folderId`
  filters the existing search, including paging and all other filters.
- **Optional cover image:** stored like recipe images, see [Image Database](image-database.md). The image depends on
  the folder and is deleted with it or when replaced.

## Data model

```mermaid
erDiagram
    users ||--o{ folders : owns
    folders }o--o{ recipes : folder_recipes
    folders |o--o| images : cover
    folders {
        bigint id
        uuid owner_id
        string name "unique per owner"
        bigint image_id "nullable"
    }
```

## API

| Method | Path                                    | Purpose                                   |
|--------|-----------------------------------------|-------------------------------------------|
| GET    | `/api/folders/?page&size`               | Own folders, sorted by name, 20 per page  |
| POST   | `/api/folders/`                         | Create (`name`, optional `imageKey`)      |
| GET    | `/api/folders/{id}`                     | Get one folder                            |
| PUT    | `/api/folders/{id}`                     | Rename, change the image                  |
| DELETE | `/api/folders/{id}`                     | Delete, recipes stay                      |
| PUT    | `/api/folders/{id}/recipes/{recipeId}`  | Add a recipe (own or public)              |
| DELETE | `/api/folders/{id}/recipes/{recipeId}`  | Remove a recipe                           |

Paging follows the [pagination convention](../../conventions/pagination.md).

## Components

| Component                | Responsibility                                                                  |
|--------------------------|---------------------------------------------------------------------------------|
| `FolderUiController`     | REST endpoints above                                                            |
| `FolderService`          | Access checks via `AccessGuard`, unique names, activate the cover image         |
| `FolderQueries`          | Paged folders of the owner, name check                                          |
| `RecipeQueries.isInFolder` | Folder filter of the recipe search                                            |
| `FolderPage.tsx`         | Route `/my-recipes`: endless scroll grid with "All recipes" and one card per folder |
| `FolderCard.tsx`         | Cover image, name, edit and delete actions                                      |
| `FolderModal.tsx` / `useFolderActions.tsx` | Create/edit modal with image upload, delete confirmation      |
| `RecipeSearchPage.tsx`   | Reads `folderId` from the navigation state and adds it to the filter            |

## Features

- [x] Folder CRUD with paging ([#61](https://github.com/Luitzzi/RecipeMate/issues/61))
- [x] Folder overview page with create/edit/delete modal ([#62](https://github.com/Luitzzi/RecipeMate/issues/62))
- [x] Open a folder in the recipe search
- [ ] Add a recipe to one or more folders from the recipe card in the search and from the recipe overview page
  ([#63](https://github.com/Luitzzi/RecipeMate/issues/63))
- [ ] Mate folder tools ([#67](https://github.com/Luitzzi/RecipeMate/issues/67)), see [Mate AI](ai-assistance.md)

## Open questions

- Image loading for folders ([#73](https://github.com/Luitzzi/RecipeMate/issues/73)): `loadReservedImage` only accepts
  `RESERVED` images. An unchanged image is skipped in `FolderMapper.updateEntity`; to be discussed with Luis.
- The folder ID is passed as navigation state, so a reload or a shared link loses the folder filter. Use a URL parameter?
- Show the number of recipes on the folder card?
