<!-- 译自 README.md rev 0.0.28 -->
# slider-gradle — 插件内部

- **版本**: `0.0.28`（派生自 `ws.versions.slider.plugin`）· **组**: `education.cccp` · **插件 ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · 约定 `education.cccp.build.*` `0.0.55`
- **渲染**: `asciidoc-kernel` `0.1.7` · **LLM 基础**: `codebase-gradle` `0.0.19`
- **覆盖率**: Kover 门槛 ≥ 85 %（`check` + CI）

语言：**简体中文** | [English](../README.md)

## 关键契约

- `apply` 无副作用：脚手架通过 `initSlides`；无 `afterEvaluate`。
- 配置优先级 CLI / `gradle.properties` > DSL > YAML > 默认值；配置了路径时 YAML **fail-fast**。
- 密钥**仅从环境读取**（`DeployToken`：`GITHUB_TOKEN`，其次 `GH_TOKEN`）；`deploySlides` fail-loud；目标 `pages`/`netlify`/`cloudflare`/`s3`、预览 `preview/<branch>`、`dryRun`、确定性报告、id 守卫（dry-run 也校验）与密钥脱敏。
- 类型化可缓存任务：`GenerateDashboardTask`（丰富 hub：RSS、按语言页面、`print.css`）、`RenderRevealJsTask` 按 deck 的 SHA-256 戳记（`build/slider/render-stamps`）。
- 类型化 DSL：`slider { export { formats; printTheme } }` 与 `slider { ai { enabled; provider } }`；`exportDeck` 输出 `html,pdf,png,pptx,handout,single,zip` + `export-report.{txt,json}`。
- Lint：`lintDeck`（提示）/ `validateDeck`（严格），JSON 报告供本地 VS Code 扩展读取；`check` opt-in `-Pslider.lintCheck=true`。
- 开发循环：`sliderDev`（SSE、多 deck 选择、分享链接/QR）、`newDeck`/`initDeck`（4 个 starter kit）、`scaffoldVscode`（+ 本地扩展 `slider-extension`）。
- Opt-in：AI/RAG（`slider.ai`）、Node/Playwright（`com.github.node-gradle.node`）、Firefox 报告（`-Pslider.reportTasks=true`）、dashboard（`slider.dashboard=false` 默认）。
- 版本派生自 workspace 目录 `0.0.260` + `SliderVersionAlignmentTest` 守卫。
- Gradle 9.9.4 使用者：在 `buildscript` 中强制 `kotlin-stdlib:2.5.0` + `annotations:26.0.2-1`（见根 README）。

完整指南：[英文 README](../README.md) 与 [docs-site](../docs-site/index.adoc)。
