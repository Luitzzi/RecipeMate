# Design system

- **`frontend/design-docs/design-tokens.md` is the source of truth for styling.** Only use its tokens
  (`frontend/src/theme/tokens.ts`), never own values. If a token is missing, discuss adding it.
- Follow Ant Design's [design principles](https://ant.design/docs/spec/introduce) and
  [components](https://ant.design/components/overview/).
- Agents: antd docs are in `frontend/design-docs/antd-docs`, accessed via the `ant-design-consistency` skill.

```tsx
<ExampleComponent style={{ marginTop: tokens.margin.small }} />
```
