package slider.dev

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.BlockingQueue
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Minimal local dev server: serves the rendered HTML directory (with the
 * live-reload snippet injected into HTML responses) and pushes SSE `reload`
 * events to connected browsers after a targeted rebuild.
 */
public interface DevServer : AutoCloseable {
    public val port: Int

    public fun start()

    public fun broadcastReload()

    override fun close()
}

public class SliderDevServer(
    private val root: File,
    private val requestedPort: Int,
    private val host: String = "127.0.0.1",
) : DevServer {
    private var server: HttpServer? = null
    private val executor = Executors.newCachedThreadPool()
    private val listeners = CopyOnWriteArrayList<BlockingQueue<String>>()

    override var port: Int = requestedPort
        private set

    override fun start() {
        val http = HttpServer.create(InetSocketAddress(host, requestedPort), 0)
        http.createContext(DevLiveReload.EVENT_PATH) { exchange -> handleEvents(exchange) }
        http.createContext("/__slider_dev/qr.svg") { exchange -> handleQr(exchange) }
        http.createContext("/") { exchange -> handleStatic(exchange) }
        http.executor = executor
        http.start()
        server = http
        port = http.address.port
    }

    override fun broadcastReload() {
        listeners.forEach { queue -> queue.offer(DevLiveReload.RELOAD_EVENT) }
    }

    override fun close() {
        server?.stop(0)
        listeners.forEach { queue -> queue.offer(STOP) }
        listeners.clear()
        executor.shutdownNow()
        executor.awaitTermination(1, TimeUnit.SECONDS)
    }

    private fun handleEvents(exchange: HttpExchange) {
        exchange.responseHeaders.apply {
            add("Content-Type", "text/event-stream")
            add("Cache-Control", "no-cache")
            add("Connection", "keep-alive")
        }
        exchange.sendResponseHeaders(200, 0)
        val queue = LinkedBlockingQueue<String>()
        listeners += queue
        try {
            exchange.responseBody.use { out ->
                out.write(": connected\n\n".toByteArray())
                out.flush()
                while (true) {
                    val event = queue.take()
                    if (event == STOP) break
                    out.write(event.toByteArray())
                    out.flush()
                }
            }
        } catch (_: Exception) {
        } finally {
            listeners -= queue
            exchange.close()
        }
    }

    private fun handleStatic(exchange: HttpExchange) {
        try {
            val method = exchange.requestMethod
            if (method != "GET" && method != "HEAD") {
                exchange.sendResponseHeaders(405, -1)
                return
            }
            val path = exchange.requestURI.path.orEmpty()
            val deck = queryParam(exchange, "deck")
            if (path == "/" || path.isBlank()) {
                val deckFile = deck?.takeIf { it.isNotBlank() }?.let { DevPathResolver.resolveDeck(root, it) }
                if (deckFile != null) {
                    serveFile(exchange, method, deckFile)
                } else if (deck != null && deck.isNotBlank()) {
                    exchange.sendResponseHeaders(404, -1)
                } else {
                    val page = DevIndexPage.render(host, port, DevPathResolver.listDecks(root), null)
                    serveBytes(exchange, method, "text/html; charset=utf-8", DevLiveReload.inject(page).toByteArray())
                }
                return
            }
            val file = DevPathResolver.resolve(root, path)
            if (file == null) {
                exchange.sendResponseHeaders(404, -1)
                return
            }
            serveFile(exchange, method, file)
        } finally {
            exchange.close()
        }
    }

    private fun handleQr(exchange: HttpExchange) {
        try {
            val method = exchange.requestMethod
            if (method != "GET" && method != "HEAD") {
                exchange.sendResponseHeaders(405, -1)
                return
            }
            val deck = queryParam(exchange, "deck")
            val target = DevShareLink.deckUrl(host, port, deck)
            serveBytes(exchange, method, "image/svg+xml; charset=utf-8", DevShareLink.qrSvg(target).toByteArray())
        } finally {
            exchange.close()
        }
    }

    private fun serveFile(
        exchange: HttpExchange,
        method: String,
        file: File,
    ) {
        val bytes =
            if (file.extension.equals("html", ignoreCase = true)) {
                DevLiveReload.inject(file.readText()).toByteArray()
            } else {
                file.readBytes()
            }
        serveBytes(exchange, method, DevContentType.forFile(file), bytes)
    }

    private fun serveBytes(
        exchange: HttpExchange,
        method: String,
        contentType: String,
        bytes: ByteArray,
    ) {
        exchange.responseHeaders.add("Content-Type", contentType)
        exchange.responseHeaders.add("Cache-Control", "no-store")
        if (method == "HEAD") {
            exchange.sendResponseHeaders(200, -1)
            return
        }
        exchange.sendResponseHeaders(200, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun queryParam(
        exchange: HttpExchange,
        name: String,
    ): String? {
        val raw = exchange.requestURI.rawQuery ?: return null
        return raw
            .split('&')
            .mapNotNull { part ->
                val index = part.indexOf('=')
                if (index <= 0) return@mapNotNull null
                val key = URLDecoder.decode(part.substring(0, index), StandardCharsets.UTF_8)
                if (key != name) return@mapNotNull null
                URLDecoder.decode(part.substring(index + 1), StandardCharsets.UTF_8)
            }.firstOrNull()
    }

    private companion object {
        const val STOP: String = "__slider_dev_stop__"
    }
}
