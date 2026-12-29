package slider.ai

/**
 * Pure author fallback resolution for `proposeDeckContext`.
 */
public object AuthorResolver {
    public const val UNKNOWN_NAME: String = "Unknown"
    public const val UNKNOWN_EMAIL: String = "unknown@example.com"

    public fun resolve(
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
