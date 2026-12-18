package com.example.notely

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * WorkManager is deliberately absent until sync exists: it is only needed for the periodic
 * Drive sync, and leaving it out keeps the APK and the permission set smaller for now.
 */
@HiltAndroidApp
class NotelyApp : Application()
