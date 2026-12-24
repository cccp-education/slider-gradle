package slider.dev

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DevSourceWatcherTest {
    @Test
    fun `detects modified added and removed decks`(
        @TempDir dir: File,
    ) {
        val source = dir.resolve("slides/misc").apply { mkdirs() }
        val a = source.resolve("a.adoc").apply { writeText("= A\n") }
        source.resolve("b.adoc").writeText("= B\n")
        source.resolve("notes.txt").writeText("ignored")
        val first = DevSourceWatcher.snapshot(source)
        assertThat(first.keys).containsExactly("a.adoc", "b.adoc")

        assertThat(DevSourceWatcher.changedDecks(first, DevSourceWatcher.snapshot(source))).isEmpty()

        a.writeText("= A\n\n== Changed\n")
        source.resolve("c.adoc").writeText("= C\n")
        source.resolve("b.adoc").delete()
        val second = DevSourceWatcher.snapshot(source)

        assertThat(DevSourceWatcher.changedDecks(first, second)).containsExactly("a.adoc", "b.adoc", "c.adoc")
    }

    @Test
    fun `missing source root yields an empty snapshot`(
        @TempDir dir: File,
    ) {
        assertThat(DevSourceWatcher.snapshot(dir.resolve("missing"))).isEmpty()
    }
}
