package slider.extension

import org.assertj.core.api.Assertions.assertThat
import org.gradle.api.Action
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class SliderExtensionDslTest {
    @Test
    fun `documented export and ai block DSL configure the nested objects`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val ext = project.extensions.create("slider", SliderExtension::class.java)

        ext.export(
            Action { export ->
                export.formats.set(listOf("html", "handout"))
                export.printTheme.set("high-contrast")
            },
        )
        ext.ai(
            Action { ai ->
                ai.enabled.set(true)
                ai.provider.set("gemini")
            },
        )

        assertThat(ext.export.formats.get()).containsExactly("html", "handout")
        assertThat(ext.export.printTheme.get()).isEqualTo("high-contrast")
        assertThat(ext.ai.enabled.get()).isTrue()
        assertThat(ext.ai.provider.get()).isEqualTo("gemini")
    }
}
