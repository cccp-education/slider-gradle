package slider.scaffold

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class VscodeWorkspaceFilesTest {
    @Test
    fun `tasks json exposes render serve audit export and translate`() {
        val json = VscodeWorkspaceFiles.tasksJson()
        assertThat(json).contains("slider: render")
        assertThat(json).contains("slider: serve")
        assertThat(json).contains("slider: audit")
        assertThat(json).contains("slider: export")
        assertThat(json).contains("slider: translate")
        assertThat(json).contains("./gradlew auditDeckRender -Pdeck.renderAuditStrict=true")
    }

    @Test
    fun `snippets expose slide speaker notes and code block`() {
        val json = VscodeWorkspaceFiles.snippetsJson()
        assertThat(json).contains("\"Slider slide\"")
        assertThat(json).contains("\"Slider speaker notes\"")
        assertThat(json).contains("\"Slider code block\"")
        assertThat(json).contains("[NOTE.speaker]")
    }

    @Test
    fun `write creates three workspace files under vscode dir`(
        @TempDir dir: File,
    ) {
        val files = VscodeWorkspaceFiles.write(dir)
        assertThat(files.map { it.name }).containsExactly("tasks.json", "slider.code-snippets", "extensions.json")
        assertThat(files.map { it.parentFile.name }).containsOnly(".vscode")
        assertThat(files).allMatch { it.isFile && it.readText().isNotBlank() }
    }
}
