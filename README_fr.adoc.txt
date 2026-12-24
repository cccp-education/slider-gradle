= slider-gradle — Référence AsciiDoc héritée (consommateur)
:toc: left
:toclevels: 3
:source-highlighter: rouge
:icons: font
:lang: fr
:plugin-version: 0.0.28

++++
<p align="right">
  <a href="README.adoc.txt"><img src=".github/workflows/readmes/images/lang-en.svg" alt="English" width="64"/></a>
</p>
++++

image:https://img.shields.io/badge/Kotlin-2.5.0-7F52FF?logo=kotlin[Kotlin]
image:https://img.shields.io/badge/Gradle-9.9.4-02303A?logo=gradle[Gradle]
image:https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk[Java]
image:https://img.shields.io/badge/License-Apache%202.0-blue.svg[License]

NOTE: Référence AsciiDoc héritée, alignée sur le plugin `{plugin-version}`. La
documentation canonique est `README.md` (guide consommateur) et
`slider-plugin/docs-site/` (documentation utilisateur).

== Description

`education.cccp.slider` compile des sources AsciiDoc en présentations HTML
Reveal.js via un pipeline Gradle reproductible : moteur `asciidoc-kernel`
embarqué (converter + runtime Reveal.js 5.2.1, aucune gem Ruby, aucun JRuby),
rendu incrémental par deck, 22 langues (RTL `ar`/`ur`/`fa`), lint d'auteur,
export professionnel, hub riche, déploiement multi-cible, boucle de dev locale
(`sliderDev`, starter kits, extension VS Code locale) et pipeline d'écriture
RAG + LLM strictement optionnel (BYOK via `codebase-gradle`).

== Version actuelle : {plugin-version}

* Groupe `education.cccp`, id plugin `education.cccp.slider`.
* Publié sur Maven Central + Gradle Plugin Portal (tag `v{plugin-version}`,
  train workspace `0.0.260`).

== Prérequis

* JDK 25 (toolchain ; garde runtime Java 23+).
* Gradle 9.9.4+ (wrapper recommandé).
* Node.js / npx uniquement pour les tâches opt-in Playwright/preview
  (`com.github.node-gradle.node`).
* Chromium via Playwright uniquement pour l'export PDF/PNG/handout.
* Docker uniquement pour le pipeline RAG pgvector optionnel.
* Aucun accès internet requis pour le rendu (`asciidoc-kernel` embarque tout).

[IMPORTANT]
====
Gradle 9.9.4 épingle `org.jetbrains:annotations` `strictly 13.0` alors que le
classpath du plugin tire `26.0.2-1`. Ajoutez le bloc `buildscript` de force
ci-dessous (même workaround que `bakery-gradle`).
====

== Configuration minimale du consommateur

=== gradle/libs.versions.toml
[source,toml,subs="attributes+"]
----
[versions]
slider = "{plugin-version}"

[plugins]
slider = { id = "education.cccp.slider", version.ref = "slider" }
----

=== settings.gradle.kts
[source,kotlin]
----
pluginManagement.repositories {
    mavenLocal()
    mavenCentral()
    gradlePluginPortal()
}
rootProject.name = "mes-presentations"
----

=== build.gradle.kts
[source,kotlin]
----
buildscript {
    configurations.all {
        resolutionStrategy {
            force("org.jetbrains.kotlin:kotlin-stdlib:2.5.0")
            force("org.jetbrains:annotations:26.0.2-1")
        }
    }
}

plugins { alias(libs.plugins.slider) }

slider {
    configPath = file("slides-context.yml").absolutePath // optionnel
    language = "fr"
    supportedLanguages = "fr,en,ar"
    dashboard = false                       // hub opt-in
    export {
        formats.set(listOf("html", "pdf", "png", "pptx", "handout", "single", "zip"))
        printTheme.set("print")             // print | high-contrast
    }
    ai {
        enabled.set(false)                  // IA/RAG strictement opt-in
        provider.set("ollama")
    }
}
----

== Cascade de configuration

Précédence : CLI / `gradle.properties` > DSL `slider {}` > YAML > défaut.
Le plugin n'écrit **aucun fichier** à `apply`, sans `afterEvaluate`, et
enregistre ses tâches paresseusement (Configuration Cache + Isolated Projects
supportés).

