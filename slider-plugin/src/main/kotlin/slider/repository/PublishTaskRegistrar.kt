package slider.repository

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register
import slider.SliderConfig
import slider.Slides.RevealJsSlides.TASK_ASCIIDOCTOR_REVEALJS
import slider.Slides.RevealJsSlides.TASK_PUBLISH_SLIDES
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
object PublishTaskRegistrar {
    fun register(project: Project) {
        val lang = SliderMessages.resolveLanguage(project)
        val buildDir =
            project.layout.buildDirectory
                .get()
                .asFile
        val configPath = project.findProperty(SliderConfig.CONFIG_PATH_KEY)?.toString().orEmpty()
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
        project.tasks.register<DefaultTask>(TASK_PUBLISH_SLIDES) {
            group = SliderMessages.get("task.group.deploy", lang)
            description = SliderMessages.get("task.deploySlides.description", lang)
            dependsOn(TASK_ASCIIDOCTOR_REVEALJS, RevealJsTaskRegistrar.TASK_DASHBOARD_SLIDES_BUILD)
            val sliderExt = project.extensions.findByType(SliderExtension::class.java)
            val dashboardDsl = sliderExt?.dashboard?.orNull
            val deployRepoDsl = sliderExt?.deployRepo?.orNull
            val deployBranchDsl = sliderExt?.deployBranch?.orNull
            val deployUsernameDsl = sliderExt?.deployUsername?.orNull
            doFirst { task ->
                logger.info("Task description :\n\t${task.description}")
            }
            doLast {
                val conf = SliderConfig.readSlidesConfigurationFile { configPath }
                val pushConf = conf.pushSlides
                if (pushConf == null) {
                    logger.warn("deploySlides: no pushSlides configuration — nothing to deploy")
                    return@doLast
                }
                val slidesDir = File(buildDir, conf.srcPath ?: "docs/asciidocRevealJs")
                val repoDir = File(buildDir, pushConf.to)
                val envToken =
                    (System.getenv("GITHUB_TOKEN") ?: System.getenv("GH_TOKEN"))
                        ?.takeIf { it.isNotBlank() }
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
                        branch =
                            PluginConfigurationResolver.resolveString(deployBranchProperty, deployBranchDsl)
                                ?: pushConf.branch,
                        commitMessage = pushConf.message,
                        username =
                            PluginConfigurationResolver.resolveString(deployUsernameProperty, deployUsernameDsl)
                                ?: pushConf.repo.credentials.username,
                        password = envToken ?: pushConf.repo.credentials.password,
                    )
                when (val result = SlidePublisher.publish(request, includeDashboard)) {
                    is SlidePublishResult.Success ->
                        logger.lifecycle(
                            "deploySlides: published to ${request.remoteUrl} (${request.branch}, dashboard=$includeDashboard)",
                        )
                    is SlidePublishResult.Failure -> throw GradleException("deploySlides: ${result.error}")
                }
            }
        }
    }
}
