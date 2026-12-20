package com.skydive.ai.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skydive.ai.model.ProviderStatus

@Composable
fun StatusChip(status: ProviderStatus) {
    val (color, label) = when (status) {
        ProviderStatus.READY -> Color(0xFF4CAF50) to "Ready"
        ProviderStatus.NO_KEY -> Color(0xFF8A93A3) to "No key"
        ProviderStatus.DISABLED -> Color(0xFF5A6373) to "Off"
        ProviderStatus.COOLDOWN -> Color(0xFFFFA726) to "Cooldown"
        ProviderStatus.QUOTA -> Color(0xFFEF5350) to "Quota"
        ProviderStatus.ERROR -> Color(0xFFEF5350) to "Error"
    }
    Surface(color = color.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
        Text(
            label,
            color = color,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun FreeBadge() {
    Surface(color = Color(0xFF4CAF50).copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
        Text(
            "FREE",
            color = Color(0xFF7BD88A),
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

fun mb(bytes: Long): String = "${bytes / 1_000_000L} MB"
