package slider.repository

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class DeployTargetType(
    val id: String,
) {
    PAGES("pages"),
    NETLIFY("netlify"),
    CLOUDFLARE("cloudflare"),
    S3("s3"),
    ;

    companion object {
        fun parse(raw: String?): DeployTargetType {
            val clean = raw?.trim()?.lowercase().orEmpty()
            if (clean.isEmpty()) return PAGES
            return entries.firstOrNull { it.id == clean }
                ?: error("Unsupported deploy target '$raw' (supported: ${entries.joinToString(", ") { it.id }})")
        }
    }
}

data class DeployTargetConfig(
    val type: DeployTargetType = DeployTargetType.PAGES,
    val targetId: String = "",
    val baseUrl: String = "",
    val branch: String = "main",
    val preview: Boolean = false,
    val dryRun: Boolean = false,
    val tokenEnv: String = "",
    val prefix: String = "",
)

sealed interface DeployOutcome {
    data class Success(
        val url: String,
        val message: String,
    ) : DeployOutcome

    data class Failure(
        val message: String,
    ) : DeployOutcome
}

data class DeployReport(
    val target: String,
    val branch: String,
    val dryRun: Boolean,
    val success: Boolean,
    val url: String,
    val message: String,
    val files: Int,
) {
    fun render(): String =
        "deploy: target=$target branch=$branch dryRun=$dryRun success=$success files=$files" +
            (if (url.isNotBlank()) " url=$url" else "") +
            (if (message.isNotBlank()) " message=$message" else "")

    fun toJson(): String =
        "{\"target\":\"${escape(target)}\",\"branch\":\"${escape(branch)}\",\"dryRun\":$dryRun," +
            "\"success\":$success,\"url\":\"${escape(url)}\",\"message\":\"${escape(message)}\",\"files\":$files}"

    private fun escape(value: String): String =
        buildString {
            value.forEach { char ->
                when (char) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(char)
                }
            }
        }
}

object DeployGuard {
    fun redact(
        text: String,
        secrets: List<String>,
    ): String =
        secrets
            .filter { it.isNotBlank() }
            .fold(text) { current, secret -> current.replace(secret, "***") }

    fun validateTargetId(
        type: DeployTargetType,
        targetId: String,
    ) {
        if (type == DeployTargetType.PAGES) return
        require(targetId.isNotBlank()) { "Deploy target '${type.id}' requires a non-blank target id" }
        require(!targetId.contains("..") && !targetId.startsWith("/")) {
            "Deploy target id must be a safe name (no path traversal): $targetId"
        }
    }
}

object DeployPlanner {
    fun targetBranch(
        branch: String,
        preview: Boolean,
    ): String = if (preview) "preview/${branch.trim().trim('/')}" else branch

    fun resolveBranch(config: DeployTargetConfig): String = targetBranch(config.branch, config.preview)
}

object DeployArchive {
    fun zip(root: File): ByteArray {
        val files =
            root
                .walkTopDown()
                .filter { it.isFile }
                .map { it.relativeTo(root).invariantSeparatorsPath to it }
                .sortedBy { it.first }
                .toList()
        val buffer = ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zip ->
            files.forEach { (path, file) ->
                val entry = ZipEntry(path).apply { time = 0L }
                zip.putNextEntry(entry)
                zip.write(file.readBytes())
                zip.closeEntry()
            }
        }
        return buffer.toByteArray()
    }
}
