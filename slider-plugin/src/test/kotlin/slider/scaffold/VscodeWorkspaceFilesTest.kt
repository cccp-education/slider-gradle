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
        assertThat(json).contains("slider: dev")
        assertThat(json).contains("slider: lint")
        assertThat(json).contains("slider: new deck")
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
    fun `write creates workspace files and the local vscode extension`(
        @TempDir dir: File,
    ) {
        val files = VscodeWorkspaceFiles.write(dir)
        assertThat(files.map { it.name }).containsExactly(
            "tasks.json",
            "slider.code-snippets",
            "extensions.json",
            "package.json",
            "extension.js",
        )
        assertThat(files.map { it.parentFile.name }).containsExactly(
            ".vscode",
            ".vscode",
            ".vscode",
            "slider-extension",
            "slider-extension",
        )
        assertThat(files).allMatch { it.isFile && it.readText().isNotBlank() }
    }

    @Test
    fun `local extension declares preview outline and lint diagnostics`() {
        val pkg = VscodeExtensionFiles.packageJson()
        val js = VscodeExtensionFiles.extensionJs()

        assertThat(pkg)
            .contains("\"slider.openPreview\"")
            .contains("\"slider.refreshOutline\"")
            .contains("\"slider.runLint\"")
            .contains("\"sliderOutline\"")
            .contains("\"slider.devPort\"")
        assertThat(js)
            .contains("createWebviewPanel")
            .contains("registerTreeDataProvider")
            .contains("createDiagnosticCollection")
            .contains("deck-lint.json")
            .contains("module.exports = { activate, deactivate }")
    }
}
