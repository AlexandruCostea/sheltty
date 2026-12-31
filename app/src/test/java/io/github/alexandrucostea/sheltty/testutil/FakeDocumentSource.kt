package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.config.DocumentSource
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred

class FakeDocumentSource(val documents: MutableMap<String, String> = mutableMapOf()) :
    DocumentSource {
    var writeError: String? = null

    val readGates = mutableMapOf<String, CompletableDeferred<Unit>>()

    override suspend fun readDocument(uri: String): String {
        readGates[uri]?.await()
        return documents[uri] ?: throw IOException("cannot read $uri")
    }

    override suspend fun writeDocument(uri: String, text: String) {
        writeError?.let { throw IOException(it) }
        documents[uri] = text
    }
}
