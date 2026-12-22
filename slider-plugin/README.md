<!-- master source — other languages are translations of this file -->
# slider-gradle — Plugin Internals

> Developer & contributor guide for the `slider-plugin` Gradle plugin.

[![Maven Central](https://img.shields.io/maven-central/v/education.cccp/slider-plugin.svg?label=Maven%20Central)](https://central.sonatype.com/artifact/education.cccp/slider-plugin)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/education.cccp.slider.svg?label=Plugin%20Portal)](https://plugins.gradle.org/plugin/education.cccp.slider)
[![CI](https://img.shields.io/github/actions/workflow/status/cccp-education/slider-gradle/test.yml?branch=main&label=tests)](https://github.com/cccp-education/slider-gradle/actions/workflows/test.yml)
[![Coverage](https://img.shields.io/static/v1?label=coverage&message=%E2%89%A550%25&color=green)]()
[![License](https://img.shields.io/github/license/cccp-education/slider-gradle?label=License)](../LICENCE)

- **Version**: `0.0.25` · **Group**: `education.cccp` · **Plugin ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **Build**: `./gradlew build -x test` · **Tests**: `./gradlew test` + `functionalTest` + `cucumberTest` (wired into `check`)
- **Coverage gate**: Kover ≥ 50 % (measured 62.71 %, target 85 %), wired into `check` and CI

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
    │   ├── SliderPlugin.kt        # Plugin entry point — thin orchestrator
    │   ├── Slides.kt              # task-name constants
    │   ├── ai/                    # LLM providers, RAG (reindexRag, proposeDeckContext, generateDeck)
    │   ├── config/                # YAML configuration loader (slides-context.yml)
    │   ├── content/               # slide content model + rendering assertions
    │   ├── extension/             # DSL extension + Reveal.js pin
    │   ├── i18n/                  # UI messages catalog (LanguageCatalog N0)
    │   ├── pipeline/              # koog DeckPipelineGraph (generateDeckPipeline)
    │   ├── playwright/            # Playwright visual test tasks
    │   ├── prerequisite/          # Java runtime guard
    │   ├── repository/            # slide deployment pipeline (JGit adapter)
    │   ├── revealjs/              # RevealJsTaskRegistrar + asciidoc-kernel render
    │   ├── rtl/                   # RTL visual validation
    │   ├── scaffold/              # slides/ + slides-context.yml scaffold
    │   ├── translate/             # translator plugin (legacy, deprecated surface)
    │   ├── translation/           # deck translation pipeline (one-to-many)
    │   └── wiring/                # repositories/plugins/dependencies wiring
    ├── test/                      # JUnit5 unit tests + Cucumber features/steps
    │   ├── features/              # .feature files (BDD)
    │   └── scenarios/slider/steps/# Cucumber step definitions (package slider.steps)
    └── functionalTest/            # GradleTestKit functional tests
```

## Consumed plugin (N2 → N2 dependency)

- `education.cccp.codebase` version `0.0.18` (catalog alias
  `libs.plugins.codebase` in `slider-plugin/gradle/libs.versions.toml`) — applied
  as a sibling plugin in `slider-plugin/build.gradle.kts`. It provides the
  EAGER/RAG ingestion primitives reused by `RagManager`.
- `asciidoc-kernel` `0.1.5` (N1) provides the engine-neutral Reveal.js renderer.

## Key dependencies

`slider-plugin/build.gradle.kts` resolves versions from `slider-plugin/gradle/libs.versions.toml`:

- **asciidoc-kernel** `0.1.5` — engine-neutral Reveal.js renderer
  (`AsciidoctorJRevealJsRenderer`), with the **`asciidoctor-revealjs` 5.2.0**
  converter and the **Reveal.js 5.2.1** runtime embedded (MIT). No
  `asciidoctor-gradle`, no grolifant, no Ruby gem install; Isolated Projects is
  enabled. Opt-in `-Prevealjs.engine=kmp` renders with the experimental
  asciidoc-kmp HTML renderer (syntax highlighting, TOC, icons and docinfo are
  disabled and reported as a declared degradation).
- **asciidoctorj-diagram** `3.2.1` + **asciidoctorj-diagram-plantuml** `1.2026.2`.
- **node-gradle** `7.1.0` — `NpxTask` for `serveSlides`, `installPlaywright`, `visualTest`.
- **langchain4j** `1.22.0` + **langchain4j-beta** `1.22.0-beta32` — `langchain4j`,
  `langchain4j-ollama`, `langchain4j-open-ai`, `langchain4j-google-ai-gemini`,
  `langchain4j-mistral-ai`, `langchain4j-pgvector`, `langchain4j-embeddings-all-minilm-l6-v2`.
- **JGit** `7.8.0.202609011348-r` — `org.eclipse.jgit`, `jgit.ssh.jsch`,
  `jgit.archive` (bundle).
- **docker-java** `3.7.0` + **testcontainers-postgresql** `1.21.4` — pgvector lifecycle.
- **Jackson** `2.21.2` — `jackson-module-kotlin`, `jackson-dataformat-yaml`.
- **Arrow** `2.3.0` + `arrow-integrations-jackson-module` `0.15.1` — typed FP helpers.
- **kotlinx-coroutines** `1.10.2` — async test fixtures (`core`, `jdk8`, `test`).
- **Playwright** `1.52.0` — visual E2E tests (`testImplementation`).
- **commons-io** `2.13.0`, **slf4j** `2.0.17`, **logback** `1.5.32`.

Test stack: **Kotless** JUnit5 (`kotlin-test-junit5`), **AssertJ** `3.27.7`,
**Mockito Kotlin** `6.2.3`, **Mockito JUnit Jupiter** `5.23.0`, **Cucumber**
`7.34.3` (`cucumber-java`, `cucumber-junit-platform-engine`, `cucumber-picocontainer`,
`junit-platform-suite`).

## Ollama instances (global constraint)

Ports `11434–11436` are forbidden. Rotate over `11437–11465` (29 ports).
Authorized models: `gpt-oss:120b-cloud`, `gemma4:31b-cloud`.
Locally available models catalogued in `AssistantManager.localModels`:
`smollm:135m`, `llama3.2:3b-instruct-q8_0`, `smollm:135m-instruct-v0.2-q8_0`,
`gemma3:1b-it-fp16`.

## Test matrix

| Task | Scope | Notes |
|------|-------|-------|
| `test` | JUnit5 unit tests | excludes `slider.steps.**` (Cucumber) and `SliderPluginFunctionalTests` |
| `functionalTest` | GradleTestKit functional tests | own source set, depends on `test` impl via `extendsFrom` trick |
| `cucumberTest` | Cucumber BDD feature files | uses JUnit Platform suite engine, excludes `junit-jupiter` |
| `koverThresholdCheck` | coverage gate | ≥ 50 % (measured 62.71 %, target 85 %), wired into `check` and CI |
| `check` | aggregates | `test + functionalTest + cucumberTest + koverThresholdCheck` |

`tasks.withType<Test>` enables `useJUnitPlatform()`, full exception logging and
`-XX:+EnableDynamicAgentLoading` to silence dynamic agent warnings. The test
classpath excludes `logback-classic` to avoid binding conflicts.

There is **no dedicated CVE audit task** (covered by the workspace release
integrity gates).

## JVM tuning

- Conventions set `jvmToolchain(25)` (Java 25); the plugin asserts Java 23+ at
  runtime via `SliderPrerequisiteRegistrar.checkJavaVersion()`.
- `gradle.properties` enables the build cache, Configuration Cache and Isolated
  Projects: `org.gradle.caching=true`, `org.gradle.configuration-cache=true`,
  `org.gradle.unsafe.isolated-projects=true`.
- A `buildscript.resolutionStrategy` forces
  `org.jetbrains:annotations:26.0.2-1` to work around a koog-utils transitive
  conflict that bypasses Gradle's strict pin of `annotations:13.0`.
- RAG tasks on a cold native library: prefer `--no-daemon` if the ONNX library
  cannot be reloaded in a reused JVM.

## Build commands

```bash
./gradlew build                       # full build (compile + tests)
./gradlew build -x test                # compile only (skips test/functionalTest/cucumberTest)
./gradlew test                         # JUnit5 unit tests
./gradlew functionalTest               # GradleTestKit functional tests
./gradlew cucumberTest                 # Cucumber BDD scenarios
./gradlew koverThresholdCheck          # coverage ≥ 50 % (measured 62.71 %, target 85 %)
./gradlew check                         # test + functionalTest + cucumberTest + kover gate
./gradlew asciidoctorRevealJs           # build slides from bundled sources
./gradlew publishToMavenLocal          # local publish
./gradlew publishAggregationToCentralPortal --no-daemon   # Maven Central
./gradlew publishPlugins               # Gradle Plugin Portal
```

## CI pipeline

- `.github/workflows/test.yml` — fast PR gate (`./gradlew test ktlintCheck
  validatePlugins`).
- `.github/workflows/full-tests.yml` — parallel matrix: unit + 7 exhaustive BDD
  shards + 3 functional shards (11 jobs), with the
  `SliderCucumberShardCoverageTest` anti-ghost-test guard.
- The green run of the pushed commit is the proof of validity (Local = Build,
  Tests = CI).

## Publication (Central + Plugin Portal)

Configured via `com.gradleup.nmcp.settings` (1.5.0) in
`slider-plugin/settings.gradle.kts` and the `education.cccp.build.publishing`
conventions. Credentials are read from `~/.gradle/gradle.properties`
(`ossrhUsername`, `ossrhPassword`), with `publishingType = "AUTOMATIC"`.

The `slider-plugin/build.gradle.kts` plugin block wires:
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
`BACKLOG.adoc`. Summary: SLD-0→SLD-11, SLD-ASCIIDOCTORJ, SLD-PUB and maintenance
phases are ✅; current published version is `0.0.25` (Central + Portal, tag
`v0.0.25`). The active cadrage is `SLD-MATURITY` (GBL-035, S-103).

## Contributing

1. Build compiles: `./gradlew build -x test`
2. Tests green in CI: `./gradlew check` (Local = Build, Tests = CI)
3. Respect the thin-orchestrator pattern: `SliderPlugin` delegates to
   domain registrars; pure domain packages hold business rules.
4. Use explicit imports (no wildcards), 4-space indentation, opening brace on
   same line; constants are `SCREAMING_SNAKE_CASE`; English only in code,
   tests and Gherkin.
5. Configuration Cache and Isolated Projects stay enabled — keep new tasks
   compatible and guard regressions.

## Architecture docs

- [README.adoc](../README.adoc) — full AsciiDoc reference (PlantUML diagrams,
  two-step RAG pipeline, hexagonal view, deployment pipeline).
- [.agents/INDEX.adoc](../slider-plugin/.agents/INDEX.adoc) — EPICs & governance.
- [AGENT.adoc](../slider-plugin/AGENT.adoc) — absolute rules.
- [.agents/SESSION_CHECKLIST.adoc](../slider-plugin/.agents/SESSION_CHECKLIST.adoc) — session checklist.
- [doc/SLD-1_UPGRADE_REVEALJS_AUTO_ANIMATE.adoc](../slider-plugin/doc/SLD-1_UPGRADE_REVEALJS_AUTO_ANIMATE.adoc) — SLD-1 technical spec.

## License

Apache License 2.0 — see [LICENCE](../LICENCE).

---

_Part of the CCCP Education ecosystem — `groupId: education.cccp`._