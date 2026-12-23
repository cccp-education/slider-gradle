<!-- переведено из README.md rev 0.0.27 -->
# slider-gradle — Руководство пользователя

> Gradle-плагин, компилирующий исходники AsciiDoc в HTML-презентации Reveal.js с опциональным конвейером авторства RAG + LLM.

- **Версия**: `0.0.27` · **Группа**: `education.cccp` · **ID плагина**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **Рендеринг**: `asciidoc-kernel` `0.1.7` · **LLM-основа**: `codebase-gradle` `0.0.19`
- **Сборка**: `./gradlew asciidoctorRevealJs` · **Тесты**: `test` + `functionalTest` + `cucumberTest`
- **Покрытие**: порог Kover ≥ 85 % (в `check` и CI)

Языки: **Русский** | [English](../README.md)

## Быстрый старт

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.27"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

Плагин **не имеет побочных эффектов** при применении (`apply`). Scaffolding выполняется явно:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # HTML-рендер (инкрементально по колодам)
```

Каскад конфигурации CLI / `gradle.properties` > DSL > YAML > значение по умолчанию:
`configPath` (`managed_config_path`), `language`, `supportedLanguages`,
`dashboard` (`slider.dashboard`, по умолчанию `false`), `deployRepo/Branch/Username`
(`slider.deploy.*`, legacy `deck.deploy*`), `endpointUrl` (`slider.endpointUrl`,
пусто по умолчанию), `slider.reportTasks` (по умолчанию `false`).

## Безопасность и публикация

- Токен **только из окружения**: `GITHUB_TOKEN`, затем `GH_TOKEN`; никакого `password` в YAML.
- `deploySlides` завершается с ошибкой (`GradleException`) при любом сбое.
- YAML-конфигурация **fail-fast**: пустой путь, отсутствующий файл или некорректный YAML приводят к явной ошибке.
- `dashboard` является **opt-in** (`false` по умолчанию); `generateDashboard` типизирована и кэшируема.
- Node/Playwright **opt-in**: подключите `com.github.node-gradle.node` для `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest`.

## Основные задачи

`initSlides`, `asciidoctorRevealJs`, `cleanBuild` (вне основного пути),
`generateDashboard`, `deploySlides`, `exportDeck`, `listThemes`,
`scaffoldVscode`, `auditDeckRender`, `smokeTest`, `generateRevealUiMessages`,
`reindexRag`, `proposeDeckContext`, `generateDeck`, `generateDeckPipeline`,
`translateDeck`, `scanDeckDefects`/`repairDeckDefects`,
`scanDeckRefusals`/`reopenDeckRefusals`, `scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`).

Поддержка 22 языков (`LanguageCatalog` N0, RTL `ar`/`ur`/`fa`).
Полная документация: [docs-site](../slider-plugin/docs-site/index.adoc) и [английский README](../README.md).
