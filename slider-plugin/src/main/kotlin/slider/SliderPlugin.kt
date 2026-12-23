package slider

import org.gradle.api.Plugin
import org.gradle.api.Project
import slider.ai.AssistantManager.createChatTasks
import slider.extension.SliderExtensionRegistrar
import slider.prerequisite.SliderPrerequisiteRegistrar.checkJavaVersion
import slider.wiring.SliderWiringRegistrar.applyPlugins
import slider.wiring.SliderWiringRegistrar.configureRepositories

class SliderPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            checkJavaVersion()
            configureRepositories(this)
            applyPlugins(this)
            SliderExtensionRegistrar.register(this)
            SliderTasks.registerTasks(this)
            createChatTasks()
        }
    }

    typealias SliderExtension = slider.extension.SliderExtension
}
