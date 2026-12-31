package io.github.alexandrucostea.sheltty.state.widgets

const val NO_SELECTION = -1

fun selectionAfterToggle(selected: Int, index: Int): Int =
    if (selected == index) NO_SELECTION else index

fun selectionAfterMove(selected: Int, from: Int, to: Int): Int = when (selected) {
    from -> to
    to -> from
    else -> selected
}

fun selectionAfterRemove(selected: Int, removed: Int): Int = when {
    selected == removed -> NO_SELECTION
    selected > removed -> selected - 1
    else -> selected
}
