import build.CucumberTaskSpec
import build.workspace.WorkspaceCatalogCoordinates

// ── buildscript resolutionStrategy ────────────────────────────────────────────────
// Gradle 9.5.1 pinne annotations:13.0 (Kotlin embedded) en strictly.
// koog-agents 0.8.0 → koog-utils/koog-http-client-core/koog-prompt-llm →
// annotations:26.0.2-1. Codebase-plugin exclut koog-agents mais les sous-modules
// koog transitifs contournent l'exclusion. Solution : forcer annotations:26.0.2-1.
buildscript {
    repositories {
        mavenLocal()
        mavenCentral()
    }
    configurations.all { resolutionStrategy { force("org.jetbrains:annotations:26.0.2-1") } }
}

plugins {
    `java-library`
    alias(libs.plugins.publish)
    alias(libs.plugins.codebase)
    // CNV-27 — ergonomic components facade: gradle-plugin, publishing, quality,
    // lint, kover and hygiene composed from the conventions source tree.
    id("education.cccp.build.components.plugin")
    id("education.cccp.build.functional-test")
    id("education.cccp.build.cucumber")
    id("education.cccp.build.logback-exclusion")
}

// CNV-HYG-3 — `slider-plugin/` is the Gradle build directory while the git
// repository root holds `.github/` and `CHANGELOG.md`.
hygieneConventions {
    actionsPinned {
        enabled = true
        rootDir = rootProject.projectDir.parentFile
    }
    changelog {
        enabled = true
        file = "../CHANGELOG.md"
    }
    evals {
        enabled = true
    }
}

group = "education.cccp"
val publishedSliderVersion =
    ws.versions.slider
        .plugin
        .get()
val releaseSliderVersion =
    providers
        .gradleProperty("slider.releaseVersion")
        .orNull
        ?.takeIf { it.isNotBlank() }
version = releaseSliderVersion ?: publishedSliderVersion

repositories {
    mavenCentral()
    gradlePluginPortal()
    listOf(
        "https://repo.gradle.org/gradle/libs-releases/",
        "https://plugins.gradle.org/m2/",
//        "https://maven.xillio.com/artifactory/libs-release/",
        "https://mvnrepository.com/repos/springio-plugins-release",
        "https://archiva-repository.apache.org/archiva/repository/public/",
    ).forEach(::maven)
}

// PINS-BOM-5 — channel-aware workspace-bom platform derived from the `ws` catalogue.
val workspaceBomPlatform: String =
    WorkspaceCatalogCoordinates.workspaceBomNotation(
        providers.gradleProperty("channel").getOrElse("central"),
        ws.versions.workspace.bom
            .get(),
    )

dependencies {
    compileOnly(platform(workspaceBomPlatform))
    testImplementation(platform(workspaceBomPlatform))

    // Issue #5 (rollout) — a Gradle plugin must not force a Kotlin line onto the
    // consumer's buildscript classpath. `implementation` published
    // `kotlin-stdlib-jdk8:2.5.0`, colliding with the Kotlin embedded in
    // Gradle 9.9.4 (2.4.21) in `build.gradle.kts`. The stdlib is provided by the
    // Gradle runtime.
    compileOnly(kotlin("stdlib-jdk8"))

    implementation(gradleApi())
    implementation(gradleKotlinDsl())
    implementation(libs.asciidoc.kernel) {
        // PINS-BOM-5 — the kernel's api platform must not drag our BOM back to its build-time version.
        exclude(group = "education.cccp", module = "workspace-bom")
    }
    implementation(libs.asciidoctorj)
    implementation(libs.node.gradle)
    implementation(libs.playwright)
    implementation(libs.zxing.core)

    api(libs.bundles.slider)
    api(libs.bundles.jgit)
    api(libs.commons.io)

    // N0 contracts — i18n (internationalisation deck, EPIC SLD-3)
    implementation(ws.i18n.contracts)

    // N1 codebase — LLM socle (EPIC SLD-8 US-8.2): LlmBuildService + LlmProvider
    implementation(ws.codebase.plugin)

    // koog-agents — orchestration DSL (EPIC SLD-8 US-8.3): DeckPipelineGraph.
    // Not transitive via codebase (codebase exposes it as `implementation`),
    // so slider depends on it directly via the BOM constraint.
    implementation(libs.koog.agents) {
        exclude(group = "org.jetbrains", module = "annotations")
    }

    // Coroutines - IMPORTANT for the asynchronous tests
    testImplementation(libs.bundles.coroutines)

    testImplementation(libs.slf4j)
    testRuntimeOnly(libs.logback)

    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.mockito.junit.jupiter)

    // Cucumber dependencies (runner + steps)
    testImplementation(libs.bundles.cucumber)

    // Playwright E2E tests
    testImplementation(libs.playwright)

    // functionalTest additional deps (convention fournit gradleTestKit + junit + assertj)
    functionalTestConventions {
        additionalDependencies =
            listOf(
                "org.slf4j:slf4j-api:2.0.17",
                "ch.qos.logback:logback-classic:1.5.26",
                libs.mockito.kotlin
                    .get()
                    .toString(),
                libs.mockito.junit.jupiter
                    .get()
                    .toString(),
            )
    }
}

