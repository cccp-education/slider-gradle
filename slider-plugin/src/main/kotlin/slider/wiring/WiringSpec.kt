package slider.wiring

/**
 * Kind of repository to declare.
 *
 * - [MAVEN]          → a Maven repository at a fixed [RepositorySpec.url]
 * - [MAVEN_CENTRAL]  → the Maven Central repository (no url, Gradle built-in)
 */
public sealed interface RepositoryKind {
    /**
     * A Maven repository hosted at a fixed URL.
     */
    public object MAVEN : RepositoryKind

    /**
     * The Maven Central repository (Gradle built-in, no URL needed).
     *
     * SCREAMING_SNAKE_CASE is kept deliberately: this constant is part of the public
     * DSL and is referenced verbatim by the wiring BDD feature (`"MAVEN_CENTRAL"`).
     */
    @Suppress("ktlint:standard:class-naming")
    public object MAVEN_CENTRAL : RepositoryKind
}

/**
 * Value object describing a single repository declaration.
 *
 * Pure data — no Gradle dependency. The Gradle adapter [GradleWiring] turns
 * each [RepositorySpec] into a concrete `repositories { ... }` block.
 *
 * @property kind  kind of repository (Maven or MavenCentral)
 * @property url   URL for Maven repositories, `null` for MavenCentral
 */
public data class RepositorySpec(
    val kind: RepositoryKind,
    val url: String?,
) {
    init {
        when (kind) {
            RepositoryKind.MAVEN ->
                require(!url.isNullOrBlank()) {
                    "Maven repository requires a non-blank url"
                }
            RepositoryKind.MAVEN_CENTRAL ->
                require(url == null) {
                    "MavenCentral repository must not declare a url"
                }
        }
    }
}

/**
 * Value object describing a single Gradle plugin to apply.
 *
 * @property id  Gradle plugin id, e.g. `com.github.node-gradle.node`
 */
public data class PluginSpec(
    val id: String,
) {
    init {
        require(id.isNotBlank()) { "plugin id must not be blank" }
    }
}

/**
 * Aggregate wiring specification consumed by [GradleWiring].
 *
 * Centralises the slider plugin's repository and plugin declarations as pure
 * data so the Gradle adapter can stay a thin translation layer.
 *
 * The Ruby gem wiring (Ivy `rubygems` repository, `asciidoctorGems`
 * dependencies, gem group routing) was removed after the
 * `SLD-ASCIIDOCTORJ` EPIC: the `asciidoc-kernel` renderer embeds the
 * `asciidoctor-revealjs` converter and the Reveal.js runtime, so no gem,
 * no grolifant and no `asciidoctor-gradle` wiring is needed anymore.
 */
public data class WiringSpec(
    val repositories: List<RepositorySpec>,
    val plugins: List<PluginSpec>,
) {
    public companion object {
        /**
         * Default wiring: nothing is imposed on the consumer.
         *
         * Node/Playwright support is strictly opt-in — the consumer applies
         * `com.github.node-gradle.node` itself (and declares its own
         * repositories). The slider plugin no longer adds repositories or
         * applies the Node plugin on its behalf.
         */
        public val DEFAULT: WiringSpec =
            WiringSpec(
                repositories = emptyList(),
                plugins = emptyList(),
            )
    }
}
