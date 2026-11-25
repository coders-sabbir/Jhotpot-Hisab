package com.cavelen.jhotpothisab.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes

/** The shop's name and phone, printed on bills, reports and shared summaries. */
@Composable
internal fun ShopProfileCard(
    shopName: String,
    shopPhone: String,
    palette: SettingsPalette,
    compact: Boolean,
    onSave: (name: String, phone: String) -> Unit
) {
    var name by rememberSaveable(shopName) { mutableStateOf(shopName) }
    var phone by rememberSaveable(shopPhone) { mutableStateOf(shopPhone) }
    val changed = name.trim() != shopName || phone.trim() != shopPhone

    SettingsSectionCard(palette = palette, compact = compact, modifier = Modifier.testTag("shop_profile_card")) {
        SettingsSectionHeader(
            icon = Icons.Rounded.Storefront,
            title = stringResource(R.string.shop_profile_title),
            subtitle = stringResource(R.string.shop_profile_subtitle),
            palette = palette,
            compact = compact
        )
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 60) name = it },
            label = { Text(stringResource(R.string.shop_name)) },
            supportingText = { Text(stringResource(R.string.shop_profile_hint), fontSize = 11.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("shop_name_input")
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { raw -> if (raw.length <= 20 && raw.all { it.isDigit() || it in "+-() " }) phone = raw },
            label = { Text(stringResource(R.string.shop_phone)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("shop_phone_input")
        )
        Button(
            onClick = { onSave(name.trim(), phone.trim()) },
            enabled = changed,
            shape = JhotpotShapes.Button,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = JhotpotDimens.MinTouchTarget)
                .testTag("shop_profile_save")
        ) {
            Text(stringResource(R.string.save))
        }
    }
}
