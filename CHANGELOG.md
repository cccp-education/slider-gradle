# Changelog

All notable changes to `slider-gradle` are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased] — 0.0.26 candidate

### Added

- **Product maturity wave 1** (`SLD-PRODUCT-MATURITY`):
  - User documentation under `slider-plugin/docs-site/` (quickstart, task
    reference, export, themes, examples, i18n/accessibility, VS Code).
  - Unified `exportDeck` task (HTML/PDF/PNG) with `slider.export` pure domain
    and a Playwright export backend.
  - Theme contract `@theme` / `@description`, `listThemes` task with
    `build/slider/themes.json`, and `ocean` / `paper` example themes.
  - `scaffoldVscode` task generating `.vscode/tasks.json`,
    `.vscode/slider.code-snippets` and `.vscode/extensions.json`.
  - `previewDeck` alias (render + serve) and continuous watch guidance
    (`asciidoctorRevealJs --continuous`).
  - Consumer themes (`slides/themes/*.css`) copied next to rendered HTML so
    `:revealjs_customcss: ocean.css` works; `installPlaywright` pinned to the
    Java Playwright version.
  - Real Chromium dogfooding of `exportDeck` (HTML tree, PDF pages, PNG slides);
    generated `docs-site/index.html` and a manual docs workflow.
- **Presentations home page**: `generateDashboard` now generates a
  self-contained `index.html` (all decks, count, client-side filter, no CDN);
  custom template via `-Pdeck.dashboardTemplate=<file>`.
- **Deployment target**: default scaffold target is
  `https://github.com/pages-content/slides.git`; `deploySlides` supports
  `-Pdeck.deployRepo`, `-Pdeck.deployBranch`, `-Pdeck.deployUsername` and the
  `GITHUB_TOKEN` / `GH_TOKEN` environment token, and is configuration-cache
  safe.
- **Legacy decks**: all root decks conform to the slide budget
  (`auditDeckRender` 80 decks, 0 finding); nested `===` vertical headings open
  a new frame.
- **Delivery gate**: `full-tests.yml` runs the strict deck render audit.

### Changed

- `slider-plugin` now depends on Playwright for PDF/PNG export.

## [0.0.25] — 2026-12-22

### Added

- `SLD-MATURITY`: Kover gate ≥ 85 %, 22-language i18n/RTL variant maintenance
  (`scan*` / `repair*` / `reopen*`), handouts via `document` and runner,
  renderer capability matrix, deliverable smoke test, release train `0.0.257`.
- `SLD-COVERAGE`: coverage raised from 53.29 % to 85.35 %.
- `SLD-RENDER-FIT`: content budget audit, no-scroll code theme.
- `SLD-LEGACY-DECKS`: historical decks conformed.

## Earlier releases

See `.agents/SESSIONS_HISTORY.adoc` and the repository tags for the full
history.
