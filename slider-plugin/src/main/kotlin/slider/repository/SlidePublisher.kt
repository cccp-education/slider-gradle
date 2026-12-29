package slider.repository

import org.gradle.api.GradleException
import org.gradle.api.Project
import slider.SliderConfig.localConf
import java.io.File

/**
 * Outcome of a slide publication attempt.
 */
public sealed class SlidePublishResult {
    public data object Success : SlidePublishResult()

    public data class Failure(
        val error: String,
    ) : SlidePublishResult()
}

/**
 * Thin Gradle adapter that orchestrates the full slide-publish pipeline.
 *
 * Reads the YAML configuration via [localConf], builds a
 * [SlideDeploymentRequest], and delegates file-system preparation to
 * [SlideDeployer] and Git wire operations to [JGitSlidePusher].
 *
 * This object replaces the former [slider.SliderManager.Git] nested object.
 */
public object SlidePublisher {
    /**
     * Full publish pipeline without Gradle `Project` access (configuration-cache
     * safe): creates the clean temporary repo dir, copies slides, commits and
     * pushes, then cleans up.
     */
    public fun publish(
        request: SlideDeploymentRequest,
        includeDashboard: Boolean = true,
    ): SlidePublishResult {
        val repoResult = SlideDeployer.createRepoDir(request.repoDir)
        if (repoResult is RepoDirResult.Failure) {
            return SlidePublishResult.Failure("Cannot create repo dir: ${repoResult.error}")
        }

        val copyResult = SlideDeployer.copySlides(request)
        if (copyResult is CopyResult.Failure) {
            SlideDeployer.cleanupRepoDir(request)
            return SlidePublishResult.Failure("Cannot copy slides: ${copyResult.error}")
        }

        if (!includeDashboard) {
            request.repoDir.resolve("index.html").delete()
            request.repoDir.resolve("slides.json").delete()
            request.repoDir.resolve("feed.xml").delete()
            request.repoDir.resolve("print.css").delete()
            request.repoDir
                .listFiles { file -> file.isFile && file.name.startsWith("lang-") && file.extension == "html" }
                .orEmpty()
                .forEach { file -> file.delete() }
        }

        val commitResult = JGitSlidePusher.initAndCommit(request)
        if (commitResult is CommitResult.Failure) {
            SlideDeployer.cleanupRepoDir(request)
            return SlidePublishResult.Failure("Cannot init and commit: ${commitResult.error}")
        }

        val pushResult = JGitSlidePusher.push(request)
        if (pushResult is SlidePushResult.Failure) {
            SlideDeployer.cleanupRepoDir(request)
            return SlidePublishResult.Failure("Cannot push slides: ${pushResult.error}")
        }

        SlideDeployer.cleanupRepoDir(request)
        SlideDeployer.cleanupSlidesDir(request)
        return SlidePublishResult.Success
    }

    /**
     * Gradle-facing overload kept for tests and direct callers: resolves the
     * configuration from [project] and delegates to [publish].
     */
    public fun publish(
        project: Project,
        slidesDirPath: () -> String,
        pathTo: () -> String,
        env: (String) -> String? = System::getenv,
    ) {
        val conf = project.localConf
        val slidesDir = File(slidesDirPath())
        val repoDir = File(pathTo())
        val pushConf = conf.pushSlides ?: return
        val overrideRepo = project.findProperty("deck.deployRepo")?.toString()?.takeIf { it.isNotBlank() }
        val overrideBranch = project.findProperty("deck.deployBranch")?.toString()?.takeIf { it.isNotBlank() }
        val overrideUsername = project.findProperty("deck.deployUsername")?.toString()?.takeIf { it.isNotBlank() }
        val token = DeployToken.fromEnvironment(env)
        val request =
            SlideDeploymentRequest(
                slidesDir = slidesDir,
                repoDir = repoDir,
                remoteUrl = overrideRepo ?: pushConf.repo.repository,
                branch = overrideBranch ?: pushConf.branch,
                commitMessage = pushConf.message,
                username = overrideUsername ?: pushConf.repo.credentials.username,
                password = token,
            )

        when (val result = publish(request, includeDashboard = conf.dashboard ?: true)) {
            is SlidePublishResult.Success -> Unit
            is SlidePublishResult.Failure -> throw GradleException("deploySlides: ${result.error}")
        }
    }
}
