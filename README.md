<!-- master source — other languages are translations of this file -->
# slider-gradle — Consumer Guide

> Gradle plugin that compiles AsciiDoc sources into Reveal.js HTML presentations, with an optional RAG + LLM authoring pipeline.

[![Maven Central](https://img.shields.io/maven-central/v/education.cccp/slider-plugin.svg?label=Maven%20Central)](https://central.sonatype.com/artifact/education.cccp/slider-plugin)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/education.cccp.slider.svg?label=Plugin%20Portal)](https://plugins.gradle.org/plugin/education.cccp.slider)
[![CI](https://img.shields.io/github/actions/workflow/status/cccp-education/slider-gradle/test.yml?branch=main&label=tests)](https://github.com/cccp-education/slider-gradle/actions/workflows/test.yml)
[![License](https://img.shields.io/github/license/cccp-education/slider-gradle?label=License)](../LICENCE)

- **Version**: `0.0.28` · **Group**: `education.cccp` · **Plugin ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **Rendering**: `asciidoc-kernel` `0.1.7` (embedded `asciidoctor-revealjs` 5.2.0 converter + Reveal.js 5.2.1 runtime)
- **LLM socle**: `codebase-gradle` `0.0.19` (plugin id `education.cccp.codebase`)
- **Build**: `./gradlew asciidoctorRevealJs` · **Tests**: `./gradlew test` + `functionalTest` + `cucumberTest`
- **Coverage**: Kover gate wired into `check` and CI (≥ 85 %)

🌐 Languages: **EN** | [中文](README.consommateurs/README.zh.md) | [हिन्दी](README.consommateurs/README.hi.md) | [Español](README.consommateurs/README.es.md) | [Français](README.consommateurs/README.fr.md) | [العربية](README.consommateurs/README.ar.md) | [বাংলা](README.consommateurs/README.bn.md) | [Português](README.consommateurs/README.pt.md) | [Русский](README.consommateurs/README.ru.md) | [اردو](README.consommateurs/README.ur.md)

---

## What it does

`slider-gradle` compiles AsciiDoc sources into interactive **Reveal.js** HTML
presentations. An optional two-step **RAG + LLM** pipeline proposes a
`*-deck-context.yml` for human review, then generates the final AsciiDoc deck
enriched by project examples.

It is part of the CCCP Education multi-plugin ecosystem (MIAMI borough, N2),
consumes the engine-neutral `asciidoc-kernel` renderer (N1) and uses
`codebase-gradle` (N1 `LlmBuildService`) as the unified LLM provider socle.

Internationalisation uses the shared N0 `i18n-contracts` `LanguageCatalog`
(**22 languages**, RTL `ar`/`ur`/`fa`).

```
subject → proposeDeckContext (RAG+LLM) → *-deck-context.yml → review → generateDeck (RAG+LLM) → <slug>_<lang>-deck.adoc → asciidoctorRevealJs → HTML deck
```

## Documentation

Public demo (deployed hub): <https://pages-content.github.io/slides/>.

User documentation lives in `slider-plugin/docs-site/` (built and published as
the `slider-docs-site` CI artifact by `.github/workflows/docs.yml`; GitHub
Pages deployment activates when `DOCS_PAGES_ENABLED=true` is set on the repo
after an admin enables Pages):

- [Quickstart](slider-plugin/docs-site/quickstart.adoc)
- [Presentations hub](slider-plugin/docs-site/dashboard.adoc)
- [Task reference](slider-plugin/docs-site/tasks.adoc)
- [Professional export (HTML/PDF/PNG/PPTX/handout/single/zip)](slider-plugin/docs-site/export.adoc)
- [Deploy (multi-target, previews, dry-run)](slider-plugin/docs-site/deploy.adoc)
- [Themes and `@theme` contract](slider-plugin/docs-site/themes.adoc)
- [Examples gallery](slider-plugin/docs-site/examples.adoc)
- [i18n and accessibility](slider-plugin/docs-site/i18n-accessibility.adoc)
- [VS Code workspace](slider-plugin/docs-site/vscode.adoc)
- [Publishing the documentation](slider-plugin/docs-site/publishing.adoc)

## Contributing and community

- [Contributing guide](CONTRIBUTING.md) — local workflow, layout, good first issues
- [Code of Conduct](CODE_OF_CONDUCT.md)
- [Security policy](SECURITY.md)
- [Changelog](CHANGELOG.md)
- Issues and feature requests: <https://github.com/cccp-education/slider-gradle/issues>

## Quick Start

### 0. Gradle 9.9.4 buildscript note

The plugin classpath pulls `org.jetbrains:annotations` 26.0.2-1 while Gradle's
embedded Kotlin pins it `strictly 13.0`. Add this block to your consumer
`build.gradle.kts` (same workaround as `bakery-gradle` root builds):

```kotlin
buildscript {
    configurations.all {
        resolutionStrategy {
            force("org.jetbrains.kotlin:kotlin-stdlib:2.5.0")
            force("org.jetbrains:annotations:26.0.2-1")
        }
    }
}
```

### 1. Apply the plugin

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.28"
}
```

### 2. Configure the DSL (optional)

```kotlin
slider {
    configPath = file("slides-context.yml").absolutePath // optional
    language = "en"
    supportedLanguages = "en,fr,ar"
    dashboard = true
    deployRepo = "https://github.com/<org>/<repo>.git"
    deployBranch = "gh-pages"
    deployUsername = "<user>"
    endpointUrl = "https://example.org/slides/"
    export {
        formats.set(listOf("html", "pdf", "png", "pptx", "handout", "single", "zip"))
        printTheme.set("print") // print | high-contrast
    }
    ai {
        enabled.set(false)       // AI/RAG strictly opt-in
        provider.set("ollama")   // ollama | gemini | mistral | huggingface
    }
}
```

Configuration cascade for every option: **CLI / `gradle.properties` > DSL > YAML
> default**. The plugin applies **no side effects** at configuration time. A
configured YAML path that is missing or malformed fails explicitly; an unset
`configPath` falls back to the neutral configuration (default `srcPath`
`docs/asciidocRevealJs`).

### 3. Scaffold (explicit task)

```bash
./gradlew initSlides
```

`initSlides` creates `slides/` (from the bundled `slides.zip`),
`slides-context.yml` and `slides/misc/example-deck-context.yml` if absent.
Existing content is never overwritten. The plugin does **not** scaffold during
`apply`.

### 4. Compile the slides

```bash
./gradlew asciidoctorRevealJs
```

Output is written to `build/docs/asciidocRevealJs/` (one HTML file per deck).
Rendering is **incremental per deck**: an unchanged deck is skipped, only a
modified deck is re-rendered.

### 5. Dashboard hub (opt-in)

`generateDashboard` is disabled by default (standalone decks only). Enable it
with `slider { dashboard = true }`, `-Pslider.dashboard=true` or
`dashboard: true` in `slides-context.yml` to generate the rich hub in the
output directory: `index.html` (recursive scan, rich cards with
title/description/language/tags, language-variant grouping, tag search/sort,
theme selector), `slides.json`, `feed.xml` (RSS 2.0), `lang-<code>.html` pages
and `print.css`.

### 6. Export

```bash
./gradlew exportDeck
```

Writes `html/`, `pdf/`, `png/`, `pptx/`, `handout/` (print-ready HTML + PDF
with speaker notes), `single/` (self-contained HTML), `zip/` (deterministic
PNG ZIP) and `export-report.{txt,json}` under `build/slider/export/`. Formats
via `-Pdeck.exportFormats`, print theme via `-Pdeck.printTheme=print|high-contrast`.

### 7. Deploy

`deploySlides` supports `pages` (Git/GitHub Pages) and multi-target
`netlify`/`cloudflare`/`s3` clients, preview branches (`preview/<branch>`),
`-Pslider.deploy.dryRun=true`, deterministic `deploy-report.{txt,json}` and
target-id/secret guards (tokens env-only). See
[docs-site/deploy.adoc](slider-plugin/docs-site/deploy.adoc).

## Configuration properties (DSL + CLI)

| Option | Property (`-P`) | Default |
|--------|------------------|---------|
| `configPath` | `managed_config_path` | unset (no YAML; fail-fast if set and missing/invalid) |
| `language` | `language` | `en` |
| `supportedLanguages` | `supportedLanguages` (CSV) | all 22 catalogue languages |
| `dashboard` | `slider.dashboard` (legacy `deck.dashboard`) | `false` |
| `deployRepo` | `slider.deploy.repo` (legacy `deck.deployRepo`) | YAML `pushSlides.repo.repository` |
| `deployBranch` | `slider.deploy.branch` (legacy `deck.deployBranch`) | YAML `pushSlides.branch` |
| `deployUsername` | `slider.deploy.username` (legacy `deck.deployUsername`) | YAML `pushSlides.repo.credentials.username` |
| `endpointUrl` | `slider.endpointUrl` | empty (neutral; no brand URL) |
| report tasks | `slider.reportTasks` | `false` (Firefox tasks are opt-in) |
| `export { formats; printTheme }` | `deck.exportFormats`, `deck.printTheme` | `html,pdf,png,pptx,handout,single,zip`; `print` |
| `ai { enabled; provider }` | `slider.ai`, `ai.provider` | `false` (AI/RAG strictly opt-in); `ollama` |
| lint in `check` | `slider.lintCheck` | `false` (opt-in, advisory by default) |
| deploy target | `slider.deploy.target`, `slider.deploy.targetId`, `slider.deploy.baseUrl`, `slider.deploy.prefix`, `slider.deploy.tokenEnv`, `slider.deploy.preview`, `slider.deploy.dryRun` | `pages` |
| dev server | `slider.dev.port`, `slider.dev.host` | `8080`, `127.0.0.1` |

## Secrets and deployment

- Deployment tokens are **environment-only**: `GITHUB_TOKEN` (fallback
  `GH_TOKEN`) for `pages`; `NETLIFY_AUTH_TOKEN`, `CLOUDFLARE_API_TOKEN`,
  `AWS_SECRET_ACCESS_KEY` (or `slider.deploy.tokenEnv`) for the multi-target
  clients. A missing/blank token fails `deploySlides` explicitly.
- `RepositoryCredentials` only carries `username`; the YAML **no longer accepts
  a `password`** field — never commit a token.
- `deploySlides` is **fail-loud**: any publish failure raises a `GradleException`.
- Targets: `pages` (Git/GitHub Pages), `netlify`, `cloudflare`, `s3`. Previews
  push to `preview/<branch>`; `-Pslider.deploy.dryRun=true` writes the report
  without side effects and validates the target id.
- Each deploy writes `build/slider/deploy-report.txt` and `deploy-report.json`;
  secrets are redacted from failure messages.
- YAML configuration is **fail-fast** when a path is configured: a missing file
  or malformed YAML fails explicitly with the path and cause. Without a
  `configPath`, deploy uses the neutral configuration (default `srcPath`).

## Node / Playwright (opt-in)

The plugin no longer applies `com.github.node-gradle.node` nor imposes
repositories. To get `serveSlides`, `previewDeck`, `installPlaywright` and
`visualTest`, apply the Node plugin in your build:

```kotlin
plugins {
    id("education.cccp.slider")
}
apply(plugin = "com.github.node-gradle.node")
```

## Available tasks

| Task | Group | Description |
|------|-------|-------------|
| `initSlides`              | setup    | Scaffold `slides/`, `slides-context.yml` and `example-deck-context.yml` explicitly. |
| `newDeck` / `initDeck`    | setup    | Create `slides/misc/<slug>-deck.adoc` from a starter kit (`basic`, `workshop`, `showcase`, `talk`); `-PdeckName`, `-PdeckTitle`, `-PdeckTemplate`, `-PdeckAuthor`, `-PdeckLanguage`, `-PdeckForce`; interactive on a console. |
| `listDeckTemplates`       | setup    | List starter kits → `build/slider/deck-templates.txt`. |
| `asciidoctorRevealJs`     | generate | Compile AsciiDoc sources into Reveal.js HTML via `asciidoc-kernel` (incremental per deck; `cleanBuild` is not in the nominal path). |
| `cleanBuild`              | build    | Delete generated presentation artifacts (`slides.json`, `images/`, `.html`). |
| `generateDashboard`       | generate | Typed/cacheable task writing the rich hub (`index.html`, `slides.json`, `feed.xml`, `lang-*.html`, `print.css`; opt-in; see `dashboard`). |
| `sliderDev`               | info     | Local dev server with incremental rebuild, SSE live reload, multi-deck selection page (`/?deck=<name>`), live share link + SVG QR (`-Pslider.dev.port` default `8080`, `-Pslider.dev.host` default `127.0.0.1`). |
| `serveSlides`             | info     | Serve the generated slides via `npx serve` (Node plugin opt-in). |
| `previewDeck`             | info     | Render then serve slides locally (Node plugin opt-in). |
| `deploySlides`            | deploy   | Publish slides to `pages` (Git) or `netlify`/`cloudflare`/`s3`; previews `preview/<branch>`, `dryRun`, deterministic report, fail-loud (env token). |
| `installPlaywright`       | setup    | Install Playwright Chromium (Node plugin opt-in). |
| `visualTest`              | slider   | Run Playwright visual snapshot tests (Node plugin opt-in). |
| `exportDeck`              | generate | Export `html,pdf,png,pptx,handout,single,zip` to `build/slider/export` (`-Pdeck.exportFormats`; `-Pdeck.printTheme=print\|high-contrast`); deterministic `export-report.{txt,json}`. |
| `listThemes`              | info     | List bundled + project themes (`build/slider/themes.json`). |
| `scaffoldVscode`          | setup    | Generate `.vscode` workspace configuration (tasks, snippets, extensions) and the local `slider-extension/` (preview `sliderDev`, slide outline, lint diagnostics). |
| `lintDeck`                | verify   | Advisory author lint (broken includes/images/links/xref, duplicate anchors, Asciidoctor warnings, alt text, budget, contrast, render audit) → `build/slider/deck-lint.{txt,json}`; strict with `-Pdeck.lintStrict=true`; opt-in `check` via `-Pslider.lintCheck=true`. |
| `validateDeck`            | verify   | Same rules as `lintDeck`, strict (fails on any finding) → `build/slider/deck-lint-validate.{txt,json}`. |
| `auditDeckRender`         | verify   | Audit rendered HTML a11y/structure/budget → `build/slider/render-audit.txt`. |
| `smokeTest`               | verify   | Deliverable smoke (22 languages + RTL) → `build/smoke/report.json` (excluded from `check`). |
| `generateRevealUiMessages`| slider   | Generate Reveal.js UI message bundles (subset via `supportedLanguages`). |
| `reindexRag`              | slider   | Rebuild the RAG embedding index. |
| `proposeDeckContext`      | generate | Propose a `*-deck-context.yml` via RAG + LLM (step 1/2). |
| `generateDeck`            | generate | Generate an AsciiDoc/Reveal.js deck from `*-deck-context.yml` (step 2/2). |
| `generateDeckPipeline`    | generate | Run the koog `propose → validate → generate` pipeline. |
| `translateDeck`           | translator | Translate a deck into target languages (`LanguageCatalog` N0, 22 languages). |
| `scanDeckDefects` / `repairDeckDefects` | verify | Scan / repair translated variants (title, RTL/LTR), delta-only. |
| `scanDeckRefusals` / `reopenDeckRefusals` | verify | Detect / quarantine LLM-refused variants (`.refused`). |
| `scanIncompleteDecks` / `reopenIncompleteDecks` | verify | Detect / quarantine incomplete variants (`.incomplete`). |
| `reportTests` / `reportFunctionalTests` | verify | Open HTML test reports in Firefox — opt-in `-Pslider.reportTasks=true`. |

## deck-context.yml

```yaml
subject: "Kotlin inline functions and reification"
audience: "intermediate Kotlin developers"
duration: 60
languageCode: "en"                      # ISO 639-1 code
outputFile: "kotlin-inline-functions-and-reification_en-deck.adoc"
author:
  name: "cheroliv"
  email: "cheroliv@example.com"
revealjs:
  theme: "sky"
  slideNumber: "c/t"
  width: 1408
  height: 792
notes:
  speakerNotes: true
  pageNotes: true
  pageNotesStyle: "DETAILED"            # MINIMAL | DETAILED | EXERCISES_ONLY
slides:
  - title: "Why inline?"
    speakerHint: "Start from the JVM cost of lambdas."
    pageNotesHint: "JMH benchmarks: inline vs non-inline."
```

## Typical workflows

```bash
# First-time scaffold
./gradlew initSlides

# Create a deck from a starter kit
./gradlew listDeckTemplates
./gradlew newDeck -PdeckName="my-talk" -PdeckTemplate=workshop -PdeckTitle="My talk"

# Local dev loop (serve + hot reload + share QR)
./gradlew sliderDev

# Local preview (requires the Node plugin opt-in)
./gradlew previewDeck

# Compile all decks (incremental per deck)
./gradlew asciidoctorRevealJs

# Lint and audit rendered decks
./gradlew lintDeck
./gradlew validateDeck
./gradlew auditDeckRender -Pdeck.renderAuditStrict=true

# Export all formats (or a subset)
./gradlew exportDeck
./gradlew exportDeck -Pdeck.exportFormats=html,pptx,handout -Pdeck.printTheme=high-contrast

# Full AI pipeline — propose → review → generate → compile
./gradlew proposeDeckContext -Psubject="Kotlin inline functions" -Planguage=en --no-daemon
./gradlew generateDeck -Pdeck.context=slides/misc/kotlin-inline-functions-deck-context.yml --no-daemon
./gradlew asciidoctorRevealJs

# Publish (token from GITHUB_TOKEN / GH_TOKEN)
GITHUB_TOKEN=... ./gradlew deploySlides

# Multi-target preview (dry-run, no side effect)
./gradlew deploySlides -Pslider.deploy.target=netlify \
  -Pslider.deploy.targetId=my-site -Pslider.deploy.preview=true -Pslider.deploy.dryRun=true
```

> RAG tasks may need `--no-daemon` to avoid native ONNX reload issues
> (`UnsatisfiedLinkError: libtokenizers.so`).

## Provider selection

| `-Pai.provider` | Default model | API key location |
|-----------------|---------------|------------------|
| `ollama` _(default)_ | `smollm:135m` | none — local inference |
| `gemini` | `gemini-2.5-flash` | `slides-context.yml` → `ai.gemini[0]` |
| `mistral` | `mistral-small-latest` | `slides-context.yml` → `ai.mistral[0]` |
| `huggingface` | `Llama-3.1-8B-Instruct:sambanova` | `slides-context.yml` → `ai.huggingface[0]` |

AI/RAG/Ollama/pgvector are **strictly opt-in** (no Docker/llm/model work by
default): enable with `-Pslider.ai=true` or the typed DSL
`slider { ai { enabled.set(true); provider.set("gemini") } }`. Unknown or
missing values fall back to `ollama`. Providers resolve through the
`codebase-gradle` `LlmBuildService` (BYOK, credentials from environment/pool —
never hardcoded). RAG matches carry deterministic citation markers
(`### source: <source>`, deduplicated trace via `RagContextFormatter.citations`).

## File naming convention

| File | Pattern | Example |
|------|---------|---------|
| Generation context | `<slug>-deck-context.yml` | `kotlin-inline-functions-deck-context.yml` |
| Generated AsciiDoc deck | `<slug>_<lang>-deck.adoc` | `kotlin-inline-functions_en-deck.adoc` |
| Compiled HTML deck | `<slug>_<lang>-deck.html` | `kotlin-inline-functions_en-deck.html` |

`<slug>` is derived from `subject` in kebab-case (accents normalised); `<lang>` is
the ISO 639-1 code (default `en`).

## Prerequisites

- **Java** 25 (Kotlin 2.5.0 toolchain; the plugin guards Java 23+ at runtime)
- **Gradle** 9.9.4+
- **Node.js / npx** only for the opt-in Playwright/preview tasks
- **Docker** only for the optional pgvector-backed RAG pipeline
- **Internet connection** only on first dependency resolution (renderer,
  converter and Reveal.js assets are embedded; no Ruby gem install)

## Build & test

```bash
./gradlew asciidoctorRevealJs          # compile slides
./gradlew initSlides                   # scaffold slides/ + configs
./gradlew exportDeck                   # export HTML/PDF/PNG
./gradlew test                         # JUnit5 unit tests (excludes Cucumber & functional)
./gradlew functionalTest               # GradleTestKit functional tests
./gradlew cucumberTest                 # Cucumber BDD feature files
./gradlew check                        # unit + functional + cucumber + kover gate
./gradlew koverThresholdCheck          # coverage ≥ 85 %
./gradlew publishToMavenLocal          # local publish
```

## Troubleshooting

| Symptom | Fix |
|---------|-----|
| `Slides configuration file not found: …` | create the file, fix `configPath`, or run `./gradlew initSlides` |
| `Cannot find a version of 'org.jetbrains:annotations'` on Gradle 9.9.4 | add the `buildscript` force block from Quick Start §0 (`kotlin-stdlib` 2.5.0, `annotations` 26.0.2-1) |
| `missing deployment token` | export `GITHUB_TOKEN` (or `GH_TOKEN`); never put a token in YAML |
| `Deploy target '…' requires a non-blank target id` | pass `-Pslider.deploy.targetId=<name>` (validated even in `dryRun`) |
| `serveSlides` / `visualTest` task absent | apply `com.github.node-gradle.node` (Node opt-in) |
| `UnsatisfiedLinkError: libtokenizers.so` on second RAG run | run RAG tasks with `--no-daemon` |
| `Java heap space` | `export GRADLE_OPTS="-Xmx2g"` |
| pgvector container stuck | `docker rm -f $(docker ps -q -f name=pgvector)` then retry |
| `npx: command not found` | install Node.js (only needed for opt-in preview/visual tasks) |

## License

Apache License 2.0 — see [LICENCE](LICENCE).

---

_Part of the CCCP Education ecosystem — `groupId: education.cccp`._
