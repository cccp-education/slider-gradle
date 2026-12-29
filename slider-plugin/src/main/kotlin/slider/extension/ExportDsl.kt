package slider.extension

import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import javax.inject.Inject

/**
 * Typed export DSL:
 * ```
 * slider {
 *     export {
 *         formats.set(listOf("html", "pdf", "handout"))
 *         printTheme.set("high-contrast")
 *     }
 * }
 * ```
 */
public open class ExportDsl
    @Inject
    constructor(
        objects: ObjectFactory,
    ) {
        public val formats: ListProperty<String> = objects.listProperty(String::class.java)

        public val printTheme: Property<String> = objects.property(String::class.java)
    }
