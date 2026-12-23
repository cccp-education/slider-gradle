<!-- 译自 README.md rev 0.0.27 -->
# slider-gradle — 插件内部

- **版本**: `0.0.27`（派生自 `ws.versions.slider.plugin`）· **组**: `education.cccp` · **插件 ID**: `education.cccp.slider`
- **Toolchain**: Java 25 · Kotlin 2.5.0 · Gradle 9.9.4 · 约定 `education.cccp.build.*` `0.0.55`
- **渲染**: `asciidoc-kernel` `0.1.7` · **LLM 基础**: `codebase-gradle` `0.0.19`
- **覆盖率**: Kover 门槛 ≥ 85 %（`check` + CI）

语言：**简体中文** | [English](../README.md)

## 关键契约

- `apply` 无副作用：脚手架通过 `initSlides`；无 `afterEvaluate`。
- 配置优先级 CLI / `gradle.properties` > DSL > YAML > 默认值；YAML **fail-fast**。
- 密钥**仅从环境读取**（`DeployToken`：`GITHUB_TOKEN`，其次 `GH_TOKEN`）；`deploySlides` fail-loud。
- 类型化可缓存任务：`GenerateDashboardTask`、`RenderRevealJsTask`，按 deck 的 SHA-256 戳记（`build/slider/render-stamps`）。
- Opt-in：Node/Playwright（`com.github.node-gradle.node`）、Firefox 报告（`-Pslider.reportTasks=true`）、dashboard（`slider.dashboard=false` 默认）。
- 版本派生自 workspace 目录 + `SliderVersionAlignmentTest` 守卫。

完整指南：[英文 README](../README.md) 与 [docs-site](../docs-site/index.adoc)。
