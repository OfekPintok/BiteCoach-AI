package com.ofekpintok.bitecoach.feature.history.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTheme
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_date_format
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_default_initials
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_default_user_name
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_live_badge
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_meal_count_plural
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_meal_count_single
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_no_meals_past_day
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_no_meals_yet
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_section_header
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_settings
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_today
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_yesterday
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_1
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_2
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_3
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_4
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_5
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_6
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_7
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_8
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_9
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_10
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_11
import com.ofekpintok.bitecoach.core.designsystem.resources.month_short_12
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_kcal_format
import com.ofekpintok.bitecoach.core.ui.NutritionFormatter
import com.ofekpintok.bitecoach.feature.history.api.HistoryDrawerSlot
import com.ofekpintok.bitecoach.feature.history.domain.DailyThreadItem
import com.ofekpintok.bitecoach.feature.history.presentation.HistoryDrawerAction
import com.ofekpintok.bitecoach.feature.history.presentation.HistoryDrawerEffect
import com.ofekpintok.bitecoach.feature.history.presentation.HistoryDrawerUiState
import com.ofekpintok.bitecoach.feature.history.presentation.HistoryDrawerViewModel
import com.ofekpintok.bitecoach.feature.profile.api.UserSummary
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

internal class DefaultHistoryDrawerSlot : HistoryDrawerSlot {

    @Composable
    override fun DrawerContent(
        selectedDateIso: String?,
        onDaySelected: (dateIso: String?) -> Unit,
        onSettingsClick: () -> Unit,
        modifier: Modifier,
        isOpen: Boolean
    ) {
        val viewModel: HistoryDrawerViewModel = koinViewModel()
        val state by viewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(selectedDateIso) {
            viewModel.onAction(HistoryDrawerAction.SyncSelectedDate(selectedDateIso))
        }

        LaunchedEffect(isOpen) {
            if (isOpen) {
                viewModel.onAction(HistoryDrawerAction.Refresh)
            }
        }

        LaunchedEffect(viewModel) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is HistoryDrawerEffect.NavigateToDay -> onDaySelected(effect.dateIso)
                    HistoryDrawerEffect.NavigateToSettings -> onSettingsClick()
                }
            }
        }

        HistoryDrawerSheet(
            state = state,
            onSelectDay = { date, isToday ->
                viewModel.onAction(HistoryDrawerAction.SelectDay(date = date, isToday = isToday))
            },
            onSettingsClick = {
                viewModel.onAction(HistoryDrawerAction.OpenSettings)
            },
            modifier = modifier
        )
    }
}

@Composable
public fun HistoryDrawerSheet(
    state: HistoryDrawerUiState,
    onSelectDay: (date: LocalDate, isToday: Boolean) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(310.dp)
            .fillMaxHeight(),
        color = BiteCoachColors.SurfaceWhite,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            DrawerUserHeader(userSummary = state.userSummary)

            HorizontalDivider(color = BiteCoachColors.BorderSlate, thickness = 1.dp)

            Text(
                text = stringResource(Res.string.history_drawer_section_header),
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = state.threads,
                    key = { it.date.toString() }
                ) { thread ->
                    val isSelected = if (thread.isToday) {
                        state.selectedDateIso == null
                    } else {
                        state.selectedDateIso == thread.date.toString()
                    }
                    DailyThreadRow(
                        item = thread,
                        isSelected = isSelected,
                        onClick = { onSelectDay(thread.date, thread.isToday) }
                    )
                }
            }

            HorizontalDivider(color = BiteCoachColors.BorderSlate, thickness = 1.dp)

            DrawerSettingsFooter(onClick = onSettingsClick)
        }
    }
}

