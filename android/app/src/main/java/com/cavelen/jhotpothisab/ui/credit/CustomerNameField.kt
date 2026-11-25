package com.cavelen.jhotpothisab.ui.credit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.credit.CustomerLedger
import com.cavelen.jhotpothisab.domain.credit.CustomerSummary
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.CustomerNames
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.JhotpotTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

/** Saved credit customers, provided once for every screen that asks for a customer name. */
val LocalCustomers = staticCompositionLocalOf<StateFlow<List<CustomerSummary>?>> { MutableStateFlow(emptyList()) }

/**
 * Customer name input that offers saved names as the shopkeeper types ("t" lists names starting
 * with t), each with what that customer already owes.
 */
@Composable
internal fun CustomerNameField(
    name: String,
    onNameChange: (String) -> Unit,
    customers: List<CustomerSummary>,
    currency: BillCurrency,
    enabled: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false
) {
    val context = LocalContext.current
    val colors = JhotpotTheme.colors
    val focus = remember { FocusRequester() }
    val typedKey = CustomerNames.key(name)
    val suggestions = remember(typedKey, customers) {
        // The exact match is shown below the field as the previous due, not as a suggestion.
        CustomerLedger.suggestions(name, customers, limit = 5).filterNot { it.key == typedKey }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(context.getString(R.string.customer_name)) },
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus)
                .testTag("customer_name_input")
        )
        if (autoFocus) {
            LaunchedEffect(Unit) { focus.requestFocus() }
        }

        if (suggestions.isNotEmpty() && enabled) {
            Surface(
                shape = JhotpotShapes.Input,
                color = colors.secondarySurface,
                border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_suggestions")
            ) {
                Column {
                    suggestions.forEachIndexed { index, customer ->
                        if (index > 0) HorizontalDivider(color = colors.dividerColor)
                        CustomerSuggestionRow(
                            customer = customer,
                            typed = name,
                            currency = currency,
                            onClick = { onNameChange(customer.name) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerSuggestionRow(
    customer: CustomerSummary,
    typed: String,
    currency: BillCurrency,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val colors = JhotpotTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("customer_suggestion_${customer.key}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.Rounded.Person,
            contentDescription = null,
            tint = colors.secondaryText,
            modifier = Modifier.size(JhotpotDimens.IconSmall)
        )
        Text(
            text = highlightMatch(customer.name, typed),
            color = colors.primaryText,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (customer.hasDue) {
                context.getString(R.string.due_amount_small, HisabCalculator.formatCurrency(customer.totalDue, currency))
            } else {
                context.getString(R.string.no_due)
            },
            color = if (customer.hasDue) colors.errorColor else colors.secondaryText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/** Bolds the part of [name] the shopkeeper has typed: its start, or the start of a later word. */
private fun highlightMatch(name: String, typed: String): AnnotatedString {
    val query = CustomerNames.key(typed)
    val lower = name.lowercase(Locale.ROOT)
    val start = when {
        query.isEmpty() || lower.length != name.length -> -1
        lower.startsWith(query) -> 0
        else -> lower.indexOf(" $query").let { if (it < 0) -1 else it + 1 }
    }
    if (start < 0) return AnnotatedString(name)
    return buildAnnotatedString {
        append(name.substring(0, start))
        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
        append(name.substring(start, start + query.length))
        pop()
        append(name.substring(start + query.length))
    }
}
