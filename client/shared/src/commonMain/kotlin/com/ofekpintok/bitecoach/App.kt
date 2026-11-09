package com.ofekpintok.bitecoach

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BcCard
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTheme
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTopBar
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.app_title
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_navigate_back
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_open_drawer_menu
import com.ofekpintok.bitecoach.core.designsystem.resources.daily_log_readonly_title
import com.ofekpintok.bitecoach.core.designsystem.resources.history_drawer_settings
import com.ofekpintok.bitecoach.core.designsystem.resources.nav_tab_log
import com.ofekpintok.bitecoach.core.designsystem.resources.nav_tab_profile
import com.ofekpintok.bitecoach.core.designsystem.resources.nav_tab_stats
import com.ofekpintok.bitecoach.core.designsystem.resources.profile_and_goals_title
import com.ofekpintok.bitecoach.core.designsystem.resources.stats_title
import com.ofekpintok.bitecoach.core.navigation.AppNavigator
import com.ofekpintok.bitecoach.core.navigation.AuthKey
import com.ofekpintok.bitecoach.core.navigation.LogKey
import com.ofekpintok.bitecoach.core.navigation.OnboardingKey
import com.ofekpintok.bitecoach.core.navigation.ProfileKey
import com.ofekpintok.bitecoach.core.navigation.ProfileMode
import com.ofekpintok.bitecoach.core.navigation.SettingsKey
import com.ofekpintok.bitecoach.core.navigation.StatsKey
import com.ofekpintok.bitecoach.feature.auth.ui.AuthRoute
import com.ofekpintok.bitecoach.feature.feed.api.MealLogger
import com.ofekpintok.bitecoach.feature.feed.ui.FeedRoute
import com.ofekpintok.bitecoach.feature.history.api.HistoryDrawerSlot
import com.ofekpintok.bitecoach.feature.onboarding.ui.OnboardingRoute
import com.ofekpintok.bitecoach.feature.profile.ui.ProfileRoute
import com.ofekpintok.bitecoach.feature.suggestions.api.QuickSuggestionsSlot
import com.ofekpintok.bitecoach.navigation.AppStartResolver
import com.ofekpintok.bitecoach.navigation.ShellDrawerNavigationHandler
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.currentKoinScope

