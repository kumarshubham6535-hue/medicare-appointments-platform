package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppointmentStatus
import com.example.domain.ChecklistCategory
import com.example.domain.FastingWindowInfo
import com.example.domain.ReadinessStatus
import com.example.domain.ReportStatus
import com.example.ui.theme.HeroCaptionTint
import com.example.ui.theme.HeroSubtitleTint
import com.example.ui.theme.MedicareBlueAccent
import com.example.ui.theme.MedicareTealDeep
import com.example.ui.theme.StatusCompletedVisitBg
import com.example.ui.theme.StatusCompletedVisitFg
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoFg
import com.example.ui.theme.StatusNotOpenedBg
import com.example.ui.theme.StatusNotOpenedFg
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPartialFg
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.StatusReadyFg
import com.example.ui.theme.StatusRiskBg
import com.example.ui.theme.StatusRiskFg
import kotlinx.coroutines.delay

enum class VisualBadgeTone {
    COMPLETED,
    PENDING,
    IMPORTANT,
    REQUIRES_ATTENTION,
    INFO
}

@Composable
fun MedicareCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    elevationDp: Dp = 2.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = elevationDp),
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}

@Composable
fun InitialsAvatarCircle(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.primary
) {
    val initials = remember(name) {
        name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "M" }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = contentColor
        )
    }
}

@Composable
fun AnimatedProgressBar(
    percent: Int,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    height: Dp = 8.dp
) {
    val animatedFraction by animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 600),
        label = "progress_bar_fraction"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedFraction)
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(barColor)
        )
    }
}

@Composable
fun StatusBadgePill(
    label: String,
    tone: VisualBadgeTone,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (tone) {
        VisualBadgeTone.COMPLETED -> Triple(StatusReadyBg, StatusReadyFg, Icons.Rounded.CheckCircle)
        VisualBadgeTone.PENDING -> Triple(StatusPartialBg, StatusPartialFg, Icons.Rounded.Schedule)
        VisualBadgeTone.IMPORTANT -> Triple(StatusInfoBg, StatusInfoFg, Icons.Rounded.PriorityHigh)
        VisualBadgeTone.REQUIRES_ATTENTION -> Triple(StatusRiskBg, StatusRiskFg, Icons.Rounded.ErrorOutline)
        VisualBadgeTone.INFO -> Triple(StatusInfoBg, StatusInfoFg, Icons.Rounded.Info)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SampleDataNoticeBanner(
    text: String = "Fictional Sample Data — for demonstration preview only",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = StatusInfoBg,
        border = BorderStroke(1.dp, StatusInfoFg.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Sample data indicator",
                tint = StatusInfoFg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = StatusInfoFg
            )
        }
    }
}

@Composable
fun SafetyBannerCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = "Clinical safety reminder",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.safety_banner_text),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun MedicationConfirmBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = StatusPartialBg,
        border = BorderStroke(1.dp, StatusPartialFg.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Doctor confirmation required",
                tint = StatusPartialFg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.medication_warning_text),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = StatusPartialFg
            )
        }
    }
}

@Composable
fun ReadinessBadge(status: ReadinessStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        ReadinessStatus.READY -> StatusReadyBg to StatusReadyFg
        ReadinessStatus.PARTIALLY_READY -> StatusPartialBg to StatusPartialFg
        ReadinessStatus.AT_RISK -> StatusRiskBg to StatusRiskFg
        ReadinessStatus.NOT_OPENED -> StatusNotOpenedBg to StatusNotOpenedFg
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = fg
            )
        }
    }
}

@Composable
fun BookingStatusBadge(status: AppointmentStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        AppointmentStatus.CONFIRMED -> StatusReadyBg to StatusReadyFg
        AppointmentStatus.PENDING -> StatusPartialBg to StatusPartialFg
        AppointmentStatus.RESCHEDULED -> StatusInfoBg to StatusInfoFg
        AppointmentStatus.COMPLETED -> StatusCompletedVisitBg to StatusCompletedVisitFg
        AppointmentStatus.CANCELLED -> StatusRiskBg to StatusRiskFg
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ReportStatusBadge(status: ReportStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        ReportStatus.AVAILABLE -> StatusReadyBg to StatusReadyFg
        ReportStatus.REVIEWED -> StatusInfoBg to StatusInfoFg
        ReportStatus.PROCESSING -> StatusPartialBg to StatusPartialFg
        ReportStatus.PENDING -> StatusNotOpenedBg to StatusNotOpenedFg
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ReadinessProgressRing(
    percent: Int,
    status: ReadinessStatus,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val animatedSweep by animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100) / 100f) * 360f,
        animationSpec = tween(durationMillis = 650),
        label = "readiness_sweep"
    )
    val ringColor = when (status) {
        ReadinessStatus.READY -> StatusReadyFg
        ReadinessStatus.PARTIALLY_READY -> MaterialTheme.colorScheme.primary
        ReadinessStatus.AT_RISK -> StatusRiskFg
        ReadinessStatus.NOT_OPENED -> MaterialTheme.colorScheme.outline
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = 9.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Ready",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun categoryIcon(category: ChecklistCategory): ImageVector = when (category) {
    ChecklistCategory.FASTING -> Icons.Rounded.Restaurant
    ChecklistCategory.MEDICATION -> Icons.Rounded.Medication
    ChecklistCategory.LABS -> Icons.Rounded.Science
    ChecklistCategory.DOCUMENTS -> Icons.Rounded.Description
    ChecklistCategory.LOGISTICS -> Icons.Rounded.LocalHospital
}

@Composable
fun CategoryIconBadge(
    category: ChecklistCategory,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (category) {
        ChecklistCategory.FASTING -> StatusInfoBg to StatusInfoFg
        ChecklistCategory.MEDICATION -> StatusPartialBg to StatusPartialFg
        ChecklistCategory.LABS -> StatusCompletedVisitBg to StatusCompletedVisitFg
        ChecklistCategory.DOCUMENTS -> StatusReadyBg to StatusReadyFg
        ChecklistCategory.LOGISTICS -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    }
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = categoryIcon(category),
            contentDescription = category.label,
            tint = fg,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun FastingCountdownCard(
    fastingWindow: FastingWindowInfo,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val diffFoodMs = fastingWindow.stopFoodEpochMs - nowMs
    val countdownHeadline = when {
        !fastingWindow.hasFasting -> "No fasting required for this visit"
        diffFoodMs > 0 -> {
            val totalMins = (diffFoodMs / 60_000L).coerceAtLeast(1)
            val hrs = totalMins / 60
            val mins = totalMins % 60
            "You can eat for ${hrs}h ${mins}m more"
        }
        else -> "Fasting window is now active — no solid food"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MedicareTealDeep,
                            MedicareBlueAccent
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = "Fasting countdown",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "FASTING WINDOW",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = HeroCaptionTint
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = countdownHeadline,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                if (fastingWindow.hasFasting) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Stop Food",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HeroCaptionTint
                                )
                                Text(
                                    text = fastingWindow.formattedStopFood,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Water Until",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HeroCaptionTint
                                )
                                Text(
                                    text = fastingWindow.formattedStopWater,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
                if (fastingWindow.fastingNote.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = fastingWindow.fastingNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = HeroSubtitleTint
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacyConsentFooter(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Privacy notice",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.privacy_consent_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
