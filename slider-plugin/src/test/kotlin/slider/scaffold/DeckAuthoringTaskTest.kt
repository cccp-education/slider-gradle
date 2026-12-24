package slider.scaffold

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.gradle.api.Task
import org.gradle.api.internal.TaskInternal
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DeckAuthoringTaskTest {
    private fun executeActions(task: Task) {
        (task as TaskInternal).actions.forEach { it.execute(task) }
    }

    @Test
    fun `newDeck creates a deck from properties and initDeck alias exists`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set("deckName", "My Awesome Talk")
        project.extensions.extraProperties.set("deckTemplate", "showcase")
        project.extensions.extraProperties.set("deckTitle", "Product Launch")
        project.extensions.extraProperties.set("deckAuthor", "Ada")
        project.extensions.extraProperties.set("deckLanguage", "fr")
        DeckAuthoringTaskRegistrar.register(project)
        assertThat(project.tasks.findByName(DeckAuthoringTaskRegistrar.TASK_INIT_DECK)).isNotNull()

        executeActions(project.tasks.getByName(DeckAuthoringTaskRegistrar.TASK_NEW_DECK))

        val target = File(dir, "slides/misc/my-awesome-talk-deck.adoc")
        assertThat(target).exists()
        assertThat(target.readText())
            .startsWith("= Product Launch")
            .contains(":author: Ada")
            .contains(":lang: fr")
            .contains("== The problem")
            .contains("== Demo")
    }

    @Test
    fun `newDeck refuses to overwrite unless force is set and lists templates on unknown template`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set("deckName", "demo")
        project.extensions.extraProperties.set("deckTemplate", "basic")
        DeckAuthoringTaskRegistrar.register(project)
        val task = project.tasks.getByName(DeckAuthoringTaskRegistrar.TASK_NEW_DECK)
        executeActions(task)

        assertThatThrownBy { executeActions(task) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("already exists")

        val forced = ProjectBuilder.builder().withProjectDir(dir).build()
        forced.extensions.extraProperties.set("deckName", "demo")
        forced.extensions.extraProperties.set("deckTemplate", "basic")
        forced.extensions.extraProperties.set("deckForce", "true")
        DeckAuthoringTaskRegistrar.register(forced)
        executeActions(forced.tasks.getByName(DeckAuthoringTaskRegistrar.TASK_NEW_DECK))

        val unknown =
            ProjectBuilder.builder().withProjectDir(dir.resolve("unknown").apply { mkdirs() }).build()
        unknown.extensions.extraProperties.set("deckName", "demo")
        unknown.extensions.extraProperties.set("deckTemplate", "does-not-exist")
        DeckAuthoringTaskRegistrar.register(unknown)
        assertThatThrownBy { executeActions(unknown.tasks.getByName(DeckAuthoringTaskRegistrar.TASK_NEW_DECK)) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("unknown template")
            .hasMessageContaining("basic")
    }

    @Test
    fun `newDeck resolves missing values interactively through the prompt seam`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val task = project.tasks.register("newDeck", NewDeckTask::class.java).get()
        task.outputDir.set(File(dir, "slides/misc"))
        val answers = ArrayDeque(listOf("Product Launch", "showcase", "Launch Deck", "Ada"))
        task.prompt = { answers.removeFirstOrNull() }

        executeActions(task)

        val target = File(dir, "slides/misc/product-launch-deck.adoc")
        assertThat(target).exists()
        assertThat(target.readText())
            .startsWith("= Launch Deck")
            .contains(":author: Ada")
            .contains("== The problem")
    }

    @Test
    fun `newDeck fails without a deck name when non interactive and listDeckTemplates writes the gallery`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        DeckAuthoringTaskRegistrar.register(project)
        assertThatThrownBy { executeActions(project.tasks.getByName(DeckAuthoringTaskRegistrar.TASK_NEW_DECK)) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("missing deck name")
            .hasMessageContaining("basic")

        executeActions(project.tasks.getByName(DeckAuthoringTaskRegistrar.TASK_LIST_DECK_TEMPLATES))
        assertThat(File(dir, "build/slider/deck-templates.txt").readText())
            .contains("basic")
            .contains("workshop")
            .contains("showcase")
            .contains("talk")
    }
}
