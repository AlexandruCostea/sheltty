package io.github.alexandrucostea.sheltty.ui.crab

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.CrabMood
import io.github.alexandrucostea.sheltty.core.CrabState

@Composable
fun crabContentDescription(shell: String, crab: CrabState): String {
    val shellText = shellLabel(shell)
    val moodText = moodLabel(crab.mood)
    return if (crab.barnacles) {
        stringResource(R.string.crab_description_barnacles, shellText, moodText)
    } else {
        stringResource(R.string.crab_description, shellText, moodText)
    }
}

@Composable
fun shellLabel(shell: String): String = when (shell) {
    "whelk" -> stringResource(R.string.shell_whelk)
    "acorn" -> stringResource(R.string.shell_acorn)
    "conch" -> stringResource(R.string.shell_conch)
    "cup" -> stringResource(R.string.shell_cup)
    "bottlecap" -> stringResource(R.string.shell_bottlecap)
    "pinecone" -> stringResource(R.string.shell_pinecone)
    else -> shell
}

@Composable
fun moodLabel(mood: CrabMood): String = when (mood) {
    CrabMood.ASLEEP -> stringResource(R.string.mood_asleep)
    CrabMood.HIDING -> stringResource(R.string.mood_hiding)
    CrabMood.HOT -> stringResource(R.string.mood_hot)
    CrabMood.TIRED -> stringResource(R.string.mood_tired)
    CrabMood.EATING -> stringResource(R.string.mood_eating)
    CrabMood.IDLE -> stringResource(R.string.mood_idle)
}

@Composable
fun moodTriggerLabel(mood: CrabMood): String = when (mood) {
    CrabMood.ASLEEP -> stringResource(R.string.mood_asleep_trigger)
    CrabMood.HIDING -> stringResource(R.string.mood_hiding_trigger)
    CrabMood.HOT -> stringResource(R.string.mood_hot_trigger)
    CrabMood.TIRED -> stringResource(R.string.mood_tired_trigger)
    CrabMood.EATING -> stringResource(R.string.mood_eating_trigger)
    CrabMood.IDLE -> stringResource(R.string.mood_idle_trigger)
}
