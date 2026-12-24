<!-- README.md rev 0.0.28 से अनुवादित -->
# slider-gradle — प्लगइन आंतरिक

- **संस्करण**: `0.0.28` (`ws.versions.slider.plugin` से व्युत्पन्न) · **समूह**: `education.cccp` · **प्लगइन ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · conventions `education.cccp.build.*` `0.0.55`
- **रेंडरिंग**: `asciidoc-kernel` `0.1.7` · **LLM आधार**: `codebase-gradle` `0.0.19`
- **कवरेज**: Kover गेट ≥ 85 % (`check` + CI)

भाषाएँ: **हिन्दी** | [English](../README.md)

## मुख्य अनुबंध

- `apply` में कोई साइड इफेक्ट नहीं: scaffold `initSlides` से; `afterEvaluate` नहीं।
- कैस्केड CLI / `gradle.properties` > DSL > YAML > डिफ़ॉल्ट; पथ कॉन्फ़िगर होने पर YAML **fail-fast**।
- सीक्रेट **केवल पर्यावरण से** (`DeployToken`: `GITHUB_TOKEN`, फिर `GH_TOKEN`); `deploySlides` fail-loud; लक्ष्य `pages`/`netlify`/`cloudflare`/`s3`, पूर्वावलोकन `preview/<branch>`, `dryRun`, निर्धारक रिपोर्ट, id गार्ड (dry-run में भी जाँच) और सीक्रेट रिडैक्शन।
- टाइप्ड कैशेबल टास्क: `GenerateDashboardTask` (समृद्ध hub: RSS, भाषा पृष्ठ, `print.css`), `RenderRevealJsTask` प्रति deck SHA-256 स्टाम्प (`build/slider/render-stamps`)।
- टाइप्ड DSL: `slider { export { formats; printTheme } }` और `slider { ai { enabled; provider } }`; `exportDeck` आउटपुट `html,pdf,png,pptx,handout,single,zip` + `export-report.{txt,json}`।
- Lint: `lintDeck` (सलाहकार) / `validateDeck` (सख्त), JSON रिपोर्ट स्थानीय VS Code एक्सटेंशन पढ़ता है; `check` opt-in `-Pslider.lintCheck=true`।
- डेव लूप: `sliderDev` (SSE, बहु-deck चयन, शेयर लिंक/QR), `newDeck`/`initDeck` (4 स्टार्टर किट), `scaffoldVscode` (+ स्थानीय एक्सटेंशन `slider-extension`)।
- Opt-in: AI/RAG (`slider.ai`), Node/Playwright (`com.github.node-gradle.node`), Firefox रिपोर्ट (`-Pslider.reportTasks=true`), dashboard (`slider.dashboard=false` डिफ़ॉल्ट)।
- संस्करण workspace कैटलॉग `0.0.260` से + `SliderVersionAlignmentTest` गार्ड।
- Gradle 9.9.4 उपभोक्ता: `buildscript` में `kotlin-stdlib:2.5.0` + `annotations:26.0.2-1` force करें (रूट README देखें)।

पूर्ण गाइड: [अंग्रेज़ी README](../README.md) और [docs-site](../docs-site/index.adoc)।
