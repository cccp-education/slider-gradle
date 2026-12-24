<!-- 译自 README.md rev 0.0.28 -->
# slider-gradle — 使用者指南

> Gradle 插件，将 AsciiDoc 源文件编译为 Reveal.js HTML 演示文稿，并可选提供 RAG + LLM 创作流水线。

- **版本**: `0.0.28` · **组**: `education.cccp` · **插件 ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4
- **渲染**: `asciidoc-kernel` `0.1.7` · **LLM 基础**: `codebase-gradle` `0.0.19`
- **构建**: `./gradlew asciidoctorRevealJs` · **测试**: `test` + `functionalTest` + `cucumberTest`
- **覆盖率**: Kover 门槛 ≥ 85 %（接入 `check` 和 CI）

语言：**简体中文** | [English](../README.md)

## 快速开始

在 Gradle 9.9.4 上，请按[英文 README](../README.md) 添加 `buildscript` 强制块
（`kotlin-stdlib:2.5.0`、`annotations:26.0.2-1`），否则解析失败于
`org.jetbrains:annotations strictly 13.0`。

```kotlin
plugins {
    id("education.cccp.slider") version "0.0.28"
    // Opt-in Node/Playwright: id("com.github.node-gradle.node")
}
```

插件在 `apply` 时**没有任何副作用**。脚手架通过显式任务执行：

```bash
./gradlew initSlides                 # slides/, slides-context.yml, example-deck-context.yml
./gradlew asciidoctorRevealJs        # HTML 渲染（按 deck 增量）
./gradlew sliderDev                  # 本地服务器 + SSE 热重载 + 分享链接/二维码
./gradlew newDeck -PdeckName=my-topic -PdeckTemplate=workshop
```

配置优先级：CLI / `gradle.properties` > DSL > YAML > 默认值：
`configPath` (`managed_config_path`)、`language`、`supportedLanguages`、
`dashboard` (`slider.dashboard`，默认 `false`)、`deployRepo/Branch/Username`
(`slider.deploy.*`，兼容 `deck.deploy*`)、`endpointUrl` (`slider.endpointUrl`，
默认空值)、`export { formats; printTheme }` (`deck.exportFormats`,
`deck.printTheme`)、`ai { enabled; provider }` (`slider.ai`, `ai.provider`)、
`slider.lintCheck`、`slider.reportTasks`（默认 `false`）。

## 安全与部署

- 令牌**仅从环境变量读取**：`GITHUB_TOKEN`，其次 `GH_TOKEN`（pages）；
  多平台目标使用 `NETLIFY_AUTH_TOKEN`、`CLOUDFLARE_API_TOKEN`、
  `AWS_SECRET_ACCESS_KEY`（或 `slider.deploy.tokenEnv`）；YAML 中不再有 `password`。
- `deploySlides` 任何失败都会抛出 `GradleException`（fail-loud）。
- 目标 `pages`/`netlify`/`cloudflare`/`s3`、预览分支 `preview/<branch>`、
  `-Pslider.deploy.dryRun=true`（无副作用校验目标）、报告
  `build/slider/deploy-report.{txt,json}`、密钥脱敏。
- YAML 配置 **fail-fast**（配置了路径时）；未配置 `configPath` 时使用中性配置
  （多目标部署无需 YAML）。
- `dashboard` 为 **opt-in**（默认 `false`）；`generateDashboard` 为类型化、可缓存任务。
- Node/Playwright 为 **opt-in**：应用 `com.github.node-gradle.node` 后才有 `serveSlides`、`previewDeck`、`installPlaywright`、`visualTest`。

## 主要任务

`initSlides`, `newDeck`/`initDeck`, `listDeckTemplates`, `asciidoctorRevealJs`,
`cleanBuild`（不在常规路径上）, `generateDashboard`, `sliderDev`,
`deploySlides`, `exportDeck`（html, pdf, png, pptx, handout, single, zip）,
`listThemes`, `scaffoldVscode`（本地扩展 `slider-extension`）,
`lintDeck`/`validateDeck`, `auditDeckRender`, `smokeTest`,
`generateRevealUiMessages`, `reindexRag`, `proposeDeckContext`, `generateDeck`,
`generateDeckPipeline`, `translateDeck`,
`scanDeckDefects`/`repairDeckDefects`, `scanDeckRefusals`/`reopenDeckRefusals`,
`scanIncompleteDecks`/`reopenIncompleteDecks`,
`reportTests`/`reportFunctionalTests`（opt-in `-Pslider.reportTasks=true`）。

支持 22 种语言（`LanguageCatalog` N0，RTL `ar`/`ur`/`fa`）。
完整文档：[docs-site](../slider-plugin/docs-site/index.adoc) 与 [英文 README](../README.md)。
