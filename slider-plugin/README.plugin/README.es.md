<!-- traducido desde README.md rev 0.0.28 -->
# slider-gradle — Internos del plugin

- **Versión**: `0.0.28` (derivada de `ws.versions.slider.plugin`) · **Grupo**: `education.cccp` · **ID del plugin**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · convenciones `education.cccp.build.*` `0.0.55`
- **Renderizado**: `asciidoc-kernel` `0.1.7` · **Base LLM**: `codebase-gradle` `0.0.19`
- **Cobertura**: gate Kover ≥ 85 % (`check` + CI)

Idiomas: **Español** | [English](../README.md)

## Contratos clave

- Sin efectos secundarios en `apply`: scaffold mediante `initSlides`; sin `afterEvaluate`.
- Cascada CLI / `gradle.properties` > DSL > YAML > defecto; YAML **fail-fast** cuando se configura una ruta.
- Secretos **solo por entorno** (`DeployToken`: `GITHUB_TOKEN` y luego `GH_TOKEN`); `deploySlides` fail-loud; objetivos `pages`/`netlify`/`cloudflare`/`s3`, previews `preview/<branch>`, `dryRun`, informe determinista, guardas de id (validadas también en dry-run) y redacción de secretos.
- Tareas tipadas y cacheables: `GenerateDashboardTask` (hub rico: RSS, páginas por idioma, `print.css`), `RenderRevealJsTask` con sellos SHA-256 por deck (`build/slider/render-stamps`).
- DSL tipado: `slider { export { formats; printTheme } }` y `slider { ai { enabled; provider } }`; `exportDeck` produce `html,pdf,png,pptx,handout,single,zip` + `export-report.{txt,json}`.
- Lint: `lintDeck` (consultivo) / `validateDeck` (estricto), informe JSON leído por la extensión VS Code local; opt-in `check` vía `-Pslider.lintCheck=true`.
- Bucle de desarrollo: `sliderDev` (SSE, selección multi-deck, enlace/QR), `newDeck`/`initDeck` (4 starter kits), `scaffoldVscode` (+ extensión local `slider-extension`).
- Opt-in: IA/RAG (`slider.ai`), Node/Playwright (`com.github.node-gradle.node`), informes Firefox (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` por defecto).
- Versión derivada del catálogo workspace `0.0.260` + guarda `SliderVersionAlignmentTest`.
- Consumidores Gradle 9.9.4: fuerce `kotlin-stdlib:2.5.0` + `annotations:26.0.2-1` en `buildscript` (ver README raíz).

Guía completa: [README inglés](../README.md) y [docs-site](../docs-site/index.adoc).
