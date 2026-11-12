package com.ofekpintok.bitecoach.feature.onboarding.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachCookieLogo
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTheme
import com.ofekpintok.bitecoach.feature.onboarding.presentation.OnboardingLayoutPolicy
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_active_streaks_badge
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_brand_name
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_enable_smart_nudges
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_maybe_later
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_next
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_skip
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_badge
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_item1_kcal
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_item1_macros
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_item1_title
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_item2_kcal
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_item2_macros
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_item2_title
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_saved_to_log
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_time
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_title
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_total_kcal
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step1_user_bubble
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_bronze_days
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_bronze_label
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_bullseye_badge
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_chart_title
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_gold_days
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_gold_label
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_silver_days
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_silver_label
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_target_label
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step2_title
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step3_notif1_body
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step3_notif1_pill
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step3_notif1_time
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step3_notif1_title
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step3_notif2_body
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step3_notif2_pill
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step3_notif2_time
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step3_notif2_title
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step3_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.onboarding_step3_title
import com.ofekpintok.bitecoach.feature.onboarding.presentation.OnboardingAction
import com.ofekpintok.bitecoach.feature.onboarding.presentation.OnboardingEffect
import com.ofekpintok.bitecoach.feature.onboarding.presentation.OnboardingUiState
import com.ofekpintok.bitecoach.feature.onboarding.presentation.OnboardingViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val StitchPrimaryDarkGreen = Color(0xFF006C49)
private val StitchPrimaryEmerald = Color(0xFF10B981)
private val StitchSurfaceContainerLow = Color(0xFFF2F3FF)
private val StitchOutlineVariant = Color(0xFFDBE3DC)
private val StitchOnSurface = Color(0xFF131B2E)
private val StitchOnSurfaceVariant = Color(0xFF4A5568)
private val StitchDarkChatBubble = Color(0xFF1E293B)

@Composable
public fun OnboardingRoute(
    onNavigateToAuth: () -> Unit,
    onRequestNotificationPermission: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                OnboardingEffect.RequestNotificationPermission -> onRequestNotificationPermission()
                OnboardingEffect.NavigateToAuth -> onNavigateToAuth()
            }
        }
    }

    OnboardingScreen(
        state = state,
        onAction = viewModel::onAction,
        modifier = modifier,
    )
}

@Composable
public fun OnboardingScreen(
    state: OnboardingUiState,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(
        initialPage = state.currentStep,
        pageCount = { state.totalSteps },
    )

    LaunchedEffect(state.currentStep) {
        if (pagerState.currentPage != state.currentStep) {
            pagerState.animateScrollToPage(state.currentStep)
        }
    }

    val currentStep by rememberUpdatedState(state.currentStep)
    val currentOnAction by rememberUpdatedState(onAction)

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (page != currentStep) {
                currentOnAction(OnboardingAction.SelectStep(page))
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color.White,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTallScreen = maxHeight >= 720.dp
            val verticalEdgePadding = if (isTallScreen) 28.dp else 20.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = verticalEdgePadding),
            ) {
                // Top Bar
                OnboardingTopBar(
                    showSkipButton = state.showSkipButton,
                    onSkip = { onAction(OnboardingAction.SkipToEnd) },
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Center Pager: Hero Visual Card scales with screen height + Typography anchored below
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { page ->
                    when (page) {
                        0 -> NaturalLanguageLoggingStep(isTallScreen = isTallScreen)
                        1 -> StreaksAndProgressStep(isTallScreen = isTallScreen)
                        else -> ProactiveCoachNudgesStep(isTallScreen = isTallScreen)
                    }
                }

                // Footer: Pagination Dots & CTA
                OnboardingFooter(
                    currentStep = state.currentStep,
                    totalSteps = state.totalSteps,
                    isLastStep = state.isLastStep,
                    isCompleting = state.isCompleting,
                    onNext = { onAction(OnboardingAction.NextStep) },
                    onEnableSmartNudges = { onAction(OnboardingAction.EnableSmartNudges) },
                    onMaybeLater = { onAction(OnboardingAction.MaybeLater) },
                )
            }
        }
    }
}

