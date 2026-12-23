package slider.config

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.SliderConfig
import slider.extension.SliderExtension
import java.io.File

class SliderConfigResolveTest {
    @Test
    fun `resolveConfigPath reads the DSL configPath when no CLI property is set`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.configPath.set("custom/slides-context.yml")

        assertThat(SliderConfig.resolveConfigPath(project)).isEqualTo("custom/slides-context.yml")
    }

    @Test
    fun `resolveConfigPath CLI property wins over the DSL configPath`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.configPath.set("custom/slides-context.yml")
        project.extensions.extraProperties.set(SliderConfig.CONFIG_PATH_KEY, "cli/slides-context.yml")

        assertThat(SliderConfig.resolveConfigPath(project)).isEqualTo("cli/slides-context.yml")
    }

    @Test
    fun `resolveConfigPath blanks fall through to the DSL configPath`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)
        ext.configPath.set("custom/slides-context.yml")
        project.extensions.extraProperties.set(SliderConfig.CONFIG_PATH_KEY, "  ")

        assertThat(SliderConfig.resolveConfigPath(project)).isEqualTo("custom/slides-context.yml")
    }

    @Test
    fun `resolveConfigPath defaults to empty when nothing is configured`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()

        assertThat(SliderConfig.resolveConfigPath(project)).isEmpty()
    }
}
