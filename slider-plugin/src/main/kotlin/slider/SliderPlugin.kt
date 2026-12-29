package slider

import org.gradle.api.Plugin
import org.gradle.api.Project
import slider.ai.AssistantManager.createChatTasks
import slider.extension.SliderExtensionRegistrar
import slider.prerequisite.SliderPrerequisiteRegistrar.checkJavaVersion

public class SliderPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        with(project) {
            checkJavaVersion()
            SliderExtensionRegistrar.register(this)
            SliderTasks.registerTasks(this)
            createChatTasks()
        }
    }

    public typealias SliderExtension = slider.extension.SliderExtension
}
