package slider.wiring

/**
 * Kind of repository to declare.
 *
 * - [MAVEN]          → a Maven repository at a fixed [RepositorySpec.url]
 * - [MAVEN_CENTRAL]  → the Maven Central repository (no url, Gradle built-in)
 */
sealed interface RepositoryKind {
    /**
     * A Maven repository hosted at a fixed URL.
     */
    object MAVEN : RepositoryKind

    /**
     * The Maven Central repository (Gradle built-in, no URL needed).
     *
     * SCREAMING_SNAKE_CASE is kept deliberately: this constant is part of the public
     * DSL and is referenced verbatim by the wiring BDD feature (`"MAVEN_CENTRAL"`).
     */
    @Suppress("ktlint:standard:class-naming")
    object MAVEN_CENTRAL : RepositoryKind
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
data class RepositorySpec(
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
data class PluginSpec(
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
data class WiringSpec(
    val repositories: List<RepositorySpec>,
    val plugins: List<PluginSpec>,
) {
    companion object {
        /**
         * Default wiring used by [slider.SliderPlugin]:
         *
         * - 2 repositories: the Gradle Plugin Portal (node-gradle resolution)
         *   and Maven Central.
         * - 1 plugin: node-gradle (`NpxTask` for `serveSlides`,
         *   `installPlaywright`, `visualTest`).
         */
        val DEFAULT: WiringSpec =
            WiringSpec(
                repositories =
                    listOf(
                        RepositorySpec(
                            kind = RepositoryKind.MAVEN,
                            url = "https://plugins.gradle.org/m2/",
                        ),
                        RepositorySpec(
                            kind = RepositoryKind.MAVEN_CENTRAL,
                            url = null,
                        ),
                    ),
                plugins =
                    listOf(
                        PluginSpec("com.github.node-gradle.node"),
                    ),
            )
    }
}
