package slider

import com.fasterxml.jackson.databind.ObjectMapper
import org.gradle.api.Project
import slider.config.SlidesConfigLoader
import slider.config.YamlMapperFactory
import java.io.File

public object SliderConfig {
    public const val CONFIG_PATH_KEY: String = "managed_config_path"

    public val Project.localConf: SlidesConfiguration
        get() =
            SlidesConfigLoader.load(
                configPath = resolveConfigPath(this),
                baseDir = rootDir.absolutePath,
                mapper = yamlMapper,
            )

    /**
     * Resolves the slides YAML configuration path from the cascade:
     * CLI / gradle.properties `managed_config_path` > DSL `slider { configPath }`
     * > empty (no configuration file).
     */
    public fun resolveConfigPath(project: Project): String {
        val dsl =
            project.extensions
                .findByType(slider.extension.SliderExtension::class.java)
                ?.configPath
                ?.orNull
        return slider.config.PluginConfigurationResolver.resolveString(
            project.findProperty(CONFIG_PATH_KEY)?.toString(),
            dsl,
        ) ?: ""
    }

    public val yamlMapper: ObjectMapper
        get() = YamlMapperFactory.create()

    public fun readSlidesConfigurationFile(configPath: () -> String): SlidesConfiguration =
        SlidesConfigLoader.load(
            configFile = File(configPath()),
            mapper = yamlMapper,
        )
}
