= slider-gradle — Legacy AsciiDoc Consumer Reference
:toc: left
:toclevels: 3
:source-highlighter: rouge
:icons: font
:lang: en
:plugin-version: 0.0.28

++++
<p align="right">
  <a href="README_fr.adoc.txt"><img src=".github/workflows/readmes/images/lang-fr-red.svg" alt="Français" width="64"/></a>
</p>
++++

image:https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?logo=kotlin[Kotlin]
image:https://img.shields.io/badge/Gradle-9.9.4-02303A?logo=gradle[Gradle]
image:https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk[Java]
image:https://img.shields.io/badge/License-Apache%202.0-blue.svg[License]

NOTE: Legacy AsciiDoc reference, aligned on plugin `{plugin-version}`. The
canonical documentation is `README.md` (consumer guide) and
`slider-plugin/docs-site/` (user documentation).

== Description

`education.cccp.slider` compiles AsciiDoc sources into Reveal.js HTML
presentations through a reproducible Gradle pipeline: embedded
`asciidoc-kernel` renderer (converter + Reveal.js 5.2.1 runtime, no Ruby gem,
no JRuby), incremental per-deck rendering, 22 languages (RTL `ar`/`ur`/`fa`),
author lint, professional export, rich hub, multi-target deployment, local dev
loop (`sliderDev`, starter kits, local VS Code extension) and an optional RAG +
LLM authoring pipeline (strictly opt-in, BYOK via `codebase-gradle`).

== Current version: {plugin-version}

* Group `education.cccp`, plugin id `education.cccp.slider`.
* Published to Maven Central + Gradle Plugin Portal (tag `v{plugin-version}`,
  workspace train `0.0.260`).

== Prerequisites

* JDK 25 (toolchain; runtime guard requires Java 23+).
* Gradle 9.9.4+ (wrapper recommended).
* Node.js / npx only for opt-in Playwright/preview tasks
  (`com.github.node-gradle.node`).
* Chromium via Playwright only for PDF/PNG/handout export.
* Docker only for the optional pgvector RAG pipeline.
* No internet required for rendering assets (embedded in `asciidoc-kernel`).

[IMPORTANT]
====
Gradle 9.9.4 pins `org.jetbrains:annotations` `strictly 13.0` while the plugin
classpath pulls `26.0.2-1`. Add the consumer `buildscript` force block shown
below (same workaround as `bakery-gradle`).
====

== Minimal Consumer Configuration

=== gradle/libs.versions.toml
[source,toml,subs="attributes+"]
----
[versions]
slider = "{plugin-version}"

[plugins]
slider = { id = "education.cccp.slider", version.ref = "slider" }
----

=== settings.gradle.kts
[source,kotlin]
----
pluginManagement.repositories {
    mavenLocal()
    mavenCentral()
    gradlePluginPortal()
}
rootProject.name = "my-presentations"
----

=== build.gradle.kts
[source,kotlin]
----
buildscript {
    configurations.all {
        resolutionStrategy {
            force("org.jetbrains.kotlin:kotlin-stdlib:2.5.0")
            force("org.jetbrains:annotations:26.0.2-1")
        }
    }
}

plugins { alias(libs.plugins.slider) }

slider {
    configPath = file("slides-context.yml").absolutePath // optional
    language = "en"
    supportedLanguages = "en,fr,ar"
    dashboard = false                       // hub opt-in
    export {
        formats.set(listOf("html", "pdf", "png", "pptx", "handout", "single", "zip"))
        printTheme.set("print")             // print | high-contrast
    }
    ai {
        enabled.set(false)                  // AI/RAG strictly opt-in
        provider.set("ollama")
    }
}
----

== Configuration Cascade

Precedence: CLI / `gradle.properties` > DSL `slider {}` > YAML > default.
The plugin writes **no file** during `apply`, has no `afterEvaluate` and
registers tasks lazily (Configuration Cache + Isolated Projects supported).

