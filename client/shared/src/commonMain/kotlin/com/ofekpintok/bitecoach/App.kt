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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BcCard
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachTheme
import com.ofekpintok.bitecoach.core.navigation.AppNavigator
import com.ofekpintok.bitecoach.core.navigation.LogKey
import com.ofekpintok.bitecoach.core.navigation.ProfileKey

@Composable
@Preview
public fun App(
    navigator: AppNavigator = remember { AppNavigator() }
) {
    val currentKey by navigator.currentKey.collectAsState()

    BiteCoachTheme {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(BiteCoachColors.BackgroundSlate)
                .statusBarsPadding(),
            containerColor = BiteCoachColors.BackgroundSlate,
            bottomBar = {
                BiteCoachBottomBar(
                    isLogSelected = currentKey is LogKey,
                    isProfileSelected = currentKey is ProfileKey,
                    onSelectLog = { navigator.switchTopLevel(LogKey()) },
                    onSelectProfile = { navigator.switchTopLevel(ProfileKey) }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (val key = currentKey) {
                    is LogKey -> {
                        BcCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (key.isReadOnly) "Daily Feed (${key.dateIso} • Read Only)" else "Daily Feed (Today)",
                                color = BiteCoachColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Epic 0 Shell Ready — Feed UI lands in Epic 2.",
                                color = BiteCoachColors.TextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                    is ProfileKey -> {
                        BcCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Profile",
                                color = BiteCoachColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Epic 0 Shell Ready — Profile lands in Epic 1.",
                                color = BiteCoachColors.TextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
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
    onSelectLog: () -> Unit,
    onSelectProfile: () -> Unit
) {
    Surface(
        color = BiteCoachColors.SurfaceWhite,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomBarTab(
                label = "Log",
                selected = isLogSelected,
                onClick = onSelectLog
            )
            BottomBarTab(
                label = "Profile",
                selected = isProfileSelected,
                onClick = onSelectProfile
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
            onSelectLog = {},
            onSelectProfile = {}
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