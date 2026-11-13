package com.ofekpintok.bitecoach.feature.feed.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.first
import com.ofekpintok.bitecoach.core.designsystem.BcCard
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTheme
import com.ofekpintok.bitecoach.core.designsystem.KcalBadge
import com.ofekpintok.bitecoach.core.designsystem.LinearMeter
import com.ofekpintok.bitecoach.core.designsystem.LocalTopBarHeight
import com.ofekpintok.bitecoach.core.designsystem.SegmentedHydrationBar
import com.ofekpintok.bitecoach.core.designsystem.ShimmerBox
import com.ofekpintok.bitecoach.core.designsystem.bounceClick
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.action_retry
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_close_modal
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_decrease_metric
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_increase_metric
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_send_meal_message
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_add_note_counter_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_add_note_placeholder
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_add_note_save
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_add_note_title
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_auto_saved
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_coach_tip_badge
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_edit_portions_delete_item
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_edit_portions_save
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_edit_portions_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_edit_portions_swipe_hint
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_edit_portions_title
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_edit_portions_total_preview_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_empty_badge
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_empty_fresh_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_empty_fresh_title
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_empty_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_empty_title
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hud_add_glass_button
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hud_cals_label
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hud_goal_slash_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hud_hydration_glasses_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hud_hydration_liters_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hud_hydration_title
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hud_macro_carbs
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hud_macro_fat
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hud_macro_progress_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hud_macro_protein
import com.ofekpintok.bitecoach.core.designsystem.resources.unit_grams
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hydration_glass_plural
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hydration_glass_singular
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hydration_goal_fraction
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_hydration_toward_goal
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_input_placeholder
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_logged_kcal_delta_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_logged_to_slot_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_logged_water_delta_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_macro_pill_carbs
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_macro_pill_fat
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_macro_pill_protein
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_meal_hydration_glasses_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_meal_hydration_title
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_parse_error_dismiss
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_parse_error_title
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_readonly_banner
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_afternoon_snack
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_breakfast
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_dinner
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_late_snack
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_lunch
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_title_afternoon_snack
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_title_breakfast
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_title_dinner
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_title_late_snack
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_title_lunch
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_slot_today_prefix
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_summary_add_note
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_summary_edit_note
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_summary_edit_portions
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_summary_kcal_unit
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_summary_macro_breakdown
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_summary_remaining_kcal_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_summary_title_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_remaining_today_format
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_sync_failed_retry
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_sync_pending
import com.ofekpintok.bitecoach.core.designsystem.resources.feed_total_energy_format
import com.ofekpintok.bitecoach.core.model.HydrationConstants
import com.ofekpintok.bitecoach.core.model.MacroCalorieRatio
import com.ofekpintok.bitecoach.core.model.MacroNutrients
import com.ofekpintok.bitecoach.core.model.MealSlot
import com.ofekpintok.bitecoach.core.ui.NutritionFormatter
import com.ofekpintok.bitecoach.feature.feed.domain.AddMealNoteUseCase
import com.ofekpintok.bitecoach.feature.feed.domain.MealItem
import com.ofekpintok.bitecoach.feature.feed.domain.SyncStatus
import com.ofekpintok.bitecoach.feature.feed.domain.isWaterItem
import com.ofekpintok.bitecoach.feature.feed.presentation.AddNoteSheetUiState
import com.ofekpintok.bitecoach.feature.feed.presentation.EditPortionItemUi
import com.ofekpintok.bitecoach.feature.feed.presentation.EditPortionsSheetUiState
import com.ofekpintok.bitecoach.feature.feed.presentation.FeedAction
import com.ofekpintok.bitecoach.feature.feed.presentation.FeedEffect
import com.ofekpintok.bitecoach.feature.feed.presentation.FeedItemUi
import com.ofekpintok.bitecoach.feature.feed.presentation.FeedMode
import com.ofekpintok.bitecoach.feature.feed.presentation.FeedUiState
import com.ofekpintok.bitecoach.feature.feed.presentation.FeedViewModel
import com.ofekpintok.bitecoach.feature.feed.presentation.HydrationHudUi
import com.ofekpintok.bitecoach.feature.feed.presentation.MetricProgressUi
import com.ofekpintok.bitecoach.feature.feed.presentation.NutritionHudUi
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.math.roundToInt

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val StitchDarkEmerald = Color(0xFF065F46)
private val StitchCarbsRed = Color(0xFFDC2626)
private val StitchFatEmerald = Color(0xFF047857)
private val StitchProteinViolet = Color(0xFF6D28D9)
private val StitchMacroBoxBg = Color(0xFFEEF2FF)
private val StitchSlotPillBg = Color(0xFFEEF2F6)
private val StitchLoggedPillBg = Color(0xFFF0FDF4)
private val StitchLoggedPillBorder = Color(0xFFDCFCE7)

