<!-- مترجم من README.md rev 0.0.28 -->
# slider-gradle — دليل المستخدم

> إضافة Gradle تجمع مصادر AsciiDoc إلى عروض HTML بصيغة Reveal.js، مع خط إنتاج اختياري للتأليف عبر RAG + LLM.

- **الإصدار**: `0.0.28` · **المجموعة**: `education.cccp` · **معرّف الإضافة**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **العرض**: `asciidoc-kernel` `0.1.7` · **أساس LLM**: `codebase-gradle` `0.0.19`
- **البناء**: `./gradlew asciidoctorRevealJs` · **الاختبارات**: `test` + `functionalTest` + `cucumberTest`
- **التغطية**: بوابة Kover ≥ 85 % (مدمجة في `check` و CI)

اللغات: **العربية** | [English](../README.md)

## البدء السريع

على Gradle 9.9.4، أضف كتلة `buildscript` للفرض (`kotlin-stdlib:2.5.0`،
`annotations:26.0.2-1`) الموثقة في [README الإنجليزي](../README.md) — وإلا يفشل
الحل على `org.jetbrains:annotations strictly 13.0`.

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.28"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

لا تُحدث الإضافة **أي آثار جانبية** عند التطبيق (`apply`). التهيئة مهمة صريحة:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # عرض HTML (تزايدي لكل deck)
./gradlew sliderDev                  # خادم محلي + إعادة تحميل SSE + رابط/QR للمشاركة
./gradlew newDeck -PdeckName=my-topic -PdeckTemplate=workshop
```

تسلسل الإعداد CLI / `gradle.properties` > DSL > YAML > الافتراضي:
`configPath` (`managed_config_path`)، `language`، `supportedLanguages`،
`dashboard` (`slider.dashboard`، الافتراضي `false`)، `deployRepo/Branch/Username`
(`slider.deploy.*`، وlegacy `deck.deploy*`)، `endpointUrl` (`slider.endpointUrl`،
الافتراضي فارغ محايد)، `export { formats; printTheme }` (`deck.exportFormats`،
`deck.printTheme`)، `ai { enabled; provider }` (`slider.ai`، `ai.provider`)،
`slider.lintCheck`، `slider.reportTasks` (الافتراضي `false`).

## الأمان والنشر

- الرمز **من البيئة فقط**: `GITHUB_TOKEN` ثم `GH_TOKEN` (pages)؛
  `NETLIFY_AUTH_TOKEN` و`CLOUDFLARE_API_TOKEN` و`AWS_SECRET_ACCESS_KEY` (أو
  `slider.deploy.tokenEnv`) للأهداف متعددة المنصات؛ لا يوجد `password` في YAML.
- تفشل `deploySlides` بوضوح (`GradleException`) عند أي خطأ.
- الأهداف `pages`/`netlify`/`cloudflare`/`s3`، فرع المعاينة `preview/<branch>`،
  `-Pslider.deploy.dryRun=true` (تحقق بلا آثار جانبية)، تقرير
  `build/slider/deploy-report.{txt,json}`، إخفاء الأسرار.
- إعداد YAML **fail-fast** (عند تكوين مسار)؛ بدون `configPath` تُستخدم الإعدادات
  المحايدة (نشر متعدد الأهداف بلا YAML).
- `dashboard` **opt-in** (`false` افتراضيًا)؛ و`generateDashboard` مهمة مُنمّطة وقابلة للتخزين المؤقت.
- Node/Playwright **opt-in**: طبّق `com.github.node-gradle.node` للحصول على `serveSlides` و`previewDeck` و`installPlaywright` و`visualTest`.

## المهام الرئيسية

`initSlides`، `newDeck`/`initDeck`، `listDeckTemplates`، `asciidoctorRevealJs`،
`cleanBuild` (خارج المسار الافتراضي)، `generateDashboard`، `sliderDev`،
`deploySlides`، `exportDeck` (html, pdf, png, pptx, handout, single, zip)،
`listThemes`، `scaffoldVscode` (إضافة محلية `slider-extension`)،
`lintDeck`/`validateDeck`، `auditDeckRender`، `smokeTest`،
`generateRevealUiMessages`، `reindexRag`، `proposeDeckContext`، `generateDeck`،
`generateDeckPipeline`، `translateDeck`،
`scanDeckDefects`/`repairDeckDefects`، `scanDeckRefusals`/`reopenDeckRefusals`،
`scanIncompleteDecks`/`reopenIncompleteDecks`،
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`).

22 لغة مدعومة (`LanguageCatalog` N0، RTL `ar`/`ur`/`fa`).
الوثائق الكاملة: [docs-site](../slider-plugin/docs-site/index.adoc) و[README الإنجليزي](../README.md).
