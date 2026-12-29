package slider.repository

import com.sun.net.httpserver.HttpServer
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.net.InetSocketAddress
import java.util.zip.ZipInputStream

class DeployTargetTest {
    @Test
    fun `parses target types and rejects unknown ones`() {
        assertThat(DeployTargetType.parse(null)).isEqualTo(DeployTargetType.PAGES)
        assertThat(DeployTargetType.parse("NETLIFY")).isEqualTo(DeployTargetType.NETLIFY)
        assertThat(DeployTargetType.parse("cloudflare")).isEqualTo(DeployTargetType.CLOUDFLARE)
        assertThat(DeployTargetType.parse("s3")).isEqualTo(DeployTargetType.S3)
        assertThatThrownBy { DeployTargetType.parse("ftp") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("Unsupported deploy target")
            .hasMessageContaining("pages, netlify, cloudflare, s3")
    }

    @Test
    fun `guard redacts secrets and validates safe target ids`() {
        val redacted = DeployGuard.redact("failed with token supersecret and supersecret", listOf("supersecret", ""))
        assertThat(redacted).isEqualTo("failed with token *** and ***")

        DeployGuard.validateTargetId(DeployTargetType.PAGES, "")
        DeployGuard.validateTargetId(DeployTargetType.NETLIFY, "site-1")
        assertThatThrownBy { DeployGuard.validateTargetId(DeployTargetType.NETLIFY, "") }
            .isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { DeployGuard.validateTargetId(DeployTargetType.S3, "../bucket") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("path traversal")
    }

    @Test
    fun `planner derives preview branches deterministically`() {
        assertThat(DeployPlanner.targetBranch("main", false)).isEqualTo("main")
        assertThat(DeployPlanner.targetBranch("feature/x", true)).isEqualTo("preview/feature/x")
        assertThat(
            DeployPlanner.resolveBranch(
                DeployTargetConfig(type = DeployTargetType.CLOUDFLARE, branch = "release", preview = true),
            ),
        ).isEqualTo("preview/release")
    }

    @Test
    fun `archive is deterministic and report is json escaped`(
        @TempDir dir: File,
    ) {
        dir.resolve("b.txt").writeText("b")
        dir.resolve("sub").mkdirs()
        dir.resolve("sub/a.txt").writeText("a")
        val first = DeployArchive.zip(dir)
        val second = DeployArchive.zip(dir)
        assertThat(first).isEqualTo(second)
        val names = mutableListOf<String>()
        ZipInputStream(first.inputStream()).use { zip ->
            generateSequence { zip.nextEntry }
                .filterNot { it.isDirectory }
                .forEach { names += it.name }
        }
        assertThat(names).containsExactly("b.txt", "sub/a.txt")

        val report =
            DeployReport(
                target = "netlify",
                branch = "preview/x",
                dryRun = false,
                success = true,
                url = "https://demo.netlify.app",
                message = "ok \"quoted\"\nline",
                files = 3,
            )
        assertThat(report.render()).contains("target=netlify").contains("url=https://demo.netlify.app")
        assertThat(report.toJson())
            .contains("\"dryRun\":false")
            .contains("\"success\":true")
            .contains("\"message\":\"ok \\\"quoted\\\"\\nline\"")
    }

    @Test
    fun `dispatcher dry run bypasses clients and routes configured target`(
        @TempDir dir: File,
    ) {
        val client =
            object : DeployClient {
                var calls = 0

                override fun deploy(
                    config: DeployTargetConfig,
                    payloadDir: File,
                    token: String,
                ): DeployOutcome {
                    calls++
                    return DeployOutcome.Success("https://ok", "deployed")
                }
            }
        val dispatcher = DeployDispatcher(mapOf(DeployTargetType.NETLIFY to client))
        val config = DeployTargetConfig(type = DeployTargetType.NETLIFY, targetId = "site", dryRun = true)
        val dry = dispatcher.dispatch(config, dir, "secret")
        assertThat(dry).isInstanceOf(DeployOutcome.Success::class.java)
        assertThat(client.calls).isZero()
        assertThatThrownBy { dispatcher.dispatch(config.copy(targetId = ""), dir, "secret") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("non-blank target id")

        val real = dispatcher.dispatch(config.copy(dryRun = false), dir, "secret")
        assertThat(real).isEqualTo(DeployOutcome.Success("https://ok", "deployed"))
        assertThat(client.calls).isEqualTo(1)
        val unknown = dispatcher.dispatch(config.copy(type = DeployTargetType.S3, dryRun = false), dir, "secret")
        assertThat(unknown).isInstanceOf(DeployOutcome.Failure::class.java)
    }

    @Test
    fun `netlify client uploads zip and redacts token on loopback error`(
        @TempDir dir: File,
    ) {
        dir.resolve("index.html").writeText("<html/>")
        var status = 200
        var body = """{"id":"d1","state":"ready","ssl_url":"https://demo.netlify.app"}"""
        var authorization = ""
        var contentType = ""
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/sites/site-1/deploys") { exchange ->
            authorization = exchange.requestHeaders.getFirst("Authorization").orEmpty()
            contentType = exchange.requestHeaders.getFirst("Content-Type").orEmpty()
            exchange.requestBody.use { it.readBytes() }
            val bytes = body.toByteArray()
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val config =
                DeployTargetConfig(
                    type = DeployTargetType.NETLIFY,
                    targetId = "site-1",
                    baseUrl = "http://127.0.0.1:${server.address.port}",
                )
            val client = NetlifyDeployClient()
            val ok = client.deploy(config, dir, "tok-secret")
            assertThat(ok).isEqualTo(DeployOutcome.Success("https://demo.netlify.app", "Netlify deploy accepted"))
            assertThat(authorization).isEqualTo("Bearer tok-secret")
            assertThat(contentType).isEqualTo("application/zip")

            status = 401
            body = "denied for tok-secret"
            val failure = client.deploy(config, dir, "tok-secret") as DeployOutcome.Failure
            assertThat(failure.message).contains("HTTP 401").doesNotContain("tok-secret")
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `cloudflare and s3 command clients build expected commands and redact failures`(
        @TempDir dir: File,
    ) {
        val calls = mutableListOf<Pair<List<String>, Map<String, String>>>()
        var exit = 0
        var output = "deployed https://pages.example"
        val runner =
            CommandRunner { command, env ->
                calls += command to env
                CommandResult(exit, output)
            }
        val cloudflare = CloudflarePagesDeployClient(runner)
        val cfConfig =
            DeployTargetConfig(
                type = DeployTargetType.CLOUDFLARE,
                targetId = "my-project",
                branch = "feature",
                preview = true,
            )
        assertThat(cloudflare.deploy(cfConfig, dir, "cf-token")).isInstanceOf(DeployOutcome.Success::class.java)
        assertThat(calls.last().first)
            .containsExactly(
                "npx",
                "wrangler",
                "pages",
                "deploy",
                dir.absolutePath,
                "--project-name",
                "my-project",
                "--branch",
                "preview/feature",
            )
        assertThat(calls.last().second).containsEntry("CLOUDFLARE_API_TOKEN", "cf-token")

        val s3 = S3DeployClient(runner)
        val s3Config = DeployTargetConfig(type = DeployTargetType.S3, targetId = "bucket", prefix = "slides")
        assertThat(s3.deploy(s3Config, dir, "aws-secret")).isInstanceOf(DeployOutcome.Success::class.java)
        assertThat(calls.last().first).containsExactly("aws", "s3", "sync", dir.absolutePath, "s3://bucket/slides", "--delete")

        exit = 2
        output = "error using aws-secret"
        val failure = s3.deploy(s3Config, dir, "aws-secret") as DeployOutcome.Failure
        assertThat(failure.message).contains("S3 deploy failed").doesNotContain("aws-secret")
    }
}