@Composable
private fun OnboardingTopBar(
    showSkipButton: Boolean,
    onSkip: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(OnboardingLayoutPolicy.TOP_BAR_HEIGHT_DP.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BiteCoachCookieLogo(size = 32.dp)
            Text(
                text = stringResource(Res.string.onboarding_brand_name),
                color = StitchOnSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        AnimatedVisibility(
            visible = showSkipButton,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SkipPillButton(onClick = onSkip)
        }
    }
}

@Composable
private fun SkipPillButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = stringResource(Res.string.onboarding_skip),
            color = StitchOnSurfaceVariant.copy(alpha = 0.75f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NaturalLanguageLoggingStep(isTallScreen: Boolean) {
    val cardPadding: Dp = if (isTallScreen) 22.dp else 16.dp
    val cardSpacing: Dp = if (isTallScreen) 18.dp else 12.dp
    val rowVerticalPadding: Dp = if (isTallScreen) 14.dp else 10.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Hero Visual Card expands to fill the upper stage naturally on tall phones
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = if (isTallScreen) 8.dp else 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.65f)),
                shadowElevation = 4.dp,
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    StitchSurfaceContainerLow.copy(alpha = 0.75f),
                                    StitchSurfaceContainerLow.copy(alpha = 0.25f),
                                ),
                            ),
                        )
                        .padding(cardPadding),
                    verticalArrangement = Arrangement.spacedBy(cardSpacing),
                ) {
                    // Smart Parser Badge + Time
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, StitchPrimaryDarkGreen.copy(alpha = 0.2f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = BiteCoachIcons.AutoAwesome,
                                    contentDescription = null,
                                    tint = StitchPrimaryDarkGreen,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(Res.string.onboarding_step1_badge),
                                    color = StitchPrimaryDarkGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Text(
                            text = stringResource(Res.string.onboarding_step1_time),
                            color = StitchOnSurfaceVariant.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    // Dark User Chat Bubble
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 4.dp,
                                bottomStart = 18.dp,
                                bottomEnd = 18.dp,
                            ),
                            color = StitchDarkChatBubble,
                            shadowElevation = 1.dp,
                        ) {
                            Text(
                                text = stringResource(Res.string.onboarding_step1_user_bubble),
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(
                                    horizontal = 16.dp,
                                    vertical = if (isTallScreen) 13.dp else 10.dp,
                                ),
                            )
                        }
                    }

                    // Extracted Food Rows
                    OnboardingFoodPreviewRow(
                        emoji = "🥚",
                        emojiBgColor = Color(0xFFFFFBEB),
                        emojiBorderColor = Color(0xFFFDE68A),
                        title = stringResource(Res.string.onboarding_step1_item1_title),
                        macros = stringResource(Res.string.onboarding_step1_item1_macros),
                        kcal = stringResource(Res.string.onboarding_step1_item1_kcal),
                        verticalPadding = rowVerticalPadding,
                    )

                    OnboardingFoodPreviewRow(
                        emoji = "🍞",
                        emojiBgColor = Color(0xFFFFF7ED),
                        emojiBorderColor = Color(0xFFFED7AA),
                        title = stringResource(Res.string.onboarding_step1_item2_title),
                        macros = stringResource(Res.string.onboarding_step1_item2_macros),
                        kcal = stringResource(Res.string.onboarding_step1_item2_kcal),
                        verticalPadding = rowVerticalPadding,
                    )

                    // Dashed Divider Line
                    DashedHorizontalDivider(
                        color = StitchOutlineVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )

                    // Saved to Log Confirmation Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(StitchPrimaryDarkGreen),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = BiteCoachIcons.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                            Text(
                                text = stringResource(Res.string.onboarding_step1_saved_to_log),
                                color = StitchPrimaryDarkGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = stringResource(Res.string.onboarding_step1_total_kcal),
                            color = StitchOnSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Typography Section anchored directly above the footer pagination dots
        OnboardingStepTypography(
            title = stringResource(Res.string.onboarding_step1_title),
            subtitle = stringResource(Res.string.onboarding_step1_subtitle),
        )
    }
}

