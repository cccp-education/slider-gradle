package slider.repository

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.junit.jupiter.api.Test

class DeployTokenTest {
    @Test
    fun `reads the token from GITHUB_TOKEN`() {
        val token = DeployToken.fromEnvironment { name -> if (name == "GITHUB_TOKEN") "gho_abc" else null }

        assertThat(token).isEqualTo("gho_abc")
    }

    @Test
    fun `falls back to GH_TOKEN when GITHUB_TOKEN is absent`() {
        val token = DeployToken.fromEnvironment { name -> if (name == "GH_TOKEN") "gho_legacy" else null }

        assertThat(token).isEqualTo("gho_legacy")
    }

    @Test
    fun `ignores a blank GITHUB_TOKEN and uses GH_TOKEN`() {
        val token =
            DeployToken.fromEnvironment { name ->
                when (name) {
                    "GITHUB_TOKEN" -> "   "
                    "GH_TOKEN" -> "gho_legacy"
                    else -> null
                }
            }

        assertThat(token).isEqualTo("gho_legacy")
    }

    @Test
    fun `fails loudly when no token is present`() {
        assertThatThrownBy { DeployToken.fromEnvironment { null } }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("deploySlides")
            .hasMessageContaining("missing deployment token")
            .hasMessageContaining("GITHUB_TOKEN")
            .hasMessageContaining("environment only")
    }

    @Test
    fun `fails loudly when tokens are blank`() {
        assertThatThrownBy { DeployToken.fromEnvironment { "" } }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("missing deployment token")
    }
}
