package com.joeableframework.ecwms.pda.common.scanner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joeableframework.ecwms.pda.common.ui.Blue

/** 扫码头以回车结束。请求尚未完成时先在本次页面内排队，逐个向服务端解析。 */
@Composable
fun ScanField(
    hint: String, focus: Int, busy: Boolean, continuous: Boolean,
    onScan: (String) -> Unit
) {
    val requester = remember { FocusRequester() }
    val manager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var manual by remember(hint, focus) { mutableStateOf(false) }
    val field = remember(hint) { TextFieldState() }
    val queue = remember(hint) { mutableStateListOf<String>() }
    fun scan() {
        val text = field.text.toString()
        if (text.isBlank()) return
        queue.add(text)
        field.clearText()
        manual = false
        keyboard?.hide()
        if (!continuous) manager.clearFocus()
    }
    LaunchedEffect(hint, focus) {
        requester.requestFocus()
        keyboard?.hide()
    }
    LaunchedEffect(manual) {
        if (manual) requester.requestFocus()
    }
    LaunchedEffect(busy, queue.size) {
        if (!busy && queue.isNotEmpty()) onScan(queue.removeAt(0))
    }
    OutlinedTextField(
        state = field, lineLimits = TextFieldLineLimits.SingleLine,
        placeholder = { Text(hint, fontSize = 14.sp) },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
            focusedBorderColor = Blue, unfocusedBorderColor = Color(0xff90afe5)),
        leadingIcon = { Icon(Icons.Rounded.QrCodeScanner, null, tint = Blue) },
        trailingIcon = {
            if (field.text.isNotBlank()) {
                IconButton(onClick = ::scan) { Icon(Icons.Rounded.Check, "确认扫码", tint = Blue) }
            } else {
                IconButton(onClick = {
                    if (manual) {
                        requester.requestFocus()
                        keyboard?.show()
                    } else {
                        manager.clearFocus()
                        manual = true
                    }
                }) {
                    Icon(Icons.Rounded.Keyboard, "手工输入", tint = Blue)
                }
            }
        },
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint }.focusRequester(requester).onPreviewKeyEvent {
            if (it.key != Key.Enter && it.key != Key.NumPadEnter) false
            else {
                if (it.type == KeyEventType.KeyDown) scan()
                true
            }
        },
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(showKeyboardOnFocus = manual, imeAction = ImeAction.Done),
        onKeyboardAction = { scan() }
    )
}