@Composable
private fun DashedHorizontalDivider(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp),
    ) {
        drawLine(
            color = color,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
    }
}

@Composable
private fun OnboardingFoodPreviewRow(
    emoji: String,
    emojiBgColor: Color,
    emojiBorderColor: Color,
    title: String,
    macros: String,
    kcal: String,
    verticalPadding: Dp = 12.dp,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = verticalPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(emojiBgColor)
                        .border(1.dp, emojiBorderColor, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = emoji, fontSize = 18.sp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = StitchOnSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = macros,
                        color = StitchOnSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(StitchPrimaryDarkGreen.copy(alpha = 0.07f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = kcal,
                    color = StitchPrimaryDarkGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun StreaksAndProgressStep(isTallScreen: Boolean) {
    val cardPadding: Dp = if (isTallScreen) 22.dp else 16.dp
    val cardSpacing: Dp = if (isTallScreen) 18.dp else 14.dp
    val chartHeight: Dp = if (isTallScreen) 120.dp else 84.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = if (isTallScreen) 8.dp else 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.65f)),
                shadowElevation = 4.dp,
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    StitchSurfaceContainerLow.copy(alpha = 0.75f),
                                    StitchSurfaceContainerLow.copy(alpha = 0.25f),
                                ),
                            ),
                        )
                        .padding(cardPadding),
                    verticalArrangement = Arrangement.spacedBy(cardSpacing),
                ) {
                    // Milestone Badge Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFFFFBEB),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        ) {
                            Text(
                                text = stringResource(Res.string.onboarding_active_streaks_badge),
                                color = Color(0xFFB45309),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // 3-Tier Streak Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StreakPreviewTierCard(
                            medal = "🥇",
                            days = stringResource(Res.string.onboarding_step2_gold_days),
                            label = stringResource(Res.string.onboarding_step2_gold_label),
                            bgColor = Color(0xFFFFFBEB),
                            borderColor = Color(0xFFFDE68A),
                            daysColor = Color(0xFF92400E),
                            labelColor = Color(0xFFB45309),
                            modifier = Modifier.weight(1f),
                        )
                        StreakPreviewTierCard(
                            medal = "🥈",
                            days = stringResource(Res.string.onboarding_step2_silver_days),
                            label = stringResource(Res.string.onboarding_step2_silver_label),
                            bgColor = Color(0xFFF8FAFC),
                            borderColor = Color(0xFFCBD5E1),
                            daysColor = Color(0xFF334155),
                            labelColor = Color(0xFF64748B),
                            modifier = Modifier.weight(1f),
                        )
                        StreakPreviewTierCard(
                            medal = "🥉",
                            days = stringResource(Res.string.onboarding_step2_bronze_days),
                            label = stringResource(Res.string.onboarding_step2_bronze_label),
                            bgColor = Color(0xFFFFF7ED),
                            borderColor = Color(0xFFFED7AA),
                            daysColor = Color(0xFF7C2D12),
                            labelColor = Color(0xFF9A3412),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Mini 7-Day Emerald Calorie Bar Chart
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(Res.string.onboarding_step2_chart_title),
                                    color = StitchOnSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StitchPrimaryDarkGreen.copy(alpha = 0.1f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = stringResource(Res.string.onboarding_step2_bullseye_badge),
                                        color = StitchPrimaryDarkGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            val maxAllowedBar = OnboardingLayoutPolicy.maxAllowedBarHeightDp(chartHeight.value)
                            val barScale = (maxAllowedBar / 52f).coerceAtMost(if (isTallScreen) 1.25f else 0.92f)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(chartHeight),
                            ) {
                                // Subtle emerald target zone band
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 22.dp, bottom = 18.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFECFDF5).copy(alpha = 0.8f)),
                                )
                                DashedHorizontalDivider(
                                    color = StitchPrimaryDarkGreen.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = OnboardingLayoutPolicy.TARGET_LABEL_TOP_MARGIN_DP.dp),
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFFECFDF5),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 4.dp, end = 2.dp),
                                ) {
                                    Text(
                                        text = stringResource(Res.string.onboarding_step2_target_label),
                                        color = StitchPrimaryDarkGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                val bars = listOf(
                                    Triple("M", (42 * barScale).dp, StitchPrimaryDarkGreen),
                                    Triple("T", (46 * barScale).dp, StitchPrimaryDarkGreen),
                                    Triple("W", (38 * barScale).dp, StitchPrimaryEmerald),
                                    Triple("T", (50 * barScale).dp, StitchPrimaryDarkGreen),
                                    Triple("F", (36 * barScale).dp, StitchPrimaryEmerald),
                                    Triple("S", (44 * barScale).dp, StitchPrimaryDarkGreen),
                                    Triple("S", (48 * barScale).dp, Color(0xFF004E34)),
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    bars.forEachIndexed { index, (day, barHeight, barColor) ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(16.dp)
                                                    .height(barHeight)
                                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                    .background(barColor),
                                            )
                                            Text(
                                                text = day,
                                                color = if (index == bars.lastIndex) StitchPrimaryDarkGreen else StitchOnSurfaceVariant,
                                                fontSize = 10.sp,
                                                fontWeight = if (index == bars.lastIndex) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        OnboardingStepTypography(
            title = stringResource(Res.string.onboarding_step2_title),
            subtitle = stringResource(Res.string.onboarding_step2_subtitle),
        )
    }
}

@Composable
private fun StreakPreviewTierCard(
    medal: String,
    days: String,
    label: String,
    bgColor: Color,
    borderColor: Color,
    daysColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = medal, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = days,
                color = daysColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                color = labelColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProactiveCoachNudgesStep(isTallScreen: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = if (isTallScreen) 8.dp else 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (isTallScreen) 18.dp else 12.dp),
            ) {
                // Notification 1: Hydration Check
                PushNotificationPreviewCard(
                    emoji = "💧",
                    iconBgColor = Color(0xFFE0F2FE),
                    accentBorderColor = Color(0xFF0EA5E9),
                    title = stringResource(Res.string.onboarding_step3_notif1_title),
                    time = stringResource(Res.string.onboarding_step3_notif1_time),
                    body = stringResource(Res.string.onboarding_step3_notif1_body),
                    pillText = stringResource(Res.string.onboarding_step3_notif1_pill),
                    pillTextColor = Color(0xFF0369A1),
                    pillBgColor = Color(0xFFF0F9FF),
                    pillBorderColor = Color(0xFFBAE6FD),
                    isTallScreen = isTallScreen,
                )

                // Notification 2: Proactive Coach
                PushNotificationPreviewCard(
                    emoji = "🥗",
                    iconBgColor = StitchPrimaryDarkGreen.copy(alpha = 0.1f),
                    accentBorderColor = StitchPrimaryDarkGreen,
                    title = stringResource(Res.string.onboarding_step3_notif2_title),
                    time = stringResource(Res.string.onboarding_step3_notif2_time),
                    body = stringResource(Res.string.onboarding_step3_notif2_body),
                    pillText = stringResource(Res.string.onboarding_step3_notif2_pill),
                    pillTextColor = StitchPrimaryDarkGreen,
                    pillBgColor = StitchPrimaryDarkGreen.copy(alpha = 0.06f),
                    pillBorderColor = StitchPrimaryDarkGreen.copy(alpha = 0.2f),
                    isTallScreen = isTallScreen,
                )
            }
        }

        OnboardingStepTypography(
            title = stringResource(Res.string.onboarding_step3_title),
            subtitle = stringResource(Res.string.onboarding_step3_subtitle),
        )
    }
}

