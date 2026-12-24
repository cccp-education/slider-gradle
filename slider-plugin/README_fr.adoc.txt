= slider-plugin — Référence AsciiDoc héritée (développeur)
:toc: left
:toclevels: 3
:source-highlighter: rouge
:icons: font
:lang: fr
:plugin-version: 0.0.28

++++
<p align="right">
  <a href="README.adoc.txt"><img src="../.github/workflows/readmes/images/lang-en.svg" alt="English" width="64"/></a>
</p>
++++

image:https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?logo=kotlin[Kotlin]
image:https://img.shields.io/badge/Gradle-9.9.4-02303A?logo=gradle[Gradle]
image:https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk[Java]
image:https://img.shields.io/badge/License-Apache%202.0-blue.svg[License]

NOTE: Référence AsciiDoc développeur héritée, alignée sur `{plugin-version}`.
La documentation canonique est `README.md` (internes) et `docs-site/`
(utilisateurs).

== Description

`education.cccp.slider` (groupe `education.cccp`, id `education.cccp.slider`)
compile des decks AsciiDoc en HTML Reveal.js via le moteur `asciidoc-kernel`
embarqué (N1), avec 22 langues (N0 `i18n-contracts` `LanguageCatalog`), lint,
export professionnel, hub riche, déploiement multi-cible, boucle de dev locale
et pipeline RAG/LLM optionnel résolu via `codebase-gradle` (N1
`LlmBuildService`, BYOK). Version actuelle : `{plugin-version}` (Central +
Portal, tag `v{plugin-version}`, train workspace `0.0.260`).

== Prérequis

* JDK 25 (toolchain ; garde runtime Java 23+).
* Gradle 9.9.4 (wrapper 9.9.4).
* Node/Playwright opt-in (`com.github.node-gradle.node`).
* Docker uniquement pour le pipeline RAG pgvector optionnel.

[IMPORTANT]
====
Les consommateurs Gradle 9.9.4 doivent forcer `kotlin-stdlib:2.5.0` et
`org.jetbrains:annotations:26.0.2-1` dans `buildscript` (documenté dans le
README racine / quickstart docs-site).
====

== Structure des modules

[source]
----
slider-plugin/
├── build.gradle.kts               # définition plugin, publication, tests, Kover
├── settings.gradle.kts            # nmcp, catalogue ws par canal (0.0.260)
├── gradle/libs.versions.toml      # catalogue local (version dérivée de ws)
└── src/
    ├── main/kotlin/slider/
    │   ├── SliderPlugin.kt        # orchestrateur fin (aucun scaffold, pas d'afterEvaluate)
    │   ├── Slides.kt              # constantes de noms de tâches
    │   ├── ai/                    # pont LlmBuildService, tâches RAG, AiOptIn
    │   ├── config/                # loader YAML fail-fast + résolveur de cascade
    │   ├── content/               # modèle de contenu + layout/overflow
    │   ├── dev/                   # sliderDev : serveur HTTP, SSE, watcher, partage/QR
    │   ├── export/                # exportDeck : HTML/PDF/PNG/PPTX/handout/single/ZIP + rapport
    │   ├── extension/             # DSL SliderExtension (export{}, ai{}, deploy*, dashboard, ...)
    │   ├── i18n/                  # messages UI (LanguageCatalog N0)
    │   ├── lint/                  # lintDeck/validateDeck + warnings Asciidoctor + rapport JSON
    │   ├── pipeline/              # graphe koog DeckPipelineGraph
    │   ├── playwright/            # tâches Node/Playwright opt-in (withId)
    │   ├── prerequisite/          # garde runtime Java
    │   ├── repository/            # deploySlides : tokens env, JGit pages, netlify/cloudflare/s3, rapport, gardes
    │   ├── revealjs/              # RenderRevealJsTask (cacheable/stamps), GenerateDashboardTask (hub riche), audit, smoke
    │   ├── scaffold/              # initSlides, newDeck/initDeck starter kits, scaffoldVscode + extension locale
    │   ├── theme/                 # listThemes + contrat @theme
    │   ├── translate/             # traducteur legacy (déprécié)
    │   ├── translation/           # pipeline de traduction des decks + maintenance variantes
    │   └── wiring/                # wiring optionnel (non appliqué par défaut)
    ├── test/                      # JUnit5 + Cucumber (features/steps) + unitaire
    └── functionalTest/            # tests fonctionnels GradleTestKit
----

== Contrats clés

* **Aucun effet de bord dans `apply`** : pas de scaffold, pas d'`afterEvaluate` ;
  tâches enregistrées paresseusement ; Configuration Cache + Isolated Projects
  déclarés compatibles.
