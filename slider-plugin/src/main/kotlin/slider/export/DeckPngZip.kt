package slider.export

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Packages the exported PNG slides of a deck into a deterministic ZIP archive
 * (`zip/<deck>.zip`).
 */
public object DeckPngZip {
    public fun zip(
        pngDir: File,
        outputZip: File,
    ): File {
        outputZip.parentFile?.mkdirs()
        val files =
            pngDir
                .listFiles { file -> file.isFile }
                .orEmpty()
                .sortedBy { it.name }
        ZipOutputStream(outputZip.outputStream()).use { zip ->
            files.forEach { file ->
                val entry = ZipEntry(file.name).apply { time = 0L }
                zip.putNextEntry(entry)
                zip.write(file.readBytes())
                zip.closeEntry()
            }
        }
        return outputZip
    }
}
