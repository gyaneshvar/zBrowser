package com.zbrowser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zbrowser.ui.theme.ZAccent
import com.zbrowser.ui.theme.ZInk
import com.zbrowser.ui.theme.ZInkSecondary
import com.zbrowser.ui.theme.ZSurface

@Composable
fun AddressField(
    value: String,
    onGo: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    height: Dp = 40.dp,
    containerColor: Color = ZSurface,
    bordered: Boolean = true,
    display: @Composable RowScope.() -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    var refocus by remember { mutableStateOf(false) }
    var text by remember(value) { mutableStateOf(TextFieldValue(value, TextRange(0, value.length))) }
    val fieldFocus = remember { FocusRequester() }
    val radius = height / 2

    LaunchedEffect(refocus) {
        if (refocus) {
            focusRequester.requestFocus()
            refocus = false
        }
    }

    if (editing) {
        var gotFocus by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { fieldFocus.requestFocus() }
        Row(
            modifier = modifier
                .height(height)
                .background(ZSurface, RoundedCornerShape(radius))
                .border(2.dp, ZAccent, RoundedCornerShape(radius))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(fieldFocus)
                    .onFocusChanged {
                        if (it.isFocused) gotFocus = true else if (gotFocus) editing = false
                    },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = ZInk),
                cursorBrush = SolidColor(ZAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    editing = false
                    refocus = true
                    onGo(text.text)
                }),
                decorationBox = { inner ->
                    Box {
                        if (text.text.isEmpty()) {
                            Text("Search or enter address", style = MaterialTheme.typography.bodyLarge, color = ZInkSecondary)
                        }
                        inner()
                    }
                },
            )
        }
    } else {
        Row(
            modifier = modifier
                .height(height)
                .focusRequester(focusRequester)
                .tvClickable(radius = radius, containerColor = containerColor, bordered = bordered, focusScale = 1f) { editing = true }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = display,
        )
    }
}
