package io.github.alexandrucostea.sheltty.platform

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun requireSafeFileName(name: String, error: String) {
    if (name.isBlank() || '/' in name || '\\' in name || name == "." || name == "..") {
        throw IOException(error)
    }
}

internal suspend fun File.readTextIfPresent(): String? = withContext(Dispatchers.IO) {
    if (isFile) readText() else null
}

class AtomicFileWriter {
    // Synced before the rename, so a crash leaves the old or the new text.
    suspend fun write(target: File, text: String) = withContext(Dispatchers.IO) {
        val directory = requireNotNull(target.parentFile)
        directory.mkdirs()
        val temporary = File.createTempFile("${target.name}.", ".tmp", directory)
        try {
            FileOutputStream(temporary).use { out ->
                out.write(text.toByteArray())
                out.flush()
                out.fd.sync()
            }
            try {
                Files.move(
                    temporary.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (exception: IOException) {
            temporary.delete()
            throw exception
        }
        Unit
    }
}