* **Cascade** : CLI / `gradle.properties` > DSL > YAML > défaut ; YAML fail-fast
  quand un chemin est configuré (absent/malformé/champ inconnu).
* **Secrets env-only** : `DeployToken` (`GITHUB_TOKEN`, repli `GH_TOKEN`) ;
  autres cibles `NETLIFY_AUTH_TOKEN`, `CLOUDFLARE_API_TOKEN`,
  `AWS_SECRET_ACCESS_KEY` (ou `slider.deploy.tokenEnv`) ; aucun `password` dans
  le YAML ; `deploySlides` fail-loud ; rédaction des secrets.
* **Tâches typées cacheables** : `GenerateDashboardTask` (hub riche),
  `RenderRevealJsTask` (`@CacheableTask`, stamps SHA-256 par deck dans
  `build/slider/render-stamps`) ; `cleanBuild` hors chemin nominal.
* **DSL typé** : `slider { export { formats; printTheme } }` et
  `slider { ai { enabled; provider } }` (surcharges `Action`) ; `exportDeck`
  passe après `generateDashboard` quand le hub est activé.
* **Export** : `html,pdf,png,pptx,handout,single,zip`, `export-report.{txt,json}`
  déterministe ; format inconnu → échec explicite.
* **Deploy** : `pages`/`netlify`/`cloudflare`/`s3`, `preview/<branch>`,
  `dryRun`, rapport déterministe `deploy-report.{txt,json}`, garde d'id sûr
  (validée même en dry-run). Multi-cible fonctionne sans fichier YAML.
* **Lint** : `lintDeck` consultatif / `validateDeck` strict ; rapport JSON lu
  par l'extension VS Code locale ; opt-in `check` via `-Pslider.lintCheck=true`.
* **Hub riche** : scan récursif excluant les fragments `_` ; métadonnées
  (titre/description/langue/date/tags/vignette), regroupement variantes,
  recherche tags/langue + tri, `feed.xml`, `lang-<code>.html`, `print.css`.
* **Boucle de dev** : `sliderDev` (SSE, page de sélection excluant les sidecars
  du hub, lien/QR via ZXing), `newDeck`/`initDeck` (4 starter kits),
  `scaffoldVscode` (5 fichiers dont l'extension locale `slider-extension`).
* **IA/RAG** : strictement opt-in (`slider.ai=false` défaut), résolution des
  fournisseurs via `codebase-gradle`, trace de citations RAG déterministe,
  prompts golden.
* **Version dérivée** de `ws.versions.slider.plugin` + garde
  `SliderVersionAlignmentTest`.

== Dépendances

Dépendances runtime clés : `education.cccp:asciidoc-kernel` `0.1.7` (renderer
engine-neutre avec converter + runtime Reveal.js 5.2.1 embarqués),
`com.microsoft.playwright:playwright` `1.52.0`, `com.google.zxing:core`
`3.5.3`, JGit `7.8.0`, Jackson `2.21.2`, Arrow `2.3.0`, langchain4j `1.22.0`,
koog `1.3.0`, docker-java `3.7.0`, testcontainers `1.21.4` ; pile de test
JUnit5 + AssertJ `3.27.7` + Mockito Kotlin `6.2.3` + Cucumber `7.34.3`.

== Build, tests, publication

[source,bash]
----
./gradlew compileKotlin compileTestKotlin compileFunctionalTestKotlin ktlintCheck validatePlugins
./gradlew publishToMavenLocal
./gradlew publishAggregationToCentralPortal --no-daemon   # Maven Central (nmcp)
./gradlew publishPlugins                                  # Gradle Plugin Portal
----

Local = Build, Tests = CI. `.github/workflows/full-tests.yml` (manuel
`workflow_dispatch`) exécute : unit, matrice compat
(Linux/macOS/Windows × JDK 25), 7 shards BDD, 3 shards fonctionnels, smoke
livrable, gate de couverture ; Chromium réel préparé par
`ci/playwright-fixtures.sh`.

== Compatibilité

Configuration Cache et Isolated Projects déclarés compatibles (`true`). Le
rendu tourne en processus via `asciidoc-kernel` (aucun JRuby, aucun
`asciidoctor-gradle`) ; `-Prevealjs.engine=kmp` est le moteur expérimental
opt-in.

== Limites

* PDF/PNG/handout PDF dépendent de la version de Chromium installée.
* `single` conserve les feuilles de style CDN externes comme liens.
* `exportDeck` n'est volontairement pas caché.
* Tout delta suivant exige `0.0.29`.

== Licence

Apache License 2.0 — voir `../LICENCE`.
