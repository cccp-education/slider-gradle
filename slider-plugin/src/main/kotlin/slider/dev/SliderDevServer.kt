package slider.dev

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.net.InetSocketAddress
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
interface DevServer : AutoCloseable {
    val port: Int

    fun start()

    fun broadcastReload()

    override fun close()
}

class SliderDevServer(
    private val root: File,
    private val requestedPort: Int,
) : DevServer {
    private var server: HttpServer? = null
    private val executor = Executors.newCachedThreadPool()
    private val listeners = CopyOnWriteArrayList<BlockingQueue<String>>()

    override var port: Int = requestedPort
        private set

    override fun start() {
        val http = HttpServer.create(InetSocketAddress("127.0.0.1", requestedPort), 0)
        http.createContext(DevLiveReload.EVENT_PATH) { exchange -> handleEvents(exchange) }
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
            val file = DevPathResolver.resolve(root, exchange.requestURI.path.orEmpty())
            if (file == null) {
                exchange.sendResponseHeaders(404, -1)
                return
            }
            val bytes =
                if (file.extension.equals("html", ignoreCase = true)) {
                    DevLiveReload.inject(file.readText()).toByteArray()
                } else {
                    file.readBytes()
                }
            exchange.responseHeaders.add("Content-Type", DevContentType.forFile(file))
            exchange.responseHeaders.add("Cache-Control", "no-store")
            if (method == "HEAD") {
                exchange.sendResponseHeaders(200, -1)
                return
            }
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        } finally {
            exchange.close()
        }
    }

    private companion object {
        const val STOP: String = "__slider_dev_stop__"
    }
}
