package slider.repository

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.eclipse.jgit.api.Git
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.AiConfiguration
import slider.GitPushConfiguration
import slider.RepositoryConfiguration
import slider.RepositoryCredentials
import slider.SliderConfig.yamlMapper
import slider.SlidesConfiguration
import java.io.File

class SlidePublisherTest {
    @Test
    fun `publishes slides to a local bare remote and cleans up`(
        @TempDir dir: File,
    ) {
        val remote = File(dir, "remote.git")
        Git
            .init()
            .setBare(true)
            .setDirectory(remote)
            .call()
            .close()
        val slidesDir = File(dir, "docs/asciidocRevealJs").apply { mkdirs() }
        File(slidesDir, "index.html").writeText("<html>slides</html>")
        val repoDir = File(dir, "build/slides-repo")
        File(dir, "build").mkdirs()
        val config =
            SlidesConfiguration(
                srcPath = "docs/asciidocRevealJs",
                pushSlides =
                    GitPushConfiguration(
                        from = "docs/asciidocRevealJs",
                        to = "build/slides-repo",
                        repo =
                            RepositoryConfiguration(
                                name = "slides",
                                repository = remote.toURI().toString(),
                                credentials = RepositoryCredentials("user"),
                            ),
                        branch = "main",
                        message = "deploy slides",
                    ),
                ai = AiConfiguration(),
            )
        val configFile = File(dir, "slides-context.yml")
        yamlMapper.writeValue(configFile, config)
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set("managed_config_path", configFile.absolutePath)

        SlidePublisher.publish(
            project = project,
            slidesDirPath = { slidesDir.absolutePath },
            pathTo = { repoDir.absolutePath },
            env = { "token" },
        )

        assertThat(File(remote, "refs/heads/main")).exists()
        assertThat(repoDir).doesNotExist()
        assertThat(slidesDir).doesNotExist()
    }

    @Test
    fun `project properties override the configured deploy target`(
        @TempDir dir: File,
    ) {
        val remote = File(dir, "override-remote.git")
        Git
            .init()
            .setBare(true)
            .setDirectory(remote)
            .call()
            .close()
        val slidesDir = File(dir, "docs/asciidocRevealJs").apply { mkdirs() }
        File(slidesDir, "index.html").writeText("<html>slides</html>")
        val repoDir = File(dir, "build/slides-repo")
        File(dir, "build").mkdirs()
        val config =
            SlidesConfiguration(
                srcPath = "docs/asciidocRevealJs",
                pushSlides =
                    GitPushConfiguration(
                        from = "docs/asciidocRevealJs",
                        to = "build/slides-repo",
                        repo =
                            RepositoryConfiguration(
                                name = "slides",
                                repository = "https://example.invalid/unconfigured.git",
                                credentials = RepositoryCredentials("user"),
                            ),
                        branch = "wrong-branch",
                        message = "deploy slides",
                    ),
                ai = AiConfiguration(),
            )
        val configFile = File(dir, "slides-context.yml")
        yamlMapper.writeValue(configFile, config)
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set("managed_config_path", configFile.absolutePath)
        project.extensions.extraProperties.set("deck.deployRepo", remote.toURI().toString())
        project.extensions.extraProperties.set("deck.deployBranch", "main")

        SlidePublisher.publish(
            project = project,
            slidesDirPath = { slidesDir.absolutePath },
            pathTo = { repoDir.absolutePath },
            env = { "token" },
        )

        assertThat(File(remote, "refs/heads/main")).exists()
        assertThat(repoDir).doesNotExist()
    }

    @Test
    fun `publish overload fails loudly when the deployment token is missing`(
        @TempDir dir: File,
    ) {
        val slidesDir = File(dir, "docs/asciidocRevealJs").apply { mkdirs() }
        File(slidesDir, "index.html").writeText("<html>slides</html>")
        File(dir, "build").mkdirs()
        val config =
            SlidesConfiguration(
                srcPath = "docs/asciidocRevealJs",
                pushSlides =
                    GitPushConfiguration(
                        from = "docs/asciidocRevealJs",
                        to = "slides-repo",
                        repo =
                            RepositoryConfiguration(
                                name = "slides",
                                repository = "https://example.invalid/slides.git",
                                credentials = RepositoryCredentials("user"),
                            ),
                        branch = "main",
                        message = "deploy slides",
                    ),
                ai = AiConfiguration(),
            )
        val configFile = File(dir, "slides-context.yml")
        yamlMapper.writeValue(configFile, config)
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set("managed_config_path", configFile.absolutePath)

        assertThatThrownBy {
            SlidePublisher.publish(
                project = project,
                slidesDirPath = { slidesDir.absolutePath },
                pathTo = { File(dir, "build/slides-repo").absolutePath },
                env = { null },
            )
        }.isInstanceOf(GradleException::class.java)
            .hasMessageContaining("deploySlides")
            .hasMessageContaining("missing deployment token")
    }

