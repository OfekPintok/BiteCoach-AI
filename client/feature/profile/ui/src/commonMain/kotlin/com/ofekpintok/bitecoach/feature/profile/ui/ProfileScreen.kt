package com.ofekpintok.bitecoach.feature.profile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BcCard
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTheme
import com.ofekpintok.bitecoach.core.designsystem.LocalTopBarHeight
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.action_retry
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_close_modal
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_decrease_metric
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_decrease_water_goal
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_increase_metric
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_increase_water_goal
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_calculate_for_me
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_continue_cta
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_daily_budget_label
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_daily_hydration_glasses
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_daily_hydration_title
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_error_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_error_title
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_macro_carbohydrates
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_macro_fats
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_macro_grams_bullet_format
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_macro_pct_format
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_macro_protein
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_macro_split_label
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_macro_split_total
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_onboarding_footer_hint
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_save_changes
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_save_footer_hint
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_saving
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_smart_targets_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_smart_targets_title
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_cm_short
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_kcal
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_kg_short
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_years_short
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_extra_active_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_extra_active_title
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_level_label
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_lightly_active_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_lightly_active_title
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_moderately_active_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_moderately_active_title
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_sedentary_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_sedentary_title
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_very_active_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_activity_very_active_title
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_apply_baseline
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_metric_age
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_metric_height
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_metric_weight
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_objective_gain
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_objective_lose
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_objective_maintain
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_sex_female
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_sex_label
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_sex_male
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_sex_other
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_target_objective_label
import com.ofekpintok.bitecoach.core.designsystem.resources.wizard_title
import com.ofekpintok.bitecoach.core.model.DailyGoals
import com.ofekpintok.bitecoach.core.navigation.ProfileMode
import com.ofekpintok.bitecoach.core.ui.NutritionFormatter
import com.ofekpintok.bitecoach.feature.profile.domain.ActivityLevel
import com.ofekpintok.bitecoach.feature.profile.domain.BiologicalSex
import com.ofekpintok.bitecoach.feature.profile.domain.BodyMetrics
import com.ofekpintok.bitecoach.feature.profile.domain.MacroSplitPercentages
import com.ofekpintok.bitecoach.feature.profile.domain.MacroTargetCalculator
import com.ofekpintok.bitecoach.feature.profile.domain.TargetObjective
import com.ofekpintok.bitecoach.feature.profile.presentation.BodyMetricsWizardUiState
import com.ofekpintok.bitecoach.feature.profile.presentation.ProfileAction
import com.ofekpintok.bitecoach.feature.profile.presentation.ProfileEffect
import com.ofekpintok.bitecoach.feature.profile.presentation.ProfileUiState
import com.ofekpintok.bitecoach.feature.profile.presentation.ProfileViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.math.roundToInt

private val StitchPrimaryDarkGreen = Color(0xFF006C49)
private val StitchPrimaryEmerald = Color(0xFF10B981)
private val StitchPrimaryFixed = Color(0xFF6FFBBE)
private val StitchProteinPurple = Color(0xFF6D3BD7)
private val StitchCarbsCoral = Color(0xFFBA1A1A)
private val StitchSurfaceContainerLow = Color(0xFFF2F3FF)
private val StitchSurfaceContainer = Color(0xFFEAEDFF)
private val StitchWaterBlue = Color(0xFF38BDF8)

