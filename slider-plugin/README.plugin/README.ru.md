<!-- переведено из README.md rev 0.0.28 -->
# slider-gradle — Внутренности плагина

- **Версия**: `0.0.28` (из `ws.versions.slider.plugin`) · **Группа**: `education.cccp` · **ID плагина**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · конвенции `education.cccp.build.*` `0.0.55`
- **Рендеринг**: `asciidoc-kernel` `0.1.7` · **LLM-основа**: `codebase-gradle` `0.0.19`
- **Покрытие**: порог Kover ≥ 85 % (`check` + CI)

Языки: **Русский** | [English](../README.md)

## Ключевые контракты

- Никаких побочных эффектов в `apply`: scaffolding через `initSlides`; без `afterEvaluate`.
- Каскад CLI / `gradle.properties` > DSL > YAML > по умолчанию; YAML **fail-fast** при заданном пути.
- Секреты **только из окружения** (`DeployToken`: `GITHUB_TOKEN`, затем `GH_TOKEN`); `deploySlides` fail-loud; цели `pages`/`netlify`/`cloudflare`/`s3`, превью `preview/<branch>`, `dryRun`, детерминированный отчёт, проверки id (в том числе в dry-run) и редакция секретов.
- Типизированные кэшируемые задачи: `GenerateDashboardTask` (богатый hub: RSS, страницы по языкам, `print.css`), `RenderRevealJsTask` со SHA-256 штампами по колодам (`build/slider/render-stamps`).
- Типизированный DSL: `slider { export { formats; printTheme } }` и `slider { ai { enabled; provider } }`; `exportDeck` выдаёт `html,pdf,png,pptx,handout,single,zip` + `export-report.{txt,json}`.
- Lint: `lintDeck` (советующий) / `validateDeck` (строгий), JSON-отчёт читается локальным расширением VS Code; opt-in `check` через `-Pslider.lintCheck=true`.
- Цикл разработки: `sliderDev` (SSE, выбор нескольких колод, ссылка/QR), `newDeck`/`initDeck` (4 стартовых набора), `scaffoldVscode` (+ локальное расширение `slider-extension`).
- Opt-in: AI/RAG (`slider.ai`), Node/Playwright (`com.github.node-gradle.node`), отчёты Firefox (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` по умолчанию).
- Версия из workspace-каталога `0.0.260` + `SliderVersionAlignmentTest`.
- Потребителям Gradle 9.9.4: force `kotlin-stdlib:2.5.0` + `annotations:26.0.2-1` в `buildscript` (см. корневой README).

Полное руководство: [английский README](../README.md) и [docs-site](../docs-site/index.adoc).
