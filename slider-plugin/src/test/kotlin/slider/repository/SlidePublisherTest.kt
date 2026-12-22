package slider.repository

import org.assertj.core.api.Assertions.assertThat
import org.eclipse.jgit.api.Git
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
                                credentials = RepositoryCredentials("user", "token"),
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
        )

        assertThat(File(remote, "refs/heads/main")).exists()
        assertThat(repoDir).doesNotExist()
        assertThat(slidesDir).doesNotExist()
    }
}
