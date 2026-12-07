# i18n

- No hard coded user facing texts, always `t()`.
- Files: `frontend/locales/<lang>/<namespace>.json`. `common` (default) for reusable texts, one namespace per feature.
- Keys: nested, camelCase, semantic (`recipe.form.title`), never the English text. Add to `en` first (keys are type checked against it).
- Languages: `de`, `en` (fallback). Setup in `src/i18n/i18n.ts`.

```tsx
const { t } = useTranslation("recipe");
t("portions", { count }); // keys portions_one / portions_other
```

New namespace: create the JSON files and register them in `i18n.ts` (`resources`, `ns`).
New language: additionally extend `supportedLanguages`, `antdLocales` in `App.tsx` and import `dayjs/locale/<lang>`.
