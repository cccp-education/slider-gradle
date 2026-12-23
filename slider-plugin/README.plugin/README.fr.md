<!-- traduit depuis README.md rev 0.0.27 -->
# slider-gradle — Internes du plugin

- **Version** : `0.0.27` (dérivée de `ws.versions.slider.plugin`) · **Groupe** : `education.cccp` · **ID plugin** : `education.cccp.slider`
- **Toolchain** : Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · conventions `education.cccp.build.*` `0.0.55`
- **Rendu** : `asciidoc-kernel` `0.1.7` · **Socle LLM** : `codebase-gradle` `0.0.19`
- **Couverture** : gate Kover ≥ 85 % (`check` + CI)

Langues : **Français** | [English](../README.md)

## Contrats clés

- Aucun effet de bord dans `apply` : scaffold via `initSlides` ; pas d'`afterEvaluate`.
- Cascade CLI / `gradle.properties` > DSL > YAML > défaut ; configuration YAML **fail-fast**.
- Secrets **env-only** (`DeployToken` : `GITHUB_TOKEN` puis `GH_TOKEN`), `deploySlides` fail-loud.
- Tâches typées cacheables : `GenerateDashboardTask`, `RenderRevealJsTask` avec stamps SHA-256 par deck (`build/slider/render-stamps`).
- Opt-in : Node/Playwright (`com.github.node-gradle.node`), rapports Firefox (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` par défaut).
- Version dérivée du catalogue workspace + garde `SliderVersionAlignmentTest`.

Guide complet : [README anglais](../README.md) et [docs-site](../docs-site/index.adoc).
