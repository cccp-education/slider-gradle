# Changelog

All notable changes to `slider-gradle` are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Changed

- Re-pinned workspace catalogue to 0.0.281 and conventions workspace plugin to 0.0.62; locks refreshed.
- CNV-20.7 — removed the local `SliderCucumberShardCoverageTest` copy in favour of the convention `verifyShardCoverage` guard (multi-line features property, tag-partitioned overlap, `@wip`/`@integration` exclusions, build/CI task wiring, functional `--tests` partition, unit job contract); `verifyNoGuardDuplication` durably enabled.
- Source substitution `includeBuild` is declared inside `pluginManagement` so the settings plugin and convention plugins resolve from the source tree instead of the published `0.0.61` jar.
- Durable activation of `verifyWorkspaceBomPin` and `verifyCentralPortalCentralized` guards.
- Adoption of the `education.cccp.build.components.plugin` convention facade
  (CNV-27 rollout): `gradle-plugin`, `publishing`, `quality`, `lint`, `kover`
  and `hygiene` are composed through a single plugin id; `functional-test`,
  `cucumber` and `logback-exclusion` remain explicit opt-ins.

### Added

- Adoption of the `education.cccp.build.hygiene` convention (CNV-HYG-3 rollout)
  via conditional `includeBuild` source substitution, `CHANGELOG.md` validation
  and SHA-pinned GitHub Actions across workflows.
- GitHub Actions pinned by full commit SHA (`checkout`, `setup-java`,
  `setup-gradle`, `cache`, `upload-artifact`, `upload-pages-artifact`,
  `deploy-pages`, `setup-ruby`, conventions `verify-gradle-wrapper@040c6a2… # v0.0.61`).

### Validation

- Local gates: `compileKotlin compileTestKotlin ktlintCheck validatePlugins --offline`
  and `verifyActionsPinned verifyChangelogEntry verifyEvals --offline` green.
- CI proof: manual `test.yml` / `full-tests.yml` run documented in the session report.

## [0.0.29] - 2026-12-24

### Added

- Documented `slider { export { } }` and `slider { ai { } }` block DSL (`SliderExtension.export(Action)` / `ai(Action)` overloads).
- Docs: docs-site aligned (new `deploy.adoc`, rich hub, export formats, lint, VS Code extension), README + plugin README + 18 translations aligned, 8 legacy `README*.adoc.txt` rewritten for the current version.

### Fixed

- `sliderDev` landing page no longer lists hub sidecars (`index.html`,
  `lang-<code>.html`) as decks when `dashboard=true`
  (`DevPathResolver.listDecks`, S-169).
- The presentations hub no longer includes leading-underscore AsciiDoc include
  fragments (`_*.adoc`) as dead deck cards (`SlideMetadataScanner`, S-169).
- `exportDeck` no longer trips Gradle validation when the hub is enabled (`mustRunAfter(generateDashboard)`).
- `deploySlides` multi-target (`netlify`/`cloudflare`/`s3`) works without a YAML configuration file (neutral config, default `srcPath`); a configured but invalid path stays fail-fast.
- `DeployDispatcher` validates the target id even in `dryRun`.

## [0.0.28] - 2026-12-24

### Added

- Explicit `initSlides` task (group `setup`): scaffolds `slides/`,
  `slides-context.yml` and `example-deck-context.yml` only when run — no
  file writes during plugin `apply`, no `afterEvaluate`.
- `DeployToken` env-only resolver (`GITHUB_TOKEN`, fallback `GH_TOKEN`).
- `endpointUrl` DSL option + `slider.endpointUrl` property (neutral empty
  default, no hardcoded brand URL).
- Per-deck incremental rendering: `RevealJsDeckStamp` SHA-256 stamps
  (`build/slider/render-stamps`), skipped list exposed in `RevealJsDeckRun`.
- `SliderVersionAlignmentTest` anti split-brain guard (build version ==
  published workspace catalog == local catalog).
- `lintDeck` (advisory, strict with `-Pdeck.lintStrict=true`) and `validateDeck`
  (strict) author-lint tasks: broken includes/images/links/xrefs, duplicate
  anchors, Asciidoctor warnings, missing image alt text, content budget,
  WCAG contrast report and rendered-HTML audit findings promoted to findings
  (`build/slider/deck-lint*.txt` and `.json`); opt-in `check` consumer wiring
  via `-Pslider.lintCheck=true` (non-blocking by default).
- `sliderDev` local dev server: serves rendered decks over HTTP with injected
  SSE live reload, watches sources and re-renders only changed decks
  (incremental per-deck stamps, port `-Pslider.dev.port`, default 8080).
