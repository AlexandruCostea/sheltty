package io.github.alexandrucostea.sheltty.data.apps

data class AppInfo(
    val id: String,
    val label: String,
    val packageName: String,
    val launchCount: Int = 0,
    val lastLaunchedMs: Long = 0
)

data class AppId(val packageName: String, val activity: String, val userSerial: Long) {
    override fun toString() = "$packageName/$activity#$userSerial"

    companion object {
        fun parse(id: String): AppId? = parseId(id, ::AppId)
    }
}

internal fun <T> parseId(id: String, build: (String, String, Long) -> T): T? {
    val serial = id.substringAfterLast('#', "").toLongOrNull() ?: return null
    val body = id.substringBeforeLast('#')
    val packageName = body.substringBefore('/', "")
    val name = body.substringAfter('/', "")
    return if (packageName.isEmpty() || name.isEmpty()) null else build(packageName, name, serial)
}
