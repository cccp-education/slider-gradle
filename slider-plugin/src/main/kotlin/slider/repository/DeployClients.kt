package slider.repository

import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

public interface DeployClient {
    public fun deploy(
        config: DeployTargetConfig,
        payloadDir: File,
        token: String,
    ): DeployOutcome
}

public data class CommandResult(
    val exitCode: Int,
    val output: String,
)

public fun interface CommandRunner {
    public fun run(
        command: List<String>,
        env: Map<String, String>,
    ): CommandResult
}

public class ProcessCommandRunner : CommandRunner {
    override fun run(
        command: List<String>,
        env: Map<String, String>,
    ): CommandResult {
        val process =
            ProcessBuilder(command)
                .redirectErrorStream(true)
                .apply { environment().putAll(env) }
                .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exit = process.waitFor()
        return CommandResult(exit, output.trim())
    }
}

public class NetlifyDeployClient(
    private val baseUrl: String = "https://api.netlify.com/api/v1",
    private val http: HttpClient = HttpClient.newHttpClient(),
) : DeployClient {
    private val urlField = Regex("\"(?:deploy_ssl_url|ssl_url|url)\"\\s*:\\s*\"([^\"]+)\"")

    override fun deploy(
        config: DeployTargetConfig,
        payloadDir: File,
        token: String,
    ): DeployOutcome {
        DeployGuard.validateTargetId(config.type, config.targetId)
        val zip = DeployArchive.zip(payloadDir)
        val effectiveBase = config.baseUrl.ifBlank { baseUrl }
        val url = "${effectiveBase.trimEnd('/')}/sites/${config.targetId}/deploys"
        val request =
            HttpRequest
                .newBuilder(URI.create(url))
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/zip")
                .POST(HttpRequest.BodyPublishers.ofByteArray(zip))
                .build()
        return try {
            val response = http.send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() !in 200..299) {
                val detail =
                    response
                        .body()
                        .replace(Regex("\\s+"), " ")
                        .trim()
                        .take(200)
                DeployOutcome.Failure(
                    DeployGuard.redact(
                        "Netlify deploy failed (HTTP ${response.statusCode()})" + if (detail.isBlank()) "" else ": $detail",
                        listOf(token),
                    ),
                )
            } else {
                val deployUrl =
                    urlField
                        .find(response.body())
                        ?.groupValues
                        ?.get(1)
                        .orEmpty()
                DeployOutcome.Success(deployUrl, "Netlify deploy accepted")
            }
        } catch (e: Exception) {
            DeployOutcome.Failure(DeployGuard.redact("Netlify deploy error: ${e.message}", listOf(token)))
        }
    }
}

public class CloudflarePagesDeployClient(
    private val runner: CommandRunner = ProcessCommandRunner(),
    private val npx: String = "npx",
) : DeployClient {
    override fun deploy(
        config: DeployTargetConfig,
        payloadDir: File,
        token: String,
    ): DeployOutcome {
        DeployGuard.validateTargetId(config.type, config.targetId)
        val branch = DeployPlanner.resolveBranch(config)
        val command =
            listOf(
                npx,
                "wrangler",
                "pages",
                "deploy",
                payloadDir.absolutePath,
                "--project-name",
                config.targetId,
                "--branch",
                branch,
            )
        val result = runner.run(command, mapOf("CLOUDFLARE_API_TOKEN" to token))
        return if (result.exitCode == 0) {
            DeployOutcome.Success("", DeployGuard.redact(result.output, listOf(token)))
        } else {
            DeployOutcome.Failure(
                DeployGuard.redact("Cloudflare Pages deploy failed (exit ${result.exitCode}): ${result.output}", listOf(token)),
            )
        }
    }
}

public class S3DeployClient(
    private val runner: CommandRunner = ProcessCommandRunner(),
    private val aws: String = "aws",
) : DeployClient {
    override fun deploy(
        config: DeployTargetConfig,
        payloadDir: File,
        token: String,
    ): DeployOutcome {
        DeployGuard.validateTargetId(config.type, config.targetId)
        val prefix = config.prefix.trim('/')
        val destination = "s3://${config.targetId}" + if (prefix.isBlank()) "" else "/$prefix"
        val command =
            listOf(
                aws,
                "s3",
                "sync",
                payloadDir.absolutePath,
                destination,
                "--delete",
            )
        val result = runner.run(command, mapOf("AWS_SECRET_ACCESS_KEY" to token))
        return if (result.exitCode == 0) {
            DeployOutcome.Success(destination, DeployGuard.redact(result.output, listOf(token)))
        } else {
            DeployOutcome.Failure(
                DeployGuard.redact("S3 deploy failed (exit ${result.exitCode}): ${result.output}", listOf(token)),
            )
        }
    }
}

public class DeployDispatcher(
    private val clients: Map<DeployTargetType, DeployClient> =
        mapOf(
            DeployTargetType.NETLIFY to NetlifyDeployClient(),
            DeployTargetType.CLOUDFLARE to CloudflarePagesDeployClient(),
            DeployTargetType.S3 to S3DeployClient(),
        ),
) {
    public fun dispatch(
        config: DeployTargetConfig,
        payloadDir: File,
        token: String,
    ): DeployOutcome {
        // Guard configuration even on dry-run: a preview is meant to validate
        // the target settings before any real deployment attempt.
        DeployGuard.validateTargetId(config.type, config.targetId)
        if (config.dryRun) {
            val branch = DeployPlanner.resolveBranch(config)
            return DeployOutcome.Success("", "dry-run target=${config.type.id} branch=$branch")
        }
        val client =
            clients[config.type]
                ?: return DeployOutcome.Failure("No deploy client configured for target '${config.type.id}'")
        return client.deploy(config, payloadDir, token)
    }
}
