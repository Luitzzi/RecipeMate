# Backend conventions

## Structure (BCE)

```mermaid
flowchart LR
    A([Request]) --> B["xUiController"]
    B -- "xUiDTO" --> C["xService"]
    C -- "xMapper" --> D["xEntity"]
    D --> E["xRepository / xQueries"]
    E --> F[(Database)]
```

| Package               | Content                                                                         |
|-----------------------|---------------------------------------------------------------------------------|
| `boundary/controller` | `xUiController`: endpoints for the frontend, no logic, no repository access     |
| `boundary/dto`        | `xUiDTO` (frontend API), `xAiDTO` (AI structured output), `xDTO` (shared/nested) |
| `service`             | `xService`: business logic, transactions, access checks                         |
| `service/mapper`      | `xMapper`                                                                       |
| `service/exception`   | Domain exceptions, mapped to `ProblemDetail` in `GlobalExceptionHandler`        |
| `entity`              | `xEntity`                                                                       |
| `repository`          | `xRepository` (Spring Data JPA), `query/xQueries` (QueryDSL)                    |

## Services

- An entity is only written by its own service. Services return DTOs, not entities.
- Spring `@Transactional` (`readOnly = true` for reads), not `jakarta.transaction.Transactional`.
- Create with `persist()` (`PersistFragment`) instead of `save()`.
- User owned entities implement `OwnedEntity` (owner `null` = public, read-only); entities with other access rules implement `AccessControlledEntity` directly. Check reads with `AccessGuard.assertCanView()` and writes with `AccessGuard.assertCanModify()`.

## Repositories

- Prefer `JpaRepository` methods (derived queries like `findAllByOwner`).
- Use QueryDSL (`xQueries`) only for complex selects: dynamic filters, joins, paging with custom order.

## Mapping

- MapStruct only for simple field mappings. Complex logic is written by hand in the same mapper.
- Unmapped target fields explicitly `@Mapping(target = "...", ignore = true)`.

## Lombok

- Single annotations only (`@Getter`, `@Setter`, ...), no `@Data` / Lombok `@Value`.
