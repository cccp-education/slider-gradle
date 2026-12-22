package slider.translate

import contracts.i18n.LanguageCatalog
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import slider.translate.TranslatorManager.PromptManager.getTranslatePromptMessage
import slider.translate.TranslatorManager.translationTasks
import slider.translate.TranslatorManager.uppercaseFirstChar

class TranslatorManagerTest {
    @Test
    fun `uppercaseFirstChar capitalizes the first character only`() {
        assertThat("english".uppercaseFirstChar).isEqualTo("English")
        assertThat("fRENCH".uppercaseFirstChar).isEqualTo("FRENCH")
    }

    @Test
    fun `supported languages mirror the N0 catalogue`() {
        assertThat(TranslatorManager.supportedLanguages).containsExactlyInAnyOrderElementsOf(LanguageCatalog.supportedCodes())
        assertThat(TranslatorManager.MODEL).isEqualTo("gemma3:1b-it-fp16")
    }

    @Test
    fun `translation tasks expand every ordered pair of languages`() {
        val tasks = setOf("fr", "en", "ar").translationTasks()
        assertThat(tasks).hasSize(6)
        assertThat(tasks).contains(
            "FrToEn" to ("Fr" to "En"),
            "EnToFr" to ("En" to "Fr"),
            "ArToFr" to ("Ar" to "Fr"),
        )
    }

    @Test
    fun `translation prompt names source and target languages`() {
        val prompt = ("fr" to "en").getTranslatePromptMessage("Bonjour")
        assertThat(prompt)
            .contains("Français (fr)")
            .contains("English (en)")
            .contains("Bonjour")
    }

    @Test
    fun `translation prompt falls back to raw codes for unknown languages`() {
        val prompt = ("xx" to "yy").getTranslatePromptMessage("Hello")
        assertThat(prompt).contains("xx").contains("yy").contains("Hello")
    }
}
