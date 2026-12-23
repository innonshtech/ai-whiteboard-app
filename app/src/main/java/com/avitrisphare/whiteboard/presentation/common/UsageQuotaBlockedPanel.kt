package com.avitrisphare.whiteboard.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.avitrisphare.whiteboard.R
import com.avitrisphare.whiteboard.data.remote.SchoolUsageWallet
import com.avitrisphare.whiteboard.data.remote.UsageQuotaKind
import com.avitrisphare.whiteboard.presentation.aiteacher.AiPanelSurface
import com.avitrisphare.whiteboard.presentation.aiteacher.AiPanelWidth

@Composable
fun UsageQuotaBlockedPanel(
    kind: UsageQuotaKind,
    wallet: SchoolUsageWallet?,
    isDark: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val planLabel = wallet?.usagePlanName?.takeIf { it.isNotBlank() }
        ?: wallet?.usagePlanId?.replaceFirstChar { it.uppercase() }
        ?: stringResource(R.string.usage_quota_plan_unknown)

    val title = when (kind) {
        UsageQuotaKind.AI -> stringResource(R.string.usage_quota_ai_title)
        UsageQuotaKind.WEBRTC -> stringResource(R.string.usage_quota_webrtc_title)
    }
    val body = when (kind) {
        UsageQuotaKind.AI -> stringResource(R.string.usage_quota_ai_body)
        UsageQuotaKind.WEBRTC -> stringResource(R.string.usage_quota_webrtc_body)
    }

    AiPanelSurface(isDark = isDark, maxWidth = AiPanelWidth, modifier = modifier) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(onClick = onDismiss) {
                    Text(stringResource(R.string.usage_quota_close))
                }
            }

            BoxIcon(kind = kind)

            Text(
                title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                textAlign = TextAlign.Center,
            )

            Text(
                body,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                textAlign = TextAlign.Center,
            )

            if (wallet != null && !wallet.unrestricted) {
                UsageMeterCard(
                    isDark = isDark,
                    planLabel = planLabel,
                    kind = kind,
                    wallet = wallet,
                )
            }

            Text(
                stringResource(R.string.usage_quota_contact_admin),
                fontSize = 13.sp,
                color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onRefresh,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D61F2)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.usage_quota_refresh))
            }
        }
    }
}

/** Full-screen scrim with the shared quota panel — use when AI tools open outside the AI Teacher FAB. */
@Composable
fun UsageQuotaAiGate(
    visible: Boolean,
    blocked: Boolean,
    wallet: SchoolUsageWallet?,
    isDark: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible || !blocked) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        ) {
            UsageQuotaBlockedPanel(
                kind = UsageQuotaKind.AI,
                wallet = wallet,
                isDark = isDark,
                onRefresh = onRefresh,
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun BoxIcon(kind: UsageQuotaKind) {
    val brush = Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFDC2626)))
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .size(72.dp)
            .background(brush, CircleShape)
            .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = when (kind) {
                UsageQuotaKind.AI -> Icons.Default.Block
                UsageQuotaKind.WEBRTC -> Icons.Default.VideocamOff
            },
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(36.dp),
        )
    }
}

@Composable
private fun UsageMeterCard(
    isDark: Boolean,
    planLabel: String,
    kind: UsageQuotaKind,
    wallet: SchoolUsageWallet,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC), shape)
            .border(1.dp, if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.usage_quota_plan_label, planLabel),
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B),
        )
        when (kind) {
            UsageQuotaKind.AI -> MeterRow(
                label = stringResource(R.string.usage_quota_ai_tokens_remaining),
                value = wallet.aiTokensRemaining.toString(),
                exhausted = wallet.aiBlocked,
                isDark = isDark,
            )
            UsageQuotaKind.WEBRTC -> MeterRow(
                label = stringResource(R.string.usage_quota_webrtc_minutes_remaining),
                value = wallet.webrtcMinutesRemaining.toString(),
                exhausted = wallet.webrtcBlocked,
                isDark = isDark,
            )
        }
    }
}

@Composable
private fun MeterRow(label: String, value: String, exhausted: Boolean, isDark: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B))
        Text(
            value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (exhausted) Color(0xFFDC2626) else Color(0xFF047857),
        )
    }
}