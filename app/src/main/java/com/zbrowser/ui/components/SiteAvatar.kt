package com.zbrowser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SITE_COLORS = mapOf(
    "youtube.com" to Color(0xFFE62117),
    "google.com" to Color(0xFF4285F4),
    "wikipedia.org" to Color(0xFF3A3F47),
    "reddit.com" to Color(0xFFFF4500),
    "twitch.tv" to Color(0xFF9146FF),
    "archive.org" to Color(0xFF2C2C2C),
)

private val FALLBACK_COLORS = listOf(
    Color(0xFFE53935),
    Color(0xFFD81B60),
    Color(0xFF8E24AA),
    Color(0xFF5E35B1),
    Color(0xFF3949AB),
    Color(0xFF00897B),
    Color(0xFF6D4C41),
    Color(0xFF546E7A),
)

private fun colorFor(host: String): Color =
    SITE_COLORS.entries.firstOrNull { host == it.key || host.endsWith("." + it.key) }?.value
        ?: FALLBACK_COLORS[Math.floorMod(host.hashCode(), FALLBACK_COLORS.size)]

@Composable
fun SiteAvatar(host: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .background(colorFor(host), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = host.firstOrNull()?.uppercase() ?: "N",
            color = Color.White,
            style = TextStyle(fontSize = (size.value / 2).sp, fontWeight = FontWeight.Bold),
        )
    }
}
