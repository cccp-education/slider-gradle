package slider.repository

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register
import slider.SliderConfig
import slider.Slides.RevealJsSlides.TASK_ASCIIDOCTOR_REVEALJS
import slider.Slides.RevealJsSlides.TASK_PUBLISH_SLIDES
import slider.SlidesConfiguration
import slider.config.PluginConfigurationResolver
import slider.extension.SliderExtension
import slider.i18n.SliderMessages
import slider.revealjs.RevealJsTaskRegistrar
import java.io.File

/**
 * Thin Gradle adapter that registers the `deploySlides` task.
 *
 * The task is configuration-cache safe: configuration and overrides are
 * resolved at configuration time (without secrets), and the token is read
 * from `GITHUB_TOKEN` / `GH_TOKEN` at execution time only.
 *
 * Configuration cascade (CLI / gradle.properties > DSL > YAML > default):
 * - `slider.deploy.repo` (legacy `deck.deployRepo`)
 * - `slider.deploy.branch` (legacy `deck.deployBranch`)
 * - `slider.deploy.username` (legacy `deck.deployUsername`)
 * - `slider.dashboard` (legacy `deck.dashboard`): include hub `index.html` +
 *   `slides.json` in the deployment (default false).
 */
public object PublishTaskRegistrar {
    public fun register(project: Project) {
        val buildDir =
            project.layout.buildDirectory
                .get()
                .asFile
        project.tasks.register<DefaultTask>(TASK_PUBLISH_SLIDES) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.deploy", lang)
            description = SliderMessages.get("task.deploySlides.description", lang)
            dependsOn(TASK_ASCIIDOCTOR_REVEALJS, RevealJsTaskRegistrar.TASK_DASHBOARD_SLIDES_BUILD)
            val sliderExt = project.extensions.findByType(SliderExtension::class.java)
            val configPath = SliderConfig.resolveConfigPath(project)
            val dashboardProperty =
                PluginConfigurationResolver.resolveString(
                    project.findProperty(PluginConfigurationResolver.DASHBOARD_PROPERTY)?.toString(),
                    project.findProperty(PluginConfigurationResolver.DASHBOARD_LEGACY_PROPERTY)?.toString(),
                )
            val deployRepoProperty =
                PluginConfigurationResolver.resolveString(
                    project.findProperty(PluginConfigurationResolver.DEPLOY_REPO_PROPERTY)?.toString(),
                    project.findProperty(PluginConfigurationResolver.DEPLOY_REPO_LEGACY_PROPERTY)?.toString(),
                )
            val deployBranchProperty =
                PluginConfigurationResolver.resolveString(
                    project.findProperty(PluginConfigurationResolver.DEPLOY_BRANCH_PROPERTY)?.toString(),
                    project.findProperty(PluginConfigurationResolver.DEPLOY_BRANCH_LEGACY_PROPERTY)?.toString(),
                )
            val deployUsernameProperty =
                PluginConfigurationResolver.resolveString(
                    project.findProperty(PluginConfigurationResolver.DEPLOY_USERNAME_PROPERTY)?.toString(),
                    project.findProperty(PluginConfigurationResolver.DEPLOY_USERNAME_LEGACY_PROPERTY)?.toString(),
                )
            val dashboardDsl = sliderExt?.dashboard?.orNull
            val deployRepoDsl = sliderExt?.deployRepo?.orNull
            val deployBranchDsl = sliderExt?.deployBranch?.orNull
            val deployUsernameDsl = sliderExt?.deployUsername?.orNull
            val targetValue = project.findProperty("slider.deploy.target")?.toString().orEmpty()
            val targetId = project.findProperty("slider.deploy.targetId")?.toString().orEmpty()
            val baseUrl = project.findProperty("slider.deploy.baseUrl")?.toString().orEmpty()
            val preview = PluginConfigurationResolver.parseBoolean(project.findProperty("slider.deploy.preview")?.toString()) == true
            val dryRun = PluginConfigurationResolver.parseBoolean(project.findProperty("slider.deploy.dryRun")?.toString()) == true
            val tokenEnv = project.findProperty("slider.deploy.tokenEnv")?.toString().orEmpty()
            val prefix = project.findProperty("slider.deploy.prefix")?.toString().orEmpty()
            doFirst { task ->
                logger.info("Task description :\n\t${task.description}")
            }
            doLast {
                // The YAML file is optional: a configured-but-missing/invalid
                // file stays fail-fast, while an unconfigured path falls back
                // to the neutral configuration (default srcPath) so multi-target
                // deploys driven by `slider.deploy.*` work without a YAML file.
                val conf =
                    if (configPath.isBlank()) {
                        SlidesConfiguration()
                    } else {
                        SliderConfig.readSlidesConfigurationFile { configPath }
                    }
                val pushConf = conf.pushSlides
                val targetType = DeployTargetType.parse(targetValue)
                val slidesDir = File(buildDir, conf.srcPath ?: "docs/asciidocRevealJs")
                val branch =
                    PluginConfigurationResolver.resolveString(deployBranchProperty, deployBranchDsl)
                        ?: pushConf?.branch
                        ?: "main"
                if (targetType != DeployTargetType.PAGES) {
                    val config =
                        DeployTargetConfig(
                            type = targetType,
                            targetId = targetId,
                            baseUrl = baseUrl,
                            branch = branch,
                            preview = preview,
                            dryRun = dryRun,
                            tokenEnv = tokenEnv,
                            prefix = prefix,
                        )
                    val token = resolveTargetToken(config, dryRun)
                    val outcome = DeployDispatcher().dispatch(config, slidesDir, token)
                    val files = slidesDir.walkTopDown().count { it.isFile }
                    val success = outcome is DeployOutcome.Success
                    val url = (outcome as? DeployOutcome.Success)?.url.orEmpty()
                    val message = (outcome as? DeployOutcome.Success)?.message ?: (outcome as DeployOutcome.Failure).message
                    writeDeployReport(buildDir, DeployReport(targetType.id, DeployPlanner.resolveBranch(config), dryRun, success, url, message, files))
                    when (outcome) {
                        is DeployOutcome.Success -> logger.lifecycle("deploySlides: ${targetType.id} -> $message")
                        is DeployOutcome.Failure -> throw GradleException("deploySlides: ${outcome.message}")
                    }
                    return@doLast
                }
                if (pushConf == null) {
                    logger.warn("deploySlides: no pushSlides configuration — nothing to deploy")
                    return@doLast
                }
                val repoDir = File(buildDir, pushConf.to)
                val includeDashboard =
                    PluginConfigurationResolver.resolveBoolean(
                        property = dashboardProperty,
                        dsl = dashboardDsl,
                        yaml = conf.dashboard,
                        default = false,
                    )
                val request =
                    SlideDeploymentRequest(
                        slidesDir = slidesDir,
                        repoDir = repoDir,
                        remoteUrl =
                            PluginConfigurationResolver.resolveString(deployRepoProperty, deployRepoDsl)
                                ?: pushConf.repo.repository,
                        branch = DeployPlanner.targetBranch(branch, preview),
                        commitMessage = pushConf.message,
                        username =
                            PluginConfigurationResolver.resolveString(deployUsernameProperty, deployUsernameDsl)
                                ?: pushConf.repo.credentials.username,
                        password = if (dryRun) "dry-run" else DeployToken.fromEnvironment(),
                    )
                if (dryRun) {
                    val files = slidesDir.walkTopDown().count { it.isFile }
                    val report =
                        DeployReport(
                            target = DeployTargetType.PAGES.id,
                            branch = request.branch,
                            dryRun = true,
                            success = true,
                            url = request.remoteUrl,
                            message = "dry-run (no push)",
                            files = files,
                        )
                    writeDeployReport(buildDir, report)
                    logger.lifecycle("deploySlides: dry-run -> ${report.render()}")
                    return@doLast
                }
                when (val result = SlidePublisher.publish(request, includeDashboard)) {
                    is SlidePublishResult.Success -> {
                        val files = slidesDir.walkTopDown().count { it.isFile }
                        writeDeployReport(
                            buildDir,
                            DeployReport(
                                DeployTargetType.PAGES.id,
                                request.branch,
                                false,
                                true,
                                request.remoteUrl,
                                "published (dashboard=$includeDashboard)",
                                files,
                            ),
                        )
                        logger.lifecycle(
                            "deploySlides: published to ${request.remoteUrl} (${request.branch}, dashboard=$includeDashboard)",
                        )
                    }
                    is SlidePublishResult.Failure -> throw GradleException("deploySlides: ${result.error}")
                }
            }
        }
    }

    private fun resolveTargetToken(
        config: DeployTargetConfig,
        dryRun: Boolean,
    ): String {
        if (dryRun) return ""
        val envVar =
            config.tokenEnv.ifBlank {
                when (config.type) {
                    DeployTargetType.NETLIFY -> "NETLIFY_AUTH_TOKEN"
                    DeployTargetType.CLOUDFLARE -> "CLOUDFLARE_API_TOKEN"
                    DeployTargetType.S3 -> "AWS_SECRET_ACCESS_KEY"
                    DeployTargetType.PAGES -> DeployToken.ENV_VAR
                }
            }
        return System.getenv(envVar)?.takeIf { it.isNotBlank() }
            ?: throw GradleException("deploySlides: missing deployment token — set $envVar for target '${config.type.id}'")
    }

    private fun writeDeployReport(
        buildDir: File,
        report: DeployReport,
    ) {
        val dir = File(buildDir, "slider").apply { mkdirs() }
        dir.resolve("deploy-report.txt").writeText(report.render() + "\n")
        dir.resolve("deploy-report.json").writeText(report.toJson() + "\n")
    }
}