// Cucumber features/steps dirs (step definitions in src/test/scenarios)
cucumberConventions {
    featuresDir = "src/test/features"
    scenariosDir = "src/test/scenarios"
    shardCoverageEnabled = true
    shardRunnersDir = "src/test/scenarios/slider/steps"
    shardRunnerPrefix = "CucumberShard"
    shardRunnerSuffix = "Runner.kt"
    shardRequiredExclusions = listOf("@wip", "@integration")
    shardTagPartitionedOverlap = true
    shardMinCount = 5
    shardBuildScript = "build.gradle.kts"
    shardCiWorkflow = "../.github/workflows/full-tests.yml"
    shardCiContract = "../ci/run.sh"
    shardUnitWorkflowCommand = "ci/run.sh test"
    shardCiContractCommand = "./gradlew test"
    functionalShardCoverageEnabled = true
    functionalTestDir = "src/functionalTest/kotlin"
    functionalClassSuffix = "FunctionalTest.kt"
    functionalShardSelector = "workflow-tests"
    functionalShardPackagePrefix = "slider."
    functionalShardTaskPattern = ""
    // ── CI shards (parallel `full-tests.yml`) ──────────────────────────────────
    // Exhaustive, disjoint feature shards of the aggregate `CucumberTestRunner`,
    // so the BDD suite runs across several CI machines in parallel. Exhaustiveness
    // and disjointness are guarded by slider.ci.SliderCucumberShardCoverageTest.
    // Each shard keeps the one-JVM/aggregate efficiency; no shard needs ffmpeg or
    // Chromium — every slider feature is pure-domain.
    additionalTasks =
        listOf(
            CucumberTaskSpec(
                name = "cucumberTestShardCore",
                runnerClass = "slider.steps.CucumberShardCoreRunner",
                timeoutMinutes = 30,
            ),
            CucumberTaskSpec(
                name = "cucumberTestShardI18n",
                runnerClass = "slider.steps.CucumberShardI18nRunner",
                timeoutMinutes = 30,
            ),
            CucumberTaskSpec(
                name = "cucumberTestShardTranslation",
                runnerClass = "slider.steps.CucumberShardTranslationRunner",
                timeoutMinutes = 30,
            ),
            CucumberTaskSpec(
                name = "cucumberTestShardRepository",
                runnerClass = "slider.steps.CucumberShardRepositoryRunner",
                timeoutMinutes = 30,
            ),
            CucumberTaskSpec(
                name = "cucumberTestShardDecomposition",
                runnerClass = "slider.steps.CucumberShardDecompositionRunner",
                timeoutMinutes = 30,
            ),
            CucumberTaskSpec(
                name = "cucumberTestShardContent",
                runnerClass = "slider.steps.CucumberShardContentRunner",
                timeoutMinutes = 30,
            ),
            CucumberTaskSpec(
                name = "cucumberTestShardPipeline",
                runnerClass = "slider.steps.CucumberShardPipelineRunner",
                timeoutMinutes = 30,
            ),
        )
}

