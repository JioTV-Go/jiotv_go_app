package com.skylake.skytv.jgorunner

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.skylake.skytv.jgorunner.ui.screens.getSharedOkHttpClient

class JTVApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        setupUncaughtExceptionHandler()
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient(getSharedOkHttpClient(this))
            .build()
    }

    private fun setupUncaughtExceptionHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                Log.e("JTVApplication", "Uncaught exception intercepted in thread ${thread.name}: ${throwable.message}", throwable)
                com.skylake.skytv.jgorunner.utils.LogCollector.logError("Uncaught exception intercepted: ${throwable.message}", throwable)
            } catch (_: Exception) {
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
