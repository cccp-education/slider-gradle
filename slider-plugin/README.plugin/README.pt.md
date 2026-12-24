<!-- traduzido de README.md rev 0.0.28 -->
# slider-gradle — Internos do plugin

- **Versão**: `0.0.28` (derivada de `ws.versions.slider.plugin`) · **Grupo**: `education.cccp` · **ID do plugin**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · convenções `education.cccp.build.*` `0.0.55`
- **Renderização**: `asciidoc-kernel` `0.1.7` · **Base LLM**: `codebase-gradle` `0.0.19`
- **Cobertura**: gate Kover ≥ 85 % (`check` + CI)

Idiomas: **Português** | [English](../README.md)

## Contratos principais

- Sem efeitos colaterais em `apply`: scaffold via `initSlides`; sem `afterEvaluate`.
- Cascata CLI / `gradle.properties` > DSL > YAML > padrão; YAML **fail-fast** quando um caminho é configurado.
- Segredos **apenas por ambiente** (`DeployToken`: `GITHUB_TOKEN` e depois `GH_TOKEN`); `deploySlides` fail-loud; alvos `pages`/`netlify`/`cloudflare`/`s3`, previews `preview/<branch>`, `dryRun`, relatório determinístico, guardas de id (validadas também em dry-run) e redação de segredos.
- Tarefas tipadas e cacheáveis: `GenerateDashboardTask` (hub rico: RSS, páginas por idioma, `print.css`), `RenderRevealJsTask` com selos SHA-256 por deck (`build/slider/render-stamps`).
- DSL tipado: `slider { export { formats; printTheme } }` e `slider { ai { enabled; provider } }`; `exportDeck` produz `html,pdf,png,pptx,handout,single,zip` + `export-report.{txt,json}`.
- Lint: `lintDeck` (consultivo) / `validateDeck` (estrito), relatório JSON lido pela extensão VS Code local; opt-in `check` via `-Pslider.lintCheck=true`.
- Loop de desenvolvimento: `sliderDev` (SSE, seleção multi-deck, link/QR), `newDeck`/`initDeck` (4 starter kits), `scaffoldVscode` (+ extensão local `slider-extension`).
- Opt-in: IA/RAG (`slider.ai`), Node/Playwright (`com.github.node-gradle.node`), relatórios Firefox (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` por padrão).
- Versão derivada do catálogo workspace `0.0.260` + guarda `SliderVersionAlignmentTest`.
- Consumidores Gradle 9.9.4: force `kotlin-stdlib:2.5.0` + `annotations:26.0.2-1` em `buildscript` (ver README raiz).

Guia completo: [README inglês](../README.md) e [docs-site](../docs-site/index.adoc).