[cols="2,2,2", options="header"]
|===
| DSL / CLI | Property (`-P`) | Default

| `configPath` | `managed_config_path` | unset (neutral config; default `srcPath` `docs/asciidocRevealJs`)
| `language` | `language` | `en`
| `supportedLanguages` | `supportedLanguages` | 22 catalogue languages
| `dashboard` | `slider.dashboard` (legacy `deck.dashboard`) | `false`
| `deployRepo/Branch/Username` | `slider.deploy.repo/.branch/.username` | YAML `pushSlides`
| `endpointUrl` | `slider.endpointUrl` | empty (neutral)
| `export.formats` / `export.printTheme` | `deck.exportFormats` / `deck.printTheme` | 7 formats / `print`
| `ai.enabled` / `ai.provider` | `slider.ai` / `ai.provider` | `false` / `ollama`
| — | `slider.deploy.target` (`pages`,`netlify`,`cloudflare`,`s3`) + `targetId`, `baseUrl`, `prefix`, `tokenEnv`, `preview`, `dryRun` | `pages`
| — | `slider.dev.port`, `slider.dev.host` | `8080`, `127.0.0.1`
| — | `slider.lintCheck` | `false`
| `reportTasks` | `slider.reportTasks` | `false`
|===

A configured YAML path that is missing or malformed fails explicitly
(fail-fast). An unset `configPath` uses the neutral configuration.

== Security

* Tokens are **environment-only**: `GITHUB_TOKEN` / `GH_TOKEN` (pages);
  `NETLIFY_AUTH_TOKEN`, `CLOUDFLARE_API_TOKEN`, `AWS_SECRET_ACCESS_KEY`
  (or `slider.deploy.tokenEnv`) for multi-target clients.
* The YAML **no longer accepts a `password`** field; never commit a token.
* `deploySlides` is fail-loud (`GradleException` on any failure); secrets are
  redacted from error messages.

== Initialization

The plugin never scaffolds during `apply`. Explicit tasks:

[source,bash]
----
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew listDeckTemplates          # basic, workshop, showcase, talk
./gradlew newDeck -PdeckName="my-talk" -PdeckTemplate=workshop -PdeckTitle="My talk"
----

`initSlides` never overwrites existing content. `newDeck`/`initDeck` refuse to
overwrite without `-PdeckForce=true`; on a console they can prompt for missing
values.

== Tasks

=== Build / author

* `initSlides` — explicit scaffold.
* `newDeck` / `initDeck`, `listDeckTemplates` — starter-kit authoring.
* `asciidoctorRevealJs` — compile `.adoc` → HTML (incremental per deck,
  `build/slider/render-stamps`).
* `generateDashboard` — typed/cacheable rich hub (opt-in `dashboard=true`):
  `index.html`, `slides.json`, `feed.xml`, `lang-<code>.html`, `print.css`.
* `cleanBuild` — delete generated presentation artifacts (explicit, off the
  nominal path).
* `listThemes` — bundled + project themes (`build/slider/themes.json`).
* `generateRevealUiMessages` — Reveal UI message bundles (22 languages).

=== Dev loop / VS Code

* `sliderDev` — local server + SSE live reload + multi-deck selection page
  (`/?deck=<name>`) + share link/QR (`/__slider_dev/qr.svg`); port/host via
  `-Pslider.dev.port`/`-Pslider.dev.host`; watches sources and rebuilds only
  changed decks.
* `scaffoldVscode` — `.vscode/tasks.json`, snippets, extensions and the local
  `slider-extension/` (preview `sliderDev`, slide outline, lint diagnostics).
* `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest` — opt-in
  Node/Playwright (`com.github.node-gradle.node`).

=== Validate / lint

