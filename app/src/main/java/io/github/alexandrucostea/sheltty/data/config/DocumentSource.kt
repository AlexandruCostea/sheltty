package io.github.alexandrucostea.sheltty.data.config

interface DocumentSource {
    suspend fun readDocument(uri: String): String
    suspend fun writeDocument(uri: String, text: String)
}
