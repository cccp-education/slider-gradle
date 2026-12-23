<!-- переведено из README.md rev 0.0.27 -->
# slider-gradle — Внутренности плагина

- **Версия**: `0.0.27` (из `ws.versions.slider.plugin`) · **Группа**: `education.cccp` · **ID плагина**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · конвенции `education.cccp.build.*` `0.0.55`
- **Рендеринг**: `asciidoc-kernel` `0.1.7` · **LLM-основа**: `codebase-gradle` `0.0.19`
- **Покрытие**: порог Kover ≥ 85 % (`check` + CI)

Языки: **Русский** | [English](../README.md)

## Ключевые контракты

- Никаких побочных эффектов в `apply`: scaffolding через `initSlides`; без `afterEvaluate`.
- Каскад CLI / `gradle.properties` > DSL > YAML > по умолчанию; YAML-конфигурация **fail-fast**.
- Секреты **только из окружения** (`DeployToken`: `GITHUB_TOKEN`, затем `GH_TOKEN`); `deploySlides` fail-loud.
- Типизированные кэшируемые задачи: `GenerateDashboardTask`, `RenderRevealJsTask` со SHA-256 штампами по колодам (`build/slider/render-stamps`).
- Opt-in: Node/Playwright (`com.github.node-gradle.node`), отчёты Firefox (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` по умолчанию).
- Версия из workspace-каталога + `SliderVersionAlignmentTest`.

Полное руководство: [английский README](../README.md) и [docs-site](../docs-site/index.adoc).
