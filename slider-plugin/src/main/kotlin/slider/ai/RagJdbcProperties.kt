package slider.ai

/**
 * Scoped system-property override used when building the pgvector store:
 * JDBC negotiates SSL by default while the container has none configured.
 * The previous values are always restored.
 */
public object RagJdbcProperties {
    public const val SSL: String = "ssl"
    public const val SSL_MODE: String = "sslmode"

    public fun <T> withSslDisabled(block: () -> T): T {
        val previousSsl = System.getProperty(SSL)
        val previousSslMode = System.getProperty(SSL_MODE)
        return try {
            System.setProperty(SSL, "false")
            System.setProperty(SSL_MODE, "disable")
            block()
        } finally {
            restore(SSL, previousSsl)
            restore(SSL_MODE, previousSslMode)
        }
    }

    private fun restore(
        key: String,
        previous: String?,
    ) {
        if (previous == null) System.clearProperty(key) else System.setProperty(key, previous)
    }
}
