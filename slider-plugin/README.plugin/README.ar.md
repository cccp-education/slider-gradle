<!-- مترجم من README.md rev 0.0.28 -->
# slider-gradle — داخل الإضافة

- **الإصدار**: `0.0.28` (مشتق من `ws.versions.slider.plugin`) · **المجموعة**: `education.cccp` · **معرّف الإضافة**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · conventions `education.cccp.build.*` `0.0.55`
- **العرض**: `asciidoc-kernel` `0.1.7` · **أساس LLM**: `codebase-gradle` `0.0.19`
- **التغطية**: بوابة Kover ≥ 85 % (`check` + CI)

اللغات: **العربية** | [English](../README.md)

## العقود الرئيسية

- لا آثار جانبية في `apply`: التهيئة عبر `initSlides`؛ بلا `afterEvaluate`.
- التسلسل CLI / `gradle.properties` > DSL > YAML > الافتراضي؛ YAML **fail-fast** عند تكوين مسار.
- الأسرار **من البيئة فقط** (`DeployToken`: `GITHUB_TOKEN` ثم `GH_TOKEN`)؛ `deploySlides` fail-loud؛ الأهداف `pages`/`netlify`/`cloudflare`/`s3`، معاينات `preview/<branch>`، `dryRun`، تقرير حتمي، حراس المعرّف (تُفحص حتى في dry-run) وإخفاء الأسرار.
- مهام مُنمّطة قابلة للتخزين المؤقت: `GenerateDashboardTask` (hub غني: RSS، صفحات حسب اللغة، `print.css`) و`RenderRevealJsTask` مع بصمات SHA-256 لكل deck (`build/slider/render-stamps`).
- DSL مُنمّط: `slider { export { formats; printTheme } }` و`slider { ai { enabled; provider } }`؛ `exportDeck` يُنتج `html,pdf,png,pptx,handout,single,zip` + `export-report.{txt,json}`.
- Lint: `lintDeck` (استشاري) / `validateDeck` (صارم)، تقرير JSON تقرؤه إضافة VS Code المحلية؛ opt-in `check` عبر `-Pslider.lintCheck=true`.
- حلقة التطوير: `sliderDev` (SSE، اختيار متعدد deck، رابط/QR للمشاركة)، `newDeck`/`initDeck` (4 قوالب بداية)، `scaffoldVscode` (+ إضافة محلية `slider-extension`).
- Opt-in: الذكاء/RAG (`slider.ai`)، Node/Playwright (`com.github.node-gradle.node`)، تقارير Firefox (`-Pslider.reportTasks=true`)، dashboard (`slider.dashboard=false` افتراضيًا).
- الإصدار مشتق من كتالوج workspace `0.0.260` + حارس `SliderVersionAlignmentTest`.
- مستخدمو Gradle 9.9.4: افرضوا `kotlin-stdlib:2.5.0` + `annotations:26.0.2-1` في `buildscript` (انظر README الجذر).

الدليل الكامل: [README الإنجليزي](../README.md) و[docs-site](../docs-site/index.adoc).
