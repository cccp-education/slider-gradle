<!-- traduzido de README.md rev 0.0.27 -->
# slider-gradle — Internos do plugin

- **Versão**: `0.0.27` (derivada de `ws.versions.slider.plugin`) · **Grupo**: `education.cccp` · **ID do plugin**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · convenções `education.cccp.build.*` `0.0.55`
- **Renderização**: `asciidoc-kernel` `0.1.7` · **Base LLM**: `codebase-gradle` `0.0.19`
- **Cobertura**: gate Kover ≥ 85 % (`check` + CI)

Idiomas: **Português** | [English](../README.md)

## Contratos principais

- Sem efeitos colaterais em `apply`: scaffold via `initSlides`; sem `afterEvaluate`.
- Cascata CLI / `gradle.properties` > DSL > YAML > padrão; configuração YAML **fail-fast**.
- Segredos **apenas por ambiente** (`DeployToken`: `GITHUB_TOKEN` e depois `GH_TOKEN`); `deploySlides` fail-loud.
- Tarefas tipadas e cacheáveis: `GenerateDashboardTask`, `RenderRevealJsTask` com selos SHA-256 por deck (`build/slider/render-stamps`).
- Opt-in: Node/Playwright (`com.github.node-gradle.node`), relatórios Firefox (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` por padrão).
- Versão derivada do catálogo workspace + guarda `SliderVersionAlignmentTest`.

Guia completo: [README inglês](../README.md) e [docs-site](../docs-site/index.adoc).
