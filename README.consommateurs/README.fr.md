<!-- traduit depuis README.md rev 0.0.28 -->
# slider-gradle — Guide du consommateur

> Plugin Gradle qui compile des sources AsciiDoc en présentations HTML Reveal.js, avec un pipeline d'écriture RAG + LLM optionnel.

- **Version** : `0.0.28` · **Groupe** : `education.cccp` · **ID plugin** : `education.cccp.slider`
- **Toolchain** : Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **Rendu** : `asciidoc-kernel` `0.1.7` · **Socle LLM** : `codebase-gradle` `0.0.19`
- **Build** : `./gradlew asciidoctorRevealJs` · **Tests** : `test` + `functionalTest` + `cucumberTest`
- **Couverture** : gate Kover ≥ 85 % (câblée dans `check` et la CI)

Langues : **Français** | [English](../README.md)

## Démarrage rapide

Sur Gradle 9.9.4, ajouter le bloc `buildscript` de force (`kotlin-stdlib:2.5.0`,
`annotations:26.0.2-1`) documenté dans le [README anglais](../README.md) — sinon
la résolution échoue sur `org.jetbrains:annotations strictly 13.0`.

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.28"
    // Opt-in Node/Playwright : id("com.github.node-gradle.node")
}
```

Le plugin n'a **aucun effet de bord** à l'application (`apply`). Le scaffold est explicite :

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # rendu HTML (incrémental par deck)
./gradlew sliderDev                  # serveur local + hot reload SSE + lien/QR
./gradlew newDeck -PdeckName=mon-sujet -PdeckTemplate=workshop
```

Configuration en cascade CLI / `gradle.properties` > DSL > YAML > défaut :
`configPath` (`managed_config_path`), `language`, `supportedLanguages`,
`dashboard` (`slider.dashboard`, défaut `false`), `deployRepo/Branch/Username`
(`slider.deploy.*`, legacy `deck.deploy*`), `endpointUrl` (`slider.endpointUrl`,
défaut vide neutre), `export { formats; printTheme }` (`deck.exportFormats`,
`deck.printTheme`), `ai { enabled; provider }` (`slider.ai`, `ai.provider`),
`slider.lintCheck`, `slider.reportTasks` (défaut `false`).

## Sécurité et déploiement

- Tokens **env-only** : `GITHUB_TOKEN` puis `GH_TOKEN` (pages) ;
  `NETLIFY_AUTH_TOKEN`, `CLOUDFLARE_API_TOKEN`, `AWS_SECRET_ACCESS_KEY` (ou
  `slider.deploy.tokenEnv`) pour les cibles multi-plateformes ; aucun `password`
  dans le YAML.
- `deploySlides` échoue bruyamment (`GradleException`) sur toute erreur.
- Cibles `pages`/`netlify`/`cloudflare`/`s3`, `preview/<branche>`,
  `-Pslider.deploy.dryRun=true` (valide la cible sans effet de bord), rapport
  `build/slider/deploy-report.{txt,json}`, secrets rédigés.
- Configuration YAML **fail-fast** quand un chemin est configuré ; sans
  `configPath`, la configuration neutre est utilisée (déploiement multi-cible
  possible sans YAML).
- `dashboard` est **opt-in** (`false` par défaut) ; `generateDashboard` est typée/cacheable.
- Node/Playwright sont **opt-in** : appliquer `com.github.node-gradle.node` pour obtenir `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest`.

## Tâches principales

`initSlides`, `newDeck`/`initDeck`, `listDeckTemplates`, `asciidoctorRevealJs`,
`cleanBuild` (hors chemin nominal), `generateDashboard`, `sliderDev`,
`deploySlides`, `exportDeck` (html, pdf, png, pptx, handout, single, zip),
`listThemes`, `scaffoldVscode` (extension locale `slider-extension`),
`lintDeck`/`validateDeck`, `auditDeckRender`, `smokeTest`,
`generateRevealUiMessages`, `reindexRag`, `proposeDeckContext`, `generateDeck`,
`generateDeckPipeline`, `translateDeck`,
`scanDeckDefects`/`repairDeckDefects`, `scanDeckRefusals`/`reopenDeckRefusals`,
`scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`).

22 langues supportées (`LanguageCatalog` N0, RTL `ar`/`ur`/`fa`).
Documentation complète : [docs-site](../slider-plugin/docs-site/index.adoc) et [README anglais](../README.md).
