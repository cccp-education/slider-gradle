package slider.scaffold

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DeckStarterKitCatalogTest {
    @Test
    fun `catalog exposes the starter kits and a readable gallery`() {
        assertThat(DeckStarterKitCatalog.ids()).containsExactly("basic", "workshop", "showcase", "talk")
        assertThat(DeckStarterKitCatalog.find("WORKSHOP")?.id).isEqualTo("workshop")
        assertThat(DeckStarterKitCatalog.find("unknown")).isNull()
        val gallery = DeckStarterKitCatalog.gallery()
        DeckStarterKitCatalog.ids().forEach { id -> assertThat(gallery).contains(id) }
    }

    @Test
    fun `render produces a slider deck with attributes slides and notes`() {
        val kit = DeckStarterKitCatalog.find("basic")!!
        val deck = DeckStarterKitCatalog.render(kit, "My Talk", "Ada Lovelace", "fr")

        assertThat(deck)
            .startsWith("= My Talk\n")
            .contains(":author: Ada Lovelace")
            .contains(":lang: fr")
            .contains(":revealjs_theme: black")
            .contains("[.slide]\n== Agenda")
            .contains("* Context")
            .contains("[NOTE.speaker]\n--\n")
    }

    @Test
    fun `slugify produces a safe file name`() {
        assertThat(DeckSlug.slugify("My Awesome Talk!")).isEqualTo("my-awesome-talk")
        assertThat(DeckSlug.slugify("  Déjà vu 2026 ")).isEqualTo("d-j-vu-2026")
        assertThat(DeckSlug.slugify("!!!")).isEmpty()
    }
}
