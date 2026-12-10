package com.zbrowser.engine

import android.util.Log
import com.zbrowser.data.prefs.SettingsRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdBlock @Inject constructor(
    private val provider: GeckoRuntimeProvider,
    private val settings: SettingsRepository,
) {

    private val runtime get() = provider.runtime
    private val controller get() = runtime.webExtensionController
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var action: WebExtension.Action? = null
    private var applying = false
    private var wanted: Boolean? = null

    private val _extension = MutableStateFlow<WebExtension?>(null)
    val extension: StateFlow<WebExtension?> = _extension

    private val _popup = MutableStateFlow<GeckoSession?>(null)
    val popup: StateFlow<GeckoSession?> = _popup

    val ready = CompletableDeferred<Unit>()

    private val actionDelegate = object : WebExtension.ActionDelegate {
        override fun onBrowserAction(
            extension: WebExtension,
            session: GeckoSession?,
            action: WebExtension.Action,
        ) {
            if (session == null) this@AdBlock.action = action
        }

        override fun onOpenPopup(extension: WebExtension, action: WebExtension.Action): GeckoResult<GeckoSession>? =
            createPopup()

        override fun onTogglePopup(extension: WebExtension, action: WebExtension.Action): GeckoResult<GeckoSession>? =
            createPopup()
    }

    fun start() {
        controller.ensureBuiltIn(EXTENSION_URI, EXTENSION_ID).accept(
            { extension ->
                if (extension == null) {
                    ready.complete(Unit)
                } else {
                    extension.setActionDelegate(actionDelegate)
                    _extension.value = extension
                    scope.launch {
                        val enabled = runCatching { settings.adblockEnabled.first() }.getOrDefault(true)
                        request(enabled)
                    }
                }
            },
            { error ->
                Log.e(TAG, "uBlock Origin install failed", error)
                ready.complete(Unit)
            },
        )
    }

    fun setEnabled(enabled: Boolean) {
        scope.launch {
            settings.setAdblockEnabled(enabled)
            request(enabled)
        }
    }

    fun openPopup() {
        action?.click()
    }

    fun closePopup() {
        val session = _popup.value ?: return
        _popup.value = null
        session.close()
    }

    private fun request(enabled: Boolean) {
        wanted = enabled
        if (!applying) applyNext()
    }

    private fun applyNext() {
        val extension = _extension.value ?: return
        val enabled = wanted ?: return
        wanted = null
        applying = true
        val result = if (enabled) {
            controller.enable(extension, WebExtensionController.EnableSource.USER)
        } else {
            controller.disable(extension, WebExtensionController.EnableSource.USER)
        }
        result.accept(
            { updated ->
                if (updated != null) {
                    updated.setActionDelegate(actionDelegate)
                    _extension.value = updated
                }
                applying = false
                ready.complete(Unit)
                applyNext()
            },
            { error ->
                Log.e(TAG, "uBlock Origin enable/disable failed", error)
                applying = false
                ready.complete(Unit)
                applyNext()
            },
        )
    }

    private fun createPopup(): GeckoResult<GeckoSession> {
        closePopup()
        val session = GeckoSession()
        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onCloseRequest(session: GeckoSession) = closePopup()
        }
        session.open(runtime)
        _popup.value = session
        return GeckoResult.fromValue(session)
    }

    private companion object {
        const val TAG = "AdBlock"
        const val EXTENSION_URI = "resource://android/assets/extensions/ublock/"
        const val EXTENSION_ID = "uBlock0@raymondhill.net"
    }
}