@Composable
public fun FeedRoute(
    dateIso: String? = null,
    modifier: Modifier = Modifier,
    quickSuggestionsSlot: (@Composable (onShowMessage: (String) -> Unit) -> Unit)? = null,
    emptyStateSuggestionsSlot: (@Composable () -> Unit)? = null,
    viewModel: FeedViewModel = koinViewModel(
        key = dateIso ?: "today_feed",
        parameters = { parametersOf(dateIso) }
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    suspend fun scrollToBottom() {
        val targetIndex = if (uiState.showEmptyState) 1 else uiState.timeline.size
        if (targetIndex <= 0) return

        snapshotFlow { listState.layoutInfo.totalItemsCount }
            .first { it >= targetIndex + 1 }

        try {
            listState.animateScrollToItem(index = targetIndex, scrollOffset = 2000)
        } catch (_: Exception) { }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is FeedEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
                FeedEffect.ScrollToBottom -> {
                    scrollToBottom()
                }
            }
        }
    }

    var wasSending by remember(dateIso) { mutableStateOf(false) }
    LaunchedEffect(uiState.isSending) {
        if (uiState.isSending && !wasSending) {
            scrollToBottom()
        }
        wasSending = uiState.isSending
    }

    Box(modifier = modifier.fillMaxSize()) {
        FeedScreen(
            state = uiState,
            onAction = viewModel::onAction,
            listState = listState,
            quickSuggestionsSlot = quickSuggestionsSlot?.let { slot ->
                {
                    slot { message ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(message)
                        }
                    }
                }
            },
            emptyStateSuggestionsSlot = emptyStateSuggestionsSlot,
            modifier = Modifier.fillMaxSize()
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun FeedScreen(
    state: FeedUiState,
    onAction: (FeedAction) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    quickSuggestionsSlot: (@Composable () -> Unit)? = null,
    emptyStateSuggestionsSlot: (@Composable () -> Unit)? = null
) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onAction(FeedAction.Refresh) },
        modifier = modifier
            .fillMaxSize()
            .background(BiteCoachColors.BackgroundSlate)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val topBarHeight = LocalTopBarHeight.current

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = topBarHeight + 12.dp,
                    bottom = 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.mode.isReadOnly) {
                    item(key = "readonly_banner") {
                        ReadOnlyDateBanner(dateIso = state.mode.date.toString())
                    }
                }

                item(
                    key = "hud_header",
                    contentType = "hud_header"
                ) {
                    NutritionHud(
                        hud = state.hud,
                        isReadOnly = state.mode.isReadOnly,
                        onAddGlassClick = { onAction(FeedAction.AddWaterGlass) }
                    )
                }

                if (state.showEmptyState) {
                    item(
                        key = "empty_state_card",
                        contentType = "empty_state"
                    ) {
                        EmptyStateAssistantCard(
                            quickStartSlot = emptyStateSuggestionsSlot
                        )
                    }
                } else {
                    items(
                        items = state.timeline,
                        key = { it.key },
                        contentType = { it.contentType }
                    ) { feedItem ->
                        when (feedItem) {
                            is FeedItemUi.SlotHeader -> SlotHeaderRow(
                                slot = feedItem.slot,
                                isToday = feedItem.isToday
                            )
                            is FeedItemUi.UserMessage -> UserMessageRow(
                                text = feedItem.text,
                                timeFormatted = feedItem.timeFormatted
                            )
                            is FeedItemUi.AiOpening -> AiOpeningRow(
                                text = feedItem.text
                            )
                            is FeedItemUi.UnifiedMealCard -> UnifiedMealCard(
                                item = feedItem,
                                onEditPortionsClick = {
                                    onAction(FeedAction.OpenEditPortions(feedItem.mealClientId))
                                },
                                onAddNoteClick = {
                                    onAction(FeedAction.OpenAddNote(feedItem.mealClientId))
                                },
                                onRetrySyncClick = {
                                    onAction(FeedAction.RetrySync(feedItem.mealClientId))
                                }
                            )
                            is FeedItemUi.FoodItem -> FoodItemCard(
                                item = feedItem.item
                            )
                            is FeedItemUi.WaterItem -> WaterItemCard(
                                item = feedItem
                            )
                            is FeedItemUi.MealSummary -> MealSummaryCard(
                                item = feedItem,
                                onEditPortionsClick = {
                                    onAction(FeedAction.OpenEditPortions(feedItem.mealClientId))
                                },
                                onAddNoteClick = {
                                    onAction(FeedAction.OpenAddNote(feedItem.mealClientId))
                                }
                            )
                            is FeedItemUi.CoachTip -> CoachTipCard(
                                tip = feedItem.tip
                            )
                            is FeedItemUi.LoggedRow -> LoggedRow(
                                item = feedItem,
                                onRetrySyncClick = {
                                    onAction(FeedAction.RetrySync(feedItem.mealClientId))
                                }
                            )
                            is FeedItemUi.Parsing -> ParsingInFlightCard(
                                item = feedItem
                            )
                            is FeedItemUi.ParseError -> ParseErrorCard(
                                item = feedItem,
                                onRetryClick = {
                                    onAction(FeedAction.RetryParse(feedItem.rawInput))
                                },
                                onDismissClick = {
                                    onAction(FeedAction.DismissParseError)
                                }
                            )
                        }
                    }
                }
            }

            if (!state.mode.isReadOnly) {
                ChatInputBar(
                    inputText = state.inputText,
                    canSend = state.canSend,
                    isSending = state.isSending,
                    onInputChanged = { onAction(FeedAction.InputChanged(it)) },
                    onSendClick = { onAction(FeedAction.SendMessage) },
                    quickSuggestionsSlot = if (state.showEmptyState) null else quickSuggestionsSlot
                )
            }
        }

        state.editSheet?.let { sheetState ->
            EditPortionsSheet(
                state = sheetState,
                onAction = onAction
            )
        }

        state.noteSheet?.let { noteState ->
            AddNoteSheet(
                state = noteState,
                onAction = onAction
            )
        }
    }
}

