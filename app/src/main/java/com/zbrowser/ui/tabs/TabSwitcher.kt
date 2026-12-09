package com.zbrowser.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zbrowser.engine.MAX_TABS
import com.zbrowser.engine.TabState
import com.zbrowser.ui.components.TvIconButton
import com.zbrowser.ui.components.tvClickable

const val MAX_TABS_MESSAGE = "Max 4 tabs — close one to open another"

@Composable
fun TabSwitcher(
    tabs: List<TabState>,
    currentId: Int,
    onSelect: (Int) -> Unit,
    onClose: (Int) -> Unit,
    onNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    val currentFocus = remember { FocusRequester() }
    LaunchedEffect(tabs.size) { runCatching { currentFocus.requestFocus() } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.padding(horizontal = 64.dp, vertical = 32.dp)) {
                Text(
                    text = "Tabs",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        val current = tab.id == currentId
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .then(if (current) Modifier.focusRequester(currentFocus) else Modifier)
                                    .tvClickable(
                                        shape = RoundedCornerShape(20.dp),
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    ) { onSelect(tab.id) }
                                    .padding(20.dp),
                            ) {
                                Text(
                                    text = tab.title.ifBlank { if (tab.isHome) "New tab" else tab.url },
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (tab.isHome) "Home" else tab.url,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (current) {
                                    Text(text = "Current", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            TvIconButton(
                                onClick = { onClose(tab.id) },
                                modifier = Modifier.padding(start = 16.dp),
                            ) { Icon(Icons.Default.Close, "Close tab", Modifier.size(32.dp)) }
                        }
                    }
                    item {
                        if (tabs.size < MAX_TABS) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvClickable(
                                        shape = RoundedCornerShape(20.dp),
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    ) { onNew() }
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Default.Add, null, Modifier.size(32.dp))
                                Text("New tab", color = MaterialTheme.colorScheme.onSurface)
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                                Text(MAX_TABS_MESSAGE, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
