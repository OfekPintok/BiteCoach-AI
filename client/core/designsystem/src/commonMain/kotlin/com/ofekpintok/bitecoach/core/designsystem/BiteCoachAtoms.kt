package com.ofekpintok.bitecoach.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_open_drawer_menu
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_kcal_format
import org.jetbrains.compose.resources.stringResource

@Composable
public fun BiteCoachTopBar(
    title: String,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = BiteCoachColors.SurfaceWhite,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMenuClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = BiteCoachIcons.Menu,
                    contentDescription = stringResource(Res.string.cd_open_drawer_menu),
                    tint = BiteCoachColors.TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = title,
                color = BiteCoachColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
public fun BcCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = BiteCoachColors.SurfaceWhite,
    borderColor: Color = BiteCoachColors.BorderSlate,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
public fun LinearMeter(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = BiteCoachColors.SurfaceSubtle,
    height: Dp = 6.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(clamped)
                .clip(RoundedCornerShape(height / 2))
                .background(color)
        )
    }
}

@Composable
public fun SegmentedHydrationBar(
    totalSegments: Int,
    consumedGlasses: Double,
    modifier: Modifier = Modifier,
    activeColor: Color = BiteCoachColors.HydrationCyan,
    trackColor: Color = BiteCoachColors.SurfaceSubtle
) {
    val safeSegments = totalSegments.coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (index in 0 until safeSegments) {
            val fillFraction = (consumedGlasses - index).coerceIn(0.0, 1.0).toFloat()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(trackColor)
            ) {
                if (fillFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillFraction)
                            .background(activeColor)
                    )
                }
            }
        }
    }
}

@Composable
public fun CalorieRing(
    progress: Float,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    strokeWidth: Dp = 10.dp,
    progressColor: Color = BiteCoachColors.PrimaryEmerald,
    trackColor: Color = BiteCoachColors.SurfaceSubtle
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(strokeWidth / 2)) {
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * clamped,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                color = BiteCoachColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = centerSubtitle,
                color = BiteCoachColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
public fun KcalBadge(
    caloriesText: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(BiteCoachColors.PrimaryEmeraldSurface)
            .border(1.dp, BiteCoachColors.PrimaryEmeraldLight, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(Res.string.unit_kcal_format, caloriesText),
            color = BiteCoachColors.PrimaryEmeraldDark,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
public fun SuggestionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(BiteCoachColors.SurfaceWhite)
            .border(1.dp, BiteCoachColors.BorderSlate, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = BiteCoachColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
public fun EmojiAvatar(
    emoji: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(BiteCoachColors.SurfaceSubtle),
        contentAlignment = Alignment.Center
    ) {
        Text(text = emoji, fontSize = 18.sp)
    }
}

@Composable
public fun ChatBubble(
    text: String,
    isUser: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isUser) BiteCoachColors.PrimaryEmerald else BiteCoachColors.SurfaceWhite
    val textColor = if (isUser) Color.White else BiteCoachColors.TextPrimary
    val shape = if (isUser) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .then(
                if (!isUser) Modifier.border(1.dp, BiteCoachColors.BorderSlate, shape) else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 14.sp
        )
    }
}

@Preview
@Composable
private fun BcCardPreview() {
    BiteCoachTheme {
        BcCard {
            Text("Sample Card Content", color = BiteCoachColors.TextPrimary)
        }
    }
}

@Preview
@Composable
private fun LinearMeterPreview() {
    BiteCoachTheme {
        LinearMeter(progress = 0.65f, color = BiteCoachColors.PrimaryEmerald)
    }
}

@Preview
@Composable
private fun SegmentedHydrationBarPreview() {
    BiteCoachTheme {
        SegmentedHydrationBar(totalSegments = 8, consumedGlasses = 4.5)
    }
}

@Preview
@Composable
private fun CalorieRingPreview() {
    BiteCoachTheme {
        CalorieRing(
            progress = 0.75f,
            centerTitle = "1,850",
            centerSubtitle = "kcal remaining"
        )
    }
}

@Preview
@Composable
private fun KcalBadgePreview() {
    BiteCoachTheme {
        KcalBadge(caloriesText = "450")
    }
}

@Preview
@Composable
private fun SuggestionChipPreview() {
    BiteCoachTheme {
        SuggestionChip(label = "Log Breakfast", onClick = {})
    }
}

@Preview
@Composable
private fun EmojiAvatarPreview() {
    BiteCoachTheme {
        EmojiAvatar(emoji = "🥗")
    }
}

@Preview
@Composable
private fun ChatBubbleUserPreview() {
    BiteCoachTheme {
        ChatBubble(text = "I ate a bowl of oats with blueberries.", isUser = true)
    }
}

@Preview
@Composable
private fun ChatBubbleCoachPreview() {
    BiteCoachTheme {
        ChatBubble(text = "Great choice! That's around 320 kcal with good fiber.", isUser = false)
    }
}

@Preview
@Composable
private fun BiteCoachTopBarPreview() {
    BiteCoachTheme {
        BiteCoachTopBar(
            title = "Dashboard",
            onMenuClick = {}
        )
    }
}
