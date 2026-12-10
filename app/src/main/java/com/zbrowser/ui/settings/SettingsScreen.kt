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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zbrowser.data.prefs.SEARCH_ENGINES
import com.zbrowser.ui.components.DialogText
import com.zbrowser.ui.components.TvButton
import com.zbrowser.ui.components.ZDialog
import com.zbrowser.ui.components.tvClickable
import com.zbrowser.ui.theme.ZAccent
import com.zbrowser.ui.theme.ZBg
import com.zbrowser.ui.theme.ZDanger
import com.zbrowser.ui.theme.ZInk
import com.zbrowser.ui.theme.ZInkSecondary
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
        Surface(modifier = Modifier.fillMaxSize(), color = ZBg) {
            Column(modifier = Modifier.padding(horizontal = 48.dp, vertical = 27.dp)) {
                Text("Settings", style = MaterialTheme.typography.titleLarge, color = ZInk)
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(modifier = Modifier.width(420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsRow(
                            modifier = Modifier.focusRequester(firstFocus),
                            onClick = { viewModel.setAdblockEnabled(!adblockEnabled) },
                        ) {
                            RowLabel("Ad blocker", Modifier.weight(1f))
                            Switch(checked = adblockEnabled, onCheckedChange = null)
                        }

                        SectionTitle("Privacy")
                        SettingsRow(onClick = { confirmClear = true }) {
                            RowLabel("Clear browsing data", Modifier.weight(1f), ZDanger)
                        }

                        SectionTitle("About")
                        SettingsRow(onClick = { if (!checkingUpdate) update.checkNow() }) {
                            RowLabel("zBrowser ${update.currentVersion}", Modifier.weight(1f))
                            Text(
                                if (checkingUpdate) "Checking..." else "Check for updates",
                                style = MaterialTheme.typography.labelLarge,
                                color = ZAccent,
                            )
                        }
                        Text(
                            "uBlock Origin ${ublockVersion ?: "not loaded"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ZInkSecondary,
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }
                    Column(modifier = Modifier.width(420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle("Search engine", first = true)
                        SEARCH_ENGINES.forEach { engine ->
                            SettingsRow(onClick = { viewModel.setSearchEngine(engine.template) }) {
                                RowLabel(engine.name, Modifier.weight(1f))
                                RadioButton(selected = engine.template == searchEngine, onClick = null)
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        val cancelFocus = remember { FocusRequester() }
        ZDialog(
            title = "Clear browsing data?",
            onDismiss = { confirmClear = false },
            initialFocus = cancelFocus,
            body = { DialogText("Cookies, site storage and cache are removed. Bookmarks and settings are kept.") },
        ) {
            TvButton("Cancel", modifier = Modifier.focusRequester(cancelFocus), onClick = { confirmClear = false })
            TvButton("Clear", danger = true, onClick = {
                confirmClear = false
                viewModel.clearBrowsingData { success ->
                    val message = if (success) "Browsing data cleared" else "Could not clear browsing data"
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}

@Composable
private fun SectionTitle(text: String, first: Boolean = false) {
    if (!first) Spacer(Modifier.height(8.dp))
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp),
        color = ZInkSecondary,
    )
}

@Composable
private fun RowLabel(text: String, modifier: Modifier, color: Color = ZInk) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = color, modifier = modifier)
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
            .height(48.dp)
            .tvClickable(radius = 12.dp, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
