package io.github.alexandrucostea.sheltty.platform

import android.content.Context
import io.github.alexandrucostea.sheltty.data.lists.ListFileSource
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidListFileSource(context: Context, private val writer: AtomicFileWriter) :
    ListFileSource {
    private val listsDirectory = File(context.applicationContext.filesDir, "lists")

    override suspend fun readListIfPresent(key: String): String? = listFile(key).readTextIfPresent()

    override suspend fun writeList(key: String, text: String) = writer.write(listFile(key), text)

    override suspend fun deleteList(key: String) {
        withContext(Dispatchers.IO) {
            listFile(key).delete()
        }
    }

    override suspend fun listKeys(): Set<String> = withContext(Dispatchers.IO) {
        listsDirectory.listFiles()
            ?.filter { it.isFile && it.extension == LIST_EXT }
            ?.map { it.nameWithoutExtension }
            ?.toSet()
            .orEmpty()
    }

    private fun listFile(key: String): File {
        requireSafeFileName(key, "invalid list key")
        return File(listsDirectory, "$key.$LIST_EXT")
    }

    private companion object {
        const val LIST_EXT = "txt"
    }
}
