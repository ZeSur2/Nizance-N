package com.nizance

import android.app.Application
import android.util.Log
import java.io.File
import java.util.Date

/** Writes the last crash to a file so it can be read in Settings -> Diagnostics. */
class NizanceApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                File(filesDir, "crash.txt").writeText(Date().toString() + "\n" + Log.getStackTraceString(e))
            } catch (x: Exception) {
            }
            old?.uncaughtException(t, e)
        }
    }
}
