package slider.steps

import io.cucumber.java8.En
import org.assertj.core.api.Assertions.assertThat
import slider.wiring.PluginSpec
import slider.wiring.RepositoryKind
import slider.wiring.RepositorySpec
import slider.wiring.WiringSpec

class WiringDecompositionSteps : En {
    private var repository: RepositorySpec? = null
    private var repositoryError: Throwable? = null
    private var plugin: PluginSpec? = null
    private var pluginError: Throwable? = null
    private var spec: WiringSpec? = null

    init {

        // -------------------------------------------------------------------------
        // RepositorySpec
        // -------------------------------------------------------------------------

        When("a Maven repository spec is built with url {string}") { url: String ->
            repository =
                RepositorySpec(
                    kind = RepositoryKind.MAVEN,
                    url = url,
                )
            repositoryError = null
        }

        When("a Maven repository spec is built with a blank url") {
            try {
                RepositorySpec(kind = RepositoryKind.MAVEN, url = "")
            } catch (e: Throwable) {
                repositoryError = e
            }
        }

        When("a MavenCentral repository spec is built with a null url") {
            repository =
                RepositorySpec(
                    kind = RepositoryKind.MAVEN_CENTRAL,
                    url = null,
                )
            repositoryError = null
        }

        When("a MavenCentral repository spec is built with url {string}") { url: String ->
            try {
                RepositorySpec(
                    kind = RepositoryKind.MAVEN_CENTRAL,
                    url = url,
                )
            } catch (e: Throwable) {
                repositoryError = e
            }
        }

        Then("the repository url should be {string}") { expected: String ->
            assertThat(repository?.url).isEqualTo(expected)
        }

        Then("the repository url should be null") {
            assertThat(repository?.url).isNull()
        }

        Then("the repository kind should be {string}") { expected: String ->
            val actual =
                when (repository?.kind) {
                    RepositoryKind.MAVEN -> "MAVEN"
                    RepositoryKind.MAVEN_CENTRAL -> "MAVEN_CENTRAL"
                    null -> null
                }
            assertThat(actual).isEqualTo(expected)
        }

        Then("the repository construction should fail with a validation error") {
            assertThat(repositoryError)
                .isNotNull()
                .isInstanceOf(IllegalArgumentException::class.java)
        }

        // -------------------------------------------------------------------------
        // PluginSpec
        // -------------------------------------------------------------------------

        When("a plugin spec is built with id {string}") { id: String ->
            plugin = PluginSpec(id)
            pluginError = null
        }

        When("a plugin spec is built with a blank id") {
            try {
                PluginSpec("   ")
            } catch (e: Throwable) {
                pluginError = e
            }
        }

        Then("the plugin id should be {string}") { expected: String ->
            assertThat(plugin?.id).isEqualTo(expected)
        }

        Then("the plugin construction should fail with a validation error") {
            assertThat(pluginError)
                .isNotNull()
                .isInstanceOf(IllegalArgumentException::class.java)
        }

        // -------------------------------------------------------------------------
        // WiringSpec DEFAULT
        // -------------------------------------------------------------------------

        When("the default wiring spec is built") {
            spec = WiringSpec.DEFAULT
        }

        Then("the spec should declare {int} repositories") { count: Int ->
            assertThat(spec?.repositories).hasSize(count)
        }

        Then("the spec should declare {int} plugin(s)") { count: Int ->
            assertThat(spec?.plugins).hasSize(count)
        }

        Then("the first plugin id should be {string}") { expected: String ->
            assertThat(spec?.plugins?.first()?.id).isEqualTo(expected)
        }

        Then("the first repository url should be {string}") { expected: String ->
            assertThat(spec?.repositories?.first()?.url).isEqualTo(expected)
        }

        Then("the first repository kind should be {string}") { expected: String ->
            val actual =
                when (spec?.repositories?.first()?.kind) {
                    RepositoryKind.MAVEN -> "MAVEN"
                    RepositoryKind.MAVEN_CENTRAL -> "MAVEN_CENTRAL"
                    null -> null
                }
            assertThat(actual).isEqualTo(expected)
        }

        Then("the spec should contain a {string} repository") { kind: String ->
            val kinds =
                spec?.repositories.orEmpty().map {
                    when (it.kind) {
                        RepositoryKind.MAVEN -> "MAVEN"
                        RepositoryKind.MAVEN_CENTRAL -> "MAVEN_CENTRAL"
                    }
                }
            assertThat(kinds).contains(kind)
        }

        Then("the spec should declare no {string} repository") { fragment: String ->
            val urls = spec?.repositories.orEmpty().mapNotNull { it.url }
            assertThat(urls).noneMatch { it.contains(fragment) }
        }
    }
}
