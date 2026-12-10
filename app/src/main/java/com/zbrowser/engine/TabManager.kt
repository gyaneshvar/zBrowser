package com.zbrowser.engine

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
import org.mozilla.geckoview.StorageController.ClearFlags
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

const val HOME_URL = "about:blank"
const val MAX_TABS = 4

data class TabState(
    val id: Int,
    val session: GeckoSession,
    val url: String = HOME_URL,
    val title: String = "",
    val progress: Int = 0,
    val loading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
) {
    val isHome: Boolean get() = url == HOME_URL
}

@Singleton
class TabManager @Inject constructor(
    private val provider: GeckoRuntimeProvider,
    private val adBlock: AdBlock,
    private val settings: SettingsRepository,
) {

    private val runtime get() = provider.runtime
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var nextId = 1

    private val _tabs = MutableStateFlow<List<TabState>>(emptyList())
    val tabs: StateFlow<List<TabState>> = _tabs

    private val _currentTabId = MutableStateFlow(0)
    val currentTabId: StateFlow<Int> = _currentTabId

    private val _fullscreen = MutableStateFlow(false)
    val fullscreen: StateFlow<Boolean> = _fullscreen

    private val pending = mutableMapOf<Int, String>()
    private val unopened = mutableSetOf<Int>()
    private val started = CompletableDeferred<Unit>()
    private var launched = false

    private val current: TabState? get() = _tabs.value.firstOrNull { it.id == _currentTabId.value }

    fun start() {
        if (launched) return
        launched = true
        adBlock.start()
        scope.launch {
            adBlock.ready.await()
            try {
                val urls = settings.openTabs.first().take(MAX_TABS)
                val index = settings.currentTabIndex.first()
                urls.forEach { restoreTab(it) }
                if (_tabs.value.isEmpty()) {
                    openTab()
                } else {
                    val tab = _tabs.value.getOrNull(index) ?: _tabs.value.last()
                    _currentTabId.value = tab.id
                    openLazy(tab.id)
                    setActive(tab.id, true)
                    persist()
                }
            } finally {
                started.complete(Unit)
            }
        }
    }

    fun newTab(url: String = HOME_URL): Boolean = started.isCompleted && openTab(url)

    private fun openTab(url: String = HOME_URL): Boolean {
        if (_tabs.value.size >= MAX_TABS) return false
        val session = GeckoSession()
        addTab(session, url)
        session.open(runtime)
        if (url != HOME_URL) session.loadUri(url)
        return true
    }

    private fun restoreTab(url: String) {
        val session = GeckoSession()
        val id = nextId++
        attach(session, id)
        if (url != HOME_URL) {
            pending[id] = url
            unopened += id
        }
        _tabs.value += TabState(id = id, session = session, url = url)
        if (url == HOME_URL) session.open(runtime)
    }

    private fun openLazy(id: Int) {
        if (!unopened.remove(id)) return
        val tab = _tabs.value.firstOrNull { it.id == id } ?: return
        tab.session.open(runtime)
        tab.session.loadUri(tab.url)
    }

    fun closeTab(id: Int) {
        val tab = _tabs.value.firstOrNull { it.id == id } ?: return
        val index = _tabs.value.indexOf(tab)
        val remaining = _tabs.value - tab
        _tabs.value = remaining
        if (_currentTabId.value == id) {
            _fullscreen.value = false
            if (remaining.isNotEmpty()) {
                _currentTabId.value = remaining[minOf(index, remaining.size - 1)].id
                openLazy(_currentTabId.value)
                setActive(_currentTabId.value, true)
            }
        }
        pending.remove(id)
        unopened.remove(id)
        tab.session.close()
        if (remaining.isEmpty()) openTab()
        persist()
    }

    fun selectTab(id: Int) {
        if (id == _currentTabId.value || _tabs.value.none { it.id == id }) return
        if (_fullscreen.value) current?.session?.exitFullScreen()
        _fullscreen.value = false
        setActive(_currentTabId.value, false)
        _currentTabId.value = id
        openLazy(id)
        setActive(id, true)
        persist()
    }

    fun load(input: String) {
        val text = input.trim()
        if (text.isEmpty()) return
        scope.launch {
            started.await()
            val session = current?.session ?: return@launch
            val target = when {
                SCHEME.containsMatchIn(text) -> text
                text.contains('.') && !text.contains(' ') -> "https://$text"
                else -> settings.searchEngine.first().replace("%s", URLEncoder.encode(text, "UTF-8"))
            }
            session.loadUri(target)
        }
    }

    fun goBack() = current?.session?.goBack()

    fun goForward() = current?.session?.goForward()

    fun reload() = current?.session?.reload()

    fun stop() = current?.session?.stop()

    fun exitFullscreen() = current?.session?.exitFullScreen()

    fun clearBrowsingData(onDone: (Boolean) -> Unit) {
        runtime.storageController.clearData(CLEAR_FLAGS).accept({ onDone(true) }, { onDone(false) })
    }

    private fun addTab(session: GeckoSession, url: String) {
        val id = nextId++
        attach(session, id)
        if (url != HOME_URL) pending[id] = url
        _tabs.value += TabState(id = id, session = session, url = url)
        setActive(_currentTabId.value, false)
        _currentTabId.value = id
        setActive(id, true)
        persist()
    }

    private fun attach(session: GeckoSession, id: Int) {
        val listener = TabListener(id)
        session.navigationDelegate = listener
        session.progressDelegate = listener
        session.contentDelegate = listener
    }

    private fun setActive(id: Int, active: Boolean) {
        val tab = _tabs.value.firstOrNull { it.id == id } ?: return
        if (id in unopened) return
        runtime.webExtensionController.setTabActive(tab.session, active)
    }

    private fun recover(id: Int) {
        val tab = _tabs.value.firstOrNull { it.id == id } ?: return
        val session = GeckoSession()
        attach(session, id)
        session.open(runtime)
        if (!tab.isHome) {
            pending[id] = tab.url
            session.loadUri(tab.url)
        }
        update(id) { it.copy(session = session, loading = false, progress = 0, canGoBack = false, canGoForward = false) }
        if (id == _currentTabId.value) setActive(id, true)
    }

    private fun update(id: Int, change: (TabState) -> TabState) {
        _tabs.value = _tabs.value.map { if (it.id == id) change(it) else it }
    }

    private fun persist() {
        val urls = _tabs.value.map { it.url }
        val index = _tabs.value.indexOfFirst { it.id == _currentTabId.value }.coerceAtLeast(0)
        scope.launch { settings.setOpenTabs(urls, index) }
    }

    private inner class TabListener(private val id: Int) :
        GeckoSession.NavigationDelegate,
        GeckoSession.ProgressDelegate,
        GeckoSession.ContentDelegate {

        override fun onLocationChange(
            session: GeckoSession,
            url: String?,
            perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
            hasUserGesture: Boolean,
        ) {
            if (url == null) return
            if (url == HOME_URL && pending.containsKey(id)) return
            pending.remove(id)
            update(id) { it.copy(url = url) }
            persist()
        }

        override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
            update(id) { it.copy(canGoBack = canGoBack) }
        }

        override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
            update(id) { it.copy(canGoForward = canGoForward) }
        }

        override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
            if (_tabs.value.size >= MAX_TABS) {
                current?.session?.loadUri(uri)
                return null
            }
            val created = GeckoSession()
            addTab(created, uri)
            return GeckoResult.fromValue(created)
        }

        override fun onPageStart(session: GeckoSession, url: String) {
            update(id) { it.copy(loading = true, progress = 0) }
        }

        override fun onPageStop(session: GeckoSession, success: Boolean) {
            update(id) { it.copy(loading = false, progress = 100) }
        }

        override fun onProgressChange(session: GeckoSession, progress: Int) {
            update(id) { it.copy(progress = progress) }
        }

        override fun onTitleChange(session: GeckoSession, title: String?) {
            update(id) { it.copy(title = title.orEmpty()) }
        }

        override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
            if (id == _currentTabId.value) _fullscreen.value = fullScreen
        }

        override fun onCloseRequest(session: GeckoSession) {
            closeTab(id)
        }

        override fun onCrash(session: GeckoSession) {
            recover(id)
        }

        override fun onKill(session: GeckoSession) {
            recover(id)
        }
    }

    private companion object {
        const val CLEAR_FLAGS = ClearFlags.COOKIES or ClearFlags.DOM_STORAGES or ClearFlags.ALL_CACHES or ClearFlags.AUTH_SESSIONS
        val SCHEME = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*://|about:)")
    }
}
