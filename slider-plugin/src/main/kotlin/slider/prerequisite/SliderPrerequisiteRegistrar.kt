package slider.prerequisite

import org.gradle.api.JavaVersion

public object SliderPrerequisiteRegistrar {
    public fun checkJavaVersion(): Unit =
        JavaVersionGuard.requireJava23FromMajor(
            JavaVersion.current().majorVersion,
        )
}
