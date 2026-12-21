package com.example.notely

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Drive sign-in only exists if the build carries the OAuth Web client ID. 0.12 shipped without
 * it, because the id lived in a gitignored file that CI never saw, so the app told him sync was not
 * set up. This fails the build if it ever goes missing again.
 */
class SyncClientIdTest {

    @Test
    fun theBuildCarriesTheWebClientId() {
        assertTrue(
            "WEB_CLIENT_ID is empty: sync would ship switched off",
            BuildConfig.WEB_CLIENT_ID.isNotBlank()
        )
        assertTrue(
            "the client id is not a Google OAuth web client id",
            BuildConfig.WEB_CLIENT_ID.endsWith(".apps.googleusercontent.com")
        )
    }
}
