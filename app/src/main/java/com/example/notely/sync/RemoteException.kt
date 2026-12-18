package com.example.notely.sync

/** Thrown by a [RemoteStore] implementation, carrying the failure the UI understands. */
class RemoteException(val failure: SyncFailure) : Exception(failure.toString())
