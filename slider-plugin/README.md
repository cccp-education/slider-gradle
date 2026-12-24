<!-- master source — other languages are translations of this file -->
# slider-gradle — Plugin Internals

> Developer & contributor guide for the `slider-plugin` Gradle plugin.

[![Maven Central](https://img.shields.io/maven-central/v/education.cccp/slider-plugin.svg?label=Maven%20Central)](https://central.sonatype.com/artifact/education.cccp/slider-plugin)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/education.cccp.slider.svg?label=Plugin%20Portal)](https://plugins.gradle.org/plugin/education.cccp.slider)
[![CI](https://img.shields.io/github/actions/workflow/status/cccp-education/slider-gradle/test.yml?branch=main&label=tests)](https://github.com/cccp-education/slider-gradle/actions/workflows/test.yml)
[![Coverage](https://img.shields.io/static/v1?label=coverage&message=%E2%89%A585%25&color=green)]()
[![License](https://img.shields.io/github/license/cccp-education/slider-gradle?label=License)](../LICENCE)

- **Version**: `0.0.28` (derived from `ws.versions.slider.plugin`) · **Group**: `education.cccp` · **Plugin ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **Build conventions**: `education.cccp.build.*` `0.0.55`
- **Rendering**: `asciidoc-kernel` `0.1.7` · **LLM socle**: `codebase-gradle` `0.0.19`
- **Build**: `./gradlew build -x test` · **Tests**: `./gradlew test` + `functionalTest` + `cucumberTest` (wired into `check`)
- **Coverage gate**: Kover ≥ 85 %, wired into `check` and CI

🌐 Languages: **EN** | [中文](README.plugin/README.zh.md) | [हिन्दी](README.plugin/README.hi.md) | [Español](README.plugin/README.es.md) | [Français](README.plugin/README.fr.md) | [العربية](README.plugin/README.ar.md) | [বাংলা](README.plugin/README.bn.md) | [Português](README.plugin/README.pt.md) | [Русский](README.plugin/README.ru.md) | [اردو](README.plugin/README.ur.md)

---

## Module layout

```
slider-plugin/                     # autonomous build (wrapper, settings, catalog)
├── build.gradle.kts               # plugin definition, publication, tests, Kover
├── settings.gradle.kts            # nmcp settings, channel-aware ws catalog
├── gradle/libs.versions.toml      # local version catalog
└── src/
    ├── main/kotlin/slider/
    │   ├── SliderPlugin.kt        # Plugin entry point — thin orchestrator (no scaffolding, no afterEvaluate)
    │   ├── Slides.kt              # task-name constants
    │   ├── ai/                    # LlmBuildService bridge, RAG (reindexRag, proposeDeckContext, generateDeck), AiOptIn
    │   ├── config/                # fail-fast YAML loader + PluginConfigurationResolver cascade
    │   ├── content/               # slide content model + rendering assertions
    │   ├── dev/                   # sliderDev: HTTP server, SSE live reload, source watcher, share QR (ZXing)
    │   ├── export/                # exportDeck: HTML/PDF/PNG (Playwright), PPTX (pure OOXML), handout, single-file, ZIP PNG, export DSL resolver, JSON report
    │   ├── extension/             # SliderExtension DSL (configPath, language, supportedLanguages, dashboard, deploy*, endpointUrl, export{}, ai{})
    │   ├── i18n/                  # UI messages catalog (LanguageCatalog N0)
    │   ├── lint/                  # lintDeck/validateDeck: author linter, Asciidoctor warnings, a11y/contrast/budget, JSON report
    │   ├── pipeline/              # koog DeckPipelineGraph (generateDeckPipeline)
    │   ├── playwright/            # Node/Playwright opt-in tasks (withId)
    │   ├── prerequisite/          # Java runtime guard
    │   ├── repository/            # deploySlides pipeline (env-only tokens, JGit pages, netlify/cloudflare/s3 clients, previews, dry-run, report, guards)
    │   ├── revealjs/              # RenderRevealJsTask (cacheable, incremental stamps), GenerateDashboardTask (rich hub: RSS, lang pages, print.css), audit, smoke
    │   ├── scaffold/              # explicit initSlides, newDeck/initDeck starter kits (basic/workshop/showcase/talk), scaffoldVscode + local slider-extension
    │   ├── theme/                 # listThemes + @theme contract
    │   ├── translate/             # translator plugin (legacy, deprecated surface)
    │   ├── translation/           # deck translation pipeline (one-to-many, variants maintenance)
    │   └── wiring/                # optional repositories/plugins wiring (not applied by default)
    ├── test/                      # JUnit5 unit tests + Cucumber features/steps
    │   ├── features/              # .feature files (BDD)
    │   └── scenarios/slider/steps/# Cucumber step definitions (package slider.steps)
    └── functionalTest/            # GradleTestKit functional tests
```

## Consumed artefacts (N0 / N1 → N2)

- `workspace-catalog` (`0.0.260`, channel-aware) provides `ws.*` dependencies;
  the plugin **version is derived** from `ws.versions.slider.plugin` and guarded
  by `SliderVersionAlignmentTest` (build == published catalog == local catalog).
- `asciidoc-kernel` `0.1.7` (N1) provides the engine-neutral Reveal.js renderer
  with `asciidoctor-revealjs` 5.2.0 converter + Reveal.js 5.2.1 runtime embedded
  (MIT). Opt-in `-Prevealjs.engine=kmp` renders with the experimental asciidoc-kmp
  renderer (capability-gated degradation).
- `codebase-gradle` `0.0.19` (N1 `LlmBuildService`/`LlmProvider`) is the unified
  LLM socle; `i18n-contracts` (N0) carries the 22-language `LanguageCatalog`
  (RTL `ar`/`ur`/`fa`).
- **Node / Playwright are opt-in**: the plugin no longer applies
  `com.github.node-gradle.node` nor imposes repositories; `serveSlides`,
  `previewDeck`, `installPlaywright`, `visualTest` register only when the
  consumer applies the Node plugin (`project.plugins.withId(...)`).
- `codebase-gradle` plugin id `education.cccp.codebase` is applied via
  `libs.plugins.codebase`; `LlmBuildService` is registered lazily in `apply`.

## Key dependencies

`slider-plugin/build.gradle.kts` resolves versions from `slider-plugin/gradle/libs.versions.toml`:

- **asciidoc-kernel** `0.1.7`
- **asciidoctorj-diagram** `3.2.1` + **asciidoctorj-diagram-plantuml** `1.2026.2`
- **node-gradle** `7.1.0` — `NpxTask` for the opt-in Playwright tasks
- **langchain4j** `1.22.0` + **langchain4j-beta** `1.22.0-beta32`
- **JGit** `7.8.0.202609011348-r` — deployment adapter
- **docker-java** `3.7.0` + **testcontainers-postgresql** `1.21.4` — pgvector lifecycle
- **Jackson** `2.21.2`, **Arrow** `2.3.0`, **kotlinx-coroutines** `1.10.2`,
  **Playwright** `1.52.0`, **ZXing core** `3.5.3` (share QR),
  **commons-io** `2.13.0`, **slf4j** `2.0.17`, **logback** `1.5.32`
- Test stack: **JUnit5** + **AssertJ** `3.27.7` + **Mockito Kotlin** `6.2.3`
  + **Cucumber** `7.34.3`

## Key runtime contracts

- **No side effects in `apply`**: scaffolding happens only through the explicit
  `initSlides` task; `createChatTasks()` is called directly (no `afterEvaluate`).
- **Configuration cascade**: CLI / `gradle.properties` > DSL > YAML > default
  (`PluginConfigurationResolver`), resolved inside task configuration actions.
- **Fail-fast configuration**: `SlidesConfigLoader` throws `GradleException` on
  blank path, missing file or malformed YAML (path + cause).
- **Deploy secrets env-only**: `DeployToken` reads `GITHUB_TOKEN` then `GH_TOKEN`
  (blank ignored), throws when absent; `RepositoryCredentials` has no `password`;
  `deploySlides` fails loudly on any publish failure.
- **Typed cacheable tasks**: `GenerateDashboardTask` (`@CacheableTask`),
  `RenderRevealJsTask` (`@CacheableTask`) with per-deck SHA-256 stamps
  (`RevealJsDeckStamp`, `build/slider/render-stamps`); `cleanBuild` is not in the
  nominal path.
- **Opt-in tasks**: Firefox report tasks (`-Pslider.reportTasks=true`),
  Node/Playwright tasks (apply `com.github.node-gradle.node`).
- **Dashboard hub**: opt-in (`slider.dashboard=false` by default).
- **`endpointUrl`**: neutral empty default, configurable via DSL/`slider.endpointUrl`.
- **Repository hygiene**: no backups / disabled workflows in the repo; root and
  plugin `gradle.properties` carry only active Gradle properties.
- **Typed export DSL**: `slider { export { formats; printTheme } }` and
  `slider { ai { enabled; provider } }` block DSL (backed by the `Action`
  overloads); `exportDeck` orders after `generateDashboard` when the hub writes
  into the rendered directory; `export-report.{txt,json}` deterministic.
- **Author lint**: `lintDeck` advisory / `validateDeck` strict; JSON report
  (`findingCount`, `findings[]`) consumed by the local VS Code extension.
- **Rich hub**: recursive scan with deck metadata, language-variant grouping,
  tag/language search, RSS `feed.xml`, `lang-<code>.html`, `print.css`.
- **Multi-target deploy**: `pages`/`netlify`/`cloudflare`/`s3`, `preview/<branch>`,
  `dryRun`, deterministic report, guarded target id (validated in dry-run too),
  secret redaction; YAML config optional for multi-target deploys.
- **Dev loop**: `sliderDev` (SSE reload, deck selection page, share link/QR),
  `newDeck`/`initDeck` starter kits, `scaffoldVscode` local extension.
- **Consumer note (Gradle 9.9.4)**: consumers add the `buildscript` force for
  `org.jetbrains.kotlin:kotlin-stdlib:2.5.0` and
  `org.jetbrains:annotations:26.0.2-1` (documented in the root README/docs-site).

## Ollama instances (global constraint)

Ports `11434–11436` are forbidden. Rotate over `11437–11465` (29 ports).
Authorized models: `gpt-oss:120b-cloud`, `gemma4:31b-cloud`.
Locally available models catalogued in `AssistantManager.localModels`:
`smollm:135m`, `llama3.2:3b-instruct-q8_0`, `smollm:135m-instruct-v0.2-q8_0`,
`gemma3:1b-it-fp16`.

## Test matrix

| Task | Scope | Notes |
|------|-------|-------|
| `test` | JUnit5 unit tests | excludes `slider.steps.**` (Cucumber) |
| `functionalTest` | GradleTestKit functional tests | own source set |
| `cucumberTest` | Cucumber BDD feature files | JUnit Platform suite engine |
| `koverThresholdCheck` | coverage gate | ≥ 85 %, wired into `check` and CI |
| `check` | aggregates | `test + functionalTest + cucumberTest + koverThresholdCheck` |

`tasks.withType<Test>` enables `useJUnitPlatform()`, full exception logging and
`-XX:+EnableDynamicAgentLoading`. The test classpath excludes `logback-classic`
to avoid binding conflicts.

## JVM tuning

- Conventions set `jvmToolchain(25)` (Java 25); the plugin asserts Java 23+ at
  runtime via `SliderPrerequisiteRegistrar.checkJavaVersion()`.
- `gradle.properties` enables the build cache, Configuration Cache and Isolated
  Projects: `org.gradle.caching=true`, `org.gradle.configuration-cache=true`,
  `org.gradle.unsafe.isolated-projects=true`.
- A `buildscript.resolutionStrategy` forces
  `org.jetbrains:annotations:26.0.2-1` to work around a koog-utils transitive
  conflict.
- RAG tasks on a cold native library: prefer `--no-daemon` if the ONNX library
  cannot be reloaded in a reused JVM.

## Build commands

```bash
./gradlew build                        # full build (compile + tests)
./gradlew build -x test                # compile only
./gradlew test                         # JUnit5 unit tests
./gradlew functionalTest               # GradleTestKit functional tests
./gradlew cucumberTest                 # Cucumber BDD scenarios
./gradlew koverThresholdCheck          # coverage ≥ 85 %
./gradlew check                        # unit + functional + cucumber + kover gate
./gradlew asciidoctorRevealJs          # build slides from bundled sources
./gradlew publishToMavenLocal          # local publish
./gradlew publishAggregationToCentralPortal --no-daemon   # Maven Central
./gradlew publishPlugins               # Gradle Plugin Portal
```

## CI pipeline

- `.github/workflows/test.yml` — fast PR gate (`./gradlew test ktlintCheck
  validatePlugins`).
- `.github/workflows/full-tests.yml` — parallel matrix: unit + compat matrix
  (Linux/macOS/Windows × JDK 25) + 7 exhaustive BDD shards + 3 functional
  shards + `Deliverable smoke` + `Coverage gate`, with the
  `SliderCucumberShardCoverageTest` anti-ghost-test guard. Playwright/Chromium
  fixtures are prepared in CI (`ci/playwright-fixtures.sh`) so browser suites
  run for real.
- The green run of the pushed commit is the proof of validity (Local = Build,
  Tests = CI; validation is triggered manually via `workflow_dispatch`).

## Publication (Central + Plugin Portal)

Configured via `com.gradleup.nmcp.settings` (1.5.0) in
`slider-plugin/settings.gradle.kts` and the `education.cccp.build.publishing`
conventions. Credentials are read from `~/.gradle/gradle.properties`
(`ossrhUsername`, `ossrhPassword`), with `publishingType = "AUTOMATIC"`.

`slider-plugin/build.gradle.kts` wires:
- `gradlePlugin { create("slider") { id = "education.cccp.slider";
  implementationClass = "slider.SliderPlugin" } }` with tags `revealjs`,
  `slide-generator`, `slide`, `jgit`, `asciidoc`, `langchain4j`, `ollama`,
  `mistral-ai`, `huggingface`, `gemini`, `kotlin-DSL`; plus the translator
  plugin `education.cccp.slider.translator`.
- `vcsUrl = "https://github.com/cccp-education/slider-gradle.git"`,
  `website = "https://cccp.education"`.
- Configuration Cache and Isolated Projects are declared compatible via the
  conventions (`gradlePluginConventions`), rendering through `asciidoc-kernel`.
- POM declares Apache 2.0, developer `cccp-education`, SCM pointing to
  `github.com/cccp-education/slider-gradle`.
- Publication channel: `-Pchannel=central` (default) — Maven Central (nmcp) and
  Plugin Portal (`publishPlugins`) from the same commit/tag; `jitpack` is the
  legacy opt-in projection.

## EPIC status

Authoritative status lives in `slider-plugin/.agents/INDEX.adoc` and
`BACKLOG.adoc`. Summary: `SLD-0→SLD-11`, `SLD-ASCIIDOCTORJ`, `SLD-PUB`,
`SLD-MATURITY`, `SLD-COVERAGE`, `SLD-RENDER-FIT`, `SLD-LEGACY-DECKS`,
`SLD-PRODUCT-MATURITY` and all `SLD-PRODUCT-READINESS` EPICs
(`SLD-HARDENING`, `SLD-BUILD-CONTRACT`, `SLD-DOCS-CONTINUITY`, `SLD-E2E-CI`,
`SLD-LINT-AUTHOR`, `SLD-DEVLOOP`, `SLD-EXPORT-PRO`, `SLD-HUB-PORTAL`,
`SLD-DEPLOY-PRO`, `SLD-AI-OPTIN`) are ✅; current published version is `0.0.28`
(Central + Portal, tag `v0.0.28`, train `0.0.260`). Cadrage:
`CADRAGE_EPIC_SLD_PRODUCT_READINESS.adoc` (S-130). The S-130 portfolio is
consumed; next delta is `0.0.29`.

## Contributing

1. Build compiles: `./gradlew build -x test`
2. Tests green in CI (Local = Build, Tests = CI)
3. Respect the thin-orchestrator pattern: `SliderPlugin` delegates to
   domain registrars; pure domain packages hold business rules.
4. Use explicit imports (no wildcards), 4-space indentation, opening brace on
   same line; constants are `SCREAMING_SNAKE_CASE`; English only in code,
   tests and Gherkin.
5. Configuration Cache and Isolated Projects stay enabled — keep new tasks
   compatible and guard regressions.

## Architecture docs

- [README.adoc](../README.adoc) — full AsciiDoc reference (legacy source).
- [.agents/INDEX.adoc](../slider-plugin/.agents/INDEX.adoc) — EPICs & governance.
- [AGENT.adoc](../slider-plugin/AGENT.adoc) — absolute rules.
- [.agents/SESSION_CHECKLIST.adoc](../slider-plugin/.agents/SESSION_CHECKLIST.adoc) — session checklist.
- [doc/SLD-1_UPGRADE_REVEALJS_AUTO_ANIMATE.adoc](../slider-plugin/doc/SLD-1_UPGRADE_REVEALJS_AUTO_ANIMATE.adoc) — SLD-1 technical spec.

## License

Apache License 2.0 — see [LICENCE](../LICENCE).

---

_Part of the CCCP Education ecosystem — `groupId: education.cccp`._
