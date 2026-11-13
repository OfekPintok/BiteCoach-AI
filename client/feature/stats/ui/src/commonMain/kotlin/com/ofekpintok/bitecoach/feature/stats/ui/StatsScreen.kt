package com.ofekpintok.bitecoach.feature.stats.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BcCard
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.LocalTopBarHeight
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.action_retry
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_badge_calorie_3d_desc
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_badge_calorie_3d_title
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_badge_progress_format
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_badge_streak_7d_desc
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_badge_streak_7d_title
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_badge_unlocked_label
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_badge_water_5d_desc
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_badge_water_5d_title
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_badges_header
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_daily_average
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_empty_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_empty_title
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_goal_line_label
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_metric_calories
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_metric_carbs
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_metric_fat
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_metric_protein
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_metric_water
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_range_30d
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_range_7d
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_fri
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_mon
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_sat
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_sun
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_thu
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_tue
import com.ofekpintok.bitecoach.core.designsystem.resources.day_short_wed
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_activity_strip_title
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_streak_best_count
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_streak_bronze_title
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_streak_days_count
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_streak_gold_title
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_streak_silver_title
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_streaks_header
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_grams
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_kcal
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_ml
import com.ofekpintok.bitecoach.feature.stats.domain.StatsMetric
import com.ofekpintok.bitecoach.feature.stats.domain.StatsRange
import com.ofekpintok.bitecoach.feature.stats.domain.StreakTier
import com.ofekpintok.bitecoach.feature.stats.presentation.BadgeUiModel
import com.ofekpintok.bitecoach.feature.stats.presentation.DayActivityUi
import com.ofekpintok.bitecoach.feature.stats.presentation.StatsAction
import com.ofekpintok.bitecoach.feature.stats.presentation.StatsUiState
import com.ofekpintok.bitecoach.feature.stats.presentation.StreakCardUi
import com.ofekpintok.bitecoach.feature.stats.presentation.StreaksUiModel
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun StatsScreen(
    state: StatsUiState,
    onAction: (StatsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onAction(StatsAction.Refresh) },
        modifier = modifier.fillMaxSize(),
    ) {
        val topBarHeight = LocalTopBarHeight.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = topBarHeight + 16.dp,
                    bottom = 16.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 7-Day Activity Strip
            if (state.activityStrip.isNotEmpty()) {
                ActivityStripCard(activityStrip = state.activityStrip)
            }

            // Streaks Overview Cards
            val streaks = state.streaks
            if (streaks != null) {
                StreaksOverviewCards(streaks = streaks)
            }

            // Timeframe Segmented Switch
            TimeframeToggle(
                selectedRange = state.selectedRange,
                onSelectRange = { onAction(StatsAction.SelectRange(it)) },
            )

            // Metric Filter Chips Row
            MetricFilterChips(
                selectedMetric = state.selectedMetric,
                onSelectMetric = { onAction(StatsAction.SelectMetric(it)) },
            )

            // Main Content Area
            val errorMessage = state.errorMessage
            when {
                state.isLoading -> {
                    LoadingChartPlaceholder()
                }
                errorMessage != null && state.chart == null -> {
                    ErrorStateCard(
                        message = errorMessage,
                        onRetry = { onAction(StatsAction.Refresh) },
                    )
                }
                state.chart != null -> {
                    TrendsCard(
                        state = state,
                    )
                }
            }

            // Achievements / Badges Section
            if (state.badges.isNotEmpty()) {
                BadgesSection(badges = state.badges)
            }
        }
    }
}

@Composable
private fun TimeframeToggle(
    selectedRange: StatsRange,
    onSelectRange: (StatsRange) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BiteCoachColors.SurfaceSubtle)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TimeframeOption(
            text = stringResource(Res.string.stats_range_7d),
            isSelected = selectedRange == StatsRange.SEVEN_DAYS,
            onClick = { onSelectRange(StatsRange.SEVEN_DAYS) },
            modifier = Modifier.weight(1f),
        )
        TimeframeOption(
            text = stringResource(Res.string.stats_range_30d),
            isSelected = selectedRange == StatsRange.THIRTY_DAYS,
            onClick = { onSelectRange(StatsRange.THIRTY_DAYS) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TimeframeOption(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) BiteCoachColors.SurfaceWhite else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) BiteCoachColors.TextPrimary else BiteCoachColors.TextSecondary,
        )
    }
}

@Composable
private fun MetricFilterChips(
    selectedMetric: StatsMetric,
    onSelectMetric: (StatsMetric) -> Unit,
) {
    val metrics = listOf(
        StatsMetric.CALORIES to Res.string.stats_metric_calories,
        StatsMetric.PROTEIN to Res.string.stats_metric_protein,
        StatsMetric.CARBS to Res.string.stats_metric_carbs,
        StatsMetric.FAT to Res.string.stats_metric_fat,
        StatsMetric.WATER to Res.string.stats_metric_water,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        metrics.forEach { (metric, labelRes) ->
            val isSelected = selectedMetric == metric
            val chipBg = if (isSelected) BiteCoachColors.PrimaryEmeraldLight else BiteCoachColors.SurfaceWhite
            val chipBorder = if (isSelected) BiteCoachColors.PrimaryEmerald else BiteCoachColors.BorderSlate
            val chipText = if (isSelected) BiteCoachColors.PrimaryEmeraldDark else BiteCoachColors.TextSecondary

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(chipBg)
                    .border(1.dp, chipBorder, CircleShape)
                    .clickable { onSelectMetric(metric) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(labelRes),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = chipText,
                )
            }
        }
    }
}

