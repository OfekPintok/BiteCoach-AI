package com.ofekpintok.bitecoach

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BcCard
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTheme
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTopBar
import com.ofekpintok.bitecoach.core.designsystem.LocalTopBarHeight
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.app_title
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_navigate_back
import com.ofekpintok.bitecoach.core.designsystem.resources.cd_open_drawer_menu
import com.ofekpintok.bitecoach.core.designsystem.resources.daily_log_readonly_title
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_title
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
import com.ofekpintok.bitecoach.feature.settings.api.AppLanguage
import com.ofekpintok.bitecoach.feature.settings.api.LanguagePreferenceProvider
import com.ofekpintok.bitecoach.feature.settings.ui.SettingsRoute
import com.ofekpintok.bitecoach.feature.stats.api.StatsTabSlot
import com.ofekpintok.bitecoach.feature.stats.ui.StatsRoute
import com.ofekpintok.bitecoach.feature.suggestions.api.QuickSuggestionsSlot
import com.ofekpintok.bitecoach.localization.BindPlatformAppLanguage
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
    val statsTabSlot = remember(koinScope) { koinScope.getOrNull<StatsTabSlot>() }
    val mealLogger = remember(koinScope) { koinScope.getOrNull<MealLogger>() }
    val coroutineScope = rememberCoroutineScope()
    val drawerNavigationHandler = remember(navigator, mealLogger, coroutineScope) {
        ShellDrawerNavigationHandler(
            navigator = navigator,
            loggedMealDates = mealLogger?.loggedMealDates,
            isParsing = mealLogger?.isParsing,
            scope = coroutineScope
        )
    }
    DisposableEffect(drawerNavigationHandler) {
        onDispose {
            drawerNavigationHandler.cancel()
        }
    }
    val activeSelectedDateIso by drawerNavigationHandler.activeSelectedDateIso.collectAsState(initial = null)
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val languageProvider = remember(koinScope) { koinScope.getOrNull<LanguagePreferenceProvider>() }
    LaunchedEffect(languageProvider) {
        languageProvider?.syncSettings()
    }
    val appLanguage by (languageProvider?.observeAppLanguage()?.collectAsState(initial = AppLanguage.SYSTEM)
        ?: remember { mutableStateOf(AppLanguage.SYSTEM) })
    val systemLayoutDirection = LocalLayoutDirection.current
    val layoutDirection = when (appLanguage) {
        AppLanguage.HEBREW -> LayoutDirection.Rtl
        AppLanguage.ENGLISH -> LayoutDirection.Ltr
        AppLanguage.SYSTEM -> systemLayoutDirection
    }

    BindPlatformAppLanguage(appLanguage)

    val resolvedStart = if (startResolver != null) {
        startResolver.observeStartDestination().collectAsState(initial = null).value
    } else {
        null
    }

    var hasAppliedStartDestination by remember { mutableStateOf(startResolver == null) }

    if (startResolver != null) {
        LaunchedEffect(resolvedStart) {
            val destination = resolvedStart ?: return@LaunchedEffect
            navigator.switchTopLevel(destination)
            hasAppliedStartDestination = true
        }

        if (resolvedStart == null || !hasAppliedStartDestination) {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                BiteCoachTheme {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BiteCoachColors.BackgroundSlate),
                    )
                }
            }
            return
        }
    }

    key(appLanguage) {
        val currentKey by navigator.currentKey.collectAsState()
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
            is SettingsKey -> stringResource(Res.string.settings_title)
            else -> stringResource(Res.string.app_title)
        }

        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val topBarTotalHeight = 56.dp + statusBarTop

        CompositionLocalProvider(
            LocalLayoutDirection provides layoutDirection,
            LocalTopBarHeight provides if (isFullScreenGate) 0.dp else topBarTotalHeight,
        ) {
            BiteCoachTheme {
                if (isFullScreenGate) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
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
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(BiteCoachColors.BackgroundSlate)
                                        .navigationBarsPadding(),
                                ) {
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
                    var isTopBarVisible by remember { mutableStateOf(true) }

                    val nestedScrollConnection = remember {
                        object : NestedScrollConnection {
                            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                val delta = available.y
                                // Scroll UP (finger drags down) immediately reveals the top bar
                                if (delta > 6f) {
                                    isTopBarVisible = true
                                }
                                return Offset.Zero
                            }

                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource,
                            ): Offset {
                                // Scroll DOWN (finger drags up) ONLY hides the top bar when child content
                                // actually consumes scroll (i.e. has scroll range and actually moved)
                                if (consumed.y < -6f) {
                                    isTopBarVisible = false
                                }
                                return Offset.Zero
                            }
                        }
                    }

                    LaunchedEffect(currentKey) {
                        isTopBarVisible = true
                    }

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
                                },
                                isOpen = drawerState.isOpen
                            )
                        }
                    ) {
                        Scaffold(
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(nestedScrollConnection),
                            containerColor = BiteCoachColors.BackgroundSlate,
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
                                    .padding(bottom = innerPadding.calculateBottomPadding())
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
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
                                            statsTabSlot?.Content(Modifier.fillMaxSize()) ?: StatsRoute()
                                        }
                                        is SettingsKey -> {
                                            SettingsRoute(
                                                onNavigateBack = { navigator.popBack() },
                                                onNavigateToAuth = { navigator.switchTopLevel(AuthKey()) },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        else -> Unit
                                    }
                                }

                                AnimatedVisibility(
                                    visible = isTopBarVisible,
                                    enter = fadeIn(animationSpec = tween(180, easing = LinearOutSlowInEasing)) +
                                        slideInVertically(
                                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                                            initialOffsetY = { -it }
                                        ),
                                    exit = fadeOut(animationSpec = tween(150, easing = FastOutLinearInEasing)) +
                                        slideOutVertically(
                                            animationSpec = tween(180, easing = FastOutLinearInEasing),
                                            targetOffsetY = { -it }
                                        ),
                                    modifier = Modifier.align(Alignment.TopCenter)
                                ) {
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
                                }
                            }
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
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(60.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomBarTab(
                icon = BiteCoachIcons.ChatBubble,
                label = stringResource(Res.string.nav_tab_log),
                selected = isLogSelected,
                onClick = onSelectLog,
                modifier = Modifier.weight(1f),
            )
            BottomBarTab(
                icon = BiteCoachIcons.Person,
                label = stringResource(Res.string.nav_tab_profile),
                selected = isProfileSelected,
                onClick = onSelectProfile,
                modifier = Modifier.weight(1f),
            )
            BottomBarTab(
                icon = BiteCoachIcons.BarChart,
                label = stringResource(Res.string.nav_tab_stats),
                selected = isStatsSelected,
                onClick = onSelectStats,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BottomBarTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (selected) BiteCoachColors.PrimaryEmerald else BiteCoachColors.TextSecondary
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
            icon = BiteCoachIcons.ChatBubble,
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
            icon = BiteCoachIcons.Person,
            label = "Profile",
            selected = false,
            onClick = {}
        )
    }
}