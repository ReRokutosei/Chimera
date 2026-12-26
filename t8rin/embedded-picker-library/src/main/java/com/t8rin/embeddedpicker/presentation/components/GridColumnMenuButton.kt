package com.t8rin.embeddedpicker.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.t8rin.embeddedpicker.R

private val ColumnOptions = listOf(0, 2, 3, 4, 5, 6)

@Composable
fun GridColumnMenuButton(
    currentColumns: Int,
    onSelectColumns: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_grid_view),
                contentDescription = stringResource(R.string.grid_columns)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            ColumnOptions.forEach { option ->
                val label = if (option == 0) {
                    stringResource(R.string.grid_columns_auto)
                } else {
                    stringResource(R.string.grid_columns_count, option)
                }
                DropdownMenuItem(
                    text = { Text(label) },
                    trailingIcon = if (currentColumns == option) {
                        {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_check),
                                contentDescription = null
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        onSelectColumns(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
