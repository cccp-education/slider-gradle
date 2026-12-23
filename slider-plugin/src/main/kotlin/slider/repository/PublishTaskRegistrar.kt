package slider.repository

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register
import slider.SliderConfig
import slider.Slides.RevealJsSlides.TASK_ASCIIDOCTOR_REVEALJS
import slider.Slides.RevealJsSlides.TASK_PUBLISH_SLIDES
import slider.i18n.SliderMessages
import java.io.File

/**
 * Thin Gradle adapter that registers the `deploySlides` task.
 *
 * The task is configuration-cache safe: configuration and overrides are
 * resolved at configuration time (without secrets), and the token is read
 * from `GITHUB_TOKEN` / `GH_TOKEN` at execution time only.
 */
object PublishTaskRegistrar {
    fun register(project: Project) {
        val lang = SliderMessages.resolveLanguage(project)
        val buildDir =
            project.layout.buildDirectory
                .get()
                .asFile
        val configPath = project.findProperty(SliderConfig.CONFIG_PATH_KEY)?.toString().orEmpty()
        val deployRepo = project.findProperty("deck.deployRepo")?.toString()?.takeIf { it.isNotBlank() }
        val deployBranch = project.findProperty("deck.deployBranch")?.toString()?.takeIf { it.isNotBlank() }
        val deployUsername = project.findProperty("deck.deployUsername")?.toString()?.takeIf { it.isNotBlank() }
        project.tasks.register<DefaultTask>(TASK_PUBLISH_SLIDES) {
            group = SliderMessages.get("task.group.deploy", lang)
            description = SliderMessages.get("task.deploySlides.description", lang)
            dependsOn(TASK_ASCIIDOCTOR_REVEALJS)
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
                val request =
                    SlideDeploymentRequest(
                        slidesDir = slidesDir,
                        repoDir = repoDir,
                        remoteUrl = deployRepo ?: pushConf.repo.repository,
                        branch = deployBranch ?: pushConf.branch,
                        commitMessage = pushConf.message,
                        username = deployUsername ?: pushConf.repo.credentials.username,
                        password = envToken ?: pushConf.repo.credentials.password,
                    )
                when (val result = SlidePublisher.publish(request)) {
                    is SlidePublishResult.Success -> logger.lifecycle("deploySlides: published to ${request.remoteUrl} (${request.branch})")
                    is SlidePublishResult.Failure -> logger.error(result.error)
                }
            }
        }
    }
}
