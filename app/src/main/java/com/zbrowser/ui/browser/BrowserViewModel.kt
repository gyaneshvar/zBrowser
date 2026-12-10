package com.zbrowser.ui.browser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zbrowser.data.db.Bookmark
import com.zbrowser.data.db.BookmarkDao
import com.zbrowser.data.prefs.SettingsRepository
import com.zbrowser.engine.AdBlock
import com.zbrowser.engine.TabManager
import com.zbrowser.engine.TabState
import com.zbrowser.ui.components.hostOf
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoSession
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BrowserViewModel @Inject constructor(
    private val tabManager: TabManager,
    private val adBlock: AdBlock,
    private val bookmarkDao: BookmarkDao,
    private val settings: SettingsRepository,
) : ViewModel() {

    val toolbarHintShown: StateFlow<Boolean?> = settings.toolbarHintShown
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun markToolbarHintShown() {
        viewModelScope.launch { settings.setToolbarHintShown() }
    }

    val tabs: StateFlow<List<TabState>> = tabManager.tabs
    val fullscreen: StateFlow<Boolean> = tabManager.fullscreen
    val popup: StateFlow<GeckoSession?> = adBlock.popup

    val currentTabId: StateFlow<Int> = tabManager.currentTabId

    val currentTab: StateFlow<TabState?> = combine(tabManager.tabs, tabManager.currentTabId) { tabs, id ->
        tabs.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val bookmarked: StateFlow<Boolean> = currentTab
        .map { tab -> tab?.takeIf { !it.isHome }?.url }
        .distinctUntilChanged()
        .flatMapLatest { url -> if (url == null) flowOf(false) else bookmarkDao.existsByUrl(url) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun load(input: String) = tabManager.load(input)

    fun goBack() = tabManager.goBack()

    fun goForward() = tabManager.goForward()

    fun reload() = tabManager.reload()

    fun stop() = tabManager.stop()

    fun newTab() = tabManager.newTab()

    fun selectTab(id: Int) = tabManager.selectTab(id)

    fun closeTab(id: Int) = tabManager.closeTab(id)

    fun toggleBookmark() {
        val tab = currentTab.value?.takeIf { !it.isHome } ?: return
        viewModelScope.launch {
            if (bookmarked.value) {
                bookmarkDao.deleteByUrl(tab.url)
            } else {
                bookmarkDao.insert(
                    Bookmark(title = tab.title.ifBlank { hostOf(tab.url) }, url = tab.url, position = System.currentTimeMillis()),
                )
            }
        }
    }

    fun exitFullscreen() = tabManager.exitFullscreen()

    fun openAdBlockPopup() = adBlock.openPopup()

    fun closePopup() = adBlock.closePopup()
}
