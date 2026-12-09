package com.zbrowser.ui.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zbrowser.data.prefs.SEARCH_ENGINES
import com.zbrowser.ui.components.TvButton
import com.zbrowser.ui.components.tvClickable
import com.zbrowser.ui.update.UpdateViewModel

@Composable
fun SettingsScreen(update: UpdateViewModel, onDismiss: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val adblockEnabled by viewModel.adblockEnabled.collectAsStateWithLifecycle()
    val searchEngine by viewModel.searchEngine.collectAsStateWithLifecycle()
    val ublockVersion by viewModel.ublockVersion.collectAsStateWithLifecycle()
    val checkingUpdate by update.checking.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) { firstFocus.requestFocus() }
    LaunchedEffect(Unit) {
        update.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 64.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Settings", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)

                SettingsRow(
                    modifier = Modifier.focusRequester(firstFocus),
                    onClick = { viewModel.setAdblockEnabled(!adblockEnabled) },
                ) {
                    Text("Ad blocker", color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    Switch(checked = adblockEnabled, onCheckedChange = null)
                }

                SectionTitle("Search engine")
                SEARCH_ENGINES.forEach { engine ->
                    SettingsRow(onClick = { viewModel.setSearchEngine(engine.template) }) {
                        Text(engine.name, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        RadioButton(selected = engine.template == searchEngine, onClick = null)
                    }
                }

                SectionTitle("Privacy")
                SettingsRow(onClick = { confirmClear = true }) {
                    Text("Clear browsing data", color = MaterialTheme.colorScheme.onSurface)
                }

                SectionTitle("About")
                SettingsRow(onClick = { if (!checkingUpdate) update.checkNow() }) {
                    Text(
                        "zBrowser ${update.currentVersion}",
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(if (checkingUpdate) "Checking..." else "Check for updates", color = MaterialTheme.colorScheme.primary)
                }
                Text(
                    "uBlock Origin ${ublockVersion ?: "not loaded"}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmClear) {
        val cancelFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { cancelFocus.requestFocus() }
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear browsing data?") },
            text = { Text("Cookies, site storage and cache are removed. Bookmarks and settings are kept.") },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton("Cancel", modifier = Modifier.focusRequester(cancelFocus), onClick = { confirmClear = false })
                    TvButton("Clear", onClick = {
                        confirmClear = false
                        viewModel.clearBrowsingData { success ->
                            val message = if (success) "Browsing data cleared" else "Could not clear browsing data"
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                    })
                }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(12.dp))
    Text(text, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
}

@Composable
private fun SettingsRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .tvClickable(
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                onClick = onClick,
            )
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