@Composable
public fun ProfileRoute(
    mode: ProfileMode = ProfileMode.TAB,
    onNavigateToMain: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = koinViewModel(
        key = mode.name,
        parameters = { parametersOf(mode) },
    ),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ProfileEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
                ProfileEffect.NavigateToMain -> onNavigateToMain()
            }
        }
    }

    ProfileScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ProfileScreen(
    state: ProfileUiState,
    snackbarHostState: SnackbarHostState,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        val goals = state.draftGoals
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = StitchPrimaryDarkGreen)
                }
            }

            state.isError || goals == null -> {
                ProfileErrorState(
                    onRetry = { onAction(ProfileAction.Refresh) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
            }

            else -> {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { onAction(ProfileAction.Refresh) },
                    modifier = Modifier.fillMaxSize()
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
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SmartTargetsBannerCard(
                            onCalculateForMe = { onAction(ProfileAction.OpenWizardSheet) }
                        )

                        MacroSlidersCard(
                            goals = goals,
                            split = state.splitPercentages,
                            waterGlasses = state.waterGlassesEquivalent,
                            onAction = onAction
                        )

                        SaveChangesFooter(
                            mode = state.mode,
                            enabled = state.isSaveEnabled,
                            isSaving = state.isSaving,
                            onSave = { onAction(ProfileAction.SaveChanges) }
                        )
                    }
                }
            }
        }

        val wizardSheet = state.wizardSheet
        if (wizardSheet != null) {
            ModalBottomSheet(
                onDismissRequest = { onAction(ProfileAction.DismissWizardSheet) },
                containerColor = BiteCoachColors.SurfaceWhite,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                BodyMetricsWizardContent(
                    metrics = wizardSheet.metrics,
                    onAction = onAction
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

@Composable
private fun SmartTargetsBannerCard(
    onCalculateForMe: () -> Unit,
    modifier: Modifier = Modifier
) {
    BcCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            StitchPrimaryFixed.copy(alpha = 0.30f),
                            StitchPrimaryEmerald.copy(alpha = 0.15f),
                            StitchSurfaceContainer
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(BiteCoachColors.SurfaceWhite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = BiteCoachIcons.AutoAwesome,
                        contentDescription = null,
                        tint = StitchPrimaryDarkGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = stringResource(Res.string.profile_smart_targets_title),
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = stringResource(Res.string.profile_smart_targets_subtitle),
                color = BiteCoachColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Button(
                onClick = onCalculateForMe,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StitchPrimaryDarkGreen,
                    contentColor = Color.White
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = BiteCoachIcons.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(Res.string.profile_calculate_for_me),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun MacroSlidersCard(
    goals: DailyGoals,
    split: MacroSplitPercentages,
    waterGlasses: Int,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier
) {
    BcCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Daily Budget Section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.profile_daily_budget_label),
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = NutritionFormatter.formatCalories(goals.calories),
                        color = BiteCoachColors.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(Res.string.unit_kcal),
                        color = BiteCoachColors.TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                StitchSlider(
                    value = goals.calories.toFloat().coerceIn(
                        MacroTargetCalculator.MIN_CALORIES.toFloat(),
                        MacroTargetCalculator.MAX_CALORIES.toFloat()
                    ),
                    onValueChange = { raw ->
                        val snapped = ((raw / MacroTargetCalculator.CALORIE_STEP).roundToInt() *
                            MacroTargetCalculator.CALORIE_STEP)
                            .coerceIn(MacroTargetCalculator.MIN_CALORIES, MacroTargetCalculator.MAX_CALORIES)
                        onAction(ProfileAction.UpdateCalories(snapped))
                    },
                    valueRange = MacroTargetCalculator.MIN_CALORIES.toFloat()..MacroTargetCalculator.MAX_CALORIES.toFloat(),
                    thumbColor = StitchPrimaryEmerald,
                    trackHeight = 10.dp
                )
            }

            // Consolidated Macro Distribution Strip
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.profile_macro_split_label),
                        color = BiteCoachColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(Res.string.profile_macro_split_total, split.totalPct),
                        color = if (split.totalPct == 100) StitchPrimaryDarkGreen else StitchCarbsCoral,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(StitchSurfaceContainer)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val pWeight = split.proteinPct.coerceAtLeast(1).toFloat()
                    val cWeight = split.carbsPct.coerceAtLeast(1).toFloat()
                    val fWeight = split.fatPct.coerceAtLeast(1).toFloat()
                    Box(
                        modifier = Modifier
                            .weight(pWeight)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(StitchProteinPurple)
                    )
                    Box(
                        modifier = Modifier
                            .weight(cWeight)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(StitchCarbsCoral)
                    )
                    Box(
                        modifier = Modifier
                            .weight(fWeight)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(StitchPrimaryDarkGreen)
                    )
                }
            }

            // Protein Slider
            MacroItemSlider(
                label = stringResource(Res.string.profile_macro_protein),
                dotColor = StitchProteinPurple,
                percentage = split.proteinPct,
                grams = goals.proteinGrams.roundToInt(),
                valueRange = 30f..300f,
                onGramsChanged = { onAction(ProfileAction.UpdateProteinGrams(it.toDouble())) }
            )

            // Carbohydrates Slider
            MacroItemSlider(
                label = stringResource(Res.string.profile_macro_carbohydrates),
                dotColor = StitchCarbsCoral,
                percentage = split.carbsPct,
                grams = goals.carbsGrams.roundToInt(),
                valueRange = 30f..450f,
                onGramsChanged = { onAction(ProfileAction.UpdateCarbsGrams(it.toDouble())) }
            )

            // Fats Slider
            MacroItemSlider(
                label = stringResource(Res.string.profile_macro_fats),
                dotColor = StitchPrimaryDarkGreen,
                percentage = split.fatPct,
                grams = goals.fatGrams.roundToInt(),
                valueRange = 20f..200f,
                onGramsChanged = { onAction(ProfileAction.UpdateFatGrams(it.toDouble())) }
            )

            // Daily Hydration Section
            DailyHydrationSection(
                waterMl = goals.waterMl,
                waterGlasses = waterGlasses,
                onStepWater = { delta -> onAction(ProfileAction.StepWater(delta)) },
                onWaterMlChange = { ml -> onAction(ProfileAction.UpdateWaterMl(ml)) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StitchSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    thumbColor: Color,
    trackHeight: androidx.compose.ui.unit.Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp),
        thumb = {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        },
        track = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(StitchSurfaceContainer)
            )
        }
    )
}

