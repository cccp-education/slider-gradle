<!-- README.md rev 0.0.27 থেকে অনূদিত -->
# slider-gradle — প্লাগইন অভ্যন্তর

- **সংস্করণ**: `0.0.27` (`ws.versions.slider.plugin` থেকে উদ্ভূত) · **গ্রুপ**: `education.cccp` · **প্লাগইন ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · conventions `education.cccp.build.*` `0.0.55`
- **রেন্ডারিং**: `asciidoc-kernel` `0.1.7` · **LLM ভিত্তি**: `codebase-gradle` `0.0.19`
- **কভারেজ**: Kover গেট ≥ 85 % (`check` + CI)

ভাষা: **বাংলা** | [English](../README.md)

## মূল চুক্তি

- `apply`-তে কোনো পার্শ্বপ্রতিক্রিয়া নেই: স্ক্যাফোল্ড `initSlides` দিয়ে; `afterEvaluate` নেই।
- ক্যাসকেড CLI / `gradle.properties` > DSL > YAML > ডিফল্ট; YAML কনফিগারেশন **fail-fast**।
- সিক্রেট **কেবল পরিবেশ থেকে** (`DeployToken`: `GITHUB_TOKEN`, তারপর `GH_TOKEN`); `deploySlides` fail-loud।
- টাইপড ক্যাশেবল টাস্ক: `GenerateDashboardTask`, `RenderRevealJsTask` প্রতি deck SHA-256 স্ট্যাম্প (`build/slider/render-stamps`)।
- Opt-in: Node/Playwright (`com.github.node-gradle.node`), Firefox রিপোর্ট (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` ডিফল্ট)।
- সংস্করণ workspace ক্যাটালগ থেকে + `SliderVersionAlignmentTest` গার্ড।

সম্পূর্ণ গাইড: [ইংরেজি README](../README.md) এবং [docs-site](../docs-site/index.adoc)।
