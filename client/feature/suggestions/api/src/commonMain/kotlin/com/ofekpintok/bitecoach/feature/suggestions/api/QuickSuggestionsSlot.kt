package com.ofekpintok.bitecoach.feature.suggestions.api

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

public interface QuickSuggestionsSlot {
    @Composable
    public fun InputSuggestionsRow(
        onShowMessage: (String) -> Unit,
        modifier: Modifier = Modifier
    )

    @Composable
    public fun EmptyStateSuggestions(
        modifier: Modifier = Modifier
    )
}
