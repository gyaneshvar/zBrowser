package com.zbrowser.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zbrowser.engine.MAX_TABS
import com.zbrowser.engine.TabState
import com.zbrowser.ui.components.SiteAvatar
import com.zbrowser.ui.components.TvIconButton
import com.zbrowser.ui.components.hostOf
import com.zbrowser.ui.components.tvClickable
import com.zbrowser.ui.theme.ZAccent
import com.zbrowser.ui.theme.ZBg
import com.zbrowser.ui.theme.ZInk
import com.zbrowser.ui.theme.ZInkSecondary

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
    val cardFocus = remember { List(MAX_TABS) { FocusRequester() } }
    var focusIndex by remember { mutableIntStateOf(tabs.indexOfFirst { it.id == currentId }.coerceAtLeast(0)) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        LaunchedEffect(tabs.size) {
            runCatching { cardFocus[focusIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))].requestFocus() }
        }
        Surface(modifier = Modifier.fillMaxSize(), color = ZBg) {
            Column(modifier = Modifier.padding(horizontal = 48.dp, vertical = 27.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Tabs", style = MaterialTheme.typography.titleLarge, color = ZInk)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "${tabs.size} of $MAX_TABS",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZInkSecondary,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
                Spacer(Modifier.height(32.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    tabs.forEachIndexed { index, tab ->
                        val current = tab.id == currentId
                        val host = if (tab.isHome) "" else hostOf(tab.url)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Column(
                                modifier = Modifier
                                    .size(width = 204.dp, height = 132.dp)
                                    .focusRequester(cardFocus[index])
                                    .tvClickable(selected = current) { onSelect(tab.id) }
                                    .padding(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SiteAvatar(host, 36.dp)
                                    if (current) {
                                        Spacer(Modifier.weight(1f))
                                        Text("Current", style = MaterialTheme.typography.labelMedium, color = ZAccent)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = tab.title.ifBlank { if (tab.isHome) "New tab" else host },
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp),
                                    color = ZInk,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (tab.isHome) "Home" else host,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ZInkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            TvIconButton(
                                onClick = {
                                    focusIndex = index
                                    onClose(tab.id)
                                },
                                size = 36.dp,
                            ) { Icon(Icons.Default.Close, "Close tab", Modifier.size(20.dp), tint = it) }
                        }
                    }
                    if (tabs.size < MAX_TABS) {
                        Column(
                            modifier = Modifier
                                .size(width = 204.dp, height = 132.dp)
                                .tvClickable(containerColor = Color.Transparent) { onNew() },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Default.Add, null, Modifier.size(24.dp), tint = ZInkSecondary)
                            Spacer(Modifier.height(4.dp))
                            Text("New tab", style = MaterialTheme.typography.bodyLarge, color = ZInkSecondary)
                        }
                    }
                }
                if (tabs.size >= MAX_TABS) {
                    Spacer(Modifier.height(24.dp))
                    Text(MAX_TABS_MESSAGE, style = MaterialTheme.typography.labelMedium, color = ZInkSecondary)
                }
            }
        }
    }
}
