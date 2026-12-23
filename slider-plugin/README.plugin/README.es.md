<!-- traducido desde README.md rev 0.0.27 -->
# slider-gradle — Internos del plugin

- **Versión**: `0.0.27` (derivada de `ws.versions.slider.plugin`) · **Grupo**: `education.cccp` · **ID del plugin**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · convenciones `education.cccp.build.*` `0.0.55`
- **Renderizado**: `asciidoc-kernel` `0.1.7` · **Base LLM**: `codebase-gradle` `0.0.19`
- **Cobertura**: gate Kover ≥ 85 % (`check` + CI)

Idiomas: **Español** | [English](../README.md)

## Contratos clave

- Sin efectos secundarios en `apply`: scaffold mediante `initSlides`; sin `afterEvaluate`.
- Cascada CLI / `gradle.properties` > DSL > YAML > defecto; configuración YAML **fail-fast**.
- Secretos **solo por entorno** (`DeployToken`: `GITHUB_TOKEN` y luego `GH_TOKEN`); `deploySlides` fail-loud.
- Tareas tipadas y cacheables: `GenerateDashboardTask`, `RenderRevealJsTask` con sellos SHA-256 por deck (`build/slider/render-stamps`).
- Opt-in: Node/Playwright (`com.github.node-gradle.node`), informes Firefox (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` por defecto).
- Versión derivada del catálogo workspace + guarda `SliderVersionAlignmentTest`.

Guía completa: [README inglés](../README.md) y [docs-site](../docs-site/index.adoc).