@Composable
private fun PushNotificationPreviewCard(
    emoji: String,
    iconBgColor: Color,
    accentBorderColor: Color,
    title: String,
    time: String,
    body: String,
    pillText: String,
    pillTextColor: Color,
    pillBgColor: Color,
    pillBorderColor: Color,
    isTallScreen: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.6f)),
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accentBorderColor),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(if (isTallScreen) 18.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(iconBgColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = emoji, fontSize = 14.sp)
                        }
                        Text(
                            text = title,
                            color = StitchOnSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = time,
                        color = StitchOnSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                Text(
                    text = body,
                    color = StitchOnSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(start = 36.dp),
                )

                Box(
                    modifier = Modifier
                        .padding(start = 36.dp, top = 2.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(pillBgColor)
                        .border(1.dp, pillBorderColor, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = pillText,
                        color = pillTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepTypography(
    title: String,
    subtitle: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            color = StitchOnSurface,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 32.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = subtitle,
            color = StitchOnSurfaceVariant,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
        )
    }
}

@Composable
private fun OnboardingFooter(
    currentStep: Int,
    totalSteps: Int,
    isLastStep: Boolean,
    isCompleting: Boolean,
    onNext: () -> Unit,
    onEnableSmartNudges: () -> Unit,
    onMaybeLater: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(OnboardingLayoutPolicy.footerHeightDp().dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(OnboardingLayoutPolicy.SPACING_DP.dp),
    ) {
        // Pagination Dots
        Row(
            modifier = Modifier.height(OnboardingLayoutPolicy.DOTS_HEIGHT_DP.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (index in 0 until totalSteps) {
                val isSelected = index == currentStep
                val width by animateDpAsState(targetValue = if (isSelected) 24.dp else 8.dp)
                val color by animateColorAsState(
                    targetValue = if (isSelected) StitchPrimaryDarkGreen else StitchOutlineVariant,
                )
                Box(
                    modifier = Modifier
                        .height(OnboardingLayoutPolicy.DOTS_HEIGHT_DP.dp)
                        .width(width)
                        .clip(RoundedCornerShape(999.dp))
                        .background(color),
                )
            }
        }

        if (!isLastStep) {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(OnboardingLayoutPolicy.PRIMARY_BUTTON_HEIGHT_DP.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StitchPrimaryDarkGreen,
                    contentColor = Color.White,
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.onboarding_next),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = BiteCoachIcons.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        } else {
            Button(
                onClick = onEnableSmartNudges,
                enabled = !isCompleting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(OnboardingLayoutPolicy.PRIMARY_BUTTON_HEIGHT_DP.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StitchPrimaryDarkGreen,
                    contentColor = Color.White,
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = BiteCoachIcons.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(Res.string.onboarding_enable_smart_nudges),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(OnboardingLayoutPolicy.SECONDARY_BUTTON_HEIGHT_DP.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isLastStep) {
                TextButton(
                    onClick = onMaybeLater,
                    enabled = !isCompleting,
                    modifier = Modifier.height(OnboardingLayoutPolicy.SECONDARY_BUTTON_HEIGHT_DP.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.onboarding_maybe_later),
                        color = StitchOnSurfaceVariant.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingStep1LoggingPreview() {
    BiteCoachTheme {
        OnboardingScreen(
            state = OnboardingUiState(currentStep = 0),
            onAction = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingStep2StreaksPreview() {
    BiteCoachTheme {
        OnboardingScreen(
            state = OnboardingUiState(currentStep = 1),
            onAction = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingStep3NudgesPreview() {
    BiteCoachTheme {
        OnboardingScreen(
            state = OnboardingUiState(currentStep = 2),
            onAction = {},
        )
    }
}