@Composable
private fun MacroItemSlider(
    label: String,
    dotColor: Color,
    percentage: Int,
    grams: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    onGramsChanged: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.profile_macro_pct_format, percentage),
                    color = dotColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(Res.string.profile_macro_grams_bullet_format, grams),
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        StitchSlider(
            value = grams.toFloat().coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = { onGramsChanged(it.roundToInt()) },
            valueRange = valueRange,
            thumbColor = dotColor
        )
    }
}

@Composable
private fun DailyHydrationSection(
    waterMl: Int,
    waterGlasses: Int,
    onStepWater: (Int) -> Unit,
    onWaterMlChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StitchSurfaceContainerLow)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                Icon(
                    imageVector = BiteCoachIcons.WaterDrop,
                    contentDescription = null,
                    tint = StitchWaterBlue,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = stringResource(Res.string.profile_daily_hydration_title),
                        color = BiteCoachColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(Res.string.profile_daily_hydration_glasses, waterGlasses),
                        color = BiteCoachColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularStepperButton(
                    icon = BiteCoachIcons.Remove,
                    contentDescription = stringResource(Res.string.cd_decrease_water_goal),
                    onClick = { onStepWater(-MacroTargetCalculator.WATER_STEP_ML) }
                )
                Text(
                    text = NutritionFormatter.formatWaterLiters(waterMl),
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(44.dp),
                    textAlign = TextAlign.Center
                )
                CircularStepperButton(
                    icon = BiteCoachIcons.Add,
                    contentDescription = stringResource(Res.string.cd_increase_water_goal),
                    onClick = { onStepWater(MacroTargetCalculator.WATER_STEP_ML) }
                )
            }
        }

        StitchSlider(
            value = waterMl.toFloat().coerceIn(
                MacroTargetCalculator.MIN_WATER_ML.toFloat(),
                MacroTargetCalculator.MAX_WATER_ML.toFloat()
            ),
            onValueChange = { onWaterMlChange(it.roundToInt()) },
            valueRange = MacroTargetCalculator.MIN_WATER_ML.toFloat()..MacroTargetCalculator.MAX_WATER_ML.toFloat(),
            thumbColor = StitchWaterBlue
        )
    }
}

