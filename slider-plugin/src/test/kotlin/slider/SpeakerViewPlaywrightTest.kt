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

            page.evaluate(
                """() => {
                    window.__sliderMessages = [];
                    window.addEventListener('message', (event) => {
                        window.__sliderMessages.push(String(event.data).slice(0, 200));
                    });
                }""",
            )
            // Move from the title slide (no speaker notes) to the Introduction slide.
            page.keyboard().press("ArrowRight")
            page.waitForFunction(
                "() => window.Reveal && Reveal.getIndices().h >= 1",
                null,
                Page.WaitForFunctionOptions().setTimeout(5_000.0),
            )
            page.keyboard().press("S")

            val popup = popupFuture.get(15, TimeUnit.SECONDS)
            popup.waitForLoadState()
            var state = ""
            val deadline = System.currentTimeMillis() + 10_000
            while (System.currentTimeMillis() < deadline) {
                val mainMessages = page.evaluate("() => JSON.stringify(window.__sliderMessages || [])") as String
                state =
                    popup.evaluate(
                        """() => {
                            const notes = document.querySelector('.speaker-controls-notes');
                            const value = document.querySelector('.speaker-controls-notes .value');
                            const status = document.querySelector('#connection-status');
                            const iframe = document.querySelector('#current-slide iframe');
                            let iframeReady = null;
                            let iframeUrl = null;
                            try {
                                iframeUrl = iframe ? iframe.src : null;
                                iframeReady = iframe && iframe.contentWindow && iframe.contentWindow.Reveal
                                    ? iframe.contentWindow.Reveal.isReady()
                                    : null;
                            } catch (e) {
                                iframeReady = 'error:' + e;
                            }
                            return JSON.stringify({
                                title: document.title,
                                notes: value ? value.textContent : null,
                                notesClass: notes ? notes.className : null,
                                status: status ? status.textContent : null,
                                statusDisplay: status ? status.style.display : null,
                                origin: window.location.origin,
                                openerOrigin: window.opener ? window.opener.location.origin : null,
                                iframeUrl: iframeUrl,
                                iframeReady: iframeReady
                            });
                        }""",
                    ) as String
                state = "$state|mainMessages=$mainMessages"
                if (state.contains("Welcome to this capsule feed pipeline demonstration.")) break
                Thread.sleep(250)
            }

            assertThat(state).contains("Welcome to this capsule feed pipeline demonstration.")
            assertThat(popup.title()).contains("Speaker View")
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
