# Contributing to slider-gradle

Thanks for your interest in improving `slider-gradle`!

## Ground rules

- License: Apache 2.0 — by contributing you agree your changes are published under it.
- Code, tests, Gherkin features and comments are **English only**.
- Never commit secrets, tokens or credentials.
- Keep changes focused; one pull request = one concern.
- Run the build locally, tests run in CI (see below).

## Local workflow

```bash
# Compile the plugin and tests
cd slider-plugin
./gradlew compileKotlin compileTestKotlin

# Lint
./gradlew ktlintCheck

# Render the dogfood decks (root consumer)
cd ..
./gradlew asciidoctorRevealJs
./gradlew auditDeckRender -Pdeck.renderAuditStrict=true
```

The CI (`Full Tests`) is triggered manually on `main` / pull request branches
with `workflow_dispatch`. A green CI run is the proof of validity.

## Project layout

| Path | Purpose |
|---|---|
| `slider-plugin/src/main/kotlin/slider/` | Plugin core, task registrars and pure domains (`revealjs`, `export`, `theme`, `translation`, `pipeline`, ...) |
| `slider-plugin/src/test/kotlin/` | Unit tests (JUnit 5), Playwright tests and Cucumber steps |
| `slider-plugin/src/test/features/` | Cucumber BDD features |
| `slider-plugin/docs-site/` | User documentation (AsciiDoc) |
| `slides/misc/` | Root dogfood decks and examples |
| `slides/themes/` | Example themes using the `@theme` contract |

## Where to start

Look for issues labelled `good first issue` or `documentation`. Small,
self-contained contributions are welcome:

- add a theme under `slides/themes/` using `@theme` / `@description`;
- improve a docs-site page or example;
- add a focused unit test for a pure domain (`slider.export`, `slider.theme`,
  `slider.revealjs`, ...);
- report a bug with a minimal reproducing `.adoc` deck.

## Pull request checklist

- [ ] `compileKotlin` / `compileTestKotlin` are green.
- [ ] `ktlintCheck` is green.
- [ ] New production behaviour has a unit test (pure domain preferred).
- [ ] No secret committed.
- [ ] Docs updated when a task/DSL option is added or changed.
- [ ] CI `Full Tests` is green.

## Reporting bugs

Open an issue with:

- the slider version;
- JDK / Gradle versions;
- a minimal `.adoc` deck and `deck-context.yml`;
- the command that failed and the relevant log excerpt.

## Security

Please do not open public issues for security problems — see [SECURITY.md](SECURITY.md).
