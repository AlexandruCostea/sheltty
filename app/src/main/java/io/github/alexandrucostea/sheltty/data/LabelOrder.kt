package io.github.alexandrucostea.sheltty.data

fun <T> byLabel(label: (T) -> String): Comparator<T> = compareBy { label(it).lowercase() }

fun <T> Comparator<T>.thenByLabel(label: (T) -> String): Comparator<T> =
    thenBy { label(it).lowercase() }