- `newDeck`/`initDeck` deck wizard with 4 starter kits (basic, workshop,
  showcase, talk) and `listDeckTemplates` gallery; interactive on a console or
  driven by `-PdeckName`/`-PdeckTemplate`/`-PdeckTitle`/`-PdeckAuthor`/
  `-PdeckLanguage`/`-PdeckForce`.
- `scaffoldVscode` now also writes a local `slider-extension` VS Code extension
  (integrated preview of `sliderDev`, slide outline tree view, lint diagnostics
  from `build/slider/deck-lint.json`) and tasks for `sliderDev`/`lintDeck`/`newDeck`.
- `sliderDev` multi-deck landing page with deck selection (`/?deck=<name>`) and
  live share link + SVG QR code (`/__slider_dev/qr.svg`) via ZXing core;
  configurable host `-Pslider.dev.host`.
- `exportDeck` adds a pure Open XML PPTX format (`pptx`, in defaults) with
  title slide + one slide per AsciiDoc heading, bullet lists and XML escaping.
- `exportDeck` adds a print-ready handout PDF format (`handout`, speaker notes
  included) with selectable print themes (`-Pdeck.printTheme=print|high-contrast`).
- `exportDeck` adds self-contained single-file HTML (`single`, CSS/JS/images
  inlined as data URIs) and deterministic PNG ZIP (`zip`); typed export DSL
  `slider { export { formats; printTheme } }` and deterministic
  `export-report.json` alongside `export-report.txt`.
- Rich recursive presentations hub: metadata (title/description/language/date/
  tags/thumbnail), language-variant grouping, tag/language search and sort, RSS
  feed, per-language pages and `print.css`; golden tests and hub deploy sidecars.
- Multi-target deployment: `pages`/`netlify`/`cloudflare`/`s3`, preview branches
  (`preview/<branch>`), dry-run, deterministic deploy report, secret redaction
  and safe target-id guards.
- AI/RAG strictly opt-in (`-Pslider.ai=true` or `slider { ai { enabled; provider } }`),
  BYOK provider selection via `LlmBuildService`, deterministic RAG citation trace
  and frozen golden prompt hashes.
- Real Chromium coverage in CI: 3 Playwright browser suites + generated LTR/RTL
  fixtures (`ci/playwright-fixtures.sh`), behavioural speaker-view test (`S`),
  real PDF/PNG export assertions and WCAG contrast wired to the strict audit gate.
- Compatibility matrix CI: Linux/macOS/Windows × JDK 25 + explicit Plugin Portal
  `compatibility` (Configuration Cache + Isolated Projects).
- Docs published as CI artifact `slider-docs-site` (+ optional GitHub Pages
  when `DOCS_PAGES_ENABLED=true`), public demo link
  `https://pages-content.github.io/slides/`.

### Changed

- `SliderPlugin.apply` no longer applies the Node plugin nor imposes
  repositories; `serveSlides`/`previewDeck`/`installPlaywright`/`visualTest`
  register only when the consumer applies `com.github.node-gradle.node`.
- `generateDashboard` is a typed `@CacheableTask` (`GenerateDashboardTask`);
  `RenderRevealJsTask` is `@CacheableTask`; `cleanBuild` removed from the
  nominal render path.
- `reportTests`/`reportFunctionalTests` (Firefox) are opt-in via
  `-Pslider.reportTasks=true`.
- Plugin version is derived from `ws.versions.slider.plugin`; build
  conventions aligned to `education.cccp.build.*` `0.0.55`.
- Repository hygiene: removed backups, disabled workflows and `prompt.adoc`;
  purged root and plugin `gradle.properties` to active properties only.
- Plugin metadata: description updated (22 languages, incremental, RAG/LLM),
  tags fixed (`mistral-ai`, `rag`, `22-languages`), translator description 22
  languages.

### Fixed

- `deploySlides` fails loudly (`GradleException`) on any publish failure.
- Secrets are environment-only: `RepositoryCredentials.password` removed,
  scaffold has no token, missing token fails explicitly, token never logged.
- `SliderExtension` DSL is wired (`configPath`, `language`,
  `supportedLanguages`, `dashboard`, `deploy*`, `endpointUrl`) with
  CLI/`gradle.properties` > DSL > YAML > default cascade resolved in task
  configuration actions.
- `SlidesConfigLoader` fail-fast: blank path, missing file or malformed YAML
  fails explicitly with path and cause.

## [0.0.27] - 2026-12-23

### Fixed

- **Reveal.js speaker view**: `asciidoc-kernel 0.1.7` now bundles
  `reveal.js/plugin/notes/notes.js`, `zoom.js` and `search.js`, so pressing `S`
  opens the speaker view with the speaker notes instead of a 404 plugin.
- Deliverable smoke guards that every `reveal.js/...` asset referenced by the
  rendered HTML exists in the output directory (`runtime-assets` check).

## [0.0.26] - 2026-12-23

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

## [0.0.25] - 2026-12-22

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
