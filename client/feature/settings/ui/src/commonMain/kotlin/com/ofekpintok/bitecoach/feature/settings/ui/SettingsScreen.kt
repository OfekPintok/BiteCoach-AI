package com.ofekpintok.bitecoach.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.pressScale
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_navigate_back
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_title
import com.ofekpintok.bitecoach.feature.settings.presentation.CoachNotificationsUiState
import com.ofekpintok.bitecoach.feature.settings.presentation.SettingsAction
import com.ofekpintok.bitecoach.feature.settings.presentation.SettingsEffect
import com.ofekpintok.bitecoach.feature.settings.presentation.SettingsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
public fun SettingsRoute(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    SettingsScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )
}

@Composable
public fun SettingsScreen(
    state: CoachNotificationsUiState,
    onAction: (SettingsAction) -> Unit,
    onNavigateBack: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BiteCoachColors.SurfaceWhite)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .pressScale()
                            .clickable(onClick = onNavigateBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = BiteCoachIcons.ArrowBack,
                            contentDescription = stringResource(Res.string.cd_navigate_back),
                            tint = BiteCoachColors.TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Text(
                        text = stringResource(Res.string.settings_title),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = BiteCoachColors.TextPrimary,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
                HorizontalDivider(color = BiteCoachColors.BorderSlate.copy(alpha = 0.5f), thickness = 1.dp)
            }
        },
        containerColor = BiteCoachColors.BackgroundSlate,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            ProactiveCoachNotificationsCard(
                state = state,
                onToggleSkippedMeals = { onAction(SettingsAction.ToggleSkippedMeals(it)) },
                onToggleHydrationAlerts = { onAction(SettingsAction.ToggleHydrationAlerts(it)) },
                onOpenQuietHoursDialog = { onAction(SettingsAction.OpenQuietHoursDialog) },
                onTriggerMockNotification = { onAction(SettingsAction.TriggerMockNotification(it)) }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }

        if (state.isQuietHoursDialogOpen) {
            QuietHoursDialog(
                quietHours = state.quietHours,
                onDismiss = { onAction(SettingsAction.DismissQuietHoursDialog) },
                onSave = { startTime, endTime ->
                    onAction(SettingsAction.SaveQuietHours(startTime = startTime, endTime = endTime))
                }
            )
        }
    }
}
