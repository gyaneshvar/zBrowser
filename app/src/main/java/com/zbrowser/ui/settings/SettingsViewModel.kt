package com.zbrowser.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zbrowser.data.prefs.DEFAULT_SEARCH_ENGINE
import com.zbrowser.data.prefs.SettingsRepository
import com.zbrowser.engine.AdBlock
import com.zbrowser.engine.TabManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val adBlock: AdBlock,
    private val tabManager: TabManager,
) : ViewModel() {

    val adblockEnabled: StateFlow<Boolean> =
        settings.adblockEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val searchEngine: StateFlow<String> =
        settings.searchEngine.stateIn(viewModelScope, SharingStarted.Eagerly, DEFAULT_SEARCH_ENGINE)

    val ublockVersion: StateFlow<String?> =
        adBlock.extension.map { it?.metaData?.version }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setAdblockEnabled(enabled: Boolean) = adBlock.setEnabled(enabled)

    fun setSearchEngine(template: String) {
        viewModelScope.launch { settings.setSearchEngine(template) }
    }

    fun clearBrowsingData(onDone: (Boolean) -> Unit) = tabManager.clearBrowsingData(onDone)
}
