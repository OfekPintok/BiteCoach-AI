package com.ofekpintok.bitecoach.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachColors
import com.ofekpintok.bitecoach.core.designsystem.BiteCoachIcons
import com.ofekpintok.bitecoach.core.designsystem.resources.Res
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_app_version
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_privacy_policy
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_section_about_support
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_send_feedback
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_terms_of_service
import com.ofekpintok.bitecoach.core.designsystem.resources.settings_version_value
import org.jetbrains.compose.resources.stringResource

@Composable
public fun AboutAndSupportCard(
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val chevronIcon = if (isRtl) BiteCoachIcons.ChevronLeft else BiteCoachIcons.ChevronRight

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.settings_section_about_support),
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
                SettingsNavigationRow(
                    icon = BiteCoachIcons.Mail,
                    title = stringResource(Res.string.settings_send_feedback),
                    chevronIcon = chevronIcon,
                    onClick = { onOpenUri("mailto:support@bitecoach.ai") }
                )

                HorizontalDivider(color = BiteCoachColors.BorderSlate, thickness = 0.5.dp)

                SettingsNavigationRow(
                    icon = BiteCoachIcons.Shield,
                    title = stringResource(Res.string.settings_privacy_policy),
                    chevronIcon = chevronIcon,
                    onClick = { onOpenUri("https://bitecoach.ai/privacy") }
                )

                HorizontalDivider(color = BiteCoachColors.BorderSlate, thickness = 0.5.dp)

                SettingsNavigationRow(
                    icon = BiteCoachIcons.Description,
                    title = stringResource(Res.string.settings_terms_of_service),
                    chevronIcon = chevronIcon,
                    onClick = { onOpenUri("https://bitecoach.ai/terms") }
                )

                HorizontalDivider(color = BiteCoachColors.BorderSlate, thickness = 0.5.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = BiteCoachIcons.Info,
                            contentDescription = null,
                            tint = BiteCoachColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(Res.string.settings_app_version),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = BiteCoachColors.TextPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BiteCoachColors.BackgroundSlate)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.settings_version_value),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = BiteCoachColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    chevronIcon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BiteCoachColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = BiteCoachColors.TextPrimary
            )
        }

        Icon(
            imageVector = chevronIcon,
            contentDescription = null,
            tint = BiteCoachColors.TextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}