@Composable
private fun TrendsCard(
    state: StatsUiState,
) {
    val chart = state.chart ?: return
    val metricName = when (state.selectedMetric) {
        StatsMetric.CALORIES -> stringResource(Res.string.stats_metric_calories)
        StatsMetric.PROTEIN -> stringResource(Res.string.stats_metric_protein)
        StatsMetric.CARBS -> stringResource(Res.string.stats_metric_carbs)
        StatsMetric.FAT -> stringResource(Res.string.stats_metric_fat)
        StatsMetric.WATER -> stringResource(Res.string.stats_metric_water)
    }

    val unitStr = when (state.selectedMetric) {
        StatsMetric.CALORIES -> stringResource(Res.string.unit_kcal)
        StatsMetric.PROTEIN, StatsMetric.CARBS, StatsMetric.FAT -> stringResource(Res.string.unit_grams)
        StatsMetric.WATER -> stringResource(Res.string.unit_ml)
    }

    val dailyAvg = remember(chart.points) {
        if (chart.points.isEmpty()) 0
        else (chart.points.map { it.value }.average()).toInt()
    }

    BcCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = metricName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = BiteCoachColors.TextPrimary,
                    )
                    Text(
                        text = stringResource(Res.string.stats_daily_average, "$dailyAvg", unitStr),
                        fontSize = 12.sp,
                        color = BiteCoachColors.TextSecondary,
                    )
                }

                if (chart.goalValue > 0.0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BiteCoachColors.SurfaceSubtle)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.stats_goal_line_label, "${chart.goalValue.toInt()}", unitStr),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BiteCoachColors.TextSecondary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (chart.points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(Res.string.stats_empty_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BiteCoachColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(Res.string.stats_empty_subtitle),
                            fontSize = 12.sp,
                            color = BiteCoachColors.TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                StatsChart(
                    chart = chart,
                    range = state.selectedRange,
                    metric = state.selectedMetric,
                )
            }
        }
    }
}

@Composable
private fun LoadingChartPlaceholder() {
    BcCard(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                color = BiteCoachColors.PrimaryEmerald,
                strokeWidth = 3.dp,
            )
        }
    }
}

@Composable
private fun ErrorStateCard(
    message: String,
    onRetry: () -> Unit,
) {
    BcCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = message,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = BiteCoachColors.ErrorRed,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BiteCoachColors.PrimaryEmerald,
                ),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(text = stringResource(Res.string.action_retry))
            }
        }
    }
}

@Composable
private fun ActivityStripCard(
    activityStrip: List<DayActivityUi>,
) {
    BcCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(Res.string.stats_activity_strip_title),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = BiteCoachColors.TextSecondary,
                letterSpacing = 1.sp,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                activityStrip.forEach { day ->
                    val dayName = when (day.dayOfWeek) {
                        DayOfWeek.MONDAY -> stringResource(Res.string.day_short_mon)
                        DayOfWeek.TUESDAY -> stringResource(Res.string.day_short_tue)
                        DayOfWeek.WEDNESDAY -> stringResource(Res.string.day_short_wed)
                        DayOfWeek.THURSDAY -> stringResource(Res.string.day_short_thu)
                        DayOfWeek.FRIDAY -> stringResource(Res.string.day_short_fri)
                        DayOfWeek.SATURDAY -> stringResource(Res.string.day_short_sat)
                        DayOfWeek.SUNDAY -> stringResource(Res.string.day_short_sun)
                        null -> day.dateIso.takeLast(2)
                    }

                    val tierColor = when (day.highestTier) {
                        StreakTier.GOLD -> BiteCoachColors.StreakGold
                        StreakTier.SILVER -> BiteCoachColors.StreakSilver
                        StreakTier.BRONZE -> BiteCoachColors.StreakBronze
                        StreakTier.NONE -> BiteCoachColors.TextMuted.copy(alpha = 0.3f)
                    }

                    val isToday = day.isToday
                    val containerModifier = if (isToday) {
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, BiteCoachColors.PrimaryEmerald, RoundedCornerShape(10.dp))
                            .background(BiteCoachColors.PrimaryEmeraldSurface)
                            .padding(vertical = 8.dp, horizontal = 2.dp)
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(BiteCoachColors.SurfaceSubtle)
                            .padding(vertical = 8.dp, horizontal = 2.dp)
                    }

                    Column(
                        modifier = containerModifier.weight(1f).padding(horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = dayName,
                            fontSize = 10.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (isToday) BiteCoachColors.PrimaryEmeraldDark else BiteCoachColors.TextSecondary,
                        )
                        Text(
                            text = "${day.dayOfMonth}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isToday) BiteCoachColors.PrimaryEmeraldDark else BiteCoachColors.TextPrimary,
                        )
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(tierColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreaksOverviewCards(
    streaks: StreaksUiModel,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.stats_streaks_header),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = BiteCoachColors.TextSecondary,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StreakTile(
                title = stringResource(Res.string.stats_streak_gold_title),
                emoji = "🔥",
                card = streaks.gold,
                accentColor = BiteCoachColors.StreakGold,
                modifier = Modifier.weight(1f),
            )
            StreakTile(
                title = stringResource(Res.string.stats_streak_silver_title),
                emoji = "💧",
                card = streaks.silver,
                accentColor = BiteCoachColors.StreakSilver,
                modifier = Modifier.weight(1f),
            )
            StreakTile(
                title = stringResource(Res.string.stats_streak_bronze_title),
                emoji = "⚡",
                card = streaks.bronze,
                accentColor = BiteCoachColors.StreakBronze,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StreakTile(
    title: String,
    emoji: String,
    card: StreakCardUi,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    BcCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = emoji,
                    fontSize = 18.sp,
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }

            Text(
                text = stringResource(Res.string.stats_streak_days_count, card.currentStreakDays),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = BiteCoachColors.TextPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = BiteCoachColors.TextSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.stats_streak_best_count, card.bestStreakDays),
                    fontSize = 10.sp,
                    color = BiteCoachColors.TextMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (card.isTodayCompleted) "✓" else "⏳",
                    fontSize = 10.sp,
                    color = if (card.isTodayCompleted) BiteCoachColors.PrimaryEmerald else BiteCoachColors.TextMuted,
                )
            }
        }
    }
}

