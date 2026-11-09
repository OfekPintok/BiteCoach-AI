package com.ofekpintok.bitecoach.feature.stats.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ofekpintok.bitecoach.feature.stats.api.StatsTabSlot

public class DefaultStatsTabSlot : StatsTabSlot {
    @Composable
    override fun Content(modifier: Modifier) {
        StatsRoute(modifier = modifier)
    }
}
