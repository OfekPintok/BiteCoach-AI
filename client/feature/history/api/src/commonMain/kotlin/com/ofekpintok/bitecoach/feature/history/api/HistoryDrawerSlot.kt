package com.ofekpintok.bitecoach.feature.history.api

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

public interface HistoryDrawerSlot {
    @Composable
    public fun DrawerContent(
        selectedDateIso: String?,
        onDaySelected: (dateIso: String?) -> Unit,
        onSettingsClick: () -> Unit,
        modifier: Modifier = Modifier,
        isOpen: Boolean = false
    )
}