@Composable
private fun ReadOnlyDateBanner(
    dateIso: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = BiteCoachColors.PrimaryEmeraldSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = BiteCoachIcons.Info,
                contentDescription = null,
                tint = StitchDarkEmerald,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(Res.string.feed_readonly_banner, dateIso),
                color = StitchDarkEmerald,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
public fun NutritionHud(
    hud: NutritionHudUi,
    isReadOnly: Boolean,
    onAddGlassClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BcCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HudCalorieRing(
                consumedCalories = hud.caloriesConsumed,
                goalCalories = hud.calorieGoal,
                progress = hud.calorieProgressFraction,
                isOverGoal = hud.isCaloriesOverGoal
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudMacroBarRow(
                    label = stringResource(Res.string.feed_hud_macro_carbs),
                    consumedGrams = hud.carbs.consumed,
                    goalGrams = hud.carbs.goal,
                    progress = hud.carbs.progressFraction,
                    color = StitchCarbsRed
                )
                HudMacroBarRow(
                    label = stringResource(Res.string.feed_hud_macro_fat),
                    consumedGrams = hud.fat.consumed,
                    goalGrams = hud.fat.goal,
                    progress = hud.fat.progressFraction,
                    color = StitchFatEmerald
                )
                HudMacroBarRow(
                    label = stringResource(Res.string.feed_hud_macro_protein),
                    consumedGrams = hud.protein.consumed,
                    goalGrams = hud.protein.goal,
                    progress = hud.protein.progressFraction,
                    color = StitchProteinViolet
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = BiteCoachColors.SurfaceSubtle, thickness = 1.dp)
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = BiteCoachIcons.WaterDrop,
                contentDescription = null,
                tint = Color(0xFF0EA5E9),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                val glassesStr = if (hud.hydration.glassesConsumed % 1.0 == 0.0) {
                    hud.hydration.glassesConsumed.roundToInt().toString()
                } else {
                    hud.hydration.glassesConsumed.toString()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.feed_hud_hydration_title),
                        color = BiteCoachColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            Res.string.feed_hud_hydration_glasses_format,
                            glassesStr,
                            hud.hydration.glassGoal
                        ),
                        color = BiteCoachColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SegmentedHydrationBar(
                        totalSegments = hud.hydration.glassGoal,
                        consumedGlasses = hud.hydration.glassesConsumed,
                        activeColor = Color(0xFF0284C7),
                        trackColor = Color(0xFFE0F2FE),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(
                            Res.string.feed_hud_hydration_liters_format,
                            NutritionFormatter.formatWaterLiters(hud.hydration.consumedMl),
                            NutritionFormatter.formatWaterLiters(hud.hydration.goalMl)
                        ),
                        color = BiteCoachColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!isReadOnly) {
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFF0F9FF),
                    border = BorderStroke(1.dp, Color(0xFFBAE6FD)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .bounceClick(onClick = onAddGlassClick)
                ) {
                    Text(
                        text = stringResource(Res.string.feed_hud_add_glass_button),
                        color = Color(0xFF0369A1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudCalorieRing(
    consumedCalories: Int,
    goalCalories: Int,
    progress: Float,
    isOverGoal: Boolean,
    modifier: Modifier = Modifier
) {
    val ringColor = if (isOverGoal) BiteCoachColors.WarningAmber else StitchDarkEmerald
    Box(
        modifier = modifier.size(106.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
        ) {
            val strokePx = 9.dp.toPx()
            drawArc(
                color = BiteCoachColors.SurfaceSubtle,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = NutritionFormatter.formatCalories(consumedCalories),
                color = BiteCoachColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = stringResource(
                    Res.string.feed_hud_goal_slash_format,
                    NutritionFormatter.formatCalories(goalCalories)
                ),
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = stringResource(Res.string.feed_hud_cals_label),
                color = StitchDarkEmerald,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun HudMacroBarRow(
    label: String,
    consumedGrams: Double,
    goalGrams: Double,
    progress: Float,
    color: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val unitGrams = stringResource(Res.string.unit_grams)
            val goalFormatted = NutritionFormatter.formatGrams(goalGrams, unitGrams)
            Text(
                text = stringResource(
                    Res.string.feed_hud_macro_progress_format,
                    consumedGrams.roundToInt().toString(),
                    goalFormatted
                ),
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearMeter(
            progress = progress,
            color = color,
            height = 6.dp
        )
    }
}

@Composable
private fun SlotHeaderRow(
    slot: MealSlot,
    isToday: Boolean,
    modifier: Modifier = Modifier
) {
    val slotUpper = when (slot) {
        MealSlot.BREAKFAST -> stringResource(Res.string.feed_slot_breakfast)
        MealSlot.LUNCH -> stringResource(Res.string.feed_slot_lunch)
        MealSlot.AFTERNOON_SNACK -> stringResource(Res.string.feed_slot_afternoon_snack)
        MealSlot.DINNER -> stringResource(Res.string.feed_slot_dinner)
        MealSlot.LATE_SNACK -> stringResource(Res.string.feed_slot_late_snack)
    }
    val text = if (isToday) {
        stringResource(Res.string.feed_slot_today_prefix, slotUpper)
    } else {
        slotUpper
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFFF1F5F9),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Text(
                text = text,
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun UserMessageRow(
    text: String,
    timeFormatted: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = 20.dp,
                bottomEnd = 4.dp
            ),
            color = StitchDarkEmerald,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = text,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = timeFormatted,
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp
            )
            Icon(
                imageVector = BiteCoachIcons.DoneAll,
                contentDescription = null,
                tint = StitchDarkEmerald,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun AiOpeningRow(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(BiteCoachColors.PrimaryEmeraldLight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = BiteCoachIcons.SmartToy,
                contentDescription = null,
                tint = StitchDarkEmerald,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(
                topStart = 4.dp,
                topEnd = 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            ),
            color = BiteCoachColors.SurfaceWhite,
            border = BorderStroke(1.dp, BiteCoachColors.BorderSlate)
        ) {
            Text(
                text = text,
                color = BiteCoachColors.TextPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun MealHydrationRow(
    waterMl: Int,
    modifier: Modifier = Modifier
) {
    var previousWaterMl by remember { mutableStateOf(waterMl) }
    val pulseAnim = remember { Animatable(0f) }

    LaunchedEffect(waterMl) {
        if (waterMl > previousWaterMl) {
            pulseAnim.snapTo(1f)
            pulseAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        }
        previousWaterMl = waterMl
    }

    val animatedWaterMl by animateIntAsState(
        targetValue = waterMl,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "mealWaterMlCounter"
    )

    val bgColor = lerp(Color(0xFFF0F9FF), Color(0xFFBAE6FD), pulseAnim.value)
    val borderColor = lerp(Color(0xFFBAE6FD), Color(0xFF0284C7), pulseAnim.value)
    val iconScale = 1f + (0.3f * pulseAnim.value)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = BiteCoachIcons.WaterDrop,
                    contentDescription = null,
                    tint = Color(0xFF0284C7),
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer(scaleX = iconScale, scaleY = iconScale)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.feed_meal_hydration_title),
                    color = Color(0xFF0369A1),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (pulseAnim.value > 0.05f) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF0284C7)
                    ) {
                        Text(
                            text = "+${HydrationConstants.WATER_GLASS_ML} ml",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            val glasses = HydrationConstants.glassesConsumed(animatedWaterMl)
            val glassSuffix = if (glasses == 1.0) {
                stringResource(Res.string.feed_hydration_glass_singular)
            } else {
                stringResource(Res.string.feed_hydration_glass_plural)
            }
            val glassText = if (glasses % 1.0 == 0.0) "${glasses.toInt()}" else "$glasses"
            Text(
                text = stringResource(
                    Res.string.feed_meal_hydration_glasses_format,
                    animatedWaterMl,
                    glassText,
                    glassSuffix
                ),
                color = Color(0xFF0369A1),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
public fun UnifiedMealCard(
    item: FeedItemUi.UnifiedMealCard,
    onEditPortionsClick: () -> Unit,
    onAddNoteClick: () -> Unit,
    onRetrySyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slotTitle = slotDisplayTitle(item.slot)
    BcCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        // 1. Card Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BiteCoachColors.PrimaryEmeraldSurface,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = BiteCoachIcons.Restaurant,
                            contentDescription = null,
                            tint = StitchDarkEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = slotTitle,
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            when (item.syncStatus) {
                SyncStatus.SYNCED -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = StitchLoggedPillBg,
                        border = BorderStroke(1.dp, StitchLoggedPillBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = BiteCoachIcons.Check,
                                contentDescription = null,
                                tint = StitchDarkEmerald,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(Res.string.feed_auto_saved),
                                color = StitchDarkEmerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                SyncStatus.PENDING -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = BiteCoachColors.SurfaceSubtle,
                        border = BorderStroke(1.dp, BiteCoachColors.BorderSlate)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(11.dp),
                                strokeWidth = 1.5.dp,
                                color = StitchDarkEmerald
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(Res.string.feed_sync_pending),
                                color = BiteCoachColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                SyncStatus.FAILED -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFFEF2F2),
                        border = BorderStroke(1.dp, Color(0xFFFECACA)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onRetrySyncClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = BiteCoachIcons.Refresh,
                                contentDescription = stringResource(Res.string.action_retry),
                                tint = BiteCoachColors.ErrorRed,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(Res.string.action_retry),
                                color = BiteCoachColors.ErrorRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = BiteCoachColors.SurfaceSubtle, thickness = 1.dp)
        Spacer(modifier = Modifier.height(10.dp))

        // 2. Compact 1-Line Food Item Rows (Body)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item.items.forEach { food ->
                val isWater = food.isWaterItem()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val iconBg = if (isWater) Color(0xFFF0F9FF) else Color(0xFFFEF9C3)
                    val iconBorder = if (isWater) Color(0xFFBAE6FD) else Color(0xFFFEF08A)
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = iconBg,
                        border = BorderStroke(1.dp, iconBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = food.emoji, fontSize = 20.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (isWater) {
                            val portionClean = if (food.portionDescription.contains("(")) {
                                food.portionDescription.substringBefore("(").trim()
                            } else {
                                food.portionDescription.trim()
                            }
                            val titleText = if (portionClean.isNotBlank()) {
                                "${food.name} • $portionClean"
                            } else {
                                food.name
                            }
                            val subtitleText = "${food.macros.waterMl} ml"
                            Text(
                                text = titleText,
                                color = BiteCoachColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subtitleText,
                                color = BiteCoachColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            val titleAnnotated = remember(food.name, food.portionDescription) {
                                buildAnnotatedString {
                                    withStyle(SpanStyle(color = BiteCoachColors.TextPrimary, fontWeight = FontWeight.Bold)) {
                                        append(food.name)
                                    }
                                    if (food.portionDescription.isNotBlank()) {
                                        withStyle(SpanStyle(color = BiteCoachColors.TextMuted, fontWeight = FontWeight.Normal)) {
                                            append(" • ${food.portionDescription}")
                                        }
                                    }
                                }
                            }
                            Text(
                                text = titleAnnotated,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            MacroPillBar(
                                proteinGrams = food.macros.proteinGrams,
                                carbsGrams = food.macros.carbsGrams,
                                fatGrams = food.macros.fatGrams
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    KcalBadge(
                        caloriesText = NutritionFormatter.formatCalories(food.macros.calories)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = BiteCoachColors.SurfaceSubtle, thickness = 1.dp)
        Spacer(modifier = Modifier.height(12.dp))

        // 3. Merged Summary Footer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    Res.string.feed_total_energy_format,
                    NutritionFormatter.formatCalories(item.totals.calories)
                ),
                color = BiteCoachColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    Res.string.feed_remaining_today_format,
                    NutritionFormatter.formatCalories(item.remainingDailyCalories)
                ),
                color = StitchDarkEmerald,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.feed_summary_macro_breakdown),
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = NutritionFormatter.formatMacroRatio(item.macroRatio),
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        ThreeColorMacroRatioBar(ratio = item.macroRatio)

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val unitGrams = stringResource(Res.string.unit_grams)
            MacroPillBox(
                label = stringResource(Res.string.feed_macro_pill_carbs),
                value = NutritionFormatter.formatGrams(item.totals.carbsGrams, unitGrams),
                labelColor = Color(0xFF92400E),
                modifier = Modifier.weight(1f)
            )
            MacroPillBox(
                label = stringResource(Res.string.feed_macro_pill_fat),
                value = NutritionFormatter.formatGrams(item.totals.fatGrams, unitGrams),
                labelColor = StitchCarbsRed,
                modifier = Modifier.weight(1f)
            )
            MacroPillBox(
                label = stringResource(Res.string.feed_macro_pill_protein),
                value = NutritionFormatter.formatGrams(item.totals.proteinGrams, unitGrams),
                labelColor = StitchProteinViolet,
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedVisibility(
            visible = item.totals.waterMl > 0,
            enter = expandVertically(animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)),
            exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(animationSpec = tween(300))
        ) {
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                MealHydrationRow(waterMl = item.totals.waterMl)
            }
        }

        val noteText = item.note
        if (!noteText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = BiteCoachColors.SurfaceSubtle
            ) {
                Text(
                    text = noteText,
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        if (item.isEditable) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BiteCoachColors.SurfaceSubtle, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryActionChipButton(
                    icon = BiteCoachIcons.Edit,
                    label = stringResource(Res.string.feed_summary_edit_portions),
                    onClick = onEditPortionsClick,
                    modifier = Modifier.weight(1f)
                )
                SecondaryActionChipButton(
                    icon = BiteCoachIcons.NoteAdd,
                    label = if (noteText.isNullOrBlank()) {
                        stringResource(Res.string.feed_summary_add_note)
                    } else {
                        stringResource(Res.string.feed_summary_edit_note)
                    },
                    onClick = onAddNoteClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
public fun FoodItemCard(
    item: MealItem,
    modifier: Modifier = Modifier
) {
    BcCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFEF9C3),
                border = BorderStroke(1.dp, Color(0xFFFEF08A))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = item.emoji, fontSize = 22.sp)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.portionDescription,
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            KcalBadge(
                caloriesText = NutritionFormatter.formatCalories(item.macros.calories)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val unitGrams = stringResource(Res.string.unit_grams)
            MacroPillBox(
                label = stringResource(Res.string.feed_macro_pill_protein),
                value = NutritionFormatter.formatGrams(item.macros.proteinGrams, unitGrams),
                labelColor = StitchProteinViolet,
                modifier = Modifier.weight(1f)
            )
            MacroPillBox(
                label = stringResource(Res.string.feed_macro_pill_carbs),
                value = NutritionFormatter.formatGrams(item.macros.carbsGrams, unitGrams),
                labelColor = Color(0xFF92400E),
                modifier = Modifier.weight(1f)
            )
            MacroPillBox(
                label = stringResource(Res.string.feed_macro_pill_fat),
                value = NutritionFormatter.formatGrams(item.macros.fatGrams, unitGrams),
                labelColor = StitchCarbsRed,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
public fun WaterItemCard(
    item: FeedItemUi.WaterItem,
    modifier: Modifier = Modifier
) {
    BcCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF0F9FF),
                border = BorderStroke(1.dp, Color(0xFFBAE6FD))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = BiteCoachIcons.WaterDrop,
                        contentDescription = null,
                        tint = Color(0xFF0284C7),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.item.name,
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.item.portionDescription} • 💧 ~${item.volumeMl} ml",
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = Color(0xFFF0F9FF),
                border = BorderStroke(1.dp, Color(0xFFBAE6FD))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = BiteCoachIcons.WaterDrop,
                        contentDescription = null,
                        tint = Color(0xFF0284C7),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${item.volumeMl} ml",
                        color = Color(0xFF0369A1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = BiteCoachColors.SurfaceSubtle, thickness = 1.dp)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = BiteCoachIcons.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF0284C7),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                val glassSuffix = if (item.glassesAdded == 1.0) {
                    stringResource(Res.string.feed_hydration_glass_singular)
                } else {
                    stringResource(Res.string.feed_hydration_glass_plural)
                }
                val glassCountText = if (item.glassesAdded % 1.0 == 0.0) "${item.glassesAdded.toInt()}" else "${item.glassesAdded}"
                val glassLabel = "$glassCountText $glassSuffix"
                Text(
                    text = stringResource(Res.string.feed_hydration_toward_goal, glassLabel),
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            val totalLabel = if (item.totalDayGlassesConsumed % 1.0 == 0.0) {
                "${item.totalDayGlassesConsumed.toInt()}"
            } else {
                "${item.totalDayGlassesConsumed}"
            }
            Text(
                text = stringResource(Res.string.feed_hydration_goal_fraction, totalLabel, item.glassGoal),
                color = BiteCoachColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}


@Composable
private fun MacroPillBar(
    proteinGrams: Double,
    carbsGrams: Double,
    fatGrams: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = BiteCoachColors.SurfaceWhite,
        border = BorderStroke(1.dp, BiteCoachColors.BorderSlate)
    ) {
        val unitGrams = stringResource(Res.string.unit_grams)
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MacroItem(
                dotColor = StitchProteinViolet,
                gramsText = NutritionFormatter.formatGrams(proteinGrams, unitGrams),
                label = "P"
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(10.dp)
                    .background(BiteCoachColors.BorderSlate)
            )
            MacroItem(
                dotColor = StitchCarbsRed,
                gramsText = NutritionFormatter.formatGrams(carbsGrams, unitGrams),
                label = "C"
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(10.dp)
                    .background(BiteCoachColors.BorderSlate)
            )
            MacroItem(
                dotColor = StitchFatEmerald,
                gramsText = NutritionFormatter.formatGrams(fatGrams, unitGrams),
                label = "F"
            )
        }
    }
}

@Composable
private fun MacroItem(
    dotColor: Color,
    gramsText: String,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = gramsText,
            color = BiteCoachColors.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            color = BiteCoachColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MacroPillBox(
    label: String,
    value: String,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = StitchMacroBoxBg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = labelColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = BiteCoachColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
public fun MealSummaryCard(
    item: FeedItemUi.MealSummary,
    onEditPortionsClick: () -> Unit,
    onAddNoteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slotTitle = slotDisplayTitle(item.slot)
    BcCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = BiteCoachIcons.Description,
                contentDescription = null,
                tint = StitchDarkEmerald,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.feed_summary_title_format, slotTitle),
                color = BiteCoachColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = NutritionFormatter.formatCalories(item.totals.calories),
                    color = StitchDarkEmerald,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(Res.string.feed_summary_kcal_unit),
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.feed_summary_macro_breakdown),
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = NutritionFormatter.formatMacroRatio(item.macroRatio),
                color = BiteCoachColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        ThreeColorMacroRatioBar(ratio = item.macroRatio)

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val unitGrams = stringResource(Res.string.unit_grams)
            MacroPillBox(
                label = stringResource(Res.string.feed_macro_pill_carbs),
                value = NutritionFormatter.formatGrams(item.totals.carbsGrams, unitGrams),
                labelColor = Color(0xFF92400E),
                modifier = Modifier.weight(1f)
            )
            MacroPillBox(
                label = stringResource(Res.string.feed_macro_pill_fat),
                value = NutritionFormatter.formatGrams(item.totals.fatGrams, unitGrams),
                labelColor = StitchCarbsRed,
                modifier = Modifier.weight(1f)
            )
            MacroPillBox(
                label = stringResource(Res.string.feed_macro_pill_protein),
                value = NutritionFormatter.formatGrams(item.totals.proteinGrams, unitGrams),
                labelColor = StitchProteinViolet,
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedVisibility(
            visible = item.totals.waterMl > 0,
            enter = expandVertically(animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)),
            exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(animationSpec = tween(300))
        ) {
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                MealHydrationRow(waterMl = item.totals.waterMl)
            }
        }

        val noteText = item.note
        if (!noteText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = BiteCoachColors.SurfaceSubtle
            ) {
                Text(
                    text = noteText,
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        if (item.isEditable) {
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BiteCoachColors.SurfaceSubtle, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SecondaryActionChipButton(
                    icon = BiteCoachIcons.Edit,
                    label = stringResource(Res.string.feed_summary_edit_portions),
                    onClick = onEditPortionsClick,
                    modifier = Modifier.weight(1f)
                )
                SecondaryActionChipButton(
                    icon = BiteCoachIcons.NoteAdd,
                    label = if (noteText.isNullOrBlank()) {
                        stringResource(Res.string.feed_summary_add_note)
                    } else {
                        stringResource(Res.string.feed_summary_edit_note)
                    },
                    onClick = onAddNoteClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ThreeColorMacroRatioBar(
    ratio: MacroCalorieRatio,
    modifier: Modifier = Modifier
) {
    val cWeight = ratio.carbsPercent.coerceAtLeast(0).toFloat()
    val fWeight = ratio.fatPercent.coerceAtLeast(0).toFloat()
    val pWeight = ratio.proteinPercent.coerceAtLeast(0).toFloat()
    val total = cWeight + fWeight + pWeight

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(BiteCoachColors.SurfaceSubtle)
    ) {
        if (total <= 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BiteCoachColors.SurfaceSubtle)
            )
        } else {
            if (cWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(cWeight)
                        .fillMaxHeight()
                        .background(StitchCarbsRed)
                )
            }
            if (fWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(fWeight)
                        .fillMaxHeight()
                        .background(StitchFatEmerald)
                )
            }
            if (pWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(pWeight)
                        .fillMaxHeight()
                        .background(StitchProteinViolet)
                )
            }
        }
    }
}

@Composable
private fun SecondaryActionChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .bounceClick(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = BiteCoachColors.SurfaceWhite,
        border = BorderStroke(1.dp, BiteCoachColors.BorderSlate)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BiteCoachColors.TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = BiteCoachColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
public fun CoachTipCard(
    tip: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = BiteCoachColors.PrimaryEmeraldSurface,
        border = BorderStroke(1.dp, BiteCoachColors.PrimaryEmeraldLight)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = BiteCoachIcons.AutoAwesome,
                    contentDescription = null,
                    tint = StitchDarkEmerald,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.feed_coach_tip_badge),
                    color = StitchDarkEmerald,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tip,
                color = BiteCoachColors.TextPrimary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
public fun LoggedRow(
    item: FeedItemUi.LoggedRow,
    onRetrySyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slotTitle = slotDisplayTitle(item.slot)
    val deltaText = stringResource(
        Res.string.feed_logged_kcal_delta_format,
        NutritionFormatter.formatCalories(item.calories)
    )

    when (item.syncStatus) {
        SyncStatus.SYNCED -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = StitchLoggedPillBg,
                border = BorderStroke(1.dp, StitchLoggedPillBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = BiteCoachIcons.CheckCircle,
                        contentDescription = null,
                        tint = StitchDarkEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.feed_logged_to_slot_format, slotTitle),
                        color = BiteCoachColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = deltaText,
                        color = StitchDarkEmerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        SyncStatus.PENDING -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = BiteCoachColors.SurfaceSubtle,
                border = BorderStroke(1.dp, BiteCoachColors.BorderSlate)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = StitchDarkEmerald
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.feed_sync_pending),
                        color = BiteCoachColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = deltaText,
                        color = BiteCoachColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        SyncStatus.FAILED -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onRetrySyncClick),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFEF2F2),
                border = BorderStroke(1.dp, Color(0xFFFECACA))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = BiteCoachIcons.ErrorOutline,
                        contentDescription = null,
                        tint = BiteCoachColors.ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.feed_sync_failed_retry),
                        color = BiteCoachColors.ErrorRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = BiteCoachIcons.Refresh,
                        contentDescription = stringResource(Res.string.action_retry),
                        tint = BiteCoachColors.ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ParsingInFlightCard(
    item: FeedItemUi.Parsing,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(BiteCoachColors.PrimaryEmeraldLight),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = StitchDarkEmerald
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = BiteCoachColors.SurfaceWhite,
                border = BorderStroke(1.dp, BiteCoachColors.BorderSlate)
            ) {
                Text(
                    text = item.statusMessage,
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
        ParsingShimmerSkeleton()
    }
}

private val SharedShimmerAnimationSpec = infiniteRepeatable<Float>(
    animation = tween(1200, easing = LinearEasing),
    repeatMode = RepeatMode.Restart
)

@Composable
private fun ParsingShimmerSkeleton(
    modifier: Modifier = Modifier
) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "sharedShimmerTransition")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = SharedShimmerAnimationSpec,
        label = "sharedShimmerTranslate"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // AI Opening text bubble skeleton shadow
        Surface(
            modifier = Modifier.fillMaxWidth(0.85f),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
            color = BiteCoachColors.SurfaceWhite,
            border = BorderStroke(1.dp, BiteCoachColors.BorderSlate)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.9f).height(14.dp), sharedTranslateAnim = translateAnim)
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.6f).height(14.dp), sharedTranslateAnim = translateAnim)
            }
        }

        // Food item skeleton shadow card
        BcCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShimmerBox(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    sharedTranslateAnim = translateAnim
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.6f).height(14.dp), sharedTranslateAnim = translateAnim)
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.4f).height(12.dp), sharedTranslateAnim = translateAnim)
                }
                ShimmerBox(
                    modifier = Modifier.width(60.dp).height(24.dp),
                    shape = RoundedCornerShape(999.dp),
                    sharedTranslateAnim = translateAnim
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(4) {
                    ShimmerBox(
                        modifier = Modifier.weight(1f).height(20.dp),
                        shape = RoundedCornerShape(6.dp),
                        sharedTranslateAnim = translateAnim
                    )
                }
            }
        }

        // Coach tip skeleton shadow card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = BiteCoachColors.PrimaryEmeraldSurface,
            border = BorderStroke(1.dp, BiteCoachColors.PrimaryEmeraldLight)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShimmerBox(
                        modifier = Modifier.size(16.dp),
                        shape = CircleShape,
                        sharedTranslateAnim = translateAnim
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    ShimmerBox(modifier = Modifier.width(80.dp).height(10.dp), sharedTranslateAnim = translateAnim)
                }
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.95f).height(12.dp), sharedTranslateAnim = translateAnim)
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.7f).height(12.dp), sharedTranslateAnim = translateAnim)
            }
        }
    }
}

