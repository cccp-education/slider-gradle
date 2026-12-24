package slider.dev

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DevPathResolverTest {
    @Test
    fun `resolves the index or first html deck and nested assets`(
        @TempDir dir: File,
    ) {
        val root = dir.resolve("served").apply { mkdirs() }
        root.resolve("b.html").writeText("b")
        assertThat(DevPathResolver.resolve(root, "/")).isEqualTo(root.resolve("b.html").canonicalFile)
        root.resolve("a.html").writeText("a")
        assertThat(DevPathResolver.resolve(root, "/")).isEqualTo(root.resolve("a.html").canonicalFile)
        root.resolve("index.html").writeText("index")
        assertThat(DevPathResolver.resolve(root, "/?x=1")).isEqualTo(root.resolve("index.html").canonicalFile)

        root.resolve("images").mkdirs()
        val image = root.resolve("images/logo.png").apply { writeText("png") }
        assertThat(DevPathResolver.resolve(root, "/images/logo.png")).isEqualTo(image.canonicalFile)
    }

    @Test
    fun `rejects traversal and missing files`(
        @TempDir dir: File,
    ) {
        val root = dir.resolve("served").apply { mkdirs() }
        root.resolve("ok.html").writeText("ok")
        dir.resolve("secret.txt").writeText("secret")

        assertThat(DevPathResolver.resolve(root, "/../secret.txt")).isNull()
        assertThat(DevPathResolver.resolve(root, "/missing.html")).isNull()
        assertThat(DevPathResolver.resolve(dir.resolve("missing-root"), "/")).isNull()
    }

    @Test
    fun `lists decks and resolves a selected deck safely`(
        @TempDir dir: File,
    ) {
        val root = dir.resolve("served").apply { mkdirs() }
        root.resolve("b.html").writeText("b")
        root.resolve("a.html").writeText("a")
        root.resolve("style.css").writeText("css")
        root.resolve("index.html").writeText("hub")
        root.resolve("lang-en.html").writeText("hub en")
        root.resolve("lang-ar.html").writeText("hub ar")

        assertThat(DevPathResolver.listDecks(root)).containsExactly("a", "b")
        assertThat(DevPathResolver.resolveDeck(root, "b")).isEqualTo(root.resolve("b.html").canonicalFile)
        assertThat(DevPathResolver.resolveDeck(root, "b.html")).isEqualTo(root.resolve("b.html").canonicalFile)
        assertThat(DevPathResolver.resolveDeck(root, "../secret")).isNull()
        assertThat(DevPathResolver.resolveDeck(root, "missing")).isNull()
        assertThat(DevPathResolver.listDecks(dir.resolve("missing"))).isEmpty()
    }

    @Test
    fun `maps common asset extensions to content types`(
        @TempDir dir: File,
    ) {
        assertThat(DevContentType.forFile(File(dir, "deck.html"))).startsWith("text/html")
        assertThat(DevContentType.forFile(File(dir, "talaria.css"))).startsWith("text/css")
        assertThat(DevContentType.forFile(File(dir, "app.js"))).contains("javascript")
        assertThat(DevContentType.forFile(File(dir, "logo.svg"))).isEqualTo("image/svg+xml")
        assertThat(DevContentType.forFile(File(dir, "font.woff2"))).isEqualTo("font/woff2")
        assertThat(DevContentType.forFile(File(dir, "unknown.bin"))).isEqualTo("application/octet-stream")
    }
}
