package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.lists.ListFileSource
import java.io.IOException

class FakeListFileSource : ListFileSource {
    val files = mutableMapOf<String, String>()
    val deleted = mutableListOf<String>()
    var readError: String? = null
    var writeError: String? = null
    var deleteError: String? = null
    var listKeysError: String? = null

    override suspend fun readListIfPresent(key: String): String? {
        readError?.let { throw IOException(it) }
        return files[key]
    }

    override suspend fun writeList(key: String, text: String) {
        writeError?.let { throw IOException(it) }
        files[key] = text
    }

    override suspend fun deleteList(key: String) {
        deleteError?.let { throw IOException(it) }
        files.remove(key)
        deleted += key
    }

    override suspend fun listKeys(): Set<String> {
        listKeysError?.let { throw IOException(it) }
        return files.keys.toSet()
    }
}
