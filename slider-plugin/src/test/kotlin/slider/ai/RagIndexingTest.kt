package slider.ai

import dev.langchain4j.data.embedding.Embedding
import dev.langchain4j.data.segment.TextSegment
import dev.langchain4j.model.embedding.EmbeddingModel
import dev.langchain4j.model.output.Response
import dev.langchain4j.store.embedding.EmbeddingMatch
import dev.langchain4j.store.embedding.EmbeddingSearchRequest
import dev.langchain4j.store.embedding.EmbeddingSearchResult
import dev.langchain4j.store.embedding.EmbeddingStore
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class RagIndexingTest {
    private class RecordingStore : EmbeddingStore<TextSegment> {
        val addedSegments = mutableListOf<TextSegment>()
        var removedFilters = 0
        var searchMatches: List<EmbeddingMatch<TextSegment>> = emptyList()

        override fun add(embedding: Embedding): String = "id"

        override fun add(
            id: String,
            embedding: Embedding,
        ) {}

        override fun add(
            embedding: Embedding,
            embedded: TextSegment,
        ): String = "id"

        override fun addAll(embeddings: List<Embedding>): List<String> = emptyList()

        override fun addAll(
            embeddings: List<Embedding>,
            embedded: List<TextSegment>,
        ): List<String> {
            addedSegments += embedded
            return emptyList()
        }

        override fun removeAll(filter: dev.langchain4j.store.embedding.filter.Filter) {
            removedFilters++
        }

        override fun search(request: EmbeddingSearchRequest): EmbeddingSearchResult<TextSegment> = EmbeddingSearchResult(searchMatches)
    }

    private class FakeEmbeddingModel : EmbeddingModel {
        override fun embedAll(segments: List<TextSegment>): Response<List<Embedding>> = Response.from(segments.map { Embedding.from(FloatArray(384)) })
    }

    @Test
    fun `indexes non-blank files and skips empty ones`(
        @TempDir dir: File,
    ) {
        val deck = File(dir, "a.adoc").apply { writeText("= A\n\n== Slide\nContent\n") }
        val blank = File(dir, "blank.adoc").apply { writeText("   \n") }
        val store = RecordingStore()

        val stats = RagIndexing.indexSources(store, FakeEmbeddingModel(), dir, listOf(deck, blank), forceAll = false)

        assertThat(stats.indexed).isEqualTo(1)
        assertThat(stats.skipped).isEqualTo(0)
        assertThat(stats.total).isEqualTo(2)
        assertThat(store.removedFilters).isEqualTo(1)
        assertThat(store.addedSegments).isNotEmpty()
        val firstSegment = store.addedSegments.first()
        assertThat(firstSegment.metadata().getString(RagIndexing.META_SOURCE)).isEqualTo("a.adoc")
    }

    @Test
    fun `incremental mode skips already indexed files`(
        @TempDir dir: File,
    ) {
        val deck = File(dir, "a.adoc").apply { writeText("= A\n") }
        val store = RecordingStore()
        store.searchMatches =
            listOf(
                EmbeddingMatch(
                    1.0,
                    "id",
                    Embedding.from(FloatArray(384)),
                    TextSegment.from("already there"),
                ),
            )

        val stats = RagIndexing.indexSources(store, FakeEmbeddingModel(), dir, listOf(deck), forceAll = false)

        assertThat(stats.indexed).isEqualTo(0)
        assertThat(stats.skipped).isEqualTo(1)
        assertThat(store.addedSegments).isEmpty()
    }

    @Test
    fun `forceAll re-indexes even when matches are found`(
        @TempDir dir: File,
    ) {
        val deck = File(dir, "a.adoc").apply { writeText("= A\n") }
        val store = RecordingStore()
        store.searchMatches =
            listOf(
                EmbeddingMatch(
                    1.0,
                    "id",
                    Embedding.from(FloatArray(384)),
                    TextSegment.from("already there"),
                ),
            )

        val stats = RagIndexing.indexSources(store, FakeEmbeddingModel(), dir, listOf(deck), forceAll = true)

        assertThat(stats.indexed).isEqualTo(1)
        assertThat(stats.skipped).isEqualTo(0)
    }
}
