<!-- traduit depuis README.md rev 0.0.28 -->
# slider-gradle — Internes du plugin

- **Version** : `0.0.28` (dérivée de `ws.versions.slider.plugin`) · **Groupe** : `education.cccp` · **ID plugin** : `education.cccp.slider`
- **Toolchain** : Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · conventions `education.cccp.build.*` `0.0.55`
- **Rendu** : `asciidoc-kernel` `0.1.7` · **Socle LLM** : `codebase-gradle` `0.0.19`
- **Couverture** : gate Kover ≥ 85 % (`check` + CI)

Langues : **Français** | [English](../README.md)

## Contrats clés

- Aucun effet de bord dans `apply` : scaffold via `initSlides` ; pas d'`afterEvaluate`.
- Cascade CLI / `gradle.properties` > DSL > YAML > défaut ; YAML **fail-fast** quand un chemin est configuré.
- Secrets **env-only** (`DeployToken` : `GITHUB_TOKEN` puis `GH_TOKEN`), `deploySlides` fail-loud ; cibles `pages`/`netlify`/`cloudflare`/`s3`, previews `preview/<branch>`, `dryRun`, rapport déterministe, gardes d'id (validées aussi en dry-run) et rédaction des secrets.
- Tâches typées cacheables : `GenerateDashboardTask` (hub riche : RSS, pages par langue, `print.css`), `RenderRevealJsTask` avec stamps SHA-256 par deck (`build/slider/render-stamps`).
- DSL typé : `slider { export { formats; printTheme } }` et `slider { ai { enabled; provider } }` ; `exportDeck` produit `html,pdf,png,pptx,handout,single,zip` + `export-report.{txt,json}`.
- Lint : `lintDeck` (consultatif) / `validateDeck` (strict), rapport JSON lu par l'extension VS Code locale ; opt-in `check` via `-Pslider.lintCheck=true`.
- Boucle de dev : `sliderDev` (SSE, sélection multi-decks, partage live/QR), `newDeck`/`initDeck` (4 starter kits), `scaffoldVscode` (+ extension locale `slider-extension`).
- Opt-in : IA/RAG (`slider.ai`), Node/Playwright (`com.github.node-gradle.node`), rapports Firefox (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` par défaut).
- Version dérivée du catalogue workspace `0.0.260` + garde `SliderVersionAlignmentTest`.
- Consommateurs Gradle 9.9.4 : force `kotlin-stdlib:2.5.0` + `annotations:26.0.2-1` dans `buildscript` (documenté dans le README racine).

Guide complet : [README anglais](../README.md) et [docs-site](../docs-site/index.adoc).
