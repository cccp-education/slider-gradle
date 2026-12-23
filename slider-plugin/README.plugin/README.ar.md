<!-- مترجم من README.md rev 0.0.27 -->
# slider-gradle — داخل الإضافة

- **الإصدار**: `0.0.27` (مشتق من `ws.versions.slider.plugin`) · **المجموعة**: `education.cccp` · **معرّف الإضافة**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · conventions `education.cccp.build.*` `0.0.55`
- **العرض**: `asciidoc-kernel` `0.1.7` · **أساس LLM**: `codebase-gradle` `0.0.19`
- **التغطية**: بوابة Kover ≥ 85 % (`check` + CI)

اللغات: **العربية** | [English](../README.md)

## العقود الرئيسية

- لا آثار جانبية في `apply`: التهيئة عبر `initSlides`؛ بلا `afterEvaluate`.
- التسلسل CLI / `gradle.properties` > DSL > YAML > الافتراضي؛ إعداد YAML **fail-fast**.
- الأسرار **من البيئة فقط** (`DeployToken`: `GITHUB_TOKEN` ثم `GH_TOKEN`)؛ `deploySlides` fail-loud.
- مهام مُنمّطة قابلة للتخزين المؤقت: `GenerateDashboardTask` و`RenderRevealJsTask` مع بصمات SHA-256 لكل deck (`build/slider/render-stamps`).
- Opt-in: Node/Playwright (`com.github.node-gradle.node`)، تقارير Firefox (`-Pslider.reportTasks=true`)، dashboard (`slider.dashboard=false` افتراضيًا).
- الإصدار مشتق من كتالوج workspace + حارس `SliderVersionAlignmentTest`.

الدليل الكامل: [README الإنجليزي](../README.md) و[docs-site](../docs-site/index.adoc).
