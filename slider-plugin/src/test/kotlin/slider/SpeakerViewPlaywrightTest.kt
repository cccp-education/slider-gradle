package slider

import com.microsoft.playwright.Page
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/**
 * SLD-E2E-2 — behavioural test of the Reveal.js speaker view: pressing `S` on
 * a rendered deck must open the speaker-view popup containing the current
 * slide's speaker notes (real Chromium, real notes plugin from `asciidoc-kernel`).
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SpeakerViewPlaywrightTest {
    companion object {
        private const val PORT = 4339
        private const val FIXTURE = "capsule-feed-demo-en-deck.html"
        private val support = PlaywrightFixtureSupport()

        @BeforeAll
        @JvmStatic
        fun launchBrowser() {
            support.requireFixture("playwright.ltr.fixtures.dir", FIXTURE)
            support.launchBrowser()
        }

        @AfterAll
        @JvmStatic
        fun closeBrowser() = support.closeBrowser()
    }

    @Test
    fun `pressing S opens the speaker view popup with the speaker notes`() {
        val fixtureDir = fixtureDir("playwright.ltr.fixtures.dir")
        assertThat(fixtureDir.resolve(FIXTURE).toFile().exists())
            .`as`("LTR fixture HTML must exist — run ci/playwright-fixtures.sh")
            .isTrue()

        support.withPageAndContext(fixtureDir, FIXTURE, port = PORT) { page, context ->
            val popupFuture = CompletableFuture<Page>()
            context.onPage { opened ->
                if (opened != page) popupFuture.complete(opened)
            }

            page.keyboard().press("S")

            val popup = popupFuture.get(15, TimeUnit.SECONDS)
            popup.waitForLoadState()
            popup.waitForFunction(
                """() => {
                    const el = document.querySelector('.speaker-controls-notes .value');
                    return !!el && (el.textContent || '').includes('Welcome to this capsule feed pipeline demonstration.');
                }""",
                null,
                Page.WaitForFunctionOptions().setTimeout(10_000.0),
            )

            assertThat(popup.title()).contains("Speaker View")
            val notes =
                popup.evalOnSelector(
                    ".speaker-controls-notes .value",
                    "el => el.textContent",
                ) as String
            assertThat(notes).contains("Welcome to this capsule feed pipeline demonstration.")
            assertThat(popup.content()).contains("speaker-controls-notes")
        }
    }

    private fun fixtureDir(property: String): Path {
        val dir =
            System.getProperty(property)
                ?: error("System property '$property' not set — run ci/playwright-fixtures.sh")
        return Path.of(dir).toAbsolutePath().normalize()
    }
}
