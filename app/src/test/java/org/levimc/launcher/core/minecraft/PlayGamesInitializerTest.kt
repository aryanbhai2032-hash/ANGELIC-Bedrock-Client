package org.levimc.launcher.core.minecraft

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class PlayGamesInitializerTest {

    @Before
    fun setUp() {
        PlayGamesInitializer.resetForTests()
    }

    @Test
    fun initializesOnlyOnceOnSuccess() {
        val calls = AtomicInteger(0)

        assertTrue(PlayGamesInitializer.runOnce(target = "app", initializer = { calls.incrementAndGet() }))
        assertTrue(PlayGamesInitializer.runOnce(target = "app", initializer = { calls.incrementAndGet() }))

        assertEquals(1, calls.get())
        assertTrue(PlayGamesInitializer.isInitialized())
        assertNull(PlayGamesInitializer.lastErrorMessage())
    }

    @Test
    fun capturesInitializationFailureWithoutThrowingAndAllowsRetry() {
        var reportedError: Throwable? = null
        val attempts = AtomicInteger(0)

        val firstResult = PlayGamesInitializer.runOnce(
            target = "app",
            initializer = {
                attempts.incrementAndGet()
                throw IllegalStateException("Play Services unavailable")
            },
            onError = { _, err -> reportedError = err },
        )

        assertFalse(firstResult)
        assertFalse(PlayGamesInitializer.isInitialized())
        assertEquals("Play Services unavailable", PlayGamesInitializer.lastErrorMessage())
        assertTrue(reportedError is IllegalStateException)

        val retryResult = PlayGamesInitializer.runOnce(
            target = "app",
            initializer = { attempts.incrementAndGet() },
        )

        assertTrue(retryResult)
        assertTrue(PlayGamesInitializer.isInitialized())
        assertNull(PlayGamesInitializer.lastErrorMessage())
        assertEquals(2, attempts.get())
    }
}
