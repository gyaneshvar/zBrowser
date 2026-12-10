package com.zbrowser.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zbrowser.data.db.Bookmark
import com.zbrowser.data.db.BookmarkDao
import com.zbrowser.data.prefs.SettingsRepository
import com.zbrowser.engine.TabManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private val DEFAULT_BOOKMARKS = listOf(
    "YouTube" to "https://www.youtube.com",
    "Google" to "https://www.google.com",
    "Wikipedia" to "https://www.wikipedia.org",
    "Reddit" to "https://www.reddit.com",
    "Twitch" to "https://www.twitch.tv",
    "Internet Archive" to "https://archive.org",
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val tabManager: TabManager,
    private val bookmarkDao: BookmarkDao,
    private val settings: SettingsRepository,
) : ViewModel() {

    init {
        viewModelScope.launch {
            if (settings.seeded()) return@launch
            if (bookmarkDao.count() == 0) {
                DEFAULT_BOOKMARKS.forEachIndexed { index, (title, url) ->
                    bookmarkDao.insert(Bookmark(title = title, url = url, position = index.toLong()))
                }
            }
            settings.setSeeded()
        }
    }

    val bookmarks: StateFlow<List<Bookmark>> =
        bookmarkDao.all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun load(input: String) = tabManager.load(input)

    fun delete(bookmark: Bookmark) {
        viewModelScope.launch { bookmarkDao.delete(bookmark.id) }
    }
}
