# Pagination

Lists that can grow (recipes, folders, ...) are loaded page by page. The reference is the recipe search
(`RecipeUiController#filter` and `RecipeSearchPage`), folders use the same API with "load more".

```mermaid
flowchart LR
    A["Page (Pagination)"] -- "page, size" --> B["xUiController"]
    B -- "Pageable" --> C["xService"]
    C -- "Pageable" --> D["xRepository / xQueries"]
    D -- "Page&lt;xEntity&gt;" --> C
    C -- "PageUiDTO&lt;xUiDTO&gt;" --> A
```

## Backend

| Layer       | Rule                                                                                                                   |
|-------------|------------------------------------------------------------------------------------------------------------------------|
| Controller  | `@ParameterObject @PageableDefault(size = 20) Pageable pageable` as parameter, returns `PageUiDTO<xUiDTO>`           |
| Service     | Maps the entities of the `Page` to DTOs and wraps them: `PageUiDTO.from(<page of entities>.map(mapper::toUiDTO))`     |
| Data access | `xRepository` (Spring Data JPA) for simple filters, `xQueries` (QueryDSL) for dynamic filters, see below              |

- `PageUiDTO` (`content`, `page`, `size`, `totalElements`, `totalPages`) decouples the API from the JSON of Spring's `Page`.
  Never return a `Page` from a controller.
- The page is 0-based. The default size is 20.
- The order is fixed in the code (recipes: newest first, folders: by name). The `sort` of the request is **not** applied,
  so the client cannot sort by arbitrary columns. Say so in the Javadoc of the query.
- Filters are sent in the body of a `POST` (`RecipeFilterUiDTO`), page and size as query parameters:
  `POST /api/recipies/filter?page=0&size=20`. A list without filters is a `GET` with the same query parameters.
- The service gets the `Page` either from a repository method or from a QueryDSL query. **Prefer the repository method for
  simple filters**, as in [repositories](backend/bce-pattern-and-data-flow.md#repositories). Both return a `Page<xEntity>`, so the
  service looks the same.

**JPA** (fixed filter such as the owner, no dynamic criteria). Spring Data applies offset, limit and count itself. Example:

```java
// FolderRepository
Page<FolderEntity> findAllByOwnerOrderByNameAsc(UserEntity owner, Pageable pageable);

// FolderService
Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
return PageUiDTO.from(folderRepository.findAllByOwnerOrderByNameAsc(owner, unsorted).map(folderMapper::toDTO));
```

Fix the order in the method name. Do not pass the `sort` of the request on, because Spring Data appends it to the order of the
name and the client would choose the column. If the order is not part of the name, build a new `PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("name"))`.

**QueryDSL** (dynamic filters, joins, custom order). Use one predicate for the list and the count, so `totalElements` matches
the filter:

```java
public Page<RecipeEntity> findPage...(RecipeFilterUiDTO filter, UserEntity user, Pageable pageable) {
    Predicate criteria = ...;                               // used for the list and the count
    List<RecipeEntity> recipes = queryFactory.selectFrom(ENTITY)
            .where(criteria)
            .orderBy(ENTITY.id.desc())
            .offset(pageable.getOffset())
            .limit(pageable.getPageSize())
            .fetch();
    return PageableExecutionUtils.getPage(recipes, pageable, () -> getTotalCount(criteria));
}
```

## Frontend

The generated client takes `{ page, size }` and returns `PageUiDTO`. Use `useMutation`, because every page is an explicit call
(see [API usage](frontend/api-usage.md)).

**Numbered pages** (search): keep the **searched filter** in state, so changing the page does not use a form that was edited
since. A new search starts at page 0.

```tsx
const [searchedFilter, setSearchedFilter] = useState<RecipeFilterUiDTO>();
const [search, resultPage, searching] = useMutation(
  (filter: RecipeFilterUiDTO, page: number) => recipe.filter(filter, { page, size: RESULTS_PER_PAGE }),
);

<Pagination
  current={resultPage.page + 1}          // Ant Design is 1-based, the API 0-based
  pageSize={resultPage.size}
  total={resultPage.totalElements}
  showSizeChanger={false}
  hideOnSinglePage
  disabled={searching}
  onChange={(page) => search(searchedFilter, page - 1)}
/>
```

**Load more** (folders): load page 0, append every next page to a list and offer "more" while
`page + 1 < totalPages`. After a change (create, delete) reload from page 0.

## Apply it to another list

1. Backend: add `Pageable` to the controller, return `PageUiDTO`, pass the `Pageable` through the service to a repository
   method (simple filter) or a QueryDSL query (dynamic filter). Order explicitly.
2. Run `mise run ts-gen`. The client method has `page` and `size` now.
3. Frontend: take **numbered pages** for results the user browses and filters, **load more** for lists that are mostly
   read from the top.
4. Test the repository method or query: page size, `totalElements` with a filter, second page does not repeat the first.
