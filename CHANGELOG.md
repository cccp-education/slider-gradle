# Changelog

All notable changes to `slider-gradle` are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [0.0.27] — 2026-12-23

### Fixed

- **Reveal.js speaker view**: `asciidoc-kernel 0.1.7` now bundles
  `reveal.js/plugin/notes/notes.js`, `zoom.js` and `search.js`, so pressing `S`
  opens the speaker view with the speaker notes instead of a 404 plugin.
- Deliverable smoke guards that every `reveal.js/...` asset referenced by the
  rendered HTML exists in the output directory (`runtime-assets` check).

## [0.0.26] — 2026-12-23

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
- **Presentations home page (opt-in)**: when `slider.dashboard` is enabled
  (CLI `-Pslider.dashboard=true`, `gradle.properties`, DSL
  `slider { dashboard.set(true) }` or YAML `dashboard: true`),
  `generateDashboard` writes a self-contained `index.html` (all decks, count,
  client-side filter, no CDN, light/dark/high-contrast theme selector persisted
  in `localStorage`) + `slides.json`; custom template via
  `-Pdeck.dashboardTemplate=<file>`. Default is `false` (standalone deck);
  `deploySlides` then excludes the hub files.
- **Deployment target cascade**: `slider.deploy.repo`, `slider.deploy.branch`,
  `slider.deploy.username` (legacy `deck.deploy*` accepted) via CLI /
  `gradle.properties` > DSL `slider {}` > YAML > scaffold placeholder;
  `deploySlides` is configuration-cache safe and reads the token from
  `GITHUB_TOKEN` / `GH_TOKEN` (never logged).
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
