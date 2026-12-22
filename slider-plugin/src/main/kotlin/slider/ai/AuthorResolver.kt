package slider.ai

/**
 * Pure author fallback resolution for `proposeDeckContext`.
 */
object AuthorResolver {
    const val UNKNOWN_NAME: String = "Unknown"
    const val UNKNOWN_EMAIL: String = "unknown@example.com"

    fun resolve(
        explicitName: String?,
        explicitEmail: String?,
        gitName: String?,
        gitEmail: String?,
    ): Pair<String, String> {
        val name = explicitName ?: gitName ?: UNKNOWN_NAME
        val email = explicitEmail ?: gitEmail ?: UNKNOWN_EMAIL
        return name to email
    }
}
