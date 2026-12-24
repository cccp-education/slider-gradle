<!-- README.md rev 0.0.28 سے ترجمہ شدہ -->
# slider-gradle — صارف گائیڈ

> Gradle پلگ ان جو AsciiDoc ذرائع کو Reveal.js HTML پیشکشوں میں کمپائل کرتا ہے، ساتھ میں اختیاری RAG + LLM تحریری پائپ لائن۔

- **ورژن**: `0.0.28` · **گروپ**: `education.cccp` · **پلگ ان ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **رینڈرنگ**: `asciidoc-kernel` `0.1.7` · **LLM بنیاد**: `codebase-gradle` `0.0.19`
- **بلڈ**: `./gradlew asciidoctorRevealJs` · **ٹیسٹ**: `test` + `functionalTest` + `cucumberTest`
- **کوریج**: Kover گیٹ ≥ 85 % (`check` اور CI میں منسلک)

زبانیں: **اردو** | [English](../README.md)

## فوری آغاز

Gradle 9.9.4 پر [انگریزی README](../README.md) میں درج `buildscript` force بلاک
(`kotlin-stdlib:2.5.0`، `annotations:26.0.2-1`) شامل کریں — ورنہ
`org.jetbrains:annotations strictly 13.0` پر حل ناکام ہوتا ہے۔

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.28"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

`apply` پر پلگ ان کا **کوئی ضمنی اثر نہیں** ہوتا۔ اسکیفولڈنگ ایک واضح ٹاسک ہے:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # HTML رینڈر (فی deck اضافی)
./gradlew sliderDev                  # مقامی سرور + SSE ہاٹ ری لوڈ + شیئر لنک/QR
./gradlew newDeck -PdeckName=my-topic -PdeckTemplate=workshop
```

کنفیگریشن کاسکیڈ CLI / `gradle.properties` > DSL > YAML > ڈیفالٹ:
`configPath` (`managed_config_path`)، `language`، `supportedLanguages`،
`dashboard` (`slider.dashboard`، ڈیفالٹ `false`)، `deployRepo/Branch/Username`
(`slider.deploy.*`، legacy `deck.deploy*`)، `endpointUrl` (`slider.endpointUrl`،
ڈیفالٹ خالی)، `export { formats; printTheme }` (`deck.exportFormats`،
`deck.printTheme`)، `ai { enabled; provider }` (`slider.ai`، `ai.provider`)،
`slider.lintCheck`، `slider.reportTasks` (ڈیفالٹ `false`)۔

## سیکیورٹی اور ڈیپلائمنٹ

- ٹوکن **صرف ماحول سے**: `GITHUB_TOKEN` پھر `GH_TOKEN` (pages)؛ کثیر پلیٹ فارم
  اہداف کے لیے `NETLIFY_AUTH_TOKEN`، `CLOUDFLARE_API_TOKEN`،
  `AWS_SECRET_ACCESS_KEY` (یا `slider.deploy.tokenEnv`)؛ YAML میں کوئی `password` نہیں۔
- `deploySlides` کسی بھی خرابی پر `GradleException` کے ساتھ واضح ناکامی دیتا ہے۔
- اہداف `pages`/`netlify`/`cloudflare`/`s3`، پیش نظارہ برانچ `preview/<branch>`،
  `-Pslider.deploy.dryRun=true` (بغیر ضمنی اثر جانچ)، رپورٹ
  `build/slider/deploy-report.{txt,json}`، سیکرٹس کی ریداکشن۔
- YAML کنفیگریشن **fail-fast** (راستہ کنفیگر ہونے پر)؛ `configPath` نہ ہونے پر غیر جانبدار
  کنفیگریشن (بغیر YAML کثیر ہدف ڈیپلائمنٹ ممکن)۔
- `dashboard` **opt-in** ہے (ڈیفالٹ `false`)؛ `generateDashboard` ٹائپڈ اور کیش ایبل ہے۔
- Node/Playwright **opt-in** ہیں: `serveSlides`، `previewDeck`، `installPlaywright`، `visualTest` کے لیے `com.github.node-gradle.node` لگائیں۔

## اہم ٹاسکس

`initSlides`، `newDeck`/`initDeck`، `listDeckTemplates`، `asciidoctorRevealJs`،
`cleanBuild` (معمولی راستے سے باہر)، `generateDashboard`، `sliderDev`،
`deploySlides`، `exportDeck` (html, pdf, png, pptx, handout, single, zip)،
`listThemes`، `scaffoldVscode` (مقامی ایکسٹینشن `slider-extension`)،
`lintDeck`/`validateDeck`، `auditDeckRender`، `smokeTest`،
`generateRevealUiMessages`، `reindexRag`، `proposeDeckContext`، `generateDeck`،
`generateDeckPipeline`، `translateDeck`،
`scanDeckDefects`/`repairDeckDefects`، `scanDeckRefusals`/`reopenDeckRefusals`،
`scanIncompleteDecks`/`reopenIncompleteDecks`،
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`)۔

22 زبانیں معاون (`LanguageCatalog` N0، RTL `ar`/`ur`/`fa`)۔
مکمل دستاویزات: [docs-site](../slider-plugin/docs-site/index.adoc) اور [انگریزی README](../README.md)۔
