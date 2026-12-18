package com.example.notely.sync

import javax.inject.Inject
import javax.inject.Singleton

/** Injectable so tests can pin the clock instead of racing it. */
interface TimeSource {
    fun now(): Long
}

@Singleton
class SystemTimeSource @Inject constructor() : TimeSource {
    override fun now(): Long = System.currentTimeMillis()
}
