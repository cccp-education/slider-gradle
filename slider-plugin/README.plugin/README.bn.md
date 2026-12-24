<!-- README.md rev 0.0.28 থেকে অনূদিত -->
# slider-gradle — প্লাগইন অভ্যন্তর

- **সংস্করণ**: `0.0.28` (`ws.versions.slider.plugin` থেকে উদ্ভূত) · **গ্রুপ**: `education.cccp` · **প্লাগইন ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · conventions `education.cccp.build.*` `0.0.55`
- **রেন্ডারিং**: `asciidoc-kernel` `0.1.7` · **LLM ভিত্তি**: `codebase-gradle` `0.0.19`
- **কভারেজ**: Kover গেট ≥ 85 % (`check` + CI)

ভাষা: **বাংলা** | [English](../README.md)

## মূল চুক্তি

- `apply`-তে কোনো পার্শ্বপ্রতিক্রিয়া নেই: স্ক্যাফোল্ড `initSlides` দিয়ে; `afterEvaluate` নেই।
- ক্যাসকেড CLI / `gradle.properties` > DSL > YAML > ডিফল্ট; পথ কনফিগার করলে YAML **fail-fast**।
- সিক্রেট **কেবল পরিবেশ থেকে** (`DeployToken`: `GITHUB_TOKEN`, তারপর `GH_TOKEN`); `deploySlides` fail-loud; লক্ষ্য `pages`/`netlify`/`cloudflare`/`s3`, প্রিভিউ `preview/<branch>`, `dryRun`, নির্ধারক রিপোর্ট, id গার্ড (dry-run-এও যাচাই) ও সিক্রেট রিড্যাকশন।
- টাইপড ক্যাশেবল টাস্ক: `GenerateDashboardTask` (সমৃদ্ধ hub: RSS, ভাষা পৃষ্ঠা, `print.css`), `RenderRevealJsTask` প্রতি deck SHA-256 স্ট্যাম্প (`build/slider/render-stamps`)।
- টাইপড DSL: `slider { export { formats; printTheme } }` ও `slider { ai { enabled; provider } }`; `exportDeck` আউটপুট `html,pdf,png,pptx,handout,single,zip` + `export-report.{txt,json}`।
- Lint: `lintDeck` (পরামর্শমূলক) / `validateDeck` (কঠোর), JSON রিপোর্ট স্থানীয় VS Code এক্সটেনশন পড়ে; `check` opt-in `-Pslider.lintCheck=true`।
- ডেভ লুপ: `sliderDev` (SSE, বহু-deck নির্বাচন, শেয়ার লিংক/QR), `newDeck`/`initDeck` (৪টি স্টার্টার কিট), `scaffoldVscode` (+ স্থানীয় এক্সটেনশন `slider-extension`)।
- Opt-in: AI/RAG (`slider.ai`), Node/Playwright (`com.github.node-gradle.node`), Firefox রিপোর্ট (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` ডিফল্ট)।
- সংস্করণ workspace ক্যাটালগ `0.0.260` থেকে + `SliderVersionAlignmentTest` গার্ড।
- Gradle 9.9.4 ব্যবহারকারী: `buildscript`-এ `kotlin-stdlib:2.5.0` + `annotations:26.0.2-1` force করুন (রুট README দেখুন)।

সম্পূর্ণ গাইড: [ইংরেজি README](../README.md) এবং [docs-site](../docs-site/index.adoc)।
