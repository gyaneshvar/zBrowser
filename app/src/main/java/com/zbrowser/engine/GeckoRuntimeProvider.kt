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
                .preferredColorScheme(GeckoRuntimeSettings.COLOR_SCHEME_LIGHT)
                .fissionEnabled(false)
                .extensionsProcessEnabled(true)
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
  dom.ipc.processCount: 1
  dom.ipc.keepProcessesAlive.web: 0
  dom.ipc.processPrelaunch.enabled: false
  image.mem.surfacecache.max_size_kb: 32768
  javascript.options.mem.nursery.max_kb: 16384
  gfx.webrender.software: true
"""
    }
}
