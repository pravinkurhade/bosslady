package com.example.bosslady.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.bosslady.ui.theme.GoldOnDark
import com.example.bosslady.ui.theme.GoldSoft
import com.example.bosslady.ui.theme.Velvet

@Composable
fun ShopCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        colors = shopCardColors(),
        border = shopCardBorder(),
        elevation = shopCardElevation(),
        content = content,
    )
}

@Composable
fun ShopCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = shopCardColors(selected),
        border = shopCardBorder(selected),
        elevation = shopCardElevation(),
        content = content,
    )
}

@Composable
private fun shopCardColors(selected: Boolean = false) = CardDefaults.cardColors(
    containerColor = when {
        selected && lightPage() -> GoldSoft
        selected -> Color(0xFF1A3329)
        lightPage() -> Color.White
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    },
)

@Composable
private fun shopCardBorder(selected: Boolean = false): BorderStroke {
    val color = when {
        selected && lightPage() -> Velvet
        selected -> GoldOnDark
        lightPage() -> Color(0xFFD9CBB4)
        else -> MaterialTheme.colorScheme.outline
    }
    return BorderStroke(if (selected) 2.dp else 1.dp, color)
}

@Composable
private fun shopCardElevation() = CardDefaults.cardElevation(
    defaultElevation = if (lightPage()) 2.dp else 0.dp,
)

@Composable
private fun lightPage() = MaterialTheme.colorScheme.background.luminance() > 0.5f
