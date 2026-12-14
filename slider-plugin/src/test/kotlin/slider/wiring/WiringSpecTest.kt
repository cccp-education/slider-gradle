package slider.wiring

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class WiringSpecTest {
    // ---------------------------------------------------------------------------
    // RepositorySpec
    // ---------------------------------------------------------------------------

    @Test
    fun `a Maven repository spec keeps its url`() {
        val spec =
            RepositorySpec(
                kind = RepositoryKind.MAVEN,
                url = "https://plugins.gradle.org/m2/",
            )
        assertEquals(RepositoryKind.MAVEN, spec.kind)
        assertEquals("https://plugins.gradle.org/m2/", spec.url)
    }

    @Test
    fun `a MavenCentral repository spec has no url`() {
        val spec =
            RepositorySpec(
                kind = RepositoryKind.MAVEN_CENTRAL,
                url = null,
            )
        assertEquals(RepositoryKind.MAVEN_CENTRAL, spec.kind)
        assertNull(spec.url)
    }

    @Test
    fun `a Maven repository rejects a blank url`() {
        assertFailsWith<IllegalArgumentException> {
            RepositorySpec(kind = RepositoryKind.MAVEN, url = "")
        }
        assertFailsWith<IllegalArgumentException> {
            RepositorySpec(kind = RepositoryKind.MAVEN, url = "   ")
        }
    }

    @Test
    fun `a MavenCentral repository rejects a non-null url`() {
        assertFailsWith<IllegalArgumentException> {
            RepositorySpec(
                kind = RepositoryKind.MAVEN_CENTRAL,
                url = "https://example.com",
            )
        }
    }

    @Test
    fun `a MavenCentral repository accepts a null url`() {
        val spec =
            RepositorySpec(
                kind = RepositoryKind.MAVEN_CENTRAL,
                url = null,
            )
        assertNull(spec.url)
    }

    // ---------------------------------------------------------------------------
    // PluginSpec
    // ---------------------------------------------------------------------------

    @Test
    fun `a plugin spec keeps its id`() {
        assertEquals(
            "com.github.node-gradle.node",
            PluginSpec("com.github.node-gradle.node").id,
        )
    }

    @Test
    fun `a plugin spec rejects a blank id`() {
        assertFailsWith<IllegalArgumentException> { PluginSpec("") }
        assertFailsWith<IllegalArgumentException> { PluginSpec("   ") }
    }

    // ---------------------------------------------------------------------------
    // WiringSpec — default aggregates
    // ---------------------------------------------------------------------------

    @Test
    fun `the default wiring spec declares two repositories`() {
        assertEquals(2, WiringSpec.DEFAULT.repositories.size)
    }

    @Test
    fun `the default wiring spec declares one plugin`() {
        assertEquals(1, WiringSpec.DEFAULT.plugins.size)
        assertEquals(listOf("com.github.node-gradle.node"), WiringSpec.DEFAULT.plugins.map { it.id })
    }

    @Test
    fun `the default wiring spec targets the plugins gradle org maven repository first`() {
        val first = WiringSpec.DEFAULT.repositories.first()
        assertEquals(RepositoryKind.MAVEN, first.kind)
        assertEquals("https://plugins.gradle.org/m2/", first.url)
    }

    @Test
    fun `the default wiring spec targets mavenCentral without a url`() {
        val mavenCentral = WiringSpec.DEFAULT.repositories.first { it.kind == RepositoryKind.MAVEN_CENTRAL }
        assertNull(mavenCentral.url)
    }

    @Test
    fun `the default wiring spec declares no Ruby gem repository`() {
        assertEquals(
            0,
            WiringSpec.DEFAULT.repositories.count { spec -> spec.url?.contains("rubygems") == true },
        )
    }
}
