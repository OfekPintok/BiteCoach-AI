package com.ofekpintok.bitecoach.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.pressScale
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_hydration_alerts_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_hydration_alerts_title
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_quiet_hours_format
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_quiet_hours_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_quiet_hours_title
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_section_proactive_coach
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_skipped_meals_subtitle
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_skipped_meals_title
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_test_nudge_hydration
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_test_nudge_skipped
import com.ofekpintok.bitecoach.feature.settings.api.CoachNotificationType
import com.ofekpintok.bitecoach.feature.settings.presentation.CoachNotificationsUiState
import org.jetbrains.compose.resources.stringResource

@Composable
public fun ProactiveCoachNotificationsCard(
    state: CoachNotificationsUiState,
    onToggleSkippedMeals: (Boolean) -> Unit,
    onToggleHydrationAlerts: (Boolean) -> Unit,
    onOpenQuietHoursDialog: () -> Unit,
    onTriggerMockNotification: (CoachNotificationType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.settings_section_proactive_coach),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = BiteCoachColors.TextSecondary,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = BiteCoachColors.SurfaceWhite,
            border = BorderStroke(1.dp, BiteCoachColors.BorderSlate),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Row 1: Skipped Meal Reminders
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(Res.string.settings_skipped_meals_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BiteCoachColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(Res.string.settings_skipped_meals_subtitle),
                            fontSize = 12.sp,
                            color = BiteCoachColors.TextSecondary,
                            lineHeight = 16.sp
                        )
                    }

                    Switch(
                        checked = state.skippedMealsEnabled,
                        onCheckedChange = onToggleSkippedMeals,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = BiteCoachColors.PrimaryEmerald,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = BiteCoachColors.SurfaceSubtle,
                            uncheckedBorderColor = BiteCoachColors.BorderSlate
                        )
                    )
                }

                HorizontalDivider(color = BiteCoachColors.BorderSlate.copy(alpha = 0.5f), thickness = 1.dp)

                // Row 2: Hydration Alerts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(Res.string.settings_hydration_alerts_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BiteCoachColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(Res.string.settings_hydration_alerts_subtitle),
                            fontSize = 12.sp,
                            color = BiteCoachColors.TextSecondary,
                            lineHeight = 16.sp
                        )
                    }

                    Switch(
                        checked = state.hydrationAlertsEnabled,
                        onCheckedChange = onToggleHydrationAlerts,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = BiteCoachColors.PrimaryEmerald,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = BiteCoachColors.SurfaceSubtle,
                            uncheckedBorderColor = BiteCoachColors.BorderSlate
                        )
                    )
                }

                HorizontalDivider(color = BiteCoachColors.BorderSlate.copy(alpha = 0.5f), thickness = 1.dp)

                // Row 3: Quiet Hours
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(Res.string.settings_quiet_hours_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BiteCoachColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(Res.string.settings_quiet_hours_subtitle),
                            fontSize = 12.sp,
                            color = BiteCoachColors.TextSecondary,
                            lineHeight = 16.sp
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = BiteCoachColors.SurfaceSubtle,
                        border = BorderStroke(1.dp, BiteCoachColors.BorderSlate),
                        modifier = Modifier
                            .pressScale()
                            .clickable(onClick = onOpenQuietHoursDialog)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = BiteCoachIcons.Bedtime,
                                contentDescription = null,
                                tint = BiteCoachColors.TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    Res.string.settings_quiet_hours_format,
                                    state.quietHours.startTime,
                                    state.quietHours.endTime
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BiteCoachColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Simulation row for testing proactive nudges in mock environment (FCM drop-in validation)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onTriggerMockNotification(CoachNotificationType.SKIPPED_MEAL) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BiteCoachColors.BorderSlate),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(Res.string.settings_test_nudge_skipped),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BiteCoachColors.TextSecondary
                )
            }

            OutlinedButton(
                onClick = { onTriggerMockNotification(CoachNotificationType.HYDRATION_ALERT) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BiteCoachColors.BorderSlate),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(Res.string.settings_test_nudge_hydration),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BiteCoachColors.TextSecondary
                )
            }
        }
    }
}
