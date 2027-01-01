package com.gpaytracker.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.gpaytracker.data.model.ExpenseCategory
import com.gpaytracker.ui.theme.visuals

fun ExpenseCategory.icon(): ImageVector = when (this) {
    ExpenseCategory.FOOD -> Icons.Rounded.Restaurant
    ExpenseCategory.TRAVEL -> Icons.Rounded.DirectionsTransit
    ExpenseCategory.DAILY_EXPENSE -> Icons.Rounded.ShoppingBag
    ExpenseCategory.OTHERS -> Icons.Rounded.Category
}

@Composable
fun ExpenseCategory.containerColor(): Color {
    val visuals = visuals()
    return if (isSystemInDarkTheme()) visuals.containerDark else visuals.containerLight
}

@Composable
fun ExpenseCategory.contentColor(): Color {
    val visuals = visuals()
    return if (isSystemInDarkTheme()) visuals.contentDark else visuals.contentLight
}
