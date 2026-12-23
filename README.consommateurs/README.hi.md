<!-- README.md rev 0.0.27 से अनुवादित -->
# slider-gradle — उपभोक्ता गाइड

> Gradle प्लगइन जो AsciiDoc स्रोतों को Reveal.js HTML प्रस्तुतियों में संकलित करता है, साथ में वैकल्पिक RAG + LLM लेखन पाइपलाइन।

- **संस्करण**: `0.0.27` · **समूह**: `education.cccp` · **प्लगइन ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **रेंडरिंग**: `asciidoc-kernel` `0.1.7` · **LLM आधार**: `codebase-gradle` `0.0.19`
- **बिल्ड**: `./gradlew asciidoctorRevealJs` · **टेस्ट**: `test` + `functionalTest` + `cucumberTest`
- **कवरेज**: Kover गेट ≥ 85 % (`check` और CI में जुड़ा)

भाषाएँ: **हिन्दी** | [English](../README.md)

## त्वरित शुरुआत

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.27"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

प्लगइन के `apply` पर **कोई साइड इफेक्ट नहीं** होता। स्कैफोल्डिंग एक स्पष्ट टास्क है:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # HTML रेंडर (प्रति deck इंक्रीमेंटल)
```

कॉन्फ़िगरेशन कैस्केड CLI / `gradle.properties` > DSL > YAML > डिफ़ॉल्ट:
`configPath` (`managed_config_path`), `language`, `supportedLanguages`,
`dashboard` (`slider.dashboard`, डिफ़ॉल्ट `false`), `deployRepo/Branch/Username`
(`slider.deploy.*`, legacy `deck.deploy*`), `endpointUrl` (`slider.endpointUrl`,
डिफ़ॉल्ट खाली), `slider.reportTasks` (डिफ़ॉल्ट `false`)।

## सुरक्षा और डिप्लॉयमेंट

- टोकन **केवल पर्यावरण से**: `GITHUB_TOKEN`, फिर `GH_TOKEN`; YAML में कोई `password` नहीं।
- `deploySlides` किसी भी त्रुटि पर `GradleException` के साथ स्पष्ट रूप से विफल होता है।
- YAML कॉन्फ़िगरेशन **fail-fast**: खाली पथ, गायब फ़ाइल या गलत YAML पर स्पष्ट त्रुटि।
- `dashboard` **opt-in** है (डिफ़ॉल्ट `false`); `generateDashboard` टाइप्ड और कैशेबल है।
- Node/Playwright **opt-in** हैं: `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest` के लिए `com.github.node-gradle.node` लागू करें।

## मुख्य टास्क

`initSlides`, `asciidoctorRevealJs`, `cleanBuild` (सामान्य पथ से बाहर),
`generateDashboard`, `deploySlides`, `exportDeck`, `listThemes`,
`scaffoldVscode`, `auditDeckRender`, `smokeTest`, `generateRevealUiMessages`,
`reindexRag`, `proposeDeckContext`, `generateDeck`, `generateDeckPipeline`,
`translateDeck`, `scanDeckDefects`/`repairDeckDefects`,
`scanDeckRefusals`/`reopenDeckRefusals`, `scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`).

22 भाषाएँ समर्थित (`LanguageCatalog` N0, RTL `ar`/`ur`/`fa`)।
पूर्ण दस्तावेज़: [docs-site](../slider-plugin/docs-site/index.adoc) और [अंग्रेज़ी README](../README.md)।
