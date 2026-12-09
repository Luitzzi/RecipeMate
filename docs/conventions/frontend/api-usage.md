# API usage

- The client is generated from the backend (`mise run ts-gen`). Register a new `xUiController` once in `src/api/createApi.ts`.
- Call the backend only via `useApi()`, never with `fetch` (exception: presigned uploads via `putFile`).
- Hooks in `common/hooks`: `useFetchOnce` (load on mount), `useFetch` (reload on deps), `useMutation` (create/update/delete).
- Show errors with `useNotification()`.
- Flows combining several calls go into a page hook (`page/<page>/hooks/`, e.g. `useFolderActions`).

```tsx
const { example } = useApi();
const [examples, loading] = useFetchOnce(() => example.getAll());
const [save, , saving] = useMutation((dto: ExampleUiDTO) => example.create(dto));
```
