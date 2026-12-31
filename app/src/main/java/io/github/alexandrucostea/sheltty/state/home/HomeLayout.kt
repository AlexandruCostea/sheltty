package io.github.alexandrucostea.sheltty.state.home

enum class HomeLayout(val columns: Int) {
    Phone(1),
    Medium(2),
    Desktop(3)
}

private const val MEDIUM_MIN_DP = 600
private const val DESKTOP_MIN_DP = 840

fun homeLayoutFor(widthDp: Int): HomeLayout = when {
    widthDp < MEDIUM_MIN_DP -> HomeLayout.Phone
    widthDp < DESKTOP_MIN_DP -> HomeLayout.Medium
    else -> HomeLayout.Desktop
}
