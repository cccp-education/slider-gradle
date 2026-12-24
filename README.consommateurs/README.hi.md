<!-- README.md rev 0.0.28 से अनुवादित -->
# slider-gradle — उपभोक्ता गाइड

> Gradle प्लगइन जो AsciiDoc स्रोतों को Reveal.js HTML प्रस्तुतियों में संकलित करता है, साथ में वैकल्पिक RAG + LLM लेखन पाइपलाइन।

- **संस्करण**: `0.0.28` · **समूह**: `education.cccp` · **प्लगइन ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **रेंडरिंग**: `asciidoc-kernel` `0.1.7` · **LLM आधार**: `codebase-gradle` `0.0.19`
- **बिल्ड**: `./gradlew asciidoctorRevealJs` · **टेस्ट**: `test` + `functionalTest` + `cucumberTest`
- **कवरेज**: Kover गेट ≥ 85 % (`check` और CI में जुड़ा)

भाषाएँ: **हिन्दी** | [English](../README.md)

## त्वरित शुरुआत

Gradle 9.9.4 पर [अंग्रेज़ी README](../README.md) में वर्णित `buildscript` force ब्लॉक
(`kotlin-stdlib:2.5.0`, `annotations:26.0.2-1`) जोड़ें — अन्यथा
`org.jetbrains:annotations strictly 13.0` पर रिज़ॉल्यूशन विफल होता है।

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.28"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

प्लगइन के `apply` पर **कोई साइड इफेक्ट नहीं** होता। स्कैफोल्डिंग एक स्पष्ट टास्क है:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # HTML रेंडर (प्रति deck इंक्रीमेंटल)
./gradlew sliderDev                  # लोकल सर्वर + SSE हॉट रीलोड + शेयर लिंक/QR
./gradlew newDeck -PdeckName=my-topic -PdeckTemplate=workshop
```

कॉन्फ़िगरेशन कैस्केड CLI / `gradle.properties` > DSL > YAML > डिफ़ॉल्ट:
`configPath` (`managed_config_path`), `language`, `supportedLanguages`,
`dashboard` (`slider.dashboard`, डिफ़ॉल्ट `false`), `deployRepo/Branch/Username`
(`slider.deploy.*`, legacy `deck.deploy*`), `endpointUrl` (`slider.endpointUrl`,
डिफ़ॉल्ट खाली), `export { formats; printTheme }` (`deck.exportFormats`,
`deck.printTheme`), `ai { enabled; provider }` (`slider.ai`, `ai.provider`),
`slider.lintCheck`, `slider.reportTasks` (डिफ़ॉल्ट `false`)।

## सुरक्षा और डिप्लॉयमेंट

- टोकन **केवल पर्यावरण से**: `GITHUB_TOKEN`, फिर `GH_TOKEN` (pages); बहु-प्लेटफ़ॉर्म
  लक्ष्यों के लिए `NETLIFY_AUTH_TOKEN`, `CLOUDFLARE_API_TOKEN`,
  `AWS_SECRET_ACCESS_KEY` (या `slider.deploy.tokenEnv`); YAML में कोई `password` नहीं।
- `deploySlides` किसी भी त्रुटि पर `GradleException` के साथ स्पष्ट रूप से विफल होता है।
- लक्ष्य `pages`/`netlify`/`cloudflare`/`s3`, पूर्वावलोकन शाखा `preview/<branch>`,
  `-Pslider.deploy.dryRun=true` (बिना साइड इफेक्ट सत्यापन), रिपोर्ट
  `build/slider/deploy-report.{txt,json}`, सीक्रेट रिडैक्शन।
- YAML कॉन्फ़िगरेशन **fail-fast** (पथ कॉन्फ़िगर होने पर); `configPath` रहित होने पर
  तटस्थ कॉन्फ़िगरेशन (बहु-लक्ष्य डिप्लॉयमेंट बिना YAML संभव)।
- `dashboard` **opt-in** है (डिफ़ॉल्ट `false`); `generateDashboard` टाइप्ड और कैशेबल है।
- Node/Playwright **opt-in** हैं: `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest` के लिए `com.github.node-gradle.node` लागू करें।

## मुख्य टास्क

`initSlides`, `newDeck`/`initDeck`, `listDeckTemplates`, `asciidoctorRevealJs`,
`cleanBuild` (सामान्य पथ से बाहर), `generateDashboard`, `sliderDev`,
`deploySlides`, `exportDeck` (html, pdf, png, pptx, handout, single, zip),
`listThemes`, `scaffoldVscode` (स्थानीय एक्सटेंशन `slider-extension`),
`lintDeck`/`validateDeck`, `auditDeckRender`, `smokeTest`,
`generateRevealUiMessages`, `reindexRag`, `proposeDeckContext`, `generateDeck`,
`generateDeckPipeline`, `translateDeck`,
`scanDeckDefects`/`repairDeckDefects`, `scanDeckRefusals`/`reopenDeckRefusals`,
`scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`).

22 भाषाएँ समर्थित (`LanguageCatalog` N0, RTL `ar`/`ur`/`fa`)।
पूर्ण दस्तावेज़: [docs-site](../slider-plugin/docs-site/index.adoc) और [अंग्रेज़ी README](../README.md)।
