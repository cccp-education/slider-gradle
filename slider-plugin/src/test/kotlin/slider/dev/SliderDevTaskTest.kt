package slider.dev

import asciidoc.kernel.revealjs.RevealJsCapabilities
import asciidoc.kernel.revealjs.RevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRequest
import asciidoc.kernel.revealjs.RevealJsResult
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.revealjs.RevealJsTaskRegistrar
import java.io.File

class SliderDevTaskTest {
    private class CountingRenderer(
        private val degrade: Boolean = false,
    ) : RevealJsRenderer {
        override val id: String = "dev-fake"
        override val capabilities: RevealJsCapabilities = RevealJsCapabilities.ALL
        var calls: Int = 0

        override fun render(request: RevealJsRequest): RevealJsResult {
            calls++
            if (degrade) return RevealJsResult.degraded("boom")
            val html = File(request.outputDir, File(request.source.path).name.removeSuffix(".adoc") + ".html")
            html.writeText("<html><body>ok</body></html>")
            return RevealJsResult.rendered(html)
        }
    }

    private class FakeServer : DevServer {
        override val port: Int = 12345
        var started: Boolean = false
        var closed: Boolean = false
        var reloads: Int = 0

        override fun start() {
            started = true
        }

        override fun broadcastReload() {
            reloads++
        }

        override fun close() {
            closed = true
        }
    }

    private fun task(dir: File): SliderDevTask {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val task = project.tasks.register("sliderDev", SliderDevTask::class.java).get()
        task.sourceDir.set(File(dir, "slides/misc"))
        task.outputDir.set(File(dir, "out"))
        task.stampDir.set(File(dir, "stamps"))
        task.attributes.set(emptyMap())
        task.language.set("en")
        task.buildGradleFile.set("build.gradle.kts")
        task.engine.set("asciidoctorj")
        task.port.set(0)
        task.host.set("127.0.0.1")
        return task
    }

    @Test
    fun `registers sliderDev with info group and depends on render task`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        RevealJsTaskRegistrar.register(project)
        DevTaskRegistrar.register(project)

        val task = project.tasks.getByName(DevTaskRegistrar.TASK_SLIDER_DEV)
        assertThat(task.description).isNotBlank()
        assertThat(task.group).isNotBlank()
        assertThat(task.taskDependencies.getDependencies(task).map { it.name }).contains(RevealJsTaskRegistrar.TASK_ASCIIDOCTOR_REVEALJS)
    }

    @Test
    fun `serveWith renders once then reloads only after a source change`(
        @TempDir dir: File,
    ) {
        val source = File(dir, "slides/misc").apply { mkdirs() }
        val deck = File(source, "demo.adoc").apply { writeText("= Demo\n") }
        val task = task(dir)
        val server = FakeServer()
        task.serverFactory = { _, _, _ -> server }
        task.maxPolls = 1
        task.pollIntervalMillis = 0
        val renderer = CountingRenderer()
        task.pollHook = { poll -> if (poll == 0L) deck.writeText("= Demo\n\n== Changed\n") }

        task.serveWith(renderer)

        assertThat(renderer.calls).isEqualTo(2)
        assertThat(server.started).isTrue()
        assertThat(server.closed).isTrue()
        assertThat(server.reloads).isEqualTo(1)
        assertThat(File(dir, "out/demo.html")).exists()
    }

    @Test
    fun `serveWith fails when the initial render degrades`(
        @TempDir dir: File,
    ) {
        val source = File(dir, "slides/misc").apply { mkdirs() }
        File(source, "demo.adoc").writeText("= Demo\n")
        val task = task(dir)
        task.serverFactory = { _, _, _ -> FakeServer() }

        assertThatThrownBy { task.serveWith(CountingRenderer(degrade = true)) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("Reveal.js rendering failed")
    }
}
