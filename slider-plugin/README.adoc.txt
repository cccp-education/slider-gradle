= slider-plugin — Legacy AsciiDoc Developer Reference
:toc: left
:toclevels: 3
:source-highlighter: rouge
:icons: font
:lang: en
:plugin-version: 0.0.28

++++
<p align="right">
  <a href="README_fr.adoc.txt"><img src="../.github/workflows/readmes/images/lang-fr-red.svg" alt="Français" width="64"/></a>
</p>
++++

image:https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?logo=kotlin[Kotlin]
image:https://img.shields.io/badge/Gradle-9.9.4-02303A?logo=gradle[Gradle]
image:https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk[Java]
image:https://img.shields.io/badge/License-Apache%202.0-blue.svg[License]

NOTE: Legacy AsciiDoc developer reference, aligned on `{plugin-version}`. The
canonical docs are `README.md` (internals) and `docs-site/` (users).

== Description

`education.cccp.slider` (group `education.cccp`, id `education.cccp.slider`)
compiles AsciiDoc decks to Reveal.js HTML via the embedded `asciidoc-kernel`
renderer (N1), with 22 languages (N0 `i18n-contracts` `LanguageCatalog`), lint,
professional export, rich hub, multi-target deploy, local dev loop and an
optional RAG/LLM pipeline resolved through `codebase-gradle` (N1
`LlmBuildService`, BYOK). Current version: `{plugin-version}` (Central + Portal,
tag `v{plugin-version}`, workspace train `0.0.260`).

== Prerequisites

* JDK 25 (toolchain; runtime guard Java 23+).
* Gradle 9.9.4 (wrapper 9.9.4).
* Node/Playwright opt-in (`com.github.node-gradle.node`).
* Docker only for the optional pgvector RAG pipeline.

[IMPORTANT]
====
Consumers on Gradle 9.9.4 must force `kotlin-stdlib:2.5.0` and
`org.jetbrains:annotations:26.0.2-1` in `buildscript` (documented in the root
README / docs-site quickstart).
====

== Module layout

[source]
----
slider-plugin/
├── build.gradle.kts               # plugin definition, publication, tests, Kover
├── settings.gradle.kts            # nmcp, channel-aware ws catalog (0.0.260)
├── gradle/libs.versions.toml      # local catalog (version derived from ws)
└── src/
    ├── main/kotlin/slider/
    │   ├── SliderPlugin.kt        # thin orchestrator (no scaffold, no afterEvaluate)
    │   ├── Slides.kt              # task-name constants
    │   ├── ai/                    # LlmBuildService bridge, RAG tasks, AiOptIn
    │   ├── config/                # fail-fast YAML loader + cascade resolver
    │   ├── content/               # slide content model + layout/overflow
    │   ├── dev/                   # sliderDev: HTTP server, SSE reload, watcher, share/QR
    │   ├── export/                # exportDeck: HTML/PDF/PNG/PPTX/handout/single/ZIP + report
    │   ├── extension/             # SliderExtension DSL (export{}, ai{}, deploy*, dashboard, ...)
    │   ├── i18n/                  # UI messages (LanguageCatalog N0)
    │   ├── lint/                  # lintDeck/validateDeck + Asciidoctor warnings + JSON report
    │   ├── pipeline/              # koog DeckPipelineGraph
    │   ├── playwright/            # opt-in Node/Playwright tasks (withId)
    │   ├── prerequisite/          # Java runtime guard
    │   ├── repository/            # deploySlides: env tokens, JGit pages, netlify/cloudflare/s3, report, guards
    │   ├── revealjs/              # RenderRevealJsTask (cacheable/stamps), GenerateDashboardTask (rich hub), audit, smoke
    │   ├── scaffold/              # initSlides, newDeck/initDeck starter kits, scaffoldVscode + local extension
    │   ├── theme/                 # listThemes + @theme contract
    │   ├── translate/             # legacy translator (deprecated)
    │   ├── translation/           # deck translation pipeline + variant maintenance
    │   └── wiring/                # optional wiring (not applied by default)
    ├── test/                      # JUnit5 + Cucumber (features/steps) + unit
    └── functionalTest/            # GradleTestKit functional tests
----

== Key runtime contracts

* **No side effects in `apply`**: no scaffolding, no `afterEvaluate`; tasks
  registered lazily; Configuration Cache + Isolated Projects declared compatible.
