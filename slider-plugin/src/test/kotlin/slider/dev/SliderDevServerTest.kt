package slider.dev

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class SliderDevServerTest {
    @Test
    fun `serves html with live reload script and static assets over http`(
        @TempDir dir: File,
    ) {
        val root = dir.resolve("served").apply { mkdirs() }
        root.resolve("deck.html").writeText("<html><body><h1>Deck</h1></body></html>")
        root.resolve("talaria.css").writeText("body { color: black; }")
        val server = SliderDevServer(root, 0)
        server.start()
        try {
            val client = HttpClient.newHttpClient()
            val base = "http://127.0.0.1:${server.port}"

            val html =
                client.send(
                    HttpRequest.newBuilder(URI.create("$base/deck.html")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
            assertThat(html.statusCode()).isEqualTo(200)
            assertThat(html.headers().firstValue("Content-Type").orElse("")).startsWith("text/html")
            assertThat(html.body()).contains(DevLiveReload.MARKER).contains("</body>")

            val css =
                client.send(
                    HttpRequest.newBuilder(URI.create("$base/talaria.css")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(),
                )
            assertThat(css.statusCode()).isEqualTo(200)
            assertThat(css.headers().firstValue("Content-Type").orElse("")).startsWith("text/css")
            assertThat(css.body()).contains("body { color: black; }")

            val missing =
                client.send(
                    HttpRequest.newBuilder(URI.create("$base/missing.html")).GET().build(),
                    HttpResponse.BodyHandlers.discarding(),
                )
            assertThat(missing.statusCode()).isEqualTo(404)

            val post =
                client.send(
                    HttpRequest.newBuilder(URI.create("$base/deck.html")).POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.discarding(),
                )
            assertThat(post.statusCode()).isEqualTo(405)
        } finally {
            server.close()
        }
    }
}