// Exclude Cucumber step definitions from the unit `test` task.
// The convention plugin excludes `*.scenarios.*` by default, but this
// project uses the `slider.steps` package, so we add a matching filter.
tasks.named<Test>("test") {
    filter {
        excludeTestsMatching("slider.steps.**")
    }
}

tasks.withType<Test>().configureEach {
    // SLD-BUILD-5 — anti split-brain guard inputs (build version vs published
    // workspace catalog vs local version catalog).
    systemProperty("slider.build.version", version.toString())
    systemProperty("slider.publishedCatalog.version", publishedSliderVersion)
    systemProperty("slider.localCatalog.version", libs.versions.slider.get())
    systemProperty("slider.release.version", releaseSliderVersion.orEmpty())
    // SLD-E2E-3 — the WCAG contrast report is consumed by the root consumer's
    // strict `auditDeckRender` gate (root `build/slider/contrast-report.json`).
    val contrastReportFile =
        layout.projectDirectory
            .file("../build/slider/contrast-report.json")
            .asFile
            .absolutePath
    systemProperty("slider.contrastReport", contrastReportFile)
    if (name == "test") {
        outputs.file(contrastReportFile)
    }
    // Playwright visual tests load pre-generated HTML fixtures from the root
    // project's asciidoctorRevealJs output (real Gradle home, JRuby gem present).
    // This decouples visual validation from GradleRunner's isolated JRuby (S-023).
    // LTR fixture: build/playwright-fixtures/ltr/
    // RTL fixture: build/playwright-fixtures/rtl/ (requires -Planguage=ar)
    systemProperty(
        "playwright.ltr.fixtures.dir",
        layout.projectDirectory
            .dir("../build/playwright-fixtures/ltr")
            .asFile.absolutePath,
    )
    systemProperty(
        "playwright.rtl.fixtures.dir",
        layout.projectDirectory
            .dir("../build/playwright-fixtures/rtl")
            .asFile.absolutePath,
    )
}

gradlePlugin {
    plugins {
        vcsUrl = "https://github.com/cccp-education/slider-gradle.git"
        website = "https://cccp.education"
        create("slider") {
            id =
                libs.plugins.slider
                    .get()
                    .pluginId
            implementationClass = "slider.SliderPlugin"
            displayName = "Slider Plugin"
            description =
                "Gradle plugin that compiles AsciiDoc sources into Reveal.js HTML presentations " +
                "with 22 languages, incremental per-deck rendering and optional RAG/LLM authoring."
            listOf(
                "revealjs",
                "slide-generator",
                "slide",
                "jgit",
                "asciidoc",
                "langchain4j",
                "ollama",
                "mistral-ai",
                "huggingface",
                "gemini",
                "rag",
                "22-languages",
                "kotlin-DSL",
            ).run(tags::set)
        }
        create("slider-translator") {
            id = "education.cccp.slider.translator"
            implementationClass = "slider.translate.TranslatorPlugin"
            displayName = "Slider Translator Plugin"
            description = "Gradle plugin for slide translation across 22 languages."
            tags.set(listOf("translation", "i18n", "llm", "ollama", "22-languages", "kotlin-DSL"))
        }
    }
}

publishingConventions {
    publicationType = "PLUGIN"
    pomName = "Slider Gradle Plugin"
    pomDescription =
        "Gradle plugin that compiles AsciiDoc sources into Reveal.js HTML presentations " +
        "(22 languages, incremental rendering, optional RAG/LLM authoring)."
}

koverConventions {
    enabled = true
    threshold = 85.0
}

// SLD-E2E-4 — Plugin Portal compatibility declaration (proven in CI with
// Configuration Cache + Isolated Projects enabled in root consumer builds).
gradlePluginConventions {
    configurationCache = true
    isolatedProjects = true
}
