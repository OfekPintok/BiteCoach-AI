package com.ofekpintok.bitecoach.feature.stats.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_mon
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_tue
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_wed
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_thu
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_fri
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_sat
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_sun
import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import com.ofekpintok.bitecoach.feature.stats.presentation.ChartPointUi
import com.ofekpintok.bitecoach.feature.stats.presentation.ChartUiModel
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max

@Composable
public fun StatsChart(
    chart: ChartUiModel,
    range: StatsRange,
    metric: StatsMetric,
    modifier: Modifier = Modifier,
) {
    val metricColor = remember(metric) {
        when (metric) {
            StatsMetric.CALORIES -> BiteCoachColors.PrimaryEmerald
            StatsMetric.PROTEIN -> BiteCoachColors.MacroProteinBlue
            StatsMetric.CARBS -> BiteCoachColors.MacroCarbsAmber
            StatsMetric.FAT -> BiteCoachColors.MacroFatRose
            StatsMetric.WATER -> BiteCoachColors.HydrationCyan
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        when (range) {
            StatsRange.SEVEN_DAYS -> SevenDaysBarChart(
                points = chart.points,
                goalValue = chart.goalValue,
                color = metricColor,
                unit = chart.unit,
            )
            StatsRange.THIRTY_DAYS -> ThirtyDaysAreaChart(
                points = chart.points,
                goalValue = chart.goalValue,
                color = metricColor,
                unit = chart.unit,
            )
        }
    }
}

@Composable
private fun SevenDaysBarChart(
    points: List<ChartPointUi>,
    goalValue: Double,
    color: Color,
    unit: String,
) {
    val maxValue = remember(points, goalValue) {
        val maxPoint = points.maxOfOrNull { it.value } ?: 0.0
        max(max(maxPoint, goalValue) * 1.15, 1.0)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val canvasWidth = size.width
                val canvasHeight = size.height

                // Draw goal line if goalValue > 0
                if (goalValue > 0.0) {
                    val goalY = (canvasHeight * (1f - (goalValue / maxValue).toFloat())).coerceIn(0f, canvasHeight)
                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.8f),
                        start = Offset(0f, goalY),
                        end = Offset(canvasWidth, goalY),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                    )
                }

                // Draw vertical bars
                val barCount = points.size.coerceAtLeast(1)
                val totalSlotWidth = canvasWidth / barCount
                val barWidth = (totalSlotWidth * 0.45f).coerceIn(12.dp.toPx(), 32.dp.toPx())

                points.forEachIndexed { index, point ->
                    val barHeight = ((point.value / maxValue).toFloat() * canvasHeight).coerceIn(0f, canvasHeight)
                    val left = index * totalSlotWidth + (totalSlotWidth - barWidth) / 2f
                    val top = canvasHeight - barHeight

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(color, color.copy(alpha = 0.75f)),
                            startY = top,
                            endY = canvasHeight,
                        ),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }
        }

        // Horizontal bottom label row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            points.forEach { point ->
                val displayLabel = when (point.dayOfWeek) {
                    DayOfWeek.MONDAY -> stringResource(Res.string.day_short_mon)
                    DayOfWeek.TUESDAY -> stringResource(Res.string.day_short_tue)
                    DayOfWeek.WEDNESDAY -> stringResource(Res.string.day_short_wed)
                    DayOfWeek.THURSDAY -> stringResource(Res.string.day_short_thu)
                    DayOfWeek.FRIDAY -> stringResource(Res.string.day_short_fri)
                    DayOfWeek.SATURDAY -> stringResource(Res.string.day_short_sat)
                    DayOfWeek.SUNDAY -> stringResource(Res.string.day_short_sun)
                    null -> point.label
                }
                Text(
                    text = displayLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = BiteCoachColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ThirtyDaysAreaChart(
    points: List<ChartPointUi>,
    goalValue: Double,
    color: Color,
    unit: String,
) {
    val maxValue = remember(points, goalValue) {
        val maxPoint = points.maxOfOrNull { it.value } ?: 0.0
        max(max(maxPoint, goalValue) * 1.15, 1.0)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val canvasWidth = size.width
                val canvasHeight = size.height

                if (goalValue > 0.0) {
                    val goalY = (canvasHeight * (1f - (goalValue / maxValue).toFloat())).coerceIn(0f, canvasHeight)
                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.8f),
                        start = Offset(0f, goalY),
                        end = Offset(canvasWidth, goalY),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                    )
                }

                if (points.size < 2) return@Canvas

                val stepX = canvasWidth / (points.size - 1)
                val strokePath = Path()
                val fillPath = Path()

                val firstX = 0f
                val firstY = (canvasHeight * (1f - (points[0].value / maxValue).toFloat())).coerceIn(0f, canvasHeight)

                strokePath.moveTo(firstX, firstY)
                fillPath.moveTo(firstX, canvasHeight)
                fillPath.lineTo(firstX, firstY)

                for (i in 0 until points.size - 1) {
                    val currentX = i * stepX
                    val currentY = (canvasHeight * (1f - (points[i].value / maxValue).toFloat())).coerceIn(0f, canvasHeight)
                    val nextX = (i + 1) * stepX
                    val nextY = (canvasHeight * (1f - (points[i + 1].value / maxValue).toFloat())).coerceIn(0f, canvasHeight)

                    val controlPointX1 = currentX + (nextX - currentX) / 2f
                    val controlPointX2 = controlPointX1

                    strokePath.cubicTo(
                        x1 = controlPointX1,
                        y1 = currentY,
                        x2 = controlPointX2,
                        y2 = nextY,
                        x3 = nextX,
                        y3 = nextY,
                    )
                    fillPath.cubicTo(
                        x1 = controlPointX1,
                        y1 = currentY,
                        x2 = controlPointX2,
                        y2 = nextY,
                        x3 = nextX,
                        y3 = nextY,
                    )
                }

                val lastX = (points.size - 1) * stepX
                fillPath.lineTo(lastX, canvasHeight)
                fillPath.close()

                // Draw filled gradient area
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0.02f)),
                        startY = 0f,
                        endY = canvasHeight,
                    ),
                )

                // Draw curve stroke
                drawPath(
                    path = strokePath,
                    color = color,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Subdued date marks for 30 days
        if (points.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = points.first().label,
                    fontSize = 11.sp,
                    color = BiteCoachColors.TextSecondary,
                )
                if (points.size > 2) {
                    Text(
                        text = points[points.size / 2].label,
                        fontSize = 11.sp,
                        color = BiteCoachColors.TextSecondary,
                    )
                }
                Text(
                    text = points.last().label,
                    fontSize = 11.sp,
                    color = BiteCoachColors.TextSecondary,
                )
            }
        }
    }
}
