package com.example.notely.sync.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.notely.sync.SyncEngine
import com.example.notely.sync.SyncFailure
import com.example.notely.sync.SyncOutcome
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * The background half of sync. It never shows UI: it either does the work or reports what would need
 * the user, and the foreground reads the outcome from the sync state.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val engine: SyncEngine
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = try {
        run()
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Throwable) {
        // A worker runs off the main thread; anything that escapes here is a process kill. The next
        // run tries again, and the outcome is kept for the next time he opens Settings.
        Result.failure()
    }

    private suspend fun run(): Result = when (val outcome = engine.sync()) {
        is SyncOutcome.Success, is SyncOutcome.PartlyDone -> Result.success()
        SyncOutcome.NotConfigured -> Result.success()
        is SyncOutcome.Failed -> when (outcome.failure) {
            // Nothing a retry can fix; the app has to ask the user.
            SyncFailure.NeedsSignIn, SyncFailure.NotConfigured, SyncFailure.AccountChanged -> Result.success()
            SyncFailure.Offline -> Result.retry()
            is SyncFailure.RateLimited -> Result.retry()
            is SyncFailure.ServerError -> if (outcome.failure.status in 500..599) Result.retry() else Result.failure()
            is SyncFailure.Partial -> Result.success()
            is SyncFailure.CorruptFile -> Result.success()
        }
    }
}
