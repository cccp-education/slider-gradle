package slider.ai

import dev.langchain4j.data.document.Document
import dev.langchain4j.data.document.Metadata
import dev.langchain4j.data.document.splitter.DocumentSplitters
import dev.langchain4j.data.embedding.Embedding
import dev.langchain4j.data.segment.TextSegment
import dev.langchain4j.model.embedding.EmbeddingModel
import dev.langchain4j.store.embedding.EmbeddingSearchRequest
import dev.langchain4j.store.embedding.EmbeddingStore
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey
import java.io.File

public data class RagIndexStats(
    val indexed: Int,
    val skipped: Int,
    val total: Int,
)

public object RagIndexing {
    public const val META_SOURCE: String = "source"
    public const val META_FILE_HASH: String = "file_hash"

    private const val CHUNK_SIZE = 512
    private const val CHUNK_OVERLAP = 64
    private const val EMBEDDING_DIM = 384

    public fun indexSources(
        store: EmbeddingStore<TextSegment>,
        embeddingModel: EmbeddingModel,
        projectDir: File,
        sources: List<File>,
        forceAll: Boolean,
    ): RagIndexStats {
        val splitter = DocumentSplitters.recursive(CHUNK_SIZE, CHUNK_OVERLAP)
        var indexed = 0
        var skipped = 0
        sources.forEach { file ->
            val relativePath = file.relativeTo(projectDir).path
            val fileHash = RagSources.sha256(file)
            val text = file.readText()
            if (text.isBlank()) return@forEach
            if (!forceAll && isAlreadyIndexed(store, relativePath, fileHash)) {
                skipped++
                return@forEach
            }
            runCatching {
                store.removeAll(metadataKey(META_SOURCE).isEqualTo(relativePath))
            }.onFailure { e ->
                println("⚠️  [RAG] Could not clear existing chunks for $relativePath: ${e.message}")
            }
            val document =
                Document.from(
                    text,
                    Metadata
                        .from(META_SOURCE, relativePath)
                        .put(META_FILE_HASH, fileHash),
                )
            val segments: List<TextSegment> = splitter.split(document)
            val embeddings: List<Embedding> = embeddingModel.embedAll(segments).content()
            store.addAll(embeddings, segments)
            indexed++
        }
        when {
            indexed > 0 && skipped > 0 ->
                println("✅ [RAG] Indexed $indexed file(s), skipped $skipped unchanged.")
            indexed > 0 ->
                println("✅ [RAG] Indexed $indexed file(s).")
            else ->
                println("✅ [RAG] All ${sources.size} file(s) already up to date.")
        }
        return RagIndexStats(indexed, skipped, sources.size)
    }

    private fun isAlreadyIndexed(
        store: EmbeddingStore<TextSegment>,
        filePath: String,
        fileHash: String,
    ): Boolean =
        runCatching {
            val dummyEmbedding = Embedding.from(FloatArray(EMBEDDING_DIM) { 0f })
            val filter =
                metadataKey(META_SOURCE)
                    .isEqualTo(filePath)
                    .and(metadataKey(META_FILE_HASH).isEqualTo(fileHash))
            val request =
                EmbeddingSearchRequest
                    .builder()
                    .queryEmbedding(dummyEmbedding)
                    .maxResults(1)
                    .minScore(0.0)
                    .filter(filter)
                    .build()
            store.search(request).matches().isNotEmpty()
        }.getOrDefault(false)
}
