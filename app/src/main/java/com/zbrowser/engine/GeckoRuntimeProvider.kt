package com.zbrowser.engine

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeckoRuntimeProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val runtime: GeckoRuntime by lazy {
        GeckoRuntime.create(
            context,
            GeckoRuntimeSettings.Builder()
                .consoleOutput(false)
                .configFilePath(writeConfig())
                .build(),
        )
    }

    private fun writeConfig(): String {
        val file = File(context.filesDir, "gecko-config.yaml")
        if (!file.exists() || file.readText() != CONFIG) file.writeText(CONFIG)
        return file.path
    }

    private companion object {
        const val CONFIG = """prefs:
  browser.sessionhistory.max_total_viewers: 0
  browser.cache.memory.capacity: 16384
"""
    }
}
