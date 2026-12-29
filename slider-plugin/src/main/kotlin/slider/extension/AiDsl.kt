package slider.extension

import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property
import javax.inject.Inject

/**
 * AI/RAG opt-in DSL:
 * ```
 * slider {
 *     ai {
 *         enabled.set(true)
 *         provider.set("gemini")
 *     }
 * }
 * ```
 * Provider credentials are BYOK and resolved by the codebase N1
 * `LlmBuildService` (environment/pool), never hardcoded in the build script.
 */
public open class AiDsl
    @Inject
    constructor(
        objects: ObjectFactory,
    ) {
        public val enabled: Property<Boolean> = objects.property(Boolean::class.java)

        public val provider: Property<String> = objects.property(String::class.java)
    }
