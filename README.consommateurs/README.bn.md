<!-- README.md rev 0.0.27 থেকে অনূদিত -->
# slider-gradle — ব্যবহারকারী গাইড

> Gradle প্লাগইন যা AsciiDoc উৎসকে Reveal.js HTML প্রেজেন্টেশনে কম্পাইল করে, সাথে ঐচ্ছিক RAG + LLM লেখা পাইপলাইন।

- **সংস্করণ**: `0.0.27` · **গ্রুপ**: `education.cccp` · **প্লাগইন ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **রেন্ডারিং**: `asciidoc-kernel` `0.1.7` · **LLM ভিত্তি**: `codebase-gradle` `0.0.19`
- **বিল্ড**: `./gradlew asciidoctorRevealJs` · **পরীক্ষা**: `test` + `functionalTest` + `cucumberTest`
- **কভারেজ**: Kover গেট ≥ 85 % (`check` ও CI-তে যুক্ত)

ভাষা: **বাংলা** | [English](../README.md)

## দ্রুত শুরু

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.27"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

`apply`-তে প্লাগইনের **কোনো পার্শ্বপ্রতিক্রিয়া নেই**। স্ক্যাফোল্ডিং একটি স্পষ্ট টাস্ক:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # HTML রেন্ডার (প্রতি deck ইনক্রিমেন্টাল)
```

কনফিগারেশন ক্যাসকেড CLI / `gradle.properties` > DSL > YAML > ডিফল্ট:
`configPath` (`managed_config_path`), `language`, `supportedLanguages`,
`dashboard` (`slider.dashboard`, ডিফল্ট `false`), `deployRepo/Branch/Username`
(`slider.deploy.*`, legacy `deck.deploy*`), `endpointUrl` (`slider.endpointUrl`,
ডিফল্ট ফাঁকা), `slider.reportTasks` (ডিফল্ট `false`)।

## নিরাপত্তা ও ডিপ্লয়মেন্ট

- টোকেন **কেবল পরিবেশ থেকে**: `GITHUB_TOKEN`, তারপর `GH_TOKEN`; YAML-এ কোনো `password` নেই।
- `deploySlides` যেকোনো ব্যর্থতায় `GradleException` নিয়ে স্পষ্টভাবে ব্যর্থ হয়।
- YAML কনফিগারেশন **fail-fast**: ফাঁকা পথ, অনুপস্থিত ফাইল বা ভুল YAML স্পষ্ট ত্রুটি দেয়।
- `dashboard` **opt-in** (ডিফল্ট `false`); `generateDashboard` টাইপড ও ক্যাশেবল।
- Node/Playwright **opt-in**: `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest` পেতে `com.github.node-gradle.node` প্রয়োগ করুন।

## প্রধান টাস্ক

`initSlides`, `asciidoctorRevealJs`, `cleanBuild` (সাধারণ পথের বাইরে),
`generateDashboard`, `deploySlides`, `exportDeck`, `listThemes`,
`scaffoldVscode`, `auditDeckRender`, `smokeTest`, `generateRevealUiMessages`,
`reindexRag`, `proposeDeckContext`, `generateDeck`, `generateDeckPipeline`,
`translateDeck`, `scanDeckDefects`/`repairDeckDefects`,
`scanDeckRefusals`/`reopenDeckRefusals`, `scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`)।

২২টি ভাষা সমর্থিত (`LanguageCatalog` N0, RTL `ar`/`ur`/`fa`)।
সম্পূর্ণ ডকুমেন্টেশন: [docs-site](../slider-plugin/docs-site/index.adoc) এবং [ইংরেজি README](../README.md)।
