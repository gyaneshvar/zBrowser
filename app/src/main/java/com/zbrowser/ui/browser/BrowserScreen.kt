package com.zbrowser.ui.browser

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.zbrowser.ui.components.TabCountIcon
import com.zbrowser.ui.components.TvIconButton
import com.zbrowser.ui.components.hostOf
import com.zbrowser.ui.components.rememberVoiceInput
import com.zbrowser.ui.home.HomeScreen
import com.zbrowser.ui.settings.SettingsScreen
import com.zbrowser.ui.tabs.MAX_TABS_MESSAGE
import com.zbrowser.ui.tabs.TabSwitcher
import com.zbrowser.ui.theme.ZAccent
import com.zbrowser.ui.theme.ZBg
import com.zbrowser.ui.theme.ZDanger
import com.zbrowser.ui.theme.ZInk
import com.zbrowser.ui.theme.ZInkSecondary
import com.zbrowser.ui.theme.ZOutline
import com.zbrowser.ui.theme.ZSurface
import com.zbrowser.ui.theme.ZSurfaceVariant
import com.zbrowser.ui.update.UpdateHost
import com.zbrowser.ui.update.UpdateViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@Composable
fun BrowserScreen(viewModel: BrowserViewModel = hiltViewModel(), update: UpdateViewModel = hiltViewModel()) {
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val tab by viewModel.currentTab.collectAsStateWithLifecycle()
    val currentTabId by viewModel.currentTabId.collectAsStateWithLifecycle()
    val bookmarked by viewModel.bookmarked.collectAsStateWithLifecycle()
    val fullscreen by viewModel.fullscreen.collectAsStateWithLifecycle()
    val popup by viewModel.popup.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val backFocus = remember { FocusRequester() }
    var cursorView by remember { mutableStateOf<CursorGeckoContainer?>(null) }
    var showTabs by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    val onPage = tab?.let { !it.isHome } == true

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

    LaunchedEffect(onPage) {
        if (!onPage) return@LaunchedEffect
        if (viewModel.toolbarHintShown.first { it != null } == true) return@LaunchedEffect
        showHint = true
        try {
            delay(4000)
            viewModel.markToolbarHintShown()
        } finally {
            showHint = false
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

    Box(modifier = Modifier.fillMaxSize().background(ZBg)) {
        val current = tab
        if (current == null || current.isHome) {
            HomeScreen(tabCount = tabs.size, onTabs = { showTabs = true }, onSettings = { showSettings = true })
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
            if (!fullscreen) {
                TopBar(
                    tab = current,
                    tabCount = tabs.size,
                    bookmarked = bookmarked,
                    viewModel = viewModel,
                    backFocus = backFocus,
                    onTabs = { showTabs = true },
                    onSettings = { showSettings = true },
                    onDown = { cursorView?.requestFocus() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                if (showHint) {
                    Text(
                        text = "Press \u25B2 at the top of the page for controls",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZSurface,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 88.dp)
                            .background(ZInk, RoundedCornerShape(20.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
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
            Surface(
                modifier = Modifier.size(width = 380.dp, height = 480.dp),
                color = ZSurface,
                border = BorderStroke(1.dp, ZOutline),
            ) {
                AndroidView(
                    factory = { CursorGeckoContainer(it).also { container -> popupView = container } },
                    update = { container -> container.bind(session) },
                    onRelease = { it.release() },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    tab: TabState,
    tabCount: Int,
    bookmarked: Boolean,
    viewModel: BrowserViewModel,
    backFocus: FocusRequester,
    onTabs: () -> Unit,
    onSettings: () -> Unit,
    onDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val startVoice = rememberVoiceInput(viewModel::load)
    var barFocused by remember { mutableStateOf(false) }
    var barHeight by remember { mutableIntStateOf(0) }
    val shown by animateFloatAsState(if (barFocused || tab.loading) 1f else 0f, tween(150), label = "barShown")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { barHeight = it.height }
            .graphicsLayer {
                translationY = -barHeight * (1f - shown)
                alpha = shown
            }
            .background(ZSurface)
            .drawBehind {
                val line = 1.dp.toPx()
                drawRect(ZOutline, Offset(0f, size.height - line), Size(size.width, line))
                if (tab.loading) {
                    val progress = 2.dp.toPx()
                    drawRect(ZAccent, Offset(0f, size.height - progress), Size(size.width * tab.progress / 100f, progress))
                }
            }
            .onFocusChanged { barFocused = it.hasFocus }
            .onPreviewKeyEvent {
                val isDown = it.key == Key.DirectionDown && it.type == KeyEventType.KeyDown
                if (isDown) onDown()
                isDown
            }
            .padding(start = 48.dp, end = 48.dp, top = 27.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TvIconButton(
            onClick = viewModel::goBack,
            modifier = Modifier.focusRequester(backFocus),
            enabled = tab.canGoBack,
        ) { BarIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back", it) }
        TvIconButton(onClick = viewModel::goForward, enabled = tab.canGoForward) {
            BarIcon(Icons.AutoMirrored.Filled.ArrowForward, "Forward", it)
        }
        TvIconButton(onClick = { if (tab.loading) viewModel.stop() else viewModel.reload() }) {
            BarIcon(if (tab.loading) Icons.Default.Close else Icons.Default.Refresh, if (tab.loading) "Stop" else "Reload", it)
        }
        AddressField(
            value = tab.url,
            onGo = viewModel::load,
            modifier = Modifier.weight(1f),
            containerColor = ZSurfaceVariant,
            bordered = false,
        ) { AddressDisplay(tab) }
        TvIconButton(onClick = startVoice) { BarIcon(Icons.Default.Mic, "Voice input", it) }
        TvIconButton(onClick = viewModel::toggleBookmark, enabled = !tab.isHome) {
            BarIcon(
                if (bookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                if (bookmarked) "Remove bookmark" else "Add bookmark",
                it,
            )
        }
        TvIconButton(onClick = viewModel::openAdBlockPopup) { BarIcon(Icons.Default.Shield, "Ad blocker", it) }
        TvIconButton(onClick = onTabs) { TabCountIcon(tabCount, it) }
        TvIconButton(onClick = onSettings) { BarIcon(Icons.Default.MoreVert, "Menu", it) }
    }
}

@Composable
private fun RowScope.AddressDisplay(tab: TabState) {
    val secure = tab.url.startsWith("https://")
    val host = hostOf(tab.url)
    Icon(
        imageVector = if (secure) Icons.Default.Lock else Icons.Default.LockOpen,
        contentDescription = if (secure) "Secure" else "Not secure",
        modifier = Modifier.size(16.dp),
        tint = if (secure) ZInkSecondary else ZDanger,
    )
    Spacer(Modifier.width(8.dp))
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = ZInk)) { append(host) }
            if (tab.title.isNotBlank() && tab.title != host) {
                withStyle(SpanStyle(color = ZInkSecondary)) { append(" \u00B7 ${tab.title}") }
            }
        },
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun BarIcon(icon: ImageVector, description: String, tint: Color) {
    Icon(icon, description, Modifier.size(22.dp), tint = tint)
}
