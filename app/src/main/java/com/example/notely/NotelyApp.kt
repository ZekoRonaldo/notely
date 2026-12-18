package com.example.notely

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * WorkManager is initialised on demand so its workers can be built by Hilt: the default initializer is
 * removed in the manifest and this class supplies the factory instead. The periodic sync is the only
 * background work the app has.
 */
@HiltAndroidApp
class NotelyApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
