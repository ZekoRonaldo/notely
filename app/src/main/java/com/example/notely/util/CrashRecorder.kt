package com.example.notely.util

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.notely.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps the last crash on disk. An uncaught exception would otherwise only reach logcat, which is
 * gone the moment the process dies, so a crash on his phone left nothing to read. This writes the
 * stack trace with the build number to a file in the app's own files directory before the process
 * ends, and Settings shows it so it can be copied out.
 */
object CrashRecorder {

    private const val FILE_NAME = "last_crash.txt"

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(app, thread, error) }
            // Hand the crash on so Android still reports and restarts as it normally would.
            previous?.uncaughtException(thread, error)
        }
    }

    private fun write(app: Context, thread: Thread, error: Throwable) {
        val whenText = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val text = buildString {
            append("Notely ").append(BuildConfig.VERSION_NAME)
                .append(" (build ").append(BuildConfig.VERSION_CODE).append(")\n")
            append("Android ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
            append("Time: ").append(whenText).append('\n')
            append("Thread: ").append(thread.name).append("\n\n")
            append(Log.getStackTraceString(error))
        }
        File(app.filesDir, FILE_NAME).writeText(text)
    }

    /** The last crash's text, or null when nothing has crashed since the app was installed. */
    fun last(context: Context): String? =
        File(context.applicationContext.filesDir, FILE_NAME).takeIf { it.exists() }?.readText()

    fun clear(context: Context) {
        File(context.applicationContext.filesDir, FILE_NAME).delete()
    }

    /** The first line of the last crash, for the Settings row. */
    fun summary(context: Context): String? {
        val text = last(context) ?: return null
        val build = text.lineSequence().firstOrNull { it.startsWith("Notely ") } ?: ""
        val where = text.lineSequence().firstOrNull { it.startsWith("Time: ") } ?: ""
        val cause = text.lineSequence().dropWhile { !it.startsWith("Time: ") }.drop(2)
            .firstOrNull { it.isNotBlank() } ?: ""
        return listOf(build, where.removePrefix("Time: "), cause.trim())
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }
}
