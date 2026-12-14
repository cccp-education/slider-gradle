package slider.revealjs

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RevealJsAssetsTest {
    @TempDir
    lateinit var tempDir: File

    private fun source(): File = tempDir.resolve("source").also { it.mkdirs() }

    private fun output(): File = tempDir.resolve("output").also { it.mkdirs() }

    @Test
    fun `copies the source images, preserving sub-directories`() {
        val source = source()
        val nested = source.resolve("images/icons/logo.svg")
        nested.parentFile.mkdirs()
        nested.writeText("<svg/>")
        val output = output()

        RevealJsAssets.copy(source, output)

        assertTrue(output.resolve("images/icons/logo.svg").exists())
    }

    @Test
    fun `purges images that are no longer present in the source`() {
        val source = source()
        source.resolve("images/kept.svg").also { it.parentFile.mkdirs() }.writeText("<svg/>")
        val output = output()
        output.resolve("images/stale.svg").also { it.parentFile.mkdirs() }.writeText("<svg/>")

        RevealJsAssets.copy(source, output)

        assertTrue(output.resolve("images/kept.svg").exists())
        assertFalse(output.resolve("images/stale.svg").exists())
    }

    @Test
    fun `removes the previous image copy when the source has no images directory`() {
        val source = source()
        val output = output()
        output.resolve("images/stale.svg").also { it.parentFile.mkdirs() }.writeText("<svg/>")

        RevealJsAssets.copy(source, output)

        assertFalse(output.resolve("images").exists())
    }
}
