package slider.repository

import org.gradle.api.Project
import slider.SliderConfig.localConf
import java.io.File

/**
 * Thin Gradle adapter that orchestrates the full slide-publish pipeline.
 *
 * Reads the YAML configuration via [localConf], builds a
 * [SlideDeploymentRequest], and delegates file-system preparation to
 * [SlideDeployer] and Git wire operations to [JGitSlidePusher].
 *
 * This object replaces the former [slider.SliderManager.Git] nested object.
 */
object SlidePublisher {
    /**
     * Full publish pipeline:
     * - Creates a clean temporary repo directory at [pathTo]
     * - Copies slides from [slidesDirPath] into it via [SlideDeployer]
     * - Commits and pushes if the copy succeeds
     * - Cleans up both the repo dir and the source slides dir on success
     */
    fun publish(
        project: Project,
        slidesDirPath: () -> String,
        pathTo: () -> String,
    ) {
        val conf = project.localConf
        val slidesDir = File(slidesDirPath())
        val repoDir = File(pathTo())
        val pushConf = conf.pushSlides ?: return
        val overrideRepo = project.findProperty("deck.deployRepo")?.toString()?.takeIf { it.isNotBlank() }
        val overrideBranch = project.findProperty("deck.deployBranch")?.toString()?.takeIf { it.isNotBlank() }
        val overrideUsername = project.findProperty("deck.deployUsername")?.toString()?.takeIf { it.isNotBlank() }
        val envToken =
            (System.getenv("GITHUB_TOKEN") ?: System.getenv("GH_TOKEN"))
                ?.takeIf { it.isNotBlank() }
        val request =
            SlideDeploymentRequest(
                slidesDir = slidesDir,
                repoDir = repoDir,
                remoteUrl = overrideRepo ?: pushConf.repo.repository,
                branch = overrideBranch ?: pushConf.branch,
                commitMessage = pushConf.message,
                username = overrideUsername ?: pushConf.repo.credentials.username,
                password = envToken ?: pushConf.repo.credentials.password,
            )

        val repoResult = SlideDeployer.createRepoDir(repoDir)
        if (repoResult is RepoDirResult.Failure) {
            project.logger.error("Cannot create repo dir: ${repoResult.error}")
            return
        }

        val copyResult = SlideDeployer.copySlides(request)
        if (copyResult is CopyResult.Failure) {
            project.logger.error("Cannot copy slides: ${copyResult.error}")
            SlideDeployer.cleanupRepoDir(request)
            return
        }

        val commitResult = JGitSlidePusher.initAndCommit(request)
        if (commitResult is CommitResult.Failure) {
            project.logger.error("Cannot init and commit: ${commitResult.error}")
            SlideDeployer.cleanupRepoDir(request)
            return
        }

        val pushResult = JGitSlidePusher.push(request)
        if (pushResult is SlidePushResult.Failure) {
            project.logger.error("Cannot push slides: ${pushResult.error}")
            SlideDeployer.cleanupRepoDir(request)
            return
        }

        SlideDeployer.cleanupRepoDir(request)
        SlideDeployer.cleanupSlidesDir(request)
    }
}