@Composable
@Preview
public fun App(
    navigator: AppNavigator = remember { AppNavigator() },
    onOpenDrawer: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
) {
    val koinScope = currentKoinScope()
    val startResolver = remember(koinScope) { koinScope.getOrNull<AppStartResolver>() }
    val suggestionsSlot = remember(koinScope) { koinScope.getOrNull<QuickSuggestionsSlot>() }
    val historyDrawerSlot = remember(koinScope) { koinScope.getOrNull<HistoryDrawerSlot>() }
    val mealLogger = remember(koinScope) { koinScope.getOrNull<MealLogger>() }
    val coroutineScope = rememberCoroutineScope()
    val drawerNavigationHandler = remember(navigator, mealLogger, coroutineScope) {
        ShellDrawerNavigationHandler(
            navigator = navigator,
            loggedMealDates = mealLogger?.loggedMealDates,
            scope = coroutineScope
        )
    }
    val activeSelectedDateIso by drawerNavigationHandler.activeSelectedDateIso.collectAsState(initial = null)
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val resolvedStart = if (startResolver != null) {
        startResolver.observeStartDestination().collectAsState(initial = null).value
    } else {
        null
    }

    if (startResolver != null) {
        LaunchedEffect(resolvedStart) {
            val destination = resolvedStart ?: return@LaunchedEffect
            navigator.switchTopLevel(destination)
        }

        if (resolvedStart == null) {
            BiteCoachTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BiteCoachColors.BackgroundSlate)
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                )
            }
            return
        }
    }

    val currentKeyFromNav by navigator.currentKey.collectAsState()
    val currentKey = if (startResolver != null && resolvedStart != null && navigator.backStack.value == listOf(LogKey())) {
        remember(resolvedStart) {
            navigator.switchTopLevel(resolvedStart)
            resolvedStart
        }
    } else {
        currentKeyFromNav
    }
    val isFullScreenGate = currentKey is OnboardingKey ||
        currentKey is AuthKey ||
        (currentKey as? ProfileKey)?.mode == ProfileMode.ONBOARDING

    val topBarTitle = when (val key = currentKey) {
        is LogKey -> if (key.isReadOnly) {
            stringResource(Res.string.daily_log_readonly_title, key.dateIso.orEmpty())
        } else {
            stringResource(Res.string.app_title)
        }
        is ProfileKey -> stringResource(Res.string.profile_and_goals_title)
        is StatsKey -> stringResource(Res.string.stats_title)
        is SettingsKey -> stringResource(Res.string.history_drawer_settings)
        else -> stringResource(Res.string.app_title)
    }

    BiteCoachTheme {
        if (isFullScreenGate) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BiteCoachColors.BackgroundSlate)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                when (val key = currentKey) {
                    is OnboardingKey -> {
                        OnboardingRoute(
                            onNavigateToAuth = { navigator.switchTopLevel(AuthKey()) },
                            onRequestNotificationPermission = onRequestNotificationPermission,
                        )
                    }
                    is AuthKey -> {
                        AuthRoute(
                            onNavigateToOnboardingProfile = {
                                navigator.switchTopLevel(ProfileKey(ProfileMode.ONBOARDING))
                            },
                            onNavigateToMain = {
                                navigator.switchTopLevel(LogKey())
                            },
                        )
                    }
                    is ProfileKey -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            BiteCoachTopBar(
                                title = stringResource(Res.string.profile_and_goals_title),
                                onMenuClick = {},
                            )
                            ProfileRoute(
                                mode = key.mode,
                                onNavigateToMain = {
                                    navigator.switchTopLevel(LogKey())
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    else -> Unit
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    historyDrawerSlot?.DrawerContent(
                        selectedDateIso = activeSelectedDateIso,
                        onDaySelected = { dateIso ->
                            coroutineScope.launch { drawerState.close() }
                            drawerNavigationHandler.onDaySelected(dateIso)
                        },
                        onSettingsClick = {
                            coroutineScope.launch { drawerState.close() }
                            drawerNavigationHandler.onSettingsClick()
                        }
                    )
                }
            ) {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BiteCoachColors.BackgroundSlate)
                        .statusBarsPadding(),
                    containerColor = BiteCoachColors.BackgroundSlate,
                    topBar = {
                        val isSettings = currentKey is SettingsKey
                        BiteCoachTopBar(
                            title = topBarTitle,
                            navigationIcon = if (isSettings) BiteCoachIcons.ArrowBack else BiteCoachIcons.Menu,
                            navigationContentDescription = if (isSettings) {
                                stringResource(Res.string.cd_navigate_back)
                            } else {
                                stringResource(Res.string.cd_open_drawer_menu)
                            },
                            onMenuClick = {
                                if (isSettings) {
                                    navigator.popBack()
                                } else {
                                    onOpenDrawer()
                                    coroutineScope.launch { drawerState.open() }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (currentKey !is SettingsKey) {
                            BiteCoachBottomBar(
                                isLogSelected = currentKey is LogKey,
                                isProfileSelected = currentKey is ProfileKey,
                                isStatsSelected = currentKey is StatsKey,
                                onSelectLog = { navigator.switchTopLevel(LogKey()) },
                                onSelectProfile = { navigator.switchTopLevel(ProfileKey(ProfileMode.TAB)) },
                                onSelectStats = { navigator.switchTopLevel(StatsKey) }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (val key = currentKey) {
                            is LogKey -> {
                                FeedRoute(
                                    dateIso = key.dateIso,
                                    quickSuggestionsSlot = if (!key.isReadOnly && suggestionsSlot != null) {
                                        { onShowMessage ->
                                            suggestionsSlot.InputSuggestionsRow(onShowMessage = onShowMessage)
                                        }
                                    } else {
                                        null
                                    },
                                    emptyStateSuggestionsSlot = if (!key.isReadOnly && suggestionsSlot != null) {
                                        {
                                            suggestionsSlot.EmptyStateSuggestions()
                                        }
                                    } else {
                                        null
                                    }
                                )
                            }
                            is ProfileKey -> {
                                ProfileRoute(mode = key.mode)
                            }
                            is StatsKey -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BcCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = stringResource(Res.string.stats_title),
                                            color = BiteCoachColors.TextPrimary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            is SettingsKey -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BcCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = stringResource(Res.string.history_drawer_settings),
                                            color = BiteCoachColors.TextPrimary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BiteCoachBottomBar(
    isLogSelected: Boolean,
    isProfileSelected: Boolean,
    isStatsSelected: Boolean,
    onSelectLog: () -> Unit,
    onSelectProfile: () -> Unit,
    onSelectStats: () -> Unit,
) {
    Surface(
        color = BiteCoachColors.SurfaceWhite,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomBarTab(
                label = stringResource(Res.string.nav_tab_log),
                selected = isLogSelected,
                onClick = onSelectLog
            )
            BottomBarTab(
                label = stringResource(Res.string.nav_tab_profile),
                selected = isProfileSelected,
                onClick = onSelectProfile
            )
            BottomBarTab(
                label = stringResource(Res.string.nav_tab_stats),
                selected = isStatsSelected,
                onClick = onSelectStats
            )
        }
    }
}

@Composable
private fun BottomBarTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val textColor = if (selected) BiteCoachColors.PrimaryEmerald else BiteCoachColors.TextSecondary
    val bgColor = if (selected) BiteCoachColors.PrimaryEmeraldSurface else BiteCoachColors.SurfaceWhite
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Preview
@Composable
private fun BiteCoachBottomBarPreview() {
    BiteCoachTheme {
        BiteCoachBottomBar(
            isLogSelected = true,
            isProfileSelected = false,
            isStatsSelected = false,
            onSelectLog = {},
            onSelectProfile = {},
            onSelectStats = {}
        )
    }
}

@Preview
@Composable
private fun BottomBarTabSelectedPreview() {
    BiteCoachTheme {
        BottomBarTab(
            label = "Log",
            selected = true,
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun BottomBarTabUnselectedPreview() {
    BiteCoachTheme {
        BottomBarTab(
            label = "Profile",
            selected = false,
            onClick = {}
        )
    }
}