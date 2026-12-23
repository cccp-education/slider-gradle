<!-- traducido desde README.md rev 0.0.27 -->
# slider-gradle — Guía del consumidor

> Plugin de Gradle que compila fuentes AsciiDoc en presentaciones HTML Reveal.js, con un pipeline opcional de autoría RAG + LLM.

- **Versión**: `0.0.27` · **Grupo**: `education.cccp` · **ID del plugin**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **Renderizado**: `asciidoc-kernel` `0.1.7` · **Base LLM**: `codebase-gradle` `0.0.19`
- **Build**: `./gradlew asciidoctorRevealJs` · **Tests**: `test` + `functionalTest` + `cucumberTest`
- **Cobertura**: gate Kover ≥ 85 % (integrado en `check` y CI)

Idiomas: **Español** | [English](../README.md)

## Inicio rápido

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.27"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

El plugin no tiene **ningún efecto secundario** al aplicarse (`apply`). El scaffolding es explícito:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # render HTML (incremental por deck)
```

Cascada de configuración CLI / `gradle.properties` > DSL > YAML > defecto:
`configPath` (`managed_config_path`), `language`, `supportedLanguages`,
`dashboard` (`slider.dashboard`, defecto `false`), `deployRepo/Branch/Username`
(`slider.deploy.*`, legacy `deck.deploy*`), `endpointUrl` (`slider.endpointUrl`,
vacío neutral por defecto), `slider.reportTasks` (defecto `false`).

## Seguridad y despliegue

- Token **solo por entorno**: `GITHUB_TOKEN` y después `GH_TOKEN`; ningún `password` en el YAML.
- `deploySlides` falla ruidosamente (`GradleException`) ante cualquier error.
- Configuración YAML **fail-fast**: ruta vacía, archivo ausente o YAML mal formado falla explícitamente.
- `dashboard` es **opt-in** (`false` por defecto); `generateDashboard` es tipada/cacheable.
- Node/Playwright son **opt-in**: aplica `com.github.node-gradle.node` para obtener `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest`.

## Tareas principales

`initSlides`, `asciidoctorRevealJs`, `cleanBuild` (fuera del camino nominal),
`generateDashboard`, `deploySlides`, `exportDeck`, `listThemes`,
`scaffoldVscode`, `auditDeckRender`, `smokeTest`, `generateRevealUiMessages`,
`reindexRag`, `proposeDeckContext`, `generateDeck`, `generateDeckPipeline`,
`translateDeck`, `scanDeckDefects`/`repairDeckDefects`,
`scanDeckRefusals`/`reopenDeckRefusals`, `scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`).

22 idiomas soportados (`LanguageCatalog` N0, RTL `ar`/`ur`/`fa`).
Documentación completa: [docs-site](../slider-plugin/docs-site/index.adoc) y [README inglés](../README.md).
