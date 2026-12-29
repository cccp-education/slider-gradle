package slider.config

import com.fasterxml.jackson.databind.ObjectMapper
import org.gradle.api.GradleException
import slider.AiConfiguration
import slider.GitPushConfiguration
import slider.RepositoryConfiguration
import slider.RepositoryCredentials
import slider.SlidesConfiguration
import java.io.File

/**
 * Loads the slides YAML configuration from disk and deserialises it into a
 * [SlidesConfiguration].
 *
 * Fail-fast contract (D3): a blank path, a missing file or malformed YAML
 * fails explicitly with the offending path and cause — no silent degraded
 * fallback. [emptyConfiguration] remains the explicit neutral value used by
 * callers that deliberately configure no file.
 *
 * Replaces `SliderManager.Configuration.readSlidesConfigurationFile`.
 */
public object SlidesConfigLoader {
    /**
     * Reads and deserialises the configuration file at [configFile] using the
     * supplied [mapper]. Fails explicitly when the path is blank, the file does
     * not exist, or the YAML cannot be parsed.
     */
    public fun load(
        configFile: File,
        mapper: ObjectMapper,
    ): SlidesConfiguration {
        if (configFile.path.isBlank()) {
            throw GradleException("Slides configuration path is blank — set managed_config_path or slider { configPath }")
        }
        if (!configFile.exists() || !configFile.isFile) {
            throw GradleException("Slides configuration file not found: ${configFile.absolutePath}")
        }
        return try {
            mapper.readValue(configFile, SlidesConfiguration::class.java)
        } catch (e: Exception) {
            throw GradleException(
                "Invalid slides configuration file: ${configFile.absolutePath} — ${e.message ?: e::class.java.simpleName}",
                e,
            )
        }
    }

    /**
     * Reads and deserialises the configuration file located at [configPath]
     * resolved against [baseDir] using the supplied [mapper]. Fails explicitly
     * on a blank path, a missing file or malformed YAML.
     */
    public fun load(
        configPath: String,
        baseDir: String,
        mapper: ObjectMapper,
    ): SlidesConfiguration {
        if (configPath.isBlank()) {
            throw GradleException("Slides configuration path is blank — set managed_config_path or slider { configPath }")
        }
        return load(File(resolveConfigFile(configPath, baseDir)), mapper)
    }

    /**
     * The explicit neutral configuration (no file configured).
     *
     * Public so callers (and tests) can assert identity with the neutral
     * configuration rather than re-constructing an equivalent instance.
     */
    public fun emptyConfiguration(): SlidesConfiguration =
        SlidesConfiguration(
            srcPath = "",
            pushSlides =
                GitPushConfiguration(
                    from = "",
                    to = "",
                    repo =
                        RepositoryConfiguration(
                            name = "",
                            repository = "",
                            credentials = RepositoryCredentials(username = ""),
                        ),
                    branch = "",
                    message = "",
                ),
            ai = AiConfiguration(),
        )

    private fun resolveConfigFile(
        configPath: String,
        baseDir: String,
    ): String =
        if (configPath.startsWith(baseDir)) {
            configPath
        } else {
            "$baseDir${System.getProperty("file.separator")}$configPath"
        }
}