* **Cascade**: CLI / `gradle.properties` > DSL > YAML > default; YAML fail-fast
  when a path is configured (missing/malformed/unknown field).
* **Secrets env-only**: `DeployToken` (`GITHUB_TOKEN`, fallback `GH_TOKEN`);
  other targets `NETLIFY_AUTH_TOKEN`, `CLOUDFLARE_API_TOKEN`,
  `AWS_SECRET_ACCESS_KEY` (or `slider.deploy.tokenEnv`); no `password` in YAML;
  `deploySlides` fail-loud; secret redaction.
* **Typed cacheable tasks**: `GenerateDashboardTask` (rich hub),
  `RenderRevealJsTask` (`@CacheableTask`, per-deck SHA-256 stamps in
  `build/slider/render-stamps`); `cleanBuild` off the nominal path.
* **Typed DSL**: `slider { export { formats; printTheme } }` and
  `slider { ai { enabled; provider } }` (backed by `Action` overloads);
  `exportDeck` runs after `generateDashboard` when the hub is enabled.
* **Export**: `html,pdf,png,pptx,handout,single,zip`, deterministic
  `export-report.{txt,json}`; unknown format fails explicitly.
* **Deploy**: `pages`/`netlify`/`cloudflare`/`s3`, `preview/<branch>`,
  `dryRun`, deterministic `deploy-report.{txt,json}`, safe target-id guard
  (validated even in dry-run). Multi-target works without a YAML file.
* **Lint**: `lintDeck` advisory / `validateDeck` strict; JSON report read by the
  local VS Code extension; opt-in `check` via `-Pslider.lintCheck=true`.
* **Rich hub**: recursive scan skipping `_` include fragments; metadata
  (title/description/language/date/tags/thumbnail), variant grouping,
  tag/language search + sort, `feed.xml`, `lang-<code>.html`, `print.css`.
* **Dev loop**: `sliderDev` (SSE reload, deck selection page excluding hub
  sidecars, share link/QR via ZXing), `newDeck`/`initDeck` (4 starter kits),
  `scaffoldVscode` (5 files incl. local `slider-extension`).
* **AI/RAG**: strictly opt-in (`slider.ai=false` default), provider resolution
  via `codebase-gradle`, deterministic RAG citation trace, golden prompts.
* **Version derived** from `ws.versions.slider.plugin` + guarded by
  `SliderVersionAlignmentTest`.

== Dependencies

Key runtime dependencies: `education.cccp:asciidoc-kernel` `0.1.7`
(engine-neutral renderer with embedded converter + Reveal.js 5.2.1),
`com.microsoft.playwright:playwright` `1.52.0`, `com.google.zxing:core`
`3.5.3`, JGit `7.8.0`, Jackson `2.21.2`, Arrow `2.3.0`, langchain4j `1.22.0`,
koog `1.3.0`, docker-java `3.7.0`, testcontainers `1.21.4`; test stack JUnit5 +
AssertJ `3.27.7` + Mockito Kotlin `6.2.3` + Cucumber `7.34.3`.

== Build, tests, publication

[source,bash]
----
./gradlew compileKotlin compileTestKotlin compileFunctionalTestKotlin ktlintCheck validatePlugins
./gradlew publishToMavenLocal
./gradlew publishAggregationToCentralPortal --no-daemon   # Maven Central (nmcp)
./gradlew publishPlugins                                  # Gradle Plugin Portal
----

Local = Build, Tests = CI. `.github/workflows/full-tests.yml` (manual
`workflow_dispatch`) runs: unit, compat matrix (Linux/macOS/Windows × JDK 25),
7 BDD shards, 3 functional shards, deliverable smoke, coverage gate; real
Chromium is prepared via `ci/playwright-fixtures.sh`.

== Feature compatibility

Configuration Cache and Isolated Projects are declared compatible (`true`).
Rendering runs in-process through `asciidoc-kernel` (no JRuby, no
`asciidoctor-gradle`); `-Prevealjs.engine=kmp` is the opt-in experimental engine.

== Limits

* PDF/PNG/handout PDF depend on the installed Chromium version.
* `single` keeps external CDN stylesheets as links.
* `exportDeck` is intentionally not cached.
* Any further delta requires `0.0.29`.

== License

Apache License 2.0 — see `../LICENCE`.
