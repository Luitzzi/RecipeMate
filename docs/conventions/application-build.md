# Application Build

The application is built and run with Docker. Every part runs in its own container,
so the same images run on any machine with Docker installed.

## Dockerfiles

Backend and frontend each have a `Dockerfile` with **multi-stage builds**:
build tools are only used in the build stages, the final image contains only what is needed at runtime.

- **Backend:** Maven builds the Spring Boot JAR, a slim Java runtime image executes it.
- **Frontend:** the TypeScript API types are generated from the backend, then Node builds the React app.
  An nginx image serves the static files and forwards `/api` requests to the backend.
  The browser therefore only talks to one origin.

**Layer caching:** dependencies are installed before the source code is copied.
As long as `pom.xml` / `package-lock.json` do not change, rebuilds skip the dependency download.

**`.dockerignore`:** excludes local build output, `node_modules` etc. from the build context.
This keeps builds fast and reproducible.

## Compose setup

Docker Compose describes the containers, their configuration and their dependencies in one file.
There are two setups:

| File                | Purpose     | Services                                                     |
| ------------------- | ----------- | ------------------------------------------------------------ |
| `compose.yaml`      | Development | Infrastructure only: Postgres, object storage, Keycloak, mail server |
| `compose.prod.yaml` | Production  | Postgres, backend, frontend                                  |

- **Development:** backend and frontend run locally with hot reload, only the infrastructure runs in Docker
  (`mise run dev` starts everything).
- **Production:** the whole application runs in containers. Only the frontend (nginx) is exposed,
  the backend and the database are reachable only inside the Compose network.

```mermaid
flowchart LR
    U[Browser] --> F[frontend<br/>nginx]
    F -- /api --> B[backend<br/>Spring Boot]
    B --> P[(postgres)]
```

**Concepts used in both setups:**

- **Configuration via environment:** secrets and settings come from `.env`, not from the images.
  The same image runs in every environment.
- **Health checks:** dependent services start only once their dependencies are ready
  (e.g. the backend waits for the database).
- **Volumes:** persistent data (database, files) survives container restarts and rebuilds.
