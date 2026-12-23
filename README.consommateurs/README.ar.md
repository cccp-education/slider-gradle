<!-- مترجم من README.md rev 0.0.27 -->
# slider-gradle — دليل المستخدم

> إضافة Gradle تجمع مصادر AsciiDoc إلى عروض HTML بصيغة Reveal.js، مع خط إنتاج اختياري للتأليف عبر RAG + LLM.

- **الإصدار**: `0.0.27` · **المجموعة**: `education.cccp` · **معرّف الإضافة**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **العرض**: `asciidoc-kernel` `0.1.7` · **أساس LLM**: `codebase-gradle` `0.0.19`
- **البناء**: `./gradlew asciidoctorRevealJs` · **الاختبارات**: `test` + `functionalTest` + `cucumberTest`
- **التغطية**: بوابة Kover ≥ 85 % (مدمجة في `check` و CI)

اللغات: **العربية** | [English](../README.md)

## البدء السريع

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.27"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

لا تُحدث الإضافة **أي آثار جانبية** عند التطبيق (`apply`). التهيئة مهمة صريحة:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # عرض HTML (تزايدي لكل deck)
```

تسلسل الإعداد CLI / `gradle.properties` > DSL > YAML > الافتراضي:
`configPath` (`managed_config_path`)، `language`، `supportedLanguages`،
`dashboard` (`slider.dashboard`، الافتراضي `false`)، `deployRepo/Branch/Username`
(`slider.deploy.*`، وlegacy `deck.deploy*`)، `endpointUrl` (`slider.endpointUrl`،
الافتراضي فارغ محايد)، `slider.reportTasks` (الافتراضي `false`).

## الأمان والنشر

- الرمز **من البيئة فقط**: `GITHUB_TOKEN` ثم `GH_TOKEN`؛ لا يوجد `password` في YAML.
- تفشل `deploySlides` بوضوح (`GradleException`) عند أي خطأ.
- إعداد YAML **fail-fast**: مسار فارغ أو ملف مفقود أو YAML مشوّه يفشل صراحةً.
- `dashboard` **opt-in** (`false` افتراضيًا)؛ و`generateDashboard` مهمة مُنمّطة وقابلة للتخزين المؤقت.
- Node/Playwright **opt-in**: طبّق `com.github.node-gradle.node` للحصول على `serveSlides` و`previewDeck` و`installPlaywright` و`visualTest`.

## المهام الرئيسية

`initSlides`، `asciidoctorRevealJs`، `cleanBuild` (خارج المسار الافتراضي)،
`generateDashboard`، `deploySlides`، `exportDeck`، `listThemes`،
`scaffoldVscode`، `auditDeckRender`، `smokeTest`، `generateRevealUiMessages`،
`reindexRag`، `proposeDeckContext`، `generateDeck`، `generateDeckPipeline`،
`translateDeck`، `scanDeckDefects`/`repairDeckDefects`،
`scanDeckRefusals`/`reopenDeckRefusals`، `scanIncompleteDecks`/`reopenIncompleteDecks`،
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`).

22 لغة مدعومة (`LanguageCatalog` N0، RTL `ar`/`ur`/`fa`).
الوثائق الكاملة: [docs-site](../slider-plugin/docs-site/index.adoc) و[README الإنجليزي](../README.md).
