package com.example.notely.sync

import com.example.notely.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The one piece of configuration sync needs. It comes from local.properties through Gradle into
 * BuildConfig, and while it is empty the whole feature reports itself as not configured instead of
 * failing somewhere deeper.
 */
@Singleton
open class SyncConfig @Inject constructor() {
    /** The OAuth web client id from local.properties, or "" when the build has none. */
    open val webClientId: String = BuildConfig.WEB_CLIENT_ID
    open val driveScope: String = BuildConfig.DRIVE_APP_DATA_SCOPE
    open val isConfigured: Boolean get() = webClientId.isNotBlank()
}