@Composable
private fun BadgesSection(
    badges: List<BadgeUiModel>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.stats_badges_header),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = BiteCoachColors.TextSecondary,
            letterSpacing = 1.sp,
        )

        badges.forEach { badge ->
            MetallicPillBadge(badge = badge)
        }
    }
}

@Composable
private fun localizedBadgeTitle(badge: BadgeUiModel): String = when (badge.id) {
    "streak_7d" -> stringResource(Res.string.stats_badge_streak_7d_title)
    "water_5d" -> stringResource(Res.string.stats_badge_water_5d_title)
    "calorie_3d" -> stringResource(Res.string.stats_badge_calorie_3d_title)
    else -> badge.title
}

@Composable
private fun localizedBadgeDescription(badge: BadgeUiModel): String = when (badge.id) {
    "streak_7d" -> stringResource(Res.string.stats_badge_streak_7d_desc)
    "water_5d" -> stringResource(Res.string.stats_badge_water_5d_desc)
    "calorie_3d" -> stringResource(Res.string.stats_badge_calorie_3d_desc)
    else -> badge.description
}

@Composable
private fun MetallicPillBadge(
    badge: BadgeUiModel,
    modifier: Modifier = Modifier,
) {
    val tierGradient = remember(badge.tier) {
        when (badge.tier) {
            StreakTier.GOLD -> Brush.horizontalGradient(
                listOf(
                    Color(0xFFFFDF00),
                    Color(0xFFD4AF37),
                    Color(0xFFF59E0B),
                    Color(0xFFFFE57F),
                )
            )
            StreakTier.SILVER -> Brush.horizontalGradient(
                listOf(
                    Color(0xFFE2E8F0),
                    Color(0xFF94A3B8),
                    Color(0xFFCBD5E1),
                    Color(0xFFF1F5F9),
                )
            )
            StreakTier.BRONZE -> Brush.horizontalGradient(
                listOf(
                    Color(0xFFD97706),
                    Color(0xFFB45309),
                    Color(0xFF78350F),
                    Color(0xFFFBBF24),
                )
            )
            StreakTier.NONE -> Brush.horizontalGradient(
                listOf(
                    BiteCoachColors.BorderSlate,
                    BiteCoachColors.BorderSlate,
                )
            )
        }
    }

    val alphaModifier = if (badge.isUnlocked) Modifier else Modifier.alpha(0.5f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(alphaModifier)
            .clip(RoundedCornerShape(16.dp))
            .background(BiteCoachColors.SurfaceWhite)
            .border(
                border = BorderStroke(1.5.dp, tierGradient),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Flame Icon with metallic circle
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tierGradient),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "🔥",
                    fontSize = 20.sp,
                )
            }

            // Title, Description and Progress bar
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = localizedBadgeTitle(badge),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BiteCoachColors.TextPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = localizedBadgeDescription(badge),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = BiteCoachColors.TextSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                if (!badge.isUnlocked) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(BiteCoachColors.SurfaceSubtle),
                    ) {
                        val progressFraction = badge.progressPercent.coerceIn(0f, 1f)
                        if (progressFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(tierGradient),
                            )
                        }
                    }
                }
            }

            // Unlocked pill or progress counter
            if (badge.isUnlocked) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tierGradient)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.stats_badge_unlocked_label),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            } else {
                Text(
                    text = stringResource(
                        Res.string.stats_badge_progress_format,
                        badge.currentProgress,
                        badge.target,
                    ),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BiteCoachColors.TextSecondary,
                )
            }
        }
    }
}

