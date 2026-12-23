package com.avitrisphare.whiteboard.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.R
import com.avitrisphare.whiteboard.presentation.entry.licenseExpiryReminder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun LicenseExpiryReminderBanner(
    expiresAt: String?,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(expiresAt) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(60_000L)
        }
    }

    val reminder = licenseExpiryReminder(
        expiresAt = expiresAt,
        now = Instant.ofEpochMilli(nowMillis)
    ) ?: return

    val urgent = reminder.daysRemaining <= 3
    val background = if (urgent) Color(0xFFFEF2F2) else Color(0xFFFFFBEB)
    val border = if (urgent) Color(0xFFFECACA) else Color(0xFFFDE68A)
    val accent = if (urgent) Color(0xFFB91C1C) else Color(0xFFB45309)
    val titleColor = if (urgent) Color(0xFF7F1D1D) else Color(0xFF92400E)
    val bodyColor = if (urgent) Color(0xFF991B1B) else Color(0xFFA16207)
    val expiryLabel = remember(reminder.expiresAt) {
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
            .withZone(ZoneId.systemDefault())
            .format(reminder.expiresAt)
    }
    val title = when (reminder.daysRemaining) {
        0 -> stringResource(R.string.license_expiry_banner_today)
        1 -> stringResource(R.string.license_expiry_banner_one_day)
        else -> stringResource(R.string.license_expiry_banner_days, reminder.daysRemaining)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compact) 12.dp else 16.dp))
            .background(background)
            .border(1.dp, border, RoundedCornerShape(if (compact) 12.dp else 16.dp))
            .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = if (compact) 8.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 32.dp else 40.dp)
                .clip(CircleShape)
                .background(if (urgent) Color(0xFFFEE2E2) else Color(0xFFFEF3C7)),
            contentAlignment = Alignment.Center
        ) {
            if (reminder.daysRemaining == 0) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(if (compact) 16.dp else 20.dp)
                )
            } else {
                Text(
                    text = reminder.daysRemaining.toString(),
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 14.sp else 16.sp
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = titleColor,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 13.sp else 15.sp
            )
            Text(
                text = stringResource(R.string.license_expiry_banner_body, expiryLabel),
                color = bodyColor,
                fontSize = if (compact) 11.sp else 12.sp
            )
        }
    }
}
