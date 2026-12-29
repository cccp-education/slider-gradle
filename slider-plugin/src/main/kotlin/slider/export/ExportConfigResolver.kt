package slider.export

import slider.config.PluginConfigurationResolver

/**
 * Cascade resolution for export options: CLI / `gradle.properties` property >
 * typed DSL `slider { export { ... } }` > default.
 */
public object ExportConfigResolver {
    public const val FORMATS_PROPERTY: String = "deck.exportFormats"
    public const val PRINT_THEME_PROPERTY: String = "deck.printTheme"
    public const val DEFAULT_FORMATS: String = "html,pdf,png,pptx,handout,single,zip"
    public const val DEFAULT_PRINT_THEME: String = "print"

    public fun resolveFormats(
        property: String?,
        dsl: List<String>?,
    ): String =
        PluginConfigurationResolver.resolveString(
            property,
            dsl?.joinToString(","),
        ) ?: DEFAULT_FORMATS

    public fun resolvePrintTheme(
        property: String?,
        dsl: String?,
    ): String =
        PluginConfigurationResolver.resolveString(
            property,
            dsl,
        ) ?: DEFAULT_PRINT_THEME
}
