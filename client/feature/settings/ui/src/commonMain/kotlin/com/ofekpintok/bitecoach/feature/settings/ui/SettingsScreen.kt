package com.ofekpintok.bitecoach.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.LocalTopBarHeight
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_snackbar_generic_error
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_snackbar_invalid_time_format
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_snackbar_nudge_dispatched
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_snackbar_suppressed_disabled
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_snackbar_suppressed_quiet_hours
import com.ofekpintok.bitecoach.feature.settings.presentation.SettingsAction
import com.ofekpintok.bitecoach.feature.settings.presentation.SettingsEffect
import com.ofekpintok.bitecoach.feature.settings.presentation.SettingsSnackbarMessage
import com.ofekpintok.bitecoach.feature.settings.presentation.SettingsUiState
import com.ofekpintok.bitecoach.feature.settings.presentation.SettingsViewModel
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel

@Composable
public fun SettingsRoute(
    onNavigateBack: () -> Unit = {},
    onNavigateToAuth: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.ShowSnackbar -> {
                    val message = when (val msg = effect.message) {
                        is SettingsSnackbarMessage.InvalidTimeFormat ->
                            getString(Res.string.settings_snackbar_invalid_time_format)
                        is SettingsSnackbarMessage.NudgeDispatched ->
                            getString(Res.string.settings_snackbar_nudge_dispatched)
                        is SettingsSnackbarMessage.SuppressedPreferenceDisabled ->
                            getString(Res.string.settings_snackbar_suppressed_disabled)
                        is SettingsSnackbarMessage.SuppressedQuietHours ->
                            getString(Res.string.settings_snackbar_suppressed_quiet_hours)
                        is SettingsSnackbarMessage.Error ->
                            getString(Res.string.settings_snackbar_generic_error, msg.message)
                    }
                    snackbarHostState.showSnackbar(message)
                }
                is SettingsEffect.NavigateToAuth -> {
                    onNavigateToAuth()
                }
                is SettingsEffect.OpenUri -> {
                    try {
                        uriHandler.openUri(effect.uri)
                    } catch (_: Exception) {
                        // Ignore uri opening failure gracefully
                    }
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
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BiteCoachColors.BackgroundSlate)
    ) {
        val topBarHeight = LocalTopBarHeight.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = topBarHeight + 20.dp,
                    bottom = 20.dp
                )
        ) {
            ProactiveCoachNotificationsCard(
                state = state,
                onToggleSkippedMeals = { onAction(SettingsAction.ToggleSkippedMeals(it)) },
                onToggleHydrationAlerts = { onAction(SettingsAction.ToggleHydrationAlerts(it)) },
                onOpenQuietHoursDialog = { onAction(SettingsAction.OpenQuietHoursDialog) },
                onTriggerMockNotification = { onAction(SettingsAction.TriggerMockNotification(it)) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            LanguagePreferencesCard(
                selectedLanguage = state.selectedLanguage,
                onSelectLanguage = { onAction(SettingsAction.SelectLanguage(it)) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            AboutAndSupportCard(
                onOpenUri = { onAction(SettingsAction.OpenUri(it)) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            AccountActionsCard(
                account = state.account,
                onLogOut = { onAction(SettingsAction.ClickLogOut) },
                onDeleteAccount = { onAction(SettingsAction.ClickDeleteAccount) }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )

        if (state.isQuietHoursDialogOpen) {
            QuietHoursDialog(
                quietHours = state.quietHours,
                onDismiss = { onAction(SettingsAction.DismissQuietHoursDialog) },
                onSave = { startTime, endTime ->
                    onAction(SettingsAction.SaveQuietHours(startTime = startTime, endTime = endTime))
                }
            )
        }

        if (state.isDeleteDialogOpen) {
            DeleteAccountConfirmationDialog(
                isDeleting = state.isDeletingAccount,
                onDismiss = { onAction(SettingsAction.DismissDeleteAccountDialog) },
                onConfirm = { onAction(SettingsAction.ConfirmDeleteAccount) }
            )
        }
    }
}
