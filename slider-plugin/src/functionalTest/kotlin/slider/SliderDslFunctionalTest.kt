package slider

import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/**
 * Consumer-side proof that the documented `slider { export { } }` and
 * `slider { ai { } }` block DSL compiles and configures the nested DSL objects
 * in a real Kotlin DSL build script.
 */
class SliderDslFunctionalTest {
    @TempDir
    lateinit var projectDir: File

    @Test
    fun `documented export and ai block DSL compile in a consumer build script`() {
        projectDir.resolve("settings.gradle.kts").writeText(
            """
            rootProject.name = "slider-dsl-test"
            """.trimIndent(),
        )
        projectDir.resolve("build.gradle.kts").writeText(
            """
            plugins {
                id("education.cccp.slider")
            }

            slider {
                export {
                    formats.set(listOf("html", "single"))
                    printTheme.set("high-contrast")
                }
                ai {
                    enabled.set(false)
                    provider.set("ollama")
                }
            }
            """.trimIndent(),
        )

        GradleRunner
            .create()
            .withProjectDir(projectDir)
            .withPluginClasspath()
            .withArguments("tasks", "--quiet")
            .forwardOutput()
            .build()
    }
}
