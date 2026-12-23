package slider.revealjs

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register
import slider.i18n.SliderMessages
import java.io.File

/**
 * Thin Gradle adapter that registers the three Reveal.js-related tasks:
 *
 * - `cleanBuild`             → deletes the previous build artifacts
 *   ([CleanBuildTarget] domain).
 * - `asciidoctorRevealJs`    → renders AsciiDoc sources into Reveal.js HTML
 *   through the engine-neutral `asciidoc-kernel` renderer
 *   ([RevealJsAttributesSpec] + [SlideSourceDir] + [RevealJsOutputDir] domains).
 * - `generateDashboard`      → writes the `slides.json` dashboard payload
 *   and copies the source `index.html` ([SlideMetadataScanner] +
 *   [DashboardJsonSerializer] domains).
 *
 * Pure rendering data lives in [slider.revealjs] value objects; this object
 * only translates that data into Gradle task declarations.
 */
object RevealJsTaskRegistrar {
    /**
     * Registers the three Reveal.js tasks on [project], wired in dependency
     * order: `cleanBuild` → `asciidoctorRevealJs` → `generateDashboard`.
     */
    fun register(project: Project) {
        registerCleanBuildTask(project)
        registerAsciidoctorRevealJsTask(project)
        registerDashboardTask(project)
        DeckRenderAuditTaskRegistrar.register(project)
        project.tasks.register<SliderSmokeTask>("smokeTest") {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.verify", lang)
            description = SliderMessages.get("task.smokeTest.description", lang)
            outputDir.set(project.layout.buildDirectory.dir("smoke"))
            reportFile.set(project.layout.buildDirectory.file("smoke/report.json"))
        }
    }

