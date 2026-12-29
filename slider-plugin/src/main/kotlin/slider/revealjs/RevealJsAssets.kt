package slider.revealjs

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Copies the deck images into the render output directory.
 *
 * The previous copy is purged first: an image removed from the source must not
 * linger in the rendered deck, and `cleanBuild` alone no longer guarantees
 * freshness. Pure filesystem logic, independent of Gradle, so it is unit-tested
 * directly.
 */
public object RevealJsAssets {
    public const val IMAGES_DIR: String = "images"

    public fun copy(
        sourceRoot: File,
        output: File,
    ) {
        output.resolve(IMAGES_DIR).deleteRecursively()
        val images = sourceRoot.resolve(IMAGES_DIR)
        if (!images.isDirectory) return
        val root = images.toPath()
        Files.walk(root).use { paths ->
            paths
                .filter { Files.isRegularFile(it) }
                .forEach { source ->
                    val target = output.toPath().resolve(IMAGES_DIR).resolve(root.relativize(source))
                    Files.createDirectories(target.parent)
                    Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING)
                }
        }
    }
}
