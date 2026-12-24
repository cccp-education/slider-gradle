<!-- README.md rev 0.0.28 থেকে অনূদিত -->
# slider-gradle — ব্যবহারকারী গাইড

> Gradle প্লাগইন যা AsciiDoc উৎসকে Reveal.js HTML প্রেজেন্টেশনে কম্পাইল করে, সাথে ঐচ্ছিক RAG + LLM লেখা পাইপলাইন।

- **সংস্করণ**: `0.0.28` · **গ্রুপ**: `education.cccp` · **প্লাগইন ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **রেন্ডারিং**: `asciidoc-kernel` `0.1.7` · **LLM ভিত্তি**: `codebase-gradle` `0.0.19`
- **বিল্ড**: `./gradlew asciidoctorRevealJs` · **পরীক্ষা**: `test` + `functionalTest` + `cucumberTest`
- **কভারেজ**: Kover গেট ≥ 85 % (`check` ও CI-তে যুক্ত)

ভাষা: **বাংলা** | [English](../README.md)

## দ্রুত শুরু

Gradle 9.9.4-এ [ইংরেজি README](../README.md)-এ বর্ণিত `buildscript` force ব্লক
(`kotlin-stdlib:2.5.0`, `annotations:26.0.2-1`) যোগ করুন — নইলে
`org.jetbrains:annotations strictly 13.0`-এ রিজলিউশন ব্যর্থ হয়।

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.28"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

`apply`-তে প্লাগইনের **কোনো পার্শ্বপ্রতিক্রিয়া নেই**। স্ক্যাফোল্ডিং একটি স্পষ্ট টাস্ক:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # HTML রেন্ডার (প্রতি deck ইনক্রিমেন্টাল)
./gradlew sliderDev                  # লোকাল সার্ভার + SSE হট রিলোড + শেয়ার লিংক/QR
./gradlew newDeck -PdeckName=my-topic -PdeckTemplate=workshop
```

কনফিগারেশন ক্যাসকেড CLI / `gradle.properties` > DSL > YAML > ডিফল্ট:
`configPath` (`managed_config_path`), `language`, `supportedLanguages`,
`dashboard` (`slider.dashboard`, ডিফল্ট `false`), `deployRepo/Branch/Username`
(`slider.deploy.*`, legacy `deck.deploy*`), `endpointUrl` (`slider.endpointUrl`,
ডিফল্ট ফাঁকা), `export { formats; printTheme }` (`deck.exportFormats`,
`deck.printTheme`), `ai { enabled; provider }` (`slider.ai`, `ai.provider`),
`slider.lintCheck`, `slider.reportTasks` (ডিফল্ট `false`)।

## নিরাপত্তা ও ডিপ্লয়মেন্ট

- টোকেন **কেবল পরিবেশ থেকে**: `GITHUB_TOKEN`, তারপর `GH_TOKEN` (pages); বহু-প্ল্যাটফর্ম
  লক্ষ্যের জন্য `NETLIFY_AUTH_TOKEN`, `CLOUDFLARE_API_TOKEN`,
  `AWS_SECRET_ACCESS_KEY` (বা `slider.deploy.tokenEnv`); YAML-এ কোনো `password` নেই।
- `deploySlides` যেকোনো ব্যর্থতায় `GradleException` নিয়ে স্পষ্টভাবে ব্যর্থ হয়।
- লক্ষ্য `pages`/`netlify`/`cloudflare`/`s3`, প্রিভিউ শাখা `preview/<branch>`,
  `-Pslider.deploy.dryRun=true` (পার্শ্বপ্রতিক্রিয়া ছাড়া যাচাই), রিপোর্ট
  `build/slider/deploy-report.{txt,json}`, সিক্রেট রিড্যাকশন।
- YAML কনফিগারেশন **fail-fast** (পথ কনফিগার করলে); `configPath` না থাকলে নিরপেক্ষ
  কনফিগারেশন (YAML ছাড়াই বহু-লক্ষ্য ডিপ্লয়মেন্ট সম্ভব)।
- `dashboard` **opt-in** (ডিফল্ট `false`); `generateDashboard` টাইপড ও ক্যাশেবল।
- Node/Playwright **opt-in**: `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest` পেতে `com.github.node-gradle.node` প্রয়োগ করুন।

## প্রধান টাস্ক

`initSlides`, `newDeck`/`initDeck`, `listDeckTemplates`, `asciidoctorRevealJs`,
`cleanBuild` (সাধারণ পথের বাইরে), `generateDashboard`, `sliderDev`,
`deploySlides`, `exportDeck` (html, pdf, png, pptx, handout, single, zip),
`listThemes`, `scaffoldVscode` (স্থানীয় এক্সটেনশন `slider-extension`),
`lintDeck`/`validateDeck`, `auditDeckRender`, `smokeTest`,
`generateRevealUiMessages`, `reindexRag`, `proposeDeckContext`, `generateDeck`,
`generateDeckPipeline`, `translateDeck`,
`scanDeckDefects`/`repairDeckDefects`, `scanDeckRefusals`/`reopenDeckRefusals`,
`scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`)।

২২টি ভাষা সমর্থিত (`LanguageCatalog` N0, RTL `ar`/`ur`/`fa`)।
সম্পূর্ণ ডকুমেন্টেশন: [docs-site](../slider-plugin/docs-site/index.adoc) এবং [ইংরেজি README](../README.md)।
