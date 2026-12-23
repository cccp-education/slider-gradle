<!-- README.md rev 0.0.27 سے ترجمہ شدہ -->
# slider-gradle — صارف گائیڈ

> Gradle پلگ ان جو AsciiDoc ذرائع کو Reveal.js HTML پیشکشوں میں کمپائل کرتا ہے، ساتھ میں اختیاری RAG + LLM تحریری پائپ لائن۔

- **ورژن**: `0.0.27` · **گروپ**: `education.cccp` · **پلگ ان ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **رینڈرنگ**: `asciidoc-kernel` `0.1.7` · **LLM بنیاد**: `codebase-gradle` `0.0.19`
- **بلڈ**: `./gradlew asciidoctorRevealJs` · **ٹیسٹ**: `test` + `functionalTest` + `cucumberTest`
- **کوریج**: Kover گیٹ ≥ 85 % (`check` اور CI میں منسلک)

زبانیں: **اردو** | [English](../README.md)

## فوری آغاز

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.27"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

`apply` پر پلگ ان کا **کوئی ضمنی اثر نہیں** ہوتا۔ اسکیفولڈنگ ایک واضح ٹاسک ہے:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # HTML رینڈر (فی deck اضافی)
```

کنفیگریشن کاسکیڈ CLI / `gradle.properties` > DSL > YAML > ڈیفالٹ:
`configPath` (`managed_config_path`)، `language`، `supportedLanguages`،
`dashboard` (`slider.dashboard`، ڈیفالٹ `false`)، `deployRepo/Branch/Username`
(`slider.deploy.*`، legacy `deck.deploy*`)، `endpointUrl` (`slider.endpointUrl`،
ڈیفالٹ خالی)، `slider.reportTasks` (ڈیفالٹ `false`)۔

## سیکیورٹی اور ڈیپلائمنٹ

- ٹوکن **صرف ماحول سے**: `GITHUB_TOKEN` پھر `GH_TOKEN`؛ YAML میں کوئی `password` نہیں۔
- `deploySlides` کسی بھی خرابی پر `GradleException` کے ساتھ واضح ناکامی دیتا ہے۔
- YAML کنفیگریشن **fail-fast**: خالی راستہ، غائب فائل یا خراب YAML واضح خرابی دیتا ہے۔
- `dashboard` **opt-in** ہے (ڈیفالٹ `false`)؛ `generateDashboard` ٹائپڈ اور کیش ایبل ہے۔
- Node/Playwright **opt-in** ہیں: `serveSlides`، `previewDeck`، `installPlaywright`، `visualTest` کے لیے `com.github.node-gradle.node` لگائیں۔

## اہم ٹاسکس

`initSlides`، `asciidoctorRevealJs`، `cleanBuild` (معمولی راستے سے باہر)،
`generateDashboard`، `deploySlides`، `exportDeck`، `listThemes`،
`scaffoldVscode`، `auditDeckRender`، `smokeTest`، `generateRevealUiMessages`،
`reindexRag`، `proposeDeckContext`، `generateDeck`، `generateDeckPipeline`،
`translateDeck`، `scanDeckDefects`/`repairDeckDefects`،
`scanDeckRefusals`/`reopenDeckRefusals`، `scanIncompleteDecks`/`reopenIncompleteDecks`،
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`)۔

22 زبانیں معاون (`LanguageCatalog` N0، RTL `ar`/`ur`/`fa`)۔
مکمل دستاویزات: [docs-site](../slider-plugin/docs-site/index.adoc) اور [انگریزی README](../README.md)۔
