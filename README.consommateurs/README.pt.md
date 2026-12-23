<!-- traduzido de README.md rev 0.0.27 -->
# slider-gradle — Guia do consumidor

> Plugin Gradle que compila fontes AsciiDoc em apresentações HTML Reveal.js, com um pipeline opcional de autoria RAG + LLM.

- **Versão**: `0.0.27` · **Grupo**: `education.cccp` · **ID do plugin**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **Renderização**: `asciidoc-kernel` `0.1.7` · **Base LLM**: `codebase-gradle` `0.0.19`
- **Build**: `./gradlew asciidoctorRevealJs` · **Testes**: `test` + `functionalTest` + `cucumberTest`
- **Cobertura**: gate Kover ≥ 85 % (ligado a `check` e CI)

Idiomas: **Português** | [English](../README.md)

## Início rápido

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.27"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

O plugin não tem **nenhum efeito colateral** na aplicação (`apply`). O scaffold é explícito:

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # render HTML (incremental por deck)
```

Cascata de configuração CLI / `gradle.properties` > DSL > YAML > padrão:
`configPath` (`managed_config_path`), `language`, `supportedLanguages`,
`dashboard` (`slider.dashboard`, padrão `false`), `deployRepo/Branch/Username`
(`slider.deploy.*`, legacy `deck.deploy*`), `endpointUrl` (`slider.endpointUrl`,
vazio neutro por padrão), `slider.reportTasks` (padrão `false`).

## Segurança e implantação

- Token **apenas por ambiente**: `GITHUB_TOKEN` e depois `GH_TOKEN`; nenhum `password` no YAML.
- `deploySlides` falha ruidosamente (`GradleException`) em qualquer erro.
- Configuração YAML **fail-fast**: caminho vazio, arquivo ausente ou YAML malformado falha explicitamente.
- `dashboard` é **opt-in** (`false` por padrão); `generateDashboard` é tipada/cacheable.
- Node/Playwright são **opt-in**: aplique `com.github.node-gradle.node` para obter `serveSlides`, `previewDeck`, `installPlaywright`, `visualTest`.

## Tarefas principais

`initSlides`, `asciidoctorRevealJs`, `cleanBuild` (fora do caminho nominal),
`generateDashboard`, `deploySlides`, `exportDeck`, `listThemes`,
`scaffoldVscode`, `auditDeckRender`, `smokeTest`, `generateRevealUiMessages`,
`reindexRag`, `proposeDeckContext`, `generateDeck`, `generateDeckPipeline`,
`translateDeck`, `scanDeckDefects`/`repairDeckDefects`,
`scanDeckRefusals`/`reopenDeckRefusals`, `scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests` (opt-in `-Pslider.reportTasks=true`).

22 idiomas suportados (`LanguageCatalog` N0, RTL `ar`/`ur`/`fa`).
Documentação completa: [docs-site](../slider-plugin/docs-site/index.adoc) e [README inglês](../README.md).