@Composable
private fun DrawerUserHeader(
    userSummary: UserSummary?
) {
    val displayName = userSummary?.name?.takeIf { it.isNotBlank() }
        ?: stringResource(Res.string.history_drawer_default_user_name)
    val email = userSummary?.email.orEmpty()
    val initials = userSummary?.initials ?: stringResource(Res.string.history_drawer_default_initials)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(BiteCoachColors.PrimaryEmeraldSurface),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = BiteCoachColors.PrimaryEmeraldDark,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                color = BiteCoachColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (email.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = email,
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DailyThreadRow(
    item: DailyThreadItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) {
        BiteCoachColors.PrimaryEmeraldSurface
    } else {
        BiteCoachColors.SurfaceWhite
    }
    val borderStroke = if (isSelected) {
        BorderStroke(1.dp, BiteCoachColors.PrimaryEmeraldLight)
    } else {
        null
    }

    val titleText = when {
        item.isToday -> stringResource(Res.string.history_drawer_today)
        item.isYesterday -> stringResource(Res.string.history_drawer_yesterday)
        else -> formatThreadDate(item.date)
    }

    val mealCountLabel = if (item.mealCount == 1) {
        stringResource(Res.string.history_drawer_meal_count_single)
    } else {
        stringResource(Res.string.history_drawer_meal_count_plural, item.mealCount)
    }

    val previewText = item.lastMealPreview?.takeIf { it.isNotBlank() }
        ?: if (item.isToday) {
            stringResource(Res.string.history_drawer_no_meals_yet)
        } else {
            stringResource(Res.string.history_drawer_no_meals_past_day)
        }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = borderStroke
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = titleText,
                        color = if (isSelected) {
                            BiteCoachColors.PrimaryEmeraldDark
                        } else {
                            BiteCoachColors.TextPrimary
                        },
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                    )
                    if (item.isToday) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(BiteCoachColors.PrimaryEmeraldLight)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.history_drawer_live_badge),
                                color = BiteCoachColors.PrimaryEmeraldDark,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(
                        Res.string.unit_kcal_format,
                        NutritionFormatter.formatCalories(item.totalCalories)
                    ),
                    color = if (isSelected) {
                        BiteCoachColors.PrimaryEmeraldDark
                    } else {
                        BiteCoachColors.TextPrimary
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = previewText,
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (item.mealCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = mealCountLabel,
                        color = BiteCoachColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerSettingsFooter(
    onClick: () -> Unit
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = BiteCoachIcons.Settings,
            contentDescription = stringResource(Res.string.history_drawer_settings),
            tint = BiteCoachColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(Res.string.history_drawer_settings),
            color = BiteCoachColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = if (isRtl) BiteCoachIcons.ChevronLeft else BiteCoachIcons.ChevronRight,
            contentDescription = null,
            tint = BiteCoachColors.TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun formatThreadDate(date: LocalDate): String {
    val monthRes = when (date.month) {
        kotlinx.datetime.Month.JANUARY -> Res.string.month_short_1
        kotlinx.datetime.Month.FEBRUARY -> Res.string.month_short_2
        kotlinx.datetime.Month.MARCH -> Res.string.month_short_3
        kotlinx.datetime.Month.APRIL -> Res.string.month_short_4
        kotlinx.datetime.Month.MAY -> Res.string.month_short_5
        kotlinx.datetime.Month.JUNE -> Res.string.month_short_6
        kotlinx.datetime.Month.JULY -> Res.string.month_short_7
        kotlinx.datetime.Month.AUGUST -> Res.string.month_short_8
        kotlinx.datetime.Month.SEPTEMBER -> Res.string.month_short_9
        kotlinx.datetime.Month.OCTOBER -> Res.string.month_short_10
        kotlinx.datetime.Month.NOVEMBER -> Res.string.month_short_11
        kotlinx.datetime.Month.DECEMBER -> Res.string.month_short_12
        else -> Res.string.month_short_1
    }
    val monthName = stringResource(monthRes)
    return stringResource(Res.string.history_drawer_date_format, monthName, date.day, date.year)
}

@Preview
@Composable
private fun HistoryDrawerSheetPopulatedPreview() {
    BiteCoachTheme {
        HistoryDrawerSheet(
            state = HistoryDrawerUiState(
                userSummary = UserSummary(
                    id = "u-1",
                    name = "Ofek Pintok",
                    email = "ofek@bitecoach.ai"
                ),
                threads = listOf(
                    DailyThreadItem(
                        date = LocalDate(2026, 11, 8),
                        isToday = true,
                        isYesterday = false,
                        mealCount = 2,
                        totalCalories = 890,
                        lastMealPreview = "Chicken breast with quinoa"
                    ),
                    DailyThreadItem(
                        date = LocalDate(2026, 11, 7),
                        isToday = false,
                        isYesterday = true,
                        mealCount = 4,
                        totalCalories = 2120,
                        lastMealPreview = "Greek yogurt with almonds"
                    ),
                    DailyThreadItem(
                        date = LocalDate(2026, 11, 5),
                        isToday = false,
                        isYesterday = false,
                        mealCount = 3,
                        totalCalories = 1840,
                        lastMealPreview = "Salmon poke bowl"
                    )
                ),
                selectedDateIso = null
            ),
            onSelectDay = { _, _ -> },
            onSettingsClick = {}
        )
    }
}

@Preview
@Composable
private fun HistoryDrawerSheetPastDaySelectedPreview() {
    BiteCoachTheme {
        HistoryDrawerSheet(
            state = HistoryDrawerUiState(
                userSummary = null,
                threads = listOf(
                    DailyThreadItem(
                        date = LocalDate(2026, 11, 8),
                        isToday = true,
                        isYesterday = false,
                        mealCount = 0,
                        totalCalories = 0,
                        lastMealPreview = null
                    ),
                    DailyThreadItem(
                        date = LocalDate(2026, 11, 7),
                        isToday = false,
                        isYesterday = true,
                        mealCount = 1,
                        totalCalories = 540,
                        lastMealPreview = "2 scrambled eggs with toast"
                    )
                ),
                selectedDateIso = "2026-11-07"
            ),
            onSelectDay = { _, _ -> },
            onSettingsClick = {}
        )
    }
}
