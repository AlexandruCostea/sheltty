package io.github.alexandrucostea.sheltty.testutil

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.alexandrucostea.sheltty.data.apps.AppsRepository
import io.github.alexandrucostea.sheltty.data.apps.HiddenApps
import io.github.alexandrucostea.sheltty.data.apps.LaunchHistory
import io.github.alexandrucostea.sheltty.state.prompt.PromptSearch
import java.time.Clock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.promptSearch(tempFolder: TemporaryFolder): PromptSearch {
    val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
        tempFolder.root.resolve("prompt.preferences_pb")
    }
    return PromptSearch(
        AppsRepository(
            FakeAppSource(emptyList()),
            LaunchHistory(store, Clock.systemUTC()),
            HiddenApps(store),
            UnconfinedTestDispatcher(testScheduler)
        )
    )
}
