package slider

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.nio.file.Files
import java.nio.file.Path

/**
 * Shared Playwright lifecycle and in-process HTTP server support for visual
 * tests that validate pre-generated Reveal.js HTML fixtures.
 *
 * The fixtures are produced by the ROOT consumer project's
 * `generatePlaywrightFixtures` task (LTR + RTL) and Chromium is installed at
 * the Playwright version pinned in the catalog — CI runs
 * `ci/playwright-fixtures.sh` before the tests, so the three browser suites are
 * always active (no `assumeTrue` skip).
 *
 * Usage in a `@TestInstance(PER_CLASS)` test:
 * ```
 * private val support = PlaywrightFixtureSupport()
 *
 * @BeforeAll  fun launch()  = support.launchBrowser()
 * @AfterAll   fun close()   = support.closeBrowser()
 *
 * @Test fun test() {
 *     support.withPage(fixtureHtmlPath) { page ->
 *         // assertions on page
 *     }
 * }
 * ```
 */
class PlaywrightFixtureSupport {
    private lateinit var playwright: Playwright
    private lateinit var browser: Browser

    /**
     * Fails explicitly when the pre-generated fixture is absent: no silent
     * skip. Run `./gradlew generatePlaywrightFixtures` in the root consumer
     * (CI: `ci/playwright-fixtures.sh`).
     */
    fun requireFixture(
        property: String,
        fileName: String,
    ) {
        val dir = System.getProperty(property)?.let { Path.of(it) }
        check(dir != null && dir.resolve(fileName).toFile().exists()) {
            "Playwright fixture '$fileName' absent (system property '$property') — " +
                "run 'ci/playwright-fixtures.sh' or './gradlew generatePlaywrightFixtures' in the root project"
        }
    }

    fun launchBrowser() {
        playwright = Playwright.create()
        browser =
            playwright.chromium().launch(
                com.microsoft.playwright.BrowserType
                    .LaunchOptions()
                    .setHeadless(true)
                    .setArgs(listOf("--no-sandbox", "--disable-gpu")),
            )
    }

    fun closeBrowser() {
        if (this::browser.isInitialized) browser.close()
        if (this::playwright.isInitialized) playwright.close()
    }

    /**
     * Starts an in-process JDK [HttpServer] on [port] serving [serveRoot], then
     * executes [block] with a fresh page navigating to
     * `http://localhost:$port/[relativePath]`.
     *
     * No external process (no `python3`, no `npx serve`) is required.
     */
    fun withPage(
        serveRoot: Path,
        relativePath: String,
        port: Int = 4335,
        block: (Page) -> Unit,
    ) = withPageAndContext(serveRoot, relativePath, port) { page, _ -> block(page) }

    fun withPageAndContext(
        serveRoot: Path,
        relativePath: String,
        port: Int = 4335,
        block: (Page, BrowserContext) -> Unit,
    ) {
        val server = startHttpServer(serveRoot, port)
        var context: BrowserContext? = null
        try {
            context = browser.newContext()
            val page = context.newPage()
            val url = "http://localhost:$port/$relativePath"
            page.navigate(url)
            page.waitForSelector(".reveal .slides")
            block(page, context)
        } finally {
            context?.close()
            server.stop(0)
        }
    }

    private fun startHttpServer(
        serveRoot: Path,
        port: Int,
    ): HttpServer {
        val root = serveRoot.toAbsolutePath().normalize()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", port), 0)
        server.createContext("/") { exchange ->
            val rawPath = exchange.requestURI.path.trimStart('/')
            val requested = rawPath.ifEmpty { "index.html" }
            val file = root.resolve(requested).normalize()
            if (!file.startsWith(root) || !Files.isRegularFile(file)) {
                exchange.sendResponseHeaders(404, -1)
                exchange.close()
                return@createContext
            }
            val bytes = Files.readAllBytes(file)
            exchange.responseHeaders.add("Content-Type", contentType(file))
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        return server
    }

    private fun contentType(file: Path): String {
        val name = file.fileName.toString()
        return when (name.substringAfterLast('.', "").lowercase()) {
            "html" -> "text/html; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "js", "mjs" -> "application/javascript; charset=utf-8"
            "json" -> "application/json; charset=utf-8"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "woff" -> "font/woff"
            "woff2" -> "font/woff2"
            "ttf" -> "font/ttf"
            else -> "application/octet-stream"
        }
    }
}
