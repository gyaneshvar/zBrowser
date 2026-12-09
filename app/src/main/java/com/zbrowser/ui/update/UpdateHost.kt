package com.zbrowser.ui.update

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.zbrowser.ui.components.TvButton

@Composable
fun UpdateHost(viewModel: UpdateViewModel) {
    val release by viewModel.release.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.checkOnOpen() }
    }

    val current = release
    if (current != null) {
        val downloadFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { downloadFocus.requestFocus() }
        AlertDialog(
            onDismissRequest = viewModel::later,
            title = { Text("Update available") },
            text = {
                Column {
                    Text("zBrowser ${current.version} is available (you have ${viewModel.currentVersion}).")
                    if (current.notes.isNotEmpty()) {
                        Column(Modifier.padding(top = 12.dp).heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
                            Text(current.notes)
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton("Later", onClick = viewModel::later)
                    TvButton("Download", modifier = Modifier.focusRequester(downloadFocus), onClick = {
                        val started = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(current.downloadUrl)))
                        }.isSuccess
                        if (!started) viewModel.openInBrowser(current.downloadUrl)
                        viewModel.dismiss()
                    })
                }
            },
        )
    }
}