[cols="2,2,2", options="header"]
|===
| DSL / CLI | Propriété (`-P`) | Défaut

| `configPath` | `managed_config_path` | vide (config neutre ; `srcPath` par défaut `docs/asciidocRevealJs`)
| `language` | `language` | `en`
| `supportedLanguages` | `supportedLanguages` | 22 langues du catalogue
| `dashboard` | `slider.dashboard` (legacy `deck.dashboard`) | `false`
| `deployRepo/Branch/Username` | `slider.deploy.repo/.branch/.username` | YAML `pushSlides`
| `endpointUrl` | `slider.endpointUrl` | vide (neutre)
| `export.formats` / `export.printTheme` | `deck.exportFormats` / `deck.printTheme` | 7 formats / `print`
| `ai.enabled` / `ai.provider` | `slider.ai` / `ai.provider` | `false` / `ollama`
| — | `slider.deploy.target` (`pages`,`netlify`,`cloudflare`,`s3`) + `targetId`, `baseUrl`, `prefix`, `tokenEnv`, `preview`, `dryRun` | `pages`
| — | `slider.dev.port`, `slider.dev.host` | `8080`, `127.0.0.1`
| — | `slider.lintCheck` | `false`
| `reportTasks` | `slider.reportTasks` | `false`
|===

Un chemin YAML configuré mais absent ou malformé échoue explicitement
(fail-fast). Un `configPath` vide utilise la configuration neutre.

== Sécurité

* Tokens **env-only** : `GITHUB_TOKEN` / `GH_TOKEN` (pages) ;
  `NETLIFY_AUTH_TOKEN`, `CLOUDFLARE_API_TOKEN`, `AWS_SECRET_ACCESS_KEY`
  (ou `slider.deploy.tokenEnv`) pour les cibles multi-plateformes.
* Le YAML **n'accepte plus de champ `password`** ; ne jamais commiter de token.
* `deploySlides` est fail-loud (`GradleException` sur toute erreur) ; les
  secrets sont rédigés dans les messages d'échec.

== Initialisation

Le plugin ne scaffolde jamais à `apply`. Tâches explicites :

[source,bash]
----
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew listDeckTemplates          # basic, workshop, showcase, talk
./gradlew newDeck -PdeckName="mon-talk" -PdeckTemplate=workshop -PdeckTitle="Mon talk"
----

`initSlides` n'écrase jamais le contenu existant. `newDeck`/`initDeck` refusent
d'écraser sans `-PdeckForce=true` ; sur console ils peuvent demander les
valeurs manquantes.

== Tâches

=== Construction / auteur

* `initSlides` — scaffold explicite.
* `newDeck` / `initDeck`, `listDeckTemplates` — authoring par starter kits.
* `asciidoctorRevealJs` — compile `.adoc` → HTML (incrémental par deck,
  `build/slider/render-stamps`).
* `generateDashboard` — hub riche typé/cacheable (opt-in `dashboard=true`) :
  `index.html`, `slides.json`, `feed.xml`, `lang-<code>.html`, `print.css`.
* `cleanBuild` — supprime les artefacts générés (explicite, hors chemin nominal).
* `listThemes` — thèmes embarqués + projet (`build/slider/themes.json`).
* `generateRevealUiMessages` — bundles de messages UI Reveal (22 langues).

=== Boucle de dev / VS Code

* `sliderDev` — serveur local + hot reload SSE + page de sélection multi-decks
  (`/?deck=<nom>`) + lien de partage/QR (`/__slider_dev/qr.svg`) ; port/hôte via
  `-Pslider.dev.port`/`-Pslider.dev.host` ; watch et rebuild des decks changés.
* `scaffoldVscode` — `.vscode/tasks.json`, snippets, extensions et l'extension
  locale `slider-extension/` (preview `sliderDev`, outline des titres,
  diagnostics lint).
* `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest` — opt-in
  Node/Playwright (`com.github.node-gradle.node`).

=== Vérification / lint

