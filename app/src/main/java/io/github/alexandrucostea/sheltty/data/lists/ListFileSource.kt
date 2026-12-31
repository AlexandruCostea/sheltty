package io.github.alexandrucostea.sheltty.data.lists

import java.io.IOException

interface ListFileSource {
    @Throws(IOException::class)
    suspend fun readListIfPresent(key: String): String?

    @Throws(IOException::class)
    suspend fun writeList(key: String, text: String)

    @Throws(IOException::class)
    suspend fun deleteList(key: String)

    @Throws(IOException::class)
    suspend fun listKeys(): Set<String>
}