    @Test
    fun `publish overload fails loudly when slides cannot be copied`(
        @TempDir dir: File,
    ) {
        val slidesDir = File(dir, "docs/asciidocRevealJs").apply { mkdirs() }
        File(dir, "build").mkdirs()
        val repoDir = File(dir, "build/slides-repo")
        val config =
            SlidesConfiguration(
                srcPath = "docs/asciidocRevealJs",
                pushSlides =
                    GitPushConfiguration(
                        from = "docs/asciidocRevealJs",
                        to = "build/slides-repo",
                        repo =
                            RepositoryConfiguration(
                                name = "slides",
                                repository = "https://example.invalid/slides.git",
                                credentials = RepositoryCredentials("user"),
                            ),
                        branch = "main",
                        message = "deploy slides",
                    ),
                ai = AiConfiguration(),
            )
        val configFile = File(dir, "slides-context.yml")
        yamlMapper.writeValue(configFile, config)
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set("managed_config_path", configFile.absolutePath)

        assertThatThrownBy {
            SlidePublisher.publish(
                project = project,
                slidesDirPath = { slidesDir.absolutePath },
                pathTo = { repoDir.absolutePath },
                env = { "token" },
            )
        }.isInstanceOf(GradleException::class.java)
            .hasMessageContaining("deploySlides")
            .hasMessageContaining("Cannot copy slides")
    }

    @Test
    fun `standalone deployment excludes hub index and slides json`(
        @TempDir dir: File,
    ) {
        val remote = File(dir, "standalone.git")
        Git
            .init()
            .setBare(true)
            .setDirectory(remote)
            .call()
            .close()
        val slidesDir = File(dir, "docs/asciidocRevealJs").apply { mkdirs() }
        File(slidesDir, "deck.html").writeText("<html>deck</html>")
        File(slidesDir, "index.html").writeText("<html>hub</html>")
        File(slidesDir, "slides.json").writeText("[]")
        File(slidesDir, "feed.xml").writeText("<rss/>")
        File(slidesDir, "print.css").writeText("body{}")
        File(slidesDir, "lang-en.html").writeText("<html>en</html>")
        File(dir, "build").mkdirs()
        val request =
            SlideDeploymentRequest(
                slidesDir = slidesDir,
                repoDir = File(dir, "build/slides-repo"),
                remoteUrl = remote.toURI().toString(),
                branch = "main",
                commitMessage = "deploy deck",
                username = "user",
                password = "token",
            )

        val result = SlidePublisher.publish(request, includeDashboard = false)

        assertThat(result).isEqualTo(SlidePublishResult.Success)
        val checkout = File(dir, "checkout")
        Git
            .cloneRepository()
            .setURI(remote.toURI().toString())
            .setDirectory(checkout)
            .setBranchesToClone(listOf("refs/heads/main"))
            .setBranch("main")
            .call()
            .close()
        assertThat(File(checkout, "deck.html")).exists()
        assertThat(File(checkout, "index.html")).doesNotExist()
        assertThat(File(checkout, "slides.json")).doesNotExist()
        assertThat(File(checkout, "feed.xml")).doesNotExist()
        assertThat(File(checkout, "print.css")).doesNotExist()
        assertThat(File(checkout, "lang-en.html")).doesNotExist()
    }

    @Test
    fun `hub deployment includes index slides json feed print css and language pages`(
        @TempDir dir: File,
    ) {
        val remote = File(dir, "hub.git")
        Git
            .init()
            .setBare(true)
            .setDirectory(remote)
            .call()
            .close()
        val slidesDir = File(dir, "docs/asciidocRevealJs").apply { mkdirs() }
        File(slidesDir, "deck.html").writeText("<html>deck</html>")
        File(slidesDir, "index.html").writeText("<html>hub</html>")
        File(slidesDir, "slides.json").writeText("[]")
        File(slidesDir, "feed.xml").writeText("<rss/>")
        File(slidesDir, "print.css").writeText("body{}")
        File(slidesDir, "lang-en.html").writeText("<html>en</html>")
        File(dir, "build").mkdirs()
        val request =
            SlideDeploymentRequest(
                slidesDir = slidesDir,
                repoDir = File(dir, "build/slides-repo"),
                remoteUrl = remote.toURI().toString(),
                branch = "main",
                commitMessage = "deploy hub",
                username = "user",
                password = "token",
            )

        val result = SlidePublisher.publish(request, includeDashboard = true)

        assertThat(result).isEqualTo(SlidePublishResult.Success)
        val checkout = File(dir, "checkout")
        Git
            .cloneRepository()
            .setURI(remote.toURI().toString())
            .setDirectory(checkout)
            .setBranchesToClone(listOf("refs/heads/main"))
            .setBranch("main")
            .call()
            .close()
        assertThat(File(checkout, "index.html")).exists()
        assertThat(File(checkout, "slides.json")).exists()
        assertThat(File(checkout, "feed.xml")).exists()
        assertThat(File(checkout, "print.css")).exists()
        assertThat(File(checkout, "lang-en.html")).exists()
    }
}
