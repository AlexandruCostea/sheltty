package io.github.alexandrucostea.sheltty.platform

import android.content.Context
import android.net.Uri
import io.github.alexandrucostea.sheltty.data.config.DocumentSource
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidDocumentSource(context: Context) : DocumentSource {
    private val resolver = context.applicationContext.contentResolver

    override suspend fun readDocument(uri: String): String = withContext(Dispatchers.IO) {
        openOrThrowIOException("could not open document") {
            resolver.openInputStream(Uri.parse(uri))
        }
            .bufferedReader()
            .use { it.readText() }
    }

    override suspend fun writeDocument(uri: String, text: String) = withContext(Dispatchers.IO) {
        val parsed = Uri.parse(uri)
        openOrThrowIOException("could not write document") {
            resolver.openOutputStream(parsed, "wt") ?: resolver.openOutputStream(parsed, "w")
        }.bufferedWriter().use { it.write(text) }
    }

    private inline fun <T : Any> openOrThrowIOException(failure: String, stream: () -> T?): T =
        try {
            stream()
        } catch (exception: SecurityException) {
            throw IOException(exception.message ?: "permission denied", exception)
        } catch (exception: IllegalArgumentException) {
            throw IOException(exception.message ?: failure, exception)
        } ?: throw IOException(failure)
}
