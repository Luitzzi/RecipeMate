# Backend techstack

Java 21 · Spring Boot 4 (Web MVC, Data JPA, Validation, Security) · Maven · PostgreSQL

| Library                         | Usage                                                                               |
|---------------------------------|-------------------------------------------------------------------------------------|
| **Hibernate**                   | Schema via `ddl-auto=update`, no migration tool                                     |
| **QueryDSL**                    | Complex selects only, see [conventions](bce-pattern-and-data-flow.md#repositories)  |
| **Spring Security**             | OAuth2 resource server, validates the Keycloak JWT                                  |
| **Spring AI (Anthropic)**       | Chat assistant "Mate", prompts in `resources/prompts`                               |
| **AWS SDK S3**                  | Images in Garage via presigned URLs                                                 |
| **springdoc**                   | [Swagger UI](http://localhost:8080/swagger-ui.html), "Authorize" logs in at Keycloak (client `recipemate-swagger`) |
| **Lombok, MapStruct**           | Boilerplate reduction, see [conventions](bce-pattern-and-data-flow.md)              |
| **typescript-generator**        | Generates `frontend/src/generated/interface-api.ts` from `*UiDTO` / `*UiController` |

## TypeScript generation

- Runs on every compile (`process-classes`), manually `mise run ts-gen`.
- `jakarta.annotation.Nullable` fields become optional (`?`).
- Classes not referenced by a `*UiDTO` are added in `<classes>` in `pom.xml`.

## Tests

- `@SpringBootTest` + `@Transactional` against the local Postgres. S3 is mocked with `@MockitoBean`.
- Grouped by feature. Shared setup in `Abstract*Test`, test data in `*TestData`.
