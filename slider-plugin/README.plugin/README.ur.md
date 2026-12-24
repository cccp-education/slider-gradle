<!-- README.md rev 0.0.28 سے ترجمہ شدہ -->
# slider-gradle — پلگ ان کے اندرونی حصے

- **ورژن**: `0.0.28` (`ws.versions.slider.plugin` سے ماخوذ) · **گروپ**: `education.cccp` · **پلگ ان ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · conventions `education.cccp.build.*` `0.0.55`
- **رینڈرنگ**: `asciidoc-kernel` `0.1.7` · **LLM بنیاد**: `codebase-gradle` `0.0.19`
- **کوریج**: Kover گیٹ ≥ 85 % (`check` + CI)

زبانیں: **اردو** | [English](../README.md)

## اہم معاہدے

- `apply` پر کوئی ضمنی اثر نہیں: اسکیفولڈنگ `initSlides` سے؛ `afterEvaluate` نہیں۔
- کاسکیڈ CLI / `gradle.properties` > DSL > YAML > ڈیفالٹ؛ راستہ کنفیگر ہونے پر YAML **fail-fast**۔
- سیکرٹس **صرف ماحول سے** (`DeployToken`: `GITHUB_TOKEN` پھر `GH_TOKEN`)؛ `deploySlides` fail-loud؛ اہداف `pages`/`netlify`/`cloudflare`/`s3`، پیش نظارہ `preview/<branch>`، `dryRun`، حتمی رپورٹ، id گارڈز (dry-run میں بھی جانچ) اور سیکرٹس کی ریداکشن۔
- ٹائپڈ کیش ایبل ٹاسکس: `GenerateDashboardTask` (بھرپور hub: RSS، زبان کے صفحات، `print.css`)، `RenderRevealJsTask` فی deck SHA-256 اسٹیمپ (`build/slider/render-stamps`)۔
- ٹائپڈ DSL: `slider { export { formats; printTheme } }` اور `slider { ai { enabled; provider } }`؛ `exportDeck` آؤٹ پٹ `html,pdf,png,pptx,handout,single,zip` + `export-report.{txt,json}`۔
- Lint: `lintDeck` (مشاورتی) / `validateDeck` (سخت)، JSON رپورٹ مقامی VS Code ایکسٹینشن پڑھتی ہے؛ `check` opt-in `-Pslider.lintCheck=true`۔
- ڈیو لوپ: `sliderDev` (SSE، کثیر deck انتخاب، شیئر لنک/QR)، `newDeck`/`initDeck` (4 اسٹارٹر کٹس)، `scaffoldVscode` (+ مقامی ایکسٹینشن `slider-extension`)۔
- Opt-in: AI/RAG (`slider.ai`)، Node/Playwright (`com.github.node-gradle.node`)، Firefox رپورٹس (`-Pslider.reportTasks=true`)، dashboard (`slider.dashboard=false` ڈیفالٹ)۔
- ورژن workspace کیٹلاگ `0.0.260` سے + `SliderVersionAlignmentTest` گارڈ۔
- Gradle 9.9.4 صارفین: `buildscript` میں `kotlin-stdlib:2.5.0` + `annotations:26.0.2-1` force کریں (روٹ README دیکھیں)۔

مکمل گائیڈ: [انگریزی README](../README.md) اور [docs-site](../docs-site/index.adoc)۔