@Composable
private fun ParseErrorCard(
    item: FeedItemUi.ParseError,
    onRetryClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        UserMessageRow(text = item.rawInput, timeFormatted = "")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFEF2F2),
            border = BorderStroke(1.dp, Color(0xFFFECACA))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = BiteCoachIcons.ErrorOutline,
                        contentDescription = null,
                        tint = BiteCoachColors.ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.feed_parse_error_title),
                        color = BiteCoachColors.ErrorRed,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.errorMessage,
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRetryClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BiteCoachColors.ErrorRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.action_retry),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onDismissClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.feed_parse_error_dismiss),
                            fontSize = 12.sp,
                            color = BiteCoachColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
public fun EmptyStateAssistantCard(
    modifier: Modifier = Modifier,
    quickStartSlot: (@Composable () -> Unit)? = null
) {
    BcCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = BiteCoachColors.PrimaryEmeraldSurface,
            border = BorderStroke(1.dp, BiteCoachColors.PrimaryEmeraldLight)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = BiteCoachIcons.AutoAwesome,
                    contentDescription = null,
                    tint = StitchDarkEmerald,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.feed_empty_badge),
                    color = StitchDarkEmerald,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(Res.string.feed_empty_title),
            color = BiteCoachColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(Res.string.feed_empty_subtitle),
            color = BiteCoachColors.TextSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = BiteCoachColors.BackgroundSlate,
            border = BorderStroke(1.dp, BiteCoachColors.BorderSlate)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 22.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(BiteCoachColors.PrimaryEmeraldLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = BiteCoachIcons.Restaurant,
                        contentDescription = null,
                        tint = StitchDarkEmerald,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(Res.string.feed_empty_fresh_title),
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(Res.string.feed_empty_fresh_subtitle),
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (quickStartSlot != null) {
            Spacer(modifier = Modifier.height(14.dp))
            quickStartSlot()
        }
    }
}

