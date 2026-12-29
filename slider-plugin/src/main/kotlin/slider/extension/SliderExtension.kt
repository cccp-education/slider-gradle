package slider.extension

import org.gradle.api.Action
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import javax.inject.Inject

/**
 * DSL extension for the slider plugin.
 *
 * Usage in build.gradle.kts:
 * ```
 * slider {
 *     configPath = file("slides-context.yml").absolutePath
 * }
 * ```
 *
 * Lives in the `slider.extension` domain so the DSL contract is owned by the
 * domain rather than by the [slider.SliderPlugin] entry point. Gradle injects
 * the [ObjectFactory] via the `@Inject` constructor, as required for extensions
 * created through `project.extensions.create(...)`.
 */
public open class SliderExtension
    @Inject
    constructor(
        objects: ObjectFactory,
    ) {
        @Suppress("unused")
        public val configPath: Property<String> = objects.property(String::class.java)

        @Suppress("unused")
        public val language: Property<String> = objects.property(String::class.java)

        @Suppress("unused")
        public val supportedLanguages: Property<String> = objects.property(String::class.java)

        /**
         * Generate and publish the presentations hub (`index.html` +
         * `slides.json`). Defaults to false: a generated presentation is
         * standalone unless the hub is explicitly enabled.
         */
        public val dashboard: Property<Boolean> = objects.property(Boolean::class.java)

        /** Optional deployment target repository (DSL source of the cascade). */
        public val deployRepo: Property<String> = objects.property(String::class.java)

        /** Optional deployment branch (DSL source of the cascade). */
        public val deployBranch: Property<String> = objects.property(String::class.java)

        /** Optional deployment username (DSL source of the cascade). */
        public val deployUsername: Property<String> = objects.property(String::class.java)

        /**
         * Optional public endpoint URL exposed to decks through the
         * `endpoint-url` AsciiDoc attribute. Defaults to an empty neutral
         * value; no brand URL is hardcoded by the plugin.
         */
        public val endpointUrl: Property<String> = objects.property(String::class.java)

        /** Typed export configuration (formats + print theme). */
        public val export: ExportDsl = objects.newInstance(ExportDsl::class.java)

        /** AI/RAG opt-in configuration (disabled by default). */
        public val ai: AiDsl = objects.newInstance(AiDsl::class.java)

        /** Block DSL: `slider { export { formats.set(...); printTheme.set(...) } }`. */
        public fun export(configure: Action<ExportDsl>) {
            configure.execute(export)
        }

        /** Block DSL: `slider { ai { enabled.set(true); provider.set("gemini") } }`. */
        public fun ai(configure: Action<AiDsl>) {
            configure.execute(ai)
        }
    }
