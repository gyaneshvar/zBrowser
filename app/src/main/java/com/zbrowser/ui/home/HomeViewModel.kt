package com.zbrowser.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zbrowser.data.db.Bookmark
import com.zbrowser.data.db.BookmarkDao
import com.zbrowser.engine.TabManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val tabManager: TabManager,
    private val bookmarkDao: BookmarkDao,
) : ViewModel() {

    val bookmarks: StateFlow<List<Bookmark>> =
        bookmarkDao.all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun load(input: String) = tabManager.load(input)

    fun delete(bookmark: Bookmark) {
        viewModelScope.launch { bookmarkDao.delete(bookmark.id) }
    }
}
