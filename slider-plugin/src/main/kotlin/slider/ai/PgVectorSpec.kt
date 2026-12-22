package slider.ai

/**
 * Pure pgvector container specification helpers (Docker env and host-port
 * resolution). No Docker client, no I/O.
 */
object PgVectorSpec {
    const val INTERNAL_PORT: Int = 5432

    fun environment(
        database: String,
        user: String,
        password: String,
    ): List<String> =
        listOf(
            "POSTGRES_DB=$database",
            "POSTGRES_USER=$user",
            "POSTGRES_PASSWORD=$password",
        )

    fun resolveHostPort(
        hostPortSpec: String?,
        containerId: String,
    ): Int =
        hostPortSpec?.toIntOrNull()
            ?: error("[PgVectorService] Could not resolve mapped port for container $containerId")
}
