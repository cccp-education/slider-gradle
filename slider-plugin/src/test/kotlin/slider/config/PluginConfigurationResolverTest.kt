package slider.config

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PluginConfigurationResolverTest {
    @Test
    fun `CLI or gradle property wins over DSL YAML and default`() {
        assertThat(
            PluginConfigurationResolver.resolveBoolean(
                property = "true",
                dsl = false,
                yaml = false,
                default = false,
            ),
        ).isTrue()
        assertThat(
            PluginConfigurationResolver.resolveBoolean(
                property = "false",
                dsl = true,
                yaml = true,
                default = true,
            ),
        ).isFalse()
    }

    @Test
    fun `DSL wins over YAML when property is absent`() {
        assertThat(
            PluginConfigurationResolver.resolveBoolean(
                property = null,
                dsl = true,
                yaml = false,
                default = false,
            ),
        ).isTrue()
    }

    @Test
    fun `YAML wins over default when property and DSL are absent`() {
        assertThat(
            PluginConfigurationResolver.resolveBoolean(
                property = null,
                dsl = null,
                yaml = true,
                default = false,
            ),
        ).isTrue()
    }

    @Test
    fun `default applies when nothing is configured`() {
        assertThat(
            PluginConfigurationResolver.resolveBoolean(
                property = null,
                dsl = null,
                yaml = null,
                default = false,
            ),
        ).isFalse()
    }

    @Test
    fun `string resolution ignores blanks and keeps candidate order`() {
        assertThat(PluginConfigurationResolver.resolveString(null, "", "  ", "dsl-repo", "yaml-repo"))
            .isEqualTo("dsl-repo")
        assertThat(PluginConfigurationResolver.resolveString("cli-repo", "dsl-repo")).isEqualTo("cli-repo")
    }
}
