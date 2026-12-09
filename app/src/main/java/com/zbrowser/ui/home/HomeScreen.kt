package com.zbrowser.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zbrowser.data.db.Bookmark
import com.zbrowser.ui.components.AddressField
import com.zbrowser.ui.components.TvButton
import com.zbrowser.ui.components.TvIconButton
import com.zbrowser.ui.components.hostOf
import com.zbrowser.ui.components.rememberVoiceInput
import com.zbrowser.ui.components.tvClickable

private val AVATAR_COLORS = listOf(
    Color(0xFFE57373),
    Color(0xFFBA68C8),
    Color(0xFF7986CB),
    Color(0xFF4FC3F7),
    Color(0xFF4DB6AC),
    Color(0xFF81C784),
    Color(0xFFFFB74D),
    Color(0xFFA1887F),
)

@Composable
fun HomeScreen(viewModel: HomeViewModel = hiltViewModel()) {
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val searchFocus = remember { FocusRequester() }
    var menuFor by remember { mutableStateOf<Bookmark?>(null) }
    val startVoice = rememberVoiceInput(viewModel::load)

    LaunchedEffect(Unit) { searchFocus.requestFocus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp, vertical = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AddressField(
                value = "",
                onGo = viewModel::load,
                modifier = Modifier.weight(1f),
                focusRequester = searchFocus,
                height = 80.dp,
            )
            Spacer(Modifier.size(12.dp))
            TvIconButton(onClick = startVoice) { Icon(Icons.Default.Mic, "Voice input", Modifier.size(32.dp)) }
        }
        Spacer(Modifier.height(24.dp))
        if (bookmarks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No bookmarks yet. Open a page and press the star in the top bar to add it here.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(300.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(bookmarks, key = { it.id }) { bookmark ->
                    BookmarkTile(
                        bookmark = bookmark,
                        onOpen = { viewModel.load(bookmark.url) },
                        onMenu = { menuFor = bookmark },
                    )
                }
            }
        }
    }

    menuFor?.let { bookmark ->
        val openFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { openFocus.requestFocus() }
        AlertDialog(
            onDismissRequest = { menuFor = null },
            title = { Text(bookmark.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton("Open", modifier = Modifier.focusRequester(openFocus), onClick = {
                        menuFor = null
                        viewModel.load(bookmark.url)
                    })
                    TvButton("Delete", onClick = {
                        menuFor = null
                        viewModel.delete(bookmark)
                    })
                }
            },
        )
    }
}

@Composable
private fun BookmarkTile(bookmark: Bookmark, onOpen: () -> Unit, onMenu: () -> Unit) {
    val domain = hostOf(bookmark.url)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .onKeyEvent {
                val menu = it.key == Key.Menu && it.type == KeyEventType.KeyDown
                if (menu) onMenu()
                menu
            }
            .tvClickable(
                shape = RoundedCornerShape(20.dp),
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                onLongClick = onMenu,
                onClick = onOpen,
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(AVATAR_COLORS[Math.floorMod(domain.hashCode(), AVATAR_COLORS.size)], CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = domain.firstOrNull()?.uppercase() ?: "?",
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.size(16.dp))
        Column {
            Text(
                text = bookmark.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = domain,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
