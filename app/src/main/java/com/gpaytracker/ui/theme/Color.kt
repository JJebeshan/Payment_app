package com.gpaytracker.ui.theme

import androidx.compose.ui.graphics.Color
import com.gpaytracker.data.model.ExpenseCategory

// Brand palette (Emerald fintech accent)
val EmeraldPrimary = Color(0xFF006B5E)
val EmeraldOnPrimary = Color(0xFFFFFFFF)
val EmeraldPrimaryContainer = Color(0xFFCFF2EA)
val EmeraldOnPrimaryContainer = Color(0xFF00201B)

val SlateSecondary = Color(0xFF4A635E)
val SlateOnSecondary = Color(0xFFFFFFFF)
val SlateSecondaryContainer = Color(0xFFCCE8E2)
val SlateOnSecondaryContainer = Color(0xFF06201B)

val LightBackground = Color(0xFFF5F7F6)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEDF2F0)
val LightOnSurface = Color(0xFF101828)
val LightOnSurfaceVariant = Color(0xFF52605C)
val LightOutline = Color(0xFFD0DBD7)

val DarkPrimary = Color(0xFF5EEAD4)
val DarkOnPrimary = Color(0xFF003730)
val DarkPrimaryContainer = Color(0xFF005046)
val DarkOnPrimaryContainer = Color(0xFFCFF2EA)

val DarkBackground = Color(0xFF0C1211)
val DarkSurface = Color(0xFF141C1A)
val DarkSurfaceVariant = Color(0xFF1E2926)
val DarkOnSurface = Color(0xFFEBF2F0)
val DarkOnSurfaceVariant = Color(0xFFA3B3AE)
val DarkOutline = Color(0xFF2D3B37)

// Category accent colors
data class CategoryVisuals(
    val accent: Color,
    val containerLight: Color,
    val contentLight: Color,
    val containerDark: Color,
    val contentDark: Color
)

fun ExpenseCategory.visuals(): CategoryVisuals = when (this) {
    ExpenseCategory.FOOD -> CategoryVisuals(
        accent = Color(0xFFF59E0B),
        containerLight = Color(0xFFFFF3E0),
        contentLight = Color(0xFFB45309),
        containerDark = Color(0xFF3E240B),
        contentDark = Color(0xFFFCD34D)
    )
    ExpenseCategory.TRAVEL -> CategoryVisuals(
        accent = Color(0xFF0EA5E9),
        containerLight = Color(0xFFE0F2FE),
        contentLight = Color(0xFF0369A1),
        containerDark = Color(0xFF0C2D48),
        contentDark = Color(0xFF7DD3FC)
    )
    ExpenseCategory.DAILY_EXPENSE -> CategoryVisuals(
        accent = Color(0xFF10B981),
        containerLight = Color(0xFFDCFCE7),
        contentLight = Color(0xFF15803D),
        containerDark = Color(0xFF0A3321),
        contentDark = Color(0xFF6EE7B7)
    )
    ExpenseCategory.OTHERS -> CategoryVisuals(
        accent = Color(0xFF8B5CF6),
        containerLight = Color(0xFFF3E8FF),
        contentLight = Color(0xFF7E22CE),
        containerDark = Color(0xFF2B1845),
        contentDark = Color(0xFFD8B4FE)
    )
}
