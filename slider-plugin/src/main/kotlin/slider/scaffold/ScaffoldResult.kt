package slider.scaffold

/**
 * Outcome of a scaffolding operation.
 *
 * Sealed type — the caller branches on the variant:
 * - [Created] — the file/directory was created from defaults
 * - [Skipped] — the target already exists, no-op
 * - [Failed] — the operation could not complete, [reason] explains why
 */
public sealed class ScaffoldResult {
    public data class Created(
        val path: String,
    ) : ScaffoldResult()

    public data class Skipped(
        val path: String,
    ) : ScaffoldResult()

    public data class Failed(
        val reason: String,
    ) : ScaffoldResult()
}
