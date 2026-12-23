<!-- README.md rev 0.0.27 से अनुवादित -->
# slider-gradle — प्लगइन आंतरिक

- **संस्करण**: `0.0.27` (`ws.versions.slider.plugin` से व्युत्पन्न) · **समूह**: `education.cccp` · **प्लगइन ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · conventions `education.cccp.build.*` `0.0.55`
- **रेंडरिंग**: `asciidoc-kernel` `0.1.7` · **LLM आधार**: `codebase-gradle` `0.0.19`
- **कवरेज**: Kover गेट ≥ 85 % (`check` + CI)

भाषाएँ: **हिन्दी** | [English](../README.md)

## मुख्य अनुबंध

- `apply` में कोई साइड इफेक्ट नहीं: scaffold `initSlides` से; `afterEvaluate` नहीं।
- कैस्केड CLI / `gradle.properties` > DSL > YAML > डिफ़ॉल्ट; YAML कॉन्फ़िगरेशन **fail-fast**।
- सीक्रेट **केवल पर्यावरण से** (`DeployToken`: `GITHUB_TOKEN`, फिर `GH_TOKEN`); `deploySlides` fail-loud।
- टाइप्ड कैशेबल टास्क: `GenerateDashboardTask`, `RenderRevealJsTask` प्रति deck SHA-256 स्टाम्प (`build/slider/render-stamps`)।
- Opt-in: Node/Playwright (`com.github.node-gradle.node`), Firefox रिपोर्ट (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` डिफ़ॉल्ट)।
- संस्करण workspace कैटलॉग से + `SliderVersionAlignmentTest` गार्ड।

पूर्ण गाइड: [अंग्रेज़ी README](../README.md) और [docs-site](../docs-site/index.adoc)।
