---
name: ant-design-consistency
description: Use when writing, reviewing, or restyling Ant Design v6
  components in the frontend for token consistency, correct component APIs,
  or semantic styling. Covers component props/behavior and internal styling targets.
---

All paths are relative to the repository root.

## Source of truth for styling

`frontend/design-docs/design-tokens.md` describes the tokens defined in
`frontend/src/theme/tokens.ts` (colors, typography, spacing). Both are small,
read them directly. Never invent a value that isn't defined there; if
something is missing, say so.

## Component behavior

`frontend/design-docs/antd-docs/ant-design-documentation.txt`:
For props, variants, or behavior, search this file (e.g. with grep) for the
specific component name. Do not read the whole file — it is ~63,000 lines.

## Semantic styling (internals)

`frontend/design-docs/antd-docs/ant-design-semantic-documentation.txt`:
For customizing a component's internals — targeting a specific part like
icon, title, or actions instead of the whole component — search the file for
that component's semantic parts, and prefer the `classNames` / `styles` API
over generic CSS overrides. Do not read the whole file — it is ~11,400 lines.

If a component isn't covered in the semantic doc, it may not expose this
API yet — say so rather than assuming you missed it.
