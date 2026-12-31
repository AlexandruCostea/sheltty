package io.github.alexandrucostea.sheltty.data.crab

import io.github.alexandrucostea.sheltty.core.CrabMood
import io.github.alexandrucostea.sheltty.core.CrabPixelKind
import io.github.alexandrucostea.sheltty.core.CrabState
import io.github.alexandrucostea.sheltty.testutil.FakeCrabLayerSource
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrabSpriteRepositoryTest {
    private fun repo(scope: TestScope, source: FakeCrabLayerSource) =
        CrabSpriteRepository(source, StandardTestDispatcher(scope.testScheduler))

    @Test
    fun buildsSpriteFromBundledLayersAndAddsBarnaclesWhenSet() = runTest {
        val source = FakeCrabLayerSource()
        val repository = repo(this, source)

        val plain = repository.loadSprite(
            "whelk",
            CrabMood.IDLE,
            barnacles = false
        ) as CrabSpriteResult.Success
        assertEquals(18u, plain.sprite.width)
        assertEquals(13u, plain.sprite.height)
        assertTrue(CrabPixelKind.SHELL in plain.sprite.pixels)
        assertTrue(CrabPixelKind.CRAB in plain.sprite.pixels)
        assertFalse(CrabPixelKind.BARNACLES in plain.sprite.pixels)
        assertEquals(listOf("crab/shell-whelk.txt", "crab/mood-idle.txt"), source.reads)

        val crusty = repository.loadSprite(
            "whelk",
            CrabMood.IDLE,
            barnacles = true
        ) as CrabSpriteResult.Success
        assertTrue(CrabPixelKind.BARNACLES in crusty.sprite.pixels)
        assertEquals(
            listOf(
                "crab/shell-whelk.txt",
                "crab/mood-idle.txt",
                "crab/shell-whelk.txt",
                "crab/mood-idle.txt",
                "crab/barnacles.txt"
            ),
            source.reads
        )
    }

    @Test
    fun cachesSpritesPerShellMoodAndBarnacles() = runTest {
        val source = FakeCrabLayerSource()
        val repository = repo(this, source)

        val first = repository.loadSprite("acorn", CrabMood.EATING, barnacles = false)
        val cached = repository.loadSprite("acorn", CrabMood.EATING, barnacles = false)
        assertEquals(first, cached)
        assertEquals(2, source.reads.size)

        repository.loadSprite("acorn", CrabMood.HOT, barnacles = false)
        assertEquals(4, source.reads.size)
    }

    @Test
    fun returnsFailureWhenLayerIsMissingOrInvalid() = runTest {
        val missing = FakeCrabLayerSource(missing = setOf("crab/shell-whelk.txt"))
        val ioFailure = repo(this, missing).loadSprite("whelk", CrabMood.IDLE, barnacles = false)
        assertTrue(ioFailure is CrabSpriteResult.Failure)
        assertTrue((ioFailure as CrabSpriteResult.Failure).reason.contains("whelk"))

        val corrupt = FakeCrabLayerSource(overrides = mapOf("crab/mood-idle.txt" to "???\n"))
        val parseFailure = repo(this, corrupt).loadSprite("whelk", CrabMood.IDLE, barnacles = false)
        assertTrue(parseFailure is CrabSpriteResult.Failure)
        assertTrue((parseFailure as CrabSpriteResult.Failure).reason.isNotEmpty())
    }

    @Test
    fun loadAllBuildsEveryStateInOneCall() = runTest {
        val source = FakeCrabLayerSource()
        val states = listOf(
            CrabState(CrabMood.IDLE, barnacles = false),
            CrabState(CrabMood.IDLE, barnacles = true),
            CrabState(CrabMood.HOT, barnacles = false)
        )
        val catalog = repo(this, source).loadSpritesByState("whelk", states)
        assertEquals(states, catalog.keys.toList())
        assertFalse(CrabPixelKind.BARNACLES in catalog.getValue(states[0]).pixels)
        assertTrue(CrabPixelKind.BARNACLES in catalog.getValue(states[1]).pixels)
        assertEquals(
            listOf(
                "crab/shell-whelk.txt",
                "crab/mood-idle.txt",
                "crab/mood-hot.txt",
                "crab/barnacles.txt"
            ),
            source.reads
        )
    }

    @Test
    fun loadAllSkipsBarnaclesFileWhenNoStateNeedsIt() = runTest {
        val source = FakeCrabLayerSource()
        repo(
            this,
            source
        ).loadSpritesByState("whelk", listOf(CrabState(CrabMood.IDLE, barnacles = false)))
        assertFalse("crab/barnacles.txt" in source.reads)
    }

    @Test
    fun loadAllReturnsEmptyWhenALayerIsMissingOrInvalid() = runTest {
        val states = listOf(CrabState(CrabMood.IDLE, barnacles = false))
        val missing = FakeCrabLayerSource(missing = setOf("crab/shell-whelk.txt"))
        assertTrue(repo(this, missing).loadSpritesByState("whelk", states).isEmpty())
        val corrupt = FakeCrabLayerSource(overrides = mapOf("crab/mood-idle.txt" to "???\n"))
        assertTrue(repo(this, corrupt).loadSpritesByState("whelk", states).isEmpty())
    }

    @Test
    fun loadAllDropsOnlyBarnacleStatesWhenThatLayerIsMissing() = runTest {
        val source = FakeCrabLayerSource(missing = setOf("crab/barnacles.txt"))
        val plain = CrabState(CrabMood.IDLE, barnacles = false)
        val catalog = repo(this, source)
            .loadSpritesByState("whelk", listOf(plain, CrabState(CrabMood.IDLE, barnacles = true)))
        assertEquals(listOf(plain), catalog.keys.toList())
    }
}