@Composable
public fun ChatInputBar(
    inputText: String,
    canSend: Boolean,
    isSending: Boolean,
    onInputChanged: (String) -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier,
    quickSuggestionsSlot: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .background(BiteCoachColors.BackgroundSlate)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        if (quickSuggestionsSlot != null) {
            quickSuggestionsSlot()
            Spacer(modifier = Modifier.height(8.dp))
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(999.dp),
            color = BiteCoachColors.SurfaceWhite,
            border = BorderStroke(1.dp, BiteCoachColors.BorderSlate),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.feed_input_placeholder),
                            color = BiteCoachColors.TextMuted,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChanged,
                        textStyle = TextStyle(
                            color = BiteCoachColors.TextPrimary,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(StitchDarkEmerald),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = { if (canSend) onSendClick() }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val buttonBg = if (canSend) StitchDarkEmerald else BiteCoachColors.SurfaceSubtle
                val iconTint = if (canSend) Color.White else BiteCoachColors.TextMuted

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(buttonBg)
                        .bounceClick(enabled = canSend, onClick = onSendClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = StitchDarkEmerald
                        )
                    } else {
                        Icon(
                            imageVector = BiteCoachIcons.Send,
                            contentDescription = stringResource(Res.string.cd_send_meal_message),
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPortionsSheet(
    state: EditPortionsSheetUiState,
    onAction: (FeedAction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { onAction(FeedAction.DismissEditPortions) },
        sheetState = sheetState,
        containerColor = BiteCoachColors.SurfaceWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.feed_edit_portions_title),
                        color = BiteCoachColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(Res.string.feed_edit_portions_subtitle),
                        color = BiteCoachColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = { onAction(FeedAction.DismissEditPortions) }) {
                    Icon(
                        imageVector = BiteCoachIcons.Close,
                        contentDescription = stringResource(Res.string.cd_close_modal),
                        tint = BiteCoachColors.TextSecondary
                    )
                }
            }

            state.items.forEach { itemUi ->
                key(itemUi.id) {
                    EditPortionItemRow(
                        item = itemUi,
                        onGramsChanged = { text ->
                            onAction(FeedAction.UpdatePortionGrams(itemUi.id, text))
                        },
                        onStepGrams = { delta ->
                            onAction(FeedAction.StepPortionGrams(itemUi.id, delta))
                        },
                        onDeleteItem = {
                            onAction(FeedAction.DeletePortionItem(itemUi.id))
                        }
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = BiteCoachColors.PrimaryEmeraldSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            Res.string.feed_edit_portions_total_preview_format,
                            NutritionFormatter.formatCalories(state.previewTotals.calories)
                        ),
                        color = StitchDarkEmerald,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val unitGrams = stringResource(Res.string.unit_grams)
                    Text(
                        text = "${NutritionFormatter.formatGrams(state.previewTotals.proteinGrams, unitGrams)} P • " +
                            "${NutritionFormatter.formatGrams(state.previewTotals.carbsGrams, unitGrams)} C • " +
                            "${NutritionFormatter.formatGrams(state.previewTotals.fatGrams, unitGrams)} F",
                        color = StitchDarkEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Button(
                onClick = { onAction(FeedAction.SaveEditedPortions) },
                enabled = state.isValid && !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StitchDarkEmerald,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = stringResource(Res.string.feed_edit_portions_save),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EditPortionItemRow(
    item: EditPortionItemUi,
    onGramsChanged: (String) -> Unit,
    onStepGrams: (Int) -> Unit,
    onDeleteItem: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var isVisible by remember(item.id) { mutableStateOf(true) }
    val density = LocalDensity.current
    val maxRevealPx = remember(density) { with(density) { 68.dp.toPx() } }
    var offsetX by remember(item.id) { mutableStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = offsetX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
    )

    fun triggerDelete() {
        if (!isVisible) return
        isVisible = false
        coroutineScope.launch {
            delay(260)
            onDeleteItem()
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        exit = shrinkVertically(
            animationSpec = tween(durationMillis = 260),
            shrinkTowards = Alignment.Top
        ) + fadeOut(animationSpec = tween(durationMillis = 180)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Revealed red delete button underneath
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { triggerDelete() },
                shape = RoundedCornerShape(14.dp),
                color = BiteCoachColors.ErrorRed
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = BiteCoachIcons.Delete,
                        contentDescription = stringResource(Res.string.feed_edit_portions_delete_item, item.name),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Foreground food item card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                    .pointerInput(item.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                offsetX = if (offsetX < -maxRevealPx / 2f) -maxRevealPx else 0f
                            },
                            onDragCancel = {
                                offsetX = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                offsetX = (offsetX + dragAmount).coerceIn(-maxRevealPx, 0f)
                            }
                        )
                    }
                    .clickable(
                        enabled = animatedOffsetX < -5f,
                        onClick = { offsetX = 0f }
                    ),
                shape = RoundedCornerShape(14.dp),
                color = BiteCoachColors.BackgroundSlate,
                border = BorderStroke(1.dp, BiteCoachColors.BorderSlate)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = item.emoji, fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            color = BiteCoachColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val unitGrams = stringResource(Res.string.unit_grams)
                        Text(
                            text = "${NutritionFormatter.formatCalories(item.previewMacros.calories)} kcal • " +
                                "${NutritionFormatter.formatGrams(item.previewMacros.proteinGrams, unitGrams)} P",
                            color = BiteCoachColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = BiteCoachIcons.ChevronRight,
                                contentDescription = null,
                                tint = BiteCoachColors.TextMuted,
                                modifier = Modifier
                                    .size(11.dp)
                                    .graphicsLayer(rotationZ = 180f)
                            )
                            Text(
                                text = stringResource(Res.string.feed_edit_portions_swipe_hint),
                                color = BiteCoachColors.TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { onStepGrams(-25) },
                            shape = CircleShape,
                            color = BiteCoachColors.SurfaceWhite,
                            shadowElevation = 1.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = BiteCoachIcons.Remove,
                                    contentDescription = stringResource(Res.string.cd_decrease_metric, item.name),
                                    tint = BiteCoachColors.TextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .width(62.dp)
                                .height(36.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = BiteCoachColors.SurfaceWhite,
                            border = BorderStroke(1.dp, BiteCoachColors.BorderSlate)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp)
                            ) {
                                BasicTextField(
                                    value = item.gramsInput,
                                    onValueChange = onGramsChanged,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = TextStyle(
                                        color = BiteCoachColors.TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    ),
                                    cursorBrush = SolidColor(StitchDarkEmerald),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { onStepGrams(25) },
                            shape = CircleShape,
                            color = BiteCoachColors.SurfaceWhite,
                            shadowElevation = 1.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = BiteCoachIcons.Add,
                                    contentDescription = stringResource(Res.string.cd_increase_metric, item.name),
                                    tint = BiteCoachColors.TextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddNoteSheet(
    state: AddNoteSheetUiState,
    onAction: (FeedAction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { onAction(FeedAction.DismissAddNote) },
        sheetState = sheetState,
        containerColor = BiteCoachColors.SurfaceWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(Res.string.feed_add_note_title),
                    color = BiteCoachColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { onAction(FeedAction.DismissAddNote) }) {
                    Icon(
                        imageVector = BiteCoachIcons.Close,
                        contentDescription = stringResource(Res.string.cd_close_modal),
                        tint = BiteCoachColors.TextSecondary
                    )
                }
            }

            OutlinedTextField(
                value = state.noteText,
                onValueChange = { onAction(FeedAction.NoteTextChanged(it)) },
                placeholder = {
                    Text(
                        text = stringResource(Res.string.feed_add_note_placeholder),
                        color = BiteCoachColors.TextMuted,
                        fontSize = 14.sp
                    )
                },
                isError = state.errorMessage != null,
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = state.errorMessage.orEmpty(),
                    color = BiteCoachColors.ErrorRed,
                    fontSize = 12.sp
                )
                Text(
                    text = stringResource(
                        Res.string.feed_add_note_counter_format,
                        state.noteText.trim().length,
                        state.maxLength
                    ),
                    color = BiteCoachColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Button(
                onClick = { onAction(FeedAction.SaveMealNote) },
                enabled = state.errorMessage == null && !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StitchDarkEmerald,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = stringResource(Res.string.feed_add_note_save),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun slotDisplayTitle(slot: MealSlot): String = when (slot) {
    MealSlot.BREAKFAST -> stringResource(Res.string.feed_slot_title_breakfast)
    MealSlot.LUNCH -> stringResource(Res.string.feed_slot_title_lunch)
    MealSlot.AFTERNOON_SNACK -> stringResource(Res.string.feed_slot_title_afternoon_snack)
    MealSlot.DINNER -> stringResource(Res.string.feed_slot_title_dinner)
    MealSlot.LATE_SNACK -> stringResource(Res.string.feed_slot_title_late_snack)
}

private fun sampleHudSnapshot(): NutritionHudUi = NutritionHudUi(
    date = LocalDate(2026, 5, 6),
    caloriesConsumed = 1299,
    calorieGoal = 1850,
    caloriesRemaining = 551,
    calorieProgressFraction = 0.70f,
    isCaloriesOverGoal = false,
    protein = MetricProgressUi(78.0, 130.0, 0.60f, false),
    carbs = MetricProgressUi(145.0, 210.0, 0.69f, false),
    fat = MetricProgressUi(42.0, 65.0, 0.65f, false),
    hydration = HydrationHudUi(
        consumedMl = 1800,
        goalMl = 2500,
        glassesConsumed = 6.0,
        glassGoal = 8,
        filledSegments = 6,
        progressFraction = 0.72f,
        isOverGoal = false
    )
)

private fun samplePopulatedTimeline(): List<FeedItemUi> = listOf(
    FeedItemUi.SlotHeader(
        key = "slot_AFTERNOON_SNACK",
        slot = MealSlot.AFTERNOON_SNACK,
        isToday = true
    ),
    FeedItemUi.UserMessage(
        key = "user_1",
        mealClientId = "m1",
        text = "I ate 2 apples and 1 cup of coffee",
        timeFormatted = "1:24 PM"
    ),
    FeedItemUi.AiOpening(
        key = "open_1",
        mealClientId = "m1",
        text = "Got it! Crisp and delicious. Here is the nutritional breakdown for your afternoon snack:"
    ),
    FeedItemUi.UnifiedMealCard(
        key = "card_1",
        mealClientId = "m1",
        slot = MealSlot.AFTERNOON_SNACK,
        items = listOf(
            MealItem(
                id = "i1",
                name = "Honeycrisp Apple (x2)",
                emoji = "🍎",
                portionDescription = "Fresh fruit • 2 medium (~360g)",
                grams = 360,
                macros = MacroNutrients(190, 0.8, 50.0, 0.4, 0)
            ),
            MealItem(
                id = "i2",
                name = "Fresh Drip Coffee",
                emoji = "☕",
                portionDescription = "Black, unsweetened • 1 cup (240ml)",
                grams = 240,
                macros = MacroNutrients(5, 0.3, 0.0, 0.0, 240)
            )
        ),
        totals = MacroNutrients(195, 1.1, 50.0, 0.4, 240),
        macroRatio = MacroCalorieRatio(carbsPercent = 96, fatPercent = 2, proteinPercent = 2),
        remainingDailyCalories = 551,
        note = null,
        syncStatus = SyncStatus.SYNCED,
        isEditable = true
    ),
    FeedItemUi.CoachTip(
        key = "tip_1",
        mealClientId = "m1",
        tip = "Apples provide soluble fiber that slows down caffeine absorption for steady afternoon focus."
    )
)

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun FeedPopulatedPreview() {
    BiteCoachTheme {
        FeedScreen(
            state = FeedUiState(
                isLoading = false,
                mode = FeedMode.Live(LocalDate(2026, 5, 6)),
                hud = sampleHudSnapshot(),
                timeline = samplePopulatedTimeline(),
                showEmptyState = false
            ),
            onAction = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun FeedEmptyStatePreview() {
    BiteCoachTheme {
        FeedScreen(
            state = FeedUiState(
                isLoading = false,
                mode = FeedMode.Live(LocalDate(2026, 5, 6)),
                hud = sampleHudSnapshot().copy(
                    caloriesConsumed = 0,
                    caloriesRemaining = 1850,
                    calorieProgressFraction = 0f
                ),
                timeline = emptyList(),
                showEmptyState = true
            ),
            onAction = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun FeedReadOnlyPreview() {
    BiteCoachTheme {
        FeedScreen(
            state = FeedUiState(
                isLoading = false,
                mode = FeedMode.ReadOnly(LocalDate(2026, 5, 5)),
                hud = sampleHudSnapshot(),
                timeline = samplePopulatedTimeline().map {
                    if (it is FeedItemUi.UnifiedMealCard) it.copy(isEditable = false) else it
                },
                showEmptyState = false
            ),
            onAction = {}
        )
    }
}