@Composable
private fun CircularStepperButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = BiteCoachColors.SurfaceWhite,
        shadowElevation = 1.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = BiteCoachColors.TextPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SaveChangesFooter(
    mode: ProfileMode,
    enabled: Boolean,
    isSaving: Boolean,
    onSave: () -> Unit
) {
    val isOnboarding = mode == ProfileMode.ONBOARDING
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onSave,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = StitchPrimaryDarkGreen,
                contentColor = Color.White,
                disabledContainerColor = StitchSurfaceContainer,
                disabledContentColor = BiteCoachColors.TextSecondary.copy(alpha = 0.6f)
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isOnboarding) BiteCoachIcons.ArrowForward else BiteCoachIcons.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when {
                        isSaving -> stringResource(Res.string.profile_saving)
                        isOnboarding -> stringResource(Res.string.profile_continue_cta)
                        else -> stringResource(Res.string.profile_save_changes)
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = if (isOnboarding) {
                stringResource(Res.string.profile_onboarding_footer_hint)
            } else {
                stringResource(Res.string.profile_save_footer_hint)
            },
            color = BiteCoachColors.TextSecondary,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BodyMetricsWizardContent(
    metrics: BodyMetrics,
    onAction: (ProfileAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = BiteCoachIcons.Tune,
                    contentDescription = null,
                    tint = StitchPrimaryDarkGreen,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(Res.string.wizard_title),
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { onAction(ProfileAction.DismissWizardSheet) },
                shape = CircleShape,
                color = StitchSurfaceContainerLow
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = BiteCoachIcons.Close,
                        contentDescription = stringResource(Res.string.cd_close_modal),
                        tint = BiteCoachColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Sex assigned at birth
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(Res.string.wizard_sex_label),
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BiologicalSex.entries.forEach { sex ->
                    val selected = metrics.sex == sex
                    val label = when (sex) {
                        BiologicalSex.FEMALE -> stringResource(Res.string.wizard_sex_female)
                        BiologicalSex.MALE -> stringResource(Res.string.wizard_sex_male)
                        BiologicalSex.OTHER -> stringResource(Res.string.wizard_sex_other)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) StitchPrimaryDarkGreen else StitchSurfaceContainerLow)
                            .clickable { onAction(ProfileAction.UpdateWizardSex(sex)) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else BiteCoachColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Age, Height (cm), Weight (kg)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricStepperCard(
                label = stringResource(Res.string.wizard_metric_age),
                valueText = "${metrics.ageYears}",
                unitText = stringResource(Res.string.unit_years_short),
                onDecrement = { onAction(ProfileAction.UpdateWizardAge((metrics.ageYears - 1).coerceAtLeast(13))) },
                onIncrement = { onAction(ProfileAction.UpdateWizardAge((metrics.ageYears + 1).coerceAtMost(100))) },
                modifier = Modifier.weight(1f)
            )
            MetricStepperCard(
                label = stringResource(Res.string.wizard_metric_height),
                valueText = "${metrics.heightCm}",
                unitText = stringResource(Res.string.unit_cm_short),
                onDecrement = { onAction(ProfileAction.UpdateWizardHeight((metrics.heightCm - 1).coerceAtLeast(120))) },
                onIncrement = { onAction(ProfileAction.UpdateWizardHeight((metrics.heightCm + 1).coerceAtMost(230))) },
                modifier = Modifier.weight(1f)
            )
            MetricStepperCard(
                label = stringResource(Res.string.wizard_metric_weight),
                valueText = "${metrics.weightKg.roundToInt()}",
                unitText = stringResource(Res.string.unit_kg_short),
                onDecrement = { onAction(ProfileAction.UpdateWizardWeight((metrics.weightKg - 1.0).coerceAtLeast(35.0))) },
                onIncrement = { onAction(ProfileAction.UpdateWizardWeight((metrics.weightKg + 1.0).coerceAtMost(250.0))) },
                modifier = Modifier.weight(1f)
            )
        }

        // Activity Level (tap to cycle through activity levels)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(Res.string.wizard_activity_level_label),
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            val entries = ActivityLevel.entries
            val nextLevel = entries[(entries.indexOf(metrics.activityLevel) + 1) % entries.size]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StitchSurfaceContainerLow)
                    .clickable { onAction(ProfileAction.UpdateWizardActivityLevel(nextLevel)) }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = BiteCoachIcons.DirectionsWalk,
                        contentDescription = null,
                        tint = StitchPrimaryDarkGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = metrics.activityLevel.displayTitle(),
                            color = BiteCoachColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = metrics.activityLevel.displaySubtitle(),
                            color = BiteCoachColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Icon(
                    imageVector = BiteCoachIcons.UnfoldMore,
                    contentDescription = null,
                    tint = BiteCoachColors.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Target Objective
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(Res.string.wizard_target_objective_label),
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StitchSurfaceContainerLow)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TargetObjective.entries.forEach { objective ->
                    val selected = metrics.objective == objective
                    val label = when (objective) {
                        TargetObjective.LOSE -> stringResource(Res.string.wizard_objective_lose)
                        TargetObjective.MAINTAIN -> stringResource(Res.string.wizard_objective_maintain)
                        TargetObjective.GAIN -> stringResource(Res.string.wizard_objective_gain)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) BiteCoachColors.SurfaceWhite else Color.Transparent)
                            .clickable { onAction(ProfileAction.UpdateWizardObjective(objective)) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) StitchPrimaryDarkGreen else BiteCoachColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Apply Baseline Button
        Button(
            onClick = { onAction(ProfileAction.ApplyWizardBaseline) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = StitchPrimaryDarkGreen,
                contentColor = Color.White
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = BiteCoachIcons.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(Res.string.wizard_apply_baseline),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MetricStepperCard(
    label: String,
    valueText: String,
    unitText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(StitchSurfaceContainerLow)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = BiteCoachColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = valueText,
                color = BiteCoachColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = unitText,
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CircularStepperButton(
                icon = BiteCoachIcons.Remove,
                contentDescription = stringResource(Res.string.cd_decrease_metric, label),
                onClick = onDecrement
            )
            CircularStepperButton(
                icon = BiteCoachIcons.Add,
                contentDescription = stringResource(Res.string.cd_increase_metric, label),
                onClick = onIncrement
            )
        }
    }
}

@Composable
private fun ProfileErrorState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        BcCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(Res.string.profile_error_title),
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(Res.string.profile_error_subtitle),
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StitchPrimaryDarkGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = stringResource(Res.string.action_retry),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityLevel.displayTitle(): String = when (this) {
    ActivityLevel.SEDENTARY -> stringResource(Res.string.wizard_activity_sedentary_title)
    ActivityLevel.LIGHTLY_ACTIVE -> stringResource(Res.string.wizard_activity_lightly_active_title)
    ActivityLevel.MODERATELY_ACTIVE -> stringResource(Res.string.wizard_activity_moderately_active_title)
    ActivityLevel.VERY_ACTIVE -> stringResource(Res.string.wizard_activity_very_active_title)
    ActivityLevel.EXTRA_ACTIVE -> stringResource(Res.string.wizard_activity_extra_active_title)
}

@Composable
private fun ActivityLevel.displaySubtitle(): String = when (this) {
    ActivityLevel.SEDENTARY -> stringResource(Res.string.wizard_activity_sedentary_subtitle)
    ActivityLevel.LIGHTLY_ACTIVE -> stringResource(Res.string.wizard_activity_lightly_active_subtitle)
    ActivityLevel.MODERATELY_ACTIVE -> stringResource(Res.string.wizard_activity_moderately_active_subtitle)
    ActivityLevel.VERY_ACTIVE -> stringResource(Res.string.wizard_activity_very_active_subtitle)
    ActivityLevel.EXTRA_ACTIVE -> stringResource(Res.string.wizard_activity_extra_active_subtitle)
}

@Preview
@Composable
private fun ProfileScreenClosedSavedPreview() {
    BiteCoachTheme {
        ProfileScreen(
            state = ProfileUiState(
                isLoading = false,
                draftGoals = DailyGoals(
                    calories = 1850,
                    proteinGrams = 139.0,
                    carbsGrams = 208.0,
                    fatGrams = 51.0,
                    waterMl = 2500
                ),
                splitPercentages = MacroSplitPercentages(30, 45, 25),
                waterGlassesEquivalent = 10,
                hasUnsavedChanges = false
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {}
        )
    }
}

@Preview
@Composable
private fun ProfileScreenUnsavedChangesPreview() {
    BiteCoachTheme {
        ProfileScreen(
            state = ProfileUiState(
                isLoading = false,
                draftGoals = DailyGoals(
                    calories = 2000,
                    proteinGrams = 150.0,
                    carbsGrams = 225.0,
                    fatGrams = 56.0,
                    waterMl = 2750
                ),
                splitPercentages = MacroSplitPercentages(30, 45, 25),
                waterGlassesEquivalent = 11,
                hasUnsavedChanges = true
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {}
        )
    }
}

@Preview
@Composable
private fun ProfileScreenWizardOpenPreview() {
    BiteCoachTheme {
        ProfileScreen(
            state = ProfileUiState(
                isLoading = false,
                draftGoals = DailyGoals(
                    calories = 1850,
                    proteinGrams = 139.0,
                    carbsGrams = 208.0,
                    fatGrams = 51.0,
                    waterMl = 2500
                ),
                splitPercentages = MacroSplitPercentages(30, 45, 25),
                waterGlassesEquivalent = 10,
                hasUnsavedChanges = false,
                wizardSheet = BodyMetricsWizardUiState(
                    metrics = BodyMetrics(
                        sex = BiologicalSex.FEMALE,
                        ageYears = 29,
                        heightCm = 170,
                        weightKg = 67.0,
                        activityLevel = ActivityLevel.LIGHTLY_ACTIVE,
                        objective = TargetObjective.MAINTAIN
                    )
                )
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {}
        )
    }
}

@Preview
@Composable
private fun ProfileScreenLoadingPreview() {
    BiteCoachTheme {
        ProfileScreen(
            state = ProfileUiState(isLoading = true),
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {}
        )
    }
}

@Preview
@Composable
private fun ProfileScreenErrorPreview() {
    BiteCoachTheme {
        ProfileScreen(
            state = ProfileUiState(isLoading = false, isError = true),
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {}
        )
    }
}

@Preview
@Composable
private fun ProfileScreenOnboardingModePreview() {
    BiteCoachTheme {
        ProfileScreen(
            state = ProfileUiState(
                mode = ProfileMode.ONBOARDING,
                isLoading = false,
                draftGoals = DailyGoals(
                    calories = 1850,
                    proteinGrams = 139.0,
                    carbsGrams = 208.0,
                    fatGrams = 51.0,
                    waterMl = 2500
                ),
                splitPercentages = MacroSplitPercentages(30, 45, 25),
                waterGlassesEquivalent = 10,
                hasUnsavedChanges = false
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onAction = {}
        )
    }
}
