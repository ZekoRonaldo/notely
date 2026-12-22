package com.example.notely

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.notely.util.CrashRecorder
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

    override fun onCreate() {
        super.onCreate()
        // Before anything else can throw: a crash on this phone has to leave a trace behind.
        CrashRecorder.install(this)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
