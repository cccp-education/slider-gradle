<!-- traducido desde README.md rev 0.0.28 -->
# slider-gradle — Guía del consumidor

> Plugin de Gradle que compila fuentes AsciiDoc en presentaciones HTML Reveal.js, con un pipeline opcional de autoría RAG + LLM.

- **Versión**: `0.0.28` · **Grupo**: `education.cccp` · **ID del plugin**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **Renderizado**: `asciidoc-kernel` `0.1.7` · **Base LLM**: `codebase-gradle` `0.0.19`
- **Build**: `./gradlew asciidoctorRevealJs` · **Tests**: `test` + `functionalTest` + `cucumberTest`
- **Cobertura**: gate Kover ≥ 85 % (integrado en `check` y CI)

Idiomas: **Español** | [English](../README.md)

## Inicio rápido

En Gradle 9.9.4, añada el bloque `buildscript` de forzado (`kotlin-stdlib:2.5.0`,
`annotations:26.0.2-1`) documentado en el [README inglés](../README.md); si no,
la resolución falla en `org.jetbrains:annotations strictly 13.0`.

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.28"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

El plugin no tiene **ningún efecto secundario** al aplicarse (`apply`). El scaffolding es explícito:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # render HTML (incremental por deck)
./gradlew sliderDev                  # servidor local + hot reload SSE + enlace/QR
./gradlew newDeck -PdeckName=mi-tema -PdeckTemplate=workshop
```

Cascada de configuración CLI / `gradle.properties` > DSL > YAML > defecto:
`configPath` (`managed_config_path`), `language`, `supportedLanguages`,
`dashboard` (`slider.dashboard`, defecto `false`), `deployRepo/Branch/Username`
(`slider.deploy.*`, legacy `deck.deploy*`), `endpointUrl` (`slider.endpointUrl`,
vacío neutral por defecto), `export { formats; printTheme }` (`deck.exportFormats`,
`deck.printTheme`), `ai { enabled; provider }` (`slider.ai`, `ai.provider`),
`slider.lintCheck`, `slider.reportTasks` (defecto `false`).

## Seguridad y despliegue

- Token **solo por entorno**: `GITHUB_TOKEN` y después `GH_TOKEN` (pages);
  `NETLIFY_AUTH_TOKEN`, `CLOUDFLARE_API_TOKEN`, `AWS_SECRET_ACCESS_KEY` (o
  `slider.deploy.tokenEnv`) para objetivos multiplataforma; ningún `password` en el YAML.
- `deploySlides` falla ruidosamente (`GradleException`) ante cualquier error.
- Objetivos `pages`/`netlify`/`cloudflare`/`s3`, rama de vista previa
  `preview/<branch>`, `-Pslider.deploy.dryRun=true` (valida sin efecto secundario),
  informe `build/slider/deploy-report.{txt,json}`, secretos redactados.
- Configuración YAML **fail-fast** (cuando se configura una ruta); sin `configPath`
  se usa la configuración neutral (despliegue multi-objetivo sin YAML).
- `dashboard` es **opt-in** (`false` por defecto); `generateDashboard` es tipada/cacheable.
- Node/Playwright son **opt-in**: aplica `com.github.node-gradle.node` para obtener `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest`.

## Tareas principales

`initSlides`, `newDeck`/`initDeck`, `listDeckTemplates`, `asciidoctorRevealJs`,
`cleanBuild` (fuera del camino nominal), `generateDashboard`, `sliderDev`,
`deploySlides`, `exportDeck` (html, pdf, png, pptx, handout, single, zip),
`listThemes`, `scaffoldVscode` (extensión local `slider-extension`),
`lintDeck`/`validateDeck`, `auditDeckRender`, `smokeTest`,
`generateRevealUiMessages`, `reindexRag`, `proposeDeckContext`, `generateDeck`,
`generateDeckPipeline`, `translateDeck`,
`scanDeckDefects`/`repairDeckDefects`, `scanDeckRefusals`/`reopenDeckRefusals`,
`scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`).

22 idiomas soportados (`LanguageCatalog` N0, RTL `ar`/`ur`/`fa`).
Documentación completa: [docs-site](../slider-plugin/docs-site/index.adoc) y [README inglés](../README.md).