    /**
     * Registers the `cleanBuild` task — deletes previously generated
     * presentation artifacts via [CleanBuildTarget].
     */
    fun registerCleanBuildTask(project: Project) {
        val outputDir =
            RevealJsOutputDir(
                project.layout.buildDirectory
                    .get()
                    .asFile,
            ).asFile()
        project.tasks.register<DefaultTask>(TASK_CLEAN_SLIDES_BUILD) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.build", lang)
            description = SliderMessages.get("task.cleanBuild.description", lang)
            doFirst {
                val report = CleanBuildTarget(outputDir).collect()
                logger.lifecycle(
                    SliderMessages.format(
                        "task.cleanBuild.cleaned",
                        lang,
                        report.cleanedCount(),
                        outputDir.absolutePath,
                        report.slidesJsonDeleted,
                        report.imagesDirDeleted,
                        report.htmlFilesDeleted,
                    ),
                )
            }
        }
    }

    /**
     * Registers the core `asciidoctorRevealJs` task — renders every AsciiDoc
     * deck into a Reveal.js HTML presentation through the `asciidoc-kernel`
     * renderer (bundled converter + runtime), using the configured
     * [RevealJsAttributesSpec] and the resolved source/output directories.
     */
    fun registerAsciidoctorRevealJsTask(project: Project) {
        val sourceDir = SlideSourceDir(project.layout.projectDirectory.asFile)
        val outputDir =
            RevealJsOutputDir(
                project.layout.buildDirectory
                    .get()
                    .asFile,
            )
        project.tasks.register<RenderRevealJsTask>(TASK_ASCIIDOCTOR_REVEALJS) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.generate", lang)
            description = SliderMessages.get("task.asciidoctorRevealJs.description", lang)
            dependsOn(TASK_CLEAN_SLIDES_BUILD)
            finalizedBy(TASK_DASHBOARD_SLIDES_BUILD)
            this.sourceDir.set(project.layout.projectDirectory.dir("slides/misc"))
            this.outputDir.set(project.layout.buildDirectory.dir("docs/asciidocRevealJs"))
            val endpointUrl =
                slider.config.PluginConfigurationResolver.resolveString(
                    project.findProperty(slider.config.PluginConfigurationResolver.ENDPOINT_URL_PROPERTY)?.toString(),
                    project.extensions
                        .findByType(slider.extension.SliderExtension::class.java)
                        ?.endpointUrl
                        ?.orNull,
                ) ?: ""
            this.attributes.set(
                RevealJsAttributesSpec.DEFAULT
                    .withOverrides(
                        mapOf(RevealJsAttributeKeys.ENDPOINT_URL to endpointUrl),
                    ).attributes,
            )
            language.set(SliderMessages.resolveLanguage(project))
            engine.set(project.findProperty("prevealjs.engine") as? String ?: RevealJsRenderSettings.ENGINE_ASCIIDOCTORJ)
            buildGradleFile.set(
                project.layout.projectDirectory
                    .file("build.gradle.kts")
                    .asFile.absolutePath,
            )
            val themesDir =
                project.layout.projectDirectory
                    .dir("slides/themes")
                    .asFile
            val themesTree = project.fileTree(themesDir)
            themesTree.setIncludes(listOf("*.css"))
            themeFiles.from(themesTree)
            logger.info("Slide source absolute path: ${sourceDir.asFile().absolutePath}")
            logger.info("Slide output directory: ${outputDir.asFile().absolutePath}")
        }
    }

    /**
     * Registers the `generateDashboard` task — writes `slides.json` and
     * copies the source `index.html` into the build output dir.
     */
    fun registerDashboardTask(project: Project) {
        val sourceDir = SlideSourceDir(project.layout.projectDirectory.asFile)
        val outputDir =
            RevealJsOutputDir(
                project.layout.buildDirectory
                    .get()
                    .asFile,
            )
        val customDashboardTemplate: File? =
            (project.findProperty("deck.dashboardTemplate") as? String)
                ?.takeIf { it.isNotBlank() }
                ?.let { project.file(it) }

        project.tasks.register<DefaultTask>(TASK_DASHBOARD_SLIDES_BUILD) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.generate", lang)
            description = SliderMessages.get("task.generateDashboard.description", lang)
            dependsOn(TASK_ASCIIDOCTOR_REVEALJS)
            val dashboardProperty =
                slider.config.PluginConfigurationResolver.resolveString(
                    project.findProperty(slider.config.PluginConfigurationResolver.DASHBOARD_PROPERTY)?.toString(),
                    project.findProperty(slider.config.PluginConfigurationResolver.DASHBOARD_LEGACY_PROPERTY)?.toString(),
                )
            val dashboardDsl =
                project.extensions
                    .findByType(slider.extension.SliderExtension::class.java)
                    ?.dashboard
                    ?.orNull
            val configPath = slider.SliderConfig.resolveConfigPath(project)
            doLast {
                val yamlDashboard =
                    if (configPath.isBlank()) {
                        null
                    } else {
                        slider.SliderConfig.readSlidesConfigurationFile { configPath }.dashboard
                    }
                val dashboardEnabled =
                    slider.config.PluginConfigurationResolver.resolveBoolean(
                        property = dashboardProperty,
                        dsl = dashboardDsl,
                        yaml = yamlDashboard,
                        default = false,
                    )
                val output = outputDir.asFile()
                output.mkdirs()
                if (!dashboardEnabled) {
                    output.resolve("index.html").delete()
                    output.resolve("slides.json").delete()
                    logger.lifecycle(
                        "generateDashboard: disabled (enable with -Pslider.dashboard=true, " +
                            "slider { dashboard = true } or slides-context.yml dashboard: true)",
                    )
                    return@doLast
                }
                // Log the source index.html content for traceability
                sourceDir
                    .asFile()
                    .listFiles()
                    ?.find { it.name == "index.html" }
                    ?.readText()
                    ?.trimIndent()
                    ?.run { "index.html:\n$this" }
                    ?.run(logger::info)

                val slidesJsonFile = output.resolve("slides.json")

                // Scan .adoc files via the domain scanner
                val metas = SlideMetadataScanner.scan(sourceDir.asFile())
                println(metas)

                // Serialise slides metadata to JSON via the domain serializer
                DashboardJsonSerializer.serialize(metas).run(slidesJsonFile::writeText)

                // Generate the presentations home page. A custom template can be
                // supplied with -Pdeck.dashboardTemplate=<path>.
                val indexFile = output.resolve("index.html")
                if (customDashboardTemplate != null) {
                    customDashboardTemplate.copyTo(indexFile, overwrite = true)
                } else {
                    indexFile.writeText(DashboardHtmlRenderer.render(metas))
                }

                println(SliderMessages.get("task.generateDashboard.success", lang))
                println(SliderMessages.get("task.generateDashboard.generated", lang))
                println("   - ${indexFile.absolutePath}")
                println("   - ${slidesJsonFile.absolutePath}")
                println(SliderMessages.format("task.generateDashboard.presentations", lang, metas.size))
            }
        }
    }

    /**
     * Task names — kept here so the slider.revealjs domain owns the
     * identifiers of the tasks it registers.
     */
    const val TASK_CLEAN_SLIDES_BUILD = "cleanBuild"
    const val TASK_ASCIIDOCTOR_REVEALJS = "asciidoctorRevealJs"
    const val TASK_DASHBOARD_SLIDES_BUILD = "generateDashboard"
}
