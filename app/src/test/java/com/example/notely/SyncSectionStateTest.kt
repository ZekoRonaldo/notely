package com.example.notely

import com.example.notely.ui.screens.SyncSectionState
import com.example.notely.ui.screens.syncSectionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The defect he found on his phone: the app said "sign in" and gave him no control to do it. Every
 * state has to offer the way out of itself.
 */
class SyncSectionStateTest {

    private fun state(
        configured: Boolean = true,
        signedIn: Boolean = true,
        needsSignIn: Boolean = false,
        email: String? = "zeko@example.com",
        lastSyncAt: Long = 0L
    ) = syncSectionState(
        configured = configured,
        signedIn = signedIn,
        needsSignIn = needsSignIn,
        email = email,
        lastSyncAt = lastSyncAt,
        running = false,
        notConfiguredMessage = "not configured",
        needsSignInMessage = "sign in again"
    )

    @Test
    fun aDeadTokenOffersSignInAndNeverClaimsHeIsSignedIn() {
        val section = state(signedIn = false, needsSignIn = true)
        assertEquals(SyncSectionState.Primary.SIGN_IN, section.primary)
        assertEquals("Last account: zeko@example.com", section.accountLabel)
        assertFalse("no Sync now while the token is dead", section.showSyncNow)
        assertTrue("he can still sign out to clear the dead account", section.showSignOut)
    }

    @Test
    fun signedInShowsTheAccountAndSyncNow() {
        val section = state()
        assertEquals(SyncSectionState.Primary.SYNC_NOW, section.primary)
        assertEquals("Signed in as zeko@example.com", section.accountLabel)
        assertTrue(section.showSyncNow)
    }

    @Test
    fun signedOutWithARememberedAccountStillOffersSignIn() {
        val section = state(signedIn = false, email = "zeko@example.com")
        assertEquals(SyncSectionState.Primary.SIGN_IN, section.primary)
        assertEquals("Last account: zeko@example.com", section.accountLabel)
        assertFalse(section.showSignOut)
    }

    @Test
    fun signedOutWithNoAccountOffersSignInAndNothingElse() {
        val section = state(signedIn = false, email = null)
        assertEquals(SyncSectionState.Primary.SIGN_IN, section.primary)
        assertNull(section.accountLabel)
        assertFalse(section.showSignOut)
    }

    @Test
    fun anUnconfiguredBuildShowsNoControls() {
        val section = state(configured = false, signedIn = false, email = null)
        assertEquals(SyncSectionState.Primary.NONE, section.primary)
        assertNull(section.accountLabel)
    }
}