* `lintDeck` — advisory author lint (broken includes/images/links/xref,
  duplicate anchors, Asciidoctor warnings, missing alt text, content budget,
  WCAG contrast, render audit) → `build/slider/deck-lint.{txt,json}`; strict
  with `-Pdeck.lintStrict=true`; opt-in `check` with `-Pslider.lintCheck=true`.
* `validateDeck` — same rules, strict (fails on any finding).
* `auditDeckRender` — rendered HTML structure/a11y/budget audit
  (`build/slider/render-audit.txt`); strict with `-Pdeck.renderAuditStrict=true`.
* `smokeTest` — deliverable smoke (22 languages + RTL) →
  `build/smoke/report.json`, excluded from `check`.

=== Export

`exportDeck` writes under `build/slider/export/`: `html/`, `pdf/`, `png/`,
`pptx/` (pure Open XML), `handout/` (print-ready HTML + PDF with speaker
notes, theme `print`/`high-contrast`), `single/` (self-contained HTML),
`zip/` (deterministic PNG ZIP), `export-report.txt` and
`export-report.json` (deterministic). Formats via `-Pdeck.exportFormats`
(unknown format fails explicitly); cascade CLI > DSL `export {}` > default.

=== Deploy

`deploySlides` targets `pages` (JGit push) or `netlify`/`cloudflare`/`s3`
(zip HTTP / CLI clients), preview branches `preview/<branch>`, dry-run
(`-Pslider.deploy.dryRun=true`, target id validated even in dry-run),
deterministic `build/slider/deploy-report.{txt,json}`, safe target-id guard
and secret redaction. `dashboard=true` includes hub files in the push.

=== Translation / variants

`translateDeck` (22 languages, AI opt-in), `scanDeckDefects` /
`repairDeckDefects`, `scanDeckRefusals` / `reopenDeckRefusals`,
`scanIncompleteDecks` / `reopenIncompleteDecks`.

=== AI (strictly opt-in)

`reindexRag`, `proposeDeckContext`, `generateDeck`, `generateDeckPipeline`
(koog graph), providers `ollama` (default), `gemini`, `mistral`,
`huggingface` via the `codebase-gradle` `LlmBuildService`; RAG citations are
deterministic (`### source: <source>`). Disabled unless `slider.ai=true` /
`-Pslider.ai=true`; unknown or missing values fall back to `ollama`.

== File Naming Convention

|===
| File | Pattern | Example

| Generation context | `<slug>-deck-context.yml` | `kotlin-inline-functions-deck-context.yml`
| Generated deck | `<slug>_<lang>-deck.adoc` | `kotlin-inline-functions_en-deck.adoc`
| Compiled HTML | `<slug>_<lang>-deck.html` | `kotlin-inline-functions_en-deck.html`
|===

== Build & Publication

[source,bash]
----
./gradlew compileKotlin compileTestKotlin compileFunctionalTestKotlin
./gradlew ktlintCheck validatePlugins          # Local = Build
./gradlew publishToMavenLocal
./gradlew publishAggregationToCentralPortal    # Maven Central
./gradlew publishPlugins                       # Gradle Plugin Portal
----

Publication channel: `-Pchannel=central` (default, Central + Portal from the
same tag/commit); `jitpack` is the legacy opt-in projection.

== Compatibility

* Configuration Cache and Isolated Projects declared compatible (`true`).
* Rendering runs in-process via `asciidoc-kernel` (no JRuby, no
  `asciidoctor-gradle`); `-Prevealjs.engine=kmp` opts into the experimental
  asciidoc-kmp engine with declared degradations.
* Node/Playwright are opt-in; no repositories imposed on consumers.

== Roadmap / Limitations

* PDF/PNG/handout PDF depend on the installed Chromium version.
* `single` inlines local assets; external CDN stylesheets remain links.
* `exportDeck` is not cached by design (browser-dependent outputs).
* RAG tasks may need `--no-daemon` on a cold ONNX native library.
* Any further delta requires `0.0.29`.

== License

Apache License 2.0 — see `LICENCE`.
