package com.ofekpintok.bitecoach.feature.suggestions.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTheme
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.suggestions_daily_remaining_chip
import com.ofekpintok.bitecoach.core.designsystem.resources.suggestions_daily_remaining_summary_format
import com.ofekpintok.bitecoach.core.designsystem.resources.suggestions_plus_prefix
import com.ofekpintok.bitecoach.core.designsystem.resources.suggestions_quick_start_header
import com.ofekpintok.bitecoach.core.designsystem.resources.suggestions_water_glass_label
import com.ofekpintok.bitecoach.core.ui.NutritionFormatter
import com.ofekpintok.bitecoach.feature.suggestions.api.QuickSuggestionsSlot
import com.ofekpintok.bitecoach.feature.suggestions.domain.QuickSuggestion
import com.ofekpintok.bitecoach.feature.suggestions.domain.SuggestionActionType
import com.ofekpintok.bitecoach.feature.suggestions.presentation.QuickSuggestionsAction
import com.ofekpintok.bitecoach.feature.suggestions.presentation.QuickSuggestionsEffect
import com.ofekpintok.bitecoach.feature.suggestions.presentation.QuickSuggestionsUiState
import com.ofekpintok.bitecoach.feature.suggestions.presentation.QuickSuggestionsViewModel
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val StitchEmeraldAccent = Color(0xFF065F46)

public class DefaultQuickSuggestionsSlot : QuickSuggestionsSlot {

    @Composable
    override fun InputSuggestionsRow(
        onShowMessage: (String) -> Unit,
        modifier: Modifier
    ) {
        val viewModel: QuickSuggestionsViewModel = koinViewModel()
        val state by viewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(viewModel) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    is QuickSuggestionsEffect.ShowDailyRemaining -> {
                        val summary = effect.summary
                        val formattedCals = NutritionFormatter.formatCalories(summary.caloriesRemaining)
                        val message = getString(
                            Res.string.suggestions_daily_remaining_summary_format,
                            formattedCals,
                            summary.proteinRemainingGrams,
                            summary.carbsRemainingGrams,
                            summary.fatRemainingGrams,
                            summary.waterGlassesRemaining
                        )
                        onShowMessage(message)
                    }
                }
            }
        }

        QuickSuggestionsRow(
            state = state,
            onAction = viewModel::onAction,
            modifier = modifier
        )
    }

    @Composable
    override fun EmptyStateSuggestions(modifier: Modifier) {
        val viewModel: QuickSuggestionsViewModel = koinViewModel()
        val state by viewModel.uiState.collectAsStateWithLifecycle()

        QuickStartSuggestions(
            suggestions = state.emptyStateChips,
            isLogging = state.isLogging,
            onChipClick = { viewModel.onAction(QuickSuggestionsAction.ChipTapped(it)) },
            modifier = modifier
        )
    }
}

@Composable
public fun QuickSuggestionsRow(
    state: QuickSuggestionsUiState,
    onAction: (QuickSuggestionsAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.inputChips.isEmpty() && !state.showDailyRemainingChip) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        state.inputChips.forEach { suggestion ->
            val labelText = if (suggestion.actionType == SuggestionActionType.ADD_WATER_GLASS) {
                stringResource(Res.string.suggestions_water_glass_label)
            } else {
                suggestion.label
            }
            QuickPromptPill(
                label = labelText,
                enabled = !state.isLogging,
                onClick = { onAction(QuickSuggestionsAction.ChipTapped(suggestion)) }
            )
        }

        if (state.showDailyRemainingChip) {
            DailyRemainingPill(
                enabled = !state.isLogging,
                onClick = { onAction(QuickSuggestionsAction.DailyRemainingTapped) }
            )
        }
    }
}

@Composable
public fun QuickStartSuggestions(
    suggestions: List<QuickSuggestion>,
    isLogging: Boolean,
    onChipClick: (QuickSuggestion) -> Unit,
    modifier: Modifier = Modifier
) {
    if (suggestions.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.suggestions_quick_start_header),
            color = BiteCoachColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            suggestions.forEach { suggestion ->
                val labelText = if (suggestion.actionType == SuggestionActionType.ADD_WATER_GLASS) {
                    stringResource(Res.string.suggestions_water_glass_label)
                } else {
                    suggestion.label
                }
                QuickPromptPill(
                    label = labelText,
                    enabled = !isLogging,
                    onClick = { onChipClick(suggestion) }
                )
            }
        }
    }
}

@Composable
private fun QuickPromptPill(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 240.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.55f),
        shape = RoundedCornerShape(999.dp),
        color = BiteCoachColors.SurfaceWhite,
        border = BorderStroke(1.dp, BiteCoachColors.BorderSlate),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.suggestions_plus_prefix),
                color = StitchEmeraldAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = BiteCoachColors.TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DailyRemainingPill(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 240.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.55f),
        shape = RoundedCornerShape(999.dp),
        color = BiteCoachColors.SurfaceWhite,
        border = BorderStroke(1.dp, BiteCoachColors.BorderSlate),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = BiteCoachIcons.HelpOutline,
                contentDescription = null,
                tint = StitchEmeraldAccent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(Res.string.suggestions_daily_remaining_chip),
                color = BiteCoachColors.TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun QuickSuggestionsRowPreview() {
    BiteCoachTheme {
        QuickSuggestionsRow(
            state = QuickSuggestionsUiState(
                inputChips = listOf(
                    QuickSuggestion("w1", "1 glass of water", "+ 1 glass of water", SuggestionActionType.ADD_WATER_GLASS),
                    QuickSuggestion("p1", "Protein shake (25g)", "Protein shake (25g)", SuggestionActionType.LOG_TEXT)
                ),
                showDailyRemainingChip = true
            ),
            onAction = {},
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun QuickStartSuggestionsPreview() {
    BiteCoachTheme {
        QuickStartSuggestions(
            suggestions = listOf(
                QuickSuggestion("q1", "Log Breakfast", "2 scrambled eggs with avocado toast", SuggestionActionType.LOG_TEXT),
                QuickSuggestion("q2", "1 glass of water", "+ 1 glass of water", SuggestionActionType.ADD_WATER_GLASS),
                QuickSuggestion("q3", "Morning Coffee", "1 cup of black coffee", SuggestionActionType.LOG_TEXT)
            ),
            isLogging = false,
            onChipClick = {},
            modifier = Modifier.padding(12.dp)
        )
    }
}
