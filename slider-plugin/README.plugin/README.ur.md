<!-- README.md rev 0.0.27 سے ترجمہ شدہ -->
# slider-gradle — پلگ ان کے اندرونی حصے

- **ورژن**: `0.0.27` (`ws.versions.slider.plugin` سے ماخوذ) · **گروپ**: `education.cccp` · **پلگ ان ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · conventions `education.cccp.build.*` `0.0.55`
- **رینڈرنگ**: `asciidoc-kernel` `0.1.7` · **LLM بنیاد**: `codebase-gradle` `0.0.19`
- **کوریج**: Kover گیٹ ≥ 85 % (`check` + CI)

زبانیں: **اردو** | [English](../README.md)

## اہم معاہدے

- `apply` پر کوئی ضمنی اثر نہیں: اسکیفولڈنگ `initSlides` سے؛ `afterEvaluate` نہیں۔
- کاسکیڈ CLI / `gradle.properties` > DSL > YAML > ڈیفالٹ؛ YAML کنفیگریشن **fail-fast**۔
- سیکرٹس **صرف ماحول سے** (`DeployToken`: `GITHUB_TOKEN` پھر `GH_TOKEN`)؛ `deploySlides` fail-loud۔
- ٹائپڈ کیش ایبل ٹاسکس: `GenerateDashboardTask`، `RenderRevealJsTask` فی deck SHA-256 اسٹیمپ (`build/slider/render-stamps`)۔
- Opt-in: Node/Playwright (`com.github.node-gradle.node`)، Firefox رپورٹس (`-Pslider.reportTasks=true`)، dashboard (`slider.dashboard=false` ڈیفالٹ)۔
- ورژن workspace کیٹلاگ سے + `SliderVersionAlignmentTest` گارڈ۔

مکمل گائیڈ: [انگریزی README](../README.md) اور [docs-site](../docs-site/index.adoc)۔
