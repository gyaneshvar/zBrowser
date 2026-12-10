package com.zbrowser.ui.home

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zbrowser.data.db.Bookmark
import com.zbrowser.ui.components.AddressField
import com.zbrowser.ui.components.DialogText
import com.zbrowser.ui.components.SiteAvatar
import com.zbrowser.ui.components.TabCountIcon
import com.zbrowser.ui.components.TvButton
import com.zbrowser.ui.components.TvIconButton
import com.zbrowser.ui.components.ZDialog
import com.zbrowser.ui.components.hostOf
import com.zbrowser.ui.components.rememberVoiceInput
import com.zbrowser.ui.components.tvClickable
import com.zbrowser.ui.theme.ZInk
import com.zbrowser.ui.theme.ZInkSecondary
import com.zbrowser.ui.theme.ZSurface
import kotlinx.coroutines.delay
import java.util.Date

@Composable
fun HomeScreen(
    tabCount: Int,
    onTabs: () -> Unit,
    onSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val searchFocus = remember { FocusRequester() }
    val firstTileFocus = remember { FocusRequester() }
    val afterDeleteFocus = remember { FocusRequester() }
    var afterDeleteIndex by remember { mutableStateOf<Int?>(null) }
    var menuFor by remember { mutableStateOf<Bookmark?>(null) }
    val startVoice = rememberVoiceInput(viewModel::load)
    val context = LocalContext.current
    val clock by produceState("") {
        val format = DateFormat.getTimeFormat(context)
        while (true) {
            val now = System.currentTimeMillis()
            value = format.format(Date(now))
            delay(60_000 - now % 60_000)
        }
    }

    LaunchedEffect(Unit) { searchFocus.requestFocus() }

    LaunchedEffect(bookmarks) {
        val index = afterDeleteIndex ?: return@LaunchedEffect
        afterDeleteIndex = null
        runCatching { if (index >= 0) afterDeleteFocus.requestFocus() else searchFocus.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp, vertical = 27.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("zBrowser", style = MaterialTheme.typography.headlineSmall, color = ZInk, modifier = Modifier.weight(1f))
            Text(clock, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp), color = ZInkSecondary)
            Spacer(Modifier.width(8.dp))
            TvIconButton(onClick = onTabs) { TabCountIcon(tabCount, it) }
            Spacer(Modifier.width(8.dp))
            TvIconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Settings", Modifier.size(22.dp), tint = it) }
        }
        Spacer(Modifier.height(28.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AddressField(
                value = "",
                onGo = viewModel::load,
                modifier = Modifier
                    .width(560.dp)
                    .focusProperties { if (bookmarks.isNotEmpty()) down = firstTileFocus },
                focusRequester = searchFocus,
                height = 52.dp,
            ) {
                Icon(Icons.Default.Search, null, Modifier.size(20.dp), tint = ZInkSecondary)
                Spacer(Modifier.width(12.dp))
                Text("Search or enter address", style = MaterialTheme.typography.bodyLarge, color = ZInkSecondary)
            }
            TvIconButton(
                onClick = startVoice,
                size = 44.dp,
                containerColor = ZSurface,
                modifier = Modifier.offset(x = 310.dp),
            ) { Icon(Icons.Default.Mic, "Voice input", Modifier.size(22.dp), tint = it) }
        }
        Spacer(Modifier.height(28.dp))
        Text(
            "BOOKMARKS",
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp),
            color = ZInkSecondary,
        )
        Spacer(Modifier.height(12.dp))
        if (bookmarks.isEmpty()) {
            Text(
                "No bookmarks yet. Open a page and press the star in the top bar to add it here.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZInkSecondary,
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(bookmarks, key = { _, it -> it.id }) { index, bookmark ->
                    BookmarkTile(
                        bookmark = bookmark,
                        modifier = (if (index == 0) Modifier.focusRequester(firstTileFocus) else Modifier)
                            .then(if (index == afterDeleteIndex) Modifier.focusRequester(afterDeleteFocus) else Modifier),
                        onOpen = { viewModel.load(bookmark.url) },
                        onMenu = { menuFor = bookmark },
                    )
                }
            }
        }
    }

    menuFor?.let { bookmark ->
        val openFocus = remember { FocusRequester() }
        ZDialog(
            title = bookmark.title,
            onDismiss = { menuFor = null },
            initialFocus = openFocus,
            body = { DialogText(hostOf(bookmark.url)) },
        ) {
            TvButton("Open", primary = true, modifier = Modifier.focusRequester(openFocus), onClick = {
                menuFor = null
                viewModel.load(bookmark.url)
            })
            TvButton("Delete", danger = true, onClick = {
                menuFor = null
                afterDeleteIndex = minOf(bookmarks.indexOf(bookmark), bookmarks.size - 2)
                viewModel.delete(bookmark)
            })
        }
    }
}

@Composable
private fun BookmarkTile(bookmark: Bookmark, modifier: Modifier, onOpen: () -> Unit, onMenu: () -> Unit) {
    val domain = hostOf(bookmark.url)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .onKeyEvent {
                val menu = it.key == Key.Menu && it.type == KeyEventType.KeyDown
                if (menu) onMenu()
                menu
            }
            .tvClickable(onLongClick = onMenu, onClick = onOpen)
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        SiteAvatar(domain, 40.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            text = bookmark.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = ZInk,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
