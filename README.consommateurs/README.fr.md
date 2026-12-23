<!-- traduit depuis README.md rev 0.0.27 -->
# slider-gradle — Guide du consommateur

> Plugin Gradle qui compile des sources AsciiDoc en présentations HTML Reveal.js, avec un pipeline d'écriture RAG + LLM optionnel.

- **Version** : `0.0.27` · **Groupe** : `education.cccp` · **ID plugin** : `education.cccp.slider`
- **Toolchain** : Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **Rendu** : `asciidoc-kernel` `0.1.7` · **Socle LLM** : `codebase-gradle` `0.0.19`
- **Build** : `./gradlew asciidoctorRevealJs` · **Tests** : `test` + `functionalTest` + `cucumberTest`
- **Couverture** : gate Kover ≥ 85 % (câblée dans `check` et la CI)

Langues : **Français** | [English](../README.md)

## Démarrage rapide

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.27"
    // Opt-in Node/Playwright : id("com.github.node-gradle.node")
}
```

Le plugin n'a **aucun effet de bord** à l'application (`apply`). Le scaffold est explicite :

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # rendu HTML (incrémental par deck)
```

Configuration en cascade CLI / `gradle.properties` > DSL > YAML > défaut :
`configPath` (`managed_config_path`), `language`, `supportedLanguages`,
`dashboard` (`slider.dashboard`, défaut `false`), `deployRepo/Branch/Username`
(`slider.deploy.*`, legacy `deck.deploy*`), `endpointUrl` (`slider.endpointUrl`,
défaut vide neutre), `slider.reportTasks` (défaut `false`).

## Sécurité et déploiement

- Token **env-only** : `GITHUB_TOKEN` puis `GH_TOKEN` ; aucun `password` dans le YAML.
- `deploySlides` échoue bruyamment (`GradleException`) sur toute erreur.
- Configuration YAML **fail-fast** : chemin vide, fichier absent ou YAML malformé échoue explicitement.
- `dashboard` est **opt-in** (`false` par défaut) ; `generateDashboard` est typée/cacheable.
- Node/Playwright sont **opt-in** : appliquer `com.github.node-gradle.node` pour obtenir `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest`.

## Tâches principales

`initSlides`, `asciidoctorRevealJs`, `cleanBuild` (hors chemin nominal),
`generateDashboard`, `deploySlides`, `exportDeck`, `listThemes`,
`scaffoldVscode`, `auditDeckRender`, `smokeTest`, `generateRevealUiMessages`,
`reindexRag`, `proposeDeckContext`, `generateDeck`, `generateDeckPipeline`,
`translateDeck`, `scanDeckDefects`/`repairDeckDefects`,
`scanDeckRefusals`/`reopenDeckRefusals`, `scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`).

22 langues supportées (`LanguageCatalog` N0, RTL `ar`/`ur`/`fa`).
Documentation complète : [docs-site](../slider-plugin/docs-site/index.adoc) et [README anglais](../README.md).
