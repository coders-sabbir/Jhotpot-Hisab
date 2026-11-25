package com.cavelen.jhotpothisab.ui.calculator

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.ui.components.ProductBadge

@Composable
internal fun ProductNameField(name: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val label = context.getString(R.string.product_name)
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { open = true },
        modifier = Modifier.fillMaxWidth().testTag("edit_product_name")
    ) {
        Text(if (name.isBlank()) label else "$label · $name", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (open) {
        var text by rememberSaveable { mutableStateOf(name) }
        val focus = remember { FocusRequester() }
        val accept = {
            onChange(text.trim())
            open = false
        }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(label) },
                    leadingIcon = if (text.isNotBlank()) ({ ProductBadge(text) }) else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { accept() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("product_name_input")
                )
                LaunchedEffect(Unit) { focus.requestFocus() }
            },
            confirmButton = {
                TextButton(onClick = accept) { Text(context.getString(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text(context.getString(R.string.cancel)) }
            }
        )
    }
}
