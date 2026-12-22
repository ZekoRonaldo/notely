package com.example.notely.sync

/** What one sync run did, in the terms the UI shows and the worker acts on. */
sealed class SyncOutcome {
    data class Success(
        val pushed: Int,
        val pulled: Int,
        val deleted: Int,
        val conflicts: Int,
        val finishedAt: Long,
        /** Files in the app folder that could not be read as notes. The run still succeeded. */
        val skipped: Int = 0,
        /** How many files the app folder listing returned. Zero here means Drive showed us none. */
        val listed: Int = 0
    ) : SyncOutcome()

    data object NotConfigured : SyncOutcome()

    data class Failed(val failure: SyncFailure) : SyncOutcome()

    /** Some notes moved and some did not; the failures stay dirty and go again next run. */
    data class PartlyDone(
        val pushed: Int,
        val pulled: Int,
        val failed: Int,
        val failure: SyncFailure,
        val finishedAt: Long,
        val skipped: Int = 0
    ) : SyncOutcome()
}
