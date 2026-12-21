# Authorization

Access control is decided per entity and enforced in the service layer. Controllers only pass the current user
(`userService.getCurrentUser()`) as `subject` to the service.

```mermaid
flowchart LR
    A["xService"] -- "assertCanView / assertCanModify" --> B["AccessGuard"]
    B -- "isAccessibleBy / isEditableBy" --> C["AccessControlledEntity"]
    C -. "default impl." .-> D["OwnedEntity"]
    B -- "no access" --> E["NoAccessException"]
    E -- "GlobalExceptionHandler" --> F["404 Not Found"]
```

## Building blocks

| Type                     | Location       | Role                                                                                                |
|--------------------------|----------------|-----------------------------------------------------------------------------------------------------|
| `AccessControlledEntity` | `entity/authz` | Contract: `isAccessibleBy(user)`, `isEditableBy(user)`, `getEntityName()`. Pure rules, no exception |
| `OwnedEntity`            | `entity/authz` | Default rules for entities with an owner (see below)                                                |
| `AccessGuard`            | `service`      | Turns a failed rule into a `NoAccessException`. The only place that throws it for entities          |

### OwnedEntity

An entity with a nullable `owner` (`RecipeEntity`, `FolderEntity`). The rules are default methods:

| Owner        | `isAccessibleBy` | `isEditableBy` |
|--------------|------------------|----------------|
| the user     | yes              | yes            |
| another user | no               | no             |
| `null`       | yes (**public**) | no             |

- `owner == null` means public, read-only data. This exists **only for seeded standing data** and is created exclusively
  via `RecipeService.createPublic()`. All other create methods require an owner, so a missing owner can never publish an
  entity by accident. User facing sharing is not modelled with `null`, see [Sharing](#sharing-outlook).
- Entities that do not fit (shared, role based, ...) implement `AccessControlledEntity` directly and define their own
  rules.
- A column is only nullable if the entity can be public. `FolderEntity.owner` stays `optional = false`.

### AccessGuard

```java
// read
RecipeEntity recipe = recipeRepository.findById(id).orElseThrow(...);
        accessGuard.

assertCanView(recipe, subject);

// write
accessGuard.

assertCanModify(folder, subject);
```

- Call the guard in the **service**, directly after loading the entity and **before** reading or changing anything.
- Use `isEditableBy` for every write, including add/remove of relations. If a second entity is only referenced (e.g. a
  recipe added to a folder), `isAccessibleBy` on it is enough.
- Never call `isAccessibleBy` / `isEditableBy` in a service to branch on the result. If the user should not see the entity, throw.

### Dependent entities

An entity that only exists as part of another one (e.g. `ImageEntity` of a recipe or folder) has no access rules of its
own. It implements `AccessControlledEntity` directly and **delegates to its parent**:

| Parent                   | `isAccessibleBy` / `isEditableBy`                           |
|--------------------------|-------------------------------------------------------------|
| recipe or folder set     | `parent.isAccessibleBy(user)` / `parent.isEditableBy(user)` |
| none (status `RESERVED`) | only the uploader                                           |

- The parent sets the back reference when the child is attached (`RecipeEntity#activateImage`, `FolderEntity#setImage`).
  The back reference has no public setter.
- A child can be attached once. Replacing or deleting the parent's child detaches it (`FolderEntity#setImage(null)`),
  otherwise the foreign key blocks the delete.
- Effect: whatever changes the parent's rules (public, sharing) applies to its images without further code. Never copy
  the parent's visibility into the child.
- `ImageStorageService#loadReservedImages` (attach new images) is a query on the uploader and therefore the query form of the
  rule for **unattached** images.

## Roles (admin)

Besides the per entity rules there is one role: the Keycloak realm role `admin` (test user `admin` / `admin`).

| Where              | What                                                                                                  |
|--------------------|-------------------------------------------------------------------------------------------------------|
| Keycloak           | Realm role `admin`, sent in the token claim `realm_access.roles`                                      |
| `SecurityConfig`   | Maps the realm roles to authorities (`admin` → `ROLE_ADMIN`). `/api/admin/**` requires `ROLE_ADMIN` |
| `AdminUiController`| Read-only overviews (all users, recipes of a user). The only endpoints that bypass `AccessGuard`      |
| `UserAccountUiDTO` | `admin` flag for the frontend (menu entry, `AdminOnly`). The frontend check is only for display      |

- Access by role is granted **only** at the URL level in `SecurityConfig`. Never grant or deny access based on the
  role inside a service (`UserService#isCurrentUserAdmin` only reports the flag to the frontend).
- Admin endpoints are read-only. An admin cannot open or change other users' recipes through the normal endpoints:
  `AccessGuard` treats an admin like every other user.
- New admin features go under `/api/admin/**`, so they are covered by the same rule.

## Lists and queries

The guard works on a loaded entity. For lists, filtering after loading breaks paging and counts, so the rule is applied
in the query instead:

- Own entities only: derived query (`findAllByOwner`) or `xQueries`.
- Own + public: `OwnedEntity.viewableBy(ENTITY.owner, subject)`. Never write the rule in a query class yourself.
- Every query that returns entities or data derived from them (titles, counts, search) needs the predicate, not only the
  list endpoint.

!!! warning
`OwnedEntity.isAccessibleBy` (one loaded entity) and `OwnedEntity.viewableBy` (query) express the same rule twice. They stand
next to each other in the interface, change both together. `OwnedEntityVisibilityTest` fails if they differ: for several
users it compares the recipes the query finds with the recipes `isAccessibleBy` allows. A new form of the rule (e.g. sharing)
needs the same test.

## Sharing (outlook)

Sharing recipes and folders with other users is not implemented. It fits the current structure, because `isAccessibleBy` /
`isEditableBy` are the only extension points and `AccessGuard` does not change:

- Grants are stored in a table (resource, user, permission `VIEW` / `EDIT`), nothing is public. `owner` stays the
  creator.
- The shareable entities hold their grants (`@OneToMany`) and extend the rule: `isOwner(user) || hasGrant(user, VIEW)`.
  A shared base type (e.g. `SharedEntity extends OwnedEntity`) keeps the rule in one place.
- The predicate gets the same extension (`exists` subquery on the grants). Keep it next to `isAccessibleBy` like
  `OwnedEntity.viewableBy` and extend `OwnedEntityVisibilityTest` with shared recipes.
- Dependent entities (images) follow automatically.
- Do not check grants inside `AccessGuard` through a repository. Then `entity.isAccessibleBy` alone is no longer the truth and
  the predicate drift gets worse.

## Tests

For every service method that guards an entity, one test each for: own (allowed), public if applicable (allowed),
foreign (`NoAccessException`). See `RecipeAccessTest`. Rules of entities without service (`ImageEntity`) are tested as
plain unit tests, see `ImageEntityAccessTest`. For queries, assert that a foreign entity is **not** in the result.

## Checklist for new code

- [ ] Service method receives the `subject`, the controller does not decide anything.
- [ ] Entity loaded by ID goes through `AccessGuard` before use.
- [ ] Every new query/list applies `OwnedEntity.viewableBy` (or the predicate of the new rule).
- [ ] New entity: `OwnedEntity` or `AccessControlledEntity`, never an ad-hoc `owner.equals(...)` in a service.
- [ ] Tests for own / public / foreign.
