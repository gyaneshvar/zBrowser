package com.zbrowser.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun AddressField(
    value: String,
    onGo: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    height: Dp = 64.dp,
) {
    var editing by remember { mutableStateOf(false) }
    var refocus by remember { mutableStateOf(false) }
    var text by remember(value) { mutableStateOf(TextFieldValue(value, TextRange(0, value.length))) }
    val fieldFocus = remember { FocusRequester() }

    LaunchedEffect(refocus) {
        if (refocus) {
            focusRequester.requestFocus()
            refocus = false
        }
    }

    if (editing) {
        var gotFocus by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { fieldFocus.requestFocus() }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = modifier
                .height(height)
                .focusRequester(fieldFocus)
                .onFocusChanged {
                    if (it.isFocused) gotFocus = true else if (gotFocus) editing = false
                },
            singleLine = true,
            placeholder = { Text("Search or enter address") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = {
                editing = false
                refocus = true
                onGo(text.text)
            }),
        )
    } else {
        Box(
            modifier = modifier
                .height(height)
                .focusRequester(focusRequester)
                .tvClickable(
                    shape = RoundedCornerShape(12.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ) { editing = true }
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = value.ifEmpty { "Search or enter address" },
                color = if (value.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
