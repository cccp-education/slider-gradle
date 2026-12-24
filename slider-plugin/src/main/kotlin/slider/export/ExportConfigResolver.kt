package slider.export

import slider.config.PluginConfigurationResolver

/**
 * Cascade resolution for export options: CLI / `gradle.properties` property >
 * typed DSL `slider { export { ... } }` > default.
 */
object ExportConfigResolver {
    const val FORMATS_PROPERTY: String = "deck.exportFormats"
    const val PRINT_THEME_PROPERTY: String = "deck.printTheme"
    const val DEFAULT_FORMATS: String = "html,pdf,png,pptx,handout,single,zip"
    const val DEFAULT_PRINT_THEME: String = "print"

    fun resolveFormats(
        property: String?,
        dsl: List<String>?,
    ): String =
        PluginConfigurationResolver.resolveString(
            property,
            dsl?.joinToString(","),
        ) ?: DEFAULT_FORMATS

    fun resolvePrintTheme(
        property: String?,
        dsl: String?,
    ): String =
        PluginConfigurationResolver.resolveString(
            property,
            dsl,
        ) ?: DEFAULT_PRINT_THEME
}
