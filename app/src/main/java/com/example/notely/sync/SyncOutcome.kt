package com.example.notely.sync

/** What one sync run did, in the terms the UI shows and the worker acts on. */
sealed class SyncOutcome {
    data class Success(
        val pushed: Int,
        val pulled: Int,
        val deleted: Int,
        val conflicts: Int,
        val finishedAt: Long
    ) : SyncOutcome()

    data object NotConfigured : SyncOutcome()

    data class Failed(val failure: SyncFailure) : SyncOutcome()

    /** Some notes moved and some did not; the failures stay dirty and go again next run. */
    data class PartlyDone(
        val pushed: Int,
        val pulled: Int,
        val failed: Int,
        val failure: SyncFailure,
        val finishedAt: Long
    ) : SyncOutcome()
}