* `lintDeck` — lint d'auteur consultatif (includes/images/liens/xref cassés,
  ancres dupliquées, warnings Asciidoctor, alt manquant, budget de contenu,
  contraste WCAG, audit de rendu) → `build/slider/deck-lint.{txt,json}` ;
  strict avec `-Pdeck.lintStrict=true` ; opt-in `check` avec
  `-Pslider.lintCheck=true`.
* `validateDeck` — mêmes règles, strict (échoue sur tout finding).
* `auditDeckRender` — audit HTML rendu structure/a11y/budget
  (`build/slider/render-audit.txt`) ; strict avec `-Pdeck.renderAuditStrict=true`.
* `smokeTest` — smoke de livrable (22 langues + RTL) →
  `build/smoke/report.json`, hors `check`.

=== Export

`exportDeck` écrit dans `build/slider/export/` : `html/`, `pdf/`, `png/`,
`pptx/` (Open XML pur), `handout/` (HTML imprimable + PDF avec notes d'orateur,
thème `print`/`high-contrast`), `single/` (HTML autonome), `zip/` (ZIP PNG
déterministe), `export-report.txt` et `export-report.json` (déterministes).
Formats via `-Pdeck.exportFormats` (format inconnu → échec explicite) ; cascade
CLI > DSL `export {}` > défaut.

=== Déploiement

`deploySlides` cible `pages` (push JGit) ou `netlify`/`cloudflare`/`s3`
(clients ZIP HTTP / CLI), branches de preview `preview/<branch>`, dry-run
(`-Pslider.deploy.dryRun=true`, target id validé même en dry-run), rapport
déterministe `build/slider/deploy-report.{txt,json}`, garde d'id sûr et
rédaction des secrets. `dashboard=true` inclut les fichiers du hub dans le push.

=== Traduction / variantes

`translateDeck` (22 langues, IA opt-in), `scanDeckDefects` /
`repairDeckDefects`, `scanDeckRefusals` / `reopenDeckRefusals`,
`scanIncompleteDecks` / `reopenIncompleteDecks`.

=== IA (strictement opt-in)

`reindexRag`, `proposeDeckContext`, `generateDeck`, `generateDeckPipeline`
(graphe koog), fournisseurs `ollama` (défaut), `gemini`, `mistral`,
`huggingface` via le `LlmBuildService` de `codebase-gradle` ; les citations RAG
sont déterministes (`### source: <source>`). Désactivé sauf
`slider.ai=true` / `-Pslider.ai=true` ; valeurs inconnues → `ollama`.

== Convention de nommage

|===
| Fichier | Motif | Exemple

| Contexte de génération | `<slug>-deck-context.yml` | `kotlin-inline-functions-deck-context.yml`
| Deck généré | `<slug>_<lang>-deck.adoc` | `kotlin-inline-functions_en-deck.adoc`
| HTML compilé | `<slug>_<lang>-deck.html` | `kotlin-inline-functions_en-deck.html`
|===

== Build & publication

[source,bash]
----
./gradlew compileKotlin compileTestKotlin compileFunctionalTestKotlin
./gradlew ktlintCheck validatePlugins          # Local = Build
./gradlew publishToMavenLocal
./gradlew publishAggregationToCentralPortal    # Maven Central
./gradlew publishPlugins                       # Gradle Plugin Portal
----

Canal de publication : `-Pchannel=central` (défaut, Central + Portal depuis le
même tag/commit) ; `jitpack` est la projection legacy opt-in.

== Compatibilité

* Configuration Cache et Isolated Projects déclarés compatibles (`true`).
* Rendu en processus via `asciidoc-kernel` (aucun JRuby, aucun
  `asciidoctor-gradle`) ; `-Prevealjs.engine=kmp` opte pour le moteur
  asciidoc-kmp expérimental avec dégradations déclarées.
* Node/Playwright opt-in ; aucun dépôt imposé aux consommateurs.

== Roadmap / limites

* PDF/PNG/handout PDF dépendent de la version de Chromium installée.
* `single` inline les actifs locaux ; les feuilles de style CDN restent des liens.
* `exportDeck` n'est pas caché par design (sorties dépendantes du navigateur).
* Tâches RAG : `--no-daemon` peut être requis sur bibliothèque ONNX froide.
* Tout delta suivant exige `0.0.29`.

== Licence

Apache License 2.0 — voir `LICENCE`.
