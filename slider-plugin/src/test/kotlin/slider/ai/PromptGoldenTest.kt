package slider.ai

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.security.MessageDigest

class PromptGoldenTest {
    private fun sha256(value: String): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    @Test
    fun `context and deck system prompts match their frozen golden hashes`() {
        val context = AssistantManager.PromptManager.contextSystemPrompt
        val deck = AssistantManager.PromptManager.deckSystemPrompt

        assertThat(sha256(context)).isEqualTo("d6ae7297eaf2ef5d7b1a805530c2efdaf061d10ea3a258f9fd6d97fdb3a973a1")
        assertThat(sha256(deck)).isEqualTo("169f3945767ae7557474906263919237427b0fadcf7672f9b5eb6577bd803b39")
        assertThat(context).contains("OUTPUT CONTRACT").contains("SLIDE PLANNING RULES")
        assertThat(deck).contains("SIZE CONSTRAINTS").contains("ABSOLUTE RULES")
    }
}
