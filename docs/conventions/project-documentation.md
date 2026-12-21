# Project Documentation

The documentation lives as Markdown in `docs/` next to the code ("docs as code").
Changes to the docs go through the same branches, reviews and pull requests as code changes.

## MkDocs

The Markdown files are rendered to a static website with [MkDocs](https://www.mkdocs.org/) and
the [Material](https://squidfunk.github.io/mkdocs-material/) theme.

- **Configuration:** `mkdocs.yml` defines the theme, plugins and Markdown extensions
  (e.g. Mermaid diagrams, admonitions, math).
- **Navigation:** generated from the folder structure, so a new page only needs a new file.
- **Dependencies:** the Python packages are pinned in `pyproject.toml` / `uv.lock` and installed with `uv`.
  Every developer and the pipeline render with the same versions.
- **Local preview:** `mise run docs` serves the site with live reload.

## Pipeline

A GitHub Actions workflow (`.github/workflows/pages.yml`) publishes the docs to GitHub Pages.

```mermaid
flowchart LR
    A[Push to develop<br/>touching docs] --> B[Build<br/>mkdocs build]
    B --> C[Upload<br/>pages artifact]
    C --> D[Deploy<br/>GitHub Pages]
```

- **Trigger:** a push to `develop` that changes the docs or their configuration, or a manual run.
  Code-only changes do not rebuild the docs.
- **Build:** installs the locked dependencies and renders the static site.
- **Deploy:** publishes the built site as a separate job. Deployments are serialized, so a newer
  run never gets overwritten by an older one.

The published docs therefore always reflect the current development state, without manual steps.
