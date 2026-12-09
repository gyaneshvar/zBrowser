package com.zbrowser.ui.browser

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zbrowser.engine.TabState
import com.zbrowser.ui.components.AddressField
import com.zbrowser.ui.components.TvIconButton
import com.zbrowser.ui.components.rememberVoiceInput
import com.zbrowser.ui.home.HomeScreen
import com.zbrowser.ui.settings.SettingsScreen
import com.zbrowser.ui.tabs.MAX_TABS_MESSAGE
import com.zbrowser.ui.tabs.TabSwitcher
import com.zbrowser.ui.update.UpdateHost
import com.zbrowser.ui.update.UpdateViewModel

@Composable
fun BrowserScreen(viewModel: BrowserViewModel = hiltViewModel(), update: UpdateViewModel = hiltViewModel()) {
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val tab by viewModel.currentTab.collectAsStateWithLifecycle()
    val currentTabId by viewModel.currentTabId.collectAsStateWithLifecycle()
    val bookmarked by viewModel.bookmarked.collectAsStateWithLifecycle()
    val fullscreen by viewModel.fullscreen.collectAsStateWithLifecycle()
    val popup by viewModel.popup.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val backFocus = remember { FocusRequester() }
    var cursorView by remember { mutableStateOf<CursorGeckoContainer?>(null) }
    var showTabs by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val window = LocalActivity.current?.window
    val view = LocalView.current
    LaunchedEffect(fullscreen) {
        if (window == null) return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (fullscreen) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler(enabled = fullscreen || popup != null || tab?.canGoBack == true) {
        when {
            fullscreen -> viewModel.exitFullscreen()
            popup != null -> viewModel.closePopup()
            else -> viewModel.goBack()
        }
    }

    fun newTab() {
        if (!viewModel.newTab()) Toast.makeText(context, MAX_TABS_MESSAGE, Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (fullscreen) Modifier else Modifier.safeDrawingPadding()),
    ) {
        if (!fullscreen) {
            TopBar(
                tab = tab,
                tabCount = tabs.size,
                bookmarked = bookmarked,
                viewModel = viewModel,
                backFocus = backFocus,
                onNewTab = ::newTab,
                onTabs = { showTabs = true },
                onSettings = { showSettings = true },
                onDown = {
                    if (tab?.isHome == true) focusManager.moveFocus(FocusDirection.Down) else cursorView?.requestFocus()
                },
            )
            val current = tab
            if (current != null && current.loading) {
                LinearProgressIndicator(
                    progress = { current.progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            val current = tab
            if (current != null) {
                if (current.isHome) {
                    HomeScreen()
                } else {
                    LaunchedEffect(Unit) { cursorView?.requestFocus() }
                    AndroidView(
                        factory = { CursorGeckoContainer(it).also { container -> cursorView = container } },
                        update = { container ->
                            container.bind(current.session)
                            container.fullscreen = fullscreen
                            container.onExitTop = { if (!fullscreen) backFocus.requestFocus() }
                        },
                        onRelease = {
                            it.release()
                            if (cursorView === it) cursorView = null
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    UpdateHost(update)

    if (showTabs) {
        TabSwitcher(
            tabs = tabs,
            currentId = currentTabId,
            onSelect = {
                viewModel.selectTab(it)
                showTabs = false
            },
            onClose = viewModel::closeTab,
            onNew = {
                showTabs = false
                newTab()
            },
            onDismiss = { showTabs = false },
        )
    }

    if (showSettings) {
        SettingsScreen(update = update, onDismiss = { showSettings = false })
    }

    popup?.let { session ->
        Dialog(
            onDismissRequest = viewModel::closePopup,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            var popupView by remember { mutableStateOf<CursorGeckoContainer?>(null) }
            LaunchedEffect(popupView) { popupView?.requestFocus() }
            AndroidView(
                factory = { CursorGeckoContainer(it).also { container -> popupView = container } },
                update = { container -> container.bind(session) },
                onRelease = { it.release() },
                modifier = Modifier.size(width = 420.dp, height = 600.dp),
            )
        }
    }
}

@Composable
private fun TopBar(
    tab: TabState?,
    tabCount: Int,
    bookmarked: Boolean,
    viewModel: BrowserViewModel,
    backFocus: FocusRequester,
    onNewTab: () -> Unit,
    onTabs: () -> Unit,
    onSettings: () -> Unit,
    onDown: () -> Unit,
) {
    val shownUrl = if (tab == null || tab.isHome) "" else tab.url
    val startVoice = rememberVoiceInput(viewModel::load)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .onPreviewKeyEvent {
                val isDown = it.key == Key.DirectionDown && it.type == KeyEventType.KeyDown
                if (isDown) onDown()
                isDown
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TvIconButton(
            onClick = viewModel::goBack,
            modifier = Modifier.focusRequester(backFocus),
            enabled = tab?.canGoBack == true,
        ) { BarIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        TvIconButton(
            onClick = viewModel::goForward,
            enabled = tab?.canGoForward == true,
        ) { BarIcon(Icons.AutoMirrored.Filled.ArrowForward, "Forward") }
        if (tab?.loading == true) {
            TvIconButton(onClick = viewModel::stop) { BarIcon(Icons.Default.Close, "Stop") }
        } else {
            TvIconButton(onClick = viewModel::reload) { BarIcon(Icons.Default.Refresh, "Reload") }
        }
        AddressField(
            value = shownUrl,
            onGo = viewModel::load,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
        )
        TvIconButton(onClick = startVoice) { BarIcon(Icons.Default.Mic, "Voice input") }
        if (tab != null && !tab.isHome) {
            TvIconButton(onClick = viewModel::toggleBookmark) {
                BarIcon(
                    if (bookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                    if (bookmarked) "Remove bookmark" else "Add bookmark",
                )
            }
        }
        TvIconButton(onClick = viewModel::openAdBlockPopup) { BarIcon(Icons.Default.Shield, "Ad blocker") }
        TvIconButton(onClick = onTabs) { Text(tabCount.toString()) }
        TvIconButton(onClick = onNewTab) { BarIcon(Icons.Default.Add, "New tab") }
        TvIconButton(onClick = onSettings) { BarIcon(Icons.Default.MoreVert, "Menu") }
    }
}

@Composable
private fun BarIcon(icon: ImageVector, description: String) {
    Icon(icon, description, Modifier.size(32.dp))
}
