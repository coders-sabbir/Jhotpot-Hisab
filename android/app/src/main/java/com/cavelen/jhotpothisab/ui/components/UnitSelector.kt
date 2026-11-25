package com.cavelen.jhotpothisab.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.ui.theme.JhotpotDimens
import com.cavelen.jhotpothisab.ui.theme.JhotpotShapes
import com.cavelen.jhotpothisab.ui.theme.JhotpotTheme

@Composable
fun UnitSelector(
    selectedUnit: UnitType,
    onSelectUnit: (UnitType) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 48.dp
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = JhotpotTheme.colors
    // Resolve labels in the screen's app language before entering the popup.
    val unitLabels = UnitType.entries.associateWith { stringResource(it.labelRes()) }

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.unit_label),
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(JhotpotDimens.SpaceXs))
        Box {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .clickable { expanded = true }
                    .testTag("unit_selector"),
                shape = JhotpotShapes.Input,
                color = colors.cardSurface,
                border = BorderStroke(JhotpotDimens.BorderWidth, colors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = minHeight)
                        .padding(horizontal = 10.dp, vertical = JhotpotDimens.SpaceSm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = unitLabels.getValue(selectedUnit),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("selected_unit_text")
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = stringResource(R.string.unit_label),
                        tint = colors.secondaryText,
                        modifier = Modifier.size(JhotpotDimens.IconMedium)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(colors.cardSurface)
            ) {
                unitLabels.forEach { (entry, label) ->
                    val isSelected = entry == selectedUnit
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = label,
                                color = if (isSelected) colors.highlightText else colors.primaryText,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelectUnit(entry)
                        },
                        modifier = Modifier.testTag("unit_option_${entry.name}")
                    )
                }
            }
        }
    }
}
