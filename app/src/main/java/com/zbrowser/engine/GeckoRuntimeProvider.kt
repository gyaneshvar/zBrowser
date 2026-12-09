package com.zbrowser.engine

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeckoRuntimeProvider @Inject constructor(
    @ApplicationContext context: Context,
) {

    val runtime: GeckoRuntime = GeckoRuntime.create(
        context,
        GeckoRuntimeSettings.Builder().consoleOutput(false).build(),
    )
}
