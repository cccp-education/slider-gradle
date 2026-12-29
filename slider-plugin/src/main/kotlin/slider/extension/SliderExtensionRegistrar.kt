package slider.extension

import org.gradle.api.Project
import slider.Slides.RevealJsSlides.GROUP_TASK_SLIDER

/**
 * Registrar for the slider Gradle extension.
 *
 * Registers the `slider {}` DSL block ([SliderExtension]) so consumers can
 * configure `configPath`, `language`, and `supportedLanguages`.
 *
 * Rendering no longer pins the AsciidoctorJ or Reveal.js versions: the
 * `asciidoc-kernel` renderer embeds its converter and runtime, so the
 * asciidoctor-gradle extensions (and grolifant) are gone.
 */
public object SliderExtensionRegistrar {
    /**
     * Registers the `slider {}` DSL extension on [project].
     */
    public fun register(project: Project) {
        project.extensions.create(GROUP_TASK_SLIDER, SliderExtension::class.java)
    }
}
